package com.example.myhealthapp.ui.navigation

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
import com.example.myhealthapp.R
import com.example.myhealthapp.ui.components.FoodEntryEditDialog
import com.example.myhealthapp.ui.components.LabelScanningLoadingDialog
import com.example.myhealthapp.ui.screens.AiNutritionChatScreen
import com.example.myhealthapp.ui.screens.CustomFoodLibraryScreen
import com.example.myhealthapp.ui.screens.MeScreen
import com.example.myhealthapp.ui.screens.MicronutrientsScreen
import com.example.myhealthapp.ui.screens.NutritionScreen
import com.example.myhealthapp.ui.screens.TodayScreen
import com.example.myhealthapp.ui.viewmodel.HealthViewModel
import com.example.myhealthapp.util.UiText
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
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val BottomTabs = listOf(
    BottomTabItem(
        route = HealthRoutes.TODAY,
        labelRes = R.string.nav_today,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    BottomTabItem(
        route = HealthRoutes.NUTRITION,
        labelRes = R.string.nav_nutrition,
        selectedIcon = Icons.Rounded.Restaurant,
        unselectedIcon = Icons.Outlined.Restaurant
    ),
    BottomTabItem(
        route = HealthRoutes.ME,
        labelRes = R.string.nav_me,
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
        viewModel.snackbarEvents.collect { uiText ->
            val resolved = resolveUiText(context, uiText)
            snackbarHostState.showSnackbar(
                message = resolved,
                duration = SnackbarDuration.Short
            )
        }
    }

    // Global loading, error alert, & auto-prefilled Create Custom Food dialog after scanning a Nutrition Facts label
    if (isScanningLabel) {
        LabelScanningLoadingDialog(modelName = userSettings.activeAiModelDisplayName)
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
                    text = stringResource(R.string.label_scan_error_title),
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
                    Text(stringResource(R.string.action_ack))
                }
            }
        )
    }

    scannedLabelDraft?.let { label ->
        val labelMicros = label.toMicronutrientTotals()

        FoodEntryEditDialog(
            title = stringResource(R.string.label_verify_title),
            confirmLabel = stringResource(R.string.btn_save_to_library),
            gramsLabel = stringResource(R.string.label_serving_base),
            subtitleNote = stringResource(R.string.label_scan_autofill_note, label.servingUnit, label.energyUnit),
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
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    BottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val tabLabel = stringResource(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { switchTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tabLabel
                                )
                            },
                            label = {
                                Text(
                                    text = tabLabel,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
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
                        val deletedMsg = context.getString(R.string.food_deleted_msg, deleted.name)
                        val undoLabel = context.getString(R.string.action_undo)
                        coroutineScope.launch {
                            val result = snackbarHostState.showSnackbar(
                                message = deletedMsg,
                                actionLabel = undoLabel,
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
                    hasApiKey = userSettings.hasActiveAiConfig,
                    geminiModelName = userSettings.activeAiModelDisplayName,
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

private fun resolveUiText(context: android.content.Context, uiText: UiText): String {
    return when (uiText) {
        is UiText.DynamicString -> uiText.value
        is UiText.StringResource -> {
            val resolvedArgs = uiText.args.map { arg ->
                if (arg is UiText) resolveUiText(context, arg) else arg
            }
            if (resolvedArgs.isEmpty()) {
                context.getString(uiText.resId)
            } else {
                context.getString(uiText.resId, *resolvedArgs.toTypedArray())
            }
        }
    }
}
