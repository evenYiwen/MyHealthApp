package com.example.myhealthapp.ui.navigation

import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.myhealthapp.ui.components.FoodEntryEditDialog
import com.example.myhealthapp.ui.components.LabelScanningLoadingDialog
import com.example.myhealthapp.ui.screens.AiNutritionChatScreen
import com.example.myhealthapp.ui.screens.CustomFoodLibraryScreen
import com.example.myhealthapp.ui.screens.MeScreen
import com.example.myhealthapp.ui.screens.MicronutrientsScreen
import com.example.myhealthapp.ui.screens.NutritionScreen
import com.example.myhealthapp.ui.screens.TodayScreen
import com.example.myhealthapp.ui.theme.HealthBackground
import com.example.myhealthapp.ui.theme.HealthPrimary
import com.example.myhealthapp.ui.theme.HealthPrimaryContainer
import com.example.myhealthapp.ui.viewmodel.HealthViewModel
import kotlinx.coroutines.launch

object HealthRoutes {
    const val TODAY = "today"
    const val NUTRITION = "nutrition"
    const val ME = "me"
    const val AI_CHAT = "ai_nutrition_chat"
    const val MICRONUTRIENTS = "micronutrients_detail"
    const val CUSTOM_FOOD_LIBRARY = "custom_food_library"
}

private data class BottomTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val BottomTabs = listOf(
    BottomTabItem(
        route = HealthRoutes.TODAY,
        label = "今日概览",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    BottomTabItem(
        route = HealthRoutes.NUTRITION,
        label = "饮食记账",
        selectedIcon = Icons.Rounded.Restaurant,
        unselectedIcon = Icons.Outlined.Restaurant
    ),
    BottomTabItem(
        route = HealthRoutes.ME,
        label = "趋势与设置",
        selectedIcon = Icons.Rounded.Insights,
        unselectedIcon = Icons.Outlined.Insights
    )
)

@Composable
fun HealthAppNavHost(viewModel: HealthViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val todaySummary by viewModel.todaySummary.collectAsStateWithLifecycle()
    val todayMicronutrients by viewModel.todayMicronutrients.collectAsStateWithLifecycle()
    val selectedNutritionDate by viewModel.selectedNutritionDate.collectAsStateWithLifecycle()
    val nutritionDateSummary by viewModel.nutritionDateSummary.collectAsStateWithLifecycle()
    val nutritionDateFoods by viewModel.nutritionDateFoodEntries.collectAsStateWithLifecycle()
    val nutritionDateMicronutrients by viewModel.nutritionDateMicronutrients.collectAsStateWithLifecycle()
    val customFoods by viewModel.customFoods.collectAsStateWithLifecycle()
    val weeklyReports by viewModel.weeklyReports.collectAsStateWithLifecycle()
    val periodReviewState by viewModel.periodReviewState.collectAsStateWithLifecycle()
    val sevenDayTrends by viewModel.sevenDayTrends.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val garminSyncState by viewModel.garminSyncState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isAnalyzingMeal by viewModel.isAnalyzingMeal.collectAsStateWithLifecycle()
    val isScanningLabel by viewModel.isScanningLabel.collectAsStateWithLifecycle()
    val scannedLabelDraft by viewModel.scannedLabelDraft.collectAsStateWithLifecycle()
    val labelScanError by viewModel.labelScanError.collectAsStateWithLifecycle()
    val pendingImportPayload by viewModel.pendingImportPayload.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    // Global loading, error alert, & auto-prefilled Create Custom Food dialog after scanning a Nutrition Facts label
    if (isScanningLabel) {
        LabelScanningLoadingDialog(modelName = userSettings.geminiModelName)
    }

    labelScanError?.let { errorMsg ->
        LaunchedEffect(errorMsg) {
            Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
        }
        AlertDialog(
            onDismissRequest = viewModel::clearLabelScanError,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "营养成分表识图失败",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                SelectionContainer {
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::clearLabelScanError) {
                    Text("我知道了")
                }
            }
        )
    }

    scannedLabelDraft?.let { label ->
        val labelMicros = label.toMicronutrientTotals()

        FoodEntryEditDialog(
            title = "核对营养成分表建库",
            confirmLabel = "保存到食物库",
            gramsLabel = "每份基准",
            subtitleNote = "AI 已自动回填单位 (${label.servingUnit} / ${label.energyUnit}) 与营养数值，可微调后保存",
            initialName = label.productName,
            initialGrams = label.servingAmount,
            initialServingUnit = label.servingUnit,
            initialEnergyValue = label.energyValue,
            initialEnergyUnit = label.energyUnit,
            initialCarbs = label.carbs,
            initialProtein = label.protein,
            initialFat = label.fat,
            initialMicros = labelMicros,
            initialExpandMicros = labelMicros.hasAnyPositive(),
            showAlsoLogCheckbox = true,
            onDismiss = viewModel::clearScannedLabelDraft,
            onConfirm = { name, amount, unit, caloriesKcal, carbs, protein, fat, micros, alsoLog ->
                viewModel.createOrUpdateCustomFood(
                    editingId = 0L,
                    name = name,
                    servingAmount = amount,
                    servingUnit = unit,
                    calories = caloriesKcal,
                    carbs = carbs,
                    protein = protein,
                    fat = fat,
                    micros = micros,
                    alsoLogToday = alsoLog
                )
                viewModel.clearScannedLabelDraft()
            }
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in setOf(
        HealthRoutes.TODAY,
        HealthRoutes.NUTRITION,
        HealthRoutes.ME
    )

    fun switchTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = HealthBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    BottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { switchTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = HealthPrimary,
                                selectedTextColor = HealthPrimary,
                                indicatorColor = HealthPrimaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HealthRoutes.TODAY,
            modifier = if (showBottomBar) Modifier.padding(innerPadding) else Modifier.fillMaxSize()
        ) {
            composable(HealthRoutes.TODAY) {
                TodayScreen(
                    uiState = todaySummary,
                    micronutrients = todayMicronutrients,
                    onRefreshAdvice = viewModel::refreshDailyAdvice,
                    onSaveActivity = viewModel::saveTodayActivity,
                    onSimulateActivity = viewModel::simulateTodayActivity,
                    onSyncGarmin = { viewModel.syncFromGarmin(silent = false) },
                    onAutoSyncGarmin = viewModel::autoSyncGarminIfConfigured,
                    onNavigateToNutrition = { switchTab(HealthRoutes.NUTRITION) },
                    onNavigateToAiChat = {
                        viewModel.resetNutritionDateToToday()
                        navController.navigate(HealthRoutes.AI_CHAT)
                    },
                    onNavigateToSettings = { switchTab(HealthRoutes.ME) }
                )
            }

            composable(HealthRoutes.NUTRITION) {
                NutritionScreen(
                    selectedDateIso = selectedNutritionDate,
                    onPreviousDate = viewModel::selectPreviousNutritionDate,
                    onNextDate = viewModel::selectNextNutritionDate,
                    onSelectDate = viewModel::selectNutritionDate,
                    summary = nutritionDateSummary,
                    micronutrients = nutritionDateMicronutrients,
                    entries = nutritionDateFoods,
                    customFoodCount = customFoods.size,
                    onOpenAiChat = { navController.navigate(HealthRoutes.AI_CHAT) },
                    onOpenMicronutrients = { navController.navigate(HealthRoutes.MICRONUTRIENTS) },
                    onOpenCustomFoodLibrary = { navController.navigate(HealthRoutes.CUSTOM_FOOD_LIBRARY) },
                    onScanNutritionLabel = viewModel::scanNutritionLabelPhoto,
                    onAddManualFood = viewModel::addManualFoodEntry,
                    onCreateCustomFood = { name, amount, unit, caloriesKcal, carbs, protein, fat, micros, alsoLog ->
                        viewModel.createOrUpdateCustomFood(
                            editingId = 0L,
                            name = name,
                            servingAmount = amount,
                            servingUnit = unit,
                            calories = caloriesKcal,
                            carbs = carbs,
                            protein = protein,
                            fat = fat,
                            micros = micros,
                            alsoLogToday = alsoLog
                        )
                    },
                    onUpdateFood = viewModel::updateFoodEntry,
                    onDeleteFood = { deleted ->
                        viewModel.deleteFoodEntry(deleted)
                        coroutineScope.launch {
                            val result = snackbarHostState.showSnackbar(
                                message = "已删除「${deleted.name}」",
                                actionLabel = "撤销",
                                duration = SnackbarDuration.Short
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                viewModel.restoreFoodEntry(deleted)
                            }
                        }
                    }
                )
            }

            composable(HealthRoutes.ME) {
                MeScreen(
                    trends = sevenDayTrends,
                    settings = userSettings,
                    garminSyncState = garminSyncState,
                    periodReviewState = periodReviewState,
                    weeklyReports = weeklyReports,
                    customFoodCount = customFoods.size,
                    pendingImportPayload = pendingImportPayload,
                    onSelectPeriodQuickPreset = viewModel::selectPeriodQuickPreset,
                    onUpdatePeriodDateRange = viewModel::updatePeriodDateRange,
                    onSyncPeriodGarminRange = viewModel::refreshPeriodGarminPrecheck,
                    onAutoSyncPeriodGarminRange = viewModel::ensurePeriodGarminPrecheckSynced,
                    onGeneratePeriodReview = viewModel::generatePeriodAiReview,
                    onOpenWeeklyReport = viewModel::openWeeklyReportDetail,
                    onDeleteWeeklyReport = viewModel::deleteWeeklyReport,
                    onSwitchGarminRegion = viewModel::switchGarminRegion,
                    onSaveGarminConfig = viewModel::saveGarminConfig,
                    onTestGarminConnection = viewModel::testGarminConnection,
                    onSaveSettings = viewModel::saveUserSettings,
                    onExportDietCsv = viewModel::exportDietCsvToUri,
                    onExportBackup = viewModel::exportBackupToUri,
                    onImportBackupUri = viewModel::readAndValidateBackupUri,
                    onConfirmImport = viewModel::confirmImportBackup,
                    onCancelImport = viewModel::cancelPendingImport
                )
            }

            composable(HealthRoutes.AI_CHAT) {
                AiNutritionChatScreen(
                    messages = chatMessages,
                    isAnalyzing = isAnalyzingMeal,
                    hasApiKey = userSettings.geminiApiKey.isNotBlank(),
                    geminiModelName = userSettings.geminiModelName,
                    targetDateIso = selectedNutritionDate,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToSettings = {
                        navController.popBackStack()
                        switchTab(HealthRoutes.ME)
                    },
                    onSendMessage = viewModel::sendNutritionChatMessage,
                    onUpdateParsedFood = viewModel::updateParsedFoodItem,
                    onConfirmParsedFood = { msgId, itemId ->
                        viewModel.confirmParsedFoodItem(msgId, itemId)
                    },
                    onConfirmAllParsedFoods = viewModel::confirmAllParsedFoodItems
                )
            }

            composable(HealthRoutes.MICRONUTRIENTS) {
                MicronutrientsScreen(
                    summary = nutritionDateSummary,
                    micros = nutritionDateMicronutrients,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(HealthRoutes.CUSTOM_FOOD_LIBRARY) {
                CustomFoodLibraryScreen(
                    customFoods = customFoods,
                    onNavigateBack = { navController.popBackStack() },
                    onLogCustomFood = { food, amount ->
                        viewModel.logCustomFood(food, amount)
                    },
                    onScanNutritionLabel = viewModel::scanNutritionLabelPhoto,
                    onSaveCustomFood = viewModel::createOrUpdateCustomFood,
                    onDeleteCustomFood = viewModel::deleteCustomFood
                )
            }
        }
    }
}
