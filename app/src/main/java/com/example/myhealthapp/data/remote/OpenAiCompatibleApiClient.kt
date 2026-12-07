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

class OpenAiCompatibleApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build(),
    private val delayFn: suspend (Long) -> Unit = { delay(it) }
) {

    companion object {
        val HTTP_503_RETRY_DELAYS_MS = listOf(1500L, 3000L)
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val VISION_ERROR_KEYWORDS = listOf(
            "image",
            "vision",
            "multimodal",
            "image_url",
            "does not support image",
            "unsupported content",
            "content type",
            "图片",
            "图像",
            "视觉",
            "多模态"
        )

        fun buildChatCompletionsUrl(rawBaseUrl: String): String {
            val trimmed = rawBaseUrl.trim().trimEnd('/')
            if (trimmed.isBlank()) {
                throw IllegalArgumentException("请先填写 OpenAI 兼容接口 Base URL")
            }
            if (!trimmed.startsWith("http://", ignoreCase = true) &&
                !trimmed.startsWith("https://", ignoreCase = true)
            ) {
                throw IllegalArgumentException("Base URL 必须以 http:// 或 https:// 开头")
            }
            return if (trimmed.endsWith("/chat/completions", ignoreCase = true)) {
                trimmed
            } else {
                "$trimmed/chat/completions"
            }
        }

        fun normalizeBearerToken(rawApiKey: String): String {
            val trimmed = rawApiKey.trim()
            return if (trimmed.startsWith("Bearer ", ignoreCase = true)) {
                trimmed.substring(7).trim()
            } else {
                trimmed
            }
        }
    }

    private val modelsUnsupportedResponseFormat = ConcurrentHashMap.newKeySet<String>()

    suspend fun generateDailyCoachAdvice(
        baseUrl: String,
        apiKey: String,
        modelName: String,
        context: DailyCoachContext,
        outputLanguage: AppLanguage = AppLanguage.resolveEffectiveLanguage()
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanModel = modelName.trim()
        if (normalizeBearerToken(apiKey).isBlank() || cleanModel.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("请先填写 AI API Key 与模型名称")
            )
        }

        val prompt = AiPromptBuilder.buildDailyCoachPrompt(context, outputLanguage)
        val requestJson = JSONObject().apply {
            put("model", cleanModel)
            put("temperature", 0.7)
            put("max_tokens", 1024)
            put(
                "messages",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    }
                )
            )
        }

        runCatching {
            val responseBody = executeChatCompletionsPost(
                baseUrl = baseUrl,
                apiKey = apiKey,
                modelName = cleanModel,
                requestJson = requestJson,
                hasImage = false,
                outputLanguage = outputLanguage
            )
            GeminiResponseParser.extractOpenAiChoiceContent(responseBody)
        }
    }

    suspend fun generatePeriodHealthReview(
        baseUrl: String,
        apiKey: String,
        modelName: String,
        context: PeriodReviewContext,
        outputLanguage: AppLanguage = AppLanguage.resolveEffectiveLanguage()
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanModel = modelName.trim()
        if (normalizeBearerToken(apiKey).isBlank() || cleanModel.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("请先填写 AI API Key 与模型名称")
            )
        }
        if (context.validDietDays == 0 && context.validActivityDays == 0) {
            return@withContext Result.failure(
                IllegalArgumentException("所选日期区间内暂无有效的饮食或体征记录，请先核对日期范围")
            )
        }

        val prompt = AiPromptBuilder.buildPeriodReviewPrompt(context, outputLanguage)
        val requestJson = JSONObject().apply {
            put("model", cleanModel)
            put("temperature", 0.5)
            put("max_tokens", 3072)
            put(
                "messages",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("content", prompt)
                    }
                )
            )
        }

        runCatching {
            val responseBody = executeChatCompletionsPost(
                baseUrl = baseUrl,
                apiKey = apiKey,
                modelName = cleanModel,
                requestJson = requestJson,
                hasImage = false,
                outputLanguage = outputLanguage
            )
            GeminiResponseParser.extractOpenAiChoiceContent(responseBody)
        }
    }

    suspend fun analyzeMeal(
        baseUrl: String,
        apiKey: String,
        modelName: String,
        userText: String?,
        imageBase64Jpeg: String?,
        recentHistory: List<ChatTurnText> = emptyList(),
        outputLanguage: AppLanguage = AppLanguage.resolveEffectiveLanguage()
    ): Result<MealAnalysisResult> = withContext(Dispatchers.IO) {
        val cleanModel = modelName.trim()
        if (normalizeBearerToken(apiKey).isBlank() || cleanModel.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("请先填写 AI API Key 与模型名称")
            )
        }
        if (userText.isNullOrBlank() && imageBase64Jpeg.isNullOrBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("请输入食物描述或上传一张食物照片")
            )
        }

        val systemInstruction = AiPromptBuilder.buildMealSystemInstruction(
            outputLanguage = outputLanguage,
            includeExplicitJsonShape = true
        )
        val promptText = AiPromptBuilder.buildMealUserPrompt(userText)
        val singleLineBase64 = imageBase64Jpeg
            ?.replace("\r", "")
            ?.replace("\n", "")
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        val messages = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", systemInstruction)
                }
            )
            AiPromptBuilder.trimAlternatingHistory(recentHistory).forEach { turn ->
                put(
                    JSONObject().apply {
                        put("role", if (turn.role == "model") "assistant" else "user")
                        put("content", turn.text)
                    }
                )
            }
            put(
                JSONObject().apply {
                    put("role", "user")
                    put(
                        "content",
                        if (singleLineBase64 == null) {
                            promptText
                        } else {
                            buildMultimodalContentArray(promptText, singleLineBase64)
                        }
                    )
                }
            )
        }

        val requestJson = JSONObject().apply {
            put("model", cleanModel)
            put("temperature", 0.3)
            put("messages", messages)
            put("response_format", JSONObject().put("type", "json_object"))
        }

        runCatching {
            val responseBody = executeChatCompletionsPost(
                baseUrl = baseUrl,
                apiKey = apiKey,
                modelName = cleanModel,
                requestJson = requestJson,
                hasImage = singleLineBase64 != null,
                outputLanguage = outputLanguage
            )
            val contentText = GeminiResponseParser.extractOpenAiChoiceContent(responseBody)
            GeminiResponseParser.parseMealAnalysis(contentText)
        }
    }

    suspend fun analyzeNutritionLabel(
        baseUrl: String,
        apiKey: String,
        modelName: String,
        imageBase64Jpeg: String,
        outputLanguage: AppLanguage = AppLanguage.resolveEffectiveLanguage()
    ): Result<ParsedNutritionLabel> = withContext(Dispatchers.IO) {
        val cleanModel = modelName.trim()
        if (normalizeBearerToken(apiKey).isBlank() || cleanModel.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("请先填写 AI API Key 与模型名称")
            )
        }
        val singleLineBase64 = imageBase64Jpeg.replace("\r", "").replace("\n", "").trim()
        if (singleLineBase64.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("请拍摄或选择一张清晰的营养成分表照片")
            )
        }

        val systemInstruction = AiPromptBuilder.buildNutritionLabelSystemInstruction(
            includeExplicitJsonShape = true
        )
        val promptText = AiPromptBuilder.buildNutritionLabelUserPrompt()

        val messages = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", systemInstruction)
                }
            )
            put(
                JSONObject().apply {
                    put("role", "user")
                    put("content", buildMultimodalContentArray(promptText, singleLineBase64))
                }
            )
        }

        val requestJson = JSONObject().apply {
            put("model", cleanModel)
            put("temperature", 0.1)
            put("messages", messages)
            put("response_format", JSONObject().put("type", "json_object"))
        }

        runCatching {
            val responseBody = executeChatCompletionsPost(
                baseUrl = baseUrl,
                apiKey = apiKey,
                modelName = cleanModel,
                requestJson = requestJson,
                hasImage = true,
                outputLanguage = outputLanguage
            )
            val contentText = GeminiResponseParser.extractOpenAiChoiceContent(responseBody)
            GeminiResponseParser.parseNutritionLabel(contentText)
        }
    }

    private fun buildMultimodalContentArray(
        promptText: String,
        singleLineBase64Jpeg: String
    ): JSONArray = JSONArray().apply {
        put(
            JSONObject().apply {
                put("type", "text")
                put("text", promptText)
            }
        )
        put(
            JSONObject().apply {
                put("type", "image_url")
                put(
                    "image_url",
                    JSONObject().put("url", "data:image/jpeg;base64,$singleLineBase64Jpeg")
                )
            }
        )
    }

    private suspend fun executeChatCompletionsPost(
        baseUrl: String,
        apiKey: String,
        modelName: String,
        requestJson: JSONObject,
        hasImage: Boolean,
        outputLanguage: AppLanguage
    ): String {
        val endpointUrl = buildChatCompletionsUrl(baseUrl)
        val token = normalizeBearerToken(apiKey)
        val modelKey = "${endpointUrl.lowercase(Locale.US)}|${modelName.lowercase(Locale.US)}"

        if (modelKey in modelsUnsupportedResponseFormat && requestJson.has("response_format")) {
            val cleanJson = stripResponseFormat(requestJson)
            val resp = executeRawPostWith503Retry(endpointUrl, token, cleanJson.toString())
            if (resp.isSuccessful) return resp.body
            if (resp.code == 400 && hasImage) {
                throw IOException(AppLanguage.visionUnsupportedMessage(outputLanguage))
            }
            throw buildHttpException(modelName, resp)
        }

        val firstAttempt = executeRawPostWith503Retry(endpointUrl, token, requestJson.toString())
        if (firstAttempt.isSuccessful) {
            return firstAttempt.body
        }

        if (firstAttempt.code == 400) {
            if (hasImage && mentionsVisionUnsupported(firstAttempt.body)) {
                throw IOException(AppLanguage.visionUnsupportedMessage(outputLanguage))
            }
            if (requestJson.has("response_format")) {
                modelsUnsupportedResponseFormat.add(modelKey)
                val fallbackJson = stripResponseFormat(requestJson)
                val retryAttempt = executeRawPostWith503Retry(
                    endpointUrl,
                    token,
                    fallbackJson.toString()
                )
                if (retryAttempt.isSuccessful) {
                    return retryAttempt.body
                }
                if (retryAttempt.code == 400 && hasImage) {
                    throw IOException(AppLanguage.visionUnsupportedMessage(outputLanguage))
                }
                throw buildHttpException(modelName, retryAttempt)
            }
            if (hasImage) {
                throw IOException(AppLanguage.visionUnsupportedMessage(outputLanguage))
            }
        }

        throw buildHttpException(modelName, firstAttempt)
    }

    private fun mentionsVisionUnsupported(responseBody: String): Boolean {
        val lower = responseBody.lowercase(Locale.US)
        return VISION_ERROR_KEYWORDS.any { lower.contains(it) }
    }

    private fun stripResponseFormat(requestJson: JSONObject): JSONObject =
        JSONObject(requestJson.toString()).apply {
            remove("response_format")
        }

    private suspend fun executeRawPostWith503Retry(
        endpointUrl: String,
        bearerToken: String,
        jsonBody: String
    ): RawPostResponse {
        var lastResponse = executeRawPost(endpointUrl, bearerToken, jsonBody)
        var retryIndex = 0
        while (lastResponse.code == 503 && retryIndex < HTTP_503_RETRY_DELAYS_MS.size) {
            delayFn(HTTP_503_RETRY_DELAYS_MS[retryIndex])
            retryIndex++
            lastResponse = executeRawPost(endpointUrl, bearerToken, jsonBody)
        }
        return lastResponse
    }

    private fun executeRawPost(
        endpointUrl: String,
        bearerToken: String,
        jsonBody: String
    ): RawPostResponse {
        val request = Request.Builder()
            .url(endpointUrl)
            .addHeader("Authorization", "Bearer $bearerToken")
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

    private fun buildHttpException(modelName: String, resp: RawPostResponse): IOException {
        val apiError = runCatching {
            val root = JSONObject(resp.body)
            root.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: root.optString("message").takeIf { it.isNotBlank() }
        }.getOrNull()
        val rawSnippet = resp.body.replace("\n", " ").trim().take(240)
        val detail = apiError ?: rawSnippet.ifBlank { resp.message.ifBlank { "未知错误" } }
        return IOException("AI 请求失败 [HTTP ${resp.code}] ($modelName)：$detail")
    }

    private data class RawPostResponse(
        val code: Int,
        val message: String,
        val body: String
    ) {
        val isSuccessful: Boolean get() = code in 200..299
    }
}
