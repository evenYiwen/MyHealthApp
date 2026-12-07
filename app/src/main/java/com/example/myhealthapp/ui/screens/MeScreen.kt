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
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myhealthapp.R
import com.example.myhealthapp.data.backup.BackupPayload
import com.example.myhealthapp.data.local.DEFAULT_GEMINI_MODEL
import com.example.myhealthapp.data.local.UserProfileSettings
import com.example.myhealthapp.data.local.WeeklyReportEntity
import com.example.myhealthapp.data.remote.AiProviderProtocol
import com.example.myhealthapp.data.remote.DEFAULT_OPENAI_BASE_URL
import com.example.myhealthapp.data.remote.DEFAULT_OPENAI_MODEL
import com.example.myhealthapp.data.remote.GarminConnectionDiagnostics
import com.example.myhealthapp.data.remote.GarminEndpointDebugInfo
import com.example.myhealthapp.data.remote.GarminServerRegion
import com.example.myhealthapp.data.remote.GeminiApiClient
import com.example.myhealthapp.data.remote.OPENAI_PROVIDER_PRESETS
import com.example.myhealthapp.data.remote.OpenAiCompatibleApiClient
import com.example.myhealthapp.data.repository.DailyTrendPoint
import com.example.myhealthapp.ui.components.AiPeriodReviewModuleCard
import com.example.myhealthapp.ui.components.HealthCard
import com.example.myhealthapp.ui.components.MetricIconBadge
import com.example.myhealthapp.ui.components.WeeklyReportDetailDialog
import com.example.myhealthapp.ui.components.WeeklyReportHistorySectionCard
import com.example.myhealthapp.ui.theme.healthColors
import com.example.myhealthapp.ui.viewmodel.GarminSyncUiState
import com.example.myhealthapp.ui.viewmodel.PeriodReviewUiState
import com.example.myhealthapp.util.AppLanguage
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
    val healthColors = MaterialTheme.healthColors
    val configuration = LocalConfiguration.current
    val selectedLanguage = remember(configuration) { AppLanguage.getSelectedLanguage() }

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

    var aiProviderProtocol by remember { mutableStateOf(settings.aiProviderProtocol) }
    var geminiApiKey by remember { mutableStateOf(settings.geminiApiKey) }
    var geminiModelName by remember { mutableStateOf(settings.geminiModelName) }
    var openAiBaseUrl by remember { mutableStateOf(settings.openAiBaseUrl) }
    var openAiApiKey by remember { mutableStateOf(settings.openAiApiKey) }
    var openAiModelName by remember { mutableStateOf(settings.openAiModelName) }
    var showModelDropdown by remember { mutableStateOf(false) }
    var targetCaloriesText by remember { mutableStateOf(settings.targetCalories.toString()) }
    var targetProteinText by remember { mutableStateOf(settings.targetProteinGrams.toString()) }
    var personalNote by remember { mutableStateOf(settings.personalNote) }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showOpenAiKey by remember { mutableStateOf(false) }

    LaunchedEffect(settings.garminApiKey, settings.garminRegion) {
        if (settings.garminApiKey.isNotBlank()) {
            onAutoSyncPeriodGarminRange()
        }
    }

    LaunchedEffect(settings) {
        aiProviderProtocol = settings.aiProviderProtocol
        garminApiKey = settings.garminApiKey
        garminRegion = settings.garminRegion
        geminiApiKey = settings.geminiApiKey
        geminiModelName = settings.geminiModelName
        openAiBaseUrl = settings.openAiBaseUrl
        openAiApiKey = settings.openAiApiKey
        openAiModelName = settings.openAiModelName
        targetCaloriesText = settings.targetCalories.toString()
        targetProteinText = settings.targetProteinGrams.toString()
        personalNote = settings.personalNote
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.me_subtitle),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.me_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // 1. Standalone AI Period Health & Nutrition Review Module (Pinned at Top of Page 3)
        item {
            AiPeriodReviewModuleCard(
                reviewState = periodReviewState,
                modelName = settings.activeAiModelDisplayName,
                hasGeminiKey = settings.hasActiveAiConfig,
                hasGarminKey = settings.garminApiKey.isNotBlank(),
                targetCalories = settings.targetCalories,
                onSelectQuickPreset = onSelectPeriodQuickPreset,
                onUpdateDateRange = onUpdatePeriodDateRange,
                onSyncGarminRange = onSyncPeriodGarminRange,
                onGenerateReview = onGeneratePeriodReview
            )
        }

        // 2. 7-Day Intake vs Burn Trend Card
        item {
            SevenDayTrendCard(
                trends = trends,
                targetCalories = settings.targetCalories
            )
        }

        // 3. Profile & AI Provider Settings Card
        item {
            HealthCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.profile_card_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    val isConfigured = settings.hasActiveAiConfig
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isConfigured) {
                            healthColors.stepsSoftBg
                        } else {
                            healthColors.intakeSoftBg
                        }
                    ) {
                        Text(
                            text = when {
                                !isConfigured -> stringResource(R.string.profile_key_missing)
                                settings.aiProviderProtocol == AiProviderProtocol.OPENAI_COMPATIBLE ->
                                    stringResource(R.string.profile_ai_configured)
                                else -> stringResource(R.string.profile_key_saved)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isConfigured) {
                                healthColors.stepsAccent
                            } else {
                                healthColors.intakeAccent
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // AI Provider Protocol Selector (Google Gemini Native vs OpenAI-Compatible)
                Text(
                    text = stringResource(R.string.ai_provider_protocol_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                val protocols = AiProviderProtocol.entries
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    protocols.forEachIndexed { index, protocol ->
                        val isSelected = aiProviderProtocol == protocol
                        val label = when (protocol) {
                            AiProviderProtocol.GEMINI_NATIVE -> stringResource(R.string.ai_provider_gemini_native)
                            AiProviderProtocol.OPENAI_COMPATIBLE -> stringResource(R.string.ai_provider_openai_compat)
                        }
                        SegmentedButton(
                            selected = isSelected,
                            onClick = { aiProviderProtocol = protocol },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = protocols.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = healthColors.aiBadgeBg,
                                activeContentColor = healthColors.aiAccent,
                                activeBorderColor = healthColors.aiAccent
                            )
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (aiProviderProtocol == AiProviderProtocol.GEMINI_NATIVE) {
                    OutlinedTextField(
                        value = geminiApiKey,
                        onValueChange = { geminiApiKey = it },
                        label = { Text(stringResource(R.string.gemini_key_label)) },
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
                                    imageVector = if (showGeminiKey) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = stringResource(
                                        if (showGeminiKey) R.string.cd_hide_key else R.string.cd_show_key
                                    )
                                )
                            }
                        },
                        visualTransformation = if (showGeminiKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.gemini_key_helper),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // AI Model Version selector (editable + dropdown + quick preset chips)
                    val defaultPresetLabel = stringResource(R.string.gemini_model_preset_default)
                    val modelPresets = listOf(
                        "gemini-3.8-flash-lite" to defaultPresetLabel,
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
                            label = { Text(stringResource(R.string.gemini_model_label)) },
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
                                        contentDescription = stringResource(R.string.cd_select_model)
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
                        text = stringResource(
                            R.string.gemini_model_actual_id,
                            GeminiApiClient.resolveModelId(geminiModelName)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = stringResource(R.string.openai_compat_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.openai_presets_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val presetDefaultModels = remember {
                        OPENAI_PROVIDER_PRESETS.map { it.defaultModelHint }.toSet()
                    }
                    val doubaoLabel = stringResource(R.string.openai_preset_doubao)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OPENAI_PROVIDER_PRESETS.forEach { preset ->
                            val presetLabel = when (preset.id) {
                                "openai" -> "OpenAI"
                                "grok" -> "Grok"
                                "claude" -> "Claude"
                                "deepseek" -> "DeepSeek"
                                "doubao" -> doubaoLabel
                                "kimi" -> "Kimi"
                                else -> preset.id
                            }
                            val isPresetSelected = openAiBaseUrl.trim().trimEnd('/')
                                .equals(preset.baseUrl, ignoreCase = true)
                            FilterChip(
                                selected = isPresetSelected,
                                onClick = {
                                    openAiBaseUrl = preset.baseUrl
                                    if (openAiModelName.isBlank() || openAiModelName in presetDefaultModels) {
                                        openAiModelName = preset.defaultModelHint
                                    }
                                },
                                label = { Text(presetLabel, style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = openAiBaseUrl,
                        onValueChange = { openAiBaseUrl = it },
                        label = { Text(stringResource(R.string.openai_base_url_label)) },
                        placeholder = { Text(DEFAULT_OPENAI_BASE_URL) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val previewEndpoint = remember(openAiBaseUrl) {
                        runCatching {
                            OpenAiCompatibleApiClient.buildChatCompletionsUrl(openAiBaseUrl)
                        }.getOrElse {
                            "${openAiBaseUrl.trim().trimEnd('/')}/chat/completions"
                        }
                    }
                    Text(
                        text = stringResource(R.string.openai_endpoint_preview, previewEndpoint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = openAiApiKey,
                        onValueChange = { openAiApiKey = it },
                        label = { Text(stringResource(R.string.openai_api_key_label)) },
                        placeholder = { Text("sk-...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { showOpenAiKey = !showOpenAiKey }) {
                                Icon(
                                    imageVector = if (showOpenAiKey) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = stringResource(
                                        if (showOpenAiKey) R.string.cd_hide_key else R.string.cd_show_key
                                    )
                                )
                            }
                        },
                        visualTransformation = if (showOpenAiKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.openai_api_key_helper),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = openAiModelName,
                        onValueChange = { openAiModelName = it },
                        label = { Text(stringResource(R.string.openai_model_id_label)) },
                        placeholder = { Text(stringResource(R.string.openai_model_id_placeholder)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = targetCaloriesText,
                        onValueChange = { targetCaloriesText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(stringResource(R.string.target_calories_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetProteinText,
                        onValueChange = { targetProteinText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(stringResource(R.string.target_protein_label)) },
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
                    text = stringResource(
                        R.string.target_macros_preview,
                        previewSettings.targetCarbsGrams,
                        previewSettings.targetFatGrams
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.personal_note_header),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                val quickTags = listOf(
                    stringResource(R.string.tag_fat_loss),
                    stringResource(R.string.tag_muscle_gain),
                    stringResource(R.string.tag_maintenance),
                    stringResource(R.string.tag_low_sugar),
                    stringResource(R.string.tag_strength_recovery)
                )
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
                                    "$tag, $personalNote"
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
                    label = { Text(stringResource(R.string.personal_note_hint)) },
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
                                aiProviderProtocol = aiProviderProtocol,
                                geminiApiKey = geminiApiKey.trim(),
                                geminiModelName = GeminiApiClient.resolveModelId(geminiModelName),
                                openAiBaseUrl = openAiBaseUrl.trim().ifBlank { DEFAULT_OPENAI_BASE_URL },
                                openAiApiKey = openAiApiKey.trim(),
                                openAiModelName = openAiModelName.trim().ifBlank { DEFAULT_OPENAI_MODEL },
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
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_save_profile),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 4. Garmin Personal API Configuration & Diagnostics Card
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

        // 5. Data Backup & Restore Card (SAF CreateDocument / OpenDocument, zero permissions)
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

        // 6. Historical Period Review Archive List (Room WeeklyReportEntity)
        item {
            WeeklyReportHistorySectionCard(
                reports = weeklyReports,
                onOpenReport = { report -> onOpenWeeklyReport(report) },
                onDeleteReport = onDeleteWeeklyReport
            )
        }

        // 7. Language Settings Card (Pinned at Bottom of Page 3)
        item {
            LanguageSettingsCard(
                selectedLanguage = selectedLanguage,
                onSelectLanguage = { lang -> AppLanguage.applyLanguage(lang) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanguageSettingsCard(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    val healthColors = MaterialTheme.healthColors
    val languageOptions = listOf(
        AppLanguage.SYSTEM to stringResource(R.string.lang_system_default),
        AppLanguage.ENGLISH to stringResource(R.string.lang_english),
        AppLanguage.SIMPLIFIED_CHINESE to stringResource(R.string.lang_zh_cn),
        AppLanguage.TRADITIONAL_CHINESE to stringResource(R.string.lang_zh_tw),
        AppLanguage.JAPANESE to stringResource(R.string.lang_ja)
    )

    HealthCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricIconBadge(
                icon = Icons.Rounded.Translate,
                tint = MaterialTheme.colorScheme.primary,
                backgroundColor = healthColors.aiBadgeBg
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.language_card_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.language_card_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            languageOptions.forEach { (language, label) ->
                val isSelected = selectedLanguage == language
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectLanguage(language) },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    shape = RoundedCornerShape(12.dp)
                )
            }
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
    val healthColors = MaterialTheme.healthColors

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
                    tint = MaterialTheme.colorScheme.primary,
                    backgroundColor = healthColors.stepsSoftBg
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.backup_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.backup_card_subtitle, customFoodCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(R.string.backup_card_desc),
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
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.backup_btn_export_json))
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
                Text(stringResource(R.string.backup_btn_import_json))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onClickExportCsv,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, healthColors.stepsAccent.copy(alpha = 0.5f))
        ) {
            Icon(
                imageVector = Icons.Rounded.TableChart,
                contentDescription = null,
                tint = healthColors.stepsAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.backup_btn_export_csv),
                color = healthColors.stepsAccent,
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
    val healthColors = MaterialTheme.healthColors

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.backup_import_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = healthColors.stepsSoftBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(R.string.backup_import_valid),
                            style = MaterialTheme.typography.labelLarge,
                            color = healthColors.stepsAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                R.string.backup_import_counts,
                                payload.customFoods.size,
                                payload.foodLogs.size
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.backup_import_choose),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Button(
                    onClick = onMergeImport,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.backup_import_merge),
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
                        text = stringResource(R.string.backup_import_overwrite),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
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
    val healthColors = MaterialTheme.healthColors
    val badgeText = when {
        syncState.isSyncing -> stringResource(R.string.garmin_status_syncing)
        !syncState.errorMessage.isNullOrBlank() -> stringResource(R.string.garmin_status_error)
        syncState.lastSyncedAt != null -> stringResource(R.string.garmin_status_synced)
        savedHasKey -> stringResource(R.string.garmin_status_saved)
        else -> stringResource(R.string.garmin_status_unconfigured)
    }
    val badgeBg = when {
        !syncState.errorMessage.isNullOrBlank() -> MaterialTheme.colorScheme.errorContainer
        savedHasKey -> healthColors.stepsSoftBg
        else -> healthColors.intakeSoftBg
    }
    val badgeColor = when {
        !syncState.errorMessage.isNullOrBlank() -> MaterialTheme.colorScheme.error
        savedHasKey -> healthColors.stepsAccent
        else -> healthColors.intakeAccent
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
                    tint = MaterialTheme.colorScheme.primary,
                    backgroundColor = healthColors.stepsSoftBg
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.garmin_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.garmin_card_subtitle),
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
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.garmin_region_label),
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
                val regionLabel = when (region) {
                    GarminServerRegion.GLOBAL -> stringResource(R.string.garmin_region_global)
                    GarminServerRegion.CHINA -> stringResource(R.string.garmin_region_china)
                }
                SegmentedButton(
                    selected = isSelected,
                    onClick = { onSelectRegion(region) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = regions.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = healthColors.stepsSoftBg,
                        activeContentColor = healthColors.stepsAccent,
                        activeBorderColor = healthColors.stepsAccent
                    )
                ) {
                    Text(
                        text = regionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.garmin_region_baseurl_hint, selectedRegion.baseUrl),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = apiKey,
            onValueChange = onApiKeyChange,
            label = { Text(stringResource(R.string.garmin_key_label)) },
            placeholder = { Text(stringResource(R.string.garmin_key_placeholder)) },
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
                        imageVector = if (showApiKey) {
                            Icons.Rounded.VisibilityOff
                        } else {
                            Icons.Rounded.Visibility
                        },
                        contentDescription = stringResource(
                            if (showApiKey) R.string.cd_hide_key else R.string.cd_show_key
                        )
                    )
                }
            },
            visualTransformation = if (showApiKey) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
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
                text = stringResource(R.string.garmin_last_synced_time, timeStr),
                style = MaterialTheme.typography.labelSmall,
                color = healthColors.stepsAccent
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
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.garmin_btn_save))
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
                    Text(stringResource(R.string.garmin_btn_testing))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.BugReport,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.garmin_btn_test))
                }
            }
        }

        // Diagnostic output panel directly below "Test Connection" button
        syncState.diagnostics?.let { diag ->
            Spacer(modifier = Modifier.height(14.dp))
            GarminDiagnosticsPanel(diagnostics = diag)
        }
    }
}

@Composable
private fun GarminDiagnosticsPanel(diagnostics: GarminConnectionDiagnostics) {
    val healthColors = MaterialTheme.healthColors
    val networkErrorLabel = stringResource(R.string.garmin_diag_network_err)
    val genericErrorLabel = stringResource(R.string.garmin_diag_err)
    val emptyBodyLabel = stringResource(R.string.garmin_diag_empty_body)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        SelectionContainer {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.garmin_diag_title),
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
                    !diagnostics.tokenSuccess -> stringResource(
                        R.string.garmin_diag_fail_step1,
                        diagnostics.tokenHttpCode?.toString() ?: networkErrorLabel
                    )
                    failedEndpoints.isNotEmpty() -> {
                        val details = failedEndpoints.joinToString(" / ") {
                            "${it.endpointName.substringBefore(' ')}(HTTP ${it.httpCode?.toString() ?: genericErrorLabel})"
                        }
                        stringResource(R.string.garmin_diag_fail_step2, details)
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
                    val source = if (diagnostics.tokenFromCache) {
                        stringResource(R.string.garmin_diag_step1_cache)
                    } else {
                        stringResource(R.string.garmin_diag_step1_post, diagnostics.tokenHttpCode ?: 200)
                    }
                    stringResource(R.string.garmin_diag_step1_ok, source)
                } else {
                    stringResource(
                        R.string.garmin_diag_step1_fail,
                        diagnostics.tokenHttpCode?.toString() ?: networkErrorLabel
                    )
                }
                Text(
                    text = step1Status,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (diagnostics.tokenSuccess) {
                        healthColors.stepsAccent
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )

                if (diagnostics.tokenSuccess) {
                    val expText = diagnostics.tokenExpiresInSec?.let {
                        stringResource(R.string.garmin_diag_token_expires, it)
                    } ?: ""
                    Text(
                        text = stringResource(
                            R.string.garmin_diag_token_line,
                            diagnostics.tokenPreview ?: "OK",
                            expText
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = stringResource(
                            R.string.garmin_diag_raw_body,
                            diagnostics.tokenRawOrError.ifBlank { emptyBodyLabel }.take(400)
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        ),
                        color = MaterialTheme.colorScheme.error
                    )
                }

                // Step 2: All 4 Swagger Microservice Endpoints
                diagnostics.endpoints.forEach { endpoint ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    EndpointDebugBlock(info = endpoint)
                }
            }
        }
    }
}

@Composable
private fun EndpointDebugBlock(info: GarminEndpointDebugInfo) {
    val healthColors = MaterialTheme.healthColors
    val networkErrorLabel = stringResource(R.string.garmin_diag_network_err)
    val emptyBodyLabel = stringResource(R.string.garmin_diag_empty_body)

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        val prefix = if (info.isSuccess) "✓" else "✗"
        Text(
            text = stringResource(
                R.string.garmin_diag_step2_row,
                prefix,
                info.endpointName,
                info.httpCode?.toString() ?: networkErrorLabel
            ),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (info.isSuccess) {
                healthColors.stepsAccent
            } else {
                MaterialTheme.colorScheme.error
            }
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
        val rawSnippet = info.rawBody.trim().ifBlank { emptyBodyLabel }.take(320)
        Text(
            text = stringResource(R.string.garmin_diag_raw_body, rawSnippet),
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            ),
            color = if (info.isSuccess) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.error
            }
        )
    }
}

@Composable
private fun SevenDayTrendCard(
    trends: List<DailyTrendPoint>,
    targetCalories: Int
) {
    val healthColors = MaterialTheme.healthColors
    val todayLabel = stringResource(R.string.today)
    val outlineColor = MaterialTheme.colorScheme.outline
    val intakeAccentColor = healthColors.intakeAccent
    val burnAccentColor = healthColors.burnAccent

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
                text = stringResource(R.string.trend_card_title),
                style = MaterialTheme.typography.titleMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChartLegendDot(
                    color = intakeAccentColor,
                    label = stringResource(R.string.trend_legend_intake)
                )
                ChartLegendDot(
                    color = burnAccentColor,
                    label = stringResource(R.string.trend_legend_burn)
                )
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
                color = healthColors.intakeSoftBg
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = stringResource(R.string.trend_avg_intake),
                        style = MaterialTheme.typography.labelSmall,
                        color = intakeAccentColor
                    )
                    Text(
                        text = "$avgIntake ${stringResource(R.string.unit_kcal)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = healthColors.burnSoftBg
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = stringResource(R.string.trend_avg_burn),
                        style = MaterialTheme.typography.labelSmall,
                        color = burnAccentColor
                    )
                    Text(
                        text = "$avgBurn ${stringResource(R.string.unit_kcal)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (selectedPoint != null) {
            val selectedLabel = if (selectedPoint.isToday) todayLabel else selectedPoint.shortLabel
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
                        text = "$selectedLabel (${selectedPoint.date.substring(5)})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(
                            R.string.trend_selected_summary,
                            selectedPoint.intakeKcal,
                            selectedPoint.activeBurnKcal
                        ),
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
                        color = outlineColor,
                        start = Offset(0f, chartHeight),
                        end = Offset(size.width, chartHeight),
                        strokeWidth = 1.dp.toPx()
                    )

                    val targetY = chartHeight * (1f - (targetCalories / maxValue).coerceIn(0f, 1f))
                    drawLine(
                        color = intakeAccentColor.copy(alpha = 0.45f),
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
                            color = intakeAccentColor.copy(alpha = alpha),
                            topLeft = Offset(
                                x = centerX - barWidth - gap / 2f,
                                y = chartHeight - intakeHeight
                            ),
                            size = Size(barWidth, intakeHeight.coerceAtLeast(3.dp.toPx())),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )

                        drawRoundRect(
                            color = burnAccentColor.copy(alpha = alpha),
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
                    val pointLabel = if (point.isToday) todayLabel else point.shortLabel
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedIndex = index }
                    ) {
                        Text(
                            text = pointLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.trend_target_dashed, targetCalories),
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
