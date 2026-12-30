package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PokeRealmColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = SunGold,
    onSecondary = CanopyDeep,
    secondaryContainer = SunGoldContainer,
    onSecondaryContainer = SunGoldOnContainer,
    tertiary = ArcaneCyan,
    onTertiary = CanopyDeep,
    background = CanopyDeep,
    onBackground = TextPrimary,
    surface = CanopyBase,
    onSurface = TextPrimary,
    surfaceVariant = CanopySurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CanopyDeep,
    surfaceContainerLow = CanopyBase,
    surfaceContainer = CanopySurface,
    surfaceContainerHigh = CanopySurfaceHigh,
    surfaceContainerHighest = CanopyOutline,
    outline = CanopyOutline,
    outlineVariant = CanopySurfaceHigh,
    error = CoralFlame,
    onError = CanopyDeep
)

private val PokeRealmShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PokeRealmTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PokeRealmColorScheme,
        typography = PokeRealmTypography,
        shapes = PokeRealmShapes,
        content = content
    )
}
