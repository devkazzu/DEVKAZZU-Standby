package com.devkazzu.standby.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BaseColors = darkColorScheme(
    primary = Color(0xFFE8E8E8),
    onPrimary = Color(0xFF000000),
    secondary = Color(0xFFA0A0A0),
    onSecondary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFE8E8E8),
    surface = Color(0xFF151515),
    onSurface = Color(0xFFE8E8E8),
    surfaceVariant = Color(0xFF222222),
    onSurfaceVariant = Color(0xFFA0A0A0),
    outline = Color(0xFF353535),
)

@Composable
fun StandbyTheme(accent: Color, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BaseColors.copy(primary = accent, secondary = accent),
        content = content,
    )
}
