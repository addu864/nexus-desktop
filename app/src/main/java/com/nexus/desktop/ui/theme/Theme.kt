package com.nexus.desktop.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Accent = Color(0xFF4FC3F7)
val PanelColor = Color(0xF0181C24)
val TaskbarColor = Color(0xD90E1117)

private val NexusColors = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF00212E),
    secondary = Color(0xFF90CAF9),
    surface = Color(0xFF181C24),
    surfaceContainer = Color(0xFF1E232C),
    background = Color.Black,
)

@Composable
fun NexusTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NexusColors, content = content)
}
