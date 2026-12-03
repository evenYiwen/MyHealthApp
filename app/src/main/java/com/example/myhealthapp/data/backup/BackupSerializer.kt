package com.example.myhealthapp.data.backup

import com.example.myhealthapp.data.local.CustomFoodEntity
import com.example.myhealthapp.data.local.FoodEntryEntity
import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val customFoods: List<CustomFoodEntity>,
    val foodLogs: List<FoodEntryEntity>
)

data class BackupCounts(
    val customFoodCount: Int,
    val foodLogCount: Int
)

object BackupSerializer {

    private const val BACKUP_APP_TAG = "MyHealthApp"
    private const val CURRENT_SCHEMA_VERSION = 6

    fun exportToJson(
        customFoods: List<CustomFoodEntity>,
        foodLogs: List<FoodEntryEntity>,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject().apply {
            put("app", BACKUP_APP_TAG)
            put("schemaVersion", CURRENT_SCHEMA_VERSION)
            put("exportedAt", exportedAtMillis)
            put(
                "customFoods",
                JSONArray().apply {
                    customFoods.forEach { put(customFoodToJson(it)) }
                }
            )
            put(
                "foodLogs",
                JSONArray().apply {
                    foodLogs.forEach { put(foodLogToJson(it)) }
                }
            )
        }
        return root.toString(2)
    }

    fun parseAndValidateBackupJson(rawJson: String): BackupPayload {
        val trimmed = rawJson.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("所选备份文件为空")
        }

        val root = runCatching { JSONObject(trimmed) }
            .getOrElse { throw IllegalArgumentException("备份文件不是合法的 JSON 格式：${it.message}") }

        val hasCustomFoods = root.has("customFoods") && root.optJSONArray("customFoods") != null
        val hasFoodLogs = (root.has("foodLogs") && root.optJSONArray("foodLogs") != null) ||
            (root.has("foodEntries") && root.optJSONArray("foodEntries") != null)

        if (!hasCustomFoods && !hasFoodLogs) {
            throw IllegalArgumentException("文件缺少 customFoods 或 foodLogs 字段，不是有效的健康饮食备份文件")
        }

        val customFoodsArray = root.optJSONArray("customFoods") ?: JSONArray()
        val foodLogsArray = root.optJSONArray("foodLogs")
            ?: root.optJSONArray("foodEntries")
            ?: JSONArray()

        val customFoods = buildList {
            for (i in 0 until customFoodsArray.length()) {
                val obj = customFoodsArray.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                if (name.isBlank()) continue
                add(jsonToCustomFood(obj, name))
            }
        }

        val foodLogs = buildList {
            for (i in 0 until foodLogsArray.length()) {
                val obj = foodLogsArray.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                val date = obj.optString("date").trim()
                if (name.isBlank() || date.isBlank()) continue
                add(jsonToFoodLog(obj, name, date))
            }
        }

        return BackupPayload(
            customFoods = customFoods,
            foodLogs = foodLogs
        )
    }

    private fun customFoodToJson(food: CustomFoodEntity): JSONObject = JSONObject().apply {
        put("name", food.name)
        put("servingGrams", food.servingGrams)
        put("servingUnit", food.servingUnit)
        put("calories", food.calories)
        put("carbs", food.carbs)
        put("protein", food.protein)
        put("fat", food.fat)
        put("fiberGrams", food.fiberGrams.toDouble())
        put("sugarGrams", food.sugarGrams.toDouble())
        put("saturatedFatG", food.saturatedFatG)
        put("transFatG", food.transFatG)
        put("monounsaturatedFatG", food.monounsaturatedFatG)
        put("polyunsaturatedFatG", food.polyunsaturatedFatG)
        put("omega3Mg", food.omega3Mg)
        put("cholesterolMg", food.cholesterolMg)
        put("sodiumMg", food.sodiumMg.toDouble())
        put("potassiumMg", food.potassiumMg.toDouble())
        put("calciumMg", food.calciumMg.toDouble())
        put("ironMg", food.ironMg.toDouble())
        put("magnesiumMg", food.magnesiumMg)
        put("zincMg", food.zincMg)
        put("phosphorusMg", food.phosphorusMg)
        put("seleniumMcg", food.seleniumMcg)
        put("vitaminAMcg", food.vitaminAMcg.toDouble())
        put("vitaminB1Mg", food.vitaminB1Mg)
        put("vitaminB2Mg", food.vitaminB2Mg)
        put("vitaminB6Mg", food.vitaminB6Mg)
        put("vitaminB12Mcg", food.vitaminB12Mcg)
        put("folateMcg", food.folateMcg)
        put("vitaminCMg", food.vitaminCMg.toDouble())
        put("vitaminDMcg", food.vitaminDMcg.toDouble())
        put("vitaminEMg", food.vitaminEMg)
        put("vitaminKMcg", food.vitaminKMcg)
        put("createdAt", food.createdAt)
    }

    private fun foodLogToJson(entry: FoodEntryEntity): JSONObject = JSONObject().apply {
        put("date", entry.date)
        put("timestamp", entry.timestamp)
        put("name", entry.name)
        put("grams", entry.grams)
        put("servingUnit", entry.servingUnit)
        put("calories", entry.calories)
        put("carbs", entry.carbs)
        put("protein", entry.protein)
        put("fat", entry.fat)
        put("fiberGrams", entry.fiberGrams.toDouble())
        put("sugarGrams", entry.sugarGrams.toDouble())
        put("saturatedFatG", entry.saturatedFatG)
        put("transFatG", entry.transFatG)
        put("monounsaturatedFatG", entry.monounsaturatedFatG)
        put("polyunsaturatedFatG", entry.polyunsaturatedFatG)
        put("omega3Mg", entry.omega3Mg)
        put("cholesterolMg", entry.cholesterolMg)
        put("sodiumMg", entry.sodiumMg.toDouble())
        put("potassiumMg", entry.potassiumMg.toDouble())
        put("calciumMg", entry.calciumMg.toDouble())
        put("ironMg", entry.ironMg.toDouble())
        put("magnesiumMg", entry.magnesiumMg)
        put("zincMg", entry.zincMg)
        put("phosphorusMg", entry.phosphorusMg)
        put("seleniumMcg", entry.seleniumMcg)
        put("vitaminAMcg", entry.vitaminAMcg.toDouble())
        put("vitaminB1Mg", entry.vitaminB1Mg)
        put("vitaminB2Mg", entry.vitaminB2Mg)
        put("vitaminB6Mg", entry.vitaminB6Mg)
        put("vitaminB12Mcg", entry.vitaminB12Mcg)
        put("folateMcg", entry.folateMcg)
        put("vitaminCMg", entry.vitaminCMg.toDouble())
        put("vitaminDMcg", entry.vitaminDMcg.toDouble())
        put("vitaminEMg", entry.vitaminEMg)
        put("vitaminKMcg", entry.vitaminKMcg)
        put("source", entry.source)
        entry.imageUri?.let { put("imageUri", it) }
    }

    private fun jsonToCustomFood(obj: JSONObject, name: String): CustomFoodEntity = CustomFoodEntity(
        id = 0L,
        name = name,
        servingGrams = safeDouble(obj, "servingGrams", 100.0).coerceAtLeast(0.1),
        servingUnit = obj.optString("servingUnit", "g").ifBlank { "g" },
        calories = obj.optInt("calories", 0).coerceAtLeast(0),
        carbs = safeDouble(obj, "carbs", 0.0),
        protein = safeDouble(obj, "protein", 0.0),
        fat = safeDouble(obj, "fat", 0.0),
        fiberGrams = safeDouble(obj, "fiberGrams", 0.0).toFloat(),
        sugarGrams = safeDouble(obj, "sugarGrams", 0.0).toFloat(),
        saturatedFatG = safeDouble(obj, "saturatedFatG", 0.0),
        transFatG = safeDouble(obj, "transFatG", 0.0),
        monounsaturatedFatG = safeDouble(obj, "monounsaturatedFatG", 0.0),
        polyunsaturatedFatG = safeDouble(obj, "polyunsaturatedFatG", 0.0),
        omega3Mg = safeDouble(obj, "omega3Mg", 0.0),
        cholesterolMg = safeDouble(obj, "cholesterolMg", 0.0),
        sodiumMg = safeDouble(obj, "sodiumMg", 0.0).toFloat(),
        potassiumMg = safeDouble(obj, "potassiumMg", 0.0).toFloat(),
        calciumMg = safeDouble(obj, "calciumMg", 0.0).toFloat(),
        ironMg = safeDouble(obj, "ironMg", 0.0).toFloat(),
        magnesiumMg = safeDouble(obj, "magnesiumMg", 0.0),
        zincMg = safeDouble(obj, "zincMg", 0.0),
        phosphorusMg = safeDouble(obj, "phosphorusMg", 0.0),
        seleniumMcg = safeDouble(obj, "seleniumMcg", 0.0),
        vitaminAMcg = safeDouble(obj, "vitaminAMcg", 0.0).toFloat(),
        vitaminB1Mg = safeDouble(obj, "vitaminB1Mg", 0.0),
        vitaminB2Mg = safeDouble(obj, "vitaminB2Mg", 0.0),
        vitaminB6Mg = safeDouble(obj, "vitaminB6Mg", 0.0),
        vitaminB12Mcg = safeDouble(obj, "vitaminB12Mcg", 0.0),
        folateMcg = safeDouble(obj, "folateMcg", 0.0),
        vitaminCMg = safeDouble(obj, "vitaminCMg", 0.0).toFloat(),
        vitaminDMcg = safeDouble(obj, "vitaminDMcg", 0.0).toFloat(),
        vitaminEMg = safeDouble(obj, "vitaminEMg", 0.0),
        vitaminKMcg = safeDouble(obj, "vitaminKMcg", 0.0),
        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
    )

    private fun jsonToFoodLog(obj: JSONObject, name: String, date: String): FoodEntryEntity = FoodEntryEntity(
        id = 0L,
        date = date,
        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
        name = name,
        grams = safeDouble(obj, "grams", 100.0).coerceAtLeast(0.1),
        servingUnit = obj.optString("servingUnit", "g").ifBlank { "g" },
        calories = obj.optInt("calories", 0).coerceAtLeast(0),
        carbs = safeDouble(obj, "carbs", 0.0),
        protein = safeDouble(obj, "protein", 0.0),
        fat = safeDouble(obj, "fat", 0.0),
        fiberGrams = safeDouble(obj, "fiberGrams", 0.0).toFloat(),
        sugarGrams = safeDouble(obj, "sugarGrams", 0.0).toFloat(),
        saturatedFatG = safeDouble(obj, "saturatedFatG", 0.0),
        transFatG = safeDouble(obj, "transFatG", 0.0),
        monounsaturatedFatG = safeDouble(obj, "monounsaturatedFatG", 0.0),
        polyunsaturatedFatG = safeDouble(obj, "polyunsaturatedFatG", 0.0),
        omega3Mg = safeDouble(obj, "omega3Mg", 0.0),
        cholesterolMg = safeDouble(obj, "cholesterolMg", 0.0),
        sodiumMg = safeDouble(obj, "sodiumMg", 0.0).toFloat(),
        potassiumMg = safeDouble(obj, "potassiumMg", 0.0).toFloat(),
        calciumMg = safeDouble(obj, "calciumMg", 0.0).toFloat(),
        ironMg = safeDouble(obj, "ironMg", 0.0).toFloat(),
        magnesiumMg = safeDouble(obj, "magnesiumMg", 0.0),
        zincMg = safeDouble(obj, "zincMg", 0.0),
        phosphorusMg = safeDouble(obj, "phosphorusMg", 0.0),
        seleniumMcg = safeDouble(obj, "seleniumMcg", 0.0),
        vitaminAMcg = safeDouble(obj, "vitaminAMcg", 0.0).toFloat(),
        vitaminB1Mg = safeDouble(obj, "vitaminB1Mg", 0.0),
        vitaminB2Mg = safeDouble(obj, "vitaminB2Mg", 0.0),
        vitaminB6Mg = safeDouble(obj, "vitaminB6Mg", 0.0),
        vitaminB12Mcg = safeDouble(obj, "vitaminB12Mcg", 0.0),
        folateMcg = safeDouble(obj, "folateMcg", 0.0),
        vitaminCMg = safeDouble(obj, "vitaminCMg", 0.0).toFloat(),
        vitaminDMcg = safeDouble(obj, "vitaminDMcg", 0.0).toFloat(),
        vitaminEMg = safeDouble(obj, "vitaminEMg", 0.0),
        vitaminKMcg = safeDouble(obj, "vitaminKMcg", 0.0),
        source = obj.optString("source", "MANUAL").ifBlank { "MANUAL" },
        imageUri = obj.optString("imageUri").takeIf { it.isNotBlank() && it != "null" }
    )

    private fun safeDouble(obj: JSONObject, key: String, default: Double): Double {
        if (!obj.has(key) || obj.isNull(key)) return default
        val v = obj.optDouble(key, Double.NaN)
        return if (!v.isNaN() && v >= 0.0) v else default
    }
}
