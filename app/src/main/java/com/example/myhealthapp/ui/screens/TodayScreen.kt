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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.ui.components.ActivityEditDialog
import com.example.myhealthapp.ui.components.CollapsibleTodayFullSpectrumProgress
import com.example.myhealthapp.ui.components.HealthCard
import com.example.myhealthapp.ui.components.MacroProgressBar
import com.example.myhealthapp.ui.components.MetricIconBadge
import com.example.myhealthapp.ui.theme.AiAccent
import com.example.myhealthapp.ui.theme.AiBadgeBg
import com.example.myhealthapp.ui.theme.AiGradientEnd
import com.example.myhealthapp.ui.theme.AiGradientStart
import com.example.myhealthapp.ui.theme.BurnAccent
import com.example.myhealthapp.ui.theme.BurnSoftBg
import com.example.myhealthapp.ui.theme.CarbsAccent
import com.example.myhealthapp.ui.theme.CarbsSoftBg
import com.example.myhealthapp.ui.theme.FatAccent
import com.example.myhealthapp.ui.theme.FatSoftBg
import com.example.myhealthapp.ui.theme.HealthPrimary
import com.example.myhealthapp.ui.theme.IntakeAccent
import com.example.myhealthapp.ui.theme.IntakeSoftBg
import com.example.myhealthapp.ui.theme.ProteinAccent
import com.example.myhealthapp.ui.theme.ProteinSoftBg
import com.example.myhealthapp.ui.theme.SleepAccent
import com.example.myhealthapp.ui.theme.SleepSoftBg
import com.example.myhealthapp.ui.theme.StepsAccent
import com.example.myhealthapp.ui.theme.StepsSoftBg
import com.example.myhealthapp.ui.viewmodel.TodaySummaryUiState
import java.text.NumberFormat
import java.text.SimpleDateFormat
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
                        text = uiState.dateDisplay.ifBlank { "今日" },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "今日概览",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (uiState.isFromGarmin) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StepsSoftBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Watch,
                                        contentDescription = null,
                                        tint = StepsAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Garmin API",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StepsAccent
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
                        color = StepsSoftBg,
                        border = BorderStroke(1.dp, StepsAccent.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (uiState.isSyncingGarmin) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = StepsAccent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = "刷新 Garmin 数据",
                                    tint = StepsAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (uiState.isSyncingGarmin) "同步中" else "刷新Garmin",
                                style = MaterialTheme.typography.labelMedium,
                                color = StepsAccent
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
                                contentDescription = "手动编辑体征",
                                tint = HealthPrimary,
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
                            text = "Garmin 接口同步异常",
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
                            Text("重试拉取")
                        }
                        TextButton(
                            onClick = onOpenSettings,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("检查 Garmin 密钥/地址")
                        }
                    }
                }
            }
        }

        !warningMessage.isNullOrBlank() -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = CarbsSoftBg,
                border = BorderStroke(1.dp, CarbsAccent.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = CarbsAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = warningMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF5D3F00),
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
                text = "Garmin Personal Data API · 最近同步于 $timeStr",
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, AiAccent.copy(alpha = 0.16f)),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(AiGradientStart, AiGradientEnd)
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
                                .background(AiBadgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = AiAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "AI 每日教练建议",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFF10243E),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (uiState.isFromGarmin) {
                                    "结合 Garmin API 实时体征 · ${uiState.geminiModelName}"
                                } else {
                                    "由 ${uiState.geminiModelName} 实时分析"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = AiAccent.copy(alpha = 0.85f)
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
                                color = AiAccent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "刷新 AI 建议",
                                tint = AiAccent
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when {
                    uiState.isRefreshingAdvice -> {
                        Text(
                            text = "正在结合你今日的热量、蛋白质、步数、睡眠与静息心率生成专属建议…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF28425C)
                        )
                    }

                    !uiState.aiAdvice.isNullOrBlank() -> {
                        Text(
                            text = uiState.aiAdvice,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFF132638)
                        )
                        uiState.aiAdviceUpdatedAt?.let { ts ->
                            val timeStr = remember(ts) {
                                SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "今日已缓存 · 更新于 $timeStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF476078)
                            )
                        }
                    }

                    !uiState.hasApiKey -> {
                        Text(
                            text = "填入你的 Gemini API Key 后，我会每天自动读取你的热量缺口、蛋白质进度、Garmin 步数、睡眠与静息心率，为你定制 2～3 句贴心可执行建议。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF1F3850)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FilledTonalButton(
                            onClick = onNavigateToSettings,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("前往设置 API Key")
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
                            Text("重试生成建议")
                        }
                    }

                    else -> {
                        Text(
                            text = "点击右上角刷新按钮，让 AI 教练结合你今日的饮食和 Garmin 体征数据生成恢复建议。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF1F3850)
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
    val gap = targetKcal - consumedKcal
    val gapLabel = if (gap >= 0) "热量缺口 $gap kcal" else "超出目标 ${-gap} kcal"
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
                text = "今日热量收支",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (gap >= 0) StepsSoftBg else MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = gapLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (gap >= 0) StepsAccent else MaterialTheme.colorScheme.error,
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
                color = IntakeSoftBg
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = IntakeAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "已摄入",
                            style = MaterialTheme.typography.labelMedium,
                            color = IntakeAccent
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
                            text = "kcal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "目标 ${formatNumber(targetKcal)} kcal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                onClick = onClickBurn,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = BurnSoftBg
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = BurnAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "活动消耗",
                            style = MaterialTheme.typography.labelMedium,
                            color = BurnAccent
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
                            text = "kcal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            totalBurnKcal > 0 -> "总消耗 ${formatNumber(totalBurnKcal)} kcal"
                            isFromGarmin -> "来自 Garmin API"
                            else -> "点击编辑或配置 Garmin"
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
            color = IntakeAccent,
            trackColor = IntakeSoftBg,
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
                tint = StepsAccent,
                backgroundColor = StepsSoftBg
            )
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = StepsAccent,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "今日步数",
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
            color = StepsAccent,
            trackColor = StepsSoftBg,
            strokeCap = StrokeCap.Round
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "目标 8,000 步",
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
    val hours = sleepMinutes / 60
    val mins = sleepMinutes % 60
    val totalHoursFloat = sleepMinutes / 60f

    val statusLabel = when {
        totalHoursFloat >= 7.5f -> "恢复充足"
        totalHoursFloat >= 6.5f -> "基本良好"
        sleepMinutes > 0 -> "睡眠偏短"
        else -> "未记录"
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
                tint = SleepAccent,
                backgroundColor = SleepSoftBg
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = SleepSoftBg
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = SleepAccent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "睡眠时长",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        if (sleepMinutes > 0) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "$hours",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "小时",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 2.dp, end = 4.dp, bottom = 3.dp)
                )
                Text(
                    text = "$mins",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "分",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 2.dp, bottom = 3.dp)
                )
            }
        } else {
            Text(
                text = "--",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = SleepAccent,
            trackColor = SleepSoftBg,
            strokeCap = StrokeCap.Round
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "建议 7小时30分–8小时30分",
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
    val badgeText = when {
        rhrBpm == null -> "未同步"
        rhrBpm <= 58 -> "恢复极佳"
        rhrBpm <= 72 -> "状态平稳"
        else -> "偏高"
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
                tint = BurnAccent,
                backgroundColor = BurnSoftBg
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = BurnSoftBg
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = BurnAccent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "静息心率",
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
                text = "bpm",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "反映睡眠与心肺恢复",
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
    val bbProgress = ((bodyBattery ?: 0) / 100f).coerceIn(0f, 1f)
    val hrvLabel = when {
        hrvMs != null && !hrvStatus.isNullOrBlank() -> "HRV ${hrvMs}ms · $hrvStatus"
        hrvMs != null -> "HRV ${hrvMs} ms"
        else -> "HRV 待同步"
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
                tint = ProteinAccent,
                backgroundColor = ProteinSoftBg
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ProteinSoftBg
            ) {
                Text(
                    text = if (bodyBattery != null) "${bodyBattery}%" else "Garmin",
                    style = MaterialTheme.typography.labelSmall,
                    color = ProteinAccent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "身体电量 / HRV",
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
            color = ProteinAccent,
            trackColor = ProteinSoftBg,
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
                text = "三大营养素进度",
                style = MaterialTheme.typography.titleMedium
            )
            TextButton(onClick = onOpenAiChat) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("AI 记一餐")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MacroProgressBar(
                label = "碳水化合物",
                currentGrams = uiState.consumedCarbs,
                targetGrams = uiState.targetCarbs,
                accentColor = CarbsAccent,
                trackColor = CarbsSoftBg
            )
            MacroProgressBar(
                label = "蛋白质",
                currentGrams = uiState.consumedProtein,
                targetGrams = uiState.targetProtein,
                accentColor = ProteinAccent,
                trackColor = ProteinSoftBg
            )
            MacroProgressBar(
                label = "脂肪",
                currentGrams = uiState.consumedFat,
                targetGrams = uiState.targetFat,
                accentColor = FatAccent,
                trackColor = FatSoftBg
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        CollapsibleTodayFullSpectrumProgress(micros = micronutrients)
    }
}

private fun formatNumber(value: Int): String =
    NumberFormat.getNumberInstance(Locale.US).format(value)
