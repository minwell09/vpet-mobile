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
 * Fixed 16-bit Stardew Valley / Cozy RPG color palette.
 */
object StardewColors {
    // Outer backgrounds
    val OuterWood = Color(0xFF2E221B)
    val OuterMoss = Color(0xFF2E221B)

    // Parchment panels
    val Parchment = Color(0xFFF5D7A1)
    val ParchmentRecessed = Color(0xFFE4BE80)
    val ParchmentLight = Color(0xFFFCE7BE)

    // 3-layer wooden bevel borders
    val WoodBorderOuter = Color(0xFF4A2511)
    val WoodHighlight = Color(0xFFC97D42)
    val WoodMid = Color(0xFFB86F39)
    val WoodShadow = Color(0xFF7A3E1D)
    val WoodPlaque = Color(0xFF9C592B)

    // Typography
    val InkCoffee = Color(0xFF3B1E0E)
    val InkMuted = Color(0xFF6B3E23)
    val InkLight = Color(0xFFFFF5DF)

    // Accents & Active states
    val BrickRed = Color(0xFFC84B31)
    val BrickRedHighlight = Color(0xFFE37056)
    val BrickRedShadow = Color(0xFF8C2D19)

    val GoldenStraw = Color(0xFFF4A261)
    val GoldenBright = Color(0xFFFFE066)

    // Forest Green action button
    val ForestGreen = Color(0xFF4A7C59)
    val ForestGreenHighlight = Color(0xFF6FA87F)
    val ForestGreenShadow = Color(0xFF2E5238)

    // Sky & Grass pedestal for Preview
    val SkyTop = Color(0xFF87CEEB)
    val SkyBottom = Color(0xFFA8D5BA)
    val CloudWhite = Color(0xFFEFF9FF)
    val GrassTop = Color(0xFF5DA954)
    val GrassHighlight = Color(0xFF82CA6E)
    val GrassShadow = Color(0xFF3F7A39)
    val DirtBase = Color(0xFF8B5A2B)
    val DirtDark = Color(0xFF5E3A19)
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

private val StardewTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = PixelBodyFont,
        fontSize = 26.sp,
        lineHeight = 28.sp,
        color = StardewColors.InkCoffee,
    ),
    titleMedium = TextStyle(
        fontFamily = PixelBodyFont,
        fontSize = 22.sp,
        lineHeight = 24.sp,
        color = StardewColors.InkCoffee,
    ),
    titleSmall = TextStyle(
        fontFamily = PixelBodyFont,
        fontSize = 19.sp,
        lineHeight = 21.sp,
        color = StardewColors.InkCoffee,
    ),
    bodyLarge = TextStyle(
        fontFamily = PixelBodyFont,
        fontSize = 20.sp,
        lineHeight = 22.sp,
        color = StardewColors.InkCoffee,
    ),
    bodyMedium = TextStyle(
        fontFamily = PixelBodyFont,
        fontSize = 18.sp,
        lineHeight = 20.sp,
        color = StardewColors.InkCoffee,
    ),
    bodySmall = TextStyle(
        fontFamily = PixelBodyFont,
        fontSize = 16.sp,
        lineHeight = 18.sp,
        color = StardewColors.InkMuted,
    ),
    labelLarge = TextStyle(
        fontFamily = PixelBodyFont,
        fontSize = 19.sp,
        lineHeight = 20.sp,
        color = StardewColors.InkCoffee,
    ),
    labelMedium = TextStyle(
        fontFamily = PixelBodyFont,
        fontSize = 17.sp,
        lineHeight = 18.sp,
        color = StardewColors.InkCoffee,
    ),
    labelSmall = TextStyle(
        fontFamily = PixelBodyFont,
        fontSize = 15.sp,
        lineHeight = 16.sp,
        color = StardewColors.InkMuted,
    ),
)

private val StardewColorScheme = lightColorScheme(
    primary = StardewColors.BrickRed,
    onPrimary = StardewColors.InkLight,
    secondary = StardewColors.ForestGreen,
    onSecondary = StardewColors.InkLight,
    background = StardewColors.OuterMoss,
    onBackground = StardewColors.InkCoffee,
    surface = StardewColors.Parchment,
    onSurface = StardewColors.InkCoffee,
    surfaceVariant = StardewColors.ParchmentRecessed,
    onSurfaceVariant = StardewColors.InkMuted,
    outline = StardewColors.WoodBorderOuter,
)

@Composable
fun VPetMobileTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StardewColorScheme,
        typography = StardewTypography,
        content = content,
    )
}
