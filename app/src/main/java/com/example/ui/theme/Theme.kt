package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TacticalColorScheme = darkColorScheme(
    primary = AmberCommand,
    onPrimary = TacticalObsidian,
    primaryContainer = TacticalSurfaceElevated,
    onPrimaryContainer = AmberGlow,
    secondary = TacticalCyan,
    onSecondary = TacticalObsidian,
    secondaryContainer = TacticalSurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = SignalEmerald,
    onTertiary = TacticalObsidian,
    background = TacticalObsidian,
    onBackground = TextPrimary,
    surface = TacticalSurface,
    onSurface = TextPrimary,
    surfaceVariant = TacticalSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = TacticalBorder,
    error = AlertCrimson,
    onError = TextPrimary
)

private val TacticalShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp)
)

@Composable
fun MichelWarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TacticalColorScheme,
        typography = WarTypography,
        shapes = TacticalShapes,
        content = content
    )
}
