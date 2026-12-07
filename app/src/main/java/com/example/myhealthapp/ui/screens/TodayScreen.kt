package com.example.myhealthapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myhealthapp.R
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.ui.components.ActivityEditDialog
import com.example.myhealthapp.ui.components.CollapsibleTodayFullSpectrumProgress
import com.example.myhealthapp.ui.components.HealthCard
import com.example.myhealthapp.ui.components.MacroProgressBar
import com.example.myhealthapp.ui.components.MetricIconBadge
import com.example.myhealthapp.ui.theme.healthColors
import com.example.myhealthapp.ui.viewmodel.TodaySummaryUiState
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import java.util.Locale

@Composable
fun TodayScreen(
    uiState: TodaySummaryUiState,
    micronutrients: MicronutrientTotals = MicronutrientTotals(),
    onRefreshAdvice: () -> Unit,
    onSaveActivity: (burn: Int, steps: Int, sleep: Double, rhr: Int?) -> Unit,
    onSimulateActivity: () -> Unit,
    onSyncGarmin: () -> Unit,
    onAutoSyncGarmin: () -> Unit,
    onNavigateToNutrition: () -> Unit,
    onNavigateToAiChat: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showActivityDialog by remember { mutableStateOf(false) }
    val healthColors = MaterialTheme.healthColors
    val activeLocale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()

    val formattedDateLabel = remember(uiState.dateDisplay, activeLocale) {
        if (uiState.dateDisplay.isBlank()) {
            ""
        } else {
            runCatching {
                LocalDate.parse(uiState.dateDisplay)
                    .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(activeLocale))
            }.getOrDefault(uiState.dateDisplay)
        }
    }

    LaunchedEffect(Unit) {
        onAutoSyncGarmin()
    }

    if (showActivityDialog) {
        ActivityEditDialog(
            initialBurn = uiState.activeBurnKcal,
            initialSteps = uiState.steps,
            initialSleep = uiState.sleepHours,
            initialRhr = uiState.restingHeartRateBpm,
            onDismiss = { showActivityDialog = false },
            onSimulate = onSimulateActivity,
            onConfirm = { burn, steps, sleep, rhr ->
                onSaveActivity(burn, steps, sleep, rhr)
                showActivityDialog = false
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with Garmin Refresh button & manual edit entry
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formattedDateLabel.ifBlank { stringResource(R.string.today) },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.today_overview_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (uiState.isFromGarmin) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = healthColors.stepsSoftBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Watch,
                                        contentDescription = null,
                                        tint = healthColors.stepsAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.garmin_api_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = healthColors.stepsAccent
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Garmin Sync / Refresh Button
                    Surface(
                        onClick = {
                            if (uiState.hasGarminKey) {
                                onSyncGarmin()
                            } else {
                                onNavigateToSettings()
                            }
                        },
                        enabled = !uiState.isSyncingGarmin,
                        shape = RoundedCornerShape(14.dp),
                        color = healthColors.stepsSoftBg,
                        border = BorderStroke(1.dp, healthColors.stepsAccent.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (uiState.isSyncingGarmin) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = healthColors.stepsAccent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = stringResource(R.string.cd_refresh_garmin),
                                    tint = healthColors.stepsAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (uiState.isSyncingGarmin) {
                                    stringResource(R.string.garmin_syncing)
                                } else {
                                    stringResource(R.string.garmin_refresh)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = healthColors.stepsAccent
                            )
                        }
                    }

                    Surface(
                        onClick = { showActivityDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(
                            modifier = Modifier.padding(9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.cd_edit_vitals),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 1. AI Daily Coach Highlight Card (Pinned Top)
        item {
            AiDailyCoachCard(
                uiState = uiState,
                onRefresh = onRefreshAdvice,
                onNavigateToSettings = onNavigateToSettings
            )
        }

        // 2. Calorie Balance Comparison Card (Intake vs Burn & Deficit)
        item {
            CalorieBalanceCard(
                consumedKcal = uiState.consumedCalories,
                targetKcal = uiState.targetCalories,
                activeBurnKcal = uiState.activeBurnKcal,
                totalBurnKcal = uiState.totalBurnKcal,
                isFromGarmin = uiState.isFromGarmin,
                onClickIntake = onNavigateToNutrition,
                onClickBurn = { showActivityDialog = true }
            )
        }

        // 3. Core Health Metrics Grid: Steps, Sleep (Hours + Minutes), and Resting Heart Rate
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StepsMetricCard(
                    steps = uiState.steps,
                    onClick = { showActivityDialog = true },
                    modifier = Modifier.weight(1f)
                )
                SleepMetricCard(
                    sleepMinutes = uiState.sleepMinutes,
                    onClick = { showActivityDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RestingHeartRateCompactCard(
                    rhrBpm = uiState.restingHeartRateBpm,
                    onClick = { showActivityDialog = true },
                    modifier = Modifier.weight(1f)
                )
                BodyBatteryHrvCard(
                    bodyBattery = uiState.bodyBattery,
                    hrvMs = uiState.hrvMs,
                    hrvStatus = uiState.hrvStatus,
                    onClick = {
                        if (uiState.hasGarminKey) onSyncGarmin() else onNavigateToSettings()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Garmin Sync Diagnostic / Error / Warning Banner directly below metric cards
        if (!uiState.garminError.isNullOrBlank() || !uiState.garminWarning.isNullOrBlank() || uiState.garminLastSyncedAt != null) {
            item {
                GarminSyncStatusBanner(
                    errorMessage = uiState.garminError,
                    warningMessage = uiState.garminWarning,
                    lastSyncedAt = uiState.garminLastSyncedAt,
                    isSyncing = uiState.isSyncingGarmin,
                    onRetry = onSyncGarmin,
                    onOpenSettings = onNavigateToSettings
                )
            }
        }

        // 4. Clean Basic 3-Macro Progress Card + Collapsible Full-Spectrum Nutrients Details
        item {
            TodayBasicMacrosCard(
                uiState = uiState,
                micronutrients = micronutrients,
                onOpenAiChat = onNavigateToAiChat,
                onOpenNutrition = onNavigateToNutrition
            )
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun GarminSyncStatusBanner(
    errorMessage: String?,
    warningMessage: String?,
    lastSyncedAt: Long?,
    isSyncing: Boolean,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val healthColors = MaterialTheme.healthColors

    when {
        !errorMessage.isNullOrBlank() -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.garmin_sync_error_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = onRetry,
                            enabled = !isSyncing,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(stringResource(R.string.garmin_retry_fetch))
                        }
                        TextButton(
                            onClick = onOpenSettings,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(stringResource(R.string.garmin_check_key))
                        }
                    }
                }
            }
        }

        !warningMessage.isNullOrBlank() -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = healthColors.carbsSoftBg,
                border = BorderStroke(1.dp, healthColors.carbsAccent.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = healthColors.carbsAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = warningMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = healthColors.warningBannerText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        lastSyncedAt != null -> {
            val timeStr = remember(lastSyncedAt) {
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastSyncedAt))
            }
            Text(
                text = stringResource(R.string.garmin_last_synced_at, timeStr),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun AiDailyCoachCard(
    uiState: TodaySummaryUiState,
    onRefresh: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val healthColors = MaterialTheme.healthColors

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, healthColors.aiAccent.copy(alpha = 0.16f)),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(healthColors.aiGradientStart, healthColors.aiGradientEnd)
                    )
                )
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(healthColors.aiBadgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = healthColors.aiAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.ai_coach_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = healthColors.aiTitleText,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (uiState.isFromGarmin) {
                                    stringResource(R.string.ai_coach_garmin_subtitle, uiState.geminiModelName)
                                } else {
                                    stringResource(R.string.ai_coach_model_subtitle, uiState.geminiModelName)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = healthColors.aiAccent.copy(alpha = 0.85f)
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefresh,
                        enabled = !uiState.isRefreshingAdvice
                    ) {
                        if (uiState.isRefreshingAdvice) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.2.dp,
                                color = healthColors.aiAccent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_advice),
                                tint = healthColors.aiAccent
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when {
                    uiState.isRefreshingAdvice -> {
                        Text(
                            text = stringResource(R.string.ai_coach_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = healthColors.aiBodyText
                        )
                    }

                    !uiState.aiAdvice.isNullOrBlank() -> {
                        Text(
                            text = uiState.aiAdvice,
                            style = MaterialTheme.typography.bodyLarge,
                            color = healthColors.aiBodyText
                        )
                        uiState.aiAdviceUpdatedAt?.let { ts ->
                            val timeStr = remember(ts) {
                                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.ai_coach_cached_at, timeStr),
                                style = MaterialTheme.typography.labelSmall,
                                color = healthColors.aiMutedText
                            )
                        }
                    }

                    !uiState.hasApiKey -> {
                        Text(
                            text = stringResource(R.string.ai_coach_no_key_prompt),
                            style = MaterialTheme.typography.bodyMedium,
                            color = healthColors.aiBodyText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FilledTonalButton(
                            onClick = onNavigateToSettings,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(stringResource(R.string.ai_coach_go_settings))
                        }
                    }

                    !uiState.adviceError.isNullOrBlank() -> {
                        Text(
                            text = uiState.adviceError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(onClick = onRefresh) {
                            Text(stringResource(R.string.ai_coach_retry))
                        }
                    }

                    else -> {
                        Text(
                            text = stringResource(R.string.ai_coach_empty_prompt),
                            style = MaterialTheme.typography.bodyMedium,
                            color = healthColors.aiBodyText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalorieBalanceCard(
    consumedKcal: Int,
    targetKcal: Int,
    activeBurnKcal: Int,
    totalBurnKcal: Int,
    isFromGarmin: Boolean,
    onClickIntake: () -> Unit,
    onClickBurn: () -> Unit
) {
    val healthColors = MaterialTheme.healthColors
    val gap = targetKcal - consumedKcal
    val gapLabel = if (gap >= 0) {
        stringResource(R.string.calorie_deficit, gap)
    } else {
        stringResource(R.string.calorie_surplus, -gap)
    }
    val intakeProgress = if (targetKcal > 0) {
        (consumedKcal.toFloat() / targetKcal.toFloat()).coerceIn(0f, 1f)
    } else 0f

    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClickIntake
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.calorie_balance_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (gap >= 0) healthColors.stepsSoftBg else MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = gapLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (gap >= 0) healthColors.stepsAccent else MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                onClick = onClickIntake,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = healthColors.intakeSoftBg
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = healthColors.intakeAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.calorie_consumed),
                            style = MaterialTheme.typography.labelMedium,
                            color = healthColors.intakeAccent
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatNumber(consumedKcal),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.unit_kcal),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.calorie_target_label, formatNumber(targetKcal)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                onClick = onClickBurn,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = healthColors.burnSoftBg
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = healthColors.burnAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.calorie_active_burn),
                            style = MaterialTheme.typography.labelMedium,
                            color = healthColors.burnAccent
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatNumber(activeBurnKcal),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.unit_kcal),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            totalBurnKcal > 0 -> stringResource(
                                R.string.calorie_total_burn,
                                formatNumber(totalBurnKcal)
                            )
                            isFromGarmin -> stringResource(R.string.from_garmin_api)
                            else -> stringResource(R.string.tap_edit_or_garmin)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        LinearProgressIndicator(
            progress = { intakeProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = healthColors.intakeAccent,
            trackColor = healthColors.intakeSoftBg,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun StepsMetricCard(
    steps: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val healthColors = MaterialTheme.healthColors
    val goalSteps = 8000
    val progress = (steps.toFloat() / goalSteps.toFloat()).coerceIn(0f, 1f)

    HealthCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricIconBadge(
                icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                tint = healthColors.stepsAccent,
                backgroundColor = healthColors.stepsSoftBg
            )
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = healthColors.stepsAccent,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.today_steps_title),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = formatNumber(steps),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = healthColors.stepsAccent,
            trackColor = healthColors.stepsSoftBg,
            strokeCap = StrokeCap.Round
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.today_steps_goal),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SleepMetricCard(
    sleepMinutes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val healthColors = MaterialTheme.healthColors
    val hours = sleepMinutes / 60
    val mins = sleepMinutes % 60
    val totalHoursFloat = sleepMinutes / 60f

    val statusLabel = when {
        totalHoursFloat >= 7.5f -> stringResource(R.string.sleep_status_great)
        totalHoursFloat >= 6.5f -> stringResource(R.string.sleep_status_good)
        sleepMinutes > 0 -> stringResource(R.string.sleep_status_short)
        else -> stringResource(R.string.sleep_status_none)
    }
    val progress = (totalHoursFloat / 8f).coerceIn(0f, 1f)

    HealthCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricIconBadge(
                icon = Icons.Rounded.Bedtime,
                tint = healthColors.sleepAccent,
                backgroundColor = healthColors.sleepSoftBg
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = healthColors.sleepSoftBg
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = healthColors.sleepAccent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.sleep_duration_title),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (sleepMinutes > 0) {
                stringResource(R.string.sleep_duration_hm, hours, mins)
            } else {
                "--"
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = healthColors.sleepAccent,
            trackColor = healthColors.sleepSoftBg,
            strokeCap = StrokeCap.Round
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.sleep_goal_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RestingHeartRateCompactCard(
    rhrBpm: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val healthColors = MaterialTheme.healthColors
    val badgeText = when {
        rhrBpm == null -> stringResource(R.string.rhr_badge_none)
        rhrBpm <= 58 -> stringResource(R.string.rhr_badge_great)
        rhrBpm <= 72 -> stringResource(R.string.rhr_badge_normal)
        else -> stringResource(R.string.rhr_badge_high)
    }

    HealthCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricIconBadge(
                icon = Icons.Rounded.Favorite,
                tint = healthColors.burnAccent,
                backgroundColor = healthColors.burnSoftBg
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = healthColors.burnSoftBg
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = healthColors.burnAccent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.rhr_title),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = rhrBpm?.toString() ?: "--",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.unit_bpm),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.rhr_subtitle),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BodyBatteryHrvCard(
    bodyBattery: Int?,
    hrvMs: Int?,
    hrvStatus: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val healthColors = MaterialTheme.healthColors
    val bbProgress = ((bodyBattery ?: 0) / 100f).coerceIn(0f, 1f)
    val hrvLabel = when {
        hrvMs != null && !hrvStatus.isNullOrBlank() -> stringResource(
            R.string.hrv_with_status,
            hrvMs,
            hrvStatus
        )
        hrvMs != null -> stringResource(R.string.hrv_value_only, hrvMs)
        else -> stringResource(R.string.hrv_pending)
    }

    HealthCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricIconBadge(
                icon = Icons.Rounded.BatteryChargingFull,
                tint = healthColors.proteinAccent,
                backgroundColor = healthColors.proteinSoftBg
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = healthColors.proteinSoftBg
            ) {
                Text(
                    text = if (bodyBattery != null) "${bodyBattery}%" else "Garmin",
                    style = MaterialTheme.typography.labelSmall,
                    color = healthColors.proteinAccent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.bb_hrv_title),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = bodyBattery?.toString() ?: "--",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "/ 100",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { bbProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = healthColors.proteinAccent,
            trackColor = healthColors.proteinSoftBg,
            strokeCap = StrokeCap.Round
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = hrvLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TodayBasicMacrosCard(
    uiState: TodaySummaryUiState,
    micronutrients: MicronutrientTotals,
    onOpenAiChat: () -> Unit,
    onOpenNutrition: () -> Unit
) {
    val healthColors = MaterialTheme.healthColors

    HealthCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpenNutrition
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.today_macros_title),
                style = MaterialTheme.typography.titleMedium
            )
            TextButton(onClick = onOpenAiChat) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.today_ai_log_meal))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MacroProgressBar(
                label = stringResource(R.string.macro_carbs),
                currentGrams = uiState.consumedCarbs,
                targetGrams = uiState.targetCarbs,
                accentColor = healthColors.carbsAccent,
                trackColor = healthColors.carbsSoftBg
            )
            MacroProgressBar(
                label = stringResource(R.string.macro_protein),
                currentGrams = uiState.consumedProtein,
                targetGrams = uiState.targetProtein,
                accentColor = healthColors.proteinAccent,
                trackColor = healthColors.proteinSoftBg
            )
            MacroProgressBar(
                label = stringResource(R.string.macro_fat),
                currentGrams = uiState.consumedFat,
                targetGrams = uiState.targetFat,
                accentColor = healthColors.fatAccent,
                trackColor = healthColors.fatSoftBg
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        CollapsibleTodayFullSpectrumProgress(micros = micronutrients)
    }
}

private fun formatNumber(value: Int): String =
    NumberFormat.getNumberInstance(Locale.US).format(value)
