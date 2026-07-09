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
    primary = CleanDarkPrimary,
    onPrimary = Color(0xFF003254),
    primaryContainer = CleanDarkPrimaryContainer,
    onPrimaryContainer = Color(0xFFD1E4FF),
    secondary = CleanDarkTextSecondary,
    onSecondary = Color(0xFF2D3139),
    background = CleanDarkBg,
    onBackground = CleanDarkTextPrimary,
    surface = CleanDarkBg,
    onSurface = CleanDarkTextPrimary,
    surfaceVariant = CleanDarkSurfaceVariant,
    onSurfaceVariant = CleanDarkTextSecondary,
    outline = CleanDarkTextSecondary
  )

private val LightColorScheme =
  lightColorScheme(
    primary = CleanPrimary,
    onPrimary = CleanOnPrimary,
    primaryContainer = CleanPrimaryContainer,
    onPrimaryContainer = CleanOnPrimaryContainer,
    secondary = CleanTextSecondary,
    onSecondary = CleanOnPrimary,
    background = CleanBg,
    onBackground = CleanTextPrimary,
    surface = CleanBg,
    onSurface = CleanTextPrimary,
    surfaceVariant = CleanSurfaceVariant,
    onSurfaceVariant = CleanTextSecondary,
    outline = CleanOutline
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Disable dynamic color by default to ensure Clean Minimalism theme renders correctly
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
