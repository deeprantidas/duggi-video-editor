package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DuggiDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = InkOnAccent,
    primaryContainer = ElectricCyanDim,
    onPrimaryContainer = InkPrimary,
    secondary = CoralPulse,
    onSecondary = InkPrimary,
    secondaryContainer = CoralPulseSoft,
    onSecondaryContainer = InkPrimary,
    tertiary = AmberOverlay,
    onTertiary = InkOnAccent,
    background = ObsidianBase,
    onBackground = InkPrimary,
    surface = StudioSurface,
    onSurface = InkPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianBase,
    surfaceContainer = StudioSurface,
    surfaceContainerHigh = StudioSurfaceElevated,
    surfaceContainerHighest = StudioSurfaceBright,
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle,
)

private val DuggiShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DuggiTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DuggiDarkColorScheme,
        typography = Typography,
        shapes = DuggiShapes,
        content = content,
    )
}
