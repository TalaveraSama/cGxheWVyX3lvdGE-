package com.nova.iptv.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Dark, TV-friendly palette inspired by the OwnTV reference screenshots. */
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF1FB6FF),
    onPrimary = Color(0xFF00131F),
    primaryContainer = Color(0xFF0A2233),
    secondary = Color(0xFF8C6CFF),
    background = Color(0xFF070A0F),
    surface = Color(0xFF10151D),
    surfaceVariant = Color(0xFF1B232E),
    onBackground = Color(0xFFE7ECF2),
    onSurface = Color(0xFFE7ECF2),
    onSurfaceVariant = Color(0xFF9FB0C0),
    outline = Color(0xFF2A3543),
)

private val Typography = Typography()

@Composable
fun NovaTVTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content,
    )
}
