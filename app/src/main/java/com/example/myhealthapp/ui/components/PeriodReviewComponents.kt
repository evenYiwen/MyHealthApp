package com.example.myhealthapp.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myhealthapp.data.local.WeeklyReportEntity
import com.example.myhealthapp.data.repository.PeriodPrecheckStats
import com.example.myhealthapp.ui.theme.AiAccent
import com.example.myhealthapp.ui.theme.AiBadgeBg
import com.example.myhealthapp.ui.theme.AiGradientEnd
import com.example.myhealthapp.ui.theme.AiGradientStart
import com.example.myhealthapp.ui.theme.HealthOutlineVariant
import com.example.myhealthapp.ui.theme.HealthPrimary
import com.example.myhealthapp.ui.theme.IntakeAccent
import com.example.myhealthapp.ui.theme.IntakeSoftBg
import com.example.myhealthapp.ui.theme.ProteinAccent
import com.example.myhealthapp.ui.theme.SleepAccent
import com.example.myhealthapp.ui.theme.StepsAccent
import com.example.myhealthapp.ui.theme.StepsSoftBg
import com.example.myhealthapp.ui.viewmodel.PeriodReviewUiState
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiPeriodReviewModuleCard(
    reviewState: PeriodReviewUiState,
    modelName: String,
    hasGeminiKey: Boolean,
    hasGarminKey: Boolean,
    targetCalories: Int,
    onSelectQuickPreset: (Int) -> Unit,
    onUpdateDateRange: (startIso: String, endIso: String) -> Unit,
    onSyncGarminRange: () -> Unit,
    onGenerateReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val startLocal = remember(reviewState.startDateIso) {
        runCatching { LocalDate.parse(reviewState.startDateIso) }.getOrElse { today.minusDays(6) }
    }
    val endLocal = remember(reviewState.endDateIso) {
        runCatching { LocalDate.parse(reviewState.endDateIso) }.getOrElse { today }
    }

    val isLast7Days = endLocal == today && startLocal == today.minusDays(6)
    val isLast14Days = endLocal == today && startLocal == today.minusDays(13)
    val pre = reviewState.precheck

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, AiAccent.copy(alpha = 0.22f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Gradient Banner Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(AiGradientStart, AiGradientEnd)))
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(AiBadgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = AiAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "AI 周期健康与营养复盘",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10243E)
                            )
                            Text(
                                text = "$modelName · 手动触发 · 有效日四维深度分析",
                                style = MaterialTheme.typography.labelSmall,
                                color = AiAccent.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Date Range Presets + Custom Start/End Pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "选择复盘周期（共 ${pre.totalDays} 天）",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isLast7Days,
                            onClick = { onSelectQuickPreset(7) },
                            label = { Text("最近 7 天", style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(10.dp)
                        )
                        FilterChip(
                            selected = isLast14Days,
                            onClick = { onSelectQuickPreset(14) },
                            label = { Text("最近 14 天", style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DateRangeSelectorBox(
                        label = "起始日期",
                        dateIso = reviewState.startDateIso,
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val picked = LocalDate.of(y, m + 1, d)
                                        .format(DateTimeFormatter.ISO_LOCAL_DATE)
                                    onUpdateDateRange(picked, reviewState.endDateIso)
                                },
                                startLocal.year,
                                startLocal.monthValue - 1,
                                startLocal.dayOfMonth
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    )

                    Text(
                        text = "至",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    DateRangeSelectorBox(
                        label = "结束日期",
                        dateIso = reviewState.endDateIso,
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    val picked = LocalDate.of(y, m + 1, d)
                                        .format(DateTimeFormatter.ISO_LOCAL_DATE)
                                    onUpdateDateRange(reviewState.startDateIso, picked)
                                },
                                endLocal.year,
                                endLocal.monthValue - 1,
                                endLocal.dayOfMonth
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // 2. Pre-check Data Panel ("生成前数据预检")
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF6F8FB),
                    border = BorderStroke(1.dp, HealthOutlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.FactCheck,
                                    contentDescription = null,
                                    tint = HealthPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "生成前数据预检（确认无漏记后点击生成）",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (hasGarminKey) {
                                Surface(
                                    onClick = onSyncGarminRange,
                                    enabled = !reviewState.isSyncingGarminRange,
                                    shape = RoundedCornerShape(8.dp),
                                    color = StepsSoftBg
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (reviewState.isSyncingGarminRange) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(12.dp),
                                                strokeWidth = 1.8.dp,
                                                color = StepsAccent
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Sync,
                                                contentDescription = "同步区间 Garmin",
                                                tint = StepsAccent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (reviewState.isSyncingGarminRange) "拉取中…" else "拉取Garmin",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StepsAccent
                                        )
                                    }
                                }
                            }
                        }

                        // Diet pre-check row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PrecheckMetricCell(
                                title = "有效饮食天数",
                                value = "${pre.validDietDays} / ${pre.totalDays} 天",
                                accent = if (pre.validDietDays > 0) StepsAccent else IntakeAccent,
                                modifier = Modifier.weight(1f)
                            )
                            PrecheckMetricCell(
                                title = "有效日均热量",
                                value = if (pre.validDietDays > 0) "${pre.avgCalories} kcal" else "暂无记录",
                                subtitle = "目标 $targetCalories kcal",
                                accent = IntakeAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = if (pre.validDietDays > 0) {
                                "日均宏量：蛋白质 ${formatOneDecimal(pre.avgProteinG)}g · 碳水 ${formatOneDecimal(pre.avgCarbsG)}g · 脂肪 ${formatOneDecimal(pre.avgFatG)}g"
                            } else {
                                "提示：该日期区间内尚未记录饮食，可在「饮食记账」页切换日期补录"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider(color = HealthOutlineVariant)

                        // Garmin / Activity pre-check row
                        val sleepText = if (pre.avgSleepMinutes > 0) {
                            "${pre.avgSleepMinutes / 60}h${pre.avgSleepMinutes % 60}m"
                        } else "--"
                        val rhrText = pre.avgRestingHrBpm?.let { "${it} bpm" } ?: "--"

                        Text(
                            text = "区间体征均值（有效 ${pre.validActivityDays} 天" +
                                (if (pre.garminActivityDays > 0) " · 含 Garmin ${pre.garminActivityDays} 天" else "") + "）：",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = ProteinAccent
                        )
                        Text(
                            text = "日均步数 ${pre.avgSteps} 步 · 活动消耗 ${pre.avgActiveBurnKcal} kcal · 平均睡眠 $sleepText · 静息心率 $rhrText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (!reviewState.generationError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = reviewState.generationError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // 3. Manual Generate CTA Button
                val canGenerate = !reviewState.isGeneratingReport &&
                    (pre.validDietDays > 0 || pre.validActivityDays > 0)

                Button(
                    onClick = onGenerateReview,
                    enabled = canGenerate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HealthPrimary,
                        contentColor = Color.White
                    )
                ) {
                    if (reviewState.isGeneratingReport) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "正在深度复盘分析（支持 503 自动退避重试）…",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (!hasGeminiKey) "请先在下方配置 Gemini Key 后生成复盘" else "生成周期 AI 深度复盘",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DateRangeSelectorBox(
    label: String,
    dateIso: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, HealthOutlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = dateIso,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = HealthPrimary
                )
            }
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = label,
                tint = HealthPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PrecheckMetricCell(
    title: String,
    value: String,
    subtitle: String? = null,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WeeklyReportHistorySectionCard(
    reports: List<WeeklyReportEntity>,
    onOpenReport: (WeeklyReportEntity) -> Unit,
    onDeleteReport: (WeeklyReportEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    HealthCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MetricIconBadge(
                    icon = Icons.Rounded.Description,
                    tint = SleepAccent,
                    backgroundColor = AiBadgeBg
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "历史周期复盘存档 (${reports.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "保存在本地数据库，点击可查看完整四维复盘详情或删除",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (reports.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = IntakeSoftBg.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "暂无历史周期复盘记录。在页面顶部选好日期范围并点击「生成周期 AI 深度复盘」后，报告会自动存档至此处。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                reports.forEach { report ->
                    SavedReportItemRow(
                        report = report,
                        onClick = { onOpenReport(report) },
                        onDelete = { onDeleteReport(report) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedReportItemRow(
    report: WeeklyReportEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val createdStr = remember(report.createdAt) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(report.createdAt))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF7F9FC),
        border = BorderStroke(1.dp, HealthOutlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${report.startDate} ~ ${report.endDate}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = HealthPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "有效饮食 ${report.validDietDays} 天 · 日均 ${report.avgCalories} kcal · 蛋白 ${formatOneDecimal(report.avgProteinG)}g · ${report.avgSteps} 步",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = report.reportContent.replace("\n", " ").trim(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "生成于 $createdStr · ${report.modelName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "删除复盘报告",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "查看详情",
                tint = HealthPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun WeeklyReportDetailDialog(
    report: WeeklyReportEntity,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val createdStr = remember(report.createdAt) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(report.createdAt))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(
                    text = "周期 AI 深度复盘报告",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${report.startDate} 至 ${report.endDate} · 生成于 $createdStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = HealthPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StepsSoftBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val sleepStr = if (report.avgSleepMinutes > 0) {
                        "${report.avgSleepMinutes / 60}h${report.avgSleepMinutes % 60}m"
                    } else "--"
                    val rhrStr = report.avgRestingHrBpm?.let { "${it}bpm" } ?: "--"
                    Text(
                        text = "有效饮食 ${report.validDietDays} 天 | 日均 ${report.avgCalories} kcal（P:${formatOneDecimal(report.avgProteinG)}g C:${formatOneDecimal(report.avgCarbsG)}g F:${formatOneDecimal(report.avgFatG)}g）\n" +
                            "日均步数 ${report.avgSteps} 步 | 活动消耗 ${report.avgActiveBurnKcal} kcal | 睡眠 $sleepStr | RHR $rhrStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF1B3A2F),
                        modifier = Modifier.padding(10.dp)
                    )
                }

                SelectionContainer {
                    Text(
                        text = report.reportContent,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("关闭")
            }
        },
        dismissButton = {
            TextButton(onClick = onDelete) {
                Text("删除此存档", color = MaterialTheme.colorScheme.error)
            }
        }
    )
}
