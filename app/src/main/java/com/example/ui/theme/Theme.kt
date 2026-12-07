package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val StudioDarkColorScheme =
  darkColorScheme(
    primary = ChampagneGold,
    onPrimary = StudioBackground,
    primaryContainer = StudioSurfaceHighlight,
    onPrimaryContainer = ChampagneGold,
    secondary = StudioEmerald,
    onSecondary = StudioBackground,
    tertiary = StudioSapphire,
    onTertiary = StudioBackground,
    error = StudioCrimson,
    onError = TextPrimary,
    background = StudioBackground,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = StudioBorder,
  )

@Composable
fun AdityaPianoTheme(content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = StudioDarkColorScheme, typography = StudioTypography, content = content)
}
