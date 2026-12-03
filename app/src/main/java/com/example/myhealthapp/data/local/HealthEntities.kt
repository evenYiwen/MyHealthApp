package com.example.myhealthapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

typealias FoodLogEntity = FoodEntryEntity

@Entity(tableName = "food_entries")
data class FoodEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val date: String, // yyyy-MM-dd
    val timestamp: Long,
    val name: String,
    val grams: Double,
    val servingUnit: String = "g", // "g", "ml", "oz"
    val calories: Int,
    val carbs: Double,
    val protein: Double,
    val fat: Double,
    // Carbohydrate subdivisions & existing micronutrients
    val fiberGrams: Float = 0f,
    val sugarGrams: Float = 0f,
    // Fatty acids & cholesterol (Double, default 0.0)
    val saturatedFatG: Double = 0.0,
    val transFatG: Double = 0.0,
    val monounsaturatedFatG: Double = 0.0,
    val polyunsaturatedFatG: Double = 0.0,
    val omega3Mg: Double = 0.0,
    val cholesterolMg: Double = 0.0,
    // Minerals (existing + 4 new Double fields)
    val sodiumMg: Float = 0f,
    val potassiumMg: Float = 0f,
    val calciumMg: Float = 0f,
    val ironMg: Float = 0f,
    val magnesiumMg: Double = 0.0,
    val zincMg: Double = 0.0,
    val phosphorusMg: Double = 0.0,
    val seleniumMcg: Double = 0.0,
    // Vitamins (existing + 7 new Double fields)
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
    val source: String = "MANUAL", // "AI", "MANUAL", or "LIBRARY"
    val imageUri: String? = null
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

    fun withMicronutrients(m: MicronutrientTotals): FoodEntryEntity = copy(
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

@Entity(tableName = "custom_foods")
data class CustomFoodEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val servingGrams: Double = 100.0,
    val servingUnit: String = "g", // "g", "ml", "oz"
    val calories: Int,
    val carbs: Double = 0.0,
    val protein: Double = 0.0,
    val fat: Double = 0.0,
    // Carbohydrate subdivisions
    val fiberGrams: Float = 0f,
    val sugarGrams: Float = 0f,
    // Fatty acids & cholesterol (Double, default 0.0)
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
    val createdAt: Long = System.currentTimeMillis()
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

    fun withMicronutrients(m: MicronutrientTotals): CustomFoodEntity = copy(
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

@Entity(tableName = "daily_advice")
data class DailyAdviceEntity(
    @PrimaryKey
    val date: String, // yyyy-MM-dd
    val advice: String,
    val updatedAt: Long
)

@Entity(tableName = "weekly_reports")
data class WeeklyReportEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val startDate: String, // yyyy-MM-dd
    val endDate: String,   // yyyy-MM-dd
    val validDietDays: Int,
    val validActivityDays: Int = 0,
    val avgCalories: Int,
    val avgProteinG: Double,
    val avgCarbsG: Double,
    val avgFatG: Double,
    val avgSteps: Int = 0,
    val avgActiveBurnKcal: Int = 0,
    val avgSleepMinutes: Int = 0,
    val avgRestingHrBpm: Int? = null,
    val modelName: String,
    val reportContent: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
    @PrimaryKey
    val date: String, // yyyy-MM-dd
    val activeBurnKcal: Int,
    val totalBurnKcal: Int = 0,
    val steps: Int,
    val sleepHours: Double,
    val sleepMinutes: Int = 0,
    val restingHeartRateBpm: Int? = null,
    val bodyBattery: Int? = null,
    val hrvMs: Int? = null,
    val hrvStatus: String? = null,
    val isFromGarmin: Boolean = false,
    val updatedAt: Long
)

data class DailyCaloriesSum(
    val date: String,
    val totalCalories: Int
)

/**
 * Full-spectrum micronutrient & fatty acid container (26 fields across 3 categories).
 */
data class MicronutrientTotals(
    // Fiber & Sugar
    val fiberGrams: Float = 0f,
    val sugarGrams: Float = 0f,
    // Fatty Acids & Cholesterol
    val saturatedFatG: Double = 0.0,
    val transFatG: Double = 0.0,
    val monounsaturatedFatG: Double = 0.0,
    val polyunsaturatedFatG: Double = 0.0,
    val omega3Mg: Double = 0.0,
    val cholesterolMg: Double = 0.0,
    // 8 Minerals
    val sodiumMg: Float = 0f,
    val potassiumMg: Float = 0f,
    val calciumMg: Float = 0f,
    val ironMg: Float = 0f,
    val magnesiumMg: Double = 0.0,
    val zincMg: Double = 0.0,
    val phosphorusMg: Double = 0.0,
    val seleniumMcg: Double = 0.0,
    // 10 Vitamins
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
    fun hasAnyPositive(): Boolean {
        return fiberGrams > 0f || sugarGrams > 0f ||
            saturatedFatG > 0.0 || transFatG > 0.0 || monounsaturatedFatG > 0.0 ||
            polyunsaturatedFatG > 0.0 || omega3Mg > 0.0 || cholesterolMg > 0.0 ||
            sodiumMg > 0f || potassiumMg > 0f || calciumMg > 0f || ironMg > 0f ||
            magnesiumMg > 0.0 || zincMg > 0.0 || phosphorusMg > 0.0 || seleniumMcg > 0.0 ||
            vitaminAMcg > 0f || vitaminB1Mg > 0.0 || vitaminB2Mg > 0.0 || vitaminB6Mg > 0.0 ||
            vitaminB12Mcg > 0.0 || folateMcg > 0.0 || vitaminCMg > 0f || vitaminDMcg > 0f ||
            vitaminEMg > 0.0 || vitaminKMcg > 0.0
    }

    fun scaledBy(ratio: Double): MicronutrientTotals {
        val safeRatio = ratio.coerceAtLeast(0.0)
        fun sf(v: Float): Float = (((v * safeRatio) * 10.0).let { kotlin.math.round(it) } / 10.0).toFloat().coerceAtLeast(0f)
        fun sd(v: Double): Double = ((kotlin.math.round(v * safeRatio * 100.0)) / 100.0).coerceAtLeast(0.0)
        return MicronutrientTotals(
            fiberGrams = sf(fiberGrams),
            sugarGrams = sf(sugarGrams),
            saturatedFatG = sd(saturatedFatG),
            transFatG = sd(transFatG),
            monounsaturatedFatG = sd(monounsaturatedFatG),
            polyunsaturatedFatG = sd(polyunsaturatedFatG),
            omega3Mg = sd(omega3Mg),
            cholesterolMg = sd(cholesterolMg),
            sodiumMg = sf(sodiumMg),
            potassiumMg = sf(potassiumMg),
            calciumMg = sf(calciumMg),
            ironMg = sf(ironMg),
            magnesiumMg = sd(magnesiumMg),
            zincMg = sd(zincMg),
            phosphorusMg = sd(phosphorusMg),
            seleniumMcg = sd(seleniumMcg),
            vitaminAMcg = sf(vitaminAMcg),
            vitaminB1Mg = sd(vitaminB1Mg),
            vitaminB2Mg = sd(vitaminB2Mg),
            vitaminB6Mg = sd(vitaminB6Mg),
            vitaminB12Mcg = sd(vitaminB12Mcg),
            folateMcg = sd(folateMcg),
            vitaminCMg = sf(vitaminCMg),
            vitaminDMcg = sf(vitaminDMcg),
            vitaminEMg = sd(vitaminEMg),
            vitaminKMcg = sd(vitaminKMcg)
        )
    }
}
