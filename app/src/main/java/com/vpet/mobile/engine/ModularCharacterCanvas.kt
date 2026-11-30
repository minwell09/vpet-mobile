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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.LayerSlot
import com.vpet.mobile.model.ModularRenderBundle
import com.vpet.mobile.ui.theme.CozyColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Real-time 9-layer Modular Paper Doll Canvas (48x48 pixel spritesheets).
 *
 * - Draws each active layer sequentially from `01_body` up to `09_props` using
 *   `FilterQuality.None` (strictly crisp 16-bit pixels).
 * - Special 14-frame `sleep` state machine: plays `0 -> 13` once (hug pillow ->
 *   place pillow -> lie down -> pull blanket), then locks into a gentle breathing loop
 *   over `[9, 10, 11, 12, 13]` until the user wakes the character.
 */
@Composable
fun ModularCharacterCanvas(
    bundle: ModularRenderBundle,
    activeAnim: AnimType,
    isOneShot: Boolean,
    playbackNonce: Int,
    onOneShotFinished: () -> Unit,
    onCharacterTapped: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    showBackdrop: Boolean = true,
    flipHorizontal: Boolean = false,
) {
    var currentFrame by remember(activeAnim, playbackNonce) { mutableIntStateOf(0) }

    LaunchedEffect(activeAnim, playbackNonce, isOneShot, bundle.frameCount) {
        currentFrame = 0
        val count = bundle.frameCount.coerceAtLeast(1)
        val frameDelayMs = (1000L / activeAnim.defaultFps.coerceIn(1, 30)).coerceAtLeast(33L)

        if (activeAnim == AnimType.SLEEP && count >= 14) {
            // Phase 1: Play intro sequence 0..13 (hug pillow -> place -> lie down -> pull blanket)
            for (f in 0 until count) {
                currentFrame = f
                delay(frameDelayMs)
            }
            // Phase 2: Lock into steady breathing loop on frames [9, 10, 11, 12, 13]
            val breathFrames = intArrayOf(9, 10, 11, 12, 13)
            var idx = 0
            while (true) {
                currentFrame = breathFrames[idx % breathFrames.size]
                idx++
                delay(frameDelayMs)
            }
        } else if (isOneShot) {
            for (f in 0 until count) {
                currentFrame = f
                delay(frameDelayMs)
            }
            onOneShotFinished()
        } else {
            if (count <= 1) return@LaunchedEffect
            while (true) {
                delay(frameDelayMs)
                currentFrame = (currentFrame + 1) % count
            }
        }
    }

    Canvas(
        modifier = modifier.then(
            if (onCharacterTapped != null) {
                Modifier.pointerInput(onCharacterTapped) {
                    detectTapGestures { onCharacterTapped() }
                }
            } else {
                Modifier
            },
        ),
    ) {
        if (showBackdrop) {
            drawCozyStageBackdrop()
        }

        // Scale crisp integer multiple to fit inside canvas bounds with FilterQuality.None
        val maxFitPx = (minOf(size.width, size.height) * if (showBackdrop) 0.86f else 1.0f).roundToInt()
        val snappedScale = (maxFitPx / bundle.frameWidth).coerceAtLeast(1)
        val dstW = bundle.frameWidth * snappedScale
        val dstH = bundle.frameHeight * snappedScale

        val spriteLeft = ((size.width - dstW) / 2f).roundToInt()
        val spriteTop = if (showBackdrop) {
            ((size.height - dstH) / 2f - 4.dp.toPx()).roundToInt()
        } else {
            ((size.height - dstH) / 2f).roundToInt()
        }

        if (showBackdrop) {
            val pedestalTopY = (spriteTop + dstH - snappedScale * 3).toFloat()
            // Warm Stardew wooden stage pedestal
            drawWoodenPedestal(
                centerX = size.width / 2f,
                topY = pedestalTopY,
                width = (dstW * 0.88f).coerceAtLeast(96f),
                unit = snappedScale.toFloat().coerceAtLeast(3f),
            )
        }

        // Draw all active modular layers from 01_body -> 09_props with zero-allocation atlas cropping
        val drawLayers: DrawScope.() -> Unit = {
            for (layer in bundle.layers) {
                if (layer.frameCount <= 0) continue
                // Wakeup rule: hide glasses & hats during frames 0..1, reveal again on frames 2..5
                if (activeAnim == AnimType.WAKEUP &&
                    currentFrame in 0..1 &&
                    (layer.slot == LayerSlot.GLASSES || layer.slot == LayerSlot.HATS)
                ) {
                    continue
                }
                // Speech spark renders on expressive talk frames 1, 3, 5
                if (activeAnim == AnimType.TALK &&
                    layer.slot == LayerSlot.PROPS &&
                    layer.entryKey.contains("speech_spark") &&
                    currentFrame !in setOf(1, 3, 5)
                ) {
                    continue
                }
                // Dust step renders on walk push-off frames 1, 5
                if (activeAnim == AnimType.WALK &&
                    layer.slot == LayerSlot.PROPS &&
                    layer.entryKey.contains("dust_step") &&
                    currentFrame !in setOf(1, 5)
                ) {
                    continue
                }
                val frameIdx = currentFrame.coerceIn(0, layer.frameCount - 1)
                val srcX = layer.rect.x + frameIdx * layer.frameWidth
                val srcY = layer.rect.y
                drawImage(
                    image = layer.atlasBitmap,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(layer.frameWidth, layer.frameHeight),
                    dstOffset = IntOffset(spriteLeft, spriteTop),
                    dstSize = IntSize(dstW, dstH),
                    filterQuality = FilterQuality.None,
                )
            }
        }

        if (flipHorizontal) {
            withTransform({
                scale(scaleX = -1f, scaleY = 1f, pivot = Offset(size.width / 2f, size.height / 2f))
            }) {
                drawLayers()
            }
        } else {
            drawLayers()
        }
    }
}

/**
 * Cozy scenic pixel-art sky backdrop (#BAE6FD -> #E0F2FE) with layered pixel clouds
 * and a detailed wooden/grass platform centered beneath a 112dp character preview.
 */
@Composable
fun CozyPreviewBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawCozyStageBackdrop()
        val spriteSizePx = 112.dp.toPx()
        val spriteBottomY = (size.height + spriteSizePx) / 2f
        val pedestalTopY = (spriteBottomY - 12.dp.toPx()).coerceAtMost(size.height - 24.dp.toPx())
        drawWoodenPedestal(
            centerX = size.width / 2f,
            topY = pedestalTopY,
            width = (spriteSizePx * 1.28f).coerceAtLeast(124f),
            unit = 3.5.dp.toPx(),
        )
    }
}

private fun DrawScope.drawCozyStageBackdrop() {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(CozyColors.SkyTop, CozyColors.SkyBottom),
        ),
    )
    val p = (size.width / 44f).coerceAtLeast(4f)

    // Soft distant pixel clouds
    val cloudBack = CozyColors.CloudBack.copy(alpha = 0.85f)
    drawRect(cloudBack, Offset(size.width * 0.44f + p, size.height * 0.12f), Size(p * 5f, p))
    drawRect(cloudBack, Offset(size.width * 0.44f, size.height * 0.12f + p), Size(p * 7.2f, p * 1.1f))

    // Foreground fluffy pixel clouds
    val cloud = CozyColors.CloudFront.copy(alpha = 0.90f)
    drawRect(cloud, Offset(size.width * 0.08f + p, size.height * 0.18f), Size(p * 4.5f, p))
    drawRect(cloud, Offset(size.width * 0.08f, size.height * 0.18f + p), Size(p * 6.8f, p * 1.4f))

    drawRect(cloud, Offset(size.width * 0.72f + p, size.height * 0.24f), Size(p * 3.8f, p))
    drawRect(cloud, Offset(size.width * 0.72f, size.height * 0.24f + p), Size(p * 5.8f, p * 1.3f))

    // Gentle sunlit horizon grass band at bottom
    val horizonH = (size.height * 0.18f).coerceAtLeast(24.dp.toPx())
    drawRect(
        color = CozyColors.GrassTop.copy(alpha = 0.35f),
        topLeft = Offset(0f, size.height - horizonH),
        size = Size(size.width, horizonH),
    )
}

private fun DrawScope.drawWoodenPedestal(
    centerX: Float,
    topY: Float,
    width: Float,
    unit: Float,
) {
    val u = (unit * 0.85f).coerceIn(3f, 6.5f)
    val left = centerX - width / 2f

    // Soft ground shadow under character
    drawRect(
        color = Color(0x303E2723),
        topLeft = Offset(left + u * 2.5f, topY - u * 0.35f),
        size = Size((width - u * 5f).coerceAtLeast(u * 2f), u * 1.0f),
    )
    // Grass tuft trim along top edge of wooden platform
    drawRect(
        color = CozyColors.GrassMid,
        topLeft = Offset(left - u * 0.3f, topY - u * 0.15f),
        size = Size(width + u * 0.6f, u * 0.95f),
    )
    drawRect(
        color = CozyColors.GrassTop,
        topLeft = Offset(left + u * 0.6f, topY - u * 0.15f),
        size = Size((width - u * 1.2f).coerceAtLeast(u), u * 0.45f),
    )
    // Outer warm wood outline
    drawRect(
        color = CozyColors.WoodDark,
        topLeft = Offset(left - u * 0.5f, topY + u * 0.65f),
        size = Size(width + u, u * 3.4f),
    )
    // Top warm highlight plank
    drawRect(
        color = CozyColors.WoodTop,
        topLeft = Offset(left, topY + u * 1.05f),
        size = Size(width, u * 1.0f),
    )
    // Mid wood plank
    drawRect(
        color = CozyColors.WoodMid,
        topLeft = Offset(left + u * 0.4f, topY + u * 2.05f),
        size = Size((width - u * 0.8f).coerceAtLeast(u), u * 0.95f),
    )
    // Bottom shadow edge
    drawRect(
        color = CozyColors.BorderDeep,
        topLeft = Offset(left + u * 0.9f, topY + u * 3.0f),
        size = Size((width - u * 1.8f).coerceAtLeast(u), u * 0.6f),
    )
}
