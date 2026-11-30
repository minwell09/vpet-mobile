package com.vpet.mobile.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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

data class ManifestFileInfo(
    val sha256: String,
    val bytes: Int,
)

data class AtlasManifest(
    val version: String,
    val buildTime: String,
    val files: Map<String, ManifestFileInfo>,
)

private class LoadedAtlasPack(
    val packName: String,
    val bitmap: Bitmap,
    val imageBitmap: ImageBitmap,
    val framesMap: Map<String, AtlasFrameRect>,
)

/**
 * Zero-allocation Texture Atlas repository reading split packs from `assets/dist/`:
 * - `manifest.json` (version & SHA-256 metadata)
 * - `base_{chibi|standard|tall}.{png,json}` (12 base animations, layers 01..08)
 * - `lifestyle_{chibi|standard|tall}.{png,json}` (work/eat/chill/watch_movie/heal animations, layers 01..08)
 * - `vn_outfits_{chibi|standard|tall}.{png,json}` (special outfits & hats across all 17 animations)
 * - `props_all.{png,json}` (built-in lifestyle props across all 3 body types)
 * - `vn_props_48.{png,json}` (48 consumable props + thumbnails across all 3 body types)
 *
 * Each PNG atlas is decoded once into an `ImageBitmap` and cached in `LruCache`.
 * Frame slicing happens directly on the GPU via `srcOffset`/`srcSize` in `Canvas.drawImage`.
 */
class AtlasSpriteRepository(private val appContext: Context) {

    private val lock = Any()
    private val packCache = LruCache<String, LoadedAtlasPack>(MAX_CACHED_ATLAS_PACKS)
    private val thumbnailCache = LruCache<String, AtlasThumbnail>(MAX_CACHED_THUMBNAILS)

    @Volatile
    private var cachedManifest: AtlasManifest? = null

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

    suspend fun loadModularBundle(
        config: ModularCharacterConfig,
        anim: AnimType,
        propOverride: PropStyle? = null,
        customVnPropId: String? = null,
        equippedBlanketId: String? = null,
    ): ModularRenderBundle? = withContext(Dispatchers.IO) {
        if (cachedManifest == null) {
            getManifest()?.let { m ->
                Log.d(TAG, "Loaded dist/manifest.json v${m.version} (${m.files.size} files, build=${m.buildTime})")
            }
        }

        val specs = config.atlasLayerSpecs(anim, propOverride, customVnPropId, equippedBlanketId)
        val drawables = ArrayList<AtlasLayerDrawable>(specs.size)

        for (spec in specs) {
            val pack = getOrLoadPack(spec.packName)
            if (pack == null) {
                Log.w(TAG, "Missing atlas pack: dist/${spec.packName}.{png,json}")
                continue
            }
            var (resolvedKey, rect) = resolveFrameWithFallback(pack.framesMap, spec.entryKey, anim)
            if (rect == null) {
                Log.w(TAG, "Missing atlas key '${spec.entryKey}' in pack '${spec.packName}'")
                continue
            }
            drawables.add(
                AtlasLayerDrawable(
                    slot = spec.slot,
                    packName = spec.packName,
                    entryKey = resolvedKey,
                    atlasBitmap = pack.imageBitmap,
                    rect = rect,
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
                "layers=${drawables.size}/${specs.size}, frames=$maxFrames, packs=[$packsUsed], " +
                "bodyRect=(${first.rect.x},${first.rect.y},${first.rect.w}x${first.rect.h})",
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
        val pack = getOrLoadPack(packName) ?: return@withContext null
        val (_, rect) = resolveFrameWithFallback(pack.framesMap, entryKey, AnimType.IDLE)
        if (rect == null) return@withContext null
        val cropped = cropAtlasFrameToVisibleBounds(
            atlasBitmap = pack.bitmap,
            x = rect.x,
            y = rect.y,
            frameWidth = rect.frameWidth,
            frameHeight = rect.frameHeight,
        )
        val thumb = AtlasThumbnail(
            atlasBitmap = pack.imageBitmap,
            x = rect.x,
            y = rect.y,
            frameWidth = rect.frameWidth,
            frameHeight = rect.frameHeight,
            croppedBitmap = cropped,
        )
        synchronized(lock) {
            thumbnailCache.put(cacheKey, thumb)
        }
        thumb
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
        synchronized(lock) {
            packCache.evictAll()
            thumbnailCache.evictAll()
        }
    }

    private fun getOrLoadPack(packName: String): LoadedAtlasPack? {
        synchronized(lock) {
            packCache.get(packName)?.let { cached ->
                if (!cached.bitmap.isRecycled) {
                    return cached
                } else {
                    packCache.remove(packName)
                }
            }
        }

        val jsonText = readAssetText("$DIST_DIR/$packName.json") ?: return null
        val framesMap = parseAtlasMapJson(jsonText)
        if (framesMap.isEmpty()) return null

        val pngBytes = readAssetBytes("$DIST_DIR/$packName.png") ?: return null
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inPremultiplied = true
        }
        val bitmap = BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size, opts) ?: return null
        val pack = LoadedAtlasPack(
            packName = packName,
            bitmap = bitmap,
            imageBitmap = bitmap.asImageBitmap(),
            framesMap = framesMap,
        )

        synchronized(lock) {
            packCache.put(packName, pack)
        }
        Log.d(
            TAG,
            "Decoded atlas '$packName.png' (${bitmap.width}x${bitmap.height}, ${framesMap.size} entries)",
        )
        return pack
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
                version = root.optString("version", "1.0"),
                buildTime = root.optString("build_time", ""),
                files = filesMap,
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse dist/manifest.json", e)
            null
        }
    }

    private fun parseAtlasMapJson(raw: String): Map<String, AtlasFrameRect> {
        return try {
            val root = JSONObject(raw)
            val framesRoot = root.optJSONObject("frames") ?: root
            val result = HashMap<String, AtlasFrameRect>(framesRoot.length())
            val keys = framesRoot.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = framesRoot.optJSONObject(key) ?: continue
                val w = obj.optInt("w", 48)
                val h = obj.optInt("h", 48).coerceAtLeast(1)
                val computedFrames = if (obj.has("frames")) {
                    obj.optInt("frames", 1).coerceAtLeast(1)
                } else {
                    (w / h).coerceAtLeast(1)
                }
                result[key] = AtlasFrameRect(
                    x = obj.optInt("x"),
                    y = obj.optInt("y"),
                    w = w,
                    h = h,
                    frames = computedFrames,
                )
            }
            result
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
        private const val MAX_CACHED_ATLAS_PACKS = 16
        private const val MAX_CACHED_THUMBNAILS = 256
    }
}
