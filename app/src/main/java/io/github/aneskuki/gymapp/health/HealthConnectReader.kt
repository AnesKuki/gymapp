package io.github.aneskuki.gymapp.health

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.Vo2MaxRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import io.github.aneskuki.gymapp.data.HealthReading
import io.github.aneskuki.gymapp.data.HealthSyncRow
import io.github.aneskuki.gymapp.data.HealthValue
import io.github.aneskuki.gymapp.data.WatchWorkout
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.domain.health.minutesTogether
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.TreeMap
import kotlin.reflect.KClass

const val SAMSUNG_HEALTH = "com.sec.android.app.shealth"

/** Was die App lesen darf. */
data class HealthAccess(
    val kinds: Set<HealthKind>,
    /** Ohne dieses Recht liefert Health Connect nur die letzten 30 Tage. */
    val hasHistory: Boolean,
    /** Es fehlt kein einziges Recht mehr. */
    val isComplete: Boolean,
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
        val extra = listOf(DistanceRecord::class, TotalCaloriesBurnedRecord::class)
        return (HealthKind.entries.map { it.record } + extra).mapTo(mutableSetOf()) { HealthPermission.getReadPermission(it) }.apply {
            if (historyStatus == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE) add(HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY)
        }
    }

    suspend fun access(): HealthAccess {
        val granted = client.permissionController.getGrantedPermissions()
        return HealthAccess(
            kinds = HealthKind.entries.filterTo(mutableSetOf()) { it.record.isIn(granted) },
            hasHistory = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY in granted,
            isComplete = granted.containsAll(permissions()),
        )
    }

    /** Liest [kind] ab dem Tag [since], ohne ihn alles, was erlaubt ist. */
    suspend fun read(kind: HealthKind, since: LocalDate?, access: HealthAccess): HealthReading {
        val end = now()
        // Der erste der 30 Tage ist nur zum Teil lesbar. Er zählt nicht mit, sonst ersetzt ein halber Tag einen ganzen.
        val earliest = end.atZone(zone).toLocalDate().minusDays(28)
        val from = if (access.hasHistory) since else maxOf(since ?: earliest, earliest)
        // Einen Tag früher, denn der Schlaf beginnt am Abend davor.
        val range = if (from == null) TimeRangeFilter.before(end) else TimeRangeFilter.between(from.minusDays(1).atStartOfDay(zone).toInstant(), end)
        val sync = HealthSyncRow(kind, end, access.hasHistory)
        val start = from?.atStartOfDay(zone)?.toInstant()
        if (kind == HealthKind.WORKOUT) return HealthReading(sync, from, start, workouts = workouts(range, start ?: Instant.EPOCH))

        val values = when (kind) {
            HealthKind.STEPS -> steps(range)
            HealthKind.SLEEP -> sleep(range)
            HealthKind.PULSE -> pulse(range, end)
            HealthKind.WEIGHT -> newest(kind, range) { r: WeightRecord -> Measured(r.time, r.zoneOffset, r.weight.inKilograms) }
            HealthKind.BODY_FAT -> newest(kind, range) { r: BodyFatRecord -> Measured(r.time, r.zoneOffset, r.percentage.value) }
            HealthKind.VO2MAX -> newest(kind, range) { r: Vo2MaxRecord -> Measured(r.time, r.zoneOffset, r.vo2MillilitersPerMinuteKilogram) }
            HealthKind.RESTING_KCAL -> newest(kind, range) { r: BasalMetabolicRateRecord -> Measured(r.time, r.zoneOffset, r.basalMetabolicRate.inKilocaloriesPerDay) }
            HealthKind.OXYGEN -> byDay<OxygenSaturationRecord>(range) { Measured(it.time, it.zoneOffset, it.percentage.value) }
                .map { (day, all) -> HealthValue(kind, day, all.map { it.value }.average(), all.maxOf { it.at }) }
            HealthKind.WORKOUT -> error("hat keine Tageswerte")
        }
        return HealthReading(sync, from, start, values = values.filter { from == null || it.day >= from })
    }

    private class Measured(val at: Instant, val offset: ZoneOffset?, val value: Double)

    private suspend inline fun <reified R : Record> byDay(range: TimeRangeFilter, crossinline measure: (R) -> Measured): Map<LocalDate, List<Measured>> =
        all(R::class, range).map { measure(it) }.groupBy { it.at.atZone(it.offset ?: zone).toLocalDate() }

    /** Bei mehreren Werten am Tag gilt der neueste. */
    private suspend inline fun <reified R : Record> newest(kind: HealthKind, range: TimeRangeFilter, crossinline measure: (R) -> Measured): List<HealthValue> =
        byDay(range, measure).map { (day, all) -> all.maxBy { it.at }.let { HealthValue(kind, day, it.value, it.at) } }

    /**
     * Health Connect rechnet nur Apps zusammen, die dort unter „Datenquellen und Priorität“ stehen. Samsung Health fehlt da
     * oft, dann zählt die eigene Summe.
     */
    private suspend fun steps(range: TimeRangeFilter): List<HealthValue> {
        val own = all(StepsRecord::class, range).groupBy { it.startTime.atZone(zone).toLocalDate() }
        val first = own.keys.minOrNull() ?: return emptyList()
        val totals = daily(StepsRecord.COUNT_TOTAL, first, own.keys.max())
        return own.map { (day, records) -> HealthValue(HealthKind.STEPS, day, (totals[day] ?: records.sumOf { it.count }).toDouble(), records.maxOf { it.endTime }) }
    }

    private suspend fun sleep(range: TimeRangeFilter): List<HealthValue> =
        all(SleepSessionRecord::class, range).groupBy { it.endTime.atZone(it.endZoneOffset ?: zone).toLocalDate() }.map { (day, nights) ->
            HealthValue(HealthKind.SLEEP, day, minutesTogether(nights.map { it.startTime to it.endTime }).toDouble(), nights.maxOf { it.endTime })
        }

    /** Die Uhr misst ständig. Den Schnitt rechnet Health Connect, sonst müsste die App jede Messung laden. */
    private suspend fun pulse(range: TimeRangeFilter, end: Instant): List<HealthValue> {
        val first = client.readRecords(ReadRecordsRequest(HeartRateRecord::class, range, samsungOnly, pageSize = 1)).records.firstOrNull() ?: return emptyList()
        return daily(HeartRateRecord.BPM_AVG, first.startTime.atZone(zone).toLocalDate(), end.atZone(zone).toLocalDate())
            .map { (day, beats) -> HealthValue(HealthKind.PULSE, day, beats.toDouble(), minOf(end, day.plusDays(1).atStartOfDay(zone).toInstant())) }
    }

    private suspend fun <T : Any> daily(metric: AggregateMetric<T>, first: LocalDate, last: LocalDate): Map<LocalDate, T> {
        val days = TimeRangeFilter.between(first.atStartOfDay(), last.plusDays(1).atStartOfDay())
        return client.aggregateGroupByPeriod(AggregateGroupByPeriodRequest(setOf(metric), days, Period.ofDays(1), samsungOnly))
            .mapNotNull { day -> day.result[metric]?.let { day.startTime.toLocalDate() to it } }.toMap()
    }

    private suspend fun workouts(range: TimeRangeFilter, start: Instant): List<WatchWorkout> {
        val sessions = all(ExerciseSessionRecord::class, range).filter { it.startTime >= start }
        if (sessions.isEmpty()) return emptyList()
        val granted = client.permissionController.getGrantedPermissions()
        val byStart = TreeMap(sessions.associateBy { it.startTime })

        /** Health Connect sammelt Strecke und Kalorien für sich. Zusammen gehört, was in die Zeit des Workouts fällt. */
        suspend fun <R : Record> sums(type: KClass<R>, startOf: (R) -> Instant, value: (R) -> Double): Map<String, Double> =
            if (!type.isIn(granted)) emptyMap() else all(type, range).mapNotNull { record ->
                byStart.floorEntry(startOf(record))?.value?.takeIf { startOf(record) < it.endTime }?.let { it.metadata.id to value(record) }
            }.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }

        val meters = sums(DistanceRecord::class, { it.startTime }) { it.distance.inMeters }
        val kcal = sums(TotalCaloriesBurnedRecord::class, { it.startTime }) { it.energy.inKilocalories }
        // shortcut: Jeder Puls ist eine eigene Abfrage, und Health Connect begrenzt deren Zahl. Deshalb bekommen ihn nur die neuesten 300 Workouts.
        val pulse = if (!HeartRateRecord::class.isIn(granted)) emptyMap() else sessions.sortedByDescending { it.startTime }.take(300).associate { session ->
            val during = AggregateRequest(setOf(HeartRateRecord.BPM_AVG), TimeRangeFilter.between(session.startTime, session.endTime), samsungOnly)
            session.metadata.id to client.aggregate(during)[HeartRateRecord.BPM_AVG]?.toInt()
        }
        return sessions.map {
            val id = it.metadata.id
            WatchWorkout(id, it.exerciseType, it.title.orEmpty(), it.startTime, it.endTime, meters[id], kcal[id], pulse[id])
        }
    }

    private suspend fun <R : Record> all(type: KClass<R>, range: TimeRangeFilter): List<R> = buildList {
        var page: String? = null
        do {
            val response = client.readRecords(ReadRecordsRequest(type, range, samsungOnly, pageToken = page))
            addAll(response.records)
            page = response.pageToken
        } while (page != null)
    }

    private fun KClass<out Record>.isIn(granted: Set<String>) = HealthPermission.getReadPermission(this) in granted

    private val HealthKind.record: KClass<out Record>
        get() = when (this) {
            HealthKind.STEPS -> StepsRecord::class
            HealthKind.SLEEP -> SleepSessionRecord::class
            HealthKind.WEIGHT -> WeightRecord::class
            HealthKind.BODY_FAT -> BodyFatRecord::class
            HealthKind.PULSE -> HeartRateRecord::class
            HealthKind.OXYGEN -> OxygenSaturationRecord::class
            HealthKind.VO2MAX -> Vo2MaxRecord::class
            HealthKind.RESTING_KCAL -> BasalMetabolicRateRecord::class
            HealthKind.WORKOUT -> ExerciseSessionRecord::class
        }
}
