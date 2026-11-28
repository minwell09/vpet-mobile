package com.vpet.mobile.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.documentfile.provider.DocumentFile
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.CharacterConfig
import com.vpet.mobile.model.SpriteLoadState
import com.vpet.mobile.model.SpriteSheetFrames
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Loads horizontal pixel-art spritesheets from either:
 *  1) Bundled `assets/vper/` (default), OR
 *  2) A user-selected external `vper` directory via Storage Access Framework (SAF).
 *
 * Uses a small LRU cache (max 6 sheets) and automatically recycles evicted bitmaps
 * to keep memory usage tiny when switching between character variants.
 */
class SpriteRepository(private val appContext: Context) {

    private val cacheLock = Any()

    // Small LRU cache (6 active spritesheets max) to prevent RAM bloat
    private val sheetCache = object : LruCache<String, SpriteSheetFrames>(MAX_CACHED_SHEETS) {
        override fun entryRemoved(
            evicted: Boolean,
            key: String,
            oldValue: SpriteSheetFrames,
            newValue: SpriteSheetFrames?,
        ) {
            if (evicted && oldValue !== newValue) {
                oldValue.recycle()
            }
        }
    }

    @Volatile
    private var externalTreeUri: Uri? = null

    @Volatile
    private var externalFileIndex: Map<String, Uri> = emptyMap()

    @Volatile
    private var bundledFileIndex: Map<String, String>? = null

    suspend fun setExternalFolder(uri: Uri?): String? = withContext(Dispatchers.IO) {
        clearCache()
        externalTreeUri = uri
        if (uri == null) {
            externalFileIndex = emptyMap()
            return@withContext null
        }
        val rootDoc = DocumentFile.fromTreeUri(appContext, uri)
        if (rootDoc == null || !rootDoc.isDirectory) {
            externalTreeUri = null
            externalFileIndex = emptyMap()
            return@withContext null
        }
        val index = mutableMapOf<String, Uri>()
        scanDocumentTree(rootDoc, index, depth = 0)
        externalFileIndex = index
        rootDoc.name ?: uri.lastPathSegment ?: "External vper"
    }

    suspend fun loadSpriteSheet(config: CharacterConfig): SpriteLoadState =
        withContext(Dispatchers.IO) {
            val fileName = config.spritesheetFileName()
            val cacheKey = "${externalTreeUri?.toString() ?: "assets"}::$fileName"

            synchronized(cacheLock) {
                sheetCache.get(cacheKey)?.let { cached ->
                    if (cached.bitmaps.none { it.isRecycled }) {
                        return@withContext SpriteLoadState.Ready(cached, config.animType)
                    } else {
                        sheetCache.remove(cacheKey)
                    }
                }
            }

            try {
                val pngBytes = readPngBytes(config, fileName)
                    ?: return@withContext SpriteLoadState.Missing(fileName)

                val decoded = decodeHorizontalStrip(fileName, pngBytes)
                    ?: return@withContext SpriteLoadState.Error("Không thể giải mã ảnh PNG: $fileName")

                synchronized(cacheLock) {
                    sheetCache.put(cacheKey, decoded)
                }
                SpriteLoadState.Ready(decoded, config.animType)
            } catch (e: Exception) {
                SpriteLoadState.Error(e.localizedMessage ?: "Lỗi tải spritesheet")
            }
        }

    suspend fun findAvailableAnimations(config: CharacterConfig): Set<AnimType> =
        withContext(Dispatchers.IO) {
            val existingNames: Set<String> = if (externalTreeUri != null) {
                externalFileIndex.keys
            } else {
                getOrBuildBundledIndex().keys
            }
            AnimType.entries.filter { anim ->
                val expected = config.copy(animType = anim).spritesheetFileName()
                expected in existingNames
            }.toSet()
        }

    fun clearCache() {
        synchronized(cacheLock) {
            val snapshot = sheetCache.snapshot()
            sheetCache.evictAll()
            snapshot.values.forEach { it.recycle() }
        }
    }

    private fun readPngBytes(config: CharacterConfig, fileName: String): ByteArray? {
        if (externalTreeUri != null) {
            val targetUri = externalFileIndex[fileName] ?: return null
            return appContext.contentResolver.openInputStream(targetUri)?.use { it.readBytes() }
        }

        val assetIndex = getOrBuildBundledIndex()
        val exactPath = assetIndex[fileName]
        if (exactPath != null) {
            return openAssetBytes(exactPath)
        }

        // Direct fallback paths in case assets were placed in flat or skin-tone folders
        val skin = config.skinTone.key
        val candidatePaths = listOf(
            "$ASSET_ROOT/animations/spritesheets/$skin/$fileName",
            "$ASSET_ROOT/$skin/$fileName",
            "$ASSET_ROOT/$fileName",
        )
        for (path in candidatePaths) {
            val bytes = openAssetBytes(path)
            if (bytes != null) return bytes
        }
        return null
    }

    private fun openAssetBytes(assetPath: String): ByteArray? = try {
        appContext.assets.open(assetPath).use { it.readBytes() }
    } catch (_: IOException) {
        null
    }

    private fun getOrBuildBundledIndex(): Map<String, String> {
        bundledFileIndex?.let { return it }
        val index = mutableMapOf<String, String>()
        scanAssetsDir(ASSET_ROOT, index)
        bundledFileIndex = index
        return index
    }

    private fun scanAssetsDir(path: String, out: MutableMap<String, String>) {
        val children = try {
            appContext.assets.list(path) ?: return
        } catch (_: IOException) {
            return
        }
        for (child in children) {
            val fullPath = if (path.isEmpty()) child else "$path/$child"
            if (child.endsWith(".png", ignoreCase = true)) {
                out[child] = fullPath
            } else if (!child.contains('.')) {
                scanAssetsDir(fullPath, out)
            }
        }
    }

    private fun scanDocumentTree(
        dir: DocumentFile,
        out: MutableMap<String, Uri>,
        depth: Int,
    ) {
        if (depth > 5) return
        for (child in dir.listFiles()) {
            val name = child.name ?: continue
            if (child.isDirectory) {
                scanDocumentTree(child, out, depth + 1)
            } else if (name.endsWith(".png", ignoreCase = true)) {
                out[name] = child.uri
            }
        }
    }

    private fun decodeHorizontalStrip(fileName: String, bytes: ByteArray): SpriteSheetFrames? {
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inPremultiplied = true
        }
        val strip = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        return try {
            val frameHeight = strip.height.coerceAtLeast(1)
            val frameCount = (strip.width / frameHeight).coerceAtLeast(1)
            val frameWidth = if (strip.width >= frameHeight) frameHeight else strip.width

            val frames = ArrayList<Bitmap>(frameCount)
            for (i in 0 until frameCount) {
                val x = i * frameWidth
                val sliceW = (strip.width - x).coerceAtMost(frameWidth)
                if (sliceW > 0) {
                    frames.add(Bitmap.createBitmap(strip, x, 0, sliceW, frameHeight))
                }
            }
            if (frames.isEmpty()) return null
            SpriteSheetFrames(
                fileName = fileName,
                bitmaps = frames,
                rawPngBytes = bytes,
                frameWidth = frameWidth,
                frameHeight = frameHeight,
            )
        } finally {
            if (!strip.isRecycled) {
                strip.recycle()
            }
        }
    }

    companion object {
        private const val ASSET_ROOT = "vper"
        private const val MAX_CACHED_SHEETS = 6
    }
}
