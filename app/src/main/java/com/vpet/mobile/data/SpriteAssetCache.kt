package com.vpet.mobile.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.ModularRenderBundle
import com.vpet.mobile.model.SpriteStrip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Memory-safe LRU cache that pre-decodes 48x48 horizontal PNG spritesheet strips
 * from `assets/modular/` (and falls back to `assets/vper/` if modular layers are not yet bundled).
 *
 * Avoids all disk I/O during animation frame ticks.
 */
class SpriteAssetCache(private val appContext: Context) {

    private val lock = Any()

    private val stripCache = object : LruCache<String, SpriteStrip>(MAX_CACHED_STRIPS) {
        override fun entryRemoved(
            evicted: Boolean,
            key: String,
            oldValue: SpriteStrip,
            newValue: SpriteStrip?,
        ) {
            if (evicted && oldValue !== newValue) {
                oldValue.recycle()
            }
        }
    }

    suspend fun loadModularBundle(
        config: ModularCharacterConfig,
        anim: AnimType,
    ): ModularRenderBundle? = withContext(Dispatchers.IO) {
        val layerPaths = config.modularLayerPaths(anim)
        val loadedLayers = ArrayList<SpriteStrip>(layerPaths.size)

        for (path in layerPaths) {
            val strip = getOrLoadStrip(path)
            if (strip != null) {
                loadedLayers.add(strip)
            }
        }

        if (loadedLayers.isNotEmpty()) {
            val first = loadedLayers.first()
            return@withContext ModularRenderBundle(
                layers = loadedLayers,
                frameCount = loadedLayers.maxOf { it.frameCount },
                frameWidth = first.frameWidth,
                frameHeight = first.frameHeight,
                isModularMode = true,
            )
        }

        // Graceful fallback to bundled `assets/vper/` composite strip if `assets/modular/` isn't copied yet
        val fallbackStrip = getOrLoadStrip(config.legacyCompositePath(anim)) ?: return@withContext null
        ModularRenderBundle(
            layers = listOf(fallbackStrip),
            frameCount = fallbackStrip.frameCount,
            frameWidth = fallbackStrip.frameWidth,
            frameHeight = fallbackStrip.frameHeight,
            isModularMode = false,
        )
    }

    /**
     * Loads frame 0 of a modular item strip as a crisp thumbnail for the wardrobe grid.
     */
    suspend fun loadThumbnail(assetPath: String): ImageBitmap? = withContext(Dispatchers.IO) {
        getOrLoadStrip(assetPath)?.frames?.firstOrNull()
    }

    fun clear() {
        synchronized(lock) {
            val snapshot = stripCache.snapshot()
            stripCache.evictAll()
            snapshot.values.forEach { it.recycle() }
        }
    }

    private fun getOrLoadStrip(assetPath: String): SpriteStrip? {
        synchronized(lock) {
            stripCache.get(assetPath)?.let { cached ->
                if (cached.bitmaps.none { it.isRecycled }) {
                    return cached
                } else {
                    stripCache.remove(assetPath)
                }
            }
        }

        val bytes = try {
            appContext.assets.open(assetPath).use { it.readBytes() }
        } catch (_: IOException) {
            return null
        }

        val decoded = decodeHorizontalStrip(assetPath, bytes) ?: return null
        synchronized(lock) {
            stripCache.put(assetPath, decoded)
        }
        return decoded
    }

    private fun decodeHorizontalStrip(assetPath: String, bytes: ByteArray): SpriteStrip? {
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inPremultiplied = true
        }
        val full = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        return try {
            val frameHeight = full.height.coerceAtLeast(1)
            val frameWidth = if (frameHeight == 48) 48 else frameHeight
            val frameCount = (full.width / frameWidth).coerceAtLeast(1)

            val frames = ArrayList<Bitmap>(frameCount)
            for (i in 0 until frameCount) {
                val x = i * frameWidth
                val sliceW = (full.width - x).coerceAtMost(frameWidth)
                if (sliceW > 0) {
                    frames.add(Bitmap.createBitmap(full, x, 0, sliceW, frameHeight))
                }
            }
            if (frames.isEmpty()) return null
            SpriteStrip(
                assetPath = assetPath,
                bitmaps = frames,
                frameWidth = frameWidth,
                frameHeight = frameHeight,
            )
        } finally {
            if (!full.isRecycled) full.recycle()
        }
    }

    companion object {
        private const val MAX_CACHED_STRIPS = 64
    }
}
