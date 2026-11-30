package com.vpet.mobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.vpet.mobile.R

/**
 * Modern Cozy Pixel color palette — warm ivory, soft cream, gentle wood tones,
 * and pastel-vibrant stat accents.
 */
object CozyColors {
    val IvorySurface = Color(0xFFFFFDF7)
    val CreamSheet = Color(0xFFFAF6F0)
    val CreamSoft = Color(0xFFF3ECE1)
    val CreamHighlight = Color(0xFFFFFFFF)

    val BorderWarm = Color(0xFF785A46)
    val BorderDeep = Color(0xFF6B4E3D)
    val BorderSoft = Color(0xFFE2D5C5)

    val TextPrimary = Color(0xFF3E2723)
    val TextSecondary = Color(0xFF785A46)
    val TextMuted = Color(0xFF9C816E)
    val TextOnAccent = Color(0xFFFFFDF7)

    // Stat colors
    val StatHunger = Color(0xFFF59E0B)     // Amber
    val StatHungerBg = Color(0xFFFEF3C7)
    val StatEnergy = Color(0xFF38BDF8)     // Sky
    val StatEnergyBg = Color(0xFFE0F2FE)
    val StatMood = Color(0xFFF472B6)       // Pink
    val StatMoodBg = Color(0xFFFCE7F3)
    val StatHealth = Color(0xFF10B981)     // Emerald
    val StatHealthBg = Color(0xFFD1FAE5)

    // Accents
    val Terracotta = Color(0xFFD96B4B)
    val TerracottaSoft = Color(0xFFFBEAE4)
    val SageGreen = Color(0xFF10B981)
    val SageGreenDark = Color(0xFF059669)
    val GoldCoin = Color(0xFFF59E0B)
    val GoldCoinBg = Color(0xFFFEF3C7)
    val UrgentRed = Color(0xFFEF4444)
    val UrgentRedBg = Color(0xFFFEE2E2)

    // Scenic Sky & Stage
    val SkyTop = Color(0xFFBAE6FD)
    val SkyBottom = Color(0xFFE0F2FE)
    val CloudFront = Color(0xFFFFFFFF)
    val CloudBack = Color(0xFFEBF7FF)
    val GrassTop = Color(0xFF6EE7B7)
    val GrassMid = Color(0xFF34D399)
    val GrassShadow = Color(0xFF10B981)
    val WoodTop = Color(0xFFD99B66)
    val WoodMid = Color(0xFFB87948)
    val WoodDark = Color(0xFF785A46)
}

/**
 * Legacy palette kept for compatibility with existing references.
 */
object StardewColors {
    val OuterWood = Color(0xFF2E221B)
    val Parchment = CozyColors.CreamSheet
    val ParchmentRecessed = CozyColors.CreamSoft
    val ParchmentLight = CozyColors.IvorySurface
    val WoodBorderOuter = CozyColors.BorderDeep
    val WoodHighlight = CozyColors.WoodTop
    val WoodShadow = CozyColors.BorderWarm
    val WoodPlaque = CozyColors.WoodMid
    val InkCoffee = CozyColors.TextPrimary
    val InkMuted = CozyColors.TextSecondary
    val InkLight = CozyColors.TextOnAccent
    val BrickRed = CozyColors.Terracotta
    val BrickRedHighlight = Color(0xFFE88A6E)
    val BrickRedShadow = Color(0xFFB54B2E)
    val GoldenStraw = CozyColors.StatHunger
    val GoldenBright = Color(0xFFFDE68A)
    val ForestGreen = CozyColors.SageGreen
    val ForestGreenHighlight = Color(0xFF34D399)
    val ForestGreenShadow = CozyColors.SageGreenDark
    val SkyTop = CozyColors.SkyTop
    val SkyBottom = CozyColors.SkyBottom
    val CloudWhite = CozyColors.CloudFront
}

val PixelBodyFont = FontFamily(
    Font(R.font.vt323_regular, FontWeight.Normal),
    Font(R.font.vt323_regular, FontWeight.Medium),
    Font(R.font.vt323_regular, FontWeight.SemiBold),
    Font(R.font.vt323_regular, FontWeight.Bold),
)

val PixelDisplayFont = FontFamily(
    Font(R.font.press_start_2p, FontWeight.Normal),
    Font(R.font.press_start_2p, FontWeight.Bold),
)

private val CozyTypography = Typography(
    titleMedium = TextStyle(fontFamily = PixelBodyFont, fontSize = 20.sp, color = CozyColors.TextPrimary),
    bodyMedium = TextStyle(fontFamily = PixelBodyFont, fontSize = 17.sp, color = CozyColors.TextPrimary),
    labelLarge = TextStyle(fontFamily = PixelBodyFont, fontSize = 17.sp, color = CozyColors.TextPrimary),
    labelMedium = TextStyle(fontFamily = PixelBodyFont, fontSize = 15.sp, color = CozyColors.TextPrimary),
    labelSmall = TextStyle(fontFamily = PixelBodyFont, fontSize = 13.sp, color = CozyColors.TextSecondary),
)

private val CozyColorScheme = lightColorScheme(
    primary = CozyColors.Terracotta,
    onPrimary = CozyColors.TextOnAccent,
    secondary = CozyColors.SageGreen,
    onSecondary = CozyColors.TextOnAccent,
    background = CozyColors.SkyTop,
    onBackground = CozyColors.TextPrimary,
    surface = CozyColors.IvorySurface,
    onSurface = CozyColors.TextPrimary,
    surfaceVariant = CozyColors.CreamSoft,
    onSurfaceVariant = CozyColors.TextSecondary,
    outline = CozyColors.BorderWarm,
)

@Composable
fun VPetMobileTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CozyColorScheme,
        typography = CozyTypography,
        content = content,
    )
}
