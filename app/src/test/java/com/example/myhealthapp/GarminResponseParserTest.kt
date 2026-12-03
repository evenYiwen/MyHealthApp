package com.example.myhealthapp

import com.example.myhealthapp.data.remote.GarminApiClient
import com.example.myhealthapp.data.remote.GarminResponseParser
import com.example.myhealthapp.data.remote.GarminServerRegion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class GarminResponseParserTest {

    @Test
    fun parseTokenResponse_extractsJsonAndPlainTextJwt() {
        val jsonRaw = """
            {
              "access_token": "eyJhbGciOiJSUzI1NiJ9.sample.token",
              "expires_in": 3600
            }
        """.trimIndent()
        val parsedJson = GarminResponseParser.parseTokenResponse(jsonRaw)
        assertEquals("eyJhbGciOiJSUzI1NiJ9.sample.token", parsedJson.accessToken)
        assertEquals(3600L, parsedJson.expiresInSeconds)

        val jwtRaw = "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMifQ.sig"
        val parsedJwt = GarminResponseParser.parseTokenResponse("  $jwtRaw  ")
        assertEquals(jwtRaw, parsedJwt.accessToken)
    }

    @Test
    fun parseUserSummary_extractsStepsCaloriesAndRestingHr() {
        val raw = """
            {
              "calendarDate": "2026-12-01",
              "totalSteps": 9420,
              "activeKilocalories": 485,
              "totalKilocalories": 2065,
              "bmrKilocalories": 1580,
              "restingHeartRate": 53,
              "bodyBatteryMostRecentValue": 68
            }
        """.trimIndent()

        val parsed = GarminResponseParser.parseUserSummary(raw, todayDateIso = "2026-12-01")
        assertEquals(9420, parsed.steps)
        assertEquals(485, parsed.activeBurnKcal)
        assertEquals(2065, parsed.totalBurnKcal)
        assertEquals(53, parsed.restingHeartRateBpm)
        assertEquals(68, parsed.fallbackBodyBattery)
    }

    @Test
    fun parseDailySleep_extractsDailySleepDtoSleepTimeSeconds() {
        val raw = """
            {
              "dailySleepDTO": {
                "calendarDate": "2026-12-01",
                "sleepTimeSeconds": 26700,
                "deepSleepSeconds": 5400,
                "lightSleepSeconds": 15900,
                "remSleepSeconds": 5400
              }
            }
        """.trimIndent()

        val parsed = GarminResponseParser.parseDailySleep(raw)
        assertEquals(445, parsed.totalMinutes) // 7h 25m
        assertEquals(7, parsed.totalMinutes / 60)
        assertEquals(25, parsed.totalMinutes % 60)
        assertEquals(7.4, parsed.sleepHours, 0.01)
    }

    @Test
    fun parseBodyBattery_extractsLatestLevelFromValuesArray() {
        val raw = """
            [
              {
                "date": "2026-12-01",
                "charged": 52,
                "drained": 31,
                "bodyBatteryValuesArray": [
                  [1796083200000, 74],
                  [1796086800000, 66],
                  [1796090400000, null]
                ]
              }
            ]
        """.trimIndent()

        val parsed = GarminResponseParser.parseBodyBattery(raw, todayDateIso = "2026-12-01")
        assertEquals(66, parsed.currentValue)
        assertEquals(52, parsed.charged)
        assertEquals(31, parsed.drained)
    }

    @Test
    fun parseHrv_extractsLastNightAvgAndTranslatesStatus() {
        val raw = """
            {
              "hrvSummary": {
                "calendarDate": "2026-12-01",
                "weeklyAvg": 61,
                "lastNightAvg": 64,
                "status": "BALANCED"
              }
            }
        """.trimIndent()

        val parsed = GarminResponseParser.parseHrv(raw)
        assertEquals(64, parsed.lastNightAvgMs)
        assertEquals("平衡", parsed.status)
    }

    @Test
    fun parseUserSummary_throwsClearMessageOnSchemaMismatch() {
        try {
            GarminResponseParser.parseUserSummary("""{"foo": "bar"}""", "2026-12-01")
            fail("Expected IllegalStateException")
        } catch (e: IllegalStateException) {
            assertTrue(e.message.orEmpty().contains("字段与预期不符"))
        }
    }

    @Test
    fun garminServerRegion_dynamicallyBuildsGlobalAndChinaEndpointsAcrossFullChain() {
        val globalBase = GarminApiClient.resolveBaseUrl(GarminServerRegion.GLOBAL)
        val chinaBase = GarminApiClient.resolveBaseUrl(GarminServerRegion.CHINA)

        assertEquals("https://personal.connectapi.garmin.com", globalBase)
        assertEquals("https://personal.connectapi.garmin.cn", chinaBase)

        assertEquals(
            "https://personal.connectapi.garmin.com/personalapitoken-service/personal-api/personal-api-key/token",
            GarminApiClient.buildTokenUrl(globalBase)
        )
        assertEquals(
            "https://personal.connectapi.garmin.cn/personalapitoken-service/personal-api/personal-api-key/token",
            GarminApiClient.buildTokenUrl(chinaBase)
        )

        val chinaSummary = GarminApiClient.buildSummaryCandidateUrls(chinaBase, "2026-12-03")
        assertEquals(
            "https://personal.connectapi.garmin.cn/usersummary-service/usersummary/daily?date=2026-12-03",
            chinaSummary[0]
        )

        val chinaSleep = GarminApiClient.buildSleepCandidateUrls(chinaBase, "2026-12-03")
        assertEquals(
            "https://personal.connectapi.garmin.cn/sleep-service/sleep/dailySleep?date=2026-12-03",
            chinaSleep[0]
        )

        val chinaBb = GarminApiClient.buildBodyBatteryCandidateUrls(chinaBase, "2026-12-03")
        assertEquals(
            "https://personal.connectapi.garmin.cn/wellness-service/wellness/bodyBattery/reports/daily?startDate=2026-12-03&endDate=2026-12-03",
            chinaBb[0]
        )

        val chinaHrv = GarminApiClient.buildHrvCandidateUrls(chinaBase, "2026-12-03", "2026-12-02")
        assertEquals(
            "https://personal.connectapi.garmin.cn/hrv-service/hrv/2026-12-03",
            chinaHrv[0]
        )
        assertEquals(
            "https://personal.connectapi.garmin.cn/hrv-service/hrv/2026-12-02",
            chinaHrv[1]
        )
    }
}
