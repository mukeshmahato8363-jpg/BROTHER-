package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BrotherDarkColorScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF281D52),
    onPrimaryContainer = Color(0xFFE9D5FF),
    secondary = AzureSecondary,
    onSecondary = Color(0xFF041C2C),
    secondaryContainer = Color(0xFF0F2940),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = EmeraldSuccess,
    onTertiary = Color(0xFF05241A),
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = MidnightBg,
    onBackground = TextPrimary,
    surface = SurfaceObsidian,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceSlate,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = MidnightBg,
    surfaceContainerLow = SurfaceObsidian,
    surfaceContainer = SurfaceSlate,
    surfaceContainerHigh = SurfaceGlass,
    surfaceContainerHighest = SurfaceElevated,
    outline = BorderSubtle,
    outlineVariant = Color(0xFF1E233A),
    error = CoralError,
    onError = Color(0xFF310A0D),
    errorContainer = CoralContainer,
    onErrorContainer = Color(0xFFFECACA),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BrotherHtmlTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = BrotherDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
