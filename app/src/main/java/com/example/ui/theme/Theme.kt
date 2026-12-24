package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorMixSurface = androidx.compose.ui.graphics.Color(0xFF1A243B)

private val NexusDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = PureIce,
    primaryContainer = DeepCobalt,
    onPrimaryContainer = PureIce,
    secondary = Ultraviolet,
    onSecondary = PureIce,
    secondaryContainer = DeepViolet,
    onSecondaryContainer = PureIce,
    tertiary = ElectricCyan,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = PureIce,
    surface = Obsidian,
    onSurface = PureIce,
    surfaceVariant = GraphiteSurface,
    onSurfaceVariant = MetallicSilver,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = Obsidian,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = GraphiteSurface,
    surfaceContainerHighest = ColorMixSurface,
    outline = GraphiteBorder,
    outlineVariant = GraphiteBorder.copy(alpha = 0.55f),
    error = StatusCrimson,
    onError = PureIce,
)

val NexusShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NexusTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NexusDarkColorScheme,
        typography = NexusTypography,
        shapes = NexusShapes,
        content = content,
    )
}
