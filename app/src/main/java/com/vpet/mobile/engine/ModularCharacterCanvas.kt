package com.vpet.mobile.engine

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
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
 * Pre-allocated per-layer draw data so the 2–12 FPS Compose [Canvas] draw lambda
 * performs zero object allocations (no `IntOffset`/`IntSize`/`Set` churn on the UI thread).
 */
private class PrecomputedLayerDrawData(
    val bitmap: ImageBitmap,
    val frameCount: Int,
    val isGlassesOrHat: Boolean,
    val isSpeechSpark: Boolean,
    val isDustStep: Boolean,
    val srcOffsets: Array<IntOffset>,
    val srcSize: IntSize,
)

/**
 * Real-time 9-layer HD Modular Paper Doll Canvas (`96x96` pixel spritesheets).
 *
 * - Draws each active layer sequentially from `01_body` up to `09_props` using
 *   `FilterQuality.None` and integer pixel-snapped destination coordinates (`IntOffset` / `IntSize`).
 * - Zero-allocation draw loop: `srcOffset`/`srcSize` arrays are pre-allocated outside `Canvas { ... }`,
 *   and `currentFrame` is read inside the Draw phase so animation ticks never recompose surrounding UI.
 * - Battery-saving FPS: `4 FPS` during `IDLE`, `2 FPS` during `SLEEP` breathing loop (after `6 FPS`
 *   intro), and `8–12 FPS` during active animations. Stops ticking immediately when [isPaused] is true.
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
    isPaused: Boolean = false,
) {
    // State object is read ONLY inside the Canvas draw lambda to avoid recomposing on frame ticks
    val currentFrameState = remember(activeAnim, playbackNonce) { mutableIntStateOf(0) }

    // Pre-allocate all IntOffset / IntSize structs outside Canvas { ... }
    val precomputedLayers = remember(bundle) {
        Array(bundle.layers.size) { index ->
            val layer = bundle.layers[index]
            val count = layer.frameCount.coerceAtLeast(1)
            val offsets = Array(count) { frameIdx ->
                IntOffset(layer.rect.x + frameIdx * layer.frameWidth, layer.rect.y)
            }
            PrecomputedLayerDrawData(
                bitmap = layer.atlasBitmap,
                frameCount = count,
                isGlassesOrHat = layer.slot == LayerSlot.GLASSES || layer.slot == LayerSlot.HATS,
                isSpeechSpark = layer.slot == LayerSlot.PROPS && layer.entryKey.contains("speech_spark"),
                isDustStep = layer.slot == LayerSlot.PROPS && layer.entryKey.contains("dust_step"),
                srcOffsets = offsets,
                srcSize = IntSize(layer.frameWidth, layer.frameHeight),
            )
        }
    }

    LaunchedEffect(activeAnim, playbackNonce, isOneShot, bundle.frameCount, isPaused) {
        if (isPaused) return@LaunchedEffect
        val count = bundle.frameCount.coerceAtLeast(1)
        val frameDelayMs = (1000L / activeAnim.defaultFps.coerceIn(1, 30)).coerceAtLeast(33L)

        if (activeAnim == AnimType.SLEEP && count >= 14) {
            // Phase 1: Play intro sequence 0..13 at 6 FPS (hug pillow -> lie down -> pull blanket)
            val introDelayMs = 166L
            val startFrame = currentFrameState.intValue.coerceIn(0, count - 1)
            if (startFrame < 9) {
                for (f in startFrame until count) {
                    currentFrameState.intValue = f
                    delay(introDelayMs)
                }
            }
            // Phase 2: Lock into battery-saving 2 FPS breathing loop on frames [9, 10, 11, 12, 13]
            val breathDelayMs = 500L
            val breathFrames = intArrayOf(9, 10, 11, 12, 13)
            var idx = 0
            while (true) {
                currentFrameState.intValue = breathFrames[idx % breathFrames.size]
                idx++
                delay(breathDelayMs)
            }
        } else if (isOneShot) {
            currentFrameState.intValue = 0
            for (f in 0 until count) {
                currentFrameState.intValue = f
                delay(frameDelayMs)
            }
            onOneShotFinished()
        } else {
            currentFrameState.intValue = currentFrameState.intValue % count
            if (count <= 1) return@LaunchedEffect
            while (true) {
                delay(frameDelayMs)
                currentFrameState.intValue = (currentFrameState.intValue + 1) % count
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
        val currentFrame = currentFrameState.intValue

        if (showBackdrop) {
            drawCozyStageBackdrop()
        }

        // Scale crisp integer multiple to fit inside canvas bounds with FilterQuality.None
        val maxFitPx = (minOf(size.width, size.height) * if (showBackdrop) 0.88f else 1.0f).roundToInt()
        val snappedScale = (maxFitPx / bundle.frameWidth).coerceAtLeast(1)
        val dstW = bundle.frameWidth * snappedScale
        val dstH = bundle.frameHeight * snappedScale

        val spriteLeft = ((size.width - dstW) / 2f).roundToInt()
        val spriteTop = if (showBackdrop) {
            ((size.height - dstH) / 2f - 4.dp.toPx()).roundToInt()
        } else {
            ((size.height - dstH) / 2f).roundToInt()
        }
        val dstOffset = IntOffset(spriteLeft, spriteTop)
        val dstSize = IntSize(dstW, dstH)

        if (showBackdrop) {
            val pedestalTopY = (spriteTop + dstH - snappedScale * 6).toFloat()
            drawWoodenPedestal(
                centerX = size.width / 2f,
                topY = pedestalTopY,
                width = (dstW * 0.88f).coerceAtLeast(112f),
                unit = (snappedScale * 2f).coerceAtLeast(3f),
            )
        }

        if (flipHorizontal) {
            withTransform({
                scale(scaleX = -1f, scaleY = 1f, pivot = Offset(size.width / 2f, size.height / 2f))
            }) {
                drawPrecomputedLayers(
                    layers = precomputedLayers,
                    activeAnim = activeAnim,
                    currentFrame = currentFrame,
                    dstOffset = dstOffset,
                    dstSize = dstSize,
                )
            }
        } else {
            drawPrecomputedLayers(
                layers = precomputedLayers,
                activeAnim = activeAnim,
                currentFrame = currentFrame,
                dstOffset = dstOffset,
                dstSize = dstSize,
            )
        }
    }
}

private fun DrawScope.drawPrecomputedLayers(
    layers: Array<PrecomputedLayerDrawData>,
    activeAnim: AnimType,
    currentFrame: Int,
    dstOffset: IntOffset,
    dstSize: IntSize,
) {
    for (i in layers.indices) {
        val layer = layers[i]
        // Wakeup rule: hide glasses & hats during frames 0..1, reveal again on frames 2..5
        if (activeAnim == AnimType.WAKEUP &&
            (currentFrame == 0 || currentFrame == 1) &&
            layer.isGlassesOrHat
        ) {
            continue
        }
        // Speech spark renders on expressive talk frames 1, 3, 5
        if (activeAnim == AnimType.TALK &&
            layer.isSpeechSpark &&
            currentFrame != 1 && currentFrame != 3 && currentFrame != 5
        ) {
            continue
        }
        // Dust step renders on walk push-off frames 1, 5
        if (activeAnim == AnimType.WALK &&
            layer.isDustStep &&
            currentFrame != 1 && currentFrame != 5
        ) {
            continue
        }
        val frameIdx = if (currentFrame < 0) 0 else if (currentFrame >= layer.frameCount) layer.frameCount - 1 else currentFrame
        drawImage(
            image = layer.bitmap,
            srcOffset = layer.srcOffsets[frameIdx],
            srcSize = layer.srcSize,
            dstOffset = dstOffset,
            dstSize = dstSize,
            filterQuality = FilterQuality.None,
        )
    }
}

/**
 * Cozy scenic pixel-art sky backdrop (#BAE6FD -> #E0F2FE) with layered pixel clouds
 * and a detailed wooden/grass platform centered beneath a 136dp HD character preview.
 */
@Composable
fun CozyPreviewBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawCozyStageBackdrop()
        val spriteSizePx = 136.dp.toPx()
        val verticalLiftPx = 22.dp.toPx()
        val spriteBottomY = (size.height - verticalLiftPx + spriteSizePx) / 2f
        val pedestalTopY = (spriteBottomY - 12.dp.toPx()).coerceAtMost(size.height - 46.dp.toPx())
        drawWoodenPedestal(
            centerX = size.width / 2f,
            topY = pedestalTopY,
            width = (spriteSizePx * 1.24f).coerceAtLeast(136f),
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
