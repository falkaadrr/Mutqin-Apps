package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val NeoColorScheme = lightColorScheme(
  primary = NeoPrimary,
  onPrimary = Color.White,
  secondary = NeoSecondaryBg,
  onSecondary = NeoText,
  background = NeoBackground,
  onBackground = NeoText,
  surface = NeoBackground,
  onSurface = NeoText,
  primaryContainer = NeoSecondaryBg,
  onPrimaryContainer = NeoText,
  secondaryContainer = NeoAccent,
  onSecondaryContainer = NeoText
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false, // Disable to stick to strict Neo Brutalism branding
  content: @Composable () -> Unit,
) {
  val colorScheme = NeoColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
