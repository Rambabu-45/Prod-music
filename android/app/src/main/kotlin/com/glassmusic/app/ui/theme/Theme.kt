package com.glassmusic.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val GlassDarkColorScheme = darkColorScheme(
  primary = AppleCrimson,
  onPrimary = TextPrimary,
  primaryContainer = AppleCrimsonSoft,
  secondary = TextSecondary,
  background = AppleObsidian,
  onBackground = TextPrimary,
  surface = AppleSurface,
  onSurface = TextPrimary,
  surfaceVariant = AppleSurfaceHigh,
  onSurfaceVariant = TextSecondary,
  outline = GlassStrokeBottom,
)

@Composable
fun GlassMusicTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = GlassDarkColorScheme,
    typography = GlassTypography,
    content = content,
  )
}
