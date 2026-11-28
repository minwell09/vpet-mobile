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
 * Fixed 16-bit Stardew Valley / Cozy RPG color palette for Modular Paper Doll Creator.
 */
object StardewColors {
    val OuterWood = Color(0xFF2E221B)

    // Warm Parchment surfaces
    val Parchment = Color(0xFFF6E2B3)
    val ParchmentRecessed = Color(0xFFE8C688)
    val ParchmentLight = Color(0xFFFFF1CE)

    // 3-layer wooden bevel borders (#5C2C16 outer -> #D98A4E highlight -> #8C4724 shadow)
    val WoodBorderOuter = Color(0xFF5C2C16)
    val WoodHighlight = Color(0xFFD98A4E)
    val WoodShadow = Color(0xFF8C4724)
    val WoodPlaque = Color(0xFFA65A2A)

    // Typography
    val InkCoffee = Color(0xFF3B1E0E)
    val InkMuted = Color(0xFF6B3E23)
    val InkLight = Color(0xFFFFF6E0)

    // Accents
    val BrickRed = Color(0xFFC84B31)
    val BrickRedHighlight = Color(0xFFE37056)
    val BrickRedShadow = Color(0xFF8C2D19)
    val GoldenStraw = Color(0xFFF4A261)
    val GoldenBright = Color(0xFFFFE066)
    val ForestGreen = Color(0xFF4A7C59)
    val ForestGreenHighlight = Color(0xFF6FA87F)
    val ForestGreenShadow = Color(0xFF2E5238)

    // Cozy preview sky
    val SkyTop = Color(0xFF87CEEB)
    val SkyBottom = Color(0xFFA8D5BA)
    val CloudWhite = Color(0xFFEFF9FF)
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
    titleMedium = TextStyle(fontFamily = PixelBodyFont, fontSize = 21.sp, color = StardewColors.InkCoffee),
    bodyMedium = TextStyle(fontFamily = PixelBodyFont, fontSize = 18.sp, color = StardewColors.InkCoffee),
    labelLarge = TextStyle(fontFamily = PixelBodyFont, fontSize = 18.sp, color = StardewColors.InkCoffee),
    labelMedium = TextStyle(fontFamily = PixelBodyFont, fontSize = 16.sp, color = StardewColors.InkCoffee),
    labelSmall = TextStyle(fontFamily = PixelBodyFont, fontSize = 14.sp, color = StardewColors.InkMuted),
)

private val StardewColorScheme = lightColorScheme(
    primary = StardewColors.BrickRed,
    onPrimary = StardewColors.InkLight,
    secondary = StardewColors.ForestGreen,
    onSecondary = StardewColors.InkLight,
    background = StardewColors.OuterWood,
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
