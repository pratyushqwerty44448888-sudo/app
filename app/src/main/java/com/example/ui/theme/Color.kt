package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.data.model.AccentPalette

// Core Brand & Instagram-inspired Palette
val CircleBlue = Color(0xFF0095F6)
val CircleBluePressed = Color(0xFF1877F2)
val CircleHeartRed = Color(0xFFFF3040)
val CircleCoral = Color(0xFFFD1D1D)
val CircleAmber = Color(0xFFF59E0B)
val CircleMagenta = Color(0xFFE1306C)
val CirclePurple = Color(0xFF8B5CF6)
val CircleEmerald = Color(0xFF10B981)

fun AccentPalette.primaryColor(): Color = when (this) {
  AccentPalette.BLUE -> CircleBlue
  AccentPalette.ROSE -> CircleMagenta
  AccentPalette.VIOLET -> CirclePurple
  AccentPalette.EMERALD -> CircleEmerald
  AccentPalette.AMBER -> CircleAmber
}

val StoryRingBrush = Brush.linearGradient(
  colors = listOf(
    Color(0xFFFEDA75),
    Color(0xFFFA7E1E),
    Color(0xFFD62976),
    Color(0xFF962FBF),
    Color(0xFF4F5BD5),
  )
)

// Light Mode Surfaces & Ink
val LightBackground = Color(0xFFFFFFFF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF4F4F5)
val LightSurfaceElevated = Color(0xFFFAFAFA)
val LightOnBackground = Color(0xFF0F0F12)
val LightOnSurfaceVariant = Color(0xFF6B7280)
val LightOutline = Color(0xFFE5E7EB)
val LightOutlineVariant = Color(0xFFF0F1F3)

// Dark Mode Surfaces & Ink (True OLED Black)
val DarkBackground = Color(0xFF000000)
val DarkSurface = Color(0xFF000000)
val DarkSurfaceVariant = Color(0xFF1A1A1E)
val DarkSurfaceElevated = Color(0xFF121215)
val DarkOnBackground = Color(0xFFFAFAFA)
val DarkOnSurfaceVariant = Color(0xFFA1A1AA)
val DarkOutline = Color(0xFF262629)
val DarkOutlineVariant = Color(0xFF1C1C1F)
