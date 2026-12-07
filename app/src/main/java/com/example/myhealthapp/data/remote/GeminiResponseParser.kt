package com.example.myhealthapp.data.remote

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

object GeminiResponseParser {

    /**
     * Extracts text from Gemini generateContent HTTP response JSON, skipping thought parts.
     */
    fun extractCandidateText(rawHttpResponse: String): String {
        val root = JSONObject(rawHttpResponse)
        if (root.has("error")) {
            val errorObj = root.optJSONObject("error")
            val message = errorObj?.optString("message").orEmpty().ifBlank { "Gemini API 返回错误" }
            throw IllegalStateException(message)
        }
        val candidates = root.optJSONArray("candidates")
            ?: throw IllegalStateException("AI 未返回候选内容，请重试")
        if (candidates.length() == 0) {
            throw IllegalStateException("AI 返回为空，请调整描述后重试")
        }
        val content = candidates.getJSONObject(0).optJSONObject("content")
            ?: throw IllegalStateException("AI 响应缺少正文内容")
        val parts = content.optJSONArray("parts")
            ?: throw IllegalStateException("AI 响应缺少内容片段")

        val builder = StringBuilder()
        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            if (part.optBoolean("thought", false)) continue
            val text = part.optString("text").orEmpty()
            if (text.isNotBlank()) {
                if (builder.isNotEmpty()) builder.append("\n")
                builder.append(text)
            }
        }
        val result = builder.toString().trim()
        if (result.isBlank()) {
            throw IllegalStateException("AI 未生成文本回复，请重试")
        }
        return result
    }

    /**
     * Extracts text content from OpenAI-compatible `/chat/completions` JSON response (`choices[0].message.content`).
     */
    fun extractOpenAiChoiceContent(rawHttpResponse: String): String {
        val root = JSONObject(rawHttpResponse)
        if (root.has("error") && !root.isNull("error")) {
            val errObj = root.optJSONObject("error")
            val message = errObj?.optString("message")?.takeIf { it.isNotBlank() }
                ?: root.optString("error").takeIf { it.isNotBlank() }
                ?: "OpenAI 兼容接口返回错误"
            throw IllegalStateException(message)
        }
        val choices = root.optJSONArray("choices")
            ?: throw IllegalStateException("AI 未返回 choices 候选内容，请重试")
        if (choices.length() == 0) {
            throw IllegalStateException("AI 返回为空，请调整输入或更换模型后重试")
        }
        val firstChoice = choices.getJSONObject(0)
        val messageObj = firstChoice.optJSONObject("message")
            ?: throw IllegalStateException("AI 响应缺少 message 字段")

        val rawContent: String = when (val contentValue = messageObj.opt("content")) {
            is String -> contentValue
            is JSONArray -> buildString {
                for (i in 0 until contentValue.length()) {
                    val block = contentValue.optJSONObject(i) ?: continue
                    val text = block.optString("text").orEmpty()
                    if (text.isNotBlank()) {
                        if (isNotEmpty()) append("\n")
                        append(text)
                    }
                }
            }
            else -> messageObj.optString("content").orEmpty()
        }

        val stripped = rawContent.replace(THINK_TAG_REGEX, "").trim()
        val finalText = stripped.ifBlank { rawContent.trim() }
        if (finalText.isBlank()) {
            throw IllegalStateException("AI 未生成文本内容，请重试")
        }
        return finalText
    }

    private val THINK_TAG_REGEX = Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE)

    /**
     * Strictly parses structured meal JSON (including macros and full-spectrum 26 micronutrients/fatty acids).
     */
    fun parseMealAnalysis(modelText: String): MealAnalysisResult {
        val cleaned = extractJsonObjectText(modelText)
        val json = JSONObject(cleaned)

        val comment = json.optString("comment")
            .ifBlank { json.optString("summary") }
            .ifBlank { "已为你估算这份餐食的热量、宏量与全谱系微量营养素，点击数值可微调后确认入账。" }
            .trim()

        val itemsArray: JSONArray = when {
            json.has("items") && json.optJSONArray("items") != null -> json.getJSONArray("items")
            json.has("foods") && json.optJSONArray("foods") != null -> json.getJSONArray("foods")
            json.has("name") -> JSONArray().put(json)
            else -> JSONArray()
        }

        val parsedItems = buildList {
            for (i in 0 until itemsArray.length()) {
                val obj = itemsArray.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim().ifBlank { "未命名食物" }
                val grams = obj.optDouble("grams", 100.0).takeIf { !it.isNaN() && it > 0 } ?: 100.0
                val carbs = obj.optDouble("carbs", 0.0).takeIf { !it.isNaN() && it >= 0 } ?: 0.0
                val protein = obj.optDouble("protein", 0.0).takeIf { !it.isNaN() && it >= 0 } ?: 0.0
                val fat = obj.optDouble("fat", 0.0).takeIf { !it.isNaN() && it >= 0 } ?: 0.0
                val rawCalories = obj.optDouble("calories", Double.NaN)
                val calories = if (!rawCalories.isNaN() && rawCalories >= 0) {
                    rawCalories.roundToInt()
                } else {
                    (carbs * 4.0 + protein * 4.0 + fat * 9.0).roundToInt()
                }

                add(
                    ParsedFoodItem(
                        name = name,
                        grams = roundOneDecimal(grams),
                        calories = calories.coerceAtLeast(0),
                        carbs = roundOneDecimal(carbs),
                        protein = roundOneDecimal(protein),
                        fat = roundOneDecimal(fat),
                        fiberGrams = readFloat(obj, "fiberGrams", "fiber"),
                        sugarGrams = readFloat(obj, "sugarGrams", "sugar"),
                        saturatedFatG = readDouble(obj, "saturatedFatG", "saturatedFat"),
                        transFatG = readDouble(obj, "transFatG", "transFat"),
                        monounsaturatedFatG = readDouble(obj, "monounsaturatedFatG", "monounsaturatedFat"),
                        polyunsaturatedFatG = readDouble(obj, "polyunsaturatedFatG", "polyunsaturatedFat"),
                        omega3Mg = readDouble(obj, "omega3Mg", "omega3"),
                        cholesterolMg = readDouble(obj, "cholesterolMg", "cholesterol"),
                        sodiumMg = readFloat(obj, "sodiumMg", "sodium"),
                        potassiumMg = readFloat(obj, "potassiumMg", "potassium"),
                        calciumMg = readFloat(obj, "calciumMg", "calcium"),
                        ironMg = readFloat(obj, "ironMg", "iron"),
                        magnesiumMg = readDouble(obj, "magnesiumMg", "magnesium"),
                        zincMg = readDouble(obj, "zincMg", "zinc"),
                        phosphorusMg = readDouble(obj, "phosphorusMg", "phosphorus"),
                        seleniumMcg = readDouble(obj, "seleniumMcg", "selenium"),
                        vitaminAMcg = readFloat(obj, "vitaminAMcg", "vitaminA", "vitamin_a"),
                        vitaminB1Mg = readDouble(obj, "vitaminB1Mg", "vitaminB1", "thiaminMg"),
                        vitaminB2Mg = readDouble(obj, "vitaminB2Mg", "vitaminB2", "riboflavinMg"),
                        vitaminB6Mg = readDouble(obj, "vitaminB6Mg", "vitaminB6"),
                        vitaminB12Mcg = readDouble(obj, "vitaminB12Mcg", "vitaminB12"),
                        folateMcg = readDouble(obj, "folateMcg", "folate", "vitaminB9Mcg"),
                        vitaminCMg = readFloat(obj, "vitaminCMg", "vitaminC", "vitamin_c"),
                        vitaminDMcg = readFloat(obj, "vitaminDMcg", "vitaminD", "vitamin_d"),
                        vitaminEMg = readDouble(obj, "vitaminEMg", "vitaminE"),
                        vitaminKMcg = readDouble(obj, "vitaminKMcg", "vitaminK")
                    )
                )
            }
        }

        if (parsedItems.isEmpty()) {
            throw IllegalStateException("未能从回复中识别到具体食物，请补充菜名或更清晰的照片。")
        }

        return MealAnalysisResult(
            comment = comment,
            items = parsedItems
        )
    }

    /**
     * Strictly parses structured Nutrition Facts packaging label JSON (including full-spectrum nutrients).
     */
    fun parseNutritionLabel(modelText: String): ParsedNutritionLabel {
        val cleaned = extractJsonObjectText(modelText)
        val obj = JSONObject(cleaned)

        val rawName = obj.optString("productName")
            .ifBlank { obj.optString("name") }
            .trim()
        val productName = if (rawName.equals("null", ignoreCase = true)) "" else rawName

        val servingAmount = obj.optDouble("servingAmount", Double.NaN)
            .takeIf { !it.isNaN() && it > 0.0 }
            ?: obj.optDouble("servingGrams", 100.0).takeIf { !it.isNaN() && it > 0.0 }
            ?: 100.0

        val rawServingUnit = obj.optString("servingUnit", "g").trim().lowercase()
        val servingUnit = when {
            rawServingUnit.contains("ml") || rawServingUnit.contains("毫升") -> "ml"
            rawServingUnit.contains("oz") || rawServingUnit.contains("盎司") -> "oz"
            else -> "g"
        }

        val rawEnergyUnit = obj.optString("energyUnit", "kcal").trim().lowercase()
        val energyUnit = when {
            rawEnergyUnit.contains("kj") || rawEnergyUnit.contains("千焦") -> "kJ"
            else -> "kcal"
        }

        val energyValue = obj.optDouble("energyValue", Double.NaN)
            .takeIf { !it.isNaN() && it >= 0.0 }
            ?: obj.optDouble("calories", 0.0).takeIf { !it.isNaN() && it >= 0.0 }
            ?: 0.0

        val carbs = obj.optDouble("carbs", 0.0).takeIf { !it.isNaN() && it >= 0.0 } ?: 0.0
        val protein = obj.optDouble("protein", 0.0).takeIf { !it.isNaN() && it >= 0.0 } ?: 0.0
        val fat = obj.optDouble("fat", 0.0).takeIf { !it.isNaN() && it >= 0.0 } ?: 0.0

        return ParsedNutritionLabel(
            productName = productName,
            servingAmount = roundOneDecimal(servingAmount),
            servingUnit = servingUnit,
            energyValue = roundOneDecimal(energyValue),
            energyUnit = energyUnit,
            carbs = roundOneDecimal(carbs),
            protein = roundOneDecimal(protein),
            fat = roundOneDecimal(fat),
            fiberGrams = readFloat(obj, "fiberGrams", "fiber"),
            sugarGrams = readFloat(obj, "sugarGrams", "sugar"),
            saturatedFatG = readDouble(obj, "saturatedFatG", "saturatedFat"),
            transFatG = readDouble(obj, "transFatG", "transFat"),
            monounsaturatedFatG = readDouble(obj, "monounsaturatedFatG", "monounsaturatedFat"),
            polyunsaturatedFatG = readDouble(obj, "polyunsaturatedFatG", "polyunsaturatedFat"),
            omega3Mg = readDouble(obj, "omega3Mg", "omega3"),
            cholesterolMg = readDouble(obj, "cholesterolMg", "cholesterol"),
            sodiumMg = readFloat(obj, "sodiumMg", "sodium"),
            potassiumMg = readFloat(obj, "potassiumMg", "potassium"),
            calciumMg = readFloat(obj, "calciumMg", "calcium"),
            ironMg = readFloat(obj, "ironMg", "iron"),
            magnesiumMg = readDouble(obj, "magnesiumMg", "magnesium"),
            zincMg = readDouble(obj, "zincMg", "zinc"),
            phosphorusMg = readDouble(obj, "phosphorusMg", "phosphorus"),
            seleniumMcg = readDouble(obj, "seleniumMcg", "selenium"),
            vitaminAMcg = readFloat(obj, "vitaminAMcg", "vitaminA", "vitamin_a"),
            vitaminB1Mg = readDouble(obj, "vitaminB1Mg", "vitaminB1", "thiaminMg"),
            vitaminB2Mg = readDouble(obj, "vitaminB2Mg", "vitaminB2", "riboflavinMg"),
            vitaminB6Mg = readDouble(obj, "vitaminB6Mg", "vitaminB6"),
            vitaminB12Mcg = readDouble(obj, "vitaminB12Mcg", "vitaminB12"),
            folateMcg = readDouble(obj, "folateMcg", "folate", "vitaminB9Mcg"),
            vitaminCMg = readFloat(obj, "vitaminCMg", "vitaminC", "vitamin_c"),
            vitaminDMcg = readFloat(obj, "vitaminDMcg", "vitaminD", "vitamin_d"),
            vitaminEMg = readDouble(obj, "vitaminEMg", "vitaminE"),
            vitaminKMcg = readDouble(obj, "vitaminKMcg", "vitaminK")
        )
    }

    private fun readFloat(obj: JSONObject, vararg keys: String): Float {
        for (key in keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                val v = obj.optDouble(key, Double.NaN)
                if (!v.isNaN() && v >= 0.0) {
                    return (((v * 10.0).roundToInt()) / 10.0).toFloat()
                }
            }
        }
        return 0f
    }

    private fun readDouble(obj: JSONObject, vararg keys: String): Double {
        for (key in keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                val v = obj.optDouble(key, Double.NaN)
                if (!v.isNaN() && v >= 0.0) {
                    return ((v * 100.0).roundToInt()) / 100.0
                }
            }
        }
        return 0.0
    }

    private fun extractJsonObjectText(raw: String): String {
        val trimmed = raw.trim()
        val fenceRegex = Regex("```(?:json)?\\s*(\\{[\\s\\S]*?\\})\\s*```", RegexOption.IGNORE_CASE)
        val fencedMatch = fenceRegex.find(trimmed)
        if (fencedMatch != null) {
            return fencedMatch.groupValues[1].trim()
        }
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1)
        }
        throw IllegalStateException("AI 返回格式非标准 JSON，无法解析饮食数值")
    }

    private fun roundOneDecimal(value: Double): Double = (value * 10.0).roundToInt() / 10.0
}
