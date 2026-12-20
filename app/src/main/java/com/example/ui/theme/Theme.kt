package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val EclipseDarkColorScheme = darkColorScheme(
    primary = CoronaAmber,
    onPrimary = OnCoronaAmber,
    primaryContainer = EclipseGoldContainer,
    onPrimaryContainer = OnEclipseGoldContainer,
    secondary = PulsarCyan,
    onSecondary = OnPulsarCyan,
    secondaryContainer = PulsarContainer,
    onSecondaryContainer = OnPulsarContainer,
    tertiary = NebulaRose,
    onTertiary = OnNebulaRose,
    tertiaryContainer = NebulaContainer,
    onTertiaryContainer = OnNebulaContainer,
    background = VoidBackground,
    onBackground = StarlightInk,
    surface = DeepOrbitSurface,
    onSurface = StarlightInk,
    surfaceVariant = PenumbraSurfaceHigh,
    onSurfaceVariant = StarlightMuted,
    surfaceContainerLowest = VoidBackground,
    surfaceContainerLow = DeepOrbitSurface,
    surfaceContainer = PenumbraSurface,
    surfaceContainerHigh = PenumbraSurfaceHigh,
    surfaceContainerHighest = UmbraSurfaceHighest,
    outline = OrbitalBorder,
    outlineVariant = OrbitalBorderSubtle,
    error = FlareError,
    onError = VoidBackground,
    errorContainer = FlareErrorContainer,
    onErrorContainer = Color(0xFFFFD8D8),
)

private val EclipseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun EclipseStudioTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = EclipseDarkColorScheme,
        typography = EclipseTypography,
        shapes = EclipseShapes,
        content = content,
    )
}
