package com.vpet.mobile.data

import android.content.Context
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.ModularRenderBundle
import com.vpet.mobile.model.PropStyle
import com.vpet.mobile.model.SpriteStrip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pure 9-layer Modular Paper Doll repository for `chibi`, `standard`, and `tall`.
 * No legacy composite fallback — all 3 body types load identically from `assets/modular/{body}/`,
 * including the 9th prop layer (`09_props`) for `work`, `eat`, and `chill` states.
 */
class SpriteRepository(appContext: Context) {

    private val cache = SpriteAssetCache(appContext)

    suspend fun loadModularBundle(
        config: ModularCharacterConfig,
        anim: AnimType,
        propOverride: PropStyle? = null,
    ): ModularRenderBundle? = withContext(Dispatchers.IO) {
        val layerPaths = config.modularLayerPaths(anim, propOverride)
        val loadedLayers = ArrayList<SpriteStrip>(layerPaths.size)

        for (path in layerPaths) {
            val strip = cache.getOrLoadStrip(path)
            if (strip != null) {
                loadedLayers.add(strip)
            } else {
                Log.w(TAG, "Missing modular layer asset: $path")
            }
        }

        if (loadedLayers.isEmpty()) return@withContext null

        val first = loadedLayers.first()
        Log.d(
            TAG,
            "Loaded ${loadedLayers.size}/${layerPaths.size} modular layers for " +
                "body=${config.bodyType.key}, anim=${anim.key}, frames=${loadedLayers.maxOf { it.frameCount }}",
        )
        ModularRenderBundle(
            layers = loadedLayers,
            frameCount = loadedLayers.maxOf { it.frameCount },
            frameWidth = first.frameWidth,
            frameHeight = first.frameHeight,
            isModularMode = true,
        )
    }

    suspend fun loadThumbnail(assetPath: String): ImageBitmap? = withContext(Dispatchers.IO) {
        cache.getOrLoadStrip(assetPath)?.frames?.firstOrNull()
    }

    fun clear() {
        cache.clear()
    }

    companion object {
        private const val TAG = "SpriteRepository"
    }
}
