package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CampusFitLightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = OffWhiteBg,
    primaryContainer = CampusLime,
    onPrimaryContainer = ForestGreen,
    secondary = HydroTeal,
    onSecondary = CardWhite,
    secondaryContainer = HydroSoft,
    onSecondaryContainer = ForestGreen,
    tertiary = LimeDeepText,
    onTertiary = CardWhite,
    tertiaryContainer = LimeSoft,
    onTertiaryContainer = ForestGreen,
    background = OffWhiteBg,
    onBackground = ForestGreen,
    surface = CardWhite,
    onSurface = ForestGreen,
    surfaceVariant = SageTint,
    onSurfaceVariant = ForestMuted,
    surfaceContainerLowest = CardWhite,
    surfaceContainerLow = OffWhiteBg,
    surfaceContainer = SageTint,
    surfaceContainerHigh = SageTrack,
    surfaceContainerHighest = BorderSage,
    outline = BorderSage,
    outlineVariant = SageTrack,
    error = ErrorRust,
    onError = CardWhite,
    errorContainer = ErrorSoft,
    onErrorContainer = ErrorRust,
)

private val CampusFitShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CampusFitTheme(
    content: @Composable () -> Unit,
) {
    // Intentionally fixed light off-white, deep green, and lime palette for consistent readability.
    MaterialTheme(
        colorScheme = CampusFitLightColorScheme,
        typography = CampusFitTypography,
        shapes = CampusFitShapes,
        content = content,
    )
}
