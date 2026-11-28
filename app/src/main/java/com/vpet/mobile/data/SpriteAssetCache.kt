package com.vpet.mobile.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.vpet.mobile.model.SpriteStrip
import java.io.IOException

/**
 * Pure LRU cache for decoded 48x48 modular PNG spritesheet strips.
 * Automatically recycles evicted Bitmaps so memory stays bounded.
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

    fun getOrLoadStrip(assetPath: String): SpriteStrip? {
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

    fun clear() {
        synchronized(lock) {
            val snapshot = stripCache.snapshot()
            stripCache.evictAll()
            snapshot.values.forEach { it.recycle() }
        }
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
        private const val MAX_CACHED_STRIPS = 96
    }
}
