package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AccentPalette

private fun buildDarkColorScheme(primaryAccent: Color) = darkColorScheme(
  primary = primaryAccent,
  onPrimary = Color.White,
  primaryContainer = primaryAccent.copy(alpha = 0.22f),
  onPrimaryContainer = Color.White,
  secondary = CircleMagenta,
  onSecondary = Color.White,
  secondaryContainer = DarkSurfaceVariant,
  onSecondaryContainer = DarkOnBackground,
  tertiary = CircleAmber,
  background = DarkBackground,
  onBackground = DarkOnBackground,
  surface = DarkSurface,
  onSurface = DarkOnBackground,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceVariant,
  surfaceContainerLowest = DarkBackground,
  surfaceContainerLow = DarkSurfaceElevated,
  surfaceContainer = DarkSurfaceVariant,
  outline = DarkOutline,
  outlineVariant = DarkOutlineVariant,
  error = CircleHeartRed,
  onError = Color.White,
)

private fun buildLightColorScheme(primaryAccent: Color) = lightColorScheme(
  primary = primaryAccent,
  onPrimary = Color.White,
  primaryContainer = primaryAccent.copy(alpha = 0.14f),
  onPrimaryContainer = DarkBackground,
  secondary = CircleMagenta,
  onSecondary = Color.White,
  secondaryContainer = LightSurfaceVariant,
  onSecondaryContainer = LightOnBackground,
  tertiary = CircleAmber,
  background = LightBackground,
  onBackground = LightOnBackground,
  surface = LightSurface,
  onSurface = LightOnBackground,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceVariant,
  surfaceContainerLowest = LightBackground,
  surfaceContainerLow = LightSurfaceElevated,
  surfaceContainer = LightSurfaceVariant,
  outline = LightOutline,
  outlineVariant = LightOutlineVariant,
  error = CircleHeartRed,
  onError = Color.White,
)

val CircleShapes = Shapes(
  extraSmall = RoundedCornerShape(6.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CircleTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  accentPalette: AccentPalette = AccentPalette.BLUE,
  content: @Composable () -> Unit,
) {
  val accentColor = accentPalette.primaryColor()
  val colorScheme = if (darkTheme) {
    buildDarkColorScheme(accentColor)
  } else {
    buildLightColorScheme(accentColor)
  }
  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = CircleShapes,
    content = content,
  )
}
