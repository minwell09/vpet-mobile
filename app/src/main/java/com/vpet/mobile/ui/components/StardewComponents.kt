package com.vpet.mobile.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vpet.mobile.model.SkinTone
import com.vpet.mobile.ui.theme.PixelBodyFont
import com.vpet.mobile.ui.theme.StardewColors
import kotlin.math.roundToInt

/**
 * 16-bit sharp-cornered wooden/parchment frame using [Modifier.drawBehind]:
 * - Outer border: #4A2511 (3dp)
 * - Inner top/left highlight: #C97D42 (2dp)
 * - Inner bottom/right shadow: #7A3E1D (2dp)
 */
@Composable
fun StardewPanel(
    modifier: Modifier = Modifier,
    backgroundColor: Color = StardewColors.Parchment,
    outerBorderColor: Color = StardewColors.WoodBorderOuter,
    highlightColor: Color = StardewColors.WoodHighlight,
    shadowColor: Color = StardewColors.WoodShadow,
    outerWidth: Dp = 3.dp,
    bevelWidth: Dp = 2.dp,
    inverted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(10.dp),
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val topLeftBevel = if (inverted) shadowColor else highlightColor
    val bottomRightBevel = if (inverted) highlightColor else shadowColor

    Box(
        contentAlignment = contentAlignment,
        modifier = modifier
            .drawBehind {
                val outer = outerWidth.toPx()
                val bevel = bevelWidth.toPx()

                // 1. Outer dark wood border
                drawRect(color = outerBorderColor)

                // 2. Inner fill
                drawRect(
                    color = backgroundColor,
                    topLeft = Offset(outer, outer),
                    size = Size(
                        (size.width - outer * 2f).coerceAtLeast(0f),
                        (size.height - outer * 2f).coerceAtLeast(0f),
                    ),
                )

                // 3. Top & Left highlight bevel
                drawRect(
                    color = topLeftBevel,
                    topLeft = Offset(outer, outer),
                    size = Size((size.width - outer * 2f).coerceAtLeast(0f), bevel),
                )
                drawRect(
                    color = topLeftBevel,
                    topLeft = Offset(outer, outer),
                    size = Size(bevel, (size.height - outer * 2f).coerceAtLeast(0f)),
                )

                // 4. Bottom & Right shadow bevel
                drawRect(
                    color = bottomRightBevel,
                    topLeft = Offset(outer, (size.height - outer - bevel).coerceAtLeast(0f)),
                    size = Size((size.width - outer * 2f).coerceAtLeast(0f), bevel),
                )
                drawRect(
                    color = bottomRightBevel,
                    topLeft = Offset((size.width - outer - bevel).coerceAtLeast(0f), outer),
                    size = Size(bevel, (size.height - outer * 2f).coerceAtLeast(0f)),
                )
            }
            .padding(outerWidth + bevelWidth)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun StardewWoodBox(
    modifier: Modifier = Modifier,
    backgroundColor: Color = StardewColors.ParchmentRecessed,
    contentPadding: PaddingValues = PaddingValues(8.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    StardewPanel(
        modifier = modifier,
        backgroundColor = backgroundColor,
        highlightColor = StardewColors.WoodShadow,
        shadowColor = StardewColors.ParchmentLight,
        outerWidth = 2.dp,
        bevelWidth = 2.dp,
        contentPadding = contentPadding,
        content = content,
    )
}

enum class StardewButtonStyle {
    WOOD_PARCHMENT,
    WOOD_DARK,
    ACTIVE_BRICK,
    ACTIVE_GOLD,
    FOREST_GREEN,
}

/**
 * 16-bit tactile wooden button:
 * On press, shifts down 2.dp and inverts highlight/shadow borders.
 */
@Composable
fun StardewButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    style: StardewButtonStyle = StardewButtonStyle.WOOD_PARCHMENT,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val effectiveStyle = when {
        selected && style == StardewButtonStyle.WOOD_PARCHMENT -> StardewButtonStyle.ACTIVE_BRICK
        else -> style
    }

    val (bg, hi, sh) = when (effectiveStyle) {
        StardewButtonStyle.WOOD_PARCHMENT -> Triple(
            StardewColors.ParchmentRecessed,
            StardewColors.ParchmentLight,
            StardewColors.WoodMid,
        )
        StardewButtonStyle.WOOD_DARK -> Triple(
            StardewColors.WoodPlaque,
            StardewColors.WoodHighlight,
            StardewColors.WoodShadow,
        )
        StardewButtonStyle.ACTIVE_BRICK -> Triple(
            StardewColors.BrickRed,
            StardewColors.BrickRedHighlight,
            StardewColors.BrickRedShadow,
        )
        StardewButtonStyle.ACTIVE_GOLD -> Triple(
            StardewColors.GoldenStraw,
            StardewColors.GoldenBright,
            StardewColors.WoodShadow,
        )
        StardewButtonStyle.FOREST_GREEN -> Triple(
            StardewColors.ForestGreen,
            StardewColors.ForestGreenHighlight,
            StardewColors.ForestGreenShadow,
        )
    }

    val pressOffset = if (isPressed && enabled) 2.dp else 0.dp
    val finalBg = if (enabled) bg else bg.copy(alpha = 0.5f)

    Box(
        modifier = modifier
            .offset(y = pressOffset)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
    ) {
        StardewPanel(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = finalBg,
            highlightColor = hi,
            shadowColor = sh,
            outerWidth = 2.dp,
            bevelWidth = 2.dp,
            inverted = isPressed && enabled,
            contentPadding = contentPadding,
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/**
 * Square pixel skin-tone swatch with thick wooden border, blinking golden highlight,
 * and a pixel downward pointer arrow when selected.
 */
@Composable
fun StardewSkinSwatch(
    skinTone: SkinTone,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "swatch_blink")
    val blinkAlpha by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "gold_blink",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
        ),
    ) {
        // Pixel downward arrow indicator when selected
        Box(modifier = Modifier.height(12.dp), contentAlignment = Alignment.Center) {
            if (selected) {
                Canvas(modifier = Modifier.size(12.dp, 8.dp)) {
                    val path = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width / 2f, size.height)
                        close()
                    }
                    drawPath(path, color = StardewColors.BrickRed)
                }
            }
        }

        val outerBorder = if (selected) {
            StardewColors.GoldenBright.copy(alpha = blinkAlpha)
        } else {
            StardewColors.WoodBorderOuter
        }

        StardewPanel(
            modifier = Modifier.size(44.dp),
            backgroundColor = Color(skinTone.swatchColor),
            outerBorderColor = outerBorder,
            highlightColor = if (selected) StardewColors.GoldenStraw else StardewColors.WoodHighlight,
            shadowColor = StardewColors.WoodShadow,
            outerWidth = 3.dp,
            bevelWidth = 2.dp,
            contentPadding = PaddingValues(0.dp),
        ) {}

        Spacer(Modifier.height(2.dp))
        Text(
            text = skinTone.label,
            fontFamily = PixelBodyFont,
            fontSize = 16.sp,
            color = if (selected) StardewColors.BrickRed else StardewColors.InkCoffee,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Classic 16-bit wooden FPS slider (2..16 FPS) with chunky square wooden handle.
 */
@Composable
fun StardewWoodenSlider(
    value: Int,
    valueRange: IntRange,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val span = (valueRange.last - valueRange.first).coerceAtLeast(1)
    val fraction = ((value - valueRange.first).toFloat() / span.toFloat()).coerceIn(0f, 1f)

    fun updateFromX(x: Float) {
        val ratio = (x / trackWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val snapped = valueRange.first + (ratio * span).roundToInt()
        if (snapped != value) {
            onValueChange(snapped)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(valueRange) {
                detectTapGestures { offset -> updateFromX(offset.x) }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    updateFromX(change.position.x)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
            val trackH = 12.dp.toPx()
            val trackTop = (size.height - trackH) / 2f
            val borderPx = 2.dp.toPx()
            val thumbW = 18.dp.toPx()
            val thumbH = 26.dp.toPx()
            val usableW = (size.width - thumbW).coerceAtLeast(1f)
            val thumbX = fraction * usableW

            // Recessed wooden rail outer border
            drawRect(
                color = StardewColors.WoodBorderOuter,
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackH),
            )
            // Inner recessed rail background
            drawRect(
                color = StardewColors.WoodShadow,
                topLeft = Offset(borderPx, trackTop + borderPx),
                size = Size(size.width - borderPx * 2f, trackH - borderPx * 2f),
            )
            // Filled progress bar (warm golden straw)
            drawRect(
                color = StardewColors.GoldenStraw,
                topLeft = Offset(borderPx, trackTop + borderPx),
                size = Size((thumbX + thumbW / 2f - borderPx).coerceAtLeast(0f), trackH - borderPx * 2f),
            )

            // Square wooden handle (thumb)
            val thumbTop = (size.height - thumbH) / 2f
            drawRect(
                color = StardewColors.WoodBorderOuter,
                topLeft = Offset(thumbX, thumbTop),
                size = Size(thumbW, thumbH),
            )
            drawRect(
                color = StardewColors.WoodHighlight,
                topLeft = Offset(thumbX + borderPx, thumbTop + borderPx),
                size = Size(thumbW - borderPx * 2f, thumbH - borderPx * 2f),
            )
            drawRect(
                color = StardewColors.Parchment,
                topLeft = Offset(thumbX + borderPx * 2f, thumbTop + borderPx * 2f),
                size = Size((thumbW - borderPx * 4f).coerceAtLeast(2f), (thumbH - borderPx * 4f).coerceAtLeast(2f)),
            )
        }
    }
}

@Composable
fun StardewSectionHeader(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp, 16.dp)
                .background(StardewColors.BrickRed),
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = title,
            fontFamily = PixelBodyFont,
            fontSize = 20.sp,
            color = StardewColors.InkCoffee,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Text(
                text = trailing,
                fontFamily = PixelBodyFont,
                fontSize = 16.sp,
                color = StardewColors.InkMuted,
            )
        }
    }
}
