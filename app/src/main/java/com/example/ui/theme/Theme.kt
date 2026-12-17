package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CasaTelemetryColors(
  val online: Color,
  val warning: Color,
  val critical: Color,
  val cpuAccent: Color,
  val memoryAccent: Color,
  val networkDown: Color,
  val networkUp: Color,
  val diskAccent: Color,
  val cardBorder: Color,
)

val LocalCasaColors = staticCompositionLocalOf {
  CasaTelemetryColors(
    online = PulseEmerald,
    warning = PulseAmber,
    critical = PulseCoral,
    cpuAccent = CasaCyanGlow,
    memoryAccent = PulseViolet,
    networkDown = CasaBlue,
    networkUp = PulseEmerald,
    diskAccent = CasaIndigo,
    cardBorder = SlateOutlineDark,
  )
}

private val DarkColorScheme = darkColorScheme(
  primary = CasaBlue,
  onPrimary = SlateBgDark,
  primaryContainer = Color(0xFF0C3654),
  onPrimaryContainer = Color(0xFFBAE6FD),
  secondary = PulseEmerald,
  onSecondary = SlateBgDark,
  secondaryContainer = Color(0xFF0B3B2E),
  onSecondaryContainer = Color(0xFFA7F3D0),
  tertiary = PulseViolet,
  onTertiary = SlateBgDark,
  background = SlateBgDark,
  onBackground = TextPrimaryDark,
  surface = SlateSurfaceDark,
  onSurface = TextPrimaryDark,
  surfaceVariant = SlateSurfaceContainerDark,
  onSurfaceVariant = TextSecondaryDark,
  surfaceContainerLow = SlateSurfaceDark,
  surfaceContainer = SlateSurfaceContainerDark,
  surfaceContainerHigh = SlateSurfaceElevatedDark,
  outline = SlateOutlineDark,
  outlineVariant = Color(0xFF1F2B3E),
  error = PulseCoral,
  onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
  primary = CasaBlueDeep,
  onPrimary = Color.White,
  primaryContainer = Color(0xFFE0F2FE),
  onPrimaryContainer = Color(0xFF075985),
  secondary = PulseEmeraldDark,
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFD1FAE5),
  onSecondaryContainer = Color(0xFF065F46),
  tertiary = Color(0xFF6D28D9),
  onTertiary = Color.White,
  background = CloudBgLight,
  onBackground = TextPrimaryLight,
  surface = CloudSurfaceLight,
  onSurface = TextPrimaryLight,
  surfaceVariant = CloudSurfaceContainerLight,
  onSurfaceVariant = TextSecondaryLight,
  surfaceContainerLow = CloudSurfaceLight,
  surfaceContainer = CloudSurfaceContainerLight,
  surfaceContainerHigh = CloudSurfaceElevatedLight,
  outline = CloudOutlineLight,
  outlineVariant = Color(0xFFDCE4EF),
  error = PulseCoralDark,
  onError = Color.White,
)

private val CasaShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CasaPulseTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val telemetryColors = if (darkTheme) {
    CasaTelemetryColors(
      online = PulseEmerald,
      warning = PulseAmber,
      critical = PulseCoral,
      cpuAccent = CasaCyanGlow,
      memoryAccent = PulseViolet,
      networkDown = CasaBlue,
      networkUp = PulseEmerald,
      diskAccent = CasaIndigo,
      cardBorder = SlateOutlineDark,
    )
  } else {
    CasaTelemetryColors(
      online = PulseEmeraldDark,
      warning = PulseAmberDark,
      critical = PulseCoralDark,
      cpuAccent = CasaBlueDeep,
      memoryAccent = Color(0xFF7C3AED),
      networkDown = CasaBlueDeep,
      networkUp = PulseEmeraldDark,
      diskAccent = Color(0xFF4F46E5),
      cardBorder = CloudOutlineLight,
    )
  }

  CompositionLocalProvider(LocalCasaColors provides telemetryColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = CasaTypography,
      shapes = CasaShapes,
      content = content,
    )
  }
}
