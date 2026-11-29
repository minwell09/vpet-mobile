package com.vpet.mobile.ui.components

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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vpet.mobile.model.AtlasThumbnail
import com.vpet.mobile.ui.theme.PixelBodyFont
import com.vpet.mobile.ui.theme.StardewColors

/**
 * Custom Stardew Valley 3-layer wooden pixel bevel modifier:
 * - Outer border: #5C2C16 (outerWidth)
 * - Top/Left highlight: #D98A4E (bevelWidth)
 * - Bottom/Right shadow: #8C4724 (bevelWidth)
 */
fun Modifier.stardewFrame(
    backgroundColor: Color = StardewColors.Parchment,
    outerBorderColor: Color = StardewColors.WoodBorderOuter,
    highlightColor: Color = StardewColors.WoodHighlight,
    shadowColor: Color = StardewColors.WoodShadow,
    outerWidth: Dp = 3.dp,
    bevelWidth: Dp = 2.dp,
    inverted: Boolean = false,
): Modifier = this
    .drawBehind {
        val outer = outerWidth.toPx()
        val bevel = bevelWidth.toPx()
        val topLeft = if (inverted) shadowColor else highlightColor
        val bottomRight = if (inverted) highlightColor else shadowColor

        drawRect(color = outerBorderColor)
        drawRect(
            color = backgroundColor,
            topLeft = Offset(outer, outer),
            size = Size(
                (size.width - outer * 2f).coerceAtLeast(0f),
                (size.height - outer * 2f).coerceAtLeast(0f),
            ),
        )
        drawRect(
            color = topLeft,
            topLeft = Offset(outer, outer),
            size = Size((size.width - outer * 2f).coerceAtLeast(0f), bevel),
        )
        drawRect(
            color = topLeft,
            topLeft = Offset(outer, outer),
            size = Size(bevel, (size.height - outer * 2f).coerceAtLeast(0f)),
        )
        drawRect(
            color = bottomRight,
            topLeft = Offset(outer, (size.height - outer - bevel).coerceAtLeast(0f)),
            size = Size((size.width - outer * 2f).coerceAtLeast(0f), bevel),
        )
        drawRect(
            color = bottomRight,
            topLeft = Offset((size.width - outer - bevel).coerceAtLeast(0f), outer),
            size = Size(bevel, (size.height - outer * 2f).coerceAtLeast(0f)),
        )
    }
    .padding(outerWidth + bevelWidth)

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
    contentPadding: PaddingValues = PaddingValues(8.dp),
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        contentAlignment = contentAlignment,
        modifier = modifier
            .stardewFrame(
                backgroundColor = backgroundColor,
                outerBorderColor = outerBorderColor,
                highlightColor = highlightColor,
                shadowColor = shadowColor,
                outerWidth = outerWidth,
                bevelWidth = bevelWidth,
                inverted = inverted,
            )
            .padding(contentPadding),
        content = content,
    )
}

enum class StardewButtonStyle {
    PARCHMENT,
    WOOD_DARK,
    ACTIVE_BRICK,
    ACTIVE_GOLD,
    FOREST_GREEN,
}

@Composable
fun StardewButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    style: StardewButtonStyle = StardewButtonStyle.PARCHMENT,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val effective = if (selected && style == StardewButtonStyle.PARCHMENT) {
        StardewButtonStyle.ACTIVE_BRICK
    } else {
        style
    }

    val (bg, hi, sh) = when (effective) {
        StardewButtonStyle.PARCHMENT -> Triple(
            StardewColors.ParchmentRecessed,
            StardewColors.ParchmentLight,
            StardewColors.WoodShadow,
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

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .offset(y = if (isPressed) 2.dp else 0.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .stardewFrame(
                backgroundColor = bg,
                highlightColor = hi,
                shadowColor = sh,
                outerWidth = 2.dp,
                bevelWidth = 2.dp,
                inverted = isPressed,
            )
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Wardrobe item tile: displays a crisp pixel thumbnail (if modular PNG exists),
 * or an optional color swatch / pixel icon, inside a square wooden parchment frame.
 */
@Composable
fun StardewWardrobeTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    thumbnail: AtlasThumbnail? = null,
    swatchColor: Color? = null,
    subtitle: String? = null,
    badgeText: String? = null,
    badgeColor: Color = StardewColors.WoodBorderOuter,
    locked: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .offset(y = if (isPressed) 2.dp else 0.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        StardewPanel(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = when {
                selected -> StardewColors.ParchmentLight
                locked -> StardewColors.ParchmentRecessed.copy(alpha = 0.72f)
                else -> StardewColors.ParchmentRecessed
            },
            outerBorderColor = if (selected) StardewColors.BrickRed else StardewColors.WoodBorderOuter,
            highlightColor = if (selected) StardewColors.GoldenBright else StardewColors.ParchmentLight,
            shadowColor = if (selected) StardewColors.BrickRedHighlight else StardewColors.WoodShadow,
            outerWidth = if (selected) 3.dp else 2.dp,
            bevelWidth = 2.dp,
            inverted = isPressed,
            contentPadding = PaddingValues(horizontal = 5.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (thumbnail != null) {
                    Canvas(modifier = Modifier.size(42.dp)) {
                        drawImage(
                            image = thumbnail.atlasBitmap,
                            srcOffset = IntOffset(thumbnail.x, thumbnail.y),
                            srcSize = IntSize(thumbnail.frameWidth, thumbnail.frameHeight),
                            dstOffset = IntOffset.Zero,
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                            filterQuality = FilterQuality.None,
                        )
                    }
                } else if (swatchColor != null) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .padding(4.dp)
                            .stardewFrame(
                                backgroundColor = swatchColor,
                                outerWidth = 2.dp,
                                bevelWidth = 1.dp,
                            ),
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .stardewFrame(
                                backgroundColor = StardewColors.Parchment,
                                outerWidth = 2.dp,
                                bevelWidth = 1.dp,
                                inverted = true,
                            ),
                    ) {
                        Text(
                            text = if (locked) "🔒" else "∅",
                            fontFamily = PixelBodyFont,
                            fontSize = 18.sp,
                            color = StardewColors.InkMuted,
                        )
                    }
                }

                Text(
                    text = label,
                    fontFamily = PixelBodyFont,
                    fontSize = 15.sp,
                    color = when {
                        selected -> StardewColors.BrickRed
                        locked -> StardewColors.InkMuted
                        else -> StardewColors.InkCoffee
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        fontFamily = PixelBodyFont,
                        fontSize = 13.sp,
                        color = if (locked) StardewColors.BrickRed else StardewColors.ForestGreen,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .background(badgeColor)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = badgeText,
                        fontFamily = PixelBodyFont,
                        fontSize = 12.sp,
                        color = StardewColors.InkLight,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun StardewSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp, 14.dp)
                .background(StardewColors.BrickRed),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = title,
            fontFamily = PixelBodyFont,
            fontSize = 18.sp,
            color = StardewColors.InkCoffee,
        )
    }
}
