package io.github.aneskuki.gymapp.health

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.reflect.KClass

const val SAMSUNG_HEALTH = "com.sec.android.app.shealth"

data class StepsDay(val date: LocalDate, val count: Long)

data class WeightEntry(val date: LocalDate, val kilograms: Double)

data class SleepNight(val start: ZonedDateTime, val end: ZonedDateTime) {
    /** Eine Nacht zählt zu dem Tag, an dem man aufwacht. */
    val date: LocalDate get() = end.toLocalDate()
    val duration: Duration get() = Duration.between(start, end)
}

sealed interface Reading<out T> {
    data object NotAllowed : Reading<Nothing>
    data object Empty : Reading<Nothing>
    data class Found<T>(val newest: T, val oldest: T) : Reading<T>
}

data class HealthOverview(
    val steps: Reading<StepsDay>,
    val sleep: Reading<SleepNight>,
    val weight: Reading<WeightEntry>,
    /** Ohne dieses Recht liefert Health Connect nur die letzten 30 Tage. */
    val historyAllowed: Boolean,
)

/** Liest aus Health Connect nur das, was Samsung Health dort hineingeschrieben hat. */
class HealthConnectReader(
    private val client: HealthConnectClient,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val now: () -> Instant = Instant::now,
) {
    private val samsungOnly = setOf(DataOrigin(SAMSUNG_HEALTH))

    /** Die Rechte, nach denen die App fragt. Das Verlaufsrecht kennt nicht jede Version von Health Connect. */
    fun permissions(): Set<String> {
        val historyStatus = client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY)
        return listOf(StepsRecord::class, SleepSessionRecord::class, WeightRecord::class)
            .mapTo(mutableSetOf()) { HealthPermission.getReadPermission(it) }
            .apply {
                if (historyStatus == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE) {
                    add(HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY)
                }
            }
    }

    suspend fun read(): HealthOverview {
        val granted = client.permissionController.getGrantedPermissions()
        val historyAllowed = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY in granted
        val end = now()
        val range = if (historyAllowed) TimeRangeFilter.before(end) else TimeRangeFilter.between(end - THIRTY_DAYS, end)

        return HealthOverview(
            steps = newestAndOldest(StepsRecord::class, granted, range) { stepsOn(it.startTime.atZone(zone).toLocalDate()) },
            sleep = newestAndOldest(SleepSessionRecord::class, granted, range) {
                SleepNight(it.startTime.atZone(it.startZoneOffset ?: zone), it.endTime.atZone(it.endZoneOffset ?: zone))
            },
            weight = newestAndOldest(WeightRecord::class, granted, range) {
                WeightEntry(it.time.atZone(it.zoneOffset ?: zone).toLocalDate(), it.weight.inKilograms)
            },
            historyAllowed = historyAllowed,
        )
    }

    private suspend fun <R : Record, T> newestAndOldest(
        type: KClass<R>,
        granted: Set<String>,
        range: TimeRangeFilter,
        convert: suspend (R) -> T,
    ): Reading<T> {
        if (HealthPermission.getReadPermission(type) !in granted) return Reading.NotAllowed
        val newest = first(type, range, ascending = false) ?: return Reading.Empty
        val oldest = first(type, range, ascending = true) ?: newest
        return Reading.Found(convert(newest), convert(oldest))
    }

    private suspend fun <R : Record> first(type: KClass<R>, range: TimeRangeFilter, ascending: Boolean): R? =
        client.readRecords(ReadRecordsRequest(type, range, samsungOnly, ascending, pageSize = 1)).records.firstOrNull()

    private suspend fun stepsOn(day: LocalDate): StepsDay {
        val wholeDay = TimeRangeFilter.between(day.atStartOfDay(), day.plusDays(1).atStartOfDay())
        val total = client.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), wholeDay, samsungOnly))
        return StepsDay(day, total[StepsRecord.COUNT_TOTAL] ?: sumOfSteps(day))
    }

    /** Health Connect rechnet nur Apps zusammen, die dort unter "Datenquellen und Priorität" stehen. Samsung Health fehlt da oft. */
    private suspend fun sumOfSteps(day: LocalDate): Long {
        val wholeDay = TimeRangeFilter.between(day.atStartOfDay(zone).toInstant(), day.plusDays(1).atStartOfDay(zone).toInstant())
        var sum = 0L
        var page: String? = null
        do {
            val response = client.readRecords(ReadRecordsRequest(StepsRecord::class, wholeDay, samsungOnly, pageToken = page))
            sum += response.records.filter { it.startTime.atZone(zone).toLocalDate() == day }.sumOf { it.count }
            page = response.pageToken
        } while (page != null)
        return sum
    }

    private companion object {
        val THIRTY_DAYS: Duration = Duration.ofDays(30)
    }
}
