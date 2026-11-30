package com.vpet.mobile.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.vpet.mobile.ui.theme.CozyColors
import org.json.JSONObject
import kotlin.math.min
import kotlin.math.roundToInt

data class UiIconRect(
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int,
)

data class LoadedUiIconPack(
    val sha256: String,
    val bitmap: ImageBitmap,
    val icons: Map<String, UiIconRect>,
)

/**
 * Loads and caches the standalone custom UI pixel icon pack from `assets/ui_icons/`:
 * - `ui_icons/ui_manifest.json` (version & sha256 cache key)
 * - `ui_icons/ui_icons.png`
 * - `ui_icons/ui_icons.json`
 *
 * Thread-safe singleton cache keyed by manifest `sha256` with safe fallback if missing.
 */
object UiPixelIconRepository {
    private const val TAG = "UiPixelIconRepository"
    private const val UI_ICONS_DIR = "ui_icons"

    private val lock = Any()

    @Volatile
    private var cachedPack: LoadedUiIconPack? = null

    fun getPack(context: Context): LoadedUiIconPack? {
        cachedPack?.let { return it }
        synchronized(lock) {
            cachedPack?.let { return it }
            val loaded = loadFromAssets(context.applicationContext)
            cachedPack = loaded
            return loaded
        }
    }

    private fun loadFromAssets(appContext: Context): LoadedUiIconPack? {
        return try {
            val manifestRaw = appContext.assets.open("$UI_ICONS_DIR/ui_manifest.json").use {
                it.readBytes().toString(Charsets.UTF_8)
            }
            val manifestObj = JSONObject(manifestRaw)
            val filesObj = manifestObj.optJSONObject("files")
            val pngSha = filesObj?.optJSONObject("ui_icons.png")?.optString("sha256").orEmpty()
            val jsonSha = filesObj?.optJSONObject("ui_icons.json")?.optString("sha256").orEmpty()
            val cacheSha = "$pngSha:$jsonSha"

            val jsonRaw = appContext.assets.open("$UI_ICONS_DIR/ui_icons.json").use {
                it.readBytes().toString(Charsets.UTF_8)
            }
            val jsonObj = JSONObject(jsonRaw)
            val iconsObj = jsonObj.optJSONObject("icons") ?: jsonObj
            val iconMap = HashMap<String, UiIconRect>(iconsObj.length())
            val keys = iconsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val rect = iconsObj.optJSONObject(key) ?: continue
                iconMap[key] = UiIconRect(
                    x = rect.optInt("x"),
                    y = rect.optInt("y"),
                    w = rect.optInt("w", 32).coerceAtLeast(1),
                    h = rect.optInt("h", 32).coerceAtLeast(1),
                )
            }

            val pngBytes = appContext.assets.open("$UI_ICONS_DIR/ui_icons.png").use { it.readBytes() }
            val opts = BitmapFactory.Options().apply {
                inScaled = false
                inDither = false
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inPremultiplied = true
            }
            val bmp = BitmapFactory.decodeByteArray(pngBytes, 0, pngBytes.size, opts) ?: return null
            Log.d(TAG, "Loaded ui_icons HD pack (${iconMap.size} icons, ${bmp.width}x${bmp.height}, sha=${cacheSha.take(12)})")
            LoadedUiIconPack(
                sha256 = cacheSha,
                bitmap = bmp.asImageBitmap(),
                icons = iconMap,
            )
        } catch (e: Exception) {
            Log.w(TAG, "ui_icons pack unavailable; using crisp vector fallback", e)
            null
        }
    }
}

/**
 * Renders a crisp custom pixel UI icon (`FilterQuality.None`) from `ui_icons/ui_icons.png`,
 * falling back to a clean vector mark if the icon asset is unavailable.
 */
@Composable
fun PixelIcon(
    name: String,
    modifier: Modifier = Modifier.size(16.dp),
    fallbackTint: Color = CozyColors.TextPrimary,
) {
    val context = LocalContext.current
    val pack = remember(context) { UiPixelIconRepository.getPack(context) }
    val rect = pack?.icons?.get(name)
    val srcOffset = remember(rect) { if (rect != null) IntOffset(rect.x, rect.y) else IntOffset.Zero }
    val srcSize = remember(rect) { if (rect != null) IntSize(rect.w, rect.h) else IntSize.Zero }

    Canvas(modifier = modifier) {
        if (pack != null && rect != null) {
            val scale = min(size.width / rect.w.toFloat(), size.height / rect.h.toFloat())
            val dstW = (rect.w * scale).roundToInt().coerceAtLeast(1)
            val dstH = (rect.h * scale).roundToInt().coerceAtLeast(1)
            val dstX = ((size.width - dstW) / 2f).roundToInt()
            val dstY = ((size.height - dstH) / 2f).roundToInt()
            drawImage(
                image = pack.bitmap,
                srcOffset = srcOffset,
                srcSize = srcSize,
                dstOffset = IntOffset(dstX, dstY),
                dstSize = IntSize(dstW, dstH),
                filterQuality = FilterQuality.None,
            )
        } else {
            // Clean minimal vector fallback if icon sheet is unavailable
            val pad = size.minDimension * 0.22f
            val stroke = (size.minDimension * 0.14f).coerceAtLeast(1.5f)
            when (name) {
                "ic_close_x" -> {
                    drawLine(fallbackTint, Offset(pad, pad), Offset(size.width - pad, size.height - pad), stroke, StrokeCap.Round)
                    drawLine(fallbackTint, Offset(size.width - pad, pad), Offset(pad, size.height - pad), stroke, StrokeCap.Round)
                }
                "ic_check_done" -> {
                    drawLine(fallbackTint, Offset(pad, size.height * 0.54f), Offset(size.width * 0.44f, size.height - pad), stroke, StrokeCap.Round)
                    drawLine(fallbackTint, Offset(size.width * 0.44f, size.height - pad), Offset(size.width - pad, pad), stroke, StrokeCap.Round)
                }
                else -> {
                    drawCircle(
                        color = fallbackTint.copy(alpha = 0.85f),
                        radius = size.minDimension * 0.32f,
                        center = Offset(size.width / 2f, size.height / 2f),
                    )
                }
            }
        }
    }
}
