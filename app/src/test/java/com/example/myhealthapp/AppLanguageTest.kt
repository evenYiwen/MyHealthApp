package com.example.myhealthapp

import androidx.core.os.LocaleListCompat
import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.data.remote.DailyCoachContext
import com.example.myhealthapp.data.remote.GeminiApiClient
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AppLanguageTest {

    @Test
    fun fromTag_resolvesAllSupportedLanguagesAndFallbacks() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(""))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en-US"))
        assertEquals(AppLanguage.SIMPLIFIED_CHINESE, AppLanguage.fromTag("zh-CN"))
        assertEquals(AppLanguage.SIMPLIFIED_CHINESE, AppLanguage.fromTag("zh"))
        assertEquals(AppLanguage.TRADITIONAL_CHINESE, AppLanguage.fromTag("zh-TW"))
        assertEquals(AppLanguage.TRADITIONAL_CHINESE, AppLanguage.fromTag("zh-HK"))
        assertEquals(AppLanguage.TRADITIONAL_CHINESE, AppLanguage.fromTag("zh-Hant-TW"))
        assertEquals(AppLanguage.JAPANESE, AppLanguage.fromTag("ja"))
        assertEquals(AppLanguage.JAPANESE, AppLanguage.fromTag("ja-JP"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("fr"))
    }

    @Test
    fun resolveConcreteLocale_mapsLocalesAndDefaultsOthersToEnglish() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.resolveConcreteLocale(Locale.US))
        assertEquals(AppLanguage.SIMPLIFIED_CHINESE, AppLanguage.resolveConcreteLocale(Locale.SIMPLIFIED_CHINESE))
        assertEquals(AppLanguage.TRADITIONAL_CHINESE, AppLanguage.resolveConcreteLocale(Locale.TRADITIONAL_CHINESE))
        val hkLocale = Locale.Builder().setLanguage("zh").setRegion("HK").build()
        assertEquals(AppLanguage.TRADITIONAL_CHINESE, AppLanguage.resolveConcreteLocale(hkLocale))
        assertEquals(AppLanguage.JAPANESE, AppLanguage.resolveConcreteLocale(Locale.JAPAN))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.resolveConcreteLocale(Locale.FRANCE))
    }

    @Test
    fun resolveEffectiveLanguage_respectsExplicitAppLocalesOrSystemFallback() {
        assertEquals(
            AppLanguage.JAPANESE,
            AppLanguage.resolveEffectiveLanguage(
                appLocales = LocaleListCompat.create(Locale.JAPAN),
                systemLocale = Locale.US
            )
        )
        assertEquals(
            AppLanguage.TRADITIONAL_CHINESE,
            AppLanguage.resolveEffectiveLanguage(
                appLocales = LocaleListCompat.getEmptyLocaleList(),
                systemLocale = Locale.TRADITIONAL_CHINESE
            )
        )
    }

    @Test
    fun generateDailyCoachAdvice_injectsOutputLanguageConstraintForAllFourLanguages() = runBlocking {
        val coachContext = DailyCoachContext(
            date = "2026-12-07",
            consumedCalories = 1450,
            targetCalories = 1800,
            consumedCarbs = 150.0,
            targetCarbs = 180,
            consumedProtein = 105.0,
            targetProtein = 120,
            consumedFat = 48.0,
            targetFat = 60,
            activeBurnKcal = 420,
            totalBurnKcal = 2010,
            steps = 8600,
            sleepHours = 7.5,
            sleepMinutes = 450,
            restingHeartRateBpm = 56,
            bodyBattery = 78,
            hrvMs = 62,
            hrvStatus = "BALANCED",
            isFromGarmin = true,
            personalNote = "Fat loss",
            mealNamesSummary = listOf("Salmon", "Purple Rice")
        )

        val languages = listOf(
            AppLanguage.ENGLISH,
            AppLanguage.SIMPLIFIED_CHINESE,
            AppLanguage.TRADITIONAL_CHINESE,
            AppLanguage.JAPANESE
        )

        languages.forEach { lang ->
            var capturedBody = ""
            val client = createCapturingGeminiClient(
                replyText = "Sample coach advice.",
                onRequestBody = { capturedBody = it }
            )

            val result = client.generateDailyCoachAdvice(
                apiKey = "test-key",
                context = coachContext,
                modelName = "gemini-3.8-flash-lite",
                outputLanguage = lang
            )

            assertTrue(result.isSuccess)
            assertTrue(
                "Expected language constraint for $lang in request body",
                capturedBody.contains(AppLanguage.aiOutputLanguageConstraint(lang))
            )
        }
    }

    @Test
    fun generatePeriodHealthReview_injectsLocalizedSectionTitlesAndLanguageConstraint() = runBlocking {
        val periodContext = PeriodReviewContext(
            startDate = "2026-12-01",
            endDate = "2026-12-07",
            totalRangeDays = 7,
            validDietDays = 5,
            validActivityDays = 7,
            targetCalories = 1800,
            targetProteinG = 120,
            targetCarbsG = 180,
            targetFatG = 60,
            personalNote = "Fat loss",
            avgCalories = 1710,
            avgProteinG = 115.0,
            avgCarbsG = 160.0,
            avgFatG = 58.0,
            avgMicros = MicronutrientTotals(fiberGrams = 24f),
            avgSteps = 8400,
            avgActiveBurnKcal = 410,
            avgTotalBurnKcal = 1980,
            avgSleepMinutes = 450,
            avgRestingHrBpm = 57,
            validDietDayDetails = listOf(
                PeriodDailyDietRecord("2026-12-07", 1710, 115.0, 160.0, 58.0, 24f, "Salmon")
            ),
            validActivityDayDetails = listOf(
                PeriodDailyActivityRecord("2026-12-07", 8400, 410, 1980, 450, 57, 75, 60, true)
            )
        )

        listOf(AppLanguage.ENGLISH, AppLanguage.JAPANESE).forEach { lang ->
            var capturedBody = ""
            val client = createCapturingGeminiClient(
                replyText = "${AppLanguage.periodReviewSectionTitles(lang)[0]}\nSummary.",
                onRequestBody = { capturedBody = it }
            )

            val result = client.generatePeriodHealthReview(
                apiKey = "test-key",
                context = periodContext,
                modelName = "gemini-3.8-flash-lite",
                outputLanguage = lang
            )

            assertTrue(result.isSuccess)
            assertTrue(capturedBody.contains(AppLanguage.periodReviewSectionTitles(lang)[0]))
            assertTrue(capturedBody.contains(AppLanguage.aiOutputLanguageConstraint(lang)))
        }
    }

    @Test
    fun analyzeMeal_injectsCommentLanguageConstraintIntoSystemInstruction() = runBlocking {
        val mealReplyJson = """
            {
              "comment": "Balanced high-protein meal.",
              "items": [
                {
                  "name": "Grilled Salmon",
                  "grams": 150,
                  "calories": 310,
                  "carbs": 0.0,
                  "protein": 31.0,
                  "fat": 19.5
                }
              ]
            }
        """.trimIndent()

        listOf(AppLanguage.TRADITIONAL_CHINESE, AppLanguage.ENGLISH).forEach { lang ->
            var capturedBody = ""
            val client = createCapturingGeminiClient(
                replyText = mealReplyJson,
                onRequestBody = { capturedBody = it }
            )

            val result = client.analyzeMeal(
                apiKey = "test-key",
                userText = "150g grilled salmon",
                imageBase64Jpeg = null,
                modelName = "gemini-3.8-flash-lite",
                outputLanguage = lang
            )

            assertTrue(result.isSuccess)
            assertTrue(capturedBody.contains(AppLanguage.mealCommentLanguageConstraint(lang)))
        }
    }

    private fun createCapturingGeminiClient(
        replyText: String,
        onRequestBody: (String) -> Unit
    ): GeminiApiClient {
        val escaped = org.json.JSONObject.quote(replyText)
        val okJson = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "text": $escaped }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val httpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                val buffer = Buffer()
                request.body?.writeTo(buffer)
                onRequestBody(buffer.readUtf8())
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(okJson.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        return GeminiApiClient(httpClient = httpClient)
    }
}
