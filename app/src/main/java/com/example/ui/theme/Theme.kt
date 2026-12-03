package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SkyLightColorScheme = lightColorScheme(
    primary = SkyPrimary,
    onPrimary = Color.White,
    primaryContainer = SkySoftContainer,
    onPrimaryContainer = SkyOnSoftContainer,
    secondary = SkyPrimaryBright,
    onSecondary = Color.White,
    secondaryContainer = SkySoftPill,
    onSecondaryContainer = SkyOnSoftContainer,
    tertiary = SkyCyanAccent,
    onTertiary = Color.White,
    background = SkyBackground,
    onBackground = TextPrimary,
    surface = SkySurface,
    onSurface = TextPrimary,
    surfaceVariant = SkySurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = SkyCardBorder,
    error = ExitRed,
    onError = Color.White,
    errorContainer = ExitRedSoft,
    onErrorContainer = ExitRed
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RingtoneCutterTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SkyLightColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
