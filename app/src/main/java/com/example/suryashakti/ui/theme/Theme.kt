package com.example.suryashakti.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = Yellow,
    secondary = DarkYellow,
    tertiary = White,
    background = Black,
    surface = Gray,
    onPrimary = Black,
    onSecondary = Black,
    onTertiary = Black,
    onBackground = Yellow,
    onSurface = Yellow,
)

private val LightColorScheme = lightColorScheme(
    primary = Yellow,
    secondary = DarkYellow,
    tertiary = Black,
    background = Black, // Keeping it black/yellow for high contrast even in light mode
    surface = Gray,
    onPrimary = Black,
    onSecondary = Black,
    onTertiary = White,
    onBackground = Yellow,
    onSurface = Yellow,
)

@Composable
fun SuryaShaktiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

