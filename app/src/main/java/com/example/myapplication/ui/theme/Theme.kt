package com.example.myapplication.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = GoodBlueDark,
    onPrimary = Color(0xFF051A3B),
    primaryContainer = GoodBlueContainerDark,
    onPrimaryContainer = Color(0xFFD8E8FF),
    secondary = AccentMint,
    onSecondary = Color(0xFF00201C),
    secondaryContainer = Color(0xFF153833),
    onSecondaryContainer = Color(0xFFC4F3EB),
    tertiary = AccentAmber,
    background = NightBackground,
    onBackground = NightInkPrimary,
    surface = NightSurface,
    onSurface = NightInkPrimary,
    surfaceVariant = NightSurfaceSubtle,
    onSurfaceVariant = NightInkSecondary,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurfaceSubtle,
    outline = NightOutline,
    outlineVariant = NightOutline,
    error = Color(0xFFFF6B6B)
)

private val LightColorScheme = lightColorScheme(
    primary = GoodBlue,
    onPrimary = Color.White,
    primaryContainer = GoodBlueContainer,
    onPrimaryContainer = Color(0xFF0B3578),
    secondary = AccentMint,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF7F3),
    onSecondaryContainer = Color(0xFF084B42),
    tertiary = AccentAmber,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = PaperSurface,
    onSurface = InkPrimary,
    surfaceVariant = PaperSurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLow = PaperSurface,
    surfaceContainer = PaperSurfaceSubtle,
    outline = PaperOutline,
    outlineVariant = PaperOutline,
    error = AccentCoral
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
