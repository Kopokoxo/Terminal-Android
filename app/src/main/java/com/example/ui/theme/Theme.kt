package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val JackTermDarkColorScheme = darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = EmeraldOnAccent,
    primaryContainer = EmeraldAccentDim,
    onPrimaryContainer = EmeraldAccent,
    secondary = CyanAccent,
    onSecondary = Color(0xFF002433),
    secondaryContainer = Color(0xFF143040),
    onSecondaryContainer = CyanAccent,
    tertiary = AmberArmed,
    onTertiary = Color(0xFF2B1A00),
    tertiaryContainer = AmberArmedContainer,
    onTertiaryContainer = AmberArmed,
    background = ChromeObsidian,
    onBackground = ChromeTextPrimary,
    surface = ChromeSurface,
    onSurface = ChromeTextPrimary,
    surfaceVariant = ChromeSurfaceElevated,
    onSurfaceVariant = ChromeTextSecondary,
    surfaceContainerLowest = ChromeObsidian,
    surfaceContainerLow = ChromeSurface,
    surfaceContainer = ChromeSurfaceElevated,
    surfaceContainerHigh = ChromeSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2C3645),
    outline = ChromeBorder,
    outlineVariant = Color(0xFF1E2632),
    error = ErrorCrimson,
    onError = Color(0xFF330505),
    errorContainer = ErrorContainer,
    onErrorContainer = ErrorCrimson,
)

private val JackTermLightColorScheme = lightColorScheme(
    primary = Color(0xFF006C47),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB5F1D4),
    onPrimaryContainer = Color(0xFF002113),
    secondary = Color(0xFF00658B),
    onSecondary = Color.White,
    background = Color(0xFFF6F8FA),
    onBackground = Color(0xFF11161E),
    surface = Color.White,
    onSurface = Color(0xFF11161E),
    surfaceVariant = Color(0xFFECEFF4),
    onSurfaceVariant = Color(0xFF4B5563),
    outline = Color(0xFFD0D7DE),
    outlineVariant = Color(0xFFE5E9F0),
)

val JackTermShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun JackTermTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) JackTermDarkColorScheme else JackTermLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = JackTermShapes,
        content = content,
    )
}
