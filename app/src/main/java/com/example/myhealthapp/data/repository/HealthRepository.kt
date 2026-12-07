package com.example.myhealthapp.data.repository

import com.example.myhealthapp.data.backup.BackupCounts
import com.example.myhealthapp.data.backup.BackupPayload
import com.example.myhealthapp.data.backup.BackupSerializer
import com.example.myhealthapp.data.backup.DietCsvExporter
import com.example.myhealthapp.data.local.CustomFoodDao
import com.example.myhealthapp.data.local.CustomFoodEntity
import com.example.myhealthapp.data.local.DailyActivityDao
import com.example.myhealthapp.data.local.DailyActivityEntity
import com.example.myhealthapp.data.local.DailyAdviceDao
import com.example.myhealthapp.data.local.DailyAdviceEntity
import com.example.myhealthapp.data.local.FoodEntryDao
import com.example.myhealthapp.data.local.FoodEntryEntity
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.data.local.UserPreferencesStore
import com.example.myhealthapp.data.local.UserProfileSettings
import com.example.myhealthapp.data.local.WeeklyReportDao
import com.example.myhealthapp.data.local.WeeklyReportEntity
import com.example.myhealthapp.data.remote.AiProviderProtocol
import com.example.myhealthapp.data.remote.ChatTurnText
import com.example.myhealthapp.data.remote.DailyCoachContext
import com.example.myhealthapp.data.remote.GarminApiClient
import com.example.myhealthapp.data.remote.GarminConnectionDiagnostics
import com.example.myhealthapp.data.remote.GarminServerRegion
import com.example.myhealthapp.data.remote.GarminTokenCache
import com.example.myhealthapp.data.remote.GeminiApiClient
import com.example.myhealthapp.data.remote.MealAnalysisResult
import com.example.myhealthapp.data.remote.OpenAiCompatibleApiClient
import com.example.myhealthapp.data.remote.ParsedNutritionLabel
import com.example.myhealthapp.data.remote.PeriodDailyActivityRecord
import com.example.myhealthapp.data.remote.PeriodDailyDietRecord
import com.example.myhealthapp.data.remote.PeriodReviewContext
import com.example.myhealthapp.util.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import kotlin.random.Random

data class DailyTrendPoint(
    val date: String,
    val shortLabel: String, // e.g., "11/24"
    val intakeKcal: Int,
    val activeBurnKcal: Int,
    val isToday: Boolean = false
)

data class GarminSyncOutcome(
    val activity: DailyActivityEntity?,
    val errorMessage: String? = null,
    val warningMessage: String? = null,
    val diagnostics: GarminConnectionDiagnostics
)

data class PeriodPrecheckStats(
    val startDate: String = "",
    val endDate: String = "",
    val totalDays: Int = 7,
    val validDietDays: Int = 0,
    val avgCalories: Int = 0,
    val avgProteinG: Double = 0.0,
    val avgCarbsG: Double = 0.0,
    val avgFatG: Double = 0.0,
    val validActivityDays: Int = 0,
    val garminActivityDays: Int = 0,
    val avgSteps: Int = 0,
    val avgActiveBurnKcal: Int = 0,
    val avgSleepMinutes: Int = 0,
    val avgRestingHrBpm: Int? = null
)

class HealthRepository(
    private val foodEntryDao: FoodEntryDao,
    private val customFoodDao: CustomFoodDao,
    private val dailyAdviceDao: DailyAdviceDao,
    private val dailyActivityDao: DailyActivityDao,
    private val weeklyReportDao: WeeklyReportDao,
    private val preferencesStore: UserPreferencesStore,
    private val geminiApiClient: GeminiApiClient,
    private val garminApiClient: GarminApiClient,
    private val openAiApiClient: OpenAiCompatibleApiClient = OpenAiCompatibleApiClient()
) {

    private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val shortFormatter = DateTimeFormatter.ofPattern("M/d")

    fun todayDate(): String = LocalDate.now().format(isoFormatter)

    val userSettingsFlow: Flow<UserProfileSettings> = preferencesStore.settingsFlow

    fun observeTodayFoodEntries(): Flow<List<FoodEntryEntity>> =
        foodEntryDao.observeEntriesByDate(todayDate())

    fun observeFoodEntriesByDate(dateIso: String): Flow<List<FoodEntryEntity>> =
        foodEntryDao.observeEntriesByDate(dateIso)

    fun observeCustomFoods(): Flow<List<CustomFoodEntity>> =
        customFoodDao.observeAll()

    fun observeTodayAdvice(): Flow<DailyAdviceEntity?> =
        dailyAdviceDao.observeAdviceByDate(todayDate())

    fun observeTodayActivity(): Flow<DailyActivityEntity?> =
        dailyActivityDao.observeActivityByDate(todayDate())

    fun observeWeeklyReports(): Flow<List<WeeklyReportEntity>> =
        weeklyReportDao.observeAllReports()

    fun observePeriodPrecheck(
        startDateIso: String,
        endDateIso: String
    ): Flow<PeriodPrecheckStats> {
        val totalDays = runCatching {
            val s = LocalDate.parse(startDateIso)
            val e = LocalDate.parse(endDateIso)
            (ChronoUnit.DAYS.between(s, e).toInt() + 1).coerceAtLeast(1)
        }.getOrElse { 1 }

        return combine(
            foodEntryDao.observeEntriesInRange(startDateIso, endDateIso),
            dailyActivityDao.observeActivitiesInRange(startDateIso, endDateIso)
        ) { foods, activities ->
            computePeriodPrecheck(startDateIso, endDateIso, totalDays, foods, activities)
        }
    }

    fun observeSevenDayTrends(): Flow<List<DailyTrendPoint>> {
        val today = LocalDate.now()
        val dates = (6 downTo 0).map { offset -> today.minusDays(offset.toLong()) }
        val startDate = dates.first().format(isoFormatter)
        val endDate = dates.last().format(isoFormatter)

        return combine(
            foodEntryDao.observeDailyCaloriesInRange(startDate, endDate),
            dailyActivityDao.observeActivitiesInRange(startDate, endDate)
        ) { foodSums, activities ->
            val foodMap = foodSums.associateBy({ it.date }, { it.totalCalories })
            val activityMap = activities.associateBy({ it.date }, { it.activeBurnKcal })

            dates.map { localDate ->
                val iso = localDate.format(isoFormatter)
                DailyTrendPoint(
                    date = iso,
                    shortLabel = localDate.format(shortFormatter),
                    intakeKcal = foodMap[iso] ?: 0,
                    activeBurnKcal = activityMap[iso] ?: 0,
                    isToday = localDate == today
                )
            }
        }
    }

    suspend fun ensureInitialDataSeeded() {
        val today = LocalDate.now()
        val todayIso = today.format(isoFormatter)
        val now = System.currentTimeMillis()

        val hasAnyActivity = dailyActivityDao.countAll() > 0
        val hasAnyFood = foodEntryDao.countAll() > 0

        if (!hasAnyActivity && !hasAnyFood) {
            val samplePastBurn = listOf(420, 310, 540, 380, 490, 360)
            val samplePastSteps = listOf(8420, 6150, 10680, 7340, 9520, 6890)
            val samplePastSleep = listOf(7.2, 6.8, 7.6, 7.1, 7.8, 7.4)
            val samplePastRhr = listOf(56, 58, 55, 57, 54, 56)
            val samplePastIntake = listOf(1680, 1890, 1740, 1620, 1950, 1710)

            val pastActivities = mutableListOf<DailyActivityEntity>()
            val pastMeals = mutableListOf<FoodEntryEntity>()

            for (i in 0 until 6) {
                val dayOffset = (6 - i).toLong()
                val dateIso = today.minusDays(dayOffset).format(isoFormatter)
                val dayTimestamp = now - dayOffset * 24L * 3600L * 1000L

                pastActivities.add(
                    DailyActivityEntity(
                        date = dateIso,
                        activeBurnKcal = samplePastBurn[i],
                        totalBurnKcal = samplePastBurn[i] + 1580,
                        steps = samplePastSteps[i],
                        sleepHours = samplePastSleep[i],
                        sleepMinutes = (samplePastSleep[i] * 60.0).roundToInt(),
                        restingHeartRateBpm = samplePastRhr[i],
                        isFromGarmin = false,
                        updatedAt = dayTimestamp
                    )
                )

                val totalIntake = samplePastIntake[i]
                pastMeals.add(
                    FoodEntryEntity(
                        date = dateIso,
                        timestamp = dayTimestamp,
                        name = "历史日饮食汇总",
                        grams = 850.0,
                        calories = totalIntake,
                        carbs = (totalIntake * 0.45 / 4.0),
                        protein = (totalIntake * 0.30 / 4.0),
                        fat = (totalIntake * 0.25 / 9.0),
                        source = "MANUAL"
                    )
                )
            }

            dailyActivityDao.insertAllIfAbsent(pastActivities)
            foodEntryDao.insertAll(pastMeals)
        }

        if (dailyActivityDao.getActivityByDate(todayIso) == null) {
            dailyActivityDao.upsert(
                DailyActivityEntity(
                    date = todayIso,
                    activeBurnKcal = 365,
                    totalBurnKcal = 1920,
                    steps = 6480,
                    sleepHours = 7.4,
                    sleepMinutes = 444,
                    restingHeartRateBpm = 56,
                    isFromGarmin = false,
                    updatedAt = now
                )
            )
        }

        if (customFoodDao.countAll() == 0) {
            customFoodDao.insertAll(
                listOf(
                    CustomFoodEntity(
                        name = "香煎鸡胸肉",
                        servingGrams = 150.0,
                        calories = 248,
                        carbs = 0.0,
                        protein = 46.5,
                        fat = 5.4,
                        fiberGrams = 0f,
                        sugarGrams = 0f,
                        sodiumMg = 115f,
                        potassiumMg = 384f,
                        calciumMg = 22f,
                        ironMg = 1.5f,
                        vitaminAMcg = 9f,
                        vitaminCMg = 0f,
                        vitaminDMcg = 0.2f,
                        createdAt = now - 3000
                    ),
                    CustomFoodEntity(
                        name = "水煮鸡蛋（1个）",
                        servingGrams = 50.0,
                        calories = 78,
                        carbs = 0.6,
                        protein = 6.3,
                        fat = 5.3,
                        fiberGrams = 0f,
                        sugarGrams = 0.6f,
                        sodiumMg = 62f,
                        potassiumMg = 63f,
                        calciumMg = 25f,
                        ironMg = 0.6f,
                        vitaminAMcg = 75f,
                        vitaminCMg = 0f,
                        vitaminDMcg = 1.1f,
                        createdAt = now - 2000
                    ),
                    CustomFoodEntity(
                        name = "无糖希腊酸奶",
                        servingGrams = 150.0,
                        servingUnit = "g",
                        calories = 96,
                        carbs = 5.4,
                        protein = 15.0,
                        fat = 0.6,
                        fiberGrams = 0f,
                        sugarGrams = 4.8f,
                        sodiumMg = 54f,
                        potassiumMg = 212f,
                        calciumMg = 165f,
                        ironMg = 0.1f,
                        vitaminAMcg = 6f,
                        vitaminCMg = 0f,
                        vitaminDMcg = 0.1f,
                        createdAt = now - 2000
                    ),
                    CustomFoodEntity(
                        name = "低脂纯牛奶",
                        servingGrams = 250.0,
                        servingUnit = "ml",
                        calories = 115,
                        carbs = 12.0,
                        protein = 8.5,
                        fat = 3.5,
                        fiberGrams = 0f,
                        sugarGrams = 12.0f,
                        sodiumMg = 110f,
                        potassiumMg = 365f,
                        calciumMg = 290f,
                        ironMg = 0.1f,
                        vitaminAMcg = 60f,
                        vitaminCMg = 0f,
                        vitaminDMcg = 2.5f,
                        createdAt = now - 1000
                    )
                )
            )
        }
    }

    // --- Garmin Personal Data API ---

    private val garminTokenCache = object : GarminTokenCache {
        override suspend fun getValidToken(apiKey: String, baseUrl: String): Pair<String, Long>? {
            val cached = preferencesStore.getCachedGarminToken(apiKey, baseUrl) ?: return null
            return if (cached.isValid()) cached.accessToken to cached.expiresAtMillis else null
        }

        override suspend fun saveToken(
            apiKey: String,
            baseUrl: String,
            accessToken: String,
            expiresAtMillis: Long
        ) {
            preferencesStore.saveCachedGarminToken(apiKey, baseUrl, accessToken, expiresAtMillis)
        }

        override suspend fun clearToken() {
            preferencesStore.clearCachedGarminToken()
        }
    }

    suspend fun saveGarminConfig(apiKey: String, region: GarminServerRegion) {
        preferencesStore.saveGarminConfig(apiKey, region)
    }

    suspend fun switchGarminRegion(region: GarminServerRegion) {
        preferencesStore.switchGarminRegion(region)
    }

    suspend fun syncTodayFromGarmin(forceRefreshToken: Boolean = false): GarminSyncOutcome {
        val settings = preferencesStore.getSettings()
        val existing = dailyActivityDao.getActivityByDate(todayDate())

        val execution = garminApiClient.fetchTodayPersonalApiHealth(
            rawApiKey = settings.garminApiKey,
            region = settings.garminRegion,
            tokenCache = garminTokenCache,
            forceRefreshToken = forceRefreshToken
        )

        val snapshot = execution.snapshot
        if (snapshot == null) {
            return GarminSyncOutcome(
                activity = null,
                errorMessage = execution.errorMessage ?: "Garmin 请求失败",
                warningMessage = null,
                diagnostics = execution.diagnostics
            )
        }

        val entity = DailyActivityEntity(
            date = todayDate(),
            activeBurnKcal = if (snapshot.summarySynced) snapshot.activeBurnKcal else (existing?.activeBurnKcal ?: 0),
            totalBurnKcal = if (snapshot.summarySynced) snapshot.totalBurnKcal else (existing?.totalBurnKcal ?: 0),
            steps = if (snapshot.summarySynced) snapshot.steps else (existing?.steps ?: 0),
            sleepHours = if (snapshot.sleepSynced && snapshot.sleepMinutes > 0) snapshot.sleepHours else (existing?.sleepHours ?: 0.0),
            sleepMinutes = if (snapshot.sleepSynced && snapshot.sleepMinutes > 0) snapshot.sleepMinutes else (existing?.sleepMinutes ?: 0),
            restingHeartRateBpm = snapshot.restingHeartRateBpm ?: existing?.restingHeartRateBpm,
            bodyBattery = snapshot.bodyBattery ?: existing?.bodyBattery,
            hrvMs = snapshot.hrvMs ?: existing?.hrvMs,
            hrvStatus = snapshot.hrvStatus ?: existing?.hrvStatus,
            isFromGarmin = true,
            updatedAt = System.currentTimeMillis()
        )
        dailyActivityDao.upsert(entity)

        return GarminSyncOutcome(
            activity = entity,
            errorMessage = null,
            warningMessage = snapshot.warningMessage,
            diagnostics = execution.diagnostics
        )
    }

    // --- User Settings ---

    suspend fun saveSettings(settings: UserProfileSettings) {
        preferencesStore.saveSettings(settings)
    }

    // --- Food Entries ---

    suspend fun addFoodEntry(entry: FoodEntryEntity): Long = foodEntryDao.insert(entry)

    suspend fun updateFoodEntry(entry: FoodEntryEntity) = foodEntryDao.update(entry)

    suspend fun deleteFoodEntry(entry: FoodEntryEntity) = foodEntryDao.delete(entry)

    // --- Custom Food Library ---

    suspend fun saveCustomFood(food: CustomFoodEntity): Long {
        return if (food.id != 0L) {
            customFoodDao.update(food)
            food.id
        } else {
            val existing = customFoodDao.findByName(food.name.trim())
            if (existing != null) {
                customFoodDao.update(food.copy(id = existing.id, createdAt = System.currentTimeMillis()))
                existing.id
            } else {
                customFoodDao.insert(food)
            }
        }
    }

    suspend fun deleteCustomFood(food: CustomFoodEntity) = customFoodDao.delete(food)

    suspend fun logCustomFoodForDate(
        food: CustomFoodEntity,
        actualAmount: Double,
        targetDate: String = todayDate(),
        timestamp: Long = System.currentTimeMillis()
    ): FoodEntryEntity {
        val baseAmount = food.servingGrams.coerceAtLeast(0.1)
        val ratio = (actualAmount.coerceAtLeast(0.1) / baseAmount)
        val entry = FoodEntryEntity(
            date = targetDate,
            timestamp = timestamp,
            name = food.name,
            grams = roundOneDecimal(actualAmount.coerceAtLeast(0.1)),
            servingUnit = food.servingUnit.ifBlank { "g" },
            calories = (food.calories * ratio).roundToInt().coerceAtLeast(0),
            carbs = roundOneDecimal(food.carbs * ratio),
            protein = roundOneDecimal(food.protein * ratio),
            fat = roundOneDecimal(food.fat * ratio),
            fiberGrams = scaleFloat(food.fiberGrams, ratio),
            sugarGrams = scaleFloat(food.sugarGrams, ratio),
            saturatedFatG = scaleDouble(food.saturatedFatG, ratio),
            transFatG = scaleDouble(food.transFatG, ratio),
            monounsaturatedFatG = scaleDouble(food.monounsaturatedFatG, ratio),
            polyunsaturatedFatG = scaleDouble(food.polyunsaturatedFatG, ratio),
            omega3Mg = scaleDouble(food.omega3Mg, ratio),
            cholesterolMg = scaleDouble(food.cholesterolMg, ratio),
            sodiumMg = scaleFloat(food.sodiumMg, ratio),
            potassiumMg = scaleFloat(food.potassiumMg, ratio),
            calciumMg = scaleFloat(food.calciumMg, ratio),
            ironMg = scaleFloat(food.ironMg, ratio),
            magnesiumMg = scaleDouble(food.magnesiumMg, ratio),
            zincMg = scaleDouble(food.zincMg, ratio),
            phosphorusMg = scaleDouble(food.phosphorusMg, ratio),
            seleniumMcg = scaleDouble(food.seleniumMcg, ratio),
            vitaminAMcg = scaleFloat(food.vitaminAMcg, ratio),
            vitaminB1Mg = scaleDouble(food.vitaminB1Mg, ratio),
            vitaminB2Mg = scaleDouble(food.vitaminB2Mg, ratio),
            vitaminB6Mg = scaleDouble(food.vitaminB6Mg, ratio),
            vitaminB12Mcg = scaleDouble(food.vitaminB12Mcg, ratio),
            folateMcg = scaleDouble(food.folateMcg, ratio),
            vitaminCMg = scaleFloat(food.vitaminCMg, ratio),
            vitaminDMcg = scaleFloat(food.vitaminDMcg, ratio),
            vitaminEMg = scaleDouble(food.vitaminEMg, ratio),
            vitaminKMcg = scaleDouble(food.vitaminKMcg, ratio),
            source = "LIBRARY"
        )
        foodEntryDao.insert(entry)
        return entry
    }

    // --- Backup Export & Import ---

    suspend fun exportDietLogCsv(): Pair<String, Int> {
        val foodLogs = foodEntryDao.getAllEntries()
        val csv = DietCsvExporter.exportToCsv(foodLogs)
        return csv to foodLogs.size
    }

    suspend fun exportBackupJson(): Pair<String, BackupCounts> {
        val customFoods = customFoodDao.getAll()
        val foodLogs = foodEntryDao.getAllEntries()
        val json = BackupSerializer.exportToJson(
            customFoods = customFoods,
            foodLogs = foodLogs
        )
        return json to BackupCounts(
            customFoodCount = customFoods.size,
            foodLogCount = foodLogs.size
        )
    }

    suspend fun importBackupPayload(
        payload: BackupPayload,
        overwrite: Boolean
    ): BackupCounts {
        if (overwrite) {
            customFoodDao.deleteAll()
            foodEntryDao.deleteAll()
            val foodsToInsert = payload.customFoods.map { it.copy(id = 0L) }
            val logsToInsert = payload.foodLogs.map { it.copy(id = 0L) }
            if (foodsToInsert.isNotEmpty()) {
                customFoodDao.insertAll(foodsToInsert)
            }
            if (logsToInsert.isNotEmpty()) {
                foodEntryDao.insertAll(logsToInsert)
            }
            return BackupCounts(
                customFoodCount = foodsToInsert.size,
                foodLogCount = logsToInsert.size
            )
        } else {
            // Merge mode: retain existing data, upsert custom foods by name, append non-duplicate logs
            var mergedCustomCount = 0
            for (food in payload.customFoods) {
                saveCustomFood(food.copy(id = 0L))
                mergedCustomCount++
            }

            val existingLogs = foodEntryDao.getAllEntries()
            val existingKeys = existingLogs.mapTo(HashSet()) {
                "${it.date}|${it.timestamp}|${it.name.lowercase()}|${it.calories}"
            }
            val newLogs = payload.foodLogs.filter { log ->
                val key = "${log.date}|${log.timestamp}|${log.name.lowercase()}|${log.calories}"
                existingKeys.add(key)
            }.map { it.copy(id = 0L) }

            if (newLogs.isNotEmpty()) {
                foodEntryDao.insertAll(newLogs)
            }
            return BackupCounts(
                customFoodCount = mergedCustomCount,
                foodLogCount = newLogs.size
            )
        }
    }

    // --- Activity Manual / Mock ---

    suspend fun saveTodayActivity(
        activeBurnKcal: Int,
        steps: Int,
        sleepHours: Double,
        restingHeartRateBpm: Int?
    ) {
        val existing = dailyActivityDao.getActivityByDate(todayDate())
        val safeSleep = sleepHours.coerceIn(0.0, 24.0)
        dailyActivityDao.upsert(
            DailyActivityEntity(
                date = todayDate(),
                activeBurnKcal = activeBurnKcal.coerceAtLeast(0),
                totalBurnKcal = existing?.totalBurnKcal ?: (activeBurnKcal.coerceAtLeast(0) + 1550),
                steps = steps.coerceAtLeast(0),
                sleepHours = safeSleep,
                sleepMinutes = (safeSleep * 60.0).roundToInt(),
                restingHeartRateBpm = restingHeartRateBpm?.coerceIn(30, 150),
                bodyBattery = existing?.bodyBattery,
                hrvMs = existing?.hrvMs,
                hrvStatus = existing?.hrvStatus,
                isFromGarmin = false,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun simulateTodayActivity(): DailyActivityEntity {
        val burn = Random.nextInt(260, 620)
        val steps = Random.nextInt(4800, 11800)
        val sleepMin = Random.nextInt(350, 515)
        val sleepHrs = ((sleepMin / 60.0) * 10.0).roundToInt() / 10.0
        val rhr = Random.nextInt(50, 66)
        val entity = DailyActivityEntity(
            date = todayDate(),
            activeBurnKcal = burn,
            totalBurnKcal = burn + 1580,
            steps = steps,
            sleepHours = sleepHrs,
            sleepMinutes = sleepMin,
            restingHeartRateBpm = rhr,
            isFromGarmin = false,
            updatedAt = System.currentTimeMillis()
        )
        dailyActivityDao.upsert(entity)
        return entity
    }

    // --- AI Coach & Meal Analysis ---

    suspend fun getCachedTodayAdvice(): DailyAdviceEntity? =
        dailyAdviceDao.getAdviceByDate(todayDate())

    suspend fun refreshDailyCoachAdvice(): Result<DailyAdviceEntity> {
        val settings = preferencesStore.getSettings()
        val date = todayDate()
        val foods = foodEntryDao.getEntriesByDate(date)
        val activity = dailyActivityDao.getActivityByDate(date)
            ?: DailyActivityEntity(
                date = date,
                activeBurnKcal = 0,
                totalBurnKcal = 0,
                steps = 0,
                sleepHours = 0.0,
                sleepMinutes = 0,
                restingHeartRateBpm = null,
                isFromGarmin = false,
                updatedAt = System.currentTimeMillis()
            )

        val context = DailyCoachContext(
            date = date,
            consumedCalories = foods.sumOf { it.calories },
            targetCalories = settings.targetCalories,
            consumedCarbs = foods.sumOf { it.carbs },
            targetCarbs = settings.targetCarbsGrams,
            consumedProtein = foods.sumOf { it.protein },
            targetProtein = settings.targetProteinGrams,
            consumedFat = foods.sumOf { it.fat },
            targetFat = settings.targetFatGrams,
            activeBurnKcal = activity.activeBurnKcal,
            totalBurnKcal = activity.totalBurnKcal,
            steps = activity.steps,
            sleepHours = activity.sleepHours,
            sleepMinutes = activity.sleepMinutes,
            restingHeartRateBpm = activity.restingHeartRateBpm,
            bodyBattery = activity.bodyBattery,
            hrvMs = activity.hrvMs,
            hrvStatus = activity.hrvStatus,
            isFromGarmin = activity.isFromGarmin,
            personalNote = settings.personalNote,
            mealNamesSummary = foods.map { "${it.name}(${it.calories}kcal)" }
        )

        val outputLanguage = AppLanguage.resolveEffectiveLanguage()
        val adviceResult = when (settings.aiProviderProtocol) {
            AiProviderProtocol.GEMINI_NATIVE -> geminiApiClient.generateDailyCoachAdvice(
                apiKey = settings.geminiApiKey,
                context = context,
                modelName = settings.geminiModelName,
                outputLanguage = outputLanguage
            )
            AiProviderProtocol.OPENAI_COMPATIBLE -> openAiApiClient.generateDailyCoachAdvice(
                baseUrl = settings.openAiBaseUrl,
                apiKey = settings.openAiApiKey,
                modelName = settings.openAiModelName,
                context = context,
                outputLanguage = outputLanguage
            )
        }
        return adviceResult
            .map { adviceText ->
                val entity = DailyAdviceEntity(
                    date = date,
                    advice = adviceText,
                    updatedAt = System.currentTimeMillis()
                )
                dailyAdviceDao.upsert(entity)
                entity
            }
    }

    suspend fun analyzeMealWithAi(
        userText: String?,
        imageBase64Jpeg: String?,
        recentHistory: List<ChatTurnText> = emptyList()
    ): Result<MealAnalysisResult> {
        val settings = preferencesStore.getSettings()
        val outputLanguage = AppLanguage.resolveEffectiveLanguage()
        return when (settings.aiProviderProtocol) {
            AiProviderProtocol.GEMINI_NATIVE -> geminiApiClient.analyzeMeal(
                apiKey = settings.geminiApiKey,
                userText = userText,
                imageBase64Jpeg = imageBase64Jpeg,
                recentHistory = recentHistory,
                modelName = settings.geminiModelName,
                outputLanguage = outputLanguage
            )
            AiProviderProtocol.OPENAI_COMPATIBLE -> openAiApiClient.analyzeMeal(
                baseUrl = settings.openAiBaseUrl,
                apiKey = settings.openAiApiKey,
                modelName = settings.openAiModelName,
                userText = userText,
                imageBase64Jpeg = imageBase64Jpeg,
                recentHistory = recentHistory,
                outputLanguage = outputLanguage
            )
        }
    }

    suspend fun analyzeNutritionLabelWithAi(
        imageBase64Jpeg: String
    ): Result<ParsedNutritionLabel> {
        val settings = preferencesStore.getSettings()
        val outputLanguage = AppLanguage.resolveEffectiveLanguage()
        return when (settings.aiProviderProtocol) {
            AiProviderProtocol.GEMINI_NATIVE -> geminiApiClient.analyzeNutritionLabel(
                apiKey = settings.geminiApiKey,
                imageBase64Jpeg = imageBase64Jpeg,
                modelName = settings.geminiModelName
            )
            AiProviderProtocol.OPENAI_COMPATIBLE -> openAiApiClient.analyzeNutritionLabel(
                baseUrl = settings.openAiBaseUrl,
                apiKey = settings.openAiApiKey,
                modelName = settings.openAiModelName,
                imageBase64Jpeg = imageBase64Jpeg,
                outputLanguage = outputLanguage
            )
        }
    }

    // --- AI Period Health & Nutrition Review ---

    suspend fun syncGarminRangeForPrecheck(
        startDateIso: String,
        endDateIso: String
    ): Int {
        val settings = preferencesStore.getSettings()
        if (settings.garminApiKey.isBlank()) return 0

        val start = runCatching { LocalDate.parse(startDateIso) }.getOrNull() ?: return 0
        val end = runCatching { LocalDate.parse(endDateIso) }.getOrNull() ?: return 0
        val today = LocalDate.now()
        val cappedEnd = if (end.isAfter(today)) today else end
        if (start.isAfter(cappedEnd)) return 0

        val existingMap = dailyActivityDao.getActivitiesInRange(startDateIso, endDateIso)
            .associateBy { it.date }

        val datesToSync = buildList {
            var d = cappedEnd
            while (!d.isBefore(start) && size < 31) {
                val iso = d.format(isoFormatter)
                val existing = existingMap[iso]
                if (existing == null || !existing.isFromGarmin || d == today) {
                    add(iso)
                }
                d = d.minusDays(1)
            }
        }
        if (datesToSync.isEmpty()) return 0

        val snapshots = garminApiClient.fetchPersonalApiDateSnapshots(
            rawApiKey = settings.garminApiKey,
            region = settings.garminRegion,
            datesIso = datesToSync,
            tokenCache = garminTokenCache
        )

        val now = System.currentTimeMillis()
        snapshots.forEach { (dateIso, snap) ->
            val prev = existingMap[dateIso]
            dailyActivityDao.upsert(
                DailyActivityEntity(
                    date = dateIso,
                    activeBurnKcal = if (snap.summarySynced) snap.activeBurnKcal else (prev?.activeBurnKcal ?: 0),
                    totalBurnKcal = if (snap.summarySynced) snap.totalBurnKcal else (prev?.totalBurnKcal ?: 0),
                    steps = if (snap.summarySynced) snap.steps else (prev?.steps ?: 0),
                    sleepHours = if (snap.sleepSynced) snap.sleepHours else (prev?.sleepHours ?: 0.0),
                    sleepMinutes = if (snap.sleepSynced) snap.sleepMinutes else (prev?.sleepMinutes ?: 0),
                    restingHeartRateBpm = snap.restingHeartRateBpm ?: prev?.restingHeartRateBpm,
                    bodyBattery = snap.bodyBattery ?: prev?.bodyBattery,
                    hrvMs = snap.hrvMs ?: prev?.hrvMs,
                    hrvStatus = snap.hrvStatus ?: prev?.hrvStatus,
                    isFromGarmin = true,
                    updatedAt = now
                )
            )
        }
        return snapshots.size
    }

    suspend fun generateAndSavePeriodReport(
        startDateIso: String,
        endDateIso: String
    ): Result<WeeklyReportEntity> {
        val settings = preferencesStore.getSettings()
        val foods = foodEntryDao.getEntriesInRange(startDateIso, endDateIso)
        val activities = dailyActivityDao.getActivitiesInRange(startDateIso, endDateIso)

        val totalDays = runCatching {
            val s = LocalDate.parse(startDateIso)
            val e = LocalDate.parse(endDateIso)
            (ChronoUnit.DAYS.between(s, e).toInt() + 1).coerceAtLeast(1)
        }.getOrElse { 1 }

        val precheck = computePeriodPrecheck(startDateIso, endDateIso, totalDays, foods, activities)
        val foodsByDate = foods.groupBy { it.date }
            .filterValues { list -> list.isNotEmpty() && list.sumOf { it.calories } > 0 }
        val validActivities = activities.filter {
            it.steps > 0 || it.activeBurnKcal > 0 || it.sleepMinutes > 0 || it.sleepHours > 0.0
        }

        val validDietDaysCount = foodsByDate.size.coerceAtLeast(0)
        val validFoodsFlat = foodsByDate.values.flatten()
        val divisor = validDietDaysCount.coerceAtLeast(1).toDouble()

        val avgMicros = if (validDietDaysCount > 0) {
            MicronutrientTotals(
                fiberGrams = (validFoodsFlat.sumOf { it.fiberGrams.toDouble() } / divisor).toFloat(),
                sugarGrams = (validFoodsFlat.sumOf { it.sugarGrams.toDouble() } / divisor).toFloat(),
                saturatedFatG = validFoodsFlat.sumOf { it.saturatedFatG } / divisor,
                transFatG = validFoodsFlat.sumOf { it.transFatG } / divisor,
                monounsaturatedFatG = validFoodsFlat.sumOf { it.monounsaturatedFatG } / divisor,
                polyunsaturatedFatG = validFoodsFlat.sumOf { it.polyunsaturatedFatG } / divisor,
                omega3Mg = validFoodsFlat.sumOf { it.omega3Mg } / divisor,
                cholesterolMg = validFoodsFlat.sumOf { it.cholesterolMg } / divisor,
                sodiumMg = (validFoodsFlat.sumOf { it.sodiumMg.toDouble() } / divisor).toFloat(),
                potassiumMg = (validFoodsFlat.sumOf { it.potassiumMg.toDouble() } / divisor).toFloat(),
                calciumMg = (validFoodsFlat.sumOf { it.calciumMg.toDouble() } / divisor).toFloat(),
                ironMg = (validFoodsFlat.sumOf { it.ironMg.toDouble() } / divisor).toFloat(),
                magnesiumMg = validFoodsFlat.sumOf { it.magnesiumMg } / divisor,
                zincMg = validFoodsFlat.sumOf { it.zincMg } / divisor,
                phosphorusMg = validFoodsFlat.sumOf { it.phosphorusMg } / divisor,
                seleniumMcg = validFoodsFlat.sumOf { it.seleniumMcg } / divisor,
                vitaminAMcg = (validFoodsFlat.sumOf { it.vitaminAMcg.toDouble() } / divisor).toFloat(),
                vitaminB1Mg = validFoodsFlat.sumOf { it.vitaminB1Mg } / divisor,
                vitaminB2Mg = validFoodsFlat.sumOf { it.vitaminB2Mg } / divisor,
                vitaminB6Mg = validFoodsFlat.sumOf { it.vitaminB6Mg } / divisor,
                vitaminB12Mcg = validFoodsFlat.sumOf { it.vitaminB12Mcg } / divisor,
                folateMcg = validFoodsFlat.sumOf { it.folateMcg } / divisor,
                vitaminCMg = (validFoodsFlat.sumOf { it.vitaminCMg.toDouble() } / divisor).toFloat(),
                vitaminDMcg = (validFoodsFlat.sumOf { it.vitaminDMcg.toDouble() } / divisor).toFloat(),
                vitaminEMg = validFoodsFlat.sumOf { it.vitaminEMg } / divisor,
                vitaminKMcg = validFoodsFlat.sumOf { it.vitaminKMcg } / divisor
            )
        } else {
            MicronutrientTotals()
        }

        val dietDayRecords = foodsByDate.entries.sortedBy { it.key }.map { (date, dayFoods) ->
            PeriodDailyDietRecord(
                date = date,
                calories = dayFoods.sumOf { it.calories },
                proteinG = dayFoods.sumOf { it.protein },
                carbsG = dayFoods.sumOf { it.carbs },
                fatG = dayFoods.sumOf { it.fat },
                fiberG = dayFoods.sumOf { it.fiberGrams.toDouble() }.toFloat(),
                foodsSummary = dayFoods.take(6).joinToString("、") { "${it.name}(${it.calories}kcal)" }
            )
        }

        val activityDayRecords = validActivities.sortedBy { it.date }.map { act ->
            val sleepMin = if (act.sleepMinutes > 0) act.sleepMinutes else (act.sleepHours * 60.0).roundToInt()
            PeriodDailyActivityRecord(
                date = act.date,
                steps = act.steps,
                activeBurnKcal = act.activeBurnKcal,
                totalBurnKcal = act.totalBurnKcal,
                sleepMinutes = sleepMin,
                restingHrBpm = act.restingHeartRateBpm,
                bodyBattery = act.bodyBattery,
                hrvMs = act.hrvMs,
                isFromGarmin = act.isFromGarmin
            )
        }

        val avgTotalBurn = if (validActivities.isNotEmpty()) {
            (validActivities.sumOf { it.totalBurnKcal }.toDouble() / validActivities.size).roundToInt()
        } else 0

        val context = PeriodReviewContext(
            startDate = startDateIso,
            endDate = endDateIso,
            totalRangeDays = totalDays,
            validDietDays = precheck.validDietDays,
            validActivityDays = precheck.validActivityDays,
            targetCalories = settings.targetCalories,
            targetProteinG = settings.targetProteinGrams,
            targetCarbsG = settings.targetCarbsGrams,
            targetFatG = settings.targetFatGrams,
            personalNote = settings.personalNote,
            avgCalories = precheck.avgCalories,
            avgProteinG = precheck.avgProteinG,
            avgCarbsG = precheck.avgCarbsG,
            avgFatG = precheck.avgFatG,
            avgMicros = avgMicros,
            avgSteps = precheck.avgSteps,
            avgActiveBurnKcal = precheck.avgActiveBurnKcal,
            avgTotalBurnKcal = avgTotalBurn,
            avgSleepMinutes = precheck.avgSleepMinutes,
            avgRestingHrBpm = precheck.avgRestingHrBpm,
            validDietDayDetails = dietDayRecords,
            validActivityDayDetails = activityDayRecords
        )

        val outputLanguage = AppLanguage.resolveEffectiveLanguage()
        val resolvedModel = when (settings.aiProviderProtocol) {
            AiProviderProtocol.GEMINI_NATIVE -> GeminiApiClient.resolveModelId(settings.geminiModelName)
            AiProviderProtocol.OPENAI_COMPATIBLE -> settings.activeAiModelDisplayName
        }
        val reviewResult = when (settings.aiProviderProtocol) {
            AiProviderProtocol.GEMINI_NATIVE -> geminiApiClient.generatePeriodHealthReview(
                apiKey = settings.geminiApiKey,
                context = context,
                modelName = resolvedModel,
                outputLanguage = outputLanguage
            )
            AiProviderProtocol.OPENAI_COMPATIBLE -> openAiApiClient.generatePeriodHealthReview(
                baseUrl = settings.openAiBaseUrl,
                apiKey = settings.openAiApiKey,
                modelName = resolvedModel,
                context = context,
                outputLanguage = outputLanguage
            )
        }
        return reviewResult.map { content ->
            val entity = WeeklyReportEntity(
                startDate = startDateIso,
                endDate = endDateIso,
                validDietDays = precheck.validDietDays,
                validActivityDays = precheck.validActivityDays,
                avgCalories = precheck.avgCalories,
                avgProteinG = precheck.avgProteinG,
                avgCarbsG = precheck.avgCarbsG,
                avgFatG = precheck.avgFatG,
                avgSteps = precheck.avgSteps,
                avgActiveBurnKcal = precheck.avgActiveBurnKcal,
                avgSleepMinutes = precheck.avgSleepMinutes,
                avgRestingHrBpm = precheck.avgRestingHrBpm,
                modelName = resolvedModel,
                reportContent = content,
                createdAt = System.currentTimeMillis()
            )
            val newId = weeklyReportDao.insert(entity)
            entity.copy(id = newId)
        }
    }

    suspend fun deleteWeeklyReport(report: WeeklyReportEntity) {
        weeklyReportDao.delete(report)
    }

    private fun computePeriodPrecheck(
        startDateIso: String,
        endDateIso: String,
        totalDays: Int,
        foods: List<FoodEntryEntity>,
        activities: List<DailyActivityEntity>
    ): PeriodPrecheckStats {
        val validDietByDate = foods.groupBy { it.date }
            .filterValues { list -> list.isNotEmpty() && list.sumOf { it.calories } > 0 }
        val dietDays = validDietByDate.size
        val validFoods = validDietByDate.values.flatten()

        val avgCalories = if (dietDays > 0) {
            (validFoods.sumOf { it.calories }.toDouble() / dietDays).roundToInt()
        } else 0
        val avgProtein = if (dietDays > 0) roundOneDecimal(validFoods.sumOf { it.protein } / dietDays) else 0.0
        val avgCarbs = if (dietDays > 0) roundOneDecimal(validFoods.sumOf { it.carbs } / dietDays) else 0.0
        val avgFat = if (dietDays > 0) roundOneDecimal(validFoods.sumOf { it.fat } / dietDays) else 0.0

        val validActs = activities.filter {
            it.steps > 0 || it.activeBurnKcal > 0 || it.sleepMinutes > 0 || it.sleepHours > 0.0
        }
        val actDays = validActs.size
        val garminDays = validActs.count { it.isFromGarmin }
        val avgSteps = if (actDays > 0) (validActs.sumOf { it.steps }.toDouble() / actDays).roundToInt() else 0
        val avgActiveBurn = if (actDays > 0) (validActs.sumOf { it.activeBurnKcal }.toDouble() / actDays).roundToInt() else 0

        val sleepList = validActs.mapNotNull { act ->
            val min = if (act.sleepMinutes > 0) act.sleepMinutes else (act.sleepHours * 60.0).roundToInt()
            min.takeIf { it > 0 }
        }
        val avgSleepMin = if (sleepList.isNotEmpty()) {
            (sleepList.sum().toDouble() / sleepList.size).roundToInt()
        } else 0

        val rhrList = validActs.mapNotNull { it.restingHeartRateBpm?.takeIf { bpm -> bpm > 0 } }
        val avgRhr = if (rhrList.isNotEmpty()) {
            (rhrList.sum().toDouble() / rhrList.size).roundToInt()
        } else null

        return PeriodPrecheckStats(
            startDate = startDateIso,
            endDate = endDateIso,
            totalDays = totalDays,
            validDietDays = dietDays,
            avgCalories = avgCalories,
            avgProteinG = avgProtein,
            avgCarbsG = avgCarbs,
            avgFatG = avgFat,
            validActivityDays = actDays,
            garminActivityDays = garminDays,
            avgSteps = avgSteps,
            avgActiveBurnKcal = avgActiveBurn,
            avgSleepMinutes = avgSleepMin,
            avgRestingHrBpm = avgRhr
        )
    }

    private fun roundOneDecimal(value: Double): Double = (value * 10.0).roundToInt() / 10.0

    private fun scaleFloat(value: Float, ratio: Double): Float =
        (((value * ratio) * 10.0).roundToInt() / 10.0).toFloat().coerceAtLeast(0f)

    private fun scaleDouble(value: Double, ratio: Double): Double =
        (((value * ratio) * 100.0).roundToInt() / 100.0).coerceAtLeast(0.0)
}
