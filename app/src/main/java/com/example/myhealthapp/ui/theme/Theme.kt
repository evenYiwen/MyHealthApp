package com.example.myhealthapp.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val GoogleHealthLightColorScheme = lightColorScheme(
    primary = HealthPrimaryLight,
    onPrimary = HealthOnPrimaryLight,
    primaryContainer = HealthPrimaryContainerLight,
    onPrimaryContainer = HealthOnPrimaryContainerLight,
    secondary = HealthSecondaryLight,
    onSecondary = HealthOnSecondaryLight,
    secondaryContainer = HealthSecondaryContainerLight,
    onSecondaryContainer = HealthOnSecondaryContainerLight,
    tertiary = HealthTertiaryLight,
    onTertiary = HealthOnTertiaryLight,
    tertiaryContainer = HealthTertiaryContainerLight,
    onTertiaryContainer = HealthOnTertiaryContainerLight,
    background = HealthBackgroundLight,
    onBackground = HealthOnBackgroundLight,
    surface = HealthSurfaceLight,
    onSurface = HealthOnSurfaceLight,
    surfaceVariant = HealthSurfaceVariantLight,
    onSurfaceVariant = HealthOnSurfaceVariantLight,
    surfaceContainerLowest = HealthSurfaceLight,
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = HealthSurfaceVariantLight,
    outline = HealthOutlineLight,
    outlineVariant = HealthOutlineVariantLight
)

private val GoogleHealthDarkColorScheme = darkColorScheme(
    primary = HealthPrimaryDark,
    onPrimary = HealthOnPrimaryDark,
    primaryContainer = HealthPrimaryContainerDark,
    onPrimaryContainer = HealthOnPrimaryContainerDark,
    secondary = HealthSecondaryDark,
    onSecondary = HealthOnSecondaryDark,
    secondaryContainer = HealthSecondaryContainerDark,
    onSecondaryContainer = HealthOnSecondaryContainerDark,
    tertiary = HealthTertiaryDark,
    onTertiary = HealthOnTertiaryDark,
    tertiaryContainer = HealthTertiaryContainerDark,
    onTertiaryContainer = HealthOnTertiaryContainerDark,
    background = HealthBackgroundDark,
    onBackground = HealthOnBackgroundDark,
    surface = HealthSurfaceDark,
    onSurface = HealthOnSurfaceDark,
    surfaceVariant = HealthSurfaceVariantDark,
    onSurfaceVariant = HealthOnSurfaceVariantDark,
    surfaceContainerLowest = HealthSurfaceContainerLowestDark,
    surfaceContainerLow = HealthSurfaceContainerLowDark,
    surfaceContainer = HealthSurfaceContainerDark,
    surfaceContainerHigh = HealthSurfaceContainerHighDark,
    outline = HealthOutlineDark,
    outlineVariant = HealthOutlineVariantDark
)

val HealthShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val MaterialTheme.healthColors: HealthSemanticColors
    @Composable
    @ReadOnlyComposable
    get() = LocalHealthSemanticColors.current

@Composable
fun MyHealthAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> GoogleHealthDarkColorScheme
        else -> GoogleHealthLightColorScheme
    }

    val semanticColors = if (darkTheme) DarkHealthSemanticColors else LightHealthSemanticColors

    CompositionLocalProvider(LocalHealthSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = HealthShapes,
            content = content
        )
    }
}
