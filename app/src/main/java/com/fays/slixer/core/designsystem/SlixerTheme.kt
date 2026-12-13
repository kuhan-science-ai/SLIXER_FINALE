package com.fays.slixer.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Ink = Color(0xFF11121A)
private val Panel = Color(0xFF1B1D29)
private val Violet = Color(0xFF9B8CFF)
private val Mint = Color(0xFF82E0C2)
private val LightSurface = Color(0xFFF7F6FC)

private val DarkColors = darkColorScheme(
    primary = Violet,
    secondary = Mint,
    background = Ink,
    surface = Panel,
    onPrimary = Ink,
    onBackground = Color(0xFFF3F1FB),
    onSurface = Color(0xFFF3F1FB),
    surfaceVariant = Color(0xFF292B39),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF6655C8),
    secondary = Color(0xFF167A62),
    background = LightSurface,
    surface = Color.White,
    surfaceVariant = Color(0xFFECEAF4),
)

@Composable
fun SlixerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}
