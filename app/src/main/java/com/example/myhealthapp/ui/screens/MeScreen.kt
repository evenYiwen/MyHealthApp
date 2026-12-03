package com.example.myhealthapp.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myhealthapp.data.backup.BackupPayload
import com.example.myhealthapp.data.local.DEFAULT_GEMINI_MODEL
import com.example.myhealthapp.data.local.UserProfileSettings
import com.example.myhealthapp.data.local.WeeklyReportEntity
import com.example.myhealthapp.data.remote.GarminConnectionDiagnostics
import com.example.myhealthapp.data.remote.GarminEndpointDebugInfo
import com.example.myhealthapp.data.remote.GarminServerRegion
import com.example.myhealthapp.data.remote.GeminiApiClient
import com.example.myhealthapp.data.repository.DailyTrendPoint
import com.example.myhealthapp.ui.components.AiPeriodReviewModuleCard
import com.example.myhealthapp.ui.components.HealthCard
import com.example.myhealthapp.ui.components.MetricIconBadge
import com.example.myhealthapp.ui.components.WeeklyReportDetailDialog
import com.example.myhealthapp.ui.components.WeeklyReportHistorySectionCard
import com.example.myhealthapp.ui.theme.BurnAccent
import com.example.myhealthapp.ui.theme.BurnSoftBg
import com.example.myhealthapp.ui.theme.HealthOutline
import com.example.myhealthapp.ui.theme.HealthOutlineVariant
import com.example.myhealthapp.ui.theme.HealthPrimary
import com.example.myhealthapp.ui.theme.IntakeAccent
import com.example.myhealthapp.ui.theme.IntakeSoftBg
import com.example.myhealthapp.ui.theme.StepsAccent
import com.example.myhealthapp.ui.theme.StepsSoftBg
import com.example.myhealthapp.ui.viewmodel.GarminSyncUiState
import com.example.myhealthapp.ui.viewmodel.PeriodReviewUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeScreen(
    trends: List<DailyTrendPoint>,
    settings: UserProfileSettings,
    garminSyncState: GarminSyncUiState,
    periodReviewState: PeriodReviewUiState = PeriodReviewUiState(),
    weeklyReports: List<WeeklyReportEntity> = emptyList(),
    customFoodCount: Int = 0,
    pendingImportPayload: BackupPayload? = null,
    onSelectPeriodQuickPreset: (Int) -> Unit = {},
    onUpdatePeriodDateRange: (startIso: String, endIso: String) -> Unit = { _, _ -> },
    onSyncPeriodGarminRange: () -> Unit = {},
    onAutoSyncPeriodGarminRange: () -> Unit = {},
    onGeneratePeriodReview: () -> Unit = {},
    onOpenWeeklyReport: (WeeklyReportEntity?) -> Unit = {},
    onDeleteWeeklyReport: (WeeklyReportEntity) -> Unit = {},
    onSwitchGarminRegion: (GarminServerRegion) -> Unit = {},
    onSaveGarminConfig: (apiKey: String, region: GarminServerRegion) -> Unit,
    onTestGarminConnection: (apiKey: String, region: GarminServerRegion) -> Unit,
    onSaveSettings: (UserProfileSettings) -> Unit,
    onExportDietCsv: (Context, Uri) -> Unit = { _, _ -> },
    onExportBackup: (Context, Uri) -> Unit = { _, _ -> },
    onImportBackupUri: (Context, Uri) -> Unit = { _, _ -> },
    onConfirmImport: (overwrite: Boolean) -> Unit = {},
    onCancelImport: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val exportDietCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            onExportDietCsv(context, uri)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackup(context, uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportBackupUri(context, uri)
        }
    }

    pendingImportPayload?.let { payload ->
        BackupImportConfirmDialog(
            payload = payload,
            onMergeImport = { onConfirmImport(false) },
            onOverwriteImport = { onConfirmImport(true) },
            onDismiss = onCancelImport
        )
    }

    periodReviewState.activeViewingReport?.let { report ->
        WeeklyReportDetailDialog(
            report = report,
            onDelete = { onDeleteWeeklyReport(report) },
            onDismiss = { onOpenWeeklyReport(null) }
        )
    }

    var garminApiKey by remember { mutableStateOf(settings.garminApiKey) }
    var garminRegion by remember { mutableStateOf(settings.garminRegion) }
    var showGarminKey by remember { mutableStateOf(false) }

    var geminiApiKey by remember { mutableStateOf(settings.geminiApiKey) }
    var geminiModelName by remember { mutableStateOf(settings.geminiModelName) }
    var showModelDropdown by remember { mutableStateOf(false) }
    var targetCaloriesText by remember { mutableStateOf(settings.targetCalories.toString()) }
    var targetProteinText by remember { mutableStateOf(settings.targetProteinGrams.toString()) }
    var personalNote by remember { mutableStateOf(settings.personalNote) }
    var showGeminiKey by remember { mutableStateOf(false) }

    LaunchedEffect(settings.garminApiKey, settings.garminRegion) {
        if (settings.garminApiKey.isNotBlank()) {
            onAutoSyncPeriodGarminRange()
        }
    }

    LaunchedEffect(settings) {
        garminApiKey = settings.garminApiKey
        garminRegion = settings.garminRegion
        geminiApiKey = settings.geminiApiKey
        geminiModelName = settings.geminiModelName
        targetCaloriesText = settings.targetCalories.toString()
        targetProteinText = settings.targetProteinGrams.toString()
        personalNote = settings.personalNote
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "我的健康档案",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "趋势与设置",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // 0. Standalone AI Period Health & Nutrition Review Module (Pinned at Top of Page 3)
        item {
            AiPeriodReviewModuleCard(
                reviewState = periodReviewState,
                modelName = settings.geminiModelName,
                hasGeminiKey = settings.geminiApiKey.isNotBlank(),
                hasGarminKey = settings.garminApiKey.isNotBlank(),
                targetCalories = settings.targetCalories,
                onSelectQuickPreset = onSelectPeriodQuickPreset,
                onUpdateDateRange = onUpdatePeriodDateRange,
                onSyncGarminRange = onSyncPeriodGarminRange,
                onGenerateReview = onGeneratePeriodReview
            )
        }

        // 1. Garmin Personal API Configuration & Diagnostics Card
        item {
            GarminApiConfigCard(
                savedHasKey = settings.garminApiKey.isNotBlank(),
                selectedRegion = garminRegion,
                onSelectRegion = { newRegion ->
                    if (garminRegion != newRegion) {
                        garminRegion = newRegion
                        onSwitchGarminRegion(newRegion)
                    }
                },
                apiKey = garminApiKey,
                onApiKeyChange = { garminApiKey = it },
                showApiKey = showGarminKey,
                onToggleShowKey = { showGarminKey = !showGarminKey },
                syncState = garminSyncState,
                onSaveConfig = { onSaveGarminConfig(garminApiKey, garminRegion) },
                onTestConnection = { onTestGarminConnection(garminApiKey, garminRegion) }
            )
        }

        // 2. 7-Day Intake vs Burn Trend Card
        item {
            SevenDayTrendCard(
                trends = trends,
                targetCalories = settings.targetCalories
            )
        }

        // 3. Profile & Gemini AI Settings Card
        item {
            HealthCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "个人资料与 AI 设置",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (settings.geminiApiKey.isNotBlank()) StepsSoftBg else IntakeSoftBg
                    ) {
                        Text(
                            text = if (settings.geminiApiKey.isNotBlank()) "Gemini Key 已保存" else "未配置 Key",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (settings.geminiApiKey.isNotBlank()) StepsAccent else IntakeAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = geminiApiKey,
                    onValueChange = { geminiApiKey = it },
                    label = { Text("Gemini API Key") },
                    placeholder = { Text("AIzaSy...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                            Icon(
                                imageVector = if (showGeminiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showGeminiKey) "隐藏 Key" else "显示 Key"
                            )
                        }
                    },
                    visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "仅保存在本机 DataStore 中，用于直连下方指定的 Gemini 模型生成每日建议、识图记账与营养成分表建库。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                // AI Model Version selector (editable + dropdown + quick preset chips)
                val modelPresets = listOf(
                    "gemini-3.8-flash-lite" to "gemini-3.8-flash-lite（默认·最省Token）",
                    "gemini-3.5-flash-lite" to "gemini-3.5-flash-lite",
                    "gemini-3.8-flash" to "gemini-3.8-flash",
                    "gemini-3.5-flash" to "gemini-3.5-flash",
                    "gemini-3.1-flash" to "gemini-3.1-flash",
                    "gemini-4-hydrogen" to "4 Hydrogen (gemini-4-hydrogen)"
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = geminiModelName,
                        onValueChange = { geminiModelName = it },
                        label = { Text("AI 模型名称") },
                        placeholder = { Text(DEFAULT_GEMINI_MODEL) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { showModelDropdown = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "选择模型版本"
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    DropdownMenu(
                        expanded = showModelDropdown,
                        onDismissRequest = { showModelDropdown = false }
                    ) {
                        modelPresets.forEach { (modelId, displayLabel) ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = displayLabel,
                                        fontWeight = if (GeminiApiClient.resolveModelId(geminiModelName) == modelId) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        }
                                    )
                                },
                                onClick = {
                                    geminiModelName = modelId
                                    showModelDropdown = false
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val resolvedCurrent = GeminiApiClient.resolveModelId(geminiModelName)
                    val chipLabels = listOf(
                        "gemini-3.8-flash-lite" to "3.8 Flash-Lite",
                        "gemini-3.5-flash-lite" to "3.5 Flash-Lite",
                        "gemini-3.8-flash" to "3.8 Flash",
                        "gemini-3.5-flash" to "3.5 Flash",
                        "gemini-3.1-flash" to "3.1 Flash",
                        "gemini-4-hydrogen" to "4 Hydrogen"
                    )
                    chipLabels.forEach { (modelId, shortLabel) ->
                        FilterChip(
                            selected = resolvedCurrent == modelId,
                            onClick = { geminiModelName = modelId },
                            label = { Text(shortLabel, style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "实际请求模型 ID：${GeminiApiClient.resolveModelId(geminiModelName)}（支持手动微调或快捷切换）",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = targetCaloriesText,
                        onValueChange = { targetCaloriesText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("每日目标热量 (kcal)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetProteinText,
                        onValueChange = { targetProteinText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("目标蛋白质 (g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                val previewSettings = UserProfileSettings(
                    targetCalories = targetCaloriesText.toIntOrNull() ?: 1800,
                    targetProteinGrams = targetProteinText.toIntOrNull() ?: 120
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "自动推算参考目标：碳水 ${previewSettings.targetCarbsGrams}g · 脂肪 ${previewSettings.targetFatGrams}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "个人简短备注（作为 AI 每日建议上下文）",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                val quickTags = listOf("减脂期", "增肌期", "维持体脂", "控糖饮食", "力量训练恢复")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickTags.forEach { tag ->
                        val selected = personalNote.contains(tag)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                personalNote = if (personalNote.isBlank()) {
                                    tag
                                } else if (!selected) {
                                    "$tag，$personalNote"
                                } else {
                                    personalNote
                                }
                            },
                            label = { Text(tag, style = MaterialTheme.typography.labelMedium) },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = personalNote,
                    onValueChange = { personalNote = it },
                    label = { Text("例如：减脂期，每周跑步3次，晚上尽量不吃精制碳水") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = {
                        onSaveSettings(
                            UserProfileSettings(
                                geminiApiKey = geminiApiKey.trim(),
                                geminiModelName = GeminiApiClient.resolveModelId(geminiModelName),
                                garminApiKey = garminApiKey.trim(),
                                garminRegion = garminRegion,
                                garminApiBaseUrl = garminRegion.baseUrl,
                                targetCalories = (targetCaloriesText.toIntOrNull() ?: 1800).coerceIn(800, 6000),
                                targetProteinGrams = (targetProteinText.toIntOrNull() ?: 120).coerceIn(20, 400),
                                personalNote = personalNote.trim()
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HealthPrimary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "保存个人设置",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 4. Data Backup & Restore Card (SAF CreateDocument / OpenDocument, zero permissions)
        item {
            DataBackupRestoreCard(
                customFoodCount = customFoodCount,
                onClickExportCsv = {
                    val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                    exportDietCsvLauncher.launch("DietLog_$dateStamp.csv")
                },
                onClickExport = {
                    val dateStamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                    exportBackupLauncher.launch("MyHealthApp_Backup_$dateStamp.json")
                },
                onClickImport = {
                    importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            )
        }

        // 5. Historical Period Review Archive List (Room WeeklyReportEntity)
        item {
            WeeklyReportHistorySectionCard(
                reports = weeklyReports,
                onOpenReport = { report -> onOpenWeeklyReport(report) },
                onDeleteReport = onDeleteWeeklyReport
            )
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DataBackupRestoreCard(
    customFoodCount: Int,
    onClickExportCsv: () -> Unit,
    onClickExport: () -> Unit,
    onClickImport: () -> Unit
) {
    HealthCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                MetricIconBadge(
                    icon = Icons.Rounded.Backup,
                    tint = HealthPrimary,
                    backgroundColor = StepsSoftBg
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "数据备份与恢复",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "食物库（当前 $customFoodCount 种）· JSON 备份恢复 · CSV 表格导出",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "支持将全部饮食日志导出为带 UTF-8 BOM 头的 .csv 表格（Excel 打开中文不乱码），或通过 .json 完整备份/恢复常用食物库与历史饮食记录，无需额外存储权限。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onClickExport,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HealthPrimary,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("导出备份 (JSON)")
            }

            OutlinedButton(
                onClick = onClickImport,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileUpload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("导入恢复 (JSON)")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onClickExportCsv,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, StepsAccent.copy(alpha = 0.5f))
        ) {
            Icon(
                imageVector = Icons.Rounded.TableChart,
                contentDescription = null,
                tint = StepsAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "导出饮食日志表格 (.csv)",
                color = StepsAccent,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun BackupImportConfirmDialog(
    payload: BackupPayload,
    onMergeImport: () -> Unit,
    onOverwriteImport: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "确认导入备份数据",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StepsSoftBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "备份文件校验通过",
                            style = MaterialTheme.typography.labelLarge,
                            color = StepsAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "• 常用食物库：${payload.customFoods.size} 种\n• 饮食记账记录：${payload.foodLogs.size} 条",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = "请选择导入方式：",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Button(
                    onClick = onMergeImport,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HealthPrimary,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "合并导入（保留现有数据并追加）",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = onOverwriteImport,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "清空并覆盖恢复",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GarminApiConfigCard(
    savedHasKey: Boolean,
    selectedRegion: GarminServerRegion,
    onSelectRegion: (GarminServerRegion) -> Unit,
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    showApiKey: Boolean,
    onToggleShowKey: () -> Unit,
    syncState: GarminSyncUiState,
    onSaveConfig: () -> Unit,
    onTestConnection: () -> Unit
) {
    val badgeText = when {
        syncState.isSyncing -> "请求中…"
        !syncState.errorMessage.isNullOrBlank() -> "请求异常"
        syncState.lastSyncedAt != null -> "已同步"
        savedHasKey -> "Key 已保存"
        else -> "未配置"
    }
    val badgeBg = when {
        !syncState.errorMessage.isNullOrBlank() -> MaterialTheme.colorScheme.errorContainer
        savedHasKey -> StepsSoftBg
        else -> IntakeSoftBg
    }
    val badgeColor = when {
        !syncState.errorMessage.isNullOrBlank() -> MaterialTheme.colorScheme.error
        savedHasKey -> StepsAccent
        else -> IntakeAccent
    }

    HealthCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                MetricIconBadge(
                    icon = Icons.Rounded.Watch,
                    tint = HealthPrimary,
                    backgroundColor = StepsSoftBg
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Garmin Connect Personal API",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "每日汇总 · 睡眠 · 身体电量 · HRV 微服务直连",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = badgeBg
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Server Region Segmented Selector ABOVE the Garmin Personal API Key input
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = HealthPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Garmin 服务器区服",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        val regions = GarminServerRegion.entries
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            regions.forEachIndexed { index, region ->
                val isSelected = selectedRegion == region
                SegmentedButton(
                    selected = isSelected,
                    onClick = { onSelectRegion(region) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = regions.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = StepsSoftBg,
                        activeContentColor = StepsAccent,
                        activeBorderColor = StepsAccent
                    )
                ) {
                    Text(
                        text = region.displayLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "当前请求基地址：${selectedRegion.baseUrl}（切换区服或修改密钥会自动清空旧 Token 缓存）",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = apiKey,
            onValueChange = onApiKeyChange,
            label = { Text("Garmin Personal Data API Key (GCDC 密钥)") },
            placeholder = { Text("输入 GCDC 密钥（自动附加 ApiKey 前缀）") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Key,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                IconButton(onClick = onToggleShowKey) {
                    Icon(
                        imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showApiKey) "隐藏密钥" else "显示密钥"
                    )
                }
            },
            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (syncState.lastSyncedAt != null && syncState.errorMessage.isNullOrBlank()) {
            val timeStr = remember(syncState.lastSyncedAt) {
                SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(syncState.lastSyncedAt))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "最近成功同步于 $timeStr",
                style = MaterialTheme.typography.labelSmall,
                color = StepsAccent
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onSaveConfig,
                enabled = !syncState.isSyncing,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HealthPrimary,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("保存配置")
            }

            OutlinedButton(
                onClick = onTestConnection,
                enabled = !syncState.isSyncing,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (syncState.isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("测试中…")
                } else {
                    Icon(
                        imageVector = Icons.Rounded.BugReport,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("测试连接")
                }
            }
        }

        // Diagnostic output panel directly below "测试连接" button
        syncState.diagnostics?.let { diag ->
            Spacer(modifier = Modifier.height(14.dp))
            GarminDiagnosticsPanel(diagnostics = diag)
        }
    }
}

@Composable
private fun GarminDiagnosticsPanel(diagnostics: GarminConnectionDiagnostics) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF6F8FA),
        border = BorderStroke(1.dp, HealthOutlineVariant)
    ) {
        SelectionContainer {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "连接诊断详情（长按可复制）",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "BaseURL: ${diagnostics.baseUrl}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Highlight failed phase clearly if non-200 or empty parse occurred
                val failedEndpoints = diagnostics.endpoints.filter { !it.isSuccess }
                val failedPhaseSummary = when {
                    !diagnostics.tokenSuccess ->
                        "出错阶段：第一步（换取 Token）· HTTP ${diagnostics.tokenHttpCode ?: "网络异常"}"
                    failedEndpoints.isNotEmpty() -> {
                        val details = failedEndpoints.joinToString(" / ") {
                            "${it.endpointName.substringBefore(' ')}(HTTP ${it.httpCode ?: "异常"})"
                        }
                        "第二步存在异常或解析为空：$details"
                    }
                    else -> null
                }

                if (failedPhaseSummary != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = failedPhaseSummary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Step 1: Token exchange status
                val step1Status = if (diagnostics.tokenSuccess) {
                    val source = if (diagnostics.tokenFromCache) "本地缓存" else "POST 换取成功 (HTTP ${diagnostics.tokenHttpCode ?: 200})"
                    "✓ 第一步（换取 Token）：$source"
                } else {
                    "✗ 第一步（换取 Token）失败 · HTTP ${diagnostics.tokenHttpCode ?: "网络异常"}"
                }
                Text(
                    text = step1Status,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (diagnostics.tokenSuccess) StepsAccent else MaterialTheme.colorScheme.error
                )

                if (diagnostics.tokenSuccess) {
                    val expText = diagnostics.tokenExpiresInSec?.let { " · 有效约 ${it}s" } ?: ""
                    Text(
                        text = "Token: ${diagnostics.tokenPreview ?: "已获取"}$expText",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Response Body：${diagnostics.tokenRawOrError.ifBlank { "(空响应体)" }.take(400)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        ),
                        color = MaterialTheme.colorScheme.error
                    )
                }

                // Step 2: All 4 Swagger Microservice Endpoints
                diagnostics.endpoints.forEach { endpoint ->
                    HorizontalDivider(color = HealthOutlineVariant)
                    EndpointDebugBlock(info = endpoint)
                }
            }
        }
    }
}

@Composable
private fun EndpointDebugBlock(info: GarminEndpointDebugInfo) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        val prefix = if (info.isSuccess) "✓" else "✗"
        Text(
            text = "$prefix 第二步 ${info.endpointName} · HTTP ${info.httpCode ?: "网络异常"}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (info.isSuccess) StepsAccent else MaterialTheme.colorScheme.error
        )
        Text(
            text = info.parseSummary,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "URL: ${info.requestUrl}",
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val rawSnippet = info.rawBody.trim().ifBlank { "(空响应体)" }.take(320)
        Text(
            text = "响应前300字：$rawSnippet",
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            ),
            color = if (info.isSuccess) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun SevenDayTrendCard(
    trends: List<DailyTrendPoint>,
    targetCalories: Int
) {
    var selectedIndex by remember(trends.size) {
        mutableIntStateOf((trends.size - 1).coerceAtLeast(0))
    }

    val avgIntake = if (trends.isNotEmpty()) trends.sumOf { it.intakeKcal } / trends.size else 0
    val avgBurn = if (trends.isNotEmpty()) trends.sumOf { it.activeBurnKcal } / trends.size else 0
    val selectedPoint = trends.getOrNull(selectedIndex)

    HealthCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "近 7 日热量收支趋势",
                style = MaterialTheme.typography.titleMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChartLegendDot(color = IntakeAccent, label = "摄入")
                ChartLegendDot(color = BurnAccent, label = "活动消耗")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = IntakeSoftBg
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "7日日均摄入",
                        style = MaterialTheme.typography.labelSmall,
                        color = IntakeAccent
                    )
                    Text(
                        text = "$avgIntake kcal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = BurnSoftBg
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "7日日均消耗",
                        style = MaterialTheme.typography.labelSmall,
                        color = BurnAccent
                    )
                    Text(
                        text = "$avgBurn kcal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (selectedPoint != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedPoint.shortLabel} (${selectedPoint.date.substring(5)})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "摄入 ${selectedPoint.intakeKcal} · 消耗 ${selectedPoint.activeBurnKcal} kcal",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (trends.isNotEmpty()) {
            val maxValue = max(
                targetCalories,
                trends.maxOf { max(it.intakeKcal, it.activeBurnKcal) }
            ).coerceAtLeast(500) * 1.15f

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val chartHeight = size.height - 8.dp.toPx()
                    val groupWidth = size.width / trends.size
                    val barWidth = (groupWidth * 0.28f).coerceIn(8.dp.toPx(), 16.dp.toPx())
                    val gap = 3.dp.toPx()

                    drawLine(
                        color = HealthOutline,
                        start = Offset(0f, chartHeight),
                        end = Offset(size.width, chartHeight),
                        strokeWidth = 1.dp.toPx()
                    )

                    val targetY = chartHeight * (1f - (targetCalories / maxValue).coerceIn(0f, 1f))
                    drawLine(
                        color = IntakeAccent.copy(alpha = 0.45f),
                        start = Offset(0f, targetY),
                        end = Offset(size.width, targetY),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )

                    trends.forEachIndexed { index, point ->
                        val centerX = groupWidth * index + groupWidth / 2f
                        val isSelected = index == selectedIndex
                        val alpha = if (isSelected) 1f else 0.72f

                        val intakeHeight = (point.intakeKcal / maxValue).coerceIn(0f, 1f) * chartHeight
                        val burnHeight = (point.activeBurnKcal / maxValue).coerceIn(0f, 1f) * chartHeight

                        drawRoundRect(
                            color = IntakeAccent.copy(alpha = alpha),
                            topLeft = Offset(
                                x = centerX - barWidth - gap / 2f,
                                y = chartHeight - intakeHeight
                            ),
                            size = Size(barWidth, intakeHeight.coerceAtLeast(3.dp.toPx())),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )

                        drawRoundRect(
                            color = BurnAccent.copy(alpha = alpha),
                            topLeft = Offset(
                                x = centerX + gap / 2f,
                                y = chartHeight - burnHeight
                            ),
                            size = Size(barWidth, burnHeight.coerceAtLeast(3.dp.toPx())),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                trends.forEachIndexed { index, point ->
                    val isSelected = index == selectedIndex
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) HealthPrimary.copy(alpha = 0.12f) else Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedIndex = index }
                    ) {
                        Text(
                            text = point.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) HealthPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "虚线为每日目标热量 ($targetCalories kcal)，点击日期可查看明细",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
