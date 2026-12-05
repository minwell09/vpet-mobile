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
import com.vpet.mobile.model.LayerSlot
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.ModularRenderBundle
import com.vpet.mobile.model.PropStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException

data class CatgirlAnimMeta(
    val id: String,
    val animation: String,
    val frameWidth: Int,
    val frameHeight: Int,
    val frameCount: Int,
    val fps: Int,
    val spritesheet: String,
)

data class AtlasManifest(
    val name: String,
    val version: String,
    val frameWidth: Int,
    val frameHeight: Int,
    val fps: Int,
    val animations: Map<String, CatgirlAnimMeta>,
)

private class CachedSheet(
    val bitmap: Bitmap,
    val imageBitmap: ImageBitmap,
    val rect: AtlasFrameRect,
)

/**
 * Loads the pre-rendered 96x96 Catgirl v3 spritesheets from `assets/catgirl/`:
 * - `catgirl/manifest.json`
 * - `catgirl/exports/catgirl_<anim>_sheet.png` (horizontal strip, 14–24 frames @ 12 FPS)
 * - `catgirl/exports/bg_cafe_360x800.png` (stage background)
 *
 * Uses lossless `ARGB_8888` decoding (`inScaled = false`, `inDither = false`) cached inside
 * a bounded [LruCache].
 */
class AtlasSpriteRepository(private val appContext: Context) {

    private val lock = Any()

    private val sheetCacheKbLimit: Int =
        ((Runtime.getRuntime().maxMemory() / 8L) / 1024L).toInt().coerceIn(8 * 1024, 32 * 1024)

    private val sheetCache = object : LruCache<String, CachedSheet>(sheetCacheKbLimit) {
        override fun sizeOf(key: String, value: CachedSheet): Int {
            return (value.bitmap.allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    @Volatile
    private var cachedManifest: AtlasManifest? = null

    @Volatile
    private var cachedBackdrop: ImageBitmap? = null

    fun getManifest(): AtlasManifest? {
        cachedManifest?.let { return it }
        val loaded = loadManifestFromAssets() ?: return null
        cachedManifest = loaded
        return loaded
    }

    fun getAvailableBodyTypes(): Set<BodyType> = setOf(BodyType.STANDARD)

    fun evictOtherBodyTypes(keepBodyType: BodyType) {
        // No-op while character customization is disabled.
    }

    suspend fun loadCafeBackdrop(): ImageBitmap? = withContext(Dispatchers.IO) {
        cachedBackdrop?.let { return@withContext it }
        val pngBytes = readAssetBytes("$CATGIRL_DIR/$CAFE_BACKDROP_RELATIVE_PATH") ?: return@withContext null
        val bmp = BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size, createLosslessDecodeOptions())
            ?: return@withContext null
        val img = bmp.asImageBitmap()
        cachedBackdrop = img
        img
    }

    suspend fun loadCatgirlBundle(anim: AnimType): ModularRenderBundle? = withContext(Dispatchers.IO) {
        val manifest = getManifest()
        val meta = manifest?.animations?.get(anim.key)
        val sheetRelPath = meta?.spritesheet ?: anim.sheetRelativePath
        val frameW = meta?.frameWidth ?: DEFAULT_FRAME_SIZE
        val frameH = meta?.frameHeight ?: DEFAULT_FRAME_SIZE
        val expectedFrames = meta?.frameCount ?: anim.frameCount

        val cached = getOrDecodeSheet(
            animKey = anim.key,
            assetPath = "$CATGIRL_DIR/$sheetRelPath",
            frameW = frameW,
            frameH = frameH,
            expectedFrames = expectedFrames,
        ) ?: return@withContext null

        val layer = AtlasLayerDrawable(
            slot = LayerSlot.BODY,
            packName = ModularCharacterConfig.CATGIRL_PACK_NAME,
            entryKey = anim.key,
            atlasBitmap = cached.imageBitmap,
            rect = cached.rect,
        )

        ModularRenderBundle(
            layers = listOf(layer),
            frameCount = cached.rect.frames,
            frameWidth = cached.rect.frameWidth,
            frameHeight = cached.rect.frameHeight,
            isModularMode = false,
        )
    }

    suspend fun loadModularBundle(
        config: ModularCharacterConfig,
        anim: AnimType,
        propOverride: PropStyle? = null,
        customVnPropId: String? = null,
        equippedBlanketId: String? = null,
    ): ModularRenderBundle? = loadCatgirlBundle(anim)

    suspend fun loadThumbnail(packName: String, entryKey: String): AtlasThumbnail? = null

    fun clear() {
        synchronized(lock) {
            sheetCache.evictAll()
        }
        cachedBackdrop = null
    }

    private fun getOrDecodeSheet(
        animKey: String,
        assetPath: String,
        frameW: Int,
        frameH: Int,
        expectedFrames: Int,
    ): CachedSheet? {
        synchronized(lock) {
            sheetCache.get(animKey)?.let { cached ->
                if (!cached.bitmap.isRecycled) {
                    return cached
                } else {
                    sheetCache.remove(animKey)
                }
            }
        }

        val pngBytes = readAssetBytes(assetPath)
        if (pngBytes == null) {
            Log.w(TAG, "Missing spritesheet asset: $assetPath")
            return null
        }

        val bitmap = BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size, createLosslessDecodeOptions())
        if (bitmap == null) {
            Log.w(TAG, "Failed to decode spritesheet asset: $assetPath")
            return null
        }

        val actualFrames = if (frameW > 0 && bitmap.width >= frameW) {
            (bitmap.width / frameW).coerceAtLeast(1)
        } else {
            expectedFrames.coerceAtLeast(1)
        }

        val rect = AtlasFrameRect(
            x = 0,
            y = 0,
            w = bitmap.width,
            h = bitmap.height.coerceAtMost(frameH).coerceAtLeast(1),
            frames = actualFrames,
        )
        val sheet = CachedSheet(
            bitmap = bitmap,
            imageBitmap = bitmap.asImageBitmap(),
            rect = rect,
        )
        synchronized(lock) {
            sheetCache.put(animKey, sheet)
        }
        Log.d(
            TAG,
            "Loaded catgirl sheet '$animKey' (${bitmap.width}x${bitmap.height}, frames=$actualFrames)",
        )
        return sheet
    }

    private fun createLosslessDecodeOptions(): BitmapFactory.Options = BitmapFactory.Options().apply {
        inScaled = false
        inDither = false
        inPreferredConfig = Bitmap.Config.ARGB_8888
        inPremultiplied = true
    }

    private fun loadManifestFromAssets(): AtlasManifest? {
        val raw = readAssetText("$CATGIRL_DIR/manifest.json") ?: return null
        return try {
            val root = JSONObject(raw)
            val mobileSpec = root.optJSONObject("mobile_spec")
            val canvasArr = mobileSpec?.optJSONArray("canvas")
            val defaultW = canvasArr?.optInt(0, DEFAULT_FRAME_SIZE) ?: DEFAULT_FRAME_SIZE
            val defaultH = canvasArr?.optInt(1, DEFAULT_FRAME_SIZE) ?: DEFAULT_FRAME_SIZE
            val defaultFps = mobileSpec?.optInt("fps", DEFAULT_FPS) ?: DEFAULT_FPS

            val animsMap = mutableMapOf<String, CatgirlAnimMeta>()
            val assetsArr = root.optJSONArray("assets")
            if (assetsArr != null) {
                for (i in 0 until assetsArr.length()) {
                    val obj = assetsArr.optJSONObject(i) ?: continue
                    val animKey = obj.optString("animation")
                    val sheet = obj.optString("spritesheet")
                    if (animKey.isBlank() || sheet.isBlank()) continue
                    val resArr = obj.optJSONArray("resolution")
                    val w = resArr?.optInt(0, defaultW) ?: defaultW
                    val h = resArr?.optInt(1, defaultH) ?: defaultH
                    animsMap[animKey] = CatgirlAnimMeta(
                        id = obj.optString("id", "catgirl_$animKey"),
                        animation = animKey,
                        frameWidth = w.coerceAtLeast(1),
                        frameHeight = h.coerceAtLeast(1),
                        frameCount = obj.optInt("frame_count", 24).coerceAtLeast(1),
                        fps = obj.optInt("fps", defaultFps).coerceIn(1, 30),
                        spritesheet = sheet,
                    )
                }
            }

            AtlasManifest(
                name = root.optString("name", "agent-pet-catgirl-128"),
                version = root.optString("version", "v3.10.0"),
                frameWidth = defaultW.coerceAtLeast(1),
                frameHeight = defaultH.coerceAtLeast(1),
                fps = defaultFps.coerceIn(1, 30),
                animations = animsMap,
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse catgirl/manifest.json", e)
            null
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
        private const val CATGIRL_DIR = "catgirl"
        private const val CAFE_BACKDROP_RELATIVE_PATH = "exports/bg_cafe_360x800.png"
        private const val DEFAULT_FRAME_SIZE = 128
        private const val DEFAULT_FPS = 12
    }
}
