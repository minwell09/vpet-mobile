package com.vpet.mobile.engine

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.vpet.mobile.model.SpriteSheetFrames
import com.vpet.mobile.ui.theme.StardewColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Pixel-perfect sprite animation engine powered by Kotlin Coroutines.
 *
 * - Renders the character standing on a 16-bit pixel `grass_pedestal` inside a cozy
 *   Stardew sky backdrop, strictly using [FilterQuality.None] (no anti-aliasing) at 7x–8x scale.
 * - Supports both looping (`idle`) and one-shot cycles (`blink`, `happy`, `talk`), notifying
 *   [onOneShotFinished] when a reaction cycle finishes so the character seamlessly returns to `idle`.
 * - Tapping directly on the character invokes [onCharacterTapped].
 */
@Composable
fun SpriteAnimationCanvas(
    sheet: SpriteSheetFrames,
    playbackNonce: Int,
    fps: Int,
    loop: Boolean,
    scaleMultiplier: Int = 8,
    onOneShotFinished: () -> Unit = {},
    onCharacterTapped: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var currentFrame by remember(sheet.fileName, playbackNonce) { mutableIntStateOf(0) }

    LaunchedEffect(sheet.fileName, playbackNonce, fps, loop) {
        currentFrame = 0
        val count = sheet.frameCount.coerceAtLeast(1)
        val frameDelayMs = (1000L / fps.coerceIn(1, 30)).coerceAtLeast(33L)

        if (loop) {
            if (count <= 1) return@LaunchedEffect
            while (true) {
                delay(frameDelayMs)
                currentFrame = (currentFrame + 1) % count
            }
        } else {
            // Play exactly 1 full cycle, then notify caller to return to idle
            for (frame in 0 until count) {
                currentFrame = frame
                delay(frameDelayMs)
            }
            onOneShotFinished()
        }
    }

    val safeIndex = currentFrame.coerceIn(0, (sheet.frameCount - 1).coerceAtLeast(0))
    val currentBitmap = sheet.imageBitmaps.getOrNull(safeIndex)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { onCharacterTapped() }
            },
    ) {
        drawCozySkyBackdrop()

        val scale = scaleMultiplier.coerceIn(6, 10)
        val maxSide = (minOf(size.width, size.height) * 0.78f).roundToInt()
        val desiredSide = (sheet.frameWidth * scale * density * 0.46f).roundToInt()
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
            width = (dstW * 0.94f).coerceAtLeast(88f),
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
    val p = (size.width / 38f).coerceAtLeast(4f)
    drawPixelCloud(x = size.width * 0.10f, y = size.height * 0.16f, p = p)
    drawPixelCloud(x = size.width * 0.68f, y = size.height * 0.22f, p = p * 0.85f)
}

private fun DrawScope.drawPixelCloud(x: Float, y: Float, p: Float) {
    val c = StardewColors.CloudWhite.copy(alpha = 0.74f)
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

    // Contact shadow under feet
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

    // Bright grass top highlight
    drawRect(
        color = StardewColors.GrassHighlight,
        topLeft = Offset(left, topY + u * 0.5f),
        size = Size(width, u * 0.9f),
    )

    // Main grass layer
    drawRect(
        color = StardewColors.GrassTop,
        topLeft = Offset(left, topY + u * 1.2f),
        size = Size(width, u * 1.1f),
    )

    // Pixel grass tufts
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
