package com.vpet.mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vpet.mobile.model.AtlasThumbnail
import com.vpet.mobile.ui.theme.CozyColors
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Renders an [AtlasThumbnail] using its auto-cropped tight non-transparent bounding box
 * (`croppedBitmap`) scaled crisply (`FilterQuality.None`) with aspect-fit centering inside
 * the icon container so every outfit/hat/food/drink/medicine looks large, crisp, and detailed.
 */
@Composable
fun CozyCroppedSpriteIcon(
    thumbnail: AtlasThumbnail,
    modifier: Modifier = Modifier.size(44.dp),
) {
    val cropped = thumbnail.croppedBitmap
    Canvas(modifier = modifier) {
        if (cropped != null && cropped.width > 0 && cropped.height > 0) {
            val scale = min(size.width / cropped.width.toFloat(), size.height / cropped.height.toFloat())
            val dstW = (cropped.width * scale).roundToInt().coerceAtLeast(1)
            val dstH = (cropped.height * scale).roundToInt().coerceAtLeast(1)
            val dstX = ((size.width - dstW) / 2f).roundToInt()
            val dstY = ((size.height - dstH) / 2f).roundToInt()
            drawImage(
                image = cropped,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(cropped.width, cropped.height),
                dstOffset = IntOffset(dstX, dstY),
                dstSize = IntSize(dstW, dstH),
                filterQuality = FilterQuality.None,
            )
        } else {
            drawImage(
                image = thumbnail.atlasBitmap,
                srcOffset = IntOffset(thumbnail.x, thumbnail.y),
                srcSize = IntSize(thumbnail.frameWidth, thumbnail.frameHeight),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                filterQuality = FilterQuality.None,
            )
        }
    }
}

/**
 * Cozy Glass-Pixel floating card with warm ivory surface (#FFFDF7 at 0.96f),
 * double-bevel border (1.5.dp #6B4E3D outer + 1.dp #FFFFFF inner highlight),
 * and soft elevation shadow.
 */
@Composable
fun CozyFloatingCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    surfaceAlpha: Float = 0.96f,
    contentPadding: PaddingValues = PaddingValues(10.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val outerShape = RoundedCornerShape(cornerRadius)
    val innerShape = RoundedCornerShape((cornerRadius - 1.5.dp).coerceAtLeast(4.dp))
    Box(
        modifier = modifier
            .shadow(elevation = 10.dp, shape = outerShape, ambientColor = Color(0x443E2723), spotColor = Color(0x553E2723))
            .clip(outerShape)
            .background(CozyColors.IvorySurface.copy(alpha = surfaceAlpha))
            .border(1.5.dp, CozyColors.BorderDeep, outerShape)
            .padding(1.5.dp)
            .border(1.dp, CozyColors.CreamHighlight.copy(alpha = 0.95f), innerShape)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Clean pill-shaped filter / toggle chip.
 */
@Composable
fun CozyPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIconName: String? = null,
    iconSize: Dp = 14.dp,
    selectedContainerColor: Color = CozyColors.Terracotta,
    selectedContentColor: Color = CozyColors.TextOnAccent,
    unselectedContainerColor: Color = CozyColors.IvorySurface,
    unselectedContentColor: Color = CozyColors.TextPrimary,
    borderColor: Color = if (selected) selectedContainerColor else CozyColors.BorderSoft,
    contentPadding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
) {
    val effectiveContainer = when {
        !enabled -> CozyColors.CreamSoft.copy(alpha = 0.6f)
        selected -> selectedContainerColor
        else -> unselectedContainerColor
    }
    val effectiveContent = when {
        !enabled -> CozyColors.TextMuted.copy(alpha = 0.6f)
        selected -> selectedContentColor
        else -> unselectedContentColor
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = effectiveContainer,
        border = BorderStroke(1.dp, if (enabled) borderColor else CozyColors.BorderSoft.copy(alpha = 0.5f)),
        shadowElevation = if (selected && enabled) 2.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (!leadingIconName.isNullOrBlank()) {
                PixelIcon(
                    name = leadingIconName,
                    modifier = Modifier.size(iconSize),
                    fallbackTint = effectiveContent,
                )
                if (label.isNotEmpty()) {
                    Spacer(Modifier.width(4.dp))
                }
            }
            if (label.isNotEmpty()) {
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    color = effectiveContent,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/**
 * Modern Cozy Pixel item card for Wardrobe, Shop, and Bag grids.
 * Displays an auto-cropped 42.dp pixel sprite, crisp 1-2 line item name,
 * and a rounded pill status/price button.
 */
@Composable
fun CozyItemCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    thumbnail: AtlasThumbnail? = null,
    iconName: String? = null,
    swatchColor: Color? = null,
    pillText: String? = null,
    pillIconName: String? = null,
    pillContainerColor: Color = CozyColors.GoldCoinBg,
    pillTextColor: Color = CozyColors.TextPrimary,
    badgeText: String? = null,
    badgeColor: Color = CozyColors.SageGreen,
    locked: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardShape = RoundedCornerShape(14.dp)

    val containerBg = when {
        selected -> CozyColors.TerracottaSoft
        locked -> CozyColors.CreamSoft.copy(alpha = 0.78f)
        else -> CozyColors.IvorySurface
    }
    val borderColor = when {
        selected -> CozyColors.Terracotta
        locked -> CozyColors.BorderSoft
        else -> CozyColors.BorderSoft
    }

    Box(
        modifier = modifier
            .offset(y = if (isPressed) 1.dp else 0.dp)
            .shadow(elevation = if (selected) 3.dp else 1.dp, shape = cardShape, ambientColor = Color(0x223E2723))
            .clip(cardShape)
            .background(containerBg)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 6.dp, vertical = 7.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // 44.dp HD Icon Container
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CozyColors.CreamSoft.copy(alpha = 0.65f)),
            ) {
                when {
                    thumbnail != null -> {
                        CozyCroppedSpriteIcon(
                            thumbnail = thumbnail,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                    !iconName.isNullOrBlank() -> {
                        PixelIcon(
                            name = iconName,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    swatchColor != null -> {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(1.5.dp, CozyColors.BorderWarm, CircleShape),
                        )
                    }
                    else -> {
                        Text(
                            text = if (locked) "LOCK" else "--",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CozyColors.TextMuted,
                        )
                    }
                }
            }

            Text(
                text = label,
                fontSize = 11.5.sp,
                lineHeight = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    selected -> CozyColors.Terracotta
                    locked -> CozyColors.TextMuted
                    else -> CozyColors.TextPrimary
                },
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (pillText != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pillContainerColor)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    if (!pillIconName.isNullOrBlank()) {
                        PixelIcon(
                            name = pillIconName,
                            modifier = Modifier.size(11.dp),
                            fallbackTint = pillTextColor,
                        )
                    }
                    Text(
                        text = pillText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = pillTextColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        if (badgeText != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(50))
                    .background(badgeColor)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
                Text(
                    text = badgeText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = CozyColors.TextOnAccent,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
fun CozySectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(4.dp, 13.dp)
                .clip(RoundedCornerShape(50))
                .background(CozyColors.Terracotta),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = CozyColors.TextPrimary,
        )
    }
}
