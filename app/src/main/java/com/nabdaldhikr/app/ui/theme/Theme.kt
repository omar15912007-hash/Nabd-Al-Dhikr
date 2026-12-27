package com.nabdaldhikr.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalNabdColors = staticCompositionLocalOf { DarkNabdPalette }

object NabdTheme {
    val colors: NabdPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalNabdColors.current
}

private val DarkColorScheme = darkColorScheme(
    background = DarkNabdPalette.bg,
    surface = DarkNabdPalette.surface,
    primary = DarkNabdPalette.gold,
    onPrimary = DarkNabdPalette.onGold,
    onSurface = DarkNabdPalette.inkPrimary,
    onBackground = DarkNabdPalette.inkPrimary,
    secondary = DarkNabdPalette.goldMuted,
    onSecondary = DarkNabdPalette.onGold,
    surfaceVariant = DarkNabdPalette.bgElevated,
    onSurfaceVariant = DarkNabdPalette.inkSecondary,
    outline = DarkNabdPalette.border,
    tertiary = DarkNabdPalette.completed,
    error = DarkNabdPalette.danger
)

private val LightColorScheme = lightColorScheme(
    background = LightNabdPalette.bg,
    surface = LightNabdPalette.surface,
    primary = LightNabdPalette.gold,
    onPrimary = LightNabdPalette.onGold,
    onSurface = LightNabdPalette.inkPrimary,
    onBackground = LightNabdPalette.inkPrimary,
    secondary = LightNabdPalette.goldMuted,
    onSecondary = LightNabdPalette.onGold,
    surfaceVariant = LightNabdPalette.bgElevated,
    onSurfaceVariant = LightNabdPalette.inkSecondary,
    outline = LightNabdPalette.border,
    tertiary = LightNabdPalette.completed,
    error = LightNabdPalette.danger
)

@Composable
fun NabdAlDhikrTheme(
    isDarkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (isDarkTheme) DarkNabdPalette else LightNabdPalette
    val colorScheme = if (isDarkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalNabdColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
