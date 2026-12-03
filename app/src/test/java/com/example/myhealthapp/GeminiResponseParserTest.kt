package com.example.myhealthapp

import com.example.myhealthapp.data.local.MicronutrientTotals
import com.example.myhealthapp.data.remote.ChatTurnText
import com.example.myhealthapp.data.remote.GeminiApiClient
import com.example.myhealthapp.data.remote.GeminiResponseParser
import com.example.myhealthapp.data.remote.PeriodDailyActivityRecord
import com.example.myhealthapp.data.remote.PeriodDailyDietRecord
import com.example.myhealthapp.data.remote.PeriodReviewContext
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiResponseParserTest {

    @Test
    fun parseMealAnalysis_handlesStrictJsonWithMicronutrients() {
        val raw = """
            {
              "comment": "三文鱼提供优质蛋白和维生素D，搭配紫米饭膳食纤维充足。",
              "items": [
                {
                  "name": "香煎三文鱼",
                  "grams": 160,
                  "calories": 330,
                  "carbs": 0.0,
                  "protein": 32.5,
                  "fat": 21.8,
                  "fiberGrams": 0.0,
                  "sugarGrams": 0.0,
                  "sodiumMg": 95.0,
                  "potassiumMg": 580.0,
                  "calciumMg": 20.0,
                  "ironMg": 0.8,
                  "vitaminAMcg": 24.0,
                  "vitaminCMg": 0.0,
                  "vitaminDMcg": 14.2
                },
                {
                  "name": "紫米饭",
                  "grams": 180,
                  "calories": 240,
                  "carbs": 52.0,
                  "protein": 5.2,
                  "fat": 1.1,
                  "fiberGrams": 3.6,
                  "sugarGrams": 0.8,
                  "sodiumMg": 8.0,
                  "potassiumMg": 165.0,
                  "calciumMg": 18.0,
                  "ironMg": 1.4,
                  "vitaminAMcg": 0.0,
                  "vitaminCMg": 0.0,
                  "vitaminDMcg": 0.0
                }
              ]
            }
        """.trimIndent()

        val parsed = GeminiResponseParser.parseMealAnalysis(raw)
        assertTrue(parsed.comment.contains("三文鱼"))
        assertEquals(2, parsed.items.size)

        val salmon = parsed.items[0]
        assertEquals("香煎三文鱼", salmon.name)
        assertEquals(330, salmon.calories)
        assertEquals(32.5, salmon.protein, 0.01)
        assertEquals(580.0f, salmon.potassiumMg, 0.01f)
        assertEquals(14.2f, salmon.vitaminDMcg, 0.01f)

        val rice = parsed.items[1]
        assertEquals("紫米饭", rice.name)
        assertEquals(3.6f, rice.fiberGrams, 0.01f)
        assertEquals(1.4f, rice.ironMg, 0.01f)
    }

    @Test
    fun parseMealAnalysis_defaultsMissingMicronutrientsToZero() {
        val raw = """
            好的，这是估算结果：
            ```json
            {
              "comment": "清爽高蛋白午餐！",
              "items": [
                {
                  "name": "鸡胸肉沙拉",
                  "grams": 250,
                  "calories": 285,
                  "carbs": 14.2,
                  "protein": 38.0,
                  "fat": 8.4,
                  "vitaminC": 42.5
                }
              ]
            }
            ```
        """.trimIndent()

        val parsed = GeminiResponseParser.parseMealAnalysis(raw)
        assertEquals("清爽高蛋白午餐！", parsed.comment)
        assertEquals(1, parsed.items.size)
        assertEquals(285, parsed.items[0].calories)
        assertEquals(42.5f, parsed.items[0].vitaminCMg, 0.01f)
        assertEquals(0f, parsed.items[0].sodiumMg, 0.01f)
        assertEquals(0f, parsed.items[0].vitaminDMcg, 0.01f)
    }

    @Test
    fun extractCandidateText_extractsGeminiResponse() {
        val httpBody = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "text": "今天静息心率 55bpm 恢复很好，蛋白质还差 35g，晚餐可以加一份鸡胸肉或豆腐。" }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val text = GeminiResponseParser.extractCandidateText(httpBody)
        assertTrue(text.contains("静息心率 55bpm"))
    }

    @Test
    fun parseNutritionLabel_handlesChineseKjAndMlLabel() {
        val raw = """
            {
              "productName": "无糖燕麦奶",
              "servingAmount": 100,
              "servingUnit": "ml",
              "energyValue": 198,
              "energyUnit": "kJ",
              "carbs": 6.8,
              "protein": 1.1,
              "fat": 1.6,
              "fiberGrams": 0.9,
              "sugarGrams": 0.0,
              "sodiumMg": 45,
              "potassiumMg": 0,
              "calciumMg": 120,
              "ironMg": 0,
              "vitaminAMcg": 0,
              "vitaminCMg": 0,
              "vitaminDMcg": 0.75
            }
        """.trimIndent()

        val label = GeminiResponseParser.parseNutritionLabel(raw)
        assertEquals("无糖燕麦奶", label.productName)
        assertEquals(100.0, label.servingAmount, 0.01)
        assertEquals("ml", label.servingUnit)
        assertEquals(198.0, label.energyValue, 0.01)
        assertEquals("kJ", label.energyUnit)
        assertEquals(120.0f, label.calciumMg, 0.01f)
        assertEquals(0.8f, label.vitaminDMcg, 0.01f)
    }

    @Test
    fun parseNutritionLabel_handlesOzAndKcalLabel() {
        val raw = """
            ```json
            {
              "productName": "烤扁桃仁",
              "servingAmount": 1.0,
              "servingUnit": "oz",
              "energyValue": 170,
              "energyUnit": "kcal",
              "carbs": 6.0,
              "protein": 6.0,
              "fat": 15.0,
              "fiberGrams": 3.5,
              "sugarGrams": 1.2,
              "sodiumMg": 95,
              "potassiumMg": 210,
              "calciumMg": 75,
              "ironMg": 1.1,
              "vitaminAMcg": 0,
              "vitaminCMg": 0,
              "vitaminDMcg": 0
            }
            ```
        """.trimIndent()

        val label = GeminiResponseParser.parseNutritionLabel(raw)
        assertEquals("oz", label.servingUnit)
        assertEquals("kcal", label.energyUnit)
        assertEquals(170.0, label.energyValue, 0.01)
        assertEquals(3.5f, label.fiberGrams, 0.01f)
    }

    @Test
    fun buildEndpointUrl_usesDefaultGemini38FlashLiteAndSupportsAllPresets() {
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash-lite:generateContent",
            GeminiApiClient.buildEndpointUrl("")
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent",
            GeminiApiClient.buildEndpointUrl("gemini-3.5-flash-lite")
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent",
            GeminiApiClient.buildEndpointUrl("models/gemini-3.8-flash")
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-4-hydrogen:generateContent",
            GeminiApiClient.buildEndpointUrl("4 Hydrogen")
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-4-hydrogen:generateContent",
            GeminiApiClient.buildEndpointUrl("gemini-4-hydrogen")
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.1-flash:generateContent",
            GeminiApiClient.buildEndpointUrl("gemini-3.1-flash")
        )
    }

    @Test
    fun extractCandidateText_skipsThoughtParts() {
        val httpBody = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "thought": true, "text": "Internal reasoning step..." },
                      { "text": "{\"comment\":\"营养均衡\",\"items\":[{\"name\":\"鸡蛋\",\"grams\":50,\"calories\":78,\"carbs\":0.6,\"protein\":6.3,\"fat\":5.3}]}" }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val text = GeminiResponseParser.extractCandidateText(httpBody)
        assertTrue(text.startsWith("{"))
        val parsed = GeminiResponseParser.parseMealAnalysis(text)
        assertEquals("鸡蛋", parsed.items[0].name)
    }

    @Test
    fun buildMealContentsArray_keepsAtMostTwoTextRoundsAndOnlyCurrentImage() {
        val client = GeminiApiClient()
        val history = listOf(
            ChatTurnText("user", "第1轮早餐：豆浆油条"),
            ChatTurnText("model", "已识别豆浆油条"),
            ChatTurnText("user", "第2轮午餐：牛肉面"),
            ChatTurnText("model", "已识别牛肉面"),
            ChatTurnText("user", "第3轮加餐：苹果"),
            ChatTurnText("model", "已识别苹果")
        )
        val currentParts = JSONArray().apply {
            put(JSONObject().put("text", "当前晚餐图片识别"))
            put(
                JSONObject().put(
                    "inline_data",
                    JSONObject().put("mime_type", "image/jpeg").put("data", "BASE64_CURRENT")
                )
            )
        }

        val contents = client.buildMealContentsArray(history, currentParts)
        // 2 recent rounds (4 text turns) + 1 current turn = 5
        assertEquals(5, contents.length())
        assertEquals("user", contents.getJSONObject(0).getString("role"))
        assertTrue(
            contents.getJSONObject(0).getJSONArray("parts")
                .getJSONObject(0).getString("text").contains("第2轮午餐")
        )
        // Ensure historical turns have NO inline_data
        for (idx in 0 until 4) {
            val parts = contents.getJSONObject(idx).getJSONArray("parts")
            assertEquals(1, parts.length())
            assertTrue(!parts.getJSONObject(0).has("inline_data"))
        }
        // Only the final current turn carries inline_data
        assertEquals(2, contents.getJSONObject(4).getJSONArray("parts").length())
    }

    @Test
    fun parseMealAnalysis_parsesAllFullSpectrumFattyAcidsMineralsAndVitamins() {
        val raw = """
            {
              "comment": "三文鱼牛油果碗富含单不饱和脂肪、Omega-3、硒和B族维生素。",
              "items": [
                {
                  "name": "三文鱼牛油果碗",
                  "grams": 280,
                  "calories": 520,
                  "carbs": 24.5,
                  "protein": 36.2,
                  "fat": 31.4,
                  "fiberGrams": 6.8,
                  "sugarGrams": 1.5,
                  "saturatedFatG": 5.4,
                  "transFatG": 0.0,
                  "monounsaturatedFatG": 14.8,
                  "polyunsaturatedFatG": 7.9,
                  "omega3Mg": 2450.0,
                  "cholesterolMg": 88.0,
                  "sodiumMg": 320.0,
                  "potassiumMg": 980.0,
                  "calciumMg": 42.0,
                  "ironMg": 1.9,
                  "magnesiumMg": 68.5,
                  "zincMg": 1.85,
                  "phosphorusMg": 410.0,
                  "seleniumMcg": 46.8,
                  "vitaminAMcg": 55.0,
                  "vitaminB1Mg": 0.34,
                  "vitaminB2Mg": 0.42,
                  "vitaminB6Mg": 1.15,
                  "vitaminB12Mcg": 4.8,
                  "folateMcg": 82.0,
                  "vitaminCMg": 12.0,
                  "vitaminDMcg": 15.6,
                  "vitaminEMg": 3.75,
                  "vitaminKMcg": 28.4
                }
              ]
            }
        """.trimIndent()

        val parsed = GeminiResponseParser.parseMealAnalysis(raw)
        val item = parsed.items.single()
        assertEquals(5.4, item.saturatedFatG, 0.01)
        assertEquals(14.8, item.monounsaturatedFatG, 0.01)
        assertEquals(7.9, item.polyunsaturatedFatG, 0.01)
        assertEquals(2450.0, item.omega3Mg, 0.01)
        assertEquals(88.0, item.cholesterolMg, 0.01)
        assertEquals(68.5, item.magnesiumMg, 0.01)
        assertEquals(1.85, item.zincMg, 0.001)
        assertEquals(410.0, item.phosphorusMg, 0.01)
        assertEquals(46.8, item.seleniumMcg, 0.01)
        assertEquals(0.34, item.vitaminB1Mg, 0.001)
        assertEquals(0.42, item.vitaminB2Mg, 0.001)
        assertEquals(1.15, item.vitaminB6Mg, 0.001)
        assertEquals(4.8, item.vitaminB12Mcg, 0.01)
        assertEquals(82.0, item.folateMcg, 0.01)
        assertEquals(3.75, item.vitaminEMg, 0.001)
        assertEquals(28.4, item.vitaminKMcg, 0.01)
    }

    @Test
    fun parseNutritionLabel_setsUnprintedExtendedNutrientsToZeroAndReadsPrintedOnes() {
        val raw = """
            {
              "productName": "深海鱼油高钙奶",
              "servingAmount": 250,
              "servingUnit": "ml",
              "energyValue": 650,
              "energyUnit": "kJ",
              "carbs": 12.0,
              "protein": 8.0,
              "fat": 8.5,
              "saturatedFatG": 4.2,
              "transFatG": 0.0,
              "cholesterolMg": 25.0,
              "omega3Mg": 120.0,
              "sodiumMg": 135,
              "calciumMg": 300,
              "zincMg": 1.25,
              "vitaminB2Mg": 0.28,
              "vitaminDMcg": 2.5,
              "vitaminEMg": 1.8
            }
        """.trimIndent()

        val label = GeminiResponseParser.parseNutritionLabel(raw)
        assertEquals(4.2, label.saturatedFatG, 0.01)
        assertEquals(0.0, label.transFatG, 0.01)
        assertEquals(25.0, label.cholesterolMg, 0.01)
        assertEquals(120.0, label.omega3Mg, 0.01)
        assertEquals(1.25, label.zincMg, 0.001)
        assertEquals(0.28, label.vitaminB2Mg, 0.001)
        assertEquals(1.8, label.vitaminEMg, 0.01)
        // Unprinted extended nutrients default cleanly to 0.0
        assertEquals(0.0, label.monounsaturatedFatG, 0.01)
        assertEquals(0.0, label.seleniumMcg, 0.01)
        assertEquals(0.0, label.folateMcg, 0.01)
        assertEquals(0.0, label.vitaminKMcg, 0.01)
    }

    @Test
    fun generatePeriodHealthReview_retriesHttp503With1500msAnd3000msBackoffThenSucceeds() = runBlocking {
        var callCount = 0
        val recordedDelays = mutableListOf<Long>()

        val mockHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                callCount++
                if (callCount <= 2) {
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(503)
                        .message("Service Unavailable")
                        .body("""{"error":{"message":"Model overloaded"}}""".toResponseBody("application/json".toMediaType()))
                        .build()
                } else {
                    val okJson = """
                        {
                          "candidates": [
                            {
                              "content": {
                                "parts": [
                                  { "text": "【① 能量收支与增肌/体能目标匹配度】\n达标。\n【② 三大营养素与微量元素连续缺口预警】\n镁略低。\n【③ 睡眠/静息心率与运动负荷恢复匹配度】\n恢复良好。\n【④ 下一周期 3 条具体饮食与作息调整建议】\n1. 增加深绿叶菜。" }
                                ]
                              }
                            }
                          ]
                        }
                    """.trimIndent()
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

        val client = GeminiApiClient(
            httpClient = mockHttpClient,
            delayFn = { ms -> recordedDelays.add(ms) }
        )

        val ctx = PeriodReviewContext(
            startDate = "2026-11-27",
            endDate = "2026-12-03",
            totalRangeDays = 7,
            validDietDays = 6,
            validActivityDays = 7,
            targetCalories = 1800,
            targetProteinG = 120,
            targetCarbsG = 180,
            targetFatG = 60,
            personalNote = "减脂保肌",
            avgCalories = 1720,
            avgProteinG = 118.0,
            avgCarbsG = 165.0,
            avgFatG = 56.0,
            avgMicros = MicronutrientTotals(fiberGrams = 22f, magnesiumMg = 240.0),
            avgSteps = 8900,
            avgActiveBurnKcal = 450,
            avgTotalBurnKcal = 2030,
            avgSleepMinutes = 455,
            avgRestingHrBpm = 54,
            validDietDayDetails = listOf(
                PeriodDailyDietRecord("2026-12-03", 1720, 118.0, 165.0, 56.0, 22f, "鸡胸肉、紫米饭")
            ),
            validActivityDayDetails = listOf(
                PeriodDailyActivityRecord("2026-12-03", 8900, 450, 2030, 455, 54, 72, 64, true)
            )
        )

        val result = client.generatePeriodHealthReview(
            apiKey = "test-key",
            context = ctx,
            modelName = "gemini-3.8-flash-lite"
        )

        assertTrue(result.isSuccess)
        assertEquals(3, callCount)
        assertEquals(listOf(1500L, 3000L), recordedDelays)
        assertTrue(result.getOrThrow().contains("【① 能量收支与增肌/体能目标匹配度】"))
    }
}
