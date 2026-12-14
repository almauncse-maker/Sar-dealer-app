package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FertilizerLightColorScheme = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = CardWhite,
  primaryContainer = SoftMint,
  onPrimaryContainer = EmeraldDark,
  secondary = EmeraldDark,
  onSecondary = CardWhite,
  secondaryContainer = SoftMint,
  onSecondaryContainer = SlateInk,
  tertiary = BlueText,
  onTertiary = CardWhite,
  tertiaryContainer = BlueSurface,
  onTertiaryContainer = BlueText,
  background = AppBackground,
  onBackground = SlateInk,
  surface = CardWhite,
  onSurface = SlateInk,
  surfaceVariant = SurfaceInset,
  onSurfaceVariant = SlateMuted,
  surfaceContainerLowest = CardWhite,
  surfaceContainerLow = NavBarBg,
  surfaceContainer = SurfaceInset,
  surfaceContainerHigh = SoftMint,
  outline = androidx.compose.ui.graphics.Color(0xFF64748B),
  outlineVariant = SlateBorder,
  error = CrimsonText,
  onError = CardWhite,
  errorContainer = CrimsonSurface,
  onErrorContainer = CrimsonText,
)

private val AppShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(16.dp),
  extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun SmartFertilizerTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = FertilizerLightColorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
