package com.example.myhealthapp

import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.data.remote.ChatTurnText
import com.example.myhealthapp.data.remote.GeminiResponseParser
import com.example.myhealthapp.data.remote.OpenAiCompatibleApiClient
import com.example.myhealthapp.data.remote.PeriodDailyActivityRecord
import com.example.myhealthapp.data.remote.PeriodDailyDietRecord
import com.example.myhealthapp.data.remote.PeriodReviewContext
import com.example.myhealthapp.util.AppLanguage
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenAiCompatibleApiClientTest {

    @Test
    fun buildChatCompletionsUrl_normalizesBaseUrlsCorrectly() {
        assertEquals(
            "https://api.openai.com/v1/chat/completions",
            OpenAiCompatibleApiClient.buildChatCompletionsUrl("https://api.openai.com/v1")
        )
        assertEquals(
            "https://api.deepseek.com/v1/chat/completions",
            OpenAiCompatibleApiClient.buildChatCompletionsUrl("  https://api.deepseek.com/v1/  ")
        )
        assertEquals(
            "https://ark.cn-beijing.volces.com/api/v3/chat/completions",
            OpenAiCompatibleApiClient.buildChatCompletionsUrl("https://ark.cn-beijing.volces.com/api/v3/chat/completions")
        )
    }

    @Test
    fun normalizeBearerToken_stripsLeadingBearerPrefix() {
        assertEquals("sk-test-123", OpenAiCompatibleApiClient.normalizeBearerToken("sk-test-123"))
        assertEquals("sk-test-123", OpenAiCompatibleApiClient.normalizeBearerToken("  Bearer sk-test-123  "))
        assertEquals("sk-test-123", OpenAiCompatibleApiClient.normalizeBearerToken("bearer sk-test-123"))
    }

    @Test
    fun extractOpenAiChoiceContent_handlesStringArrayAndThinkWrapper() {
        val stringResp = """
            {
              "choices": [
                { "message": { "role": "assistant", "content": "<think>reasoning</think>\n{\"comment\":\"Great!\"}" } }
              ]
            }
        """.trimIndent()
        assertEquals("{\"comment\":\"Great!\"}", GeminiResponseParser.extractOpenAiChoiceContent(stringResp))

        val arrayResp = """
            {
              "choices": [
                {
                  "message": {
                    "role": "assistant",
                    "content": [
                      { "type": "text", "text": "Line 1" },
                      { "type": "text", "text": "Line 2" }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        assertEquals("Line 1\nLine 2", GeminiResponseParser.extractOpenAiChoiceContent(arrayResp))
    }

    @Test
    fun analyzeMeal_sendsStandardOpenAiMultimodalPayloadAndParsesChoicesJson() = runBlocking {
        var capturedUrl = ""
        var capturedAuthHeader = ""
        var capturedBody = ""

        val mealContent = """
            {
              "comment": "Balanced salmon dinner.",
              "items": [
                {
                  "name": "Grilled Salmon",
                  "grams": 160.0,
                  "calories": 330,
                  "carbs": 0.0,
                  "protein": 32.5,
                  "fat": 21.8,
                  "omega3Mg": 1850.0,
                  "vitaminDMcg": 14.2
                }
              ]
            }
        """.trimIndent()

        val httpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                capturedUrl = req.url.toString()
                capturedAuthHeader = req.header("Authorization").orEmpty()
                val buf = Buffer()
                req.body?.writeTo(buf)
                capturedBody = buf.readUtf8()

                val responseJson = JSONObject().put(
                    "choices",
                    org.json.JSONArray().put(
                        JSONObject().put(
                            "message",
                            JSONObject().put("content", mealContent)
                        )
                    )
                ).toString()

                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(responseJson.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val client = OpenAiCompatibleApiClient(httpClient = httpClient)
        val result = client.analyzeMeal(
            baseUrl = "https://api.openai.com/v1/",
            apiKey = "Bearer sk-abc123",
            modelName = "gpt-4o-mini",
            userText = "Two salmon fillets",
            imageBase64Jpeg = "AA\nBB\rCC",
            recentHistory = listOf(
                ChatTurnText(role = "user", text = "Earlier user prompt"),
                ChatTurnText(role = "model", text = "Earlier model reply")
            ),
            outputLanguage = AppLanguage.ENGLISH
        )

        assertTrue(result.isSuccess)
        assertEquals("https://api.openai.com/v1/chat/completions", capturedUrl)
        assertEquals("Bearer sk-abc123", capturedAuthHeader)

        val sentJson = JSONObject(capturedBody)
        assertEquals("gpt-4o-mini", sentJson.getString("model"))
        val messages = sentJson.getJSONArray("messages")
        // system + 2 history turns (user, assistant) + current user multimodal turn = 4
        assertEquals(4, messages.length())
        assertEquals("system", messages.getJSONObject(0).getString("role"))
        assertEquals("user", messages.getJSONObject(1).getString("role"))
        assertEquals("assistant", messages.getJSONObject(2).getString("role"))

        val currentContent = messages.getJSONObject(3).getJSONArray("content")
        assertEquals("text", currentContent.getJSONObject(0).getString("type"))
        val imagePart = currentContent.getJSONObject(1)
        assertEquals("image_url", imagePart.getString("type"))
        assertEquals(
            "data:image/jpeg;base64,AABBCC",
            imagePart.getJSONObject("image_url").getString("url")
        )

        val parsed = result.getOrThrow()
        assertEquals("Grilled Salmon", parsed.items.single().name)
        assertEquals(1850.0, parsed.items.single().omega3Mg, 0.01)
    }

    @Test
    fun analyzeMeal_returnsFriendlyVisionUnsupportedErrorOnHttp400WithImage() = runBlocking {
        val httpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(400)
                    .message("Bad Request")
                    .body("""{"error":{"message":"Model deepseek-chat does not support image_url input"}}""".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        val client = OpenAiCompatibleApiClient(httpClient = httpClient)
        val result = client.analyzeMeal(
            baseUrl = "https://api.deepseek.com/v1",
            apiKey = "sk-ds",
            modelName = "deepseek-chat",
            userText = null,
            imageBase64Jpeg = "QUJD",
            outputLanguage = AppLanguage.SIMPLIFIED_CHINESE
        )

        assertTrue(result.isFailure)
        assertEquals(
            AppLanguage.visionUnsupportedMessage(AppLanguage.SIMPLIFIED_CHINESE),
            result.exceptionOrNull()?.message
        )
    }

    @Test
    fun analyzeMeal_stripsResponseFormatAndRetriesOnGenericHttp400() = runBlocking {
        var callCount = 0
        val bodies = mutableListOf<String>()
        val mealReply = """{"comment":"OK","items":[{"name":"Oats","grams":50,"calories":190,"carbs":32,"protein":6.5,"fat":3.5}]}"""

        val httpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                callCount++
                val req = chain.request()
                val buf = Buffer()
                req.body?.writeTo(buf)
                bodies.add(buf.readUtf8())

                if (callCount == 1) {
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(400)
                        .message("Bad Request")
                        .body("""{"error":{"message":"response_format json_object is not supported"}}""".toResponseBody("application/json".toMediaType()))
                        .build()
                } else {
                    val okJson = JSONObject().put(
                        "choices",
                        org.json.JSONArray().put(
                            JSONObject().put("message", JSONObject().put("content", mealReply))
                        )
                    ).toString()
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(okJson.toResponseBody("application/json".toMediaType()))
                        .build()
                }
            }
            .build()

        val client = OpenAiCompatibleApiClient(httpClient = httpClient)
        val result = client.analyzeMeal(
            baseUrl = "https://api.anthropic.com/v1",
            apiKey = "sk-ant",
            modelName = "claude-sonnet-4-5",
            userText = "50g oats",
            imageBase64Jpeg = null,
            outputLanguage = AppLanguage.ENGLISH
        )

        assertTrue(result.isSuccess)
        assertEquals(2, callCount)
        assertTrue(JSONObject(bodies[0]).has("response_format"))
        assertFalse(JSONObject(bodies[1]).has("response_format"))
    }

    @Test
    fun generatePeriodHealthReview_retriesHttp503WithBackoff() = runBlocking {
        var callCount = 0
        val delays = mutableListOf<Long>()

        val httpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                callCount++
                if (callCount <= 2) {
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(503)
                        .message("Service Unavailable")
                        .body("""{"error":{"message":"Busy"}}""".toResponseBody("application/json".toMediaType()))
                        .build()
                } else {
                    val okJson = JSONObject().put(
                        "choices",
                        org.json.JSONArray().put(
                            JSONObject().put("message", JSONObject().put("content", "Period Review Complete"))
                        )
                    ).toString()
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(okJson.toResponseBody("application/json".toMediaType()))
                        .build()
                }
            }
            .build()

        val client = OpenAiCompatibleApiClient(
            httpClient = httpClient,
            delayFn = { delays.add(it) }
        )
        val ctx = PeriodReviewContext(
            startDate = "2026-12-01",
            endDate = "2026-12-07",
            totalRangeDays = 7,
            validDietDays = 5,
            validActivityDays = 6,
            targetCalories = 1800,
            targetProteinG = 120,
            targetCarbsG = 180,
            targetFatG = 60,
            personalNote = "Fat loss",
            avgCalories = 1700,
            avgProteinG = 118.0,
            avgCarbsG = 165.0,
            avgFatG = 55.0,
            avgMicros = MicronutrientTotals(fiberGrams = 23f),
            avgSteps = 8500,
            avgActiveBurnKcal = 420,
            avgTotalBurnKcal = 2000,
            avgSleepMinutes = 450,
            avgRestingHrBpm = 56,
            validDietDayDetails = listOf(PeriodDailyDietRecord("2026-12-07", 1700, 118.0, 165.0, 55.0, 23f, "Oats")),
            validActivityDayDetails = listOf(PeriodDailyActivityRecord("2026-12-07", 8500, 420, 2000, 450, 56, 76, 62, true))
        )

        val result = client.generatePeriodHealthReview(
            baseUrl = "https://ark.cn-beijing.volces.com/api/v3",
            apiKey = "sk-ark",
            modelName = "ep-123456",
            context = ctx,
            outputLanguage = AppLanguage.ENGLISH
        )

        assertTrue(result.isSuccess)
        assertEquals("Period Review Complete", result.getOrThrow())
        assertEquals(3, callCount)
        assertEquals(listOf(1500L, 3000L), delays)
    }
}
