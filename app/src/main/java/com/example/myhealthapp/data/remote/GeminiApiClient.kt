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

        val prompt = AiPromptBuilder.buildDailyCoachPrompt(context, outputLanguage)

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

        val prompt = AiPromptBuilder.buildPeriodReviewPrompt(context, outputLanguage)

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

        val systemInstruction = AiPromptBuilder.buildMealSystemInstruction(
            outputLanguage = outputLanguage,
            includeExplicitJsonShape = false
        )

        val promptText = AiPromptBuilder.buildMealUserPrompt(userText)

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

        val systemInstruction = AiPromptBuilder.buildNutritionLabelSystemInstruction(
            includeExplicitJsonShape = false
        )

        val singleLineBase64 = imageBase64Jpeg.replace("\r", "").replace("\n", "").trim()
        val userParts = JSONArray().apply {
            put(
                JSONObject().put(
                    "text",
                    AiPromptBuilder.buildNutritionLabelUserPrompt()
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
        val validPairs = AiPromptBuilder.trimAlternatingHistory(recentHistory)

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
