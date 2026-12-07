package com.example.myhealthapp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Google Health inspired Light palette
internal val HealthPrimaryLight = Color(0xFF006B5E)
internal val HealthOnPrimaryLight = Color(0xFFFFFFFF)
internal val HealthPrimaryContainerLight = Color(0xFFD2F4EC)
internal val HealthOnPrimaryContainerLight = Color(0xFF00201B)

internal val HealthSecondaryLight = Color(0xFF3E6373)
internal val HealthOnSecondaryLight = Color(0xFFFFFFFF)
internal val HealthSecondaryContainerLight = Color(0xFFE1F0F6)
internal val HealthOnSecondaryContainerLight = Color(0xFF0C2B38)

internal val HealthTertiaryLight = Color(0xFF4B5EC5)
internal val HealthOnTertiaryLight = Color(0xFFFFFFFF)
internal val HealthTertiaryContainerLight = Color(0xFFE9ECFF)
internal val HealthOnTertiaryContainerLight = Color(0xFF131D66)

internal val HealthBackgroundLight = Color(0xFFF4F7F6)
internal val HealthOnBackgroundLight = Color(0xFF171D1C)
internal val HealthSurfaceLight = Color(0xFFFFFFFF)
internal val HealthOnSurfaceLight = Color(0xFF171D1C)
internal val HealthSurfaceVariantLight = Color(0xFFECF2F0)
internal val HealthOnSurfaceVariantLight = Color(0xFF52605D)
internal val HealthOutlineLight = Color(0xFFD6E0DD)
internal val HealthOutlineVariantLight = Color(0xFFE6EEEC)

// Google Health inspired Dark palette
internal val HealthPrimaryDark = Color(0xFF64D9C3)
internal val HealthOnPrimaryDark = Color(0xFF00382F)
internal val HealthPrimaryContainerDark = Color(0xFF005145)
internal val HealthOnPrimaryContainerDark = Color(0xFF8FF5DF)

internal val HealthSecondaryDark = Color(0xFFA2CADB)
internal val HealthOnSecondaryDark = Color(0xFF033544)
internal val HealthSecondaryContainerDark = Color(0xFF224B5B)
internal val HealthOnSecondaryContainerDark = Color(0xFFBEE7F8)

internal val HealthTertiaryDark = Color(0xFFB8C4FF)
internal val HealthOnTertiaryDark = Color(0xFF1A2B80)
internal val HealthTertiaryContainerDark = Color(0xFF32449F)
internal val HealthOnTertiaryContainerDark = Color(0xFFDDE1FF)

internal val HealthBackgroundDark = Color(0xFF0F1413)
internal val HealthOnBackgroundDark = Color(0xFFE1EAE8)
internal val HealthSurfaceDark = Color(0xFF151B1A)
internal val HealthOnSurfaceDark = Color(0xFFE1EAE8)
internal val HealthSurfaceVariantDark = Color(0xFF222B29)
internal val HealthOnSurfaceVariantDark = Color(0xFFA5B5B1)
internal val HealthSurfaceContainerLowestDark = Color(0xFF0B100F)
internal val HealthSurfaceContainerLowDark = Color(0xFF192120)
internal val HealthSurfaceContainerDark = Color(0xFF1D2624)
internal val HealthSurfaceContainerHighDark = Color(0xFF25302E)
internal val HealthOutlineDark = Color(0xFF5A6B67)
internal val HealthOutlineVariantDark = Color(0xFF313E3B)

@Immutable
data class HealthSemanticColors(
    val intakeAccent: Color,
    val intakeSoftBg: Color,
    val burnAccent: Color,
    val burnSoftBg: Color,
    val stepsAccent: Color,
    val stepsSoftBg: Color,
    val sleepAccent: Color,
    val sleepSoftBg: Color,
    val carbsAccent: Color,
    val carbsSoftBg: Color,
    val proteinAccent: Color,
    val proteinSoftBg: Color,
    val fatAccent: Color,
    val fatSoftBg: Color,
    val aiGradientStart: Color,
    val aiGradientEnd: Color,
    val aiAccent: Color,
    val aiBadgeBg: Color,
    val aiTitleText: Color,
    val aiBodyText: Color,
    val aiMutedText: Color,
    val warningBannerText: Color,
    val sleepCardTitle: Color,
    val stepsBannerText: Color
)

internal val LightHealthSemanticColors = HealthSemanticColors(
    intakeAccent = Color(0xFFE05D3A),
    intakeSoftBg = Color(0xFFFFEFEA),
    burnAccent = Color(0xFFD94A6A),
    burnSoftBg = Color(0xFFFDECF0),
    stepsAccent = Color(0xFF118B64),
    stepsSoftBg = Color(0xFFE3F7EF),
    sleepAccent = Color(0xFF4D5EC4),
    sleepSoftBg = Color(0xFFECEEFE),
    carbsAccent = Color(0xFFC88200),
    carbsSoftBg = Color(0xFFFFF5DF),
    proteinAccent = Color(0xFF1D72E8),
    proteinSoftBg = Color(0xFFE7F1FE),
    fatAccent = Color(0xFFB94D77),
    fatSoftBg = Color(0xFFFBEBF1),
    aiGradientStart = Color(0xFFE9F2FF),
    aiGradientEnd = Color(0xFFE2F7F1),
    aiAccent = Color(0xFF1E5CD8),
    aiBadgeBg = Color(0xFFD8E7FF),
    aiTitleText = Color(0xFF10243E),
    aiBodyText = Color(0xFF132638),
    aiMutedText = Color(0xFF476078),
    warningBannerText = Color(0xFF5D3F00),
    sleepCardTitle = Color(0xFF1E2656),
    stepsBannerText = Color(0xFF1B3A2F)
)

internal val DarkHealthSemanticColors = HealthSemanticColors(
    intakeAccent = Color(0xFFFF8A6B),
    intakeSoftBg = Color(0xFF2E1C17),
    burnAccent = Color(0xFFFF7A96),
    burnSoftBg = Color(0xFF301A21),
    stepsAccent = Color(0xFF4DD8A7),
    stepsSoftBg = Color(0xFF132B23),
    sleepAccent = Color(0xFF95A5FF),
    sleepSoftBg = Color(0xFF1C213A),
    carbsAccent = Color(0xFFF5B742),
    carbsSoftBg = Color(0xFF2E2513),
    proteinAccent = Color(0xFF69A9FF),
    proteinSoftBg = Color(0xFF16253A),
    fatAccent = Color(0xFFE57EA5),
    fatSoftBg = Color(0xFF2E1B24),
    aiGradientStart = Color(0xFF182438),
    aiGradientEnd = Color(0xFF142A25),
    aiAccent = Color(0xFF7EB0FF),
    aiBadgeBg = Color(0xFF1F3352),
    aiTitleText = Color(0xFFE5EEFA),
    aiBodyText = Color(0xFFC8D8EC),
    aiMutedText = Color(0xFF92A8C2),
    warningBannerText = Color(0xFFF5D48A),
    sleepCardTitle = Color(0xFFDCE2FF),
    stepsBannerText = Color(0xFFBCEFD9)
)

val LocalHealthSemanticColors = staticCompositionLocalOf { LightHealthSemanticColors }
