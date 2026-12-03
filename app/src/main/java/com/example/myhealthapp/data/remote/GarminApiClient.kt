package com.example.myhealthapp.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

enum class GarminServerRegion(
    val id: String,
    val displayLabel: String,
    val shortLabel: String,
    val baseUrl: String
) {
    GLOBAL(
        id = "GLOBAL",
        displayLabel = "国际区 (Global)",
        shortLabel = "国际区",
        baseUrl = GarminApiClient.GLOBAL_API_DOMAIN
    ),
    CHINA(
        id = "CHINA",
        displayLabel = "中国区 (China)",
        shortLabel = "中国区",
        baseUrl = GarminApiClient.CHINA_API_DOMAIN
    );

    companion object {
        fun fromId(raw: String?): GarminServerRegion {
            return entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: GLOBAL
        }

        fun fromBaseUrlOrId(regionId: String?, legacyBaseUrl: String?): GarminServerRegion {
            if (!regionId.isNullOrBlank()) {
                return fromId(regionId)
            }
            if (legacyBaseUrl?.contains("garmin.cn", ignoreCase = true) == true) {
                return CHINA
            }
            return GLOBAL
        }
    }
}

data class GarminEndpointDebugInfo(
    val endpointName: String,
    val requestUrl: String,
    val httpCode: Int?,
    val isSuccess: Boolean,
    val parseSummary: String,
    val rawBody: String
)

data class GarminConnectionDiagnostics(
    val baseUrl: String = GarminApiClient.GLOBAL_API_DOMAIN,
    val tokenSuccess: Boolean,
    val tokenFromCache: Boolean,
    val tokenHttpCode: Int?,
    val tokenPreview: String?,
    val tokenExpiresInSec: Long?,
    val tokenRawOrError: String,
    val endpoints: List<GarminEndpointDebugInfo> = emptyList()
)

data class GarminTodaySnapshot(
    val steps: Int,
    val activeBurnKcal: Int,
    val bmrBurnKcal: Int,
    val totalBurnKcal: Int,
    val sleepMinutes: Int,
    val sleepHours: Double,
    val restingHeartRateBpm: Int?,
    val bodyBattery: Int?,
    val hrvMs: Int?,
    val hrvStatus: String?,
    val summarySynced: Boolean,
    val sleepSynced: Boolean,
    val warningMessage: String? = null
)

data class GarminFetchExecution(
    val snapshot: GarminTodaySnapshot?,
    val errorMessage: String?,
    val diagnostics: GarminConnectionDiagnostics
)

interface GarminTokenCache {
    suspend fun getValidToken(apiKey: String, baseUrl: String): Pair<String, Long>?
    suspend fun saveToken(apiKey: String, baseUrl: String, accessToken: String, expiresAtMillis: Long)
    suspend fun clearToken()
}

class GarminApiClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) {

    companion object {
        const val GLOBAL_API_DOMAIN = "https://personal.connectapi.garmin.com"
        const val CHINA_API_DOMAIN = "https://personal.connectapi.garmin.cn"
        const val DEFAULT_API_DOMAIN = GLOBAL_API_DOMAIN
        const val TOKEN_PATH = "/personalapitoken-service/personal-api/personal-api-key/token"
        const val USER_SUMMARY_PATH = "/usersummary-service/usersummary/daily"
        const val DAILY_SLEEP_PATH = "/sleep-service/sleep/dailySleep"
        const val BODY_BATTERY_PATH = "/wellness-service/wellness/bodyBattery/reports/daily"
        const val HRV_PATH_PREFIX = "/hrv-service/hrv"

        fun resolveBaseUrl(region: GarminServerRegion): String = region.baseUrl.trimEnd('/')

        fun buildTokenUrl(baseUrl: String): String = "${baseUrl.trimEnd('/')}$TOKEN_PATH"

        fun buildSummaryCandidateUrls(baseUrl: String, dateIso: String): List<String> {
            val base = baseUrl.trimEnd('/')
            return listOf(
                "$base$USER_SUMMARY_PATH?date=$dateIso",
                "$base$USER_SUMMARY_PATH?calendarDate=$dateIso"
            )
        }

        fun buildSleepCandidateUrls(baseUrl: String, dateIso: String): List<String> {
            val base = baseUrl.trimEnd('/')
            return listOf(
                "$base$DAILY_SLEEP_PATH?date=$dateIso",
                "$base$DAILY_SLEEP_PATH?calendarDate=$dateIso"
            )
        }

        fun buildBodyBatteryCandidateUrls(baseUrl: String, dateIso: String): List<String> {
            val base = baseUrl.trimEnd('/')
            return listOf(
                "$base$BODY_BATTERY_PATH?startDate=$dateIso&endDate=$dateIso",
                "$base$BODY_BATTERY_PATH?date=$dateIso",
                "$base$BODY_BATTERY_PATH?calendarDate=$dateIso"
            )
        }

        fun buildHrvCandidateUrls(baseUrl: String, todayIso: String, yesterdayIso: String): List<String> {
            val base = baseUrl.trimEnd('/')
            return listOf(
                "$base$HRV_PATH_PREFIX/$todayIso",
                "$base$HRV_PATH_PREFIX/$yesterdayIso"
            )
        }
    }

    private data class HttpCallResult(
        val url: String,
        val code: Int?,
        val body: String,
        val exceptionMessage: String? = null
    ) {
        val isHttpSuccess: Boolean get() = code != null && code in 200..299
    }

    suspend fun fetchTodayPersonalApiHealth(
        rawApiKey: String,
        region: GarminServerRegion = GarminServerRegion.GLOBAL,
        tokenCache: GarminTokenCache,
        forceRefreshToken: Boolean = false
    ): GarminFetchExecution = withContext(Dispatchers.IO) {
        val baseDomain = resolveBaseUrl(region)
        val cleanApiKey = sanitizePersonalApiKey(rawApiKey)
        if (cleanApiKey.isBlank()) {
            val err = "尚未配置 Garmin Personal API Key（GCDC 密钥）"
            return@withContext GarminFetchExecution(
                snapshot = null,
                errorMessage = err,
                diagnostics = GarminConnectionDiagnostics(
                    baseUrl = baseDomain,
                    tokenSuccess = false,
                    tokenFromCache = false,
                    tokenHttpCode = null,
                    tokenPreview = null,
                    tokenExpiresInSec = null,
                    tokenRawOrError = err
                )
            )
        }

        val tokenUrl = buildTokenUrl(baseDomain)

        // --- Step 1: Exchange GCDC Personal API Key for OAuth2 Access Token ---
        var accessToken: String? = null
        var tokenFromCache = false
        var tokenHttpCode: Int? = null
        var tokenExpiresInSec: Long? = null
        var tokenRawOrError = ""

        if (!forceRefreshToken) {
            val cached = tokenCache.getValidToken(cleanApiKey, baseDomain)
            if (cached != null) {
                accessToken = cached.first
                tokenFromCache = true
                tokenExpiresInSec = ((cached.second - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
                tokenRawOrError = "命中本地缓存 Token（${region.shortLabel} · 剩余约 ${tokenExpiresInSec}s）"
            }
        }

        if (accessToken == null) {
            val exchange = exchangeAccessToken(tokenUrl, cleanApiKey)
            tokenHttpCode = exchange.httpCode
            tokenRawOrError = exchange.rawBodyOrError
            if (exchange.parsedToken == null) {
                val errMsg = "第一步换取 access_token 失败（${region.shortLabel}）：${exchange.summaryError}"
                return@withContext GarminFetchExecution(
                    snapshot = null,
                    errorMessage = errMsg,
                    diagnostics = GarminConnectionDiagnostics(
                        baseUrl = baseDomain,
                        tokenSuccess = false,
                        tokenFromCache = false,
                        tokenHttpCode = tokenHttpCode,
                        tokenPreview = null,
                        tokenExpiresInSec = null,
                        tokenRawOrError = tokenRawOrError
                    )
                )
            }
            val parsed = exchange.parsedToken
            accessToken = parsed.accessToken
            tokenExpiresInSec = parsed.expiresInSeconds
            val safeMarginSec = (parsed.expiresInSeconds - 60L).coerceAtLeast(60L)
            tokenCache.saveToken(
                apiKey = cleanApiKey,
                baseUrl = baseDomain,
                accessToken = parsed.accessToken,
                expiresAtMillis = System.currentTimeMillis() + safeMarginSec * 1000L
            )
        }

        // --- Step 2: Fetch Official Swagger Microservice Endpoints (YYYY-MM-DD) ---
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val yesterdayIso = today.minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)

        // 2.1 User Summary (Steps, Active Burn, Total Burn, Resting Heart Rate)
        // Compatible query param fallback: ?date=YYYY-MM-DD -> ?calendarDate=YYYY-MM-DD
        var summaryHttp = executeGetWithParamFallback(
            urls = buildSummaryCandidateUrls(baseDomain, todayIso),
            accessToken = accessToken
        )

        // Auto-refresh token once if cached token returned 401
        if (summaryHttp.code == 401 && tokenFromCache) {
            tokenCache.clearToken()
            val refresh = exchangeAccessToken(tokenUrl, cleanApiKey)
            tokenFromCache = false
            tokenHttpCode = refresh.httpCode
            tokenRawOrError = refresh.rawBodyOrError
            if (refresh.parsedToken != null) {
                accessToken = refresh.parsedToken.accessToken
                tokenExpiresInSec = refresh.parsedToken.expiresInSeconds
                val safeMarginSec = (refresh.parsedToken.expiresInSeconds - 60L).coerceAtLeast(60L)
                tokenCache.saveToken(
                    apiKey = cleanApiKey,
                    baseUrl = baseDomain,
                    accessToken = refresh.parsedToken.accessToken,
                    expiresAtMillis = System.currentTimeMillis() + safeMarginSec * 1000L
                )
                summaryHttp = executeGetWithParamFallback(
                    urls = buildSummaryCandidateUrls(baseDomain, todayIso),
                    accessToken = accessToken
                )
            }
        }

        var parsedSummary: ParsedGarminUserSummary? = null
        val summaryDebug = if (summaryHttp.isHttpSuccess) {
            runCatching { GarminResponseParser.parseUserSummary(summaryHttp.body, todayIso) }.fold(
                onSuccess = { s ->
                    parsedSummary = s
                    GarminEndpointDebugInfo(
                        endpointName = "每日汇总 (usersummary/daily)",
                        requestUrl = summaryHttp.url,
                        httpCode = summaryHttp.code,
                        isSuccess = true,
                        parseSummary = "解析成功：${s.steps}步 · 活动${s.activeBurnKcal}kcal · 总消耗${s.totalBurnKcal}kcal · 静息心率${s.restingHeartRateBpm ?: "--"}bpm",
                        rawBody = summaryHttp.body
                    )
                },
                onFailure = { err ->
                    GarminEndpointDebugInfo(
                        endpointName = "每日汇总 (usersummary/daily)",
                        requestUrl = summaryHttp.url,
                        httpCode = summaryHttp.code,
                        isSuccess = false,
                        parseSummary = "字段解析为空/不匹配：${err.message}",
                        rawBody = summaryHttp.body
                    )
                }
            )
        } else {
            GarminEndpointDebugInfo(
                endpointName = "每日汇总 (usersummary/daily)",
                requestUrl = summaryHttp.url,
                httpCode = summaryHttp.code,
                isSuccess = false,
                parseSummary = "请求失败：${summaryHttp.exceptionMessage ?: "HTTP ${summaryHttp.code}"}",
                rawBody = summaryHttp.body.ifBlank { summaryHttp.exceptionMessage.orEmpty() }
            )
        }

        // 2.2 Daily Sleep (?date=YYYY-MM-DD -> ?calendarDate=YYYY-MM-DD)
        val sleepHttp = executeGetWithParamFallback(
            urls = buildSleepCandidateUrls(baseDomain, todayIso),
            accessToken = accessToken
        )

        var parsedSleep: ParsedGarminSleep? = null
        val sleepDebug = if (sleepHttp.isHttpSuccess) {
            runCatching { GarminResponseParser.parseDailySleep(sleepHttp.body) }.fold(
                onSuccess = { s ->
                    parsedSleep = s
                    GarminEndpointDebugInfo(
                        endpointName = "睡眠时长 (sleep/dailySleep)",
                        requestUrl = sleepHttp.url,
                        httpCode = sleepHttp.code,
                        isSuccess = s.totalMinutes > 0,
                        parseSummary = if (s.totalMinutes > 0) {
                            "解析成功：${s.totalMinutes / 60}小时 ${s.totalMinutes % 60}分 (${s.totalMinutes}分钟)"
                        } else {
                            "请求成功但睡眠时长为 0（请查看响应体字段）"
                        },
                        rawBody = sleepHttp.body
                    )
                },
                onFailure = { err ->
                    GarminEndpointDebugInfo(
                        endpointName = "睡眠时长 (sleep/dailySleep)",
                        requestUrl = sleepHttp.url,
                        httpCode = sleepHttp.code,
                        isSuccess = false,
                        parseSummary = "字段解析为空/不匹配：${err.message}",
                        rawBody = sleepHttp.body
                    )
                }
            )
        } else {
            GarminEndpointDebugInfo(
                endpointName = "睡眠时长 (sleep/dailySleep)",
                requestUrl = sleepHttp.url,
                httpCode = sleepHttp.code,
                isSuccess = false,
                parseSummary = "请求失败：${sleepHttp.exceptionMessage ?: "HTTP ${sleepHttp.code}"}",
                rawBody = sleepHttp.body.ifBlank { sleepHttp.exceptionMessage.orEmpty() }
            )
        }

        // 2.3 Body Battery (/wellness-service/wellness/bodyBattery/reports/daily)
        val bodyBatteryHttp = executeGetWithParamFallback(
            urls = buildBodyBatteryCandidateUrls(baseDomain, todayIso),
            accessToken = accessToken
        )

        var parsedBodyBattery: ParsedGarminBodyBattery? = null
        val bodyBatteryDebug = if (bodyBatteryHttp.isHttpSuccess) {
            runCatching { GarminResponseParser.parseBodyBattery(bodyBatteryHttp.body, todayIso) }.fold(
                onSuccess = { bb ->
                    parsedBodyBattery = bb
                    GarminEndpointDebugInfo(
                        endpointName = "身体电量 (bodyBattery/reports/daily)",
                        requestUrl = bodyBatteryHttp.url,
                        httpCode = bodyBatteryHttp.code,
                        isSuccess = bb.currentValue != null,
                        parseSummary = "解析成功：当前电量 ${bb.currentValue ?: "--"} · 充电 +${bb.charged ?: 0} · 消耗 -${bb.drained ?: 0}",
                        rawBody = bodyBatteryHttp.body
                    )
                },
                onFailure = { err ->
                    GarminEndpointDebugInfo(
                        endpointName = "身体电量 (bodyBattery/reports/daily)",
                        requestUrl = bodyBatteryHttp.url,
                        httpCode = bodyBatteryHttp.code,
                        isSuccess = false,
                        parseSummary = "字段解析为空/不匹配：${err.message}",
                        rawBody = bodyBatteryHttp.body
                    )
                }
            )
        } else {
            GarminEndpointDebugInfo(
                endpointName = "身体电量 (bodyBattery/reports/daily)",
                requestUrl = bodyBatteryHttp.url,
                httpCode = bodyBatteryHttp.code,
                isSuccess = false,
                parseSummary = "请求失败：${bodyBatteryHttp.exceptionMessage ?: "HTTP ${bodyBatteryHttp.code}"}",
                rawBody = bodyBatteryHttp.body.ifBlank { bodyBatteryHttp.exceptionMessage.orEmpty() }
            )
        }

        // 2.4 HRV (/hrv-service/hrv/{calendarDate}, fallback to yesterday if today returns 204/404)
        val hrvHttp = executeGetWithParamFallback(
            urls = buildHrvCandidateUrls(baseDomain, todayIso, yesterdayIso),
            accessToken = accessToken
        )

        var parsedHrv: ParsedGarminHrv? = null
        val hrvDebug = if (hrvHttp.isHttpSuccess) {
            runCatching { GarminResponseParser.parseHrv(hrvHttp.body) }.fold(
                onSuccess = { hrv ->
                    parsedHrv = hrv
                    GarminEndpointDebugInfo(
                        endpointName = "HRV (/hrv-service/hrv/{calendarDate})",
                        requestUrl = hrvHttp.url,
                        httpCode = hrvHttp.code,
                        isSuccess = hrv.lastNightAvgMs != null,
                        parseSummary = "解析成功：昨晚均值 ${hrv.lastNightAvgMs ?: "--"} ms${hrv.status?.let { " ($it)" } ?: ""}",
                        rawBody = hrvHttp.body
                    )
                },
                onFailure = { err ->
                    GarminEndpointDebugInfo(
                        endpointName = "HRV (/hrv-service/hrv/{calendarDate})",
                        requestUrl = hrvHttp.url,
                        httpCode = hrvHttp.code,
                        isSuccess = false,
                        parseSummary = "字段解析为空/不匹配：${err.message}",
                        rawBody = hrvHttp.body
                    )
                }
            )
        } else {
            GarminEndpointDebugInfo(
                endpointName = "HRV (/hrv-service/hrv/{calendarDate})",
                requestUrl = hrvHttp.url,
                httpCode = hrvHttp.code,
                isSuccess = false,
                parseSummary = "请求失败：${hrvHttp.exceptionMessage ?: "HTTP ${hrvHttp.code}"}",
                rawBody = hrvHttp.body.ifBlank { hrvHttp.exceptionMessage.orEmpty() }
            )
        }

        val allEndpointDebugs = listOf(summaryDebug, sleepDebug, bodyBatteryDebug, hrvDebug)
        val diagnostics = GarminConnectionDiagnostics(
            baseUrl = baseDomain,
            tokenSuccess = true,
            tokenFromCache = tokenFromCache,
            tokenHttpCode = tokenHttpCode,
            tokenPreview = maskToken(accessToken),
            tokenExpiresInSec = tokenExpiresInSec,
            tokenRawOrError = tokenRawOrError,
            endpoints = allEndpointDebugs
        )

        val anyDataParsed = parsedSummary != null || parsedSleep != null ||
            parsedBodyBattery != null || parsedHrv != null

        if (!anyDataParsed) {
            val brief = allEndpointDebugs.joinToString("；") {
                "${it.endpointName.substringBefore(' ')}(HTTP ${it.httpCode ?: "异常"})"
            }
            return@withContext GarminFetchExecution(
                snapshot = null,
                errorMessage = "Token 已获取，但数据接口全部异常：$brief，请到设置页点击「测试连接」查看响应体",
                diagnostics = diagnostics
            )
        }

        val failedCore = buildList {
            if (parsedSummary == null) add("每日汇总(HTTP ${summaryDebug.httpCode ?: "异常"})")
            if (parsedSleep == null) add("睡眠(HTTP ${sleepDebug.httpCode ?: "异常"})")
        }
        val warning = if (failedCore.isNotEmpty()) {
            "${failedCore.joinToString("、")}未完整读取，其余指标已同步（可在设置页测试连接查看详情）"
        } else null

        val effectiveBodyBattery = parsedBodyBattery?.currentValue ?: parsedSummary?.fallbackBodyBattery

        GarminFetchExecution(
            snapshot = GarminTodaySnapshot(
                steps = parsedSummary?.steps ?: 0,
                activeBurnKcal = parsedSummary?.activeBurnKcal ?: 0,
                bmrBurnKcal = parsedSummary?.bmrBurnKcal ?: 0,
                totalBurnKcal = parsedSummary?.totalBurnKcal ?: 0,
                sleepMinutes = parsedSleep?.totalMinutes ?: 0,
                sleepHours = parsedSleep?.sleepHours ?: 0.0,
                restingHeartRateBpm = parsedSummary?.restingHeartRateBpm,
                bodyBattery = effectiveBodyBattery,
                hrvMs = parsedHrv?.lastNightAvgMs,
                hrvStatus = parsedHrv?.status,
                summarySynced = parsedSummary != null,
                sleepSynced = parsedSleep != null,
                warningMessage = warning
            ),
            errorMessage = null,
            diagnostics = diagnostics
        )
    }

    /**
     * Fetches Garmin Personal API daily metrics (steps, active/total burn, sleep, RHR) for a list of ISO dates
     * using the currently configured server region and reusing a single access_token.
     */
    suspend fun fetchPersonalApiDateSnapshots(
        rawApiKey: String,
        region: GarminServerRegion,
        datesIso: List<String>,
        tokenCache: GarminTokenCache
    ): Map<String, GarminTodaySnapshot> = withContext(Dispatchers.IO) {
        val cleanApiKey = sanitizePersonalApiKey(rawApiKey)
        if (cleanApiKey.isBlank() || datesIso.isEmpty()) return@withContext emptyMap()

        val baseDomain = resolveBaseUrl(region)
        val tokenUrl = buildTokenUrl(baseDomain)

        var accessToken = tokenCache.getValidToken(cleanApiKey, baseDomain)?.first
        var tokenFromCache = accessToken != null

        if (accessToken == null) {
            val exchange = exchangeAccessToken(tokenUrl, cleanApiKey)
            val parsed = exchange.parsedToken ?: return@withContext emptyMap()
            accessToken = parsed.accessToken
            val safeMarginSec = (parsed.expiresInSeconds - 60L).coerceAtLeast(60L)
            tokenCache.saveToken(
                apiKey = cleanApiKey,
                baseUrl = baseDomain,
                accessToken = parsed.accessToken,
                expiresAtMillis = System.currentTimeMillis() + safeMarginSec * 1000L
            )
        }

        val results = LinkedHashMap<String, GarminTodaySnapshot>()
        for (dateIso in datesIso) {
            var summaryHttp = executeGetWithParamFallback(
                urls = buildSummaryCandidateUrls(baseDomain, dateIso),
                accessToken = accessToken!!
            )
            if (summaryHttp.code == 401 && tokenFromCache) {
                tokenCache.clearToken()
                val refresh = exchangeAccessToken(tokenUrl, cleanApiKey).parsedToken ?: break
                accessToken = refresh.accessToken
                tokenFromCache = false
                val safeMarginSec = (refresh.expiresInSeconds - 60L).coerceAtLeast(60L)
                tokenCache.saveToken(
                    apiKey = cleanApiKey,
                    baseUrl = baseDomain,
                    accessToken = refresh.accessToken,
                    expiresAtMillis = System.currentTimeMillis() + safeMarginSec * 1000L
                )
                summaryHttp = executeGetWithParamFallback(
                    urls = buildSummaryCandidateUrls(baseDomain, dateIso),
                    accessToken = accessToken!!
                )
            }

            val parsedSummary = if (summaryHttp.isHttpSuccess) {
                runCatching { GarminResponseParser.parseUserSummary(summaryHttp.body, dateIso) }.getOrNull()
            } else null

            val sleepHttp = executeGetWithParamFallback(
                urls = buildSleepCandidateUrls(baseDomain, dateIso),
                accessToken = accessToken!!
            )
            val parsedSleep = if (sleepHttp.isHttpSuccess) {
                runCatching { GarminResponseParser.parseDailySleep(sleepHttp.body) }.getOrNull()
            } else null

            if (parsedSummary != null || (parsedSleep != null && parsedSleep.totalMinutes > 0)) {
                results[dateIso] = GarminTodaySnapshot(
                    steps = parsedSummary?.steps ?: 0,
                    activeBurnKcal = parsedSummary?.activeBurnKcal ?: 0,
                    bmrBurnKcal = parsedSummary?.bmrBurnKcal ?: 0,
                    totalBurnKcal = parsedSummary?.totalBurnKcal ?: 0,
                    sleepMinutes = parsedSleep?.totalMinutes ?: 0,
                    sleepHours = parsedSleep?.sleepHours ?: 0.0,
                    restingHeartRateBpm = parsedSummary?.restingHeartRateBpm,
                    bodyBattery = parsedSummary?.fallbackBodyBattery,
                    hrvMs = null,
                    hrvStatus = null,
                    summarySynced = parsedSummary != null,
                    sleepSynced = parsedSleep != null && parsedSleep.totalMinutes > 0
                )
            }
        }
        results
    }

    /**
     * Tries candidate URLs (e.g. ?date= vs ?calendarDate=) in order.
     * Stops as soon as a 2xx response with non-empty body is received; if 400/404/204 occurs, tries next fallback.
     */
    private fun executeGetWithParamFallback(
        urls: List<String>,
        accessToken: String
    ): HttpCallResult {
        var lastResult: HttpCallResult? = null
        for (url in urls) {
            val result = executeBearerGet(url, accessToken)
            lastResult = result
            if (result.isHttpSuccess && result.body.isNotBlank() && result.code != 204) {
                return result
            }
            // Retry next param variant only on 400 (param mismatch), 404, 204, or empty 200
            val shouldFallback = result.code in setOf(400, 404, 204) ||
                (result.isHttpSuccess && result.body.isBlank())
            if (!shouldFallback) {
                return result
            }
        }
        return lastResult ?: HttpCallResult(urls.firstOrNull().orEmpty(), null, "", "无可用请求地址")
    }

    private data class TokenExchangeOutcome(
        val parsedToken: ParsedGarminToken?,
        val httpCode: Int?,
        val summaryError: String,
        val rawBodyOrError: String
    )

    private fun exchangeAccessToken(tokenUrl: String, personalApiKey: String): TokenExchangeOutcome {
        val request = Request.Builder()
            .url(tokenUrl)
            .header("Authorization", "ApiKey $personalApiKey")
            .header("Accept", "application/json, text/plain, */*")
            .post("".toRequestBody(null))
            .build()

        return try {
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    TokenExchangeOutcome(
                        parsedToken = null,
                        httpCode = response.code,
                        summaryError = "HTTP ${response.code}",
                        rawBodyOrError = body.ifBlank { "HTTP ${response.code} ${response.message}" }
                    )
                } else {
                    runCatching { GarminResponseParser.parseTokenResponse(body) }.fold(
                        onSuccess = { parsed ->
                            TokenExchangeOutcome(
                                parsedToken = parsed,
                                httpCode = response.code,
                                summaryError = "",
                                rawBodyOrError = body
                            )
                        },
                        onFailure = { parseErr ->
                            TokenExchangeOutcome(
                                parsedToken = null,
                                httpCode = response.code,
                                summaryError = parseErr.message ?: "Token 响应解析失败",
                                rawBodyOrError = body
                            )
                        }
                    )
                }
            }
        } catch (e: Exception) {
            val msg = e.message ?: e.javaClass.simpleName
            TokenExchangeOutcome(
                parsedToken = null,
                httpCode = null,
                summaryError = "网络异常：$msg",
                rawBodyOrError = msg
            )
        }
    }

    private fun executeBearerGet(url: String, accessToken: String): HttpCallResult {
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")
            .get()
            .build()

        return try {
            httpClient.newCall(request).execute().use { response ->
                HttpCallResult(
                    url = url,
                    code = response.code,
                    body = response.body?.string().orEmpty()
                )
            }
        } catch (e: Exception) {
            HttpCallResult(
                url = url,
                code = null,
                body = "",
                exceptionMessage = e.message ?: e.javaClass.simpleName
            )
        }
    }

    private fun sanitizePersonalApiKey(raw: String): String {
        var cleaned = raw.trim()
        if (cleaned.startsWith("ApiKey ", ignoreCase = true)) {
            cleaned = cleaned.substring(7).trim()
        } else if (cleaned.startsWith("Bearer ", ignoreCase = true)) {
            cleaned = cleaned.substring(7).trim()
        }
        return cleaned
    }

    private fun maskToken(token: String): String {
        return when {
            token.length <= 12 -> "${token.take(4)}***"
            else -> "${token.take(10)}...${token.takeLast(6)} (共${token.length}字符)"
        }
    }
}
