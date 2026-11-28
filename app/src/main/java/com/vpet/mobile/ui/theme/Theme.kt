package com.vpet.mobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PixelStudioDarkColors = darkColorScheme(
    primary = Color(0xFF7CC6FE),
    onPrimary = Color(0xFF0A2438),
    primaryContainer = Color(0xFF1E3A52),
    onPrimaryContainer = Color(0xFFD5EEFF),
    secondary = Color(0xFF98E2A8),
    onSecondary = Color(0xFF0D2B16),
    secondaryContainer = Color(0xFF1F3D29),
    onSecondaryContainer = Color(0xFFD6F7DE),
    background = Color(0xFF12151C),
    onBackground = Color(0xFFE6EAF2),
    surface = Color(0xFF181C25),
    onSurface = Color(0xFFE6EAF2),
    surfaceVariant = Color(0xFF232938),
    onSurfaceVariant = Color(0xFFAAB4C8),
    outline = Color(0xFF3A4358),
    error = Color(0xFFFF8A8A),
)

@Composable
fun VPetMobileTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PixelStudioDarkColors,
        content = content,
    )
}
