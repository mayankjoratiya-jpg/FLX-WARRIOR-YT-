package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ArenaDarkColorScheme = darkColorScheme(
  primary = CyanPulse,
  onPrimary = ArenaObsidian,
  primaryContainer = CyanDim,
  onPrimaryContainer = CyanGlow,
  secondary = CrimsonLaser,
  onSecondary = TextPrimary,
  secondaryContainer = CrimsonDim,
  onSecondaryContainer = CrimsonSoft,
  tertiary = AmberTactical,
  onTertiary = ArenaObsidian,
  background = ArenaObsidian,
  onBackground = TextPrimary,
  surface = ArenaSurface,
  onSurface = TextPrimary,
  surfaceVariant = ArenaSurfaceElevated,
  onSurfaceVariant = TextSecondary,
  outline = ArenaOutline,
  outlineVariant = ArenaOutlineBright,
  error = CrimsonLaser,
  onError = TextPrimary,
)

private val ArenaShapes = Shapes(
  small = RoundedCornerShape(6.dp),
  medium = RoundedCornerShape(10.dp),
  large = RoundedCornerShape(16.dp),
  extraLarge = RoundedCornerShape(22.dp),
)

@Composable
fun ArenaFireTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = ArenaDarkColorScheme,
    typography = ArenaTypography,
    shapes = ArenaShapes,
    content = content,
  )
}
