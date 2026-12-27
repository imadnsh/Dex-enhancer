package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CockpitColorScheme = darkColorScheme(
    primary = CyanPulse,
    onPrimary = OnCyan,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanPulse,
    secondary = EmeraldSignal,
    onSecondary = OnEmerald,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldSignal,
    tertiary = AmberWave,
    onTertiary = ObsidianCanvas,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberWave,
    error = CoralAlert,
    onError = ObsidianCanvas,
    errorContainer = CoralContainer,
    onErrorContainer = CoralAlert,
    background = ObsidianCanvas,
    onBackground = InkPrimary,
    surface = CockpitSurface,
    onSurface = InkPrimary,
    surfaceVariant = CockpitCard,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = CockpitSurface,
    surfaceContainer = CockpitCard,
    surfaceContainerHigh = CockpitCardElevated,
    surfaceContainerHighest = CockpitCardElevated,
    outline = CockpitOutline,
    outlineVariant = CockpitOutlineSubtle,
)

val CockpitShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun DeXLinkTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CockpitColorScheme,
        typography = AppTypography,
        shapes = CockpitShapes,
        content = content,
    )
}
