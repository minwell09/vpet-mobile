package com.vpet.mobile.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import android.os.Build
import android.util.Log
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.AtlasFrameRect
import com.vpet.mobile.model.AtlasLayerDrawable
import com.vpet.mobile.model.AtlasThumbnail
import com.vpet.mobile.model.BodyType
import com.vpet.mobile.model.FaceType
import com.vpet.mobile.model.HairStyle
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.ModularRenderBundle
import com.vpet.mobile.model.PropStyle
import com.vpet.mobile.ui.components.cropAtlasFrameToVisibleBounds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import kotlin.math.roundToInt

data class ManifestFileInfo(
    val sha256: String,
    val bytes: Int,
)

data class AtlasManifest(
    val version: String,
    val frameWidth: Int,
    val frameHeight: Int,
    val buildTime: String,
    val files: Map<String, ManifestFileInfo>,
)

private class AtlasPackIndex(
    val packName: String,
    val decoder: BitmapRegionDecoder,
    val framesMap: Map<String, AtlasFrameRect>,
    val decodeLock: Any = Any(),
) {
    fun decodeRegion(rect: Rect, opts: BitmapFactory.Options): Bitmap? = synchronized(decodeLock) {
        if (decoder.isRecycled) return null
        val clamped = Rect(
            rect.left.coerceIn(0, decoder.width),
            rect.top.coerceIn(0, decoder.height),
            rect.right.coerceIn(0, decoder.width),
            rect.bottom.coerceIn(0, decoder.height),
        )
        if (clamped.width() <= 0 || clamped.height() <= 0) return null
        try {
            decoder.decodeRegion(clamped, opts)
        } catch (e: Exception) {
            Log.w("AtlasSpriteRepository", "decodeRegion failed for $packName $clamped", e)
            null
        }
    }

    fun recycleDecoder() = synchronized(decodeLock) {
        if (!decoder.isRecycled) {
            runCatching { decoder.recycle() }
        }
    }
}

private class CachedStrip(
    val bitmap: Bitmap,
    val imageBitmap: ImageBitmap,
    val localRect: AtlasFrameRect,
)

/**
 * Memory-optimized HD (`96x96`) Texture Atlas repository reading split packs from `assets/dist/`:
 * - `manifest.json` (`frame_w`, `frame_h`, version & SHA-256 metadata)
 * - `base_{bodyType}.{png,json}` (12 base animations, layers 01..08)
 * - `lifestyle_{bodyType}.{png,json}` (lifestyle animations, layers 01..08)
 * - `vn_outfits_96_{bodyType}.{png,json}` (special outfits & hats across all 24 animations)
 * - `props_all.{png,json}` (built-in lifestyle props)
 * - `vn_props_96.{png,json}` (48 consumable props + thumbnails)
 * - `vn_blankets_96.{png,json}` (8 sleep/wakeup blankets + icons)
 *
 * Uses [BitmapRegionDecoder] so giant HD PNG sheets (up to `2016x21408`) are NEVER decoded
 * whole into RAM or uploaded as oversized GPU textures. Only the active animation's `96x96`
 * strips are decoded on demand with `ARGB_8888`, `inScaled = false`, `inDither = false`, and
 * cached inside a strict byte-budgeted [LruCache] (`1/8` of `Runtime.maxMemory()`).
 * Switching [BodyType] immediately evicts all previous body packs & strips from memory.
 */
class AtlasSpriteRepository(private val appContext: Context) {

    private val lock = Any()
    private val packIndexMap = HashMap<String, AtlasPackIndex>()

    // Dynamic byte-budgeted LruCache (in KB) capped at 1/8 of JVM maxMemory (clamped 8 MB..48 MB)
    private val stripCacheKbLimit: Int =
        ((Runtime.getRuntime().maxMemory() / 8L) / 1024L).toInt().coerceIn(8 * 1024, 48 * 1024)

    private val stripCache = object : LruCache<String, CachedStrip>(stripCacheKbLimit) {
        override fun sizeOf(key: String, value: CachedStrip): Int {
            return (value.bitmap.allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    // Bounded LruCache(maxEntries = 80) for auto-cropped item thumbnails
    private val thumbnailCache = LruCache<String, AtlasThumbnail>(MAX_CACHED_THUMBNAILS)

    @Volatile
    private var cachedManifest: AtlasManifest? = null

    @Volatile
    private var activeBodyKey: String? = null

    fun getManifest(): AtlasManifest? {
        cachedManifest?.let { return it }
        val loaded = loadManifestFromAssets() ?: return null
        cachedManifest = loaded
        return loaded
    }

    /**
     * Dynamically parses available [BodyType] variants from `dist/manifest.json`
     * (checking that both `base_<key>.png` and `base_<key>.json` exist in the manifest).
     */
    fun getAvailableBodyTypes(): Set<BodyType> {
        val files = getManifest()?.files?.keys ?: return setOf(BodyType.CHIBI, BodyType.STANDARD, BodyType.TALL)
        val available = BodyType.entries.filter { body ->
            files.contains("base_${body.key}.png") && files.contains("base_${body.key}.json")
        }.toSet()
        return available.ifEmpty { setOf(BodyType.STANDARD) }
    }

    /**
     * Evicts all cached decoders, strips, and thumbnails belonging to body variants other than
     * [keepBodyType], keeping peak RAM low when switching between the 6 body variants.
     */
    fun evictOtherBodyTypes(keepBodyType: BodyType) {
        val keepKey = keepBodyType.key
        val evictedPacks = mutableListOf<AtlasPackIndex>()
        val evictedPackNames = mutableSetOf<String>()

        synchronized(lock) {
            if (activeBodyKey == keepKey) return
            activeBodyKey = keepKey

            val iterator = packIndexMap.entries.iterator()
            while (iterator.hasNext()) {
                val (packName, index) = iterator.next()
                val packBodyKey = extractBodyKeyFromPackName(packName)
                if (packBodyKey != null && packBodyKey != keepKey) {
                    evictedPacks.add(index)
                    evictedPackNames.add(packName)
                    iterator.remove()
                }
            }

            if (evictedPackNames.isNotEmpty()) {
                val stripSnapshot = stripCache.snapshot()
                for (cacheKey in stripSnapshot.keys) {
                    val prefix = cacheKey.substringBefore(':')
                    if (evictedPackNames.contains(prefix)) {
                        stripCache.remove(cacheKey)
                    }
                }
                val thumbSnapshot = thumbnailCache.snapshot()
                for (cacheKey in thumbSnapshot.keys) {
                    val prefix = cacheKey.substringBefore(':')
                    if (evictedPackNames.contains(prefix)) {
                        thumbnailCache.remove(cacheKey)
                    }
                }
            }
        }

        for (pack in evictedPacks) {
            pack.recycleDecoder()
        }
        if (evictedPackNames.isNotEmpty()) {
            Log.d(TAG, "Evicted previous body packs on switch to '$keepKey': $evictedPackNames")
        }
    }

    suspend fun loadModularBundle(
        config: ModularCharacterConfig,
        anim: AnimType,
        propOverride: PropStyle? = null,
        customVnPropId: String? = null,
        equippedBlanketId: String? = null,
    ): ModularRenderBundle? = withContext(Dispatchers.IO) {
        if (cachedManifest == null) {
            getManifest()?.let { m ->
                Log.d(
                    TAG,
                    "Loaded dist/manifest.json v${m.version} (${m.frameWidth}x${m.frameHeight}, " +
                        "${m.files.size} files, build=${m.buildTime}, lruBudget=${stripCacheKbLimit}KB)",
                )
            }
        }

        // Enforce single active body variant in RAM
        evictOtherBodyTypes(config.bodyType)

        val specs = config.atlasLayerSpecs(anim, propOverride, customVnPropId, equippedBlanketId)
        val drawables = ArrayList<AtlasLayerDrawable>(specs.size)

        for (spec in specs) {
            val pack = getOrLoadPackIndex(spec.packName)
            if (pack == null) {
                Log.w(TAG, "Missing atlas pack: dist/${spec.packName}.{png,json}")
                continue
            }
            val (resolvedKey, rect) = resolveFrameWithFallback(pack.framesMap, spec.entryKey, anim)
            if (rect == null) {
                Log.w(TAG, "Missing atlas key '${spec.entryKey}' in pack '${spec.packName}'")
                continue
            }
            val strip = getOrDecodeStrip(pack, resolvedKey, rect)
            if (strip == null) {
                Log.w(TAG, "Failed to decode strip '$resolvedKey' from '${spec.packName}'")
                continue
            }
            drawables.add(
                AtlasLayerDrawable(
                    slot = spec.slot,
                    packName = spec.packName,
                    entryKey = resolvedKey,
                    atlasBitmap = strip.imageBitmap,
                    rect = strip.localRect,
                ),
            )
        }

        if (drawables.isEmpty()) return@withContext null

        val first = drawables.first()
        val packsUsed = drawables.map { it.packName }.distinct().joinToString("+")
        val maxFrames = drawables.maxOf { it.frameCount }
        Log.d(
            TAG,
            "Atlas bundle ready: body=${config.bodyType.key}, anim=${anim.key}, " +
                "layers=${drawables.size}/${specs.size}, frames=$maxFrames, " +
                "frameSize=${first.frameWidth}x${first.frameHeight}, packs=[$packsUsed]",
        )
        ModularRenderBundle(
            layers = drawables,
            frameCount = maxFrames,
            frameWidth = first.frameWidth,
            frameHeight = first.frameHeight,
            isModularMode = true,
        )
    }

    suspend fun loadThumbnail(packName: String, entryKey: String): AtlasThumbnail? = withContext(Dispatchers.IO) {
        val cacheKey = "$packName:$entryKey"
        synchronized(lock) {
            thumbnailCache.get(cacheKey)?.let { return@withContext it }
        }
        val pack = getOrLoadPackIndex(packName) ?: return@withContext null
        val (_, rect) = resolveFrameWithFallback(pack.framesMap, entryKey, AnimType.IDLE)
        if (rect == null) return@withContext null

        // Decode ONLY the first frame (e.g. 96x96) instead of the entire atlas PNG
        val frameW = rect.frameWidth
        val frameH = rect.frameHeight
        val regionRect = Rect(rect.x, rect.y, rect.x + frameW, rect.y + frameH)
        val rawFrame = pack.decodeRegion(regionRect, createLosslessDecodeOptions()) ?: return@withContext null

        val cropped = cropAtlasFrameToVisibleBounds(
            atlasBitmap = rawFrame,
            x = 0,
            y = 0,
            frameWidth = rawFrame.width,
            frameHeight = rawFrame.height,
        )
        val fallbackImage = if (cropped == null) rawFrame.asImageBitmap() else cropped
        if (cropped != null && !rawFrame.isRecycled) {
            rawFrame.recycle()
        }

        val thumb = AtlasThumbnail(
            atlasBitmap = fallbackImage,
            x = 0,
            y = 0,
            frameWidth = frameW,
            frameHeight = frameH,
            croppedBitmap = cropped,
        )
        synchronized(lock) {
            thumbnailCache.put(cacheKey, thumb)
        }
        thumb
    }

    private fun getOrDecodeStrip(
        pack: AtlasPackIndex,
        entryKey: String,
        rect: AtlasFrameRect,
    ): CachedStrip? {
        val cacheKey = "${pack.packName}:$entryKey"
        synchronized(lock) {
            stripCache.get(cacheKey)?.let { cached ->
                if (!cached.bitmap.isRecycled) {
                    return cached
                } else {
                    stripCache.remove(cacheKey)
                }
            }
        }

        val region = Rect(rect.x, rect.y, rect.x + rect.w, rect.y + rect.h)
        val bitmap = pack.decodeRegion(region, createLosslessDecodeOptions()) ?: return null
        val localRect = AtlasFrameRect(
            x = 0,
            y = 0,
            w = bitmap.width,
            h = bitmap.height,
            frames = rect.frames,
        )
        val strip = CachedStrip(
            bitmap = bitmap,
            imageBitmap = bitmap.asImageBitmap(),
            localRect = localRect,
        )
        synchronized(lock) {
            stripCache.put(cacheKey, strip)
        }
        return strip
    }

    private fun resolveFrameWithFallback(
        framesMap: Map<String, AtlasFrameRect>,
        entryKey: String,
        anim: AnimType,
    ): Pair<String, AtlasFrameRect?> {
        framesMap[entryKey]?.let { return entryKey to it }

        // 1. Face style fallbacks (e.g. gentle -> soft, cat_eye -> sharp on classic 3-face packs)
        if (entryKey.startsWith("02_face/")) {
            for (face in FaceType.entries) {
                val prefix = "02_face/${face.key}_"
                if (entryKey.startsWith(prefix) && face.fallbackKey != face.key) {
                    val altKey = entryKey.replaceFirst(prefix, "02_face/${face.fallbackKey}_")
                    framesMap[altKey]?.let { return altKey to it }
                }
            }
        }

        // 2. Hair style fallbacks (e.g. new hairstyles on packs that only have the 6 classic styles)
        if (entryKey.startsWith("06_hair/")) {
            val newHairs = listOf(HairStyle.MESSY_BUN, HairStyle.WOLF_CUT, HairStyle.SIDE_BRAID, HairStyle.UNDERCUT)
            for (h in newHairs) {
                val prefix = "06_hair/${h.key}_"
                if (entryKey.startsWith(prefix)) {
                    val altKey = entryKey.replaceFirst(prefix, "06_hair/bob_")
                    framesMap[altKey]?.let { return altKey to it }
                }
            }
        }

        // 3. Animation suffix fallbacks
        val fallbackSuffix = when (anim) {
            AnimType.THROWN, AnimType.RESIST_DISMISS -> "_dragged"
            AnimType.LAND_MATTRESS -> "_jump"
            AnimType.READ_BOOK, AnimType.STUDY -> "_work"
            AnimType.DISMISS_LONELY -> "_sad"
            AnimType.DISMISS_HAPPY -> "_happy"
            else -> null
        }
        if (fallbackSuffix != null) {
            val fallbackKey = entryKey.replace("_${anim.key}", fallbackSuffix)
            framesMap[fallbackKey]?.let { return fallbackKey to it }
        }
        return entryKey to null
    }

    fun clear() {
        val decodersToRecycle: List<AtlasPackIndex>
        synchronized(lock) {
            decodersToRecycle = packIndexMap.values.toList()
            packIndexMap.clear()
            stripCache.evictAll()
            thumbnailCache.evictAll()
            activeBodyKey = null
        }
        for (pack in decodersToRecycle) {
            pack.recycleDecoder()
        }
    }

    private fun getOrLoadPackIndex(packName: String): AtlasPackIndex? {
        synchronized(lock) {
            packIndexMap[packName]?.let { cached ->
                if (!cached.decoder.isRecycled) {
                    return cached
                } else {
                    packIndexMap.remove(packName)
                }
            }
        }

        val jsonText = readAssetText("$DIST_DIR/$packName.json") ?: return null
        val pngBytes = readAssetBytes("$DIST_DIR/$packName.png") ?: return null
        val decoder = createRegionDecoder(pngBytes) ?: return null

        val manifest = getManifest()
        val defaultFrameW = manifest?.frameWidth ?: DEFAULT_FRAME_SIZE
        val defaultFrameH = manifest?.frameHeight ?: DEFAULT_FRAME_SIZE
        val framesMap = parseAtlasMapJson(
            raw = jsonText,
            pngWidth = decoder.width,
            pngHeight = decoder.height,
            defaultFrameW = defaultFrameW,
            defaultFrameH = defaultFrameH,
        )
        if (framesMap.isEmpty()) {
            runCatching { decoder.recycle() }
            return null
        }

        val packIndex = AtlasPackIndex(
            packName = packName,
            decoder = decoder,
            framesMap = framesMap,
        )
        synchronized(lock) {
            packIndexMap[packName] = packIndex
        }
        Log.d(
            TAG,
            "Indexed HD atlas '$packName.png' (${decoder.width}x${decoder.height}, ${framesMap.size} entries)",
        )
        return packIndex
    }

    private fun createRegionDecoder(pngBytes: ByteArray): BitmapRegionDecoder? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                BitmapRegionDecoder.newInstance(pngBytes, 0, pngBytes.size)
            } else {
                @Suppress("DEPRECATION")
                BitmapRegionDecoder.newInstance(pngBytes, 0, pngBytes.size, false)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create BitmapRegionDecoder", e)
            null
        }
    }

    private fun createLosslessDecodeOptions(): BitmapFactory.Options = BitmapFactory.Options().apply {
        inScaled = false
        inDither = false
        inPreferredConfig = Bitmap.Config.ARGB_8888
        inPremultiplied = true
    }

    private fun extractBodyKeyFromPackName(packName: String): String? = when {
        packName.startsWith("base_") -> packName.removePrefix("base_")
        packName.startsWith("lifestyle_") -> packName.removePrefix("lifestyle_")
        packName.startsWith(ModularCharacterConfig.VN_OUTFITS_ATLAS_PREFIX) ->
            packName.removePrefix(ModularCharacterConfig.VN_OUTFITS_ATLAS_PREFIX)
        else -> null
    }

    private fun loadManifestFromAssets(): AtlasManifest? {
        val raw = readAssetText("$DIST_DIR/manifest.json") ?: return null
        return try {
            val root = JSONObject(raw)
            val filesObj = root.optJSONObject("files")
            val filesMap = mutableMapOf<String, ManifestFileInfo>()
            if (filesObj != null) {
                val keys = filesObj.keys()
                while (keys.hasNext()) {
                    val fileName = keys.next()
                    val entry = filesObj.optJSONObject(fileName) ?: continue
                    filesMap[fileName] = ManifestFileInfo(
                        sha256 = entry.optString("sha256"),
                        bytes = entry.optInt("bytes"),
                    )
                }
            }
            AtlasManifest(
                version = root.optString("version", "3.0-hd-96"),
                frameWidth = root.optInt("frame_w", DEFAULT_FRAME_SIZE).coerceAtLeast(1),
                frameHeight = root.optInt("frame_h", DEFAULT_FRAME_SIZE).coerceAtLeast(1),
                buildTime = root.optString("build_time", ""),
                files = filesMap,
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse dist/manifest.json", e)
            null
        }
    }

    /**
     * Parses atlas JSON frame rectangles and automatically aligns coordinate scale against the
     * actual PNG pixel dimensions (`decoder.width` / `decoder.height`) so both 1x (`vn_blankets_96`)
     * and 2x-upscaled (`base_*`, `lifestyle_*`, `vn_outfits_96_*`, `props_all`, `vn_props_96`)
     * sheets slice exact `96x96` pixel frames dynamically.
     */
    private fun parseAtlasMapJson(
        raw: String,
        pngWidth: Int,
        pngHeight: Int,
        defaultFrameW: Int,
        defaultFrameH: Int,
    ): Map<String, AtlasFrameRect> {
        return try {
            val root = JSONObject(raw)
            val jsonFrameW = root.optInt("frame_w", defaultFrameW).coerceAtLeast(1)
            val jsonFrameH = root.optInt("frame_h", defaultFrameH).coerceAtLeast(1)
            val framesRoot = root.optJSONObject("frames") ?: root
            val rawEntries = HashMap<String, AtlasFrameRect>(framesRoot.length())

            var maxJsonRight = 0
            var maxJsonBottom = 0

            val keys = framesRoot.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = framesRoot.optJSONObject(key) ?: continue
                val x = obj.optInt("x")
                val y = obj.optInt("y")
                val w = obj.optInt("w", jsonFrameW).coerceAtLeast(1)
                val h = obj.optInt("h", jsonFrameH).coerceAtLeast(1)
                val computedFrames = if (obj.has("frames")) {
                    obj.optInt("frames", 1).coerceAtLeast(1)
                } else {
                    (w / h).coerceAtLeast(1)
                }
                if (x + w > maxJsonRight) maxJsonRight = x + w
                if (y + h > maxJsonBottom) maxJsonBottom = y + h
                rawEntries[key] = AtlasFrameRect(x = x, y = y, w = w, h = h, frames = computedFrames)
            }

            if (rawEntries.isEmpty()) return emptyMap()

            val scaleX = if (maxJsonRight > 0 && pngWidth > maxJsonRight) {
                (pngWidth.toFloat() / maxJsonRight.toFloat()).roundToInt().coerceAtLeast(1)
            } else {
                1
            }
            val scaleY = if (maxJsonBottom > 0 && pngHeight > maxJsonBottom) {
                (pngHeight.toFloat() / maxJsonBottom.toFloat()).roundToInt().coerceAtLeast(1)
            } else {
                1
            }

            if (scaleX == 1 && scaleY == 1) {
                rawEntries
            } else {
                val scaled = HashMap<String, AtlasFrameRect>(rawEntries.size)
                for ((k, r) in rawEntries) {
                    scaled[k] = AtlasFrameRect(
                        x = r.x * scaleX,
                        y = r.y * scaleY,
                        w = r.w * scaleX,
                        h = r.h * scaleY,
                        frames = r.frames,
                    )
                }
                scaled
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse atlas map JSON", e)
            emptyMap()
        }
    }

    private fun readAssetBytes(assetPath: String): ByteArray? {
        return try {
            appContext.assets.open(assetPath).use { it.readBytes() }
        } catch (_: IOException) {
            null
        }
    }

    private fun readAssetText(assetPath: String): String? {
        return readAssetBytes(assetPath)?.toString(Charsets.UTF_8)
    }

    companion object {
        private const val TAG = "AtlasSpriteRepository"
        private const val DIST_DIR = "dist"
        private const val DEFAULT_FRAME_SIZE = 96
        private const val MAX_CACHED_THUMBNAILS = 80
    }
}
