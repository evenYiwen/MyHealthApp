package com.example.myhealthapp.data.remote

import com.example.myhealthapp.util.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class GeminiApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build(),
    private val delayFn: suspend (Long) -> Unit = { delay(it) }
) {

    companion object {
        const val DEFAULT_MODEL_NAME = "gemini-3.8-flash-lite"
        val HTTP_503_RETRY_DELAYS_MS = listOf(1500L, 3000L)
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun resolveModelId(rawModel: String): String {
            val trimmed = rawModel.trim().removePrefix("models/").trim()
            if (trimmed.isBlank()) return DEFAULT_MODEL_NAME
            val normalized = trimmed.lowercase()
            return when {
                normalized == "4 hydrogen" ||
                    normalized == "4-hydrogen" ||
                    normalized == "4hydrogen" ||
                    normalized.startsWith("4 hydrogen") -> "gemini-4-hydrogen"
                else -> trimmed
            }
        }

        fun buildEndpointUrl(modelName: String): String {
            val resolvedId = resolveModelId(modelName)
            return "https://generativelanguage.googleapis.com/v1beta/models/$resolvedId:generateContent"
        }
    }

    suspend fun generateDailyCoachAdvice(
        apiKey: String,
        context: DailyCoachContext,
        modelName: String = DEFAULT_MODEL_NAME,
        outputLanguage: AppLanguage = AppLanguage.resolveEffectiveLanguage()
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("请先在「趋势与设置」页填写 Gemini API Key")
            )
        }

        val mealsText = if (context.mealNamesSummary.isEmpty()) {
            "今日尚未记录饮食"
        } else {
            context.mealNamesSummary.joinToString("、")
        }
        val sourceLabel = if (context.isFromGarmin) "Garmin Personal Data API 实时同步" else "手动/本地记录"
        val rhrLine = context.restingHeartRateBpm?.let { "${it} bpm" } ?: "暂无数据"
        val totalBurnLine = if (context.totalBurnKcal > 0) "，总消耗 ${context.totalBurnKcal} kcal" else ""
        val sleepLine = if (context.sleepMinutes > 0) {
            "${context.sleepMinutes / 60} 小时 ${context.sleepMinutes % 60} 分钟"
        } else {
            "${context.sleepHours} 小时"
        }

        val prompt = buildString {
            appendLine("你是一位温暖、专业、接地气的私人 AI 健康教练。请根据用户今日数据，直接给出 2～3 句简短、口语化、立刻可执行的今日饮食与恢复建议。")
            appendLine("要求：")
            appendLine("1. 不要使用 Markdown 标题、项目符号或编号，直接输出自然段落。")
            appendLine("2. 重点指出当前热量/蛋白质缺口或超标情况，并结合步数、消耗、睡眠以及静息心率（判断恢复状态）给出具体动作建议。")
            appendLine("3. 总字数控制在 60～130 字以内。")
            appendLine()
            appendLine("【用户今日健康数据 (${context.date}) · 体征来源：$sourceLabel】")
            appendLine("- 个人目标/备注：${context.personalNote.ifBlank { "保持健康生活习惯" }}")
            appendLine("- 今日已摄入热量：${context.consumedCalories} kcal（目标 ${context.targetCalories} kcal）")
            appendLine("- 三大营养素：碳水 ${context.consumedCarbs}g（参考目标 ${context.targetCarbs}g）、蛋白质 ${context.consumedProtein}g（目标 ${context.targetProtein}g）、脂肪 ${context.consumedFat}g（参考目标 ${context.targetFat}g）")
            appendLine("- 今日已记录食物：$mealsText")
            appendLine("- 今日活动消耗：${context.activeBurnKcal} kcal$totalBurnLine")
            appendLine("- 今日步数：${context.steps} 步")
            appendLine("- 昨晚睡眠：$sleepLine")
            appendLine("- 静息心率：$rhrLine")
            context.bodyBattery?.let { appendLine("- 身体电量 (Body Battery)：$it / 100") }
            context.hrvMs?.let { hrv ->
                val statusSuffix = context.hrvStatus?.let { "（状态：$it）" } ?: ""
                appendLine("- 昨晚 HRV 均值：$hrv ms$statusSuffix")
            }
            appendLine()
            appendLine(AppLanguage.aiOutputLanguageConstraint(outputLanguage))
        }

        val requestJson = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.7)
                    put("maxOutputTokens", 1024)
                    put("thinkingConfig", buildZeroThinkingConfig())
                }
            )
        }

        runCatching {
            val responseBody = executePostWithThinkingFallback(apiKey, modelName, requestJson)
            GeminiResponseParser.extractCandidateText(responseBody)
        }
    }

    /**
     * Generates a 4-section structured AI Period Health & Nutrition Review in the active app language.
     * Only valid recorded days are packaged; HTTP 503 triggers up to 2 exponential backoff retries (1.5s, 3s).
     */
    suspend fun generatePeriodHealthReview(
        apiKey: String,
        context: PeriodReviewContext,
        modelName: String = DEFAULT_MODEL_NAME,
        outputLanguage: AppLanguage = AppLanguage.resolveEffectiveLanguage()
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("请先在「趋势与设置」页填写 Gemini API Key")
            )
        }
        if (context.validDietDays == 0 && context.validActivityDays == 0) {
            return@withContext Result.failure(
                IllegalArgumentException("所选日期区间内暂无有效的饮食或体征记录，请先核对日期范围")
            )
        }

        fun fmt1(v: Double): String = String.format(Locale.US, "%.1f", v)
        fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)

        val m = context.avgMicros
        val sleepAvgText = if (context.avgSleepMinutes > 0) {
            "${context.avgSleepMinutes / 60}小时${context.avgSleepMinutes % 60}分"
        } else "暂无数据"
        val rhrAvgText = context.avgRestingHrBpm?.let { "$it bpm" } ?: "暂无数据"
        val sectionTitles = AppLanguage.periodReviewSectionTitles(outputLanguage)

        val prompt = buildString {
            appendLine("你是一位资深运动营养师与恢复生理学专家。请基于用户所选周期内【有实际记录的有效日期】数据，输出一份深度、专业、可执行的周期复盘报告。")
            appendLine()
            appendLine("严格按以下四个清晰小节输出（保留小节编号与标题，每节用简洁要点展开，数据引用要精准）：")
            appendLine(sectionTitles[0])
            appendLine("对比日均摄入热量、Garmin/体征活动消耗与总消耗，评估当前热量缺口或盈余是否契合用户的个人目标与体能状态。")
            appendLine(sectionTitles[1])
            appendLine("分析蛋白质、碳水、脂肪配比及膳食纤维、脂肪酸结构（饱和脂肪/Omega-3等）、8项矿物质与10项维生素的周期日均水平，明确指出连续偏低存在缺口或偏高超标的营养素及潜在影响。")
            appendLine(sectionTitles[2])
            appendLine("结合周期日均步数、活动消耗、睡眠时长及静息心率（含身体电量/HRV如有）走势，判断身体恢复是否跟得上当前运动负荷。")
            appendLine(sectionTitles[3])
            appendLine("给出恰好 3 条具体到食物种类/份量与作息动作的可落地执行建议。")
            appendLine()
            appendLine("=== 周期概览（${context.startDate} 至 ${context.endDate}，共 ${context.totalRangeDays} 天）===")
            appendLine("- 用户个人目标/备注：${context.personalNote.ifBlank { "均衡营养与体能恢复" }}")
            appendLine("- 每日营养目标：热量 ${context.targetCalories} kcal | 蛋白质 ${context.targetProteinG}g | 碳水 ${context.targetCarbsG}g | 脂肪 ${context.targetFatG}g")
            appendLine("- 有效饮食记录天数：${context.validDietDays} 天 | 有效体征记录天数：${context.validActivityDays} 天")
            if (context.validDietDays > 0) {
                appendLine("- 有效日均摄入：热量 ${context.avgCalories} kcal | 蛋白质 ${fmt1(context.avgProteinG)}g | 碳水 ${fmt1(context.avgCarbsG)}g | 脂肪 ${fmt1(context.avgFatG)}g")
                appendLine("- 有效日均碳水细分与脂肪酸：膳食纤维 ${fmt1(m.fiberGrams.toDouble())}g(参考25g) | 糖 ${fmt1(m.sugarGrams.toDouble())}g | 饱和脂肪 ${fmt1(m.saturatedFatG)}g | 反式脂肪 ${fmt2(m.transFatG)}g | 单不饱和 ${fmt1(m.monounsaturatedFatG)}g | 多不饱和 ${fmt1(m.polyunsaturatedFatG)}g | Omega-3 ${fmt1(m.omega3Mg)}mg(参考1100mg) | 胆固醇 ${fmt1(m.cholesterolMg)}mg")
                appendLine("- 有效日均矿物质：钠 ${fmt1(m.sodiumMg.toDouble())}mg(上限2300) | 钾 ${fmt1(m.potassiumMg.toDouble())}mg(参考3500) | 钙 ${fmt1(m.calciumMg.toDouble())}mg(参考1000) | 铁 ${fmt1(m.ironMg.toDouble())}mg(参考18) | 镁 ${fmt1(m.magnesiumMg)}mg(参考330) | 锌 ${fmt2(m.zincMg)}mg(参考11) | 磷 ${fmt1(m.phosphorusMg)}mg(参考700) | 硒 ${fmt1(m.seleniumMcg)}mcg(参考60)")
                appendLine("- 有效日均维生素：维A ${fmt1(m.vitaminAMcg.toDouble())}mcg(参考800) | 维B1 ${fmt2(m.vitaminB1Mg)}mg(参考1.3) | 维B2 ${fmt2(m.vitaminB2Mg)}mg(参考1.3) | 维B6 ${fmt2(m.vitaminB6Mg)}mg(参考1.4) | 维B12 ${fmt2(m.vitaminB12Mcg)}mcg(参考2.4) | 叶酸 ${fmt1(m.folateMcg)}mcg(参考400) | 维C ${fmt1(m.vitaminCMg.toDouble())}mg(参考100) | 维D ${fmt1(m.vitaminDMcg.toDouble())}mcg(参考15) | 维E ${fmt1(m.vitaminEMg)}mg(参考14) | 维K ${fmt1(m.vitaminKMcg)}mcg(参考80)")
            }
            if (context.validActivityDays > 0) {
                appendLine("- 有效日均 Garmin/体征：步数 ${context.avgSteps} 步 | 活动消耗 ${context.avgActiveBurnKcal} kcal | 总消耗 ${context.avgTotalBurnKcal} kcal | 平均睡眠 $sleepAvgText | 静息心率 $rhrAvgText")
            }
            if (context.validDietDayDetails.isNotEmpty()) {
                appendLine()
                appendLine("=== 有效饮食记录日明细 ===")
                context.validDietDayDetails.forEach { d ->
                    appendLine("• ${d.date}：${d.calories} kcal（蛋白${fmt1(d.proteinG)}g / 碳水${fmt1(d.carbsG)}g / 脂肪${fmt1(d.fatG)}g / 纤维${fmt1(d.fiberG.toDouble())}g）[${d.foodsSummary}]")
                }
            }
            if (context.validActivityDayDetails.isNotEmpty()) {
                appendLine()
                appendLine("=== 有效 Garmin / 体征记录日明细 ===")
                context.validActivityDayDetails.forEach { a ->
                    val slp = if (a.sleepMinutes > 0) "${a.sleepMinutes / 60}h${a.sleepMinutes % 60}m" else "--"
                    val rhr = a.restingHrBpm?.let { "${it}bpm" } ?: "--"
                    val extra = buildList {
                        a.bodyBattery?.let { add("电量$it") }
                        a.hrvMs?.let { add("HRV ${it}ms") }
                    }.joinToString("/")
                    val extraStr = if (extra.isNotEmpty()) " · $extra" else ""
                    appendLine("• ${a.date}：${a.steps}步 · 活动${a.activeBurnKcal}kcal(总${a.totalBurnKcal}kcal) · 睡眠$slp · RHR $rhr$extraStr")
                }
            }
            appendLine()
            appendLine(AppLanguage.aiOutputLanguageConstraint(outputLanguage))
        }

        val requestJson = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.5)
                    put("maxOutputTokens", 3072)
                    put("thinkingConfig", buildZeroThinkingConfig())
                }
            )
        }

        runCatching {
            val responseBody = executePostWithThinkingFallback(apiKey, modelName, requestJson)
            GeminiResponseParser.extractCandidateText(responseBody)
        }
    }

    suspend fun analyzeMeal(
        apiKey: String,
        userText: String?,
        imageBase64Jpeg: String?,
        recentHistory: List<ChatTurnText> = emptyList(),
        modelName: String = DEFAULT_MODEL_NAME,
        outputLanguage: AppLanguage = AppLanguage.resolveEffectiveLanguage()
    ): Result<MealAnalysisResult> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("请先在「趋势与设置」页填写 Gemini API Key")
            )
        }
        if (userText.isNullOrBlank() && imageBase64Jpeg.isNullOrBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("请输入食物描述或上传一张食物照片")
            )
        }

        val systemInstruction = """
            你是一位专业营养师助手（全谱系营养评估标准）。用户会发送食物照片、文字描述或两者结合。
            请识别其中包含的每一种主要食物/菜品，结合标准食物成分表（USDA / 中国食物成分表）合理估算：
            - 基础信息：name(菜名)、grams(克数)、calories(热量 kcal)、carbs(碳水 g)、protein(蛋白质 g)、fat(脂肪 g)
            - 碳水细分与脂肪酸/胆固醇：fiberGrams(膳食纤维 g)、sugarGrams(糖 g)、saturatedFatG(饱和脂肪 g)、transFatG(反式脂肪 g)、monounsaturatedFatG(单不饱和脂肪 g)、polyunsaturatedFatG(多不饱和脂肪 g)、omega3Mg(Omega-3 脂肪酸 mg)、cholesterolMg(胆固醇 mg)
            - 8项矿物质：sodiumMg(钠 mg)、potassiumMg(钾 mg)、calciumMg(钙 mg)、ironMg(铁 mg)、magnesiumMg(镁 mg)、zincMg(锌 mg)、phosphorusMg(磷 mg)、seleniumMcg(硒 mcg)
            - 10项维生素：vitaminAMcg(维A mcg)、vitaminB1Mg(维B1 mg)、vitaminB2Mg(维B2 mg)、vitaminB6Mg(维B6 mg)、vitaminB12Mcg(维B12 mcg)、folateMcg(叶酸 mcg)、vitaminCMg(维C mg)、vitaminDMcg(维D mcg)、vitaminEMg(维E mg)、vitaminKMcg(维K mcg)
            若某食物几乎不含某项营养素可填 0.0。同时给出 1～2 句简短口语化的营养点评(comment)。
            ${AppLanguage.mealCommentLanguageConstraint(outputLanguage)}
            严格只返回符合 JSON Schema 的 JSON 对象，如果包含多种食物请拆分为 items 数组中的多条记录。
        """.trimIndent()

        val promptText = if (userText.isNullOrBlank()) {
            "请识别图片中的所有食物，结合食物成分表估算克数、热量、三大营养素以及全套脂肪酸、胆固醇、矿物质和维生素，返回标准 JSON。"
        } else {
            "用户描述：$userText\n请结合食物成分表估算每种食物的克数、热量、三大营养素以及全套脂肪酸、胆固醇、矿物质和维生素，返回标准 JSON。"
        }

        val userParts = JSONArray().apply {
            put(JSONObject().put("text", promptText))
            if (!imageBase64Jpeg.isNullOrBlank()) {
                val singleLineBase64 = imageBase64Jpeg.replace("\r", "").replace("\n", "").trim()
                put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject().apply {
                            put("mime_type", "image/jpeg")
                            put("data", singleLineBase64)
                        }
                    )
                )
            }
        }

        val itemSchema = buildMealItemSchema()

        val responseSchema = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put("comment", JSONObject().put("type", "STRING"))
                    put(
                        "items",
                        JSONObject().apply {
                            put("type", "ARRAY")
                            put("items", itemSchema)
                        }
                    )
                }
            )
            put("required", JSONArray(listOf("comment", "items")))
        }

        val contentsArray = buildMealContentsArray(
            recentHistory = recentHistory,
            currentUserParts = userParts
        )

        val requestJson = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstruction))
                )
            )
            put("contents", contentsArray)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.3)
                    put("responseMimeType", "application/json")
                    put("responseSchema", responseSchema)
                    put("thinkingConfig", buildZeroThinkingConfig())
                }
            )
        }

        runCatching {
            val responseBody = executePostWithThinkingFallback(apiKey, modelName, requestJson)
            val candidateText = GeminiResponseParser.extractCandidateText(responseBody)
            GeminiResponseParser.parseMealAnalysis(candidateText)
        }
    }

    suspend fun analyzeNutritionLabel(
        apiKey: String,
        imageBase64Jpeg: String,
        modelName: String = DEFAULT_MODEL_NAME
    ): Result<ParsedNutritionLabel> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("请先在「趋势与设置」页填写 Gemini API Key")
            )
        }
        if (imageBase64Jpeg.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("请拍摄或选择一张清晰的营养成分表照片")
            )
        }

        val systemInstruction = """
            你是一位精通各国食品包装营养成分表（Nutrition Facts / 中国 GB 28050 营养成分表）的 OCR 与营养数据提取专家。
            请仔细读取图片中食品包装上的营养成分表，严格按以下规则提取基准份量对应的数值并返回标准 JSON：
            1. productName：如果图片中印有产品名称，提取简明中文/英文品名；如果包装背面只拍到成分表未印品名，请返回 "未命名食品"。
            2. servingAmount & servingUnit：读取营养成分表对应的基准份量（如「每100克」-> 100, "g"；「每100毫升」或「250mL」-> "ml"；「1 oz」-> "oz"）。
            3. energyValue & energyUnit：忠实读取印出的能量数值与单位（千焦填 "kJ"，千卡/大卡/Calories 填 "kcal"）。
            4. 宏量营养素（g）：carbs（碳水化合物）、protein（蛋白质）、fat（脂肪）。
            5. 脂肪酸、胆固醇、矿物质与维生素（重要规则：包装标签上明确印出的项目如实提取并换算为指定单位；包装标签上未印出的微量元素一律填 0.0！）：
               - 碳水细分与脂肪酸：fiberGrams(膳食纤维 g)、sugarGrams(糖 g)、saturatedFatG(饱和脂肪 g)、transFatG(反式脂肪 g)、monounsaturatedFatG(单不饱和脂肪 g)、polyunsaturatedFatG(多不饱和脂肪 g)、omega3Mg(Omega-3 mg)、cholesterolMg(胆固醇 mg)
               - 矿物质：sodiumMg(钠 mg；若只印盐 Salt X g 按 1g盐≈393mg钠换算；若钠为 g 乘 1000)、potassiumMg(钾 mg)、calciumMg(钙 mg)、ironMg(铁 mg)、magnesiumMg(镁 mg)、zincMg(锌 mg)、phosphorusMg(磷 mg)、seleniumMcg(硒 mcg)
               - 维生素：vitaminAMcg(维A mcg)、vitaminB1Mg(维B1/硫胺素 mg)、vitaminB2Mg(维B2/核黄素 mg)、vitaminB6Mg(维B6 mg)、vitaminB12Mcg(维B12 mcg)、folateMcg(叶酸 mcg)、vitaminCMg(维C mg)、vitaminDMcg(维D mcg)、vitaminEMg(维E mg)、vitaminKMcg(维K mcg)
            严格只返回符合 JSON Schema 的 JSON 对象，不要包含任何解释或 Markdown 标记。
        """.trimIndent()

        val singleLineBase64 = imageBase64Jpeg.replace("\r", "").replace("\n", "").trim()
        val userParts = JSONArray().apply {
            put(
                JSONObject().put(
                    "text",
                    "请精准识别这张包装营养成分表照片中的所有数值与单位（g/ml/oz 与 kJ/kcal，未印出的微量元素填 0.0），返回标准 JSON。"
                )
            )
            put(
                JSONObject().put(
                    "inline_data",
                    JSONObject().apply {
                        put("mime_type", "image/jpeg")
                        put("data", singleLineBase64)
                    }
                )
            )
        }

        val responseSchema = buildNutritionLabelSchema()

        val requestJson = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstruction))
                )
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", userParts)
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.1)
                    put("responseMimeType", "application/json")
                    put("responseSchema", responseSchema)
                    put("thinkingConfig", buildZeroThinkingConfig())
                }
            )
        }

        runCatching {
            val responseBody = executePostWithThinkingFallback(apiKey, modelName, requestJson)
            val candidateText = GeminiResponseParser.extractCandidateText(responseBody)
            GeminiResponseParser.parseNutritionLabel(candidateText)
        }
    }

    private val modelsUnsupportedThinkingBudget = ConcurrentHashMap.newKeySet<String>()

    private val fullSpectrumNutrientKeys = listOf(
        "fiberGrams", "sugarGrams",
        "saturatedFatG", "transFatG", "monounsaturatedFatG", "polyunsaturatedFatG",
        "omega3Mg", "cholesterolMg",
        "sodiumMg", "potassiumMg", "calciumMg", "ironMg",
        "magnesiumMg", "zincMg", "phosphorusMg", "seleniumMcg",
        "vitaminAMcg", "vitaminB1Mg", "vitaminB2Mg", "vitaminB6Mg",
        "vitaminB12Mcg", "folateMcg", "vitaminCMg", "vitaminDMcg",
        "vitaminEMg", "vitaminKMcg"
    )

    private fun buildMealItemSchema(): JSONObject {
        val props = JSONObject().apply {
            put("name", JSONObject().put("type", "STRING"))
            put("grams", JSONObject().put("type", "NUMBER"))
            put("calories", JSONObject().put("type", "INTEGER"))
            put("carbs", JSONObject().put("type", "NUMBER"))
            put("protein", JSONObject().put("type", "NUMBER"))
            put("fat", JSONObject().put("type", "NUMBER"))
            fullSpectrumNutrientKeys.forEach { key ->
                put(key, JSONObject().put("type", "NUMBER"))
            }
        }
        val required = JSONArray(
            listOf("name", "grams", "calories", "carbs", "protein", "fat") + fullSpectrumNutrientKeys
        )
        return JSONObject().apply {
            put("type", "OBJECT")
            put("properties", props)
            put("required", required)
        }
    }

    private fun buildNutritionLabelSchema(): JSONObject {
        val props = JSONObject().apply {
            put("productName", JSONObject().put("type", "STRING"))
            put("servingAmount", JSONObject().put("type", "NUMBER"))
            put(
                "servingUnit",
                JSONObject().apply {
                    put("type", "STRING")
                    put("enum", JSONArray(listOf("g", "ml", "oz")))
                }
            )
            put("energyValue", JSONObject().put("type", "NUMBER"))
            put(
                "energyUnit",
                JSONObject().apply {
                    put("type", "STRING")
                    put("enum", JSONArray(listOf("kJ", "kcal")))
                }
            )
            put("carbs", JSONObject().put("type", "NUMBER"))
            put("protein", JSONObject().put("type", "NUMBER"))
            put("fat", JSONObject().put("type", "NUMBER"))
            fullSpectrumNutrientKeys.forEach { key ->
                put(key, JSONObject().put("type", "NUMBER"))
            }
        }
        val required = JSONArray(
            listOf(
                "productName", "servingAmount", "servingUnit",
                "energyValue", "energyUnit",
                "carbs", "protein", "fat"
            ) + fullSpectrumNutrientKeys
        )
        return JSONObject().apply {
            put("type", "OBJECT")
            put("properties", props)
            put("required", required)
        }
    }

    private fun buildZeroThinkingConfig(): JSONObject =
        JSONObject().put("thinkingBudget", 0)

    /**
     * Builds multi-turn contents array carrying at most the last 2 text-only dialogue rounds
     * (never attaching historical image Base64), followed by the current user turn.
     */
    internal fun buildMealContentsArray(
        recentHistory: List<ChatTurnText>,
        currentUserParts: JSONArray
    ): JSONArray {
        val contents = JSONArray()
        // Keep at most 4 messages (2 user + 2 model turns), strictly text-only and role-alternating
        val trimmedHistory = recentHistory
            .filter { it.text.isNotBlank() && (it.role == "user" || it.role == "model") }
            .takeLast(4)

        var expectedRole = "user"
        val validPairs = mutableListOf<ChatTurnText>()
        for (turn in trimmedHistory) {
            if (turn.role == expectedRole) {
                validPairs.add(turn)
                expectedRole = if (expectedRole == "user") "model" else "user"
            }
        }
        // Ensure history ends on "model" so the appended current "user" turn never duplicates role
        if (validPairs.lastOrNull()?.role == "user") {
            validPairs.removeAt(validPairs.lastIndex)
        }

        for (turn in validPairs) {
            contents.put(
                JSONObject().apply {
                    put("role", turn.role)
                    put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
                }
            )
        }

        contents.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", currentUserParts)
            }
        )
        return contents
    }

    /**
     * Sends generateContent request with thinkingConfig={"thinkingBudget": 0}.
     * - Compatibility fallback: if HTTP 400 (unsupported thinkingBudget: 0), strips thinkingConfig and retries once.
     * - Transient 503 resilience: automatically performs up to 2 exponential backoff retries (1.5s, 3s).
     */
    private suspend fun executePostWithThinkingFallback(
        apiKey: String,
        modelName: String,
        requestJson: JSONObject
    ): String {
        val resolvedModel = resolveModelId(modelName)

        if (resolvedModel in modelsUnsupportedThinkingBudget) {
            val cleanJson = stripThinkingConfig(requestJson)
            val resp = executeRawPostWith503Retry(apiKey, resolvedModel, cleanJson.toString())
            if (resp.isSuccessful) return resp.body
            throw buildHttpException(resolvedModel, resp)
        }

        val firstAttempt = executeRawPostWith503Retry(apiKey, resolvedModel, requestJson.toString())
        if (firstAttempt.isSuccessful) {
            return firstAttempt.body
        }

        if (firstAttempt.code == 400 &&
            requestJson.optJSONObject("generationConfig")?.has("thinkingConfig") == true
        ) {
            modelsUnsupportedThinkingBudget.add(resolvedModel)
            val fallbackJson = stripThinkingConfig(requestJson)
            val retryAttempt = executeRawPostWith503Retry(apiKey, resolvedModel, fallbackJson.toString())
            if (retryAttempt.isSuccessful) {
                return retryAttempt.body
            }
            throw buildHttpException(resolvedModel, retryAttempt)
        }

        throw buildHttpException(resolvedModel, firstAttempt)
    }

    private suspend fun executeRawPostWith503Retry(
        apiKey: String,
        resolvedModel: String,
        jsonBody: String
    ): RawPostResponse {
        var lastResponse = executeRawPost(apiKey, resolvedModel, jsonBody)
        var retryIndex = 0
        while (lastResponse.code == 503 && retryIndex < HTTP_503_RETRY_DELAYS_MS.size) {
            delayFn(HTTP_503_RETRY_DELAYS_MS[retryIndex])
            retryIndex++
            lastResponse = executeRawPost(apiKey, resolvedModel, jsonBody)
        }
        return lastResponse
    }

    private fun stripThinkingConfig(requestJson: JSONObject): JSONObject {
        return JSONObject(requestJson.toString()).apply {
            optJSONObject("generationConfig")?.remove("thinkingConfig")
        }
    }

    private data class RawPostResponse(
        val code: Int,
        val message: String,
        val body: String
    ) {
        val isSuccessful: Boolean get() = code in 200..299
    }

    private fun executeRawPost(
        apiKey: String,
        resolvedModel: String,
        jsonBody: String
    ): RawPostResponse {
        val request = Request.Builder()
            .url(buildEndpointUrl(resolvedModel))
            .addHeader("x-goog-api-key", apiKey.trim())
            .addHeader("Content-Type", "application/json")
            .post(jsonBody.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(request).execute().use { response ->
            return RawPostResponse(
                code = response.code,
                message = response.message,
                body = response.body?.string().orEmpty()
            )
        }
    }

    private fun buildHttpException(resolvedModel: String, resp: RawPostResponse): IOException {
        val apiError = runCatching {
            JSONObject(resp.body).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf { it.isNotBlank() }
        val rawSnippet = resp.body.replace("\n", " ").trim().take(240)
        val detail = apiError ?: rawSnippet.ifBlank { resp.message.ifBlank { "未知错误" } }
        return IOException("Gemini 识图/请求失败 [HTTP ${resp.code}] ($resolvedModel)：$detail")
    }
}
