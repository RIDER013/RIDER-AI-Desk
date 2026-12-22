package com.rider.aidesk.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DeskColors = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8E7FF),
    onPrimaryContainer = Color(0xFF211B72),
    secondary = Color(0xFF0F766E),
    background = Color(0xFFF6F7FB),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEEF0F6),
    onSurface = Color(0xFF171923),
    onSurfaceVariant = Color(0xFF626779)
)

@Composable
fun AiDeskTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DeskColors,
        content = content
    )
}
