package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorPrimaryTint = androidx.compose.ui.graphics.Color(0xFFC8CEFF)

private val StudioDarkColorScheme = darkColorScheme(
    primary = StudioIndigo,
    onPrimary = StudioIndigoOn,
    primaryContainer = StudioIndigoDim,
    onPrimaryContainer = ColorPrimaryTint,
    secondary = StudioCyan,
    onSecondary = StudioCyanOn,
    secondaryContainer = StudioCyanDim,
    onSecondaryContainer = StudioCyan,
    tertiary = StudioMagenta,
    onTertiary = StudioObsidian,
    tertiaryContainer = StudioCoralDim,
    onTertiaryContainer = StudioCoral,
    background = StudioObsidian,
    onBackground = StudioTextPrimary,
    surface = StudioSurface,
    onSurface = StudioTextPrimary,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = StudioTextSecondary,
    surfaceContainerLowest = StudioObsidian,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceHighest,
    surfaceContainerHighest = StudioBorder,
    outline = StudioBorder,
    outlineVariant = StudioBorder.copy(alpha = 0.55f),
    error = StudioError,
    onError = StudioObsidian,
    errorContainer = StudioErrorContainer,
    onErrorContainer = StudioError
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ReelCloneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        typography = AppTypography,
        shapes = StudioShapes,
        content = content
    )
}
