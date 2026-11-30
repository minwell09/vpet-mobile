package com.vpet.mobile.ui.components

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap

private const val MAX_CROPPED_CACHE_ENTRIES = 256

private val croppedBitmapCache = object : LruCache<Int, ImageBitmap>(MAX_CROPPED_CACHE_ENTRIES) {}

/**
 * Detects the tight non-transparent pixel bounding box (`alpha > 0`) of [bitmap]
 * and returns a tightly cropped [ImageBitmap], cached in memory by identity hash.
 */
fun cropToVisibleBounds(bitmap: ImageBitmap): ImageBitmap {
    val cacheKey = System.identityHashCode(bitmap)
    synchronized(croppedBitmapCache) {
        croppedBitmapCache.get(cacheKey)?.let { return it }
    }
    val cropped = cropAndroidBitmapToVisibleBounds(bitmap.asAndroidBitmap())?.asImageBitmap() ?: bitmap
    synchronized(croppedBitmapCache) {
        croppedBitmapCache.put(cacheKey, cropped)
    }
    return cropped
}

/**
 * Slices a frame (`x, y, frameWidth, frameHeight`) from an atlas [Bitmap] and crops it to its
 * tight non-transparent pixel bounding box (`alpha > 0`) so small 48x48 sprites fill icon boxes cleanly.
 */
fun cropAtlasFrameToVisibleBounds(
    atlasBitmap: Bitmap,
    x: Int,
    y: Int,
    frameWidth: Int,
    frameHeight: Int,
): ImageBitmap? {
    if (atlasBitmap.isRecycled) return null
    val safeX = x.coerceIn(0, (atlasBitmap.width - 1).coerceAtLeast(0))
    val safeY = y.coerceIn(0, (atlasBitmap.height - 1).coerceAtLeast(0))
    val safeW = frameWidth.coerceAtMost(atlasBitmap.width - safeX).coerceAtLeast(1)
    val safeH = frameHeight.coerceAtMost(atlasBitmap.height - safeY).coerceAtLeast(1)

    val pixels = IntArray(safeW * safeH)
    atlasBitmap.getPixels(pixels, 0, safeW, safeX, safeY, safeW, safeH)

    var minX = safeW
    var minY = safeH
    var maxX = -1
    var maxY = -1

    for (py in 0 until safeH) {
        val rowOffset = py * safeW
        for (px in 0 until safeW) {
            val alpha = (pixels[rowOffset + px] ushr 24) and 0xFF
            if (alpha > 0) {
                if (px < minX) minX = px
                if (px > maxX) maxX = px
                if (py < minY) minY = py
                if (py > maxY) maxY = py
            }
        }
    }

    if (maxX < minX || maxY < minY) {
        return Bitmap.createBitmap(atlasBitmap, safeX, safeY, safeW, safeH).asImageBitmap()
    }

    val cropW = (maxX - minX + 1).coerceAtLeast(1)
    val cropH = (maxY - minY + 1).coerceAtLeast(1)
    return Bitmap.createBitmap(atlasBitmap, safeX + minX, safeY + minY, cropW, cropH).asImageBitmap()
}

private fun cropAndroidBitmapToVisibleBounds(source: Bitmap): Bitmap? {
    if (source.isRecycled || source.width <= 0 || source.height <= 0) return null
    val w = source.width
    val h = source.height
    val pixels = IntArray(w * h)
    source.getPixels(pixels, 0, w, 0, 0, w, h)

    var minX = w
    var minY = h
    var maxX = -1
    var maxY = -1

    for (py in 0 until h) {
        val rowOffset = py * w
        for (px in 0 until w) {
            val alpha = (pixels[rowOffset + px] ushr 24) and 0xFF
            if (alpha > 0) {
                if (px < minX) minX = px
                if (px > maxX) maxX = px
                if (py < minY) minY = py
                if (py > maxY) maxY = py
            }
        }
    }

    if (maxX < minX || maxY < minY) return source
    val cropW = (maxX - minX + 1).coerceAtLeast(1)
    val cropH = (maxY - minY + 1).coerceAtLeast(1)
    if (minX == 0 && minY == 0 && cropW == w && cropH == h) return source
    return Bitmap.createBitmap(source, minX, minY, cropW, cropH)
}
