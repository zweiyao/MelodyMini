package com.melodymini.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF90CAF9),
    onPrimary = Color.Black,
    secondary = Color(0xFF80DEEA),
    onSecondary = Color.Black,
    background = Color(0xFF141419),
    onBackground = Color.White,
    surface = Color(0xFF1E1E24),
    onSurface = Color.White,
    surfaceVariant = Color(0x59000000),
    onSurfaceVariant = Color(0xB3FFFFFF)
)

@Composable
fun MelodyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography(),
        content = content
    )
}
