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
import com.example.data.preferences.ThemePreference

private val ZayonDarkColorScheme =
  darkColorScheme(
    primary = ZayonCyan,
    onPrimary = ZayonOnCyan,
    primaryContainer = ZayonCyanContainer,
    onPrimaryContainer = ZayonOnCyanContainer,
    secondary = ZayonLime,
    onSecondary = ZayonOnLime,
    secondaryContainer = ZayonLimeContainer,
    onSecondaryContainer = ZayonOnLimeContainer,
    tertiary = ZayonAmber,
    onTertiary = Color(0xFF281B00),
    tertiaryContainer = ZayonAmberContainer,
    onTertiaryContainer = Color(0xFFFFDF99),
    error = ZayonCrimson,
    onError = Color.White,
    errorContainer = ZayonCrimsonContainer,
    onErrorContainer = Color(0xFFFFB3C0),
    background = ZayonObsidian,
    onBackground = ZayonTextPrimary,
    surface = ZayonSurface,
    onSurface = ZayonTextPrimary,
    surfaceVariant = ZayonSurfaceHigh,
    onSurfaceVariant = ZayonTextSecondary,
    surfaceContainerLowest = ZayonObsidian,
    surfaceContainerLow = ZayonSurface,
    surfaceContainer = ZayonSurfaceContainer,
    surfaceContainerHigh = ZayonSurfaceHigh,
    outline = ZayonOutline,
    outlineVariant = ZayonOutlineSoft
  )

private val ZayonLightColorScheme =
  lightColorScheme(
    primary = ZayonLightCyan,
    onPrimary = Color.White,
    primaryContainer = ZayonLightCyanContainer,
    onPrimaryContainer = Color(0xFF002026),
    secondary = ZayonLightLime,
    onSecondary = Color.White,
    secondaryContainer = ZayonLightLimeContainer,
    onSecondaryContainer = Color(0xFF102400),
    tertiary = Color(0xFFB26A00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE5BA),
    onTertiaryContainer = Color(0xFF2D1700),
    error = Color(0xFFD12445),
    onError = Color.White,
    background = ZayonLightBg,
    onBackground = ZayonLightText,
    surface = ZayonLightSurface,
    onSurface = ZayonLightText,
    surfaceVariant = ZayonLightSurfaceHigh,
    onSurfaceVariant = ZayonLightTextMuted,
    surfaceContainerLow = ZayonLightSurface,
    surfaceContainer = ZayonLightSurfaceContainer,
    surfaceContainerHigh = ZayonLightSurfaceHigh,
    outline = ZayonLightOutline,
    outlineVariant = Color(0xFFDCE4F0)
  )

val ZayonShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
  )

@Composable
fun ZayonSpaceTheme(
  themePreference: ThemePreference = ThemePreference.DARK,
  content: @Composable () -> Unit
) {
  val useDark =
    when (themePreference) {
      ThemePreference.DARK -> true
      ThemePreference.LIGHT -> false
      ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
  val colorScheme = if (useDark) ZayonDarkColorScheme else ZayonLightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = ZayonTypography,
    shapes = ZayonShapes,
    content = content
  )
}
