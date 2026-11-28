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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.vpet.mobile.model.SpriteSheetFrames
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Pixel-perfect sprite animation engine powered by Kotlin Coroutines.
 *
 * Strictly renders with [FilterQuality.None] (nearest-neighbor, no anti-aliasing)
 * so every pixel of the 32x32 sprite stays razor sharp at 6x-8x magnification.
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
                cellPx = 24f,
                colorA = Color(0xFF232732),
                colorB = Color(0xFF2B303E),
            )
        } else {
            drawRect(color = Color(0xFF1A1D26))
        }

        if (currentBitmap != null) {
            val scale = scaleMultiplier.coerceIn(1, 16)
            val targetW = (sheet.frameWidth * scale * density * 0.5f).roundToInt()
                .coerceAtMost(size.width.roundToInt() - 16)
                .coerceAtLeast(sheet.frameWidth)
            val targetH = (sheet.frameHeight * scale * density * 0.5f).roundToInt()
                .coerceAtMost(size.height.roundToInt() - 16)
                .coerceAtLeast(sheet.frameHeight)

            // Keep exact square aspect ratio based on integer multiple if possible
            val fittedSide = minOf(targetW, targetH)
            val snappedScale = (fittedSide / sheet.frameWidth).coerceAtLeast(1)
            val dstW = sheet.frameWidth * snappedScale
            val dstH = sheet.frameHeight * snappedScale

            val offsetX = ((size.width - dstW) / 2f).roundToInt()
            val offsetY = ((size.height - dstH) / 2f).roundToInt()

            drawImage(
                image = currentBitmap,
                dstOffset = IntOffset(offsetX, offsetY),
                dstSize = IntSize(dstW, dstH),
                filterQuality = FilterQuality.None, // Strictly disable anti-aliasing
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCheckerboardBackground(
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
