package com.vpet.mobile.engine

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.vpet.mobile.model.SpriteSheetFrames
import com.vpet.mobile.ui.theme.StardewColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Pixel-perfect sprite animation engine powered by Kotlin Coroutines.
 *
 * Renders the character standing on a 16-bit pixel `grass_pedestal` inside a cozy
 * Stardew sky backdrop (or optional checkerboard), strictly using [FilterQuality.None]
 * (anti-aliasing disabled) so every pixel remains crisp at 6x-8x scale.
 */
@Composable
fun SpriteAnimationCanvas(
    sheet: SpriteSheetFrames,
    fps: Int,
    isPlaying: Boolean,
    scaleMultiplier: Int,
    useCheckerboard: Boolean,
    onFrameChanged: (currentIndex: Int, totalFrames: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    var currentFrame by remember(sheet.fileName) { mutableIntStateOf(0) }

    LaunchedEffect(sheet.fileName, sheet.frameCount) {
        currentFrame = 0
        onFrameChanged(0, sheet.frameCount)
    }

    LaunchedEffect(sheet.fileName, fps, isPlaying) {
        if (!isPlaying || sheet.frameCount <= 1) return@LaunchedEffect
        val frameDelayMs = (1000L / fps.coerceIn(1, 60)).coerceAtLeast(16L)
        while (true) {
            delay(frameDelayMs)
            currentFrame = (currentFrame + 1) % sheet.frameCount
            onFrameChanged(currentFrame, sheet.frameCount)
        }
    }

    val safeIndex = currentFrame.coerceIn(0, (sheet.frameCount - 1).coerceAtLeast(0))
    val currentBitmap = sheet.imageBitmaps.getOrNull(safeIndex)

    Canvas(modifier = modifier.fillMaxSize()) {
        if (useCheckerboard) {
            drawCheckerboardBackground(
                cellPx = 20f,
                colorA = Color(0xFFB5D8C7),
                colorB = Color(0xFFA0C9B6),
            )
        } else {
            drawCozySkyBackdrop()
        }

        val scale = scaleMultiplier.coerceIn(1, 12)
        val maxSide = (minOf(size.width, size.height) * 0.72f).roundToInt()
        val desiredSide = (sheet.frameWidth * scale * density * 0.45f).roundToInt()
            .coerceAtMost(maxSide)
            .coerceAtLeast(sheet.frameWidth)
        val snappedScale = (desiredSide / sheet.frameWidth).coerceAtLeast(1)
        val dstW = sheet.frameWidth * snappedScale
        val dstH = sheet.frameHeight * snappedScale

        val spriteLeft = ((size.width - dstW) / 2f).roundToInt()
        val spriteTop = ((size.height - dstH) / 2f - 8f * density).roundToInt()
        val pedestalTopY = (spriteTop + dstH - snappedScale * 2).toFloat()

        // 16-bit Grass & Dirt Pedestal under the character's feet
        drawGrassPedestal(
            centerX = size.width / 2f,
            topY = pedestalTopY,
            width = (dstW * 0.92f).coerceAtLeast(80f),
            pixelUnit = snappedScale.toFloat().coerceAtLeast(3f),
        )

        if (currentBitmap != null) {
            drawImage(
                image = currentBitmap,
                dstOffset = IntOffset(spriteLeft, spriteTop),
                dstSize = IntSize(dstW, dstH),
                filterQuality = FilterQuality.None, // Strictly disable anti-aliasing
            )
        }
    }
}

private fun DrawScope.drawCozySkyBackdrop() {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(StardewColors.SkyTop, StardewColors.SkyBottom),
        ),
    )
    // Subtle 16-bit blocky clouds
    val p = (size.width / 40f).coerceAtLeast(4f)
    drawPixelCloud(x = size.width * 0.12f, y = size.height * 0.18f, p = p)
    drawPixelCloud(x = size.width * 0.68f, y = size.height * 0.24f, p = p * 0.85f)
}

private fun DrawScope.drawPixelCloud(x: Float, y: Float, p: Float) {
    val c = StardewColors.CloudWhite.copy(alpha = 0.72f)
    drawRect(c, topLeft = Offset(x + p, y), size = Size(p * 4f, p))
    drawRect(c, topLeft = Offset(x, y + p), size = Size(p * 6f, p * 1.4f))
}

private fun DrawScope.drawGrassPedestal(
    centerX: Float,
    topY: Float,
    width: Float,
    pixelUnit: Float,
) {
    val u = (pixelUnit * 0.8f).coerceIn(3f, 8f)
    val left = centerX - width / 2f

    // Soft contact shadow directly under feet
    drawRect(
        color = Color(0x443B1E0E),
        topLeft = Offset(left + u * 2f, topY - u * 0.4f),
        size = Size((width - u * 4f).coerceAtLeast(u * 2f), u * 1.2f),
    )

    // Outer pixel outline
    drawRect(
        color = StardewColors.WoodBorderOuter,
        topLeft = Offset(left - u * 0.5f, topY),
        size = Size(width + u, u * 4.2f),
    )

    // Bright grass top highlight strip
    drawRect(
        color = StardewColors.GrassHighlight,
        topLeft = Offset(left, topY + u * 0.5f),
        size = Size(width, u * 0.9f),
    )

    // Main grass body
    drawRect(
        color = StardewColors.GrassTop,
        topLeft = Offset(left, topY + u * 1.2f),
        size = Size(width, u * 1.1f),
    )

    // Hanging pixel grass tufts along dirt seam
    var tx = left + u
    while (tx < left + width - u * 1.5f) {
        drawRect(
            color = StardewColors.GrassShadow,
            topLeft = Offset(tx, topY + u * 2.2f),
            size = Size(u, u * 0.6f),
        )
        tx += u * 3f
    }

    // Layered dirt/wood pedestal base
    drawRect(
        color = StardewColors.DirtBase,
        topLeft = Offset(left + u * 0.5f, topY + u * 2.3f),
        size = Size((width - u).coerceAtLeast(u), u * 1.1f),
    )
    drawRect(
        color = StardewColors.DirtDark,
        topLeft = Offset(left + u, topY + u * 3.2f),
        size = Size((width - u * 2f).coerceAtLeast(u), u * 0.7f),
    )
}

private fun DrawScope.drawCheckerboardBackground(
    cellPx: Float,
    colorA: Color,
    colorB: Color,
) {
    val cols = (size.width / cellPx).toInt() + 1
    val rows = (size.height / cellPx).toInt() + 1
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val color = if ((r + c) % 2 == 0) colorA else colorB
            drawRect(
                color = color,
                topLeft = Offset(c * cellPx, r * cellPx),
                size = Size(cellPx, cellPx),
            )
        }
    }
}
