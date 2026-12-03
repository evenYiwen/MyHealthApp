package com.example.myhealthapp.data.remote

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.util.Base64
import kotlin.math.roundToInt

data class ParsedGarminToken(
    val accessToken: String,
    val expiresInSeconds: Long
)

data class ParsedGarminUserSummary(
    val steps: Int,
    val activeBurnKcal: Int,
    val bmrBurnKcal: Int,
    val totalBurnKcal: Int,
    val restingHeartRateBpm: Int?,
    val fallbackBodyBattery: Int?,
    val calendarDate: String?
)

data class ParsedGarminSleep(
    val totalMinutes: Int,
    val sleepHours: Double,
    val calendarDate: String?
)

data class ParsedGarminBodyBattery(
    val currentValue: Int?,
    val charged: Int?,
    val drained: Int?,
    val calendarDate: String?
)

data class ParsedGarminHrv(
    val lastNightAvgMs: Int?,
    val weeklyAvgMs: Int?,
    val status: String?,
    val calendarDate: String?
)

object GarminResponseParser {

    /**
     * Parses OAuth2 token response from Garmin Personal API Key token exchange endpoint.
     * Supports both plain-text JWT ("eyJ...") and JSON object responses.
     */
    fun parseTokenResponse(rawResponse: String): ParsedGarminToken {
        val trimmed = rawResponse.trim()
        if (trimmed.isEmpty()) {
            throw IllegalStateException("Token 接口返回空响应")
        }

        val unquoted = trimmed.removeSurrounding("\"").trim()
        if (unquoted.startsWith("eyJ") && !unquoted.contains(' ') && !unquoted.contains('{')) {
            val expiresIn = extractJwtExpiresInSeconds(unquoted) ?: 3600L
            return ParsedGarminToken(
                accessToken = unquoted,
                expiresInSeconds = expiresIn.coerceAtLeast(120L)
            )
        }

        val root = runCatching { JSONObject(trimmed) }
            .getOrElse { throw IllegalStateException("Token 响应既非 JWT 纯文本也非合法 JSON：$trimmed") }

        val token = listOf("access_token", "token", "accessToken")
            .firstNotNullOfOrNull { key ->
                root.optString(key).trim().takeIf { it.isNotBlank() }
            }
            ?: throw IllegalStateException("Token JSON 中未找到 access_token 或 token 字段")

        val expiresIn = when {
            root.has("expires_in") -> root.optLong("expires_in", 3600L)
            root.has("expiresIn") -> root.optLong("expiresIn", 3600L)
            root.has("expires") -> root.optLong("expires", 3600L)
            token.startsWith("eyJ") -> extractJwtExpiresInSeconds(token) ?: 3600L
            else -> 3600L
        }.coerceAtLeast(120L)

        return ParsedGarminToken(
            accessToken = token,
            expiresInSeconds = expiresIn
        )
    }

    /**
     * Parses GET /usersummary-service/usersummary/daily response.
     */
    fun parseUserSummary(
        rawJson: String,
        todayDateIso: String
    ): ParsedGarminUserSummary {
        val objects = extractObjectList(
            rawJson = rawJson,
            wrapperKeys = listOf("userSummary", "dailySummary", "dailies", "data", "items", "records")
        )
        if (objects.isEmpty()) {
            throw IllegalStateException("UserSummary 返回空数据")
        }

        val recognized = objects.any { obj ->
            obj.has("totalSteps") || obj.has("steps") ||
                obj.has("activeKilocalories") || obj.has("totalKilocalories") ||
                obj.has("bmrKilocalories") || obj.has("restingHeartRate") ||
                obj.has("currentDayRestingHeartRate")
        }
        if (!recognized) {
            throw IllegalStateException("UserSummary 返回字段与预期不符（未找到 totalSteps / activeKilocalories / totalKilocalories / restingHeartRate）")
        }

        val sorted = objects.sortedByDescending { sortKey(it) }
        val target = sorted.firstOrNull { matchesDate(it, todayDateIso) } ?: sorted.first()

        val steps = readInt(target, "totalSteps", "steps") ?: 0
        val activeBurn = readInt(
            target,
            "activeKilocalories",
            "activeCalories",
            "activeBurnKcal"
        ) ?: 0
        val bmrBurn = readInt(target, "bmrKilocalories", "bmrCalories") ?: 0
        val explicitTotal = readInt(
            target,
            "totalKilocalories",
            "totalCalories",
            "kilocalories"
        )
        val totalBurn = when {
            explicitTotal != null && explicitTotal > 0 -> explicitTotal
            bmrBurn > 0 -> bmrBurn + activeBurn
            else -> activeBurn
        }

        val restingHr = readPositiveInt(
            target,
            "restingHeartRate",
            "currentDayRestingHeartRate",
            "restingHeartRateInBeatsPerMinute",
            "lastSevenDaysAvgRestingHeartRate"
        ) ?: sorted.firstNotNullOfOrNull { item ->
            readPositiveInt(
                item,
                "restingHeartRate",
                "currentDayRestingHeartRate",
                "restingHeartRateInBeatsPerMinute"
            )
        }

        val fallbackBb = readPositiveInt(
            target,
            "bodyBatteryMostRecentValue",
            "bodyBatteryHighestValue"
        )

        return ParsedGarminUserSummary(
            steps = steps.coerceAtLeast(0),
            activeBurnKcal = activeBurn.coerceAtLeast(0),
            bmrBurnKcal = bmrBurn.coerceAtLeast(0),
            totalBurnKcal = totalBurn.coerceAtLeast(0),
            restingHeartRateBpm = restingHr,
            fallbackBodyBattery = fallbackBb?.coerceIn(0, 100),
            calendarDate = target.optString("calendarDate").ifBlank { target.optString("date").ifBlank { null } }
        )
    }

    /**
     * Parses GET /sleep-service/sleep/dailySleep response.
     * Prioritizes dailySleepDTO.sleepTimeSeconds, with fallbacks for top-level sleepTimeSeconds / durationInSeconds.
     */
    fun parseDailySleep(rawJson: String): ParsedGarminSleep {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            throw IllegalStateException("DailySleep 返回空响应")
        }

        val parsed = runCatching { JSONTokener(trimmed).nextValue() }
            .getOrElse { throw IllegalStateException("DailySleep 响应非合法 JSON") }

        val candidates: List<JSONObject> = when (parsed) {
            is JSONObject -> {
                val dto = parsed.optJSONObject("dailySleepDTO")
                if (dto != null) {
                    listOf(dto, parsed)
                } else {
                    val arr = parsed.optJSONArray("sleeps") ?: parsed.optJSONArray("data")
                    if (arr != null) jsonArrayToObjects(arr) else listOf(parsed)
                }
            }
            is JSONArray -> jsonArrayToObjects(parsed).map { item ->
                item.optJSONObject("dailySleepDTO") ?: item
            }
            else -> throw IllegalStateException("DailySleep 返回格式异常")
        }

        if (candidates.isEmpty()) {
            throw IllegalStateException("DailySleep 返回空列表")
        }

        var bestSeconds = 0L
        var calDate: String? = null
        var hasSleepFields = false

        for (obj in candidates) {
            if (obj.has("sleepTimeSeconds") || obj.has("durationInSeconds") ||
                obj.has("deepSleepSeconds") || obj.has("lightSleepSeconds") ||
                obj.has("remSleepSeconds") || obj.has("sleepStartTimestampGMT")
            ) {
                hasSleepFields = true
            }
            val seconds = extractSleepDurationSeconds(obj)
            if (seconds > bestSeconds) {
                bestSeconds = seconds
                calDate = obj.optString("calendarDate").ifBlank { obj.optString("date").ifBlank { calDate } }
            }
        }

        if (!hasSleepFields && bestSeconds == 0L) {
            throw IllegalStateException("DailySleep 返回结构中未找到 dailySleepDTO / sleepTimeSeconds 字段")
        }

        val totalMinutes = (bestSeconds / 60.0).roundToInt().coerceAtLeast(0)
        val sleepHours = ((totalMinutes / 60.0) * 10.0).roundToInt() / 10.0

        return ParsedGarminSleep(
            totalMinutes = totalMinutes,
            sleepHours = sleepHours,
            calendarDate = calDate
        )
    }

    /**
     * Parses GET /wellness-service/wellness/bodyBattery/reports/daily response.
     */
    fun parseBodyBattery(
        rawJson: String,
        todayDateIso: String
    ): ParsedGarminBodyBattery {
        val objects = extractObjectList(
            rawJson = rawJson,
            wrapperKeys = listOf("bodyBattery", "reports", "data", "items")
        )
        if (objects.isEmpty()) {
            throw IllegalStateException("BodyBattery 返回空数据")
        }

        val target = objects.firstOrNull { matchesDate(it, todayDateIso) } ?: objects.last()

        // Try reading latest non-null value from bodyBatteryValuesArray: [[timestamp, level], ...]
        var latestLevel: Int? = null
        val valuesArr = target.optJSONArray("bodyBatteryValuesArray")
        if (valuesArr != null) {
            for (i in valuesArr.length() - 1 downTo 0) {
                val entry = valuesArr.optJSONArray(i)
                if (entry != null && entry.length() >= 2 && !entry.isNull(1)) {
                    val v = entry.optDouble(1, Double.NaN)
                    if (!v.isNaN() && v >= 0.0) {
                        latestLevel = v.roundToInt().coerceIn(0, 100)
                        break
                    }
                }
            }
        }

        // Fallback to scalar fields if bodyBatteryValuesArray is missing
        if (latestLevel == null) {
            latestLevel = readPositiveInt(
                target,
                "bodyBatteryMostRecentValue",
                "mostRecentValue",
                "currentLevel",
                "endValue",
                "highestValue",
                "value",
                "charged"
            )?.coerceIn(0, 100)
        }

        val charged = readInt(target, "charged", "bodyBatteryChargedValue")
        val drained = readInt(target, "drained", "bodyBatteryDrainedValue")
        val date = target.optString("date").ifBlank { target.optString("calendarDate").ifBlank { null } }

        if (latestLevel == null && charged == null && drained == null) {
            throw IllegalStateException("BodyBattery 返回结构中未找到有效电量数值")
        }

        return ParsedGarminBodyBattery(
            currentValue = latestLevel,
            charged = charged,
            drained = drained,
            calendarDate = date
        )
    }

    /**
     * Parses GET /hrv-service/hrv/{calendarDate} response.
     */
    fun parseHrv(rawJson: String): ParsedGarminHrv {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            throw IllegalStateException("HRV 接口返回空响应")
        }

        val root = runCatching { JSONObject(trimmed) }
            .getOrElse { throw IllegalStateException("HRV 响应非合法 JSON") }

        val summary = root.optJSONObject("hrvSummary") ?: root
        val lastNightAvg = readPositiveInt(
            summary,
            "lastNightAvg",
            "lastNight",
            "lastNight5MinHigh",
            "hrvValue"
        )
        val weeklyAvg = readPositiveInt(summary, "weeklyAvg")
        val rawStatus = summary.optString("status").trim().ifBlank { null }
        val calDate = summary.optString("calendarDate").ifBlank { root.optString("calendarDate").ifBlank { null } }

        if (lastNightAvg == null && weeklyAvg == null && rawStatus == null) {
            throw IllegalStateException("HRV 返回结构中未找到 hrvSummary / lastNightAvg 字段")
        }

        return ParsedGarminHrv(
            lastNightAvgMs = lastNightAvg ?: weeklyAvg,
            weeklyAvgMs = weeklyAvg,
            status = translateHrvStatus(rawStatus),
            calendarDate = calDate
        )
    }

    private fun translateHrvStatus(status: String?): String? {
        if (status.isNullOrBlank()) return null
        return when (status.uppercase()) {
            "BALANCED" -> "平衡"
            "UNBALANCED" -> "失衡"
            "LOW" -> "偏低"
            "POOR" -> "较差"
            "HIGH" -> "偏高"
            else -> status
        }
    }

    private fun extractJwtExpiresInSeconds(jwt: String): Long? {
        return runCatching {
            val parts = jwt.split('.')
            if (parts.size < 2) return null
            val payloadBytes = Base64.getUrlDecoder().decode(parts[1])
            val payloadJson = JSONObject(String(payloadBytes, Charsets.UTF_8))
            val expEpochSec = payloadJson.optLong("exp", -1L)
            if (expEpochSec <= 0L) return null
            val nowSec = System.currentTimeMillis() / 1000L
            val remaining = expEpochSec - nowSec
            if (remaining > 0L) remaining else null
        }.getOrNull()
    }

    private fun extractSleepDurationSeconds(obj: JSONObject): Long {
        val sleepTime = obj.optLong("sleepTimeSeconds", -1L)
        if (sleepTime > 0L) return sleepTime

        val directSec = obj.optLong("durationInSeconds", -1L)
        if (directSec > 0L) return directSec

        val stageSum = listOf(
            "deepSleepSeconds",
            "lightSleepSeconds",
            "remSleepSeconds",
            "deepSleepDurationInSeconds",
            "lightSleepDurationInSeconds",
            "remSleepInSeconds"
        ).sumOf { key -> obj.optLong(key, 0L).coerceAtLeast(0L) }
        if (stageSum > 0L) return stageSum

        val minutes = obj.optDouble("sleepMinutes", Double.NaN)
        if (!minutes.isNaN() && minutes > 0.0) return (minutes * 60.0).roundToInt().toLong()

        val hours = obj.optDouble("sleepHours", Double.NaN)
        if (!hours.isNaN() && hours > 0.0) return (hours * 3600.0).roundToInt().toLong()

        return 0L
    }

    private fun extractObjectList(rawJson: String, wrapperKeys: List<String>): List<JSONObject> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyList()

        val parsed = runCatching { JSONTokener(trimmed).nextValue() }
            .getOrElse { throw IllegalStateException("Garmin 返回内容不是有效 JSON：${it.message}") }

        return when (parsed) {
            is JSONArray -> jsonArrayToObjects(parsed)
            is JSONObject -> {
                for (key in wrapperKeys) {
                    val arr = parsed.optJSONArray(key)
                    if (arr != null) return jsonArrayToObjects(arr)
                    val nestedObj = parsed.optJSONObject(key)
                    if (nestedObj != null) return listOf(nestedObj)
                }
                if (parsed.has("error") || parsed.has("errorMessage")) {
                    val msg = parsed.optString("errorMessage")
                        .ifBlank { parsed.optString("message") }
                        .ifBlank { parsed.optString("error") }
                    throw IllegalStateException("Garmin 接口返回错误：$msg")
                }
                listOf(parsed)
            }
            else -> throw IllegalStateException("Garmin 返回格式异常，预期为 JSON 对象或数组")
        }
    }

    private fun jsonArrayToObjects(array: JSONArray): List<JSONObject> = buildList {
        for (i in 0 until array.length()) {
            array.optJSONObject(i)?.let { add(it) }
        }
    }

    private fun matchesDate(obj: JSONObject, targetIso: String): Boolean {
        val calDate = obj.optString("calendarDate").ifBlank { obj.optString("date") }
        return calDate.startsWith(targetIso)
    }

    private fun sortKey(obj: JSONObject): Long {
        val startSec = obj.optLong("startTimeInSeconds", 0L)
        if (startSec > 0L) return startSec
        val calDate = obj.optString("calendarDate").ifBlank { obj.optString("date") }
        return calDate.replace("-", "").toLongOrNull() ?: 0L
    }

    private fun readInt(obj: JSONObject, vararg keys: String): Int? {
        for (key in keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                val value = obj.optDouble(key, Double.NaN)
                if (!value.isNaN()) return value.roundToInt()
            }
        }
        return null
    }

    private fun readPositiveInt(obj: JSONObject, vararg keys: String): Int? =
        readInt(obj, *keys)?.takeIf { it > 0 }
}
