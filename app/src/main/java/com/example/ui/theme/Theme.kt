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
import com.example.domain.model.ThemeMode

private val AlawniShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
)

@Composable
fun AlawniEdgeTheme(
  themeMode: ThemeMode = ThemeMode.DARK,
  accentColorArgb: Long = 0xFF38BDF8L,
  content: @Composable () -> Unit,
) {
  val isDark =
    when (themeMode) {
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }

  val accent = Color(accentColorArgb.toInt())
  val colorScheme =
    if (isDark) {
      darkColorScheme(
        primary = accent,
        onPrimary = Color(0xFF061326),
        primaryContainer = accent.copy(alpha = 0.22f),
        onPrimaryContainer = Color(0xFFE0F2FE),
        secondary = DeepIndigo,
        onSecondary = Color.White,
        secondaryContainer = DeepIndigo.copy(alpha = 0.22f),
        onSecondaryContainer = Color(0xFFE0E7FF),
        tertiary = EmeraldMint,
        background = MidnightBg,
        onBackground = Color(0xFFF1F5F9),
        surface = MidnightSurface,
        onSurface = Color(0xFFF1F5F9),
        surfaceVariant = MidnightSurfaceVariant,
        onSurfaceVariant = Color(0xFFCBD5E1),
        outline = MidnightOutline,
        error = Color(0xFFF87171),
      )
    } else {
      lightColorScheme(
        primary = accent,
        onPrimary = Color.White,
        primaryContainer = accent.copy(alpha = 0.16f),
        onPrimaryContainer = Color(0xFF0C4A6E),
        secondary = DeepIndigo,
        onSecondary = Color.White,
        secondaryContainer = DeepIndigo.copy(alpha = 0.14f),
        onSecondaryContainer = Color(0xFF312E81),
        tertiary = EmeraldMint,
        background = LightBg,
        onBackground = Color(0xFF0F172A),
        surface = LightSurface,
        onSurface = Color(0xFF0F172A),
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = Color(0xFF475569),
        outline = LightOutline,
        error = Color(0xFFDC2626),
      )
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AlawniTypography,
    shapes = AlawniShapes,
    content = content,
  )
}
