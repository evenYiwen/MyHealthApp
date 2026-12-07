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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myhealthapp.R
import com.example.myhealthapp.data.local.WeeklyReportEntity
import com.example.myhealthapp.ui.theme.healthColors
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
    val healthColors = MaterialTheme.healthColors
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
        border = BorderStroke(1.dp, healthColors.aiAccent.copy(alpha = 0.28f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Gradient Banner Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(healthColors.aiGradientStart, healthColors.aiGradientEnd)))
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
                                .background(healthColors.aiBadgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = healthColors.aiAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.period_review_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = healthColors.aiTitleText
                            )
                            Text(
                                text = stringResource(R.string.period_review_subtitle, modelName),
                                style = MaterialTheme.typography.labelSmall,
                                color = healthColors.aiAccent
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
                        text = stringResource(R.string.period_select_range, pre.totalDays),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isLast7Days,
                            onClick = { onSelectQuickPreset(7) },
                            label = { Text(stringResource(R.string.period_preset_7d), style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(10.dp)
                        )
                        FilterChip(
                            selected = isLast14Days,
                            onClick = { onSelectQuickPreset(14) },
                            label = { Text(stringResource(R.string.period_preset_14d), style = MaterialTheme.typography.labelSmall) },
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
                        label = stringResource(R.string.period_start_date),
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
                        text = stringResource(R.string.period_to),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    DateRangeSelectorBox(
                        label = stringResource(R.string.period_end_date),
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

                // 2. Pre-check Data Panel
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.FactCheck,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.period_precheck_title),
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
                                    color = healthColors.stepsSoftBg
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (reviewState.isSyncingGarminRange) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(12.dp),
                                                strokeWidth = 1.8.dp,
                                                color = healthColors.stepsAccent
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Sync,
                                                contentDescription = stringResource(R.string.period_sync_garmin),
                                                tint = healthColors.stepsAccent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (reviewState.isSyncingGarminRange) {
                                                stringResource(R.string.period_syncing_garmin)
                                            } else {
                                                stringResource(R.string.period_sync_garmin)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = healthColors.stepsAccent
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
                                title = stringResource(R.string.period_valid_diet_days),
                                value = stringResource(R.string.period_days_ratio, pre.validDietDays, pre.totalDays),
                                accent = if (pre.validDietDays > 0) healthColors.stepsAccent else healthColors.intakeAccent,
                                modifier = Modifier.weight(1f)
                            )
                            PrecheckMetricCell(
                                title = stringResource(R.string.period_avg_calories),
                                value = if (pre.validDietDays > 0) {
                                    stringResource(R.string.period_avg_calories_val, pre.avgCalories)
                                } else {
                                    stringResource(R.string.period_no_data)
                                },
                                subtitle = stringResource(R.string.period_target_kcal_sub, targetCalories),
                                accent = healthColors.intakeAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = if (pre.validDietDays > 0) {
                                stringResource(
                                    R.string.period_avg_macros,
                                    formatOneDecimal(pre.avgProteinG),
                                    formatOneDecimal(pre.avgCarbsG),
                                    formatOneDecimal(pre.avgFatG)
                                )
                            } else {
                                stringResource(R.string.period_empty_diet_hint)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Garmin / Activity pre-check row
                        val sleepText = if (pre.avgSleepMinutes > 0) {
                            stringResource(R.string.sleep_duration_hm, pre.avgSleepMinutes / 60, pre.avgSleepMinutes % 60)
                        } else "--"
                        val rhrText = pre.avgRestingHrBpm?.let { "$it ${stringResource(R.string.unit_bpm)}" } ?: "--"
                        val garminTag = if (pre.garminActivityDays > 0) {
                            stringResource(R.string.period_vitals_garmin_tag, pre.garminActivityDays)
                        } else ""

                        Text(
                            text = stringResource(R.string.period_vitals_header, pre.validActivityDays, garminTag),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = healthColors.proteinAccent
                        )
                        Text(
                            text = stringResource(
                                R.string.period_vitals_line,
                                pre.avgSteps,
                                pre.avgActiveBurnKcal,
                                sleepText,
                                rhrText
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (!reviewState.generationError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = reviewState.generationError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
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
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (reviewState.isGeneratingReport) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.period_generating_btn),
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
                            text = if (!hasGeminiKey) {
                                stringResource(R.string.period_no_key_btn)
                            } else {
                                stringResource(R.string.period_generate_btn)
                            },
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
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
    val healthColors = MaterialTheme.healthColors
    HealthCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MetricIconBadge(
                    icon = Icons.Rounded.Description,
                    tint = healthColors.sleepAccent,
                    backgroundColor = healthColors.aiBadgeBg
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.period_archive_title, reports.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.period_archive_sub),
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
                color = healthColors.intakeSoftBg.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.period_archive_empty),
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
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        R.string.period_archive_item_summary,
                        report.validDietDays,
                        report.avgCalories,
                        formatOneDecimal(report.avgProteinG),
                        report.avgSteps
                    ),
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
                    text = stringResource(R.string.period_archive_generated_at, createdStr, report.modelName),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_report),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cd_view_report),
                tint = MaterialTheme.colorScheme.primary,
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
    val healthColors = MaterialTheme.healthColors
    val createdStr = remember(report.createdAt) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(report.createdAt))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column {
                Text(
                    text = stringResource(R.string.period_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.period_dialog_meta, report.startDate, report.endDate, createdStr),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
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
                    color = healthColors.stepsSoftBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val sleepStr = if (report.avgSleepMinutes > 0) {
                        stringResource(R.string.sleep_duration_hm, report.avgSleepMinutes / 60, report.avgSleepMinutes % 60)
                    } else "--"
                    val rhrStr = report.avgRestingHrBpm?.let { "${it}bpm" } ?: "--"
                    Text(
                        text = stringResource(
                            R.string.period_dialog_stats,
                            report.validDietDays,
                            report.avgCalories,
                            formatOneDecimal(report.avgProteinG),
                            formatOneDecimal(report.avgCarbsG),
                            formatOneDecimal(report.avgFatG),
                            report.avgSteps,
                            report.avgActiveBurnKcal,
                            sleepStr,
                            rhrStr
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = healthColors.stepsBannerText,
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
                Text(stringResource(R.string.action_close))
            }
        },
        dismissButton = {
            TextButton(onClick = onDelete) {
                Text(stringResource(R.string.period_dialog_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    )
}
