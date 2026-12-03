package com.example.myhealthapp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GoogleHealthLightColorScheme = lightColorScheme(
    primary = HealthPrimary,
    onPrimary = HealthOnPrimary,
    primaryContainer = HealthPrimaryContainer,
    onPrimaryContainer = HealthOnPrimaryContainer,
    secondary = HealthSecondary,
    onSecondary = HealthOnSecondary,
    secondaryContainer = HealthSecondaryContainer,
    onSecondaryContainer = HealthOnSecondaryContainer,
    tertiary = HealthTertiary,
    onTertiary = HealthOnTertiary,
    tertiaryContainer = HealthTertiaryContainer,
    onTertiaryContainer = HealthOnTertiaryContainer,
    background = HealthBackground,
    onBackground = HealthOnBackground,
    surface = HealthSurface,
    onSurface = HealthOnSurface,
    surfaceVariant = HealthSurfaceVariant,
    onSurfaceVariant = HealthOnSurfaceVariant,
    surfaceContainerLowest = HealthSurface,
    surfaceContainerLow = ColorTokens.CardSurface,
    surfaceContainer = ColorTokens.NavBarSurface,
    surfaceContainerHigh = HealthSurfaceVariant,
    outline = HealthOutline,
    outlineVariant = HealthOutlineVariant
)

private object ColorTokens {
    val CardSurface = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
    val NavBarSurface = androidx.compose.ui.graphics.Color(0xFFFFFFFF)
}

val HealthShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyHealthAppTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GoogleHealthLightColorScheme,
        typography = Typography,
        shapes = HealthShapes,
        content = content
    )
}
