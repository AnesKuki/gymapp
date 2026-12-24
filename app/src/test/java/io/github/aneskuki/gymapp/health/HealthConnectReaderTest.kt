package io.github.aneskuki.gymapp.health

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.response.ReadRecordsResponse
import androidx.health.connect.client.testing.AggregationResult
import androidx.health.connect.client.testing.FakeHealthConnectClient
import androidx.health.connect.client.testing.FakePermissionController
import androidx.health.connect.client.testing.stubs.stub
import androidx.health.connect.client.units.kilograms
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HealthConnectReaderTest {
    private val now = Instant.parse("2024-06-30T12:00:00Z")
    private val readAll = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
    )
    private val history = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY

    private fun client(permissions: Set<String>, writer: String = SAMSUNG_HEALTH) = FakeHealthConnectClient(
        packageName = writer,
        permissionController = FakePermissionController(grantAll = false).apply { replaceGrantedPermissions(permissions) },
    )

    private fun read(client: HealthConnectClient) = runBlocking {
        HealthConnectReader(SortingClient(client), ZoneOffset.UTC) { now }.read()
    }

    private fun weight(date: String, kilograms: Double) = WeightRecord(
        time = Instant.parse("${date}T07:00:00Z"),
        zoneOffset = ZoneOffset.UTC,
        weight = kilograms.kilograms,
        metadata = Metadata.manualEntry(),
    )

    private fun steps(date: String, count: Long, hour: Int = 9) = StepsRecord(
        startTime = Instant.parse("${date}T%02d:00:00Z".format(hour)),
        startZoneOffset = ZoneOffset.UTC,
        endTime = Instant.parse("${date}T%02d:30:00Z".format(hour)),
        endZoneOffset = ZoneOffset.UTC,
        count = count,
        metadata = Metadata.manualEntry(),
    )

    @Test
    fun `finds the newest and the oldest weight, also beyond 30 days`() {
        val client = client(readAll + history)
        runBlocking { client.insertRecords(listOf(weight("2024-06-01", 81.0), weight("2024-03-01", 84.5), weight("2024-06-29", 80.2))) }

        assertEquals(
            Reading.Found(
                newest = WeightEntry(LocalDate.of(2024, 6, 29), 80.2),
                oldest = WeightEntry(LocalDate.of(2024, 3, 1), 84.5),
            ),
            read(client).weight,
        )
    }

    @Test
    fun `stays within 30 days without the history permission`() {
        val client = client(readAll)
        runBlocking { client.insertRecords(listOf(weight("2024-03-01", 84.5), weight("2024-06-10", 81.0), weight("2024-06-29", 80.2))) }

        val overview = read(client)

        assertEquals(LocalDate.of(2024, 6, 10), (overview.weight as Reading.Found).oldest.date)
        assertEquals(false, overview.historyAllowed)
    }

    // Die Tagessumme rechnet Health Connect selbst aus. Der Nachbau liefert dafür nur einen festen Wert.
    @Test
    fun `shows the daily total for the newest and the oldest day with steps`() {
        val client = client(readAll + history)
        client.overrides.aggregate = stub(AggregationResult(metrics = mapOf(StepsRecord.COUNT_TOTAL to 2000L)))
        runBlocking {
            client.insertRecords(listOf(steps("2024-04-02", 3000), steps("2024-06-30", 1200, hour = 8), steps("2024-06-30", 800, hour = 10)))
        }

        assertEquals(
            Reading.Found(StepsDay(LocalDate.of(2024, 6, 30), 2000), StepsDay(LocalDate.of(2024, 4, 2), 2000)),
            read(client).steps,
        )
    }

    // So antwortet Health Connect, wenn Samsung Health dort nicht unter "Datenquellen und Priorität" steht.
    @Test
    fun `adds up the steps itself when Health Connect leaves out Samsung Health`() {
        val client = client(readAll + history)
        client.overrides.aggregate = stub(AggregationResult())
        runBlocking {
            client.insertRecords(
                listOf(steps("2024-06-29", 9000)) + (7..11).map { steps("2024-06-30", 100, hour = it) },
            )
        }

        assertEquals(
            Reading.Found(StepsDay(LocalDate.of(2024, 6, 30), 500), StepsDay(LocalDate.of(2024, 6, 29), 9000)),
            read(client).steps,
        )
    }

    @Test
    fun `sleep belongs to the day you wake up`() {
        val client = client(readAll + history)
        val start = Instant.parse("2024-06-28T22:30:00Z")
        val end = Instant.parse("2024-06-29T06:15:00Z")
        runBlocking {
            client.insertRecords(listOf(SleepSessionRecord(start, ZoneOffset.UTC, end, ZoneOffset.UTC, Metadata.manualEntry())))
        }

        val night = (read(client).sleep as Reading.Found).newest

        assertEquals(LocalDate.of(2024, 6, 29), night.date)
        assertEquals(465L, night.duration.toMinutes())
    }

    @Test
    fun `ignores data from other apps`() {
        val client = client(readAll + history, writer = "com.example.other")
        runBlocking { client.insertRecords(listOf(weight("2024-06-29", 80.2))) }

        assertEquals(Reading.Empty, read(client).weight)
    }

    @Test
    fun `reads only what is allowed`() {
        val overview = read(client(setOf(HealthPermission.getReadPermission(StepsRecord::class))))

        assertEquals(Reading.Empty, overview.steps)
        assertEquals(Reading.NotAllowed, overview.sleep)
        assertEquals(Reading.NotAllowed, overview.weight)
    }
}

/** Der Nachbau beachtet Reihenfolge und Seitengröße nicht, das echte Health Connect schon. Hier passen höchstens zwei Einträge auf eine Seite. */
private class SortingClient(private val fake: HealthConnectClient) : HealthConnectClient by fake {
    override suspend fun <T : Record> readRecords(request: ReadRecordsRequest<T>): ReadRecordsResponse<T> {
        val all = fake.readRecords(ReadRecordsRequest(request.recordType, request.timeRangeFilter, request.dataOriginFilter)).records
        val oldestFirst = all.sortedBy {
            when (it) {
                is StepsRecord -> it.startTime
                is SleepSessionRecord -> it.startTime
                is WeightRecord -> it.time
                else -> error("unbekannter Typ")
            }
        }
        val sorted = if (request.ascendingOrder) oldestFirst else oldestFirst.reversed()
        val from = request.pageToken?.toInt() ?: 0
        val to = minOf(from + minOf(request.pageSize, 2), sorted.size)
        return ReadRecordsResponse(sorted.subList(from, to), pageToken = to.toString().takeIf { to < sorted.size })
    }
}
