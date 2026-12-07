package com.example.myhealthapp.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myhealthapp.R
import com.example.myhealthapp.data.backup.BackupPayload
import com.example.myhealthapp.data.backup.BackupSerializer
import com.example.myhealthapp.data.local.CustomFoodEntity
import com.example.myhealthapp.data.local.DailyActivityEntity
import com.example.myhealthapp.data.local.FoodEntryEntity
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.data.local.UserProfileSettings
import com.example.myhealthapp.data.local.WeeklyReportEntity
import com.example.myhealthapp.data.remote.ChatTurnText
import com.example.myhealthapp.data.remote.GarminConnectionDiagnostics
import com.example.myhealthapp.data.remote.GarminServerRegion
import com.example.myhealthapp.data.remote.ImageEncoder
import com.example.myhealthapp.data.remote.ParsedFoodItem
import com.example.myhealthapp.data.remote.ParsedNutritionLabel
import com.example.myhealthapp.data.repository.DailyTrendPoint
import com.example.myhealthapp.data.repository.HealthRepository
import com.example.myhealthapp.data.repository.PeriodPrecheckStats
import com.example.myhealthapp.util.UiText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

data class GarminSyncUiState(
    val isSyncing: Boolean = false,
    val lastSyncedAt: Long? = null,
    val errorMessage: String? = null,
    val warningMessage: String? = null,
    val diagnostics: GarminConnectionDiagnostics? = null
)

data class PeriodReviewUiState(
    val startDateIso: String = LocalDate.now().minusDays(6).toString(),
    val endDateIso: String = LocalDate.now().toString(),
    val precheck: PeriodPrecheckStats = PeriodPrecheckStats(
        startDate = LocalDate.now().minusDays(6).toString(),
        endDate = LocalDate.now().toString(),
        totalDays = 7
    ),
    val isSyncingGarminRange: Boolean = false,
    val isGeneratingReport: Boolean = false,
    val generationError: String? = null,
    val activeViewingReport: WeeklyReportEntity? = null
)

data class TodaySummaryUiState(
    val dateDisplay: String = "",
    val consumedCalories: Int = 0,
    val targetCalories: Int = 1800,
    val consumedCarbs: Double = 0.0,
    val targetCarbs: Int = 180,
    val consumedProtein: Double = 0.0,
    val targetProtein: Int = 120,
    val consumedFat: Double = 0.0,
    val targetFat: Int = 60,
    val activeBurnKcal: Int = 0,
    val totalBurnKcal: Int = 0,
    val steps: Int = 0,
    val sleepHours: Double = 0.0,
    val sleepMinutes: Int = 0,
    val restingHeartRateBpm: Int? = null,
    val bodyBattery: Int? = null,
    val hrvMs: Int? = null,
    val hrvStatus: String? = null,
    val isFromGarmin: Boolean = false,
    val hasGarminKey: Boolean = false,
    val isSyncingGarmin: Boolean = false,
    val garminError: String? = null,
    val garminWarning: String? = null,
    val garminLastSyncedAt: Long? = null,
    val aiAdvice: String? = null,
    val aiAdviceUpdatedAt: Long? = null,
    val isRefreshingAdvice: Boolean = false,
    val adviceError: String? = null,
    val hasApiKey: Boolean = false,
    val geminiModelName: String = "gemini-3.8-flash-lite",
    val personalNote: String = ""
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String = "",
    val imageUri: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val parsedFoods: List<ParsedFoodItem> = emptyList(),
    val isError: Boolean = false,
    val isGreeting: Boolean = false,
    val isImageOnlyDefaultPrompt: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class HealthViewModel(
    private val repository: HealthRepository
) : ViewModel() {

    private val _selectedNutritionDate = MutableStateFlow(repository.todayDate())
    val selectedNutritionDate: StateFlow<String> = _selectedNutritionDate.asStateFlow()

    private val _periodRange = MutableStateFlow(
        LocalDate.now().minusDays(6).format(DateTimeFormatter.ISO_LOCAL_DATE) to
            LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    )
    private val _isSyncingGarminRange = MutableStateFlow(false)
    private val _isGeneratingPeriodReport = MutableStateFlow(false)
    private val _periodGenerationError = MutableStateFlow<String?>(null)
    private val _activeViewingReport = MutableStateFlow<WeeklyReportEntity?>(null)

    private val _isRefreshingAdvice = MutableStateFlow(false)
    private val _adviceError = MutableStateFlow<String?>(null)
    private val _isAnalyzingMeal = MutableStateFlow(false)
    val isAnalyzingMeal: StateFlow<Boolean> = _isAnalyzingMeal.asStateFlow()

    private val _isScanningLabel = MutableStateFlow(false)
    val isScanningLabel: StateFlow<Boolean> = _isScanningLabel.asStateFlow()

    private val _scannedLabelDraft = MutableStateFlow<ParsedNutritionLabel?>(null)
    val scannedLabelDraft: StateFlow<ParsedNutritionLabel?> = _scannedLabelDraft.asStateFlow()

    private val _labelScanError = MutableStateFlow<String?>(null)
    val labelScanError: StateFlow<String?> = _labelScanError.asStateFlow()

    private val _pendingImportPayload = MutableStateFlow<BackupPayload?>(null)
    val pendingImportPayload: StateFlow<BackupPayload?> = _pendingImportPayload.asStateFlow()

    private val _garminSyncState = MutableStateFlow(GarminSyncUiState())
    val garminSyncState: StateFlow<GarminSyncUiState> = _garminSyncState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<UiText>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<UiText> = _snackbarEvents.asSharedFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                isUser = false,
                isGreeting = true
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    val userSettings: StateFlow<UserProfileSettings> = repository.userSettingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserProfileSettings()
        )

    val todayFoodEntries: StateFlow<List<FoodEntryEntity>> = repository.observeTodayFoodEntries()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val nutritionDateFoodEntries: StateFlow<List<FoodEntryEntity>> = _selectedNutritionDate
        .flatMapLatest { dateIso -> repository.observeFoodEntriesByDate(dateIso) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val customFoods: StateFlow<List<CustomFoodEntity>> = repository.observeCustomFoods()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val weeklyReports: StateFlow<List<WeeklyReportEntity>> = repository.observeWeeklyReports()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val periodPrecheckFlow = _periodRange.flatMapLatest { (startIso, endIso) ->
        repository.observePeriodPrecheck(startIso, endIso)
    }

    val periodReviewState: StateFlow<PeriodReviewUiState> = combine(
        _periodRange,
        periodPrecheckFlow,
        _isSyncingGarminRange,
        _isGeneratingPeriodReport,
        combine(_periodGenerationError, _activeViewingReport) { err, active -> err to active }
    ) { (startIso, endIso), precheck, syncingGarmin, generating, (err, activeReport) ->
        PeriodReviewUiState(
            startDateIso = startIso,
            endDateIso = endIso,
            precheck = precheck,
            isSyncingGarminRange = syncingGarmin,
            isGeneratingReport = generating,
            generationError = err,
            activeViewingReport = activeReport
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PeriodReviewUiState()
    )

    val todayMicronutrients: StateFlow<MicronutrientTotals> = todayFoodEntries
        .map { entries -> aggregateMicronutrients(entries) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MicronutrientTotals()
        )

    val nutritionDateMicronutrients: StateFlow<MicronutrientTotals> = nutritionDateFoodEntries
        .map { entries -> aggregateMicronutrients(entries) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MicronutrientTotals()
        )

    val nutritionDateSummary: StateFlow<TodaySummaryUiState> = combine(
        nutritionDateFoodEntries,
        repository.userSettingsFlow,
        _selectedNutritionDate
    ) { foods, settings, dateIso ->
        TodaySummaryUiState(
            dateDisplay = dateIso,
            consumedCalories = foods.sumOf { it.calories },
            targetCalories = settings.targetCalories,
            consumedCarbs = foods.sumOf { it.carbs },
            targetCarbs = settings.targetCarbsGrams,
            consumedProtein = foods.sumOf { it.protein },
            targetProtein = settings.targetProteinGrams,
            consumedFat = foods.sumOf { it.fat },
            targetFat = settings.targetFatGrams,
            hasApiKey = settings.geminiApiKey.isNotBlank(),
            geminiModelName = settings.geminiModelName,
            personalNote = settings.personalNote
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodaySummaryUiState()
    )

    val sevenDayTrends: StateFlow<List<DailyTrendPoint>> = repository.observeSevenDayTrends()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val syncAndAdviceFlow = combine(
        _isRefreshingAdvice,
        _adviceError,
        _garminSyncState
    ) { adviceLoading, adviceError, garminState ->
        Triple(adviceLoading, adviceError, garminState)
    }

    val todaySummary: StateFlow<TodaySummaryUiState> = combine(
        repository.observeTodayFoodEntries(),
        repository.observeTodayActivity(),
        repository.observeTodayAdvice(),
        repository.userSettingsFlow,
        syncAndAdviceFlow
    ) { foods, activity, adviceEntity, settings, statusTriple ->
        val (adviceLoading, adviceError, garminState) = statusTriple
        val effectiveSleepMin = when {
            (activity?.sleepMinutes ?: 0) > 0 -> activity!!.sleepMinutes
            (activity?.sleepHours ?: 0.0) > 0.0 -> ((activity!!.sleepHours) * 60.0).toInt()
            else -> 0
        }

        TodaySummaryUiState(
            dateDisplay = repository.todayDate(),
            consumedCalories = foods.sumOf { it.calories },
            targetCalories = settings.targetCalories,
            consumedCarbs = foods.sumOf { it.carbs },
            targetCarbs = settings.targetCarbsGrams,
            consumedProtein = foods.sumOf { it.protein },
            targetProtein = settings.targetProteinGrams,
            consumedFat = foods.sumOf { it.fat },
            targetFat = settings.targetFatGrams,
            activeBurnKcal = activity?.activeBurnKcal ?: 0,
            totalBurnKcal = activity?.totalBurnKcal ?: 0,
            steps = activity?.steps ?: 0,
            sleepHours = activity?.sleepHours ?: 0.0,
            sleepMinutes = effectiveSleepMin,
            restingHeartRateBpm = activity?.restingHeartRateBpm,
            bodyBattery = activity?.bodyBattery,
            hrvMs = activity?.hrvMs,
            hrvStatus = activity?.hrvStatus,
            isFromGarmin = activity?.isFromGarmin ?: false,
            hasGarminKey = settings.garminApiKey.isNotBlank(),
            isSyncingGarmin = garminState.isSyncing,
            garminError = garminState.errorMessage,
            garminWarning = garminState.warningMessage,
            garminLastSyncedAt = garminState.lastSyncedAt,
            aiAdvice = adviceEntity?.advice,
            aiAdviceUpdatedAt = adviceEntity?.updatedAt,
            isRefreshingAdvice = adviceLoading,
            adviceError = adviceError,
            hasApiKey = settings.geminiApiKey.isNotBlank(),
            geminiModelName = settings.geminiModelName,
            personalNote = settings.personalNote
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodaySummaryUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialDataSeeded()
            val settings = repository.userSettingsFlow.first()
            if (settings.garminApiKey.isNotBlank()) {
                syncFromGarminInternal(silent = true)
            }
            maybeAutoGenerateDailyAdvice()
        }
    }

    // --- Garmin Personal Data API Actions ---

    fun switchGarminRegion(region: GarminServerRegion) {
        viewModelScope.launch {
            repository.switchGarminRegion(region)
            _garminSyncState.update {
                it.copy(errorMessage = null, warningMessage = null, diagnostics = null)
            }
            val regionNameRes = if (region == GarminServerRegion.CHINA) {
                R.string.garmin_region_china
            } else {
                R.string.garmin_region_global
            }
            _snackbarEvents.tryEmit(
                UiText.StringResource(
                    R.string.msg_garmin_switched,
                    listOf(UiText.StringResource(regionNameRes))
                )
            )
        }
    }

    fun saveGarminConfig(apiKey: String, region: GarminServerRegion) {
        viewModelScope.launch {
            repository.saveGarminConfig(apiKey, region)
            _garminSyncState.update { it.copy(errorMessage = null, warningMessage = null) }
            val regionNameRes = if (region == GarminServerRegion.CHINA) {
                R.string.garmin_region_china
            } else {
                R.string.garmin_region_global
            }
            if (apiKey.isNotBlank()) {
                _snackbarEvents.tryEmit(
                    UiText.StringResource(
                        R.string.msg_garmin_saved_syncing,
                        listOf(UiText.StringResource(regionNameRes))
                    )
                )
                syncFromGarminInternal(silent = false, forceRefreshToken = true)
            } else {
                _snackbarEvents.tryEmit(UiText.StringResource(R.string.msg_garmin_saved))
            }
        }
    }

    fun testGarminConnection(apiKey: String, region: GarminServerRegion) {
        viewModelScope.launch {
            repository.saveGarminConfig(apiKey, region)
            syncFromGarminInternal(silent = false, forceRefreshToken = true)
        }
    }

    fun syncFromGarmin(silent: Boolean = false) {
        viewModelScope.launch {
            syncFromGarminInternal(silent = silent, forceRefreshToken = false)
        }
    }

    fun autoSyncGarminIfConfigured() {
        viewModelScope.launch {
            val settings = repository.userSettingsFlow.first()
            if (settings.garminApiKey.isNotBlank() && !_garminSyncState.value.isSyncing) {
                syncFromGarminInternal(silent = true, forceRefreshToken = false)
            }
        }
    }

    private suspend fun syncFromGarminInternal(
        silent: Boolean,
        forceRefreshToken: Boolean = false
    ) {
        if (_garminSyncState.value.isSyncing) return
        _garminSyncState.update {
            it.copy(isSyncing = true, errorMessage = null, warningMessage = null)
        }

        val outcome = repository.syncTodayFromGarmin(forceRefreshToken = forceRefreshToken)
        val activity = outcome.activity
        if (activity != null) {
            _garminSyncState.update {
                it.copy(
                    isSyncing = false,
                    lastSyncedAt = activity.updatedAt,
                    errorMessage = null,
                    warningMessage = outcome.warningMessage,
                    diagnostics = outcome.diagnostics
                )
            }
            if (!silent) {
                val sleepStr = if (activity.sleepMinutes > 0) {
                    " · ${activity.sleepMinutes / 60}h${activity.sleepMinutes % 60}m"
                } else ""
                val rhrStr = activity.restingHeartRateBpm?.let { " · RHR ${it}bpm" } ?: ""
                _snackbarEvents.tryEmit(
                    UiText.StringResource(
                        R.string.msg_garmin_synced,
                        listOf(activity.steps, activity.activeBurnKcal, sleepStr, rhrStr)
                    )
                )
            }
        } else {
            val msg = outcome.errorMessage
            _garminSyncState.update {
                it.copy(
                    isSyncing = false,
                    errorMessage = msg,
                    warningMessage = null,
                    diagnostics = outcome.diagnostics
                )
            }
            if (!silent) {
                _snackbarEvents.tryEmit(
                    if (!msg.isNullOrBlank()) UiText.DynamicString(msg)
                    else UiText.StringResource(R.string.msg_garmin_failed)
                )
            }
        }
    }

    // --- AI Daily Coach ---

    private suspend fun maybeAutoGenerateDailyAdvice() {
        val cached = repository.getCachedTodayAdvice()
        val settings = repository.userSettingsFlow.first()
        if (cached == null && settings.geminiApiKey.isNotBlank()) {
            refreshDailyAdvice()
        }
    }

    fun refreshDailyAdvice() {
        if (_isRefreshingAdvice.value) return
        viewModelScope.launch {
            _isRefreshingAdvice.value = true
            _adviceError.value = null
            val settings = repository.userSettingsFlow.first()
            if (settings.garminApiKey.isNotBlank()) {
                syncFromGarminInternal(silent = true)
            }
            val result = repository.refreshDailyCoachAdvice()
            result.onFailure { throwable ->
                val message = throwable.message
                _adviceError.value = message
                _snackbarEvents.tryEmit(
                    if (!message.isNullOrBlank()) UiText.DynamicString(message)
                    else UiText.StringResource(R.string.msg_advice_failed)
                )
            }
            _isRefreshingAdvice.value = false
        }
    }

    // --- Activity Manual / Mock ---

    fun saveTodayActivity(
        activeBurnKcal: Int,
        steps: Int,
        sleepHours: Double,
        restingHeartRateBpm: Int?
    ) {
        viewModelScope.launch {
            repository.saveTodayActivity(activeBurnKcal, steps, sleepHours, restingHeartRateBpm)
            _snackbarEvents.tryEmit(UiText.StringResource(R.string.msg_activity_updated))
        }
    }

    fun simulateTodayActivity() {
        viewModelScope.launch {
            val updated: DailyActivityEntity = repository.simulateTodayActivity()
            val rhr = updated.restingHeartRateBpm?.let { " · RHR ${it}bpm" } ?: ""
            _snackbarEvents.tryEmit(
                UiText.StringResource(
                    R.string.msg_activity_simulated,
                    listOf(updated.activeBurnKcal, updated.steps, updated.sleepHours.toString(), rhr)
                )
            )
        }
    }

    // --- Nutrition Date Switcher Actions ---

    fun selectPreviousNutritionDate() {
        val current = runCatching { LocalDate.parse(_selectedNutritionDate.value) }
            .getOrElse { LocalDate.now() }
        _selectedNutritionDate.value = current.minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    fun selectNextNutritionDate() {
        val current = runCatching { LocalDate.parse(_selectedNutritionDate.value) }
            .getOrElse { LocalDate.now() }
        _selectedNutritionDate.value = current.plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
    }

    fun selectNutritionDate(dateIso: String) {
        val valid = runCatching { LocalDate.parse(dateIso).format(DateTimeFormatter.ISO_LOCAL_DATE) }
            .getOrElse { repository.todayDate() }
        _selectedNutritionDate.value = valid
    }

    fun resetNutritionDateToToday() {
        _selectedNutritionDate.value = repository.todayDate()
    }

    private fun resolveTimestampForDate(targetDateIso: String): Long {
        val todayIso = repository.todayDate()
        if (targetDateIso == todayIso) {
            return System.currentTimeMillis()
        }
        return runCatching {
            val date = LocalDate.parse(targetDateIso)
            val nowTime = LocalTime.now()
            date.atTime(nowTime).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.getOrElse { System.currentTimeMillis() }
    }

    private fun dateTargetUiText(dateIso: String): UiText {
        return if (dateIso == repository.todayDate()) {
            UiText.StringResource(R.string.nutrition_target_today)
        } else {
            UiText.StringResource(R.string.nutrition_target_date, listOf(dateIso))
        }
    }

    private fun aggregateMicronutrients(entries: List<FoodEntryEntity>): MicronutrientTotals {
        return MicronutrientTotals(
            fiberGrams = entries.sumOf { it.fiberGrams.toDouble() }.toFloat(),
            sugarGrams = entries.sumOf { it.sugarGrams.toDouble() }.toFloat(),
            saturatedFatG = entries.sumOf { it.saturatedFatG },
            transFatG = entries.sumOf { it.transFatG },
            monounsaturatedFatG = entries.sumOf { it.monounsaturatedFatG },
            polyunsaturatedFatG = entries.sumOf { it.polyunsaturatedFatG },
            omega3Mg = entries.sumOf { it.omega3Mg },
            cholesterolMg = entries.sumOf { it.cholesterolMg },
            sodiumMg = entries.sumOf { it.sodiumMg.toDouble() }.toFloat(),
            potassiumMg = entries.sumOf { it.potassiumMg.toDouble() }.toFloat(),
            calciumMg = entries.sumOf { it.calciumMg.toDouble() }.toFloat(),
            ironMg = entries.sumOf { it.ironMg.toDouble() }.toFloat(),
            magnesiumMg = entries.sumOf { it.magnesiumMg },
            zincMg = entries.sumOf { it.zincMg },
            phosphorusMg = entries.sumOf { it.phosphorusMg },
            seleniumMcg = entries.sumOf { it.seleniumMcg },
            vitaminAMcg = entries.sumOf { it.vitaminAMcg.toDouble() }.toFloat(),
            vitaminB1Mg = entries.sumOf { it.vitaminB1Mg },
            vitaminB2Mg = entries.sumOf { it.vitaminB2Mg },
            vitaminB6Mg = entries.sumOf { it.vitaminB6Mg },
            vitaminB12Mcg = entries.sumOf { it.vitaminB12Mcg },
            folateMcg = entries.sumOf { it.folateMcg },
            vitaminCMg = entries.sumOf { it.vitaminCMg.toDouble() }.toFloat(),
            vitaminDMcg = entries.sumOf { it.vitaminDMcg.toDouble() }.toFloat(),
            vitaminEMg = entries.sumOf { it.vitaminEMg },
            vitaminKMcg = entries.sumOf { it.vitaminKMcg }
        )
    }

    // --- Food Entry Actions ---

    fun addManualFoodEntry(
        name: String,
        grams: Double,
        servingUnit: String = "g",
        calories: Int,
        carbs: Double,
        protein: Double,
        fat: Double,
        micros: MicronutrientTotals = MicronutrientTotals()
    ) {
        viewModelScope.launch {
            val targetDate = _selectedNutritionDate.value
            val entry = FoodEntryEntity(
                date = targetDate,
                timestamp = resolveTimestampForDate(targetDate),
                name = name.trim().ifBlank { "手动录入食物" },
                grams = grams.coerceAtLeast(0.1),
                servingUnit = servingUnit.ifBlank { "g" },
                calories = calories.coerceAtLeast(0),
                carbs = carbs.coerceAtLeast(0.0),
                protein = protein.coerceAtLeast(0.0),
                fat = fat.coerceAtLeast(0.0),
                fiberGrams = micros.fiberGrams.coerceAtLeast(0f),
                sugarGrams = micros.sugarGrams.coerceAtLeast(0f),
                saturatedFatG = micros.saturatedFatG.coerceAtLeast(0.0),
                transFatG = micros.transFatG.coerceAtLeast(0.0),
                monounsaturatedFatG = micros.monounsaturatedFatG.coerceAtLeast(0.0),
                polyunsaturatedFatG = micros.polyunsaturatedFatG.coerceAtLeast(0.0),
                omega3Mg = micros.omega3Mg.coerceAtLeast(0.0),
                cholesterolMg = micros.cholesterolMg.coerceAtLeast(0.0),
                sodiumMg = micros.sodiumMg.coerceAtLeast(0f),
                potassiumMg = micros.potassiumMg.coerceAtLeast(0f),
                calciumMg = micros.calciumMg.coerceAtLeast(0f),
                ironMg = micros.ironMg.coerceAtLeast(0f),
                magnesiumMg = micros.magnesiumMg.coerceAtLeast(0.0),
                zincMg = micros.zincMg.coerceAtLeast(0.0),
                phosphorusMg = micros.phosphorusMg.coerceAtLeast(0.0),
                seleniumMcg = micros.seleniumMcg.coerceAtLeast(0.0),
                vitaminAMcg = micros.vitaminAMcg.coerceAtLeast(0f),
                vitaminB1Mg = micros.vitaminB1Mg.coerceAtLeast(0.0),
                vitaminB2Mg = micros.vitaminB2Mg.coerceAtLeast(0.0),
                vitaminB6Mg = micros.vitaminB6Mg.coerceAtLeast(0.0),
                vitaminB12Mcg = micros.vitaminB12Mcg.coerceAtLeast(0.0),
                folateMcg = micros.folateMcg.coerceAtLeast(0.0),
                vitaminCMg = micros.vitaminCMg.coerceAtLeast(0f),
                vitaminDMcg = micros.vitaminDMcg.coerceAtLeast(0f),
                vitaminEMg = micros.vitaminEMg.coerceAtLeast(0.0),
                vitaminKMcg = micros.vitaminKMcg.coerceAtLeast(0.0),
                source = "MANUAL"
            )
            repository.addFoodEntry(entry)
            _snackbarEvents.tryEmit(
                UiText.StringResource(
                    R.string.msg_manual_food_logged,
                    listOf(entry.name, dateTargetUiText(entry.date), entry.calories)
                )
            )
        }
    }

    fun updateFoodEntry(entry: FoodEntryEntity) {
        viewModelScope.launch {
            repository.updateFoodEntry(entry)
            _snackbarEvents.tryEmit(
                UiText.StringResource(R.string.msg_food_updated, listOf(entry.name))
            )
        }
    }

    fun deleteFoodEntry(entry: FoodEntryEntity) {
        viewModelScope.launch {
            repository.deleteFoodEntry(entry)
        }
    }

    fun restoreFoodEntry(entry: FoodEntryEntity) {
        viewModelScope.launch {
            repository.addFoodEntry(entry.copy(id = 0L))
        }
    }

    // --- Custom Food Library & Nutrition Facts Label Scan Actions ---

    fun scanNutritionLabelPhoto(context: Context, imageUri: Uri) {
        if (_isScanningLabel.value) return
        viewModelScope.launch {
            _isScanningLabel.value = true
            _labelScanError.value = null
            try {
                val base64Jpeg = ImageEncoder.encodeUriToBase64Jpeg(
                    context = context,
                    uri = imageUri,
                    maxEdgePx = 1024,
                    jpegQuality = 80
                )
                val result = repository.analyzeNutritionLabelWithAi(base64Jpeg)
                result.fold(
                    onSuccess = { parsed ->
                        _scannedLabelDraft.value = parsed
                    },
                    onFailure = { err ->
                        val msg = err.message
                        _labelScanError.value = msg
                        _snackbarEvents.tryEmit(
                            if (!msg.isNullOrBlank()) UiText.DynamicString(msg)
                            else UiText.StringResource(R.string.msg_label_scan_failed)
                        )
                    }
                )
            } catch (e: Exception) {
                val msg = e.message
                _labelScanError.value = msg
                _snackbarEvents.tryEmit(
                    if (!msg.isNullOrBlank()) UiText.DynamicString(msg)
                    else UiText.StringResource(R.string.msg_label_read_failed)
                )
            } finally {
                _isScanningLabel.value = false
            }
        }
    }

    fun clearScannedLabelDraft() {
        _scannedLabelDraft.value = null
    }

    fun clearLabelScanError() {
        _labelScanError.value = null
    }

    fun createOrUpdateCustomFood(
        editingId: Long = 0L,
        name: String,
        servingAmount: Double,
        servingUnit: String = "g",
        calories: Int,
        carbs: Double,
        protein: Double,
        fat: Double,
        micros: MicronutrientTotals,
        alsoLogToday: Boolean = false
    ) {
        viewModelScope.launch {
            val food = CustomFoodEntity(
                id = editingId,
                name = name.trim().ifBlank { "自定义食物" },
                servingGrams = servingAmount.coerceAtLeast(0.1),
                servingUnit = servingUnit.ifBlank { "g" },
                calories = calories.coerceAtLeast(0),
                carbs = carbs.coerceAtLeast(0.0),
                protein = protein.coerceAtLeast(0.0),
                fat = fat.coerceAtLeast(0.0),
                fiberGrams = micros.fiberGrams.coerceAtLeast(0f),
                sugarGrams = micros.sugarGrams.coerceAtLeast(0f),
                saturatedFatG = micros.saturatedFatG.coerceAtLeast(0.0),
                transFatG = micros.transFatG.coerceAtLeast(0.0),
                monounsaturatedFatG = micros.monounsaturatedFatG.coerceAtLeast(0.0),
                polyunsaturatedFatG = micros.polyunsaturatedFatG.coerceAtLeast(0.0),
                omega3Mg = micros.omega3Mg.coerceAtLeast(0.0),
                cholesterolMg = micros.cholesterolMg.coerceAtLeast(0.0),
                sodiumMg = micros.sodiumMg.coerceAtLeast(0f),
                potassiumMg = micros.potassiumMg.coerceAtLeast(0f),
                calciumMg = micros.calciumMg.coerceAtLeast(0f),
                ironMg = micros.ironMg.coerceAtLeast(0f),
                magnesiumMg = micros.magnesiumMg.coerceAtLeast(0.0),
                zincMg = micros.zincMg.coerceAtLeast(0.0),
                phosphorusMg = micros.phosphorusMg.coerceAtLeast(0.0),
                seleniumMcg = micros.seleniumMcg.coerceAtLeast(0.0),
                vitaminAMcg = micros.vitaminAMcg.coerceAtLeast(0f),
                vitaminB1Mg = micros.vitaminB1Mg.coerceAtLeast(0.0),
                vitaminB2Mg = micros.vitaminB2Mg.coerceAtLeast(0.0),
                vitaminB6Mg = micros.vitaminB6Mg.coerceAtLeast(0.0),
                vitaminB12Mcg = micros.vitaminB12Mcg.coerceAtLeast(0.0),
                folateMcg = micros.folateMcg.coerceAtLeast(0.0),
                vitaminCMg = micros.vitaminCMg.coerceAtLeast(0f),
                vitaminDMcg = micros.vitaminDMcg.coerceAtLeast(0f),
                vitaminEMg = micros.vitaminEMg.coerceAtLeast(0.0),
                vitaminKMcg = micros.vitaminKMcg.coerceAtLeast(0.0)
            )
            repository.saveCustomFood(food)
            if (alsoLogToday) {
                val targetDate = _selectedNutritionDate.value
                repository.logCustomFoodForDate(
                    food = food,
                    actualAmount = food.servingGrams,
                    targetDate = targetDate,
                    timestamp = resolveTimestampForDate(targetDate)
                )
                _snackbarEvents.tryEmit(
                    UiText.StringResource(
                        R.string.msg_custom_food_saved_logged,
                        listOf(food.name, dateTargetUiText(targetDate))
                    )
                )
            } else if (editingId != 0L) {
                _snackbarEvents.tryEmit(
                    UiText.StringResource(R.string.msg_custom_food_updated, listOf(food.name))
                )
            } else {
                _snackbarEvents.tryEmit(
                    UiText.StringResource(R.string.msg_custom_food_saved, listOf(food.name))
                )
            }
        }
    }

    fun deleteCustomFood(food: CustomFoodEntity) {
        viewModelScope.launch {
            repository.deleteCustomFood(food)
            _snackbarEvents.tryEmit(
                UiText.StringResource(R.string.msg_custom_food_deleted, listOf(food.name))
            )
        }
    }

    fun logCustomFood(food: CustomFoodEntity, actualGrams: Double) {
        viewModelScope.launch {
            val targetDate = _selectedNutritionDate.value
            val entry = repository.logCustomFoodForDate(
                food = food,
                actualAmount = actualGrams,
                targetDate = targetDate,
                timestamp = resolveTimestampForDate(targetDate)
            )
            _snackbarEvents.tryEmit(
                UiText.StringResource(
                    R.string.msg_custom_food_logged,
                    listOf(entry.name, dateTargetUiText(targetDate), entry.calories)
                )
            )
        }
    }

    // --- AI Nutrition Chat Actions ---

    fun sendNutritionChatMessage(
        context: Context,
        inputText: String,
        imageUri: Uri?
    ) {
        val trimmedText = inputText.trim()
        if (trimmedText.isEmpty() && imageUri == null) return
        if (_isAnalyzingMeal.value) return

        val isImgOnly = trimmedText.isEmpty() && imageUri != null
        val userBubbleText = if (trimmedText.isNotEmpty()) trimmedText else ""

        // Extract at most the last 2 completed text dialogue rounds BEFORE appending the new user message.
        // Never include historical image Base64 data — only text summaries are carried.
        val recentTextHistory = extractRecentTwoRoundsTextHistory(_chatMessages.value)

        val userMessage = ChatMessage(
            isUser = true,
            text = userBubbleText,
            imageUri = imageUri?.toString(),
            isImageOnlyDefaultPrompt = isImgOnly
        )
        _chatMessages.update { it + userMessage }

        viewModelScope.launch {
            _isAnalyzingMeal.value = true
            try {
                val base64Jpeg = if (imageUri != null) {
                    ImageEncoder.encodeUriToBase64Jpeg(context, imageUri)
                } else {
                    null
                }

                val result = repository.analyzeMealWithAi(
                    userText = trimmedText.ifBlank { null },
                    imageBase64Jpeg = base64Jpeg,
                    recentHistory = recentTextHistory
                )

                result.fold(
                    onSuccess = { analysis ->
                        val aiMessage = ChatMessage(
                            isUser = false,
                            text = analysis.comment,
                            parsedFoods = analysis.items
                        )
                        _chatMessages.update { it + aiMessage }
                    },
                    onFailure = { throwable ->
                        val errorText = throwable.message ?: "识别失败，请稍后重试"
                        _chatMessages.update {
                            it + ChatMessage(
                                isUser = false,
                                text = errorText,
                                isError = true
                            )
                        }
                    }
                )
            } catch (e: Exception) {
                _chatMessages.update {
                    it + ChatMessage(
                        isUser = false,
                        text = e.message ?: "处理图片或请求失败，请重试",
                        isError = true
                    )
                }
            } finally {
                _isAnalyzingMeal.value = false
            }
        }
    }

    fun updateParsedFoodItem(messageId: String, updatedItem: ParsedFoodItem) {
        _chatMessages.update { list ->
            list.map { msg ->
                if (msg.id == messageId) {
                    msg.copy(
                        parsedFoods = msg.parsedFoods.map { item ->
                            if (item.id == updatedItem.id) updatedItem else item
                        }
                    )
                } else {
                    msg
                }
            }
        }
    }

    fun confirmParsedFoodItem(messageId: String, itemId: String, imageUri: String? = null) {
        val message = _chatMessages.value.find { it.id == messageId } ?: return
        val item = message.parsedFoods.find { it.id == itemId } ?: return
        if (item.isConfirmed) return

        viewModelScope.launch {
            val targetDate = _selectedNutritionDate.value
            val cleanName = item.name.trim().ifBlank { "AI 识别食物" }
            repository.addFoodEntry(
                item.toFoodEntryEntity(
                    date = targetDate,
                    cleanName = cleanName,
                    imageUri = imageUri,
                    timestamp = resolveTimestampForDate(targetDate)
                )
            )
            if (item.saveToLibrary) {
                repository.saveCustomFood(item.toCustomFoodEntity(cleanName))
            }
            updateParsedFoodItem(messageId, item.copy(isConfirmed = true))
            val extra: Any = if (item.saveToLibrary) {
                UiText.StringResource(R.string.msg_ai_food_confirmed_lib_suffix)
            } else ""
            _snackbarEvents.tryEmit(
                UiText.StringResource(
                    R.string.msg_ai_food_confirmed,
                    listOf(cleanName, dateTargetUiText(targetDate), extra)
                )
            )
        }
    }

    fun confirmAllParsedFoodItems(messageId: String) {
        val message = _chatMessages.value.find { it.id == messageId } ?: return
        val pending = message.parsedFoods.filter { !it.isConfirmed }
        if (pending.isEmpty()) return

        viewModelScope.launch {
            val targetDate = _selectedNutritionDate.value
            val baseTime = resolveTimestampForDate(targetDate)
            var savedToLibCount = 0
            pending.forEachIndexed { index, item ->
                val cleanName = item.name.trim().ifBlank { "AI Food" }
                repository.addFoodEntry(
                    item.toFoodEntryEntity(
                        date = targetDate,
                        cleanName = cleanName,
                        imageUri = null,
                        timestamp = baseTime + index
                    )
                )
                if (item.saveToLibrary) {
                    savedToLibCount++
                    repository.saveCustomFood(item.toCustomFoodEntity(cleanName))
                }
            }
            _chatMessages.update { list ->
                list.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(parsedFoods = msg.parsedFoods.map { it.copy(isConfirmed = true) })
                    } else {
                        msg
                    }
                }
            }
            val libMsg: Any = if (savedToLibCount > 0) {
                UiText.StringResource(R.string.msg_ai_all_lib_suffix, listOf(savedToLibCount))
            } else ""
            _snackbarEvents.tryEmit(
                UiText.StringResource(
                    R.string.msg_ai_all_confirmed,
                    listOf(pending.size, dateTargetUiText(targetDate), libMsg)
                )
            )
        }
    }

    /**
     * Extracts at most the last 2 completed dialogue rounds (2 user + 2 model text-only turns),
     * skipping the initial static greeting and any error messages, and never carrying old image Base64.
     */
    private fun extractRecentTwoRoundsTextHistory(messages: List<ChatMessage>): List<ChatTurnText> {
        val validMessages = messages.filter { msg ->
            !msg.isError && !msg.isGreeting
        }
        val pairs = mutableListOf<Pair<ChatTurnText, ChatTurnText>>()
        var i = 0
        while (i < validMessages.size - 1) {
            val first = validMessages[i]
            val second = validMessages[i + 1]
            if (first.isUser && !second.isUser) {
                val modelSummaryText = if (second.parsedFoods.isNotEmpty()) {
                    val itemsSummary = second.parsedFoods.joinToString("；") { item ->
                        "${item.name}(${item.grams}g, ${item.calories}kcal, 碳水${item.carbs}g/蛋白${item.protein}g/脂肪${item.fat}g)"
                    }
                    "${second.text} [识别食物：$itemsSummary]"
                } else {
                    second.text
                }
                pairs.add(
                    ChatTurnText(role = "user", text = first.text) to
                        ChatTurnText(role = "model", text = modelSummaryText)
                )
                i += 2
            } else {
                i += 1
            }
        }
        return pairs.takeLast(2).flatMap { listOf(it.first, it.second) }
    }

    // --- Data Backup Export & Import Actions ---

    fun exportDietCsvToUri(context: Context, destinationUri: Uri) {
        viewModelScope.launch {
            runCatching {
                val (csvContent, rowCount) = repository.exportDietLogCsv()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                        out.write(csvContent.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: throw IllegalStateException("无法写入目标 CSV 文件")
                }
                rowCount
            }.fold(
                onSuccess = { rowCount ->
                    _snackbarEvents.tryEmit(
                        UiText.StringResource(R.string.msg_csv_exported, listOf(rowCount))
                    )
                },
                onFailure = { err ->
                    _snackbarEvents.tryEmit(
                        UiText.StringResource(
                            R.string.msg_csv_export_failed,
                            listOf(err.message ?: UiText.StringResource(R.string.msg_unknown_error))
                        )
                    )
                }
            )
        }
    }

    fun exportBackupToUri(context: Context, destinationUri: Uri) {
        viewModelScope.launch {
            runCatching {
                val (json, counts) = repository.exportBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: throw IllegalStateException("Unable to write backup file")
                }
                counts
            }.fold(
                onSuccess = { counts ->
                    _snackbarEvents.tryEmit(
                        UiText.StringResource(
                            R.string.msg_json_exported,
                            listOf(counts.customFoodCount, counts.foodLogCount)
                        )
                    )
                },
                onFailure = { err ->
                    _snackbarEvents.tryEmit(
                        UiText.StringResource(
                            R.string.msg_json_export_failed,
                            listOf(err.message ?: UiText.StringResource(R.string.msg_unknown_error))
                        )
                    )
                }
            )
        }
    }

    fun readAndValidateBackupUri(context: Context, sourceUri: Uri) {
        viewModelScope.launch {
            runCatching {
                val rawJson = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                        stream.readBytes().toString(Charsets.UTF_8)
                    } ?: throw IllegalStateException("Unable to read selected file")
                }
                BackupSerializer.parseAndValidateBackupJson(rawJson)
            }.fold(
                onSuccess = { payload ->
                    _pendingImportPayload.value = payload
                },
                onFailure = { err ->
                    _snackbarEvents.tryEmit(
                        UiText.StringResource(
                            R.string.msg_json_validate_failed,
                            listOf(err.message ?: UiText.StringResource(R.string.msg_unknown_error))
                        )
                    )
                }
            )
        }
    }

    fun confirmImportBackup(overwrite: Boolean) {
        val payload = _pendingImportPayload.value ?: return
        _pendingImportPayload.value = null
        viewModelScope.launch {
            runCatching {
                repository.importBackupPayload(payload = payload, overwrite = overwrite)
            }.fold(
                onSuccess = { counts ->
                    val resId = if (overwrite) {
                        R.string.msg_json_imported_overwrite
                    } else {
                        R.string.msg_json_imported_merge
                    }
                    _snackbarEvents.tryEmit(
                        UiText.StringResource(
                            resId,
                            listOf(counts.customFoodCount, counts.foodLogCount)
                        )
                    )
                },
                onFailure = { err ->
                    _snackbarEvents.tryEmit(
                        UiText.StringResource(
                            R.string.msg_json_import_failed,
                            listOf(err.message ?: UiText.StringResource(R.string.msg_unknown_error))
                        )
                    )
                }
            )
        }
    }

    fun cancelPendingImport() {
        _pendingImportPayload.value = null
    }

    // --- AI Period Health & Nutrition Review Actions ---

    fun selectPeriodQuickPreset(days: Int) {
        val safeDays = days.coerceAtLeast(1)
        val end = LocalDate.now()
        val start = end.minusDays((safeDays - 1).toLong())
        updatePeriodDateRange(
            newStartIso = start.format(DateTimeFormatter.ISO_LOCAL_DATE),
            newEndIso = end.format(DateTimeFormatter.ISO_LOCAL_DATE)
        )
    }

    fun updatePeriodDateRange(newStartIso: String, newEndIso: String) {
        val parsedStart = runCatching { LocalDate.parse(newStartIso) }.getOrElse { LocalDate.now().minusDays(6) }
        val parsedEnd = runCatching { LocalDate.parse(newEndIso) }.getOrElse { LocalDate.now() }
        val (orderedStart, orderedEnd) = if (parsedStart.isAfter(parsedEnd)) {
            parsedEnd to parsedStart
        } else {
            parsedStart to parsedEnd
        }
        val startStr = orderedStart.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val endStr = orderedEnd.format(DateTimeFormatter.ISO_LOCAL_DATE)
        _periodRange.value = startStr to endStr
        _periodGenerationError.value = null
        syncPeriodGarminIfConfigured(startStr, endStr)
    }

    fun refreshPeriodGarminPrecheck() {
        val (startStr, endStr) = _periodRange.value
        syncPeriodGarminIfConfigured(startStr, endStr, notifyOnFinish = true)
    }

    fun ensurePeriodGarminPrecheckSynced() {
        val (startStr, endStr) = _periodRange.value
        syncPeriodGarminIfConfigured(startStr, endStr, notifyOnFinish = false)
    }

    private fun syncPeriodGarminIfConfigured(
        startStr: String,
        endStr: String,
        notifyOnFinish: Boolean = false
    ) {
        if (_isSyncingGarminRange.value) return
        viewModelScope.launch {
            val settings = repository.userSettingsFlow.first()
            if (settings.garminApiKey.isBlank()) {
                if (notifyOnFinish) {
                    _snackbarEvents.tryEmit(UiText.StringResource(R.string.msg_period_no_garmin_key))
                }
                return@launch
            }
            _isSyncingGarminRange.value = true
            try {
                val syncedCount = repository.syncGarminRangeForPrecheck(startStr, endStr)
                if (notifyOnFinish) {
                    _snackbarEvents.tryEmit(
                        UiText.StringResource(R.string.msg_period_garmin_synced, listOf(syncedCount))
                    )
                }
            } finally {
                _isSyncingGarminRange.value = false
            }
        }
    }

    fun generatePeriodAiReview() {
        if (_isGeneratingPeriodReport.value) return
        val (startStr, endStr) = _periodRange.value
        viewModelScope.launch {
            _isGeneratingPeriodReport.value = true
            _periodGenerationError.value = null
            try {
                // Ensure Garmin range metrics are up-to-date before packaging if configured
                val settings = repository.userSettingsFlow.first()
                if (settings.garminApiKey.isNotBlank() && !_isSyncingGarminRange.value) {
                    _isSyncingGarminRange.value = true
                    runCatching { repository.syncGarminRangeForPrecheck(startStr, endStr) }
                    _isSyncingGarminRange.value = false
                }

                val result = repository.generateAndSavePeriodReport(startStr, endStr)
                result.fold(
                    onSuccess = { savedReport ->
                        _activeViewingReport.value = savedReport
                        _snackbarEvents.tryEmit(UiText.StringResource(R.string.msg_period_report_saved))
                    },
                    onFailure = { err ->
                        val msg = err.message
                        _periodGenerationError.value = msg
                        _snackbarEvents.tryEmit(
                            if (!msg.isNullOrBlank()) UiText.DynamicString(msg)
                            else UiText.StringResource(R.string.msg_period_report_failed)
                        )
                    }
                )
            } finally {
                _isGeneratingPeriodReport.value = false
            }
        }
    }

    fun openWeeklyReportDetail(report: WeeklyReportEntity?) {
        _activeViewingReport.value = report
    }

    fun deleteWeeklyReport(report: WeeklyReportEntity) {
        viewModelScope.launch {
            repository.deleteWeeklyReport(report)
            if (_activeViewingReport.value?.id == report.id) {
                _activeViewingReport.value = null
            }
            _snackbarEvents.tryEmit(
                UiText.StringResource(
                    R.string.msg_period_report_deleted,
                    listOf(report.startDate, report.endDate)
                )
            )
        }
    }

    private fun ParsedFoodItem.toFoodEntryEntity(
        date: String,
        cleanName: String,
        imageUri: String?,
        timestamp: Long = System.currentTimeMillis()
    ): FoodEntryEntity = FoodEntryEntity(
        date = date,
        timestamp = timestamp,
        name = cleanName,
        grams = grams.coerceAtLeast(0.1),
        servingUnit = "g",
        calories = calories.coerceAtLeast(0),
        carbs = carbs.coerceAtLeast(0.0),
        protein = protein.coerceAtLeast(0.0),
        fat = fat.coerceAtLeast(0.0),
        fiberGrams = fiberGrams.coerceAtLeast(0f),
        sugarGrams = sugarGrams.coerceAtLeast(0f),
        saturatedFatG = saturatedFatG.coerceAtLeast(0.0),
        transFatG = transFatG.coerceAtLeast(0.0),
        monounsaturatedFatG = monounsaturatedFatG.coerceAtLeast(0.0),
        polyunsaturatedFatG = polyunsaturatedFatG.coerceAtLeast(0.0),
        omega3Mg = omega3Mg.coerceAtLeast(0.0),
        cholesterolMg = cholesterolMg.coerceAtLeast(0.0),
        sodiumMg = sodiumMg.coerceAtLeast(0f),
        potassiumMg = potassiumMg.coerceAtLeast(0f),
        calciumMg = calciumMg.coerceAtLeast(0f),
        ironMg = ironMg.coerceAtLeast(0f),
        magnesiumMg = magnesiumMg.coerceAtLeast(0.0),
        zincMg = zincMg.coerceAtLeast(0.0),
        phosphorusMg = phosphorusMg.coerceAtLeast(0.0),
        seleniumMcg = seleniumMcg.coerceAtLeast(0.0),
        vitaminAMcg = vitaminAMcg.coerceAtLeast(0f),
        vitaminB1Mg = vitaminB1Mg.coerceAtLeast(0.0),
        vitaminB2Mg = vitaminB2Mg.coerceAtLeast(0.0),
        vitaminB6Mg = vitaminB6Mg.coerceAtLeast(0.0),
        vitaminB12Mcg = vitaminB12Mcg.coerceAtLeast(0.0),
        folateMcg = folateMcg.coerceAtLeast(0.0),
        vitaminCMg = vitaminCMg.coerceAtLeast(0f),
        vitaminDMcg = vitaminDMcg.coerceAtLeast(0f),
        vitaminEMg = vitaminEMg.coerceAtLeast(0.0),
        vitaminKMcg = vitaminKMcg.coerceAtLeast(0.0),
        source = "AI",
        imageUri = imageUri
    )

    private fun ParsedFoodItem.toCustomFoodEntity(cleanName: String): CustomFoodEntity =
        CustomFoodEntity(
            name = cleanName,
            servingGrams = grams.coerceAtLeast(0.1),
            servingUnit = "g",
            calories = calories.coerceAtLeast(0),
            carbs = carbs.coerceAtLeast(0.0),
            protein = protein.coerceAtLeast(0.0),
            fat = fat.coerceAtLeast(0.0),
            fiberGrams = fiberGrams.coerceAtLeast(0f),
            sugarGrams = sugarGrams.coerceAtLeast(0f),
            saturatedFatG = saturatedFatG.coerceAtLeast(0.0),
            transFatG = transFatG.coerceAtLeast(0.0),
            monounsaturatedFatG = monounsaturatedFatG.coerceAtLeast(0.0),
            polyunsaturatedFatG = polyunsaturatedFatG.coerceAtLeast(0.0),
            omega3Mg = omega3Mg.coerceAtLeast(0.0),
            cholesterolMg = cholesterolMg.coerceAtLeast(0.0),
            sodiumMg = sodiumMg.coerceAtLeast(0f),
            potassiumMg = potassiumMg.coerceAtLeast(0f),
            calciumMg = calciumMg.coerceAtLeast(0f),
            ironMg = ironMg.coerceAtLeast(0f),
            magnesiumMg = magnesiumMg.coerceAtLeast(0.0),
            zincMg = zincMg.coerceAtLeast(0.0),
            phosphorusMg = phosphorusMg.coerceAtLeast(0.0),
            seleniumMcg = seleniumMcg.coerceAtLeast(0.0),
            vitaminAMcg = vitaminAMcg.coerceAtLeast(0f),
            vitaminB1Mg = vitaminB1Mg.coerceAtLeast(0.0),
            vitaminB2Mg = vitaminB2Mg.coerceAtLeast(0.0),
            vitaminB6Mg = vitaminB6Mg.coerceAtLeast(0.0),
            vitaminB12Mcg = vitaminB12Mcg.coerceAtLeast(0.0),
            folateMcg = folateMcg.coerceAtLeast(0.0),
            vitaminCMg = vitaminCMg.coerceAtLeast(0f),
            vitaminDMcg = vitaminDMcg.coerceAtLeast(0f),
            vitaminEMg = vitaminEMg.coerceAtLeast(0.0),
            vitaminKMcg = vitaminKMcg.coerceAtLeast(0.0)
        )

    fun saveUserSettings(settings: UserProfileSettings) {
        viewModelScope.launch {
            val previousHadKey = userSettings.value.geminiApiKey.isNotBlank()
            repository.saveSettings(settings)
            _snackbarEvents.tryEmit(UiText.StringResource(R.string.msg_settings_saved))
            if (!previousHadKey && settings.geminiApiKey.isNotBlank() && repository.getCachedTodayAdvice() == null) {
                refreshDailyAdvice()
            }
        }
    }

    companion object {
        fun provideFactory(repository: HealthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HealthViewModel(repository) as T
                }
            }
    }
}
