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

private val MeasureDarkColorScheme = darkColorScheme(
    primary = SignalAmber,
    onPrimary = Color(0xFF1A1200),
    primaryContainer = SignalAmberContainerDark,
    onPrimaryContainer = SignalAmberBright,
    secondary = PrecisionCyan,
    onSecondary = Color(0xFF001A16),
    secondaryContainer = PrecisionCyanContainerDark,
    onSecondaryContainer = PrecisionCyanBright,
    tertiary = SignalAmberBright,
    onTertiary = Color(0xFF1A1200),
    error = AlertCoral,
    onError = Color(0xFF280505),
    errorContainer = AlertCoralContainerDark,
    onErrorContainer = Color(0xFFFFB3B3),
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = Color(0xFF293546),
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1E2633),
)

private val MeasureLightColorScheme = lightColorScheme(
    primary = SignalAmberDark,
    onPrimary = Color.White,
    primaryContainer = SignalAmberContainerLight,
    onPrimaryContainer = Color(0xFF3E2A00),
    secondary = PrecisionCyanDark,
    onSecondary = Color.White,
    secondaryContainer = PrecisionCyanContainerLight,
    onSecondaryContainer = Color(0xFF003830),
    tertiary = SignalAmber,
    onTertiary = Color(0xFF1F1600),
    error = Color(0xFFD13438),
    onError = Color.White,
    errorContainer = AlertCoralContainerLight,
    onErrorContainer = Color(0xFF5D0A0C),
    background = PaperBg,
    onBackground = PaperTextPrimary,
    surface = PaperSurface,
    onSurface = PaperTextPrimary,
    surfaceVariant = PaperSurfaceElevated,
    onSurfaceVariant = PaperTextSecondary,
    surfaceContainerLowest = PaperSurface,
    surfaceContainerLow = Color(0xFFF9FAFC),
    surfaceContainer = PaperSurfaceElevated,
    surfaceContainerHigh = Color(0xFFE6EBF2),
    surfaceContainerHighest = Color(0xFFDCE3EC),
    outline = PaperOutline,
    outlineVariant = Color(0xFFE6EBF1),
)

val MeasureShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MeasureAnythingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MeasureDarkColorScheme else MeasureLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MeasureTypography,
        shapes = MeasureShapes,
        content = content
    )
}
