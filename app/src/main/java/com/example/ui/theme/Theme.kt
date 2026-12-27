package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
  primary = CyanPrimaryDark,
  onPrimary = OnCyanPrimaryDark,
  primaryContainer = CyanContainerDark,
  onPrimaryContainer = OnCyanContainerDark,
  secondary = EmeraldSecondaryDark,
  onSecondary = OnEmeraldSecondaryDark,
  secondaryContainer = EmeraldContainerDark,
  onSecondaryContainer = OnEmeraldContainerDark,
  tertiary = AmberTertiaryDark,
  onTertiary = OnAmberTertiaryDark,
  tertiaryContainer = AmberContainerDark,
  onTertiaryContainer = OnAmberContainerDark,
  background = ObsidianBg,
  onBackground = TextPrimaryDark,
  surface = SlateSurface,
  onSurface = TextPrimaryDark,
  surfaceVariant = SlateSurfaceVariant,
  onSurfaceVariant = TextSecondaryDark,
  surfaceContainer = SlateSurface,
  surfaceContainerHigh = SlateSurfaceHigh,
  outline = SlateOutline,
  error = ErrorDark,
  onError = OnErrorDark,
  errorContainer = ErrorContainerDark,
  onErrorContainer = OnErrorContainerDark,
)

private val LightColorScheme = lightColorScheme(
  primary = CyanPrimaryLight,
  onPrimary = OnCyanPrimaryLight,
  primaryContainer = CyanContainerLight,
  onPrimaryContainer = OnCyanContainerLight,
  secondary = EmeraldSecondaryLight,
  onSecondary = OnEmeraldSecondaryLight,
  secondaryContainer = EmeraldContainerLight,
  onSecondaryContainer = OnEmeraldContainerLight,
  tertiary = AmberTertiaryLight,
  onTertiary = OnAmberTertiaryLight,
  tertiaryContainer = AmberContainerLight,
  onTertiaryContainer = OnAmberContainerLight,
  background = LightBg,
  onBackground = TextPrimaryLight,
  surface = LightSurface,
  onSurface = TextPrimaryLight,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = TextSecondaryLight,
  outline = LightOutline,
)

val StomoShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
)

@Composable
fun StomoSpoofTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    darkTheme -> DarkColorScheme
    else -> LightColorScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = StomoShapes,
    content = content,
  )
}
