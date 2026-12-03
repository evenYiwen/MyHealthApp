package com.example.myhealthapp.data.remote

import com.example.myhealthapp.data.local.MicronutrientTotals
import java.util.UUID

data class DailyCoachContext(
    val date: String,
    val consumedCalories: Int,
    val targetCalories: Int,
    val consumedCarbs: Double,
    val targetCarbs: Int,
    val consumedProtein: Double,
    val targetProtein: Int,
    val consumedFat: Double,
    val targetFat: Int,
    val activeBurnKcal: Int,
    val totalBurnKcal: Int,
    val steps: Int,
    val sleepHours: Double,
    val sleepMinutes: Int,
    val restingHeartRateBpm: Int?,
    val bodyBattery: Int?,
    val hrvMs: Int?,
    val hrvStatus: String?,
    val isFromGarmin: Boolean,
    val personalNote: String,
    val mealNamesSummary: List<String>
)

data class PeriodDailyDietRecord(
    val date: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Float,
    val foodsSummary: String
)

data class PeriodDailyActivityRecord(
    val date: String,
    val steps: Int,
    val activeBurnKcal: Int,
    val totalBurnKcal: Int,
    val sleepMinutes: Int,
    val restingHrBpm: Int?,
    val bodyBattery: Int?,
    val hrvMs: Int?,
    val isFromGarmin: Boolean
)

data class PeriodReviewContext(
    val startDate: String,
    val endDate: String,
    val totalRangeDays: Int,
    val validDietDays: Int,
    val validActivityDays: Int,
    val targetCalories: Int,
    val targetProteinG: Int,
    val targetCarbsG: Int,
    val targetFatG: Int,
    val personalNote: String,
    val avgCalories: Int,
    val avgProteinG: Double,
    val avgCarbsG: Double,
    val avgFatG: Double,
    val avgMicros: MicronutrientTotals,
    val avgSteps: Int,
    val avgActiveBurnKcal: Int,
    val avgTotalBurnKcal: Int,
    val avgSleepMinutes: Int,
    val avgRestingHrBpm: Int?,
    val validDietDayDetails: List<PeriodDailyDietRecord>,
    val validActivityDayDetails: List<PeriodDailyActivityRecord>
)

data class ParsedFoodItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val grams: Double,
    val calories: Int,
    val carbs: Double,
    val protein: Double,
    val fat: Double,
    // Carbohydrate subdivisions
    val fiberGrams: Float = 0f,
    val sugarGrams: Float = 0f,
    // Fatty acids & cholesterol (Double = 0.0)
    val saturatedFatG: Double = 0.0,
    val transFatG: Double = 0.0,
    val monounsaturatedFatG: Double = 0.0,
    val polyunsaturatedFatG: Double = 0.0,
    val omega3Mg: Double = 0.0,
    val cholesterolMg: Double = 0.0,
    // Minerals
    val sodiumMg: Float = 0f,
    val potassiumMg: Float = 0f,
    val calciumMg: Float = 0f,
    val ironMg: Float = 0f,
    val magnesiumMg: Double = 0.0,
    val zincMg: Double = 0.0,
    val phosphorusMg: Double = 0.0,
    val seleniumMcg: Double = 0.0,
    // Vitamins
    val vitaminAMcg: Float = 0f,
    val vitaminB1Mg: Double = 0.0,
    val vitaminB2Mg: Double = 0.0,
    val vitaminB6Mg: Double = 0.0,
    val vitaminB12Mcg: Double = 0.0,
    val folateMcg: Double = 0.0,
    val vitaminCMg: Float = 0f,
    val vitaminDMcg: Float = 0f,
    val vitaminEMg: Double = 0.0,
    val vitaminKMcg: Double = 0.0,
    val saveToLibrary: Boolean = false,
    val isConfirmed: Boolean = false
) {
    fun toMicronutrientTotals(): MicronutrientTotals = MicronutrientTotals(
        fiberGrams = fiberGrams,
        sugarGrams = sugarGrams,
        saturatedFatG = saturatedFatG,
        transFatG = transFatG,
        monounsaturatedFatG = monounsaturatedFatG,
        polyunsaturatedFatG = polyunsaturatedFatG,
        omega3Mg = omega3Mg,
        cholesterolMg = cholesterolMg,
        sodiumMg = sodiumMg,
        potassiumMg = potassiumMg,
        calciumMg = calciumMg,
        ironMg = ironMg,
        magnesiumMg = magnesiumMg,
        zincMg = zincMg,
        phosphorusMg = phosphorusMg,
        seleniumMcg = seleniumMcg,
        vitaminAMcg = vitaminAMcg,
        vitaminB1Mg = vitaminB1Mg,
        vitaminB2Mg = vitaminB2Mg,
        vitaminB6Mg = vitaminB6Mg,
        vitaminB12Mcg = vitaminB12Mcg,
        folateMcg = folateMcg,
        vitaminCMg = vitaminCMg,
        vitaminDMcg = vitaminDMcg,
        vitaminEMg = vitaminEMg,
        vitaminKMcg = vitaminKMcg
    )

    fun withMicronutrients(m: MicronutrientTotals): ParsedFoodItem = copy(
        fiberGrams = m.fiberGrams,
        sugarGrams = m.sugarGrams,
        saturatedFatG = m.saturatedFatG,
        transFatG = m.transFatG,
        monounsaturatedFatG = m.monounsaturatedFatG,
        polyunsaturatedFatG = m.polyunsaturatedFatG,
        omega3Mg = m.omega3Mg,
        cholesterolMg = m.cholesterolMg,
        sodiumMg = m.sodiumMg,
        potassiumMg = m.potassiumMg,
        calciumMg = m.calciumMg,
        ironMg = m.ironMg,
        magnesiumMg = m.magnesiumMg,
        zincMg = m.zincMg,
        phosphorusMg = m.phosphorusMg,
        seleniumMcg = m.seleniumMcg,
        vitaminAMcg = m.vitaminAMcg,
        vitaminB1Mg = m.vitaminB1Mg,
        vitaminB2Mg = m.vitaminB2Mg,
        vitaminB6Mg = m.vitaminB6Mg,
        vitaminB12Mcg = m.vitaminB12Mcg,
        folateMcg = m.folateMcg,
        vitaminCMg = m.vitaminCMg,
        vitaminDMcg = m.vitaminDMcg,
        vitaminEMg = m.vitaminEMg,
        vitaminKMcg = m.vitaminKMcg
    )
}

data class MealAnalysisResult(
    val comment: String,
    val items: List<ParsedFoodItem>
)

data class ChatTurnText(
    val role: String, // "user" or "model"
    val text: String
)

data class ParsedNutritionLabel(
    val productName: String,
    val servingAmount: Double,
    val servingUnit: String, // "g", "ml", "oz"
    val energyValue: Double,
    val energyUnit: String, // "kJ" or "kcal"
    val carbs: Double,
    val protein: Double,
    val fat: Double,
    // Carbohydrate subdivisions
    val fiberGrams: Float = 0f,
    val sugarGrams: Float = 0f,
    // Fatty acids & cholesterol
    val saturatedFatG: Double = 0.0,
    val transFatG: Double = 0.0,
    val monounsaturatedFatG: Double = 0.0,
    val polyunsaturatedFatG: Double = 0.0,
    val omega3Mg: Double = 0.0,
    val cholesterolMg: Double = 0.0,
    // Minerals
    val sodiumMg: Float = 0f,
    val potassiumMg: Float = 0f,
    val calciumMg: Float = 0f,
    val ironMg: Float = 0f,
    val magnesiumMg: Double = 0.0,
    val zincMg: Double = 0.0,
    val phosphorusMg: Double = 0.0,
    val seleniumMcg: Double = 0.0,
    // Vitamins
    val vitaminAMcg: Float = 0f,
    val vitaminB1Mg: Double = 0.0,
    val vitaminB2Mg: Double = 0.0,
    val vitaminB6Mg: Double = 0.0,
    val vitaminB12Mcg: Double = 0.0,
    val folateMcg: Double = 0.0,
    val vitaminCMg: Float = 0f,
    val vitaminDMcg: Float = 0f,
    val vitaminEMg: Double = 0.0,
    val vitaminKMcg: Double = 0.0
) {
    fun toMicronutrientTotals(): MicronutrientTotals = MicronutrientTotals(
        fiberGrams = fiberGrams,
        sugarGrams = sugarGrams,
        saturatedFatG = saturatedFatG,
        transFatG = transFatG,
        monounsaturatedFatG = monounsaturatedFatG,
        polyunsaturatedFatG = polyunsaturatedFatG,
        omega3Mg = omega3Mg,
        cholesterolMg = cholesterolMg,
        sodiumMg = sodiumMg,
        potassiumMg = potassiumMg,
        calciumMg = calciumMg,
        ironMg = ironMg,
        magnesiumMg = magnesiumMg,
        zincMg = zincMg,
        phosphorusMg = phosphorusMg,
        seleniumMcg = seleniumMcg,
        vitaminAMcg = vitaminAMcg,
        vitaminB1Mg = vitaminB1Mg,
        vitaminB2Mg = vitaminB2Mg,
        vitaminB6Mg = vitaminB6Mg,
        vitaminB12Mcg = vitaminB12Mcg,
        folateMcg = folateMcg,
        vitaminCMg = vitaminCMg,
        vitaminDMcg = vitaminDMcg,
        vitaminEMg = vitaminEMg,
        vitaminKMcg = vitaminKMcg
    )
}
