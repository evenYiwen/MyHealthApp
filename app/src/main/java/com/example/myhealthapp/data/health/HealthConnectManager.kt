package com.example.myhealthapp.data.health

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

enum class HealthConnectAvailability {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthConnectTodaySnapshot(
    val steps: Int,
    val activeBurnKcal: Int,
    val totalBurnKcal: Int,
    val sleepHours: Double,
    val restingHeartRateBpm: Int?
)

class HealthConnectManager(private val context: Context) {

    companion object {
        const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"

        val PERM_READ_STEPS = HealthPermission.getReadPermission(StepsRecord::class)
        val PERM_READ_ACTIVE_CALORIES = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
        val PERM_READ_TOTAL_CALORIES = HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)
        val PERM_READ_SLEEP = HealthPermission.getReadPermission(SleepSessionRecord::class)
        val PERM_READ_RESTING_HEART_RATE = HealthPermission.getReadPermission(RestingHeartRateRecord::class)
        val PERM_READ_HEART_RATE = HealthPermission.getReadPermission(HeartRateRecord::class)

        val REQUIRED_PERMISSIONS: Set<String> = setOf(
            PERM_READ_STEPS,
            PERM_READ_ACTIVE_CALORIES,
            PERM_READ_TOTAL_CALORIES,
            PERM_READ_SLEEP,
            PERM_READ_RESTING_HEART_RATE,
            PERM_READ_HEART_RATE
        )
    }

    fun getAvailability(): HealthConnectAvailability {
        return when (HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE_NAME)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
            else -> HealthConnectAvailability.UNAVAILABLE
        }
    }

    fun createPlayStoreInstallIntent(): Intent {
        val uriString =
            "market://details?id=$PROVIDER_PACKAGE_NAME&url=healthconnect%3A%2F%2Fonboarding"
        return Intent(Intent.ACTION_VIEW).apply {
            setPackage("com.android.vending")
            data = Uri.parse(uriString)
            putExtra("overlay", true)
            putExtra("callerId", context.packageName)
        }
    }

    private fun getClientOrNull(): HealthConnectClient? {
        return if (getAvailability() == HealthConnectAvailability.AVAILABLE) {
            HealthConnectClient.getOrCreate(context)
        } else {
            null
        }
    }

    suspend fun hasAllPermissions(): Boolean = withContext(Dispatchers.IO) {
        val client = getClientOrNull() ?: return@withContext false
        runCatching {
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(REQUIRED_PERMISSIONS)
        }.getOrDefault(false)
    }

    suspend fun getGrantedPermissionsCount(): Int = withContext(Dispatchers.IO) {
        val client = getClientOrNull() ?: return@withContext 0
        runCatching {
            val granted = client.permissionController.getGrantedPermissions()
            REQUIRED_PERMISSIONS.count { it in granted }
        }.getOrDefault(0)
    }

    suspend fun readTodaySnapshot(): Result<HealthConnectTodaySnapshot> = withContext(Dispatchers.IO) {
        val client = getClientOrNull()
            ?: return@withContext Result.failure(IllegalStateException("当前设备未启用 Health Connect"))

        runCatching {
            val granted = client.permissionController.getGrantedPermissions()
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val startOfToday = today.atStartOfDay(zone).toInstant()
            val now = Instant.now()

            // 1. Today's steps, active calories burned, and total calories burned
            var steps = 0
            var activeBurn = 0
            var totalBurn = 0

            val metricsToAggregate = buildSet {
                if (PERM_READ_STEPS in granted) add(StepsRecord.COUNT_TOTAL)
                if (PERM_READ_ACTIVE_CALORIES in granted) add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
                if (PERM_READ_TOTAL_CALORIES in granted) add(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
            }
            if (metricsToAggregate.isNotEmpty()) {
                runCatching {
                    val aggResponse = client.aggregate(
                        AggregateRequest(
                            metrics = metricsToAggregate,
                            timeRangeFilter = TimeRangeFilter.between(startOfToday, now)
                        )
                    )
                    steps = (aggResponse[StepsRecord.COUNT_TOTAL] ?: 0L).toInt().coerceAtLeast(0)
                    activeBurn = (aggResponse[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]
                        ?.inKilocalories ?: 0.0).roundToInt().coerceAtLeast(0)
                    totalBurn = (aggResponse[TotalCaloriesBurnedRecord.ENERGY_TOTAL]
                        ?.inKilocalories ?: 0.0).roundToInt().coerceAtLeast(0)
                }
            }

            // 2. Sleep duration: query from yesterday 12:00 to now.
            // Prefer summing sessions whose endTime falls in today (00:00..now);
            // if none end today, fall back to the most recently ended sleep session.
            val sleepHours = if (PERM_READ_SLEEP in granted) {
                runCatching {
                    val sleepWindowStart = today.minusDays(1).atTime(12, 0).atZone(zone).toInstant()
                    val sleepRecords = client.readRecords(
                        ReadRecordsRequest(
                            recordType = SleepSessionRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(sleepWindowStart, now)
                        )
                    ).records

                    val endedTodaySessions = sleepRecords.filter { session ->
                        !session.endTime.isBefore(startOfToday) && !session.endTime.isAfter(now)
                    }

                    val totalSleepMinutes = if (endedTodaySessions.isNotEmpty()) {
                        endedTodaySessions.sumOf { session ->
                            Duration.between(session.startTime, session.endTime)
                                .toMinutes()
                                .coerceAtLeast(0L)
                        }
                    } else {
                        val latestSession = sleepRecords.maxByOrNull { it.endTime }
                        if (latestSession != null) {
                            Duration.between(latestSession.startTime, latestSession.endTime)
                                .toMinutes()
                                .coerceAtLeast(0L)
                        } else {
                            0L
                        }
                    }

                    ((totalSleepMinutes / 60.0) * 10.0).roundToInt() / 10.0
                }.getOrDefault(0.0)
            } else {
                0.0
            }

            // 3. Resting heart rate: query past 48 hours, sort descending by time, take latest.
            // If empty, fall back to today's minimum bpm from regular HeartRateRecord.
            var restingHeartRate: Int? = null
            if (PERM_READ_RESTING_HEART_RATE in granted) {
                restingHeartRate = runCatching {
                    val rhrWindowStart = now.minus(Duration.ofHours(48))
                    val rhrRecords = client.readRecords(
                        ReadRecordsRequest(
                            recordType = RestingHeartRateRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(rhrWindowStart, now)
                        )
                    ).records

                    rhrRecords
                        .sortedByDescending { it.time }
                        .firstOrNull()
                        ?.beatsPerMinute
                        ?.toInt()
                        ?.takeIf { it > 0 }
                }.getOrNull()
            }

            if (restingHeartRate == null && PERM_READ_HEART_RATE in granted) {
                restingHeartRate = runCatching {
                    val hrRecords = client.readRecords(
                        ReadRecordsRequest(
                            recordType = HeartRateRecord::class,
                            timeRangeFilter = TimeRangeFilter.between(startOfToday, now)
                        )
                    ).records

                    hrRecords
                        .asSequence()
                        .flatMap { it.samples.asSequence() }
                        .map { it.beatsPerMinute.toInt() }
                        .filter { it > 0 }
                        .minOrNull()
                }.getOrNull()
            }

            HealthConnectTodaySnapshot(
                steps = steps,
                activeBurnKcal = activeBurn,
                totalBurnKcal = totalBurn,
                sleepHours = sleepHours,
                restingHeartRateBpm = restingHeartRate
            )
        }
    }
}
