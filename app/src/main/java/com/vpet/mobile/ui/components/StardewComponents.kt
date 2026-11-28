package com.vpet.mobile.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vpet.mobile.model.SkinTone
import com.vpet.mobile.ui.theme.PixelBodyFont
import com.vpet.mobile.ui.theme.PixelDisplayFont
import com.vpet.mobile.ui.theme.StardewColors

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
    outerBorderColor: Color = StardewColors.WoodBorderOuter,
    contentPadding: PaddingValues = PaddingValues(8.dp),
    contentAlignment: Alignment = Alignment.CenterStart,
    content: @Composable BoxScope.() -> Unit,
) {
    StardewPanel(
        modifier = modifier,
        backgroundColor = backgroundColor,
        outerBorderColor = outerBorderColor,
        highlightColor = StardewColors.WoodShadow,
        shadowColor = StardewColors.ParchmentLight,
        outerWidth = 2.dp,
        bevelWidth = 2.dp,
        contentPadding = contentPadding,
        contentAlignment = contentAlignment,
        content = content,
    )
}

enum class StardewButtonStyle {
    WOOD_PARCHMENT,
    WOOD_DARK,
    ACTIVE_BRICK,
    ACTIVE_GOLD,
    FOREST_GREEN,
    GENDER_SELECTED,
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

    val (outer, bg, hi, sh) = when (effectiveStyle) {
        StardewButtonStyle.WOOD_PARCHMENT -> Quad(
            StardewColors.WoodBorderOuter,
            StardewColors.ParchmentRecessed,
            StardewColors.ParchmentLight,
            StardewColors.WoodMid,
        )
        StardewButtonStyle.WOOD_DARK -> Quad(
            StardewColors.WoodBorderOuter,
            StardewColors.WoodPlaque,
            StardewColors.WoodHighlight,
            StardewColors.WoodShadow,
        )
        StardewButtonStyle.ACTIVE_BRICK -> Quad(
            StardewColors.WoodBorderOuter,
            StardewColors.BrickRed,
            StardewColors.BrickRedHighlight,
            StardewColors.BrickRedShadow,
        )
        StardewButtonStyle.ACTIVE_GOLD -> Quad(
            StardewColors.WoodBorderOuter,
            StardewColors.GoldenStraw,
            StardewColors.GoldenBright,
            StardewColors.WoodShadow,
        )
        StardewButtonStyle.FOREST_GREEN -> Quad(
            StardewColors.WoodBorderOuter,
            StardewColors.ForestGreen,
            StardewColors.ForestGreenHighlight,
            StardewColors.ForestGreenShadow,
        )
        StardewButtonStyle.GENDER_SELECTED -> Quad(
            StardewColors.BrickRed,
            StardewColors.ParchmentLight,
            StardewColors.GoldenBright,
            StardewColors.BrickRedHighlight,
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
            outerBorderColor = outer,
            highlightColor = hi,
            shadowColor = sh,
            outerWidth = if (effectiveStyle == StardewButtonStyle.GENDER_SELECTED) 3.dp else 2.dp,
            bevelWidth = 2.dp,
            inverted = isPressed && enabled,
            contentPadding = contentPadding,
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

private data class Quad(
    val outer: Color,
    val bg: Color,
    val hi: Color,
    val sh: Color,
)

/**
 * Classic Stardew Valley `<   Value (1/3)   >` selector row for body type & hairstyle.
 */
@Composable
fun StardewSelectorRow(
    label: String,
    valueText: String,
    indexLabel: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        StardewSectionHeader(title = label, trailing = indexLabel)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StardewButton(
                onClick = onPrevious,
                style = StardewButtonStyle.WOOD_DARK,
                modifier = Modifier.width(46.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                Text(
                    text = "<",
                    fontFamily = PixelDisplayFont,
                    fontSize = 12.sp,
                    color = StardewColors.GoldenBright,
                )
            }

            StardewWoodBox(
                modifier = Modifier.weight(1f),
                backgroundColor = StardewColors.ParchmentRecessed,
                contentPadding = PaddingValues(vertical = 7.dp, horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = valueText,
                    fontFamily = PixelBodyFont,
                    fontSize = 21.sp,
                    color = StardewColors.InkCoffee,
                    textAlign = TextAlign.Center,
                )
            }

            StardewButton(
                onClick = onNext,
                style = StardewButtonStyle.WOOD_DARK,
                modifier = Modifier.width(46.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                Text(
                    text = ">",
                    fontFamily = PixelDisplayFont,
                    fontSize = 12.sp,
                    color = StardewColors.GoldenBright,
                )
            }
        }
    }
}

/**
 * Square pixel skin-tone swatch with thick wooden border, blinking golden straw highlight,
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
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "gold_blink",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .offset(y = if (selected) (-2).dp else 0.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Box(modifier = Modifier.height(11.dp), contentAlignment = Alignment.Center) {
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
            StardewColors.GoldenStraw.copy(alpha = blinkAlpha)
        } else {
            StardewColors.WoodBorderOuter
        }

        StardewPanel(
            modifier = Modifier.size(44.dp),
            backgroundColor = Color(skinTone.swatchColor),
            outerBorderColor = outerBorder,
            highlightColor = if (selected) StardewColors.GoldenBright else StardewColors.WoodHighlight,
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
 * Recessed parchment text input (zero Material 3 rounded corners) for character naming.
 */
@Composable
fun StardewTextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    StardewWoodBox(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = StardewColors.ParchmentRecessed,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = { if (it.length <= 24) onValueChange(it) },
            singleLine = true,
            cursorBrush = SolidColor(StardewColors.BrickRed),
            textStyle = TextStyle(
                fontFamily = PixelBodyFont,
                fontSize = 20.sp,
                color = StardewColors.InkCoffee,
            ),
            decorationBox = { innerTextField ->
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontFamily = PixelBodyFont,
                            fontSize = 20.sp,
                            color = StardewColors.InkMuted.copy(alpha = 0.7f),
                        )
                    }
                    innerTextField()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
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
                .size(6.dp, 15.dp)
                .background(StardewColors.BrickRed),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = title,
            fontFamily = PixelBodyFont,
            fontSize = 19.sp,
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
