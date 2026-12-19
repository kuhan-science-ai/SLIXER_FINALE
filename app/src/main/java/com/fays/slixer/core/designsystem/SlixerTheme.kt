package com.fays.slixer.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp

private val DiscordBackground = Color(0xFF313338)
private val DiscordPanel = Color(0xFF2B2D31)
private val DiscordForeground = Color(0xFFDBDEE1)
private val DiscordSecondary = Color(0xFF949BA4)
private val DiscordAccent = Color(0xFF5865F2)

private val DiscordBody = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontSize = 16.sp,
    fontWeight = FontWeight.Normal,
    lineHeight = 22.sp,
    letterSpacing = 0.sp,
    textAlign = TextAlign.Left,
)

private val DiscordHeading = DiscordBody.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 27.5.sp)
private val DiscordSmall = DiscordBody.copy(fontSize = 12.sp, lineHeight = 16.5.sp)

private val DiscordTypography = Typography().copy(
    displayLarge = DiscordHeading,
    displayMedium = DiscordHeading,
    displaySmall = DiscordHeading,
    headlineLarge = DiscordHeading,
    headlineMedium = DiscordHeading,
    headlineSmall = DiscordHeading,
    titleLarge = DiscordHeading,
    titleMedium = DiscordBody,
    titleSmall = DiscordBody,
    bodyLarge = DiscordBody,
    bodyMedium = DiscordBody,
    bodySmall = DiscordSmall,
    labelLarge = DiscordBody,
    labelMedium = DiscordSmall,
    labelSmall = DiscordSmall,
)

private val DarkColors = darkColorScheme(
    primary = DiscordAccent,
    secondary = DiscordSecondary,
    background = DiscordBackground,
    surface = DiscordBackground,
    onPrimary = Color.White,
    onBackground = DiscordForeground,
    onSurface = DiscordForeground,
    surfaceVariant = DiscordPanel,
    onSurfaceVariant = DiscordSecondary,
)

@Composable
fun SlixerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, typography = DiscordTypography, content = content)
}
