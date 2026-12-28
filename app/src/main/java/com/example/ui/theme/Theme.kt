package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = Color(0xFF8EA8FF),
    onPrimary = Color(0xFF0E1118),
    background = Color(0xFF0E1118),
    surface = Color(0xFF1A1F2B),
    onBackground = Color(0xFFF1F3F8),
    onSurface = Color(0xFFF1F3F8)
  )

private val LightColorScheme =
  lightColorScheme(
    primary = ThemeButtonBg,
    onPrimary = ThemeButtonOn,
    secondary = ThemeSettingsBg,
    tertiary = Pink40,
    background = ThemeBackground,
    surface = ThemeBackground,
    onBackground = ThemeTextPrimary,
    onSurface = ThemeTextPrimary,
    surfaceVariant = ThemeContainerBg,
    outline = ThemePlaceholder
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is disabled by default to keep geometric theme design consistent
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
