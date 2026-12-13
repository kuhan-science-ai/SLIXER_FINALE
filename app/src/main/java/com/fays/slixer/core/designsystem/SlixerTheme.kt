package com.fays.slixer.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Ink = Color(0xFF11121A)
private val Panel = Color(0xFF1B1D29)
private val Violet = Color(0xFF9B8CFF)
private val Mint = Color(0xFF82E0C2)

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

@Composable
fun SlixerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
