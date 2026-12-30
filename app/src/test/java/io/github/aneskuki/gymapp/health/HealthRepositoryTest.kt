package io.github.aneskuki.gymapp.health

import android.content.Context
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.data.AppDatabase
import io.github.aneskuki.gymapp.domain.health.HealthKind
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HealthRepositoryTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).build()
    private var samsung: FakeSamsung? = FakeSamsung()
    private var now = Instant.parse("2024-06-30T12:00:00Z")
    private val repository = HealthRepository(database.healthDao(), { samsung }, { ZoneOffset.UTC }, { now })

    @After
    fun close() = database.close()

    private fun add(vararg records: Record) = runBlocking { checkNotNull(samsung).insertRecords(records.toList()) }

    private fun sync(everything: Boolean = false) = runBlocking { repository.sync(everything) }

    private fun day(month: Int, day: Int) = LocalDate.of(2024, month, day)

    private fun values(kind: HealthKind) = runBlocking { repository.values.first()[kind].orEmpty().associate { it.day to it.value } }

    private fun workouts() = runBlocking { repository.workouts.first() }

    @Test
    fun `reads every value and takes the newest of a day`() {
        checkNotNull(samsung).pulse = mapOf(day(6, 29) to 64L)
        add(
            weight("2024-06-29T07:00:00Z", 80.2), weight("2024-06-29T21:00:00Z", 81.0), weight("2024-03-01T07:00:00Z", 84.5),
            bodyFat("2024-06-29T07:00:00Z", 18.4), rest("2024-06-29T07:00:00Z", 1850.0), vo2max("2024-06-28T07:00:00Z", 44.0),
            oxygen("2024-06-29T02:00:00Z", 94.0), oxygen("2024-06-29T03:00:00Z", 96.0), beats("2024-06-29T03:00:00Z", 50),
            sleep("2024-06-28T22:30:00Z", "2024-06-29T06:15:00Z"), sleep("2024-06-29T13:00:00Z", "2024-06-29T13:30:00Z"),
        )

        sync()

        assertEquals(mapOf(day(3, 1) to 84.5, day(6, 29) to 81.0), values(HealthKind.WEIGHT))
        assertEquals(mapOf(day(6, 29) to 18.4), values(HealthKind.BODY_FAT))
        assertEquals(1850.0, values(HealthKind.RESTING_KCAL).getValue(day(6, 29)), .01)
        assertEquals(mapOf(day(6, 28) to 44.0), values(HealthKind.VO2MAX))
        assertEquals(mapOf(day(6, 29) to 95.0), values(HealthKind.OXYGEN))
        assertEquals(mapOf(day(6, 29) to 64.0), values(HealthKind.PULSE))
        // Die Nacht zählt zum Aufwachtag, der Mittagsschlaf kommt dazu.
        assertEquals(mapOf(day(6, 29) to 465.0 + 30), values(HealthKind.SLEEP))
        assertNull(repository.state.value.failure)
        assertTrue(repository.state.value.access.isComplete)
    }

    /** Ohne Samsung Health unter „Datenquellen und Priorität“ hat Health Connect keine Tagessumme. */
    @Test
    fun `steps use the daily total and otherwise their own sum`() {
        checkNotNull(samsung).steps = mapOf(day(6, 29) to 9000L)
        add(
            steps("2024-06-29T09:00:00Z", "2024-06-29T09:30:00Z", 6000), steps("2024-06-29T09:10:00Z", "2024-06-29T09:40:00Z", 5000),
            *(7..11).map { steps("2024-06-30T%02d:00:00Z".format(it), "2024-06-30T%02d:30:00Z".format(it), 100) }.toTypedArray(),
        )

        sync()

        assertEquals(mapOf(day(6, 29) to 9000.0, day(6, 30) to 500.0), values(HealthKind.STEPS))
    }

    @Test
    fun `syncing three times doubles nothing and follows changes`() {
        add(weight("2024-03-01T07:00:00Z", 84.5), weight("2024-06-29T07:00:00Z", 80.2), steps("2024-06-30T09:00:00Z", "2024-06-30T09:30:00Z", 500))
        add(workout("2024-06-30T09:00:00Z", "2024-06-30T09:30:00Z", ExerciseSessionRecord.EXERCISE_TYPE_WALKING))
        repeat(3) { sync() }

        assertEquals(mapOf(day(3, 1) to 84.5, day(6, 29) to 80.2), values(HealthKind.WEIGHT))
        assertEquals(mapOf(day(6, 30) to 500.0), values(HealthKind.STEPS))
        assertEquals(1, workouts().size)

        // Am nächsten Tag: ein neuer Wert, einer vom Vortag ist in Samsung Health gelöscht.
        now = Instant.parse("2024-07-01T12:00:00Z")
        runBlocking { checkNotNull(samsung).deleteRecords(WeightRecord::class, TimeRangeFilter.after(Instant.parse("2024-06-20T00:00:00Z"))) }
        add(weight("2024-07-01T07:00:00Z", 79.8))
        sync()

        assertEquals(mapOf(day(3, 1) to 84.5, day(7, 1) to 79.8), values(HealthKind.WEIGHT))
    }

    @Test
    fun `reads 30 days first and the rest once the history is allowed`() {
        checkNotNull(samsung).allow(AllPermissions - HISTORY)
        add(weight("2024-03-01T07:00:00Z", 84.5), weight("2024-06-10T07:00:00Z", 81.0))
        sync()
        assertEquals(setOf(day(6, 10)), values(HealthKind.WEIGHT).keys)
        assertEquals(false, repository.state.value.access.isComplete)

        checkNotNull(samsung).allow(AllPermissions)
        sync()
        assertEquals(setOf(day(3, 1), day(6, 10)), values(HealthKind.WEIGHT).keys)

        // Ist das Recht wieder weg, bleibt das Gelesene stehen, auch wenn alles neu gelesen wird.
        checkNotNull(samsung).allow(AllPermissions - HISTORY)
        sync(everything = true)
        assertEquals(setOf(day(3, 1), day(6, 10)), values(HealthKind.WEIGHT).keys)
    }

    @Test
    fun `keeps values and says so when access is taken away`() {
        add(weight("2024-06-29T07:00:00Z", 80.2))
        sync()

        checkNotNull(samsung).allow(setOf(HealthPermission.getReadPermission(StepsRecord::class)))
        sync()

        assertEquals(setOf(HealthKind.STEPS), repository.state.value.access.kinds)
        assertTrue(HealthKind.WEIGHT in runBlocking { repository.syncs.first() })
        assertEquals(mapOf(day(6, 29) to 80.2), values(HealthKind.WEIGHT))
    }

    @Test
    fun `the newer of a measured and a typed weight counts`() = runBlocking {
        add(weight("2024-06-30T07:00:00Z", 80.2))
        sync()
        repository.saveWeight(day(6, 30), 79.5)
        assertEquals(mapOf(day(6, 30) to 79.5), values(HealthKind.WEIGHT))

        // Der Abgleich lässt das Getippte in Ruhe.
        sync(everything = true)
        assertEquals(mapOf(day(6, 30) to 79.5), values(HealthKind.WEIGHT))

        now = Instant.parse("2024-06-30T20:00:00Z")
        add(weight("2024-06-30T19:00:00Z", 80.9))
        sync()
        assertEquals(mapOf(day(6, 30) to 80.9), values(HealthKind.WEIGHT))

        repository.saveWeight(day(6, 30), 80.0)
        repository.deleteWeight(day(6, 30))
        assertEquals(mapOf(day(6, 30) to 80.9), values(HealthKind.WEIGHT))
    }

    @Test
    fun `workouts carry the distance and calories of their time`() {
        add(
            workout("2024-06-29T08:00:00Z", "2024-06-29T08:40:00Z", ExerciseSessionRecord.EXERCISE_TYPE_RUNNING),
            workout("2024-06-29T18:00:00Z", "2024-06-29T18:20:00Z", ExerciseSessionRecord.EXERCISE_TYPE_YOGA),
            distance("2024-06-29T08:00:00Z", "2024-06-29T08:20:00Z", 3000.0), distance("2024-06-29T08:20:00Z", "2024-06-29T08:40:00Z", 2500.0),
            distance("2024-06-29T12:00:00Z", "2024-06-29T12:10:00Z", 700.0), burned("2024-06-29T08:00:00Z", "2024-06-29T08:40:00Z", 420.0),
        )

        sync()

        val (run, yoga) = workouts()
        assertEquals(listOf(5500.0, 420.0, 118), listOf(run.meters, run.kcal?.let { Math.round(it).toDouble() }, run.pulse))
        assertEquals(listOf(null, null), listOf(yoga.meters, yoga.kcal))
    }

    @Test
    fun `ignores other apps`() {
        samsung = FakeSamsung(writer = "com.example.other")
        add(weight("2024-06-29T07:00:00Z", 80.2))

        sync()

        assertEquals(emptyMap<LocalDate, Double>(), values(HealthKind.WEIGHT))
    }

    @Test
    fun `works without Health Connect`() {
        samsung = null

        sync()

        assertEquals(SyncState(isAvailable = false), repository.state.value)
    }
}
