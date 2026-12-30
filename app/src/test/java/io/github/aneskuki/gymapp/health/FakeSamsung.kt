package io.github.aneskuki.gymapp.health

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.aggregate.AggregationResultGroupedByPeriod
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
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.response.ReadRecordsResponse
import androidx.health.connect.client.testing.AggregationResult
import androidx.health.connect.client.testing.FakeHealthConnectClient
import androidx.health.connect.client.testing.FakePermissionController
import androidx.health.connect.client.units.Percentage
import androidx.health.connect.client.units.kilocalories
import androidx.health.connect.client.units.kilocaloriesPerDay
import androidx.health.connect.client.units.kilograms
import androidx.health.connect.client.units.meters
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

const val HISTORY = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY

val AllPermissions = listOf(
    StepsRecord::class, SleepSessionRecord::class, WeightRecord::class, BodyFatRecord::class, HeartRateRecord::class, OxygenSaturationRecord::class,
    Vo2MaxRecord::class, BasalMetabolicRateRecord::class, ExerciseSessionRecord::class, DistanceRecord::class, TotalCaloriesBurnedRecord::class,
).map { HealthPermission.getReadPermission(it) }.toSet() + HISTORY

/**
 * Health Connect mit Einträgen von [writer]. Der Nachbau beachtet Reihenfolge und Seitengröße nicht, das echte schon. Hier
 * passen höchstens zwei Einträge auf eine Seite. Tageswerte kommen aus [steps] und [pulse], mehr rechnet er nicht.
 */
class FakeSamsung(
    writer: String = SAMSUNG_HEALTH,
    private val permissions: FakePermissionController = FakePermissionController(grantAll = false),
    val fake: FakeHealthConnectClient = FakeHealthConnectClient(packageName = writer, permissionController = permissions),
) : HealthConnectClient by fake {
    /** Der Nachbau kennt das Verlaufsrecht nicht. */
    override val features = object : HealthConnectFeatures {
        override fun getFeatureStatus(feature: Int) = HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
    }

    var steps = mapOf<LocalDate, Long>()
    var pulse = mapOf<LocalDate, Long>()

    init {
        allow(AllPermissions)
    }

    fun allow(granted: Set<String>) = permissions.replaceGrantedPermissions(granted)

    override suspend fun <T : Record> readRecords(request: ReadRecordsRequest<T>): ReadRecordsResponse<T> {
        val all = fake.readRecords(ReadRecordsRequest(request.recordType, request.timeRangeFilter, request.dataOriginFilter)).records
        val oldestFirst = all.sortedBy { it.start }
        val sorted = if (request.ascendingOrder) oldestFirst else oldestFirst.reversed()
        val from = request.pageToken?.toInt() ?: 0
        val to = minOf(from + minOf(request.pageSize, 2), sorted.size)
        return ReadRecordsResponse(sorted.subList(from, to), pageToken = to.toString().takeIf { to < sorted.size })
    }

    override suspend fun aggregateGroupByPeriod(request: AggregateGroupByPeriodRequest): List<AggregationResultGroupedByPeriod> {
        fun days(values: Map<LocalDate, Long>, result: (Long) -> AggregationResult) =
            values.map { (day, value) -> AggregationResultGroupedByPeriod(result(value), day.atStartOfDay(), day.plusDays(1).atStartOfDay()) }
        return days(steps) { AggregationResult(metrics = mapOf(StepsRecord.COUNT_TOTAL to it)) } + days(pulse) { AggregationResult(metrics = mapOf(HeartRateRecord.BPM_AVG to it)) }
    }

    override suspend fun aggregate(request: AggregateRequest) = AggregationResult(metrics = mapOf(HeartRateRecord.BPM_AVG to 118L))

    private val Record.start
        get() = when (this) {
            is StepsRecord -> startTime
            is SleepSessionRecord -> startTime
            is WeightRecord -> time
            is BodyFatRecord -> time
            is HeartRateRecord -> startTime
            is OxygenSaturationRecord -> time
            is Vo2MaxRecord -> time
            is BasalMetabolicRateRecord -> time
            is ExerciseSessionRecord -> startTime
            is DistanceRecord -> startTime
            is TotalCaloriesBurnedRecord -> startTime
            else -> error("unbekannter Typ")
        }
}

private val UTC = ZoneOffset.UTC

fun weight(at: String, kilograms: Double) = WeightRecord(Instant.parse(at), UTC, kilograms.kilograms, Metadata.manualEntry())

fun bodyFat(at: String, percent: Double) = BodyFatRecord(Instant.parse(at), UTC, Percentage(percent), Metadata.manualEntry())

fun oxygen(at: String, percent: Double) = OxygenSaturationRecord(Instant.parse(at), UTC, Percentage(percent), Metadata.manualEntry())

fun rest(at: String, kcal: Double) = BasalMetabolicRateRecord(Instant.parse(at), UTC, kcal.kilocaloriesPerDay, Metadata.manualEntry())

fun vo2max(at: String, value: Double) = Vo2MaxRecord(Instant.parse(at), UTC, Metadata.manualEntry(), value, Vo2MaxRecord.MEASUREMENT_METHOD_OTHER)

fun steps(from: String, to: String, count: Long) = StepsRecord(Instant.parse(from), UTC, Instant.parse(to), UTC, count, Metadata.manualEntry())

fun sleep(from: String, to: String) = SleepSessionRecord(Instant.parse(from), UTC, Instant.parse(to), UTC, Metadata.manualEntry())

fun beats(at: String, pulse: Long) = Instant.parse(at).let { HeartRateRecord(it, UTC, it.plusSeconds(1), UTC, listOf(HeartRateRecord.Sample(it, pulse)), Metadata.manualEntry()) }

fun workout(from: String, to: String, sport: Int) = ExerciseSessionRecord(Instant.parse(from), UTC, Instant.parse(to), UTC, Metadata.manualEntry(), sport)

fun distance(from: String, to: String, meters: Double) = DistanceRecord(Instant.parse(from), UTC, Instant.parse(to), UTC, meters.meters, Metadata.manualEntry())

fun burned(from: String, to: String, kcal: Double) = TotalCaloriesBurnedRecord(Instant.parse(from), UTC, Instant.parse(to), UTC, kcal.kilocalories, Metadata.manualEntry())
