package io.github.aneskuki.gymapp.training

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.data.AppDatabase
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.progress.HistoryKey
import io.github.aneskuki.gymapp.domain.progress.of
import io.github.aneskuki.gymapp.domain.training.DoneSet
import io.github.aneskuki.gymapp.domain.training.TrainedExercise
import io.github.aneskuki.gymapp.domain.training.Training
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TrainingRepositoryTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).build()
    private val repository = TrainingRepository(database.trainingDao())

    private val start = Instant.parse("2026-03-02T17:00:00Z")
    private fun set(kg: Double, reps: Int, minute: Long) = DoneSet(kg, reps, start.plusSeconds(minute * 60))
    private val bench = TrainedExercise("a", "bench", SetGoal(3, 6, 8, 150), plannedId = "p1", sets = listOf(set(80.0, 8, 5), set(80.0, 7, 8)))
    private val row = TrainedExercise("b", "row", SetGoal(), isSkipped = true)
    private val push = Training("t", "Push", "w", "g", start, exercises = listOf(bench, row), note = "Schulter gut", restEndsAt = start.plusSeconds(630))

    private fun running() = runBlocking { repository.running.first() }

    private fun lastSets(id: String) = lastSets(HistoryKey(id))

    private fun lastSets(key: HistoryKey) = runBlocking { repository.history(key.exerciseId).first() }.of(key).lastOrNull()?.sets.orEmpty().map { it.weightKg to it.reps }

    @After
    fun close() = database.close()

    /** Ein zweites Repository sieht nur, was wirklich gespeichert ist, so wie die App nach einem Abbruch. */
    @Test
    fun `a running training is complete after the app was killed`() {
        runBlocking { repository.start(push) }
        assertEquals(push, runBlocking { TrainingRepository(database.trainingDao()).running.first() })
    }

    @Test
    fun `starting again continues the running training`() {
        runBlocking {
            repository.start(push)
            repository.start(push.copy(id = "other"))
        }
        assertEquals("t", running()?.id)
    }

    @Test
    fun `removed sets and swapped exercises are gone for good`() {
        runBlocking {
            repository.start(push)
            repository.change("t") { training -> training.changed("a") { it.copy(sets = it.sets.drop(1)) }.swapped("b", "pulldown", "c") }
        }
        val exercises = checkNotNull(running()).exercises
        assertEquals(listOf("a" to 1, "c" to 0), exercises.map { it.id to it.sets.size })
        assertEquals(7, exercises.first().sets.single().reps)
    }

    @Test
    fun `last time counts only finished trainings with sets, the newest first`() {
        val older = push.copy(id = "old", startedAt = start.minusSeconds(900_000), exercises = listOf(bench.copy(id = "o", sets = listOf(set(70.0, 8, -15_000)))))
        val skipped = push.copy(id = "new", startedAt = start.plusSeconds(900_000), exercises = listOf(bench.copy(id = "n", sets = emptyList())))
        listOf(older, push, skipped).forEach { training ->
            runBlocking {
                repository.start(training)
                repository.end(training.id, training.startedAt.plusSeconds(3600))
            }
        }
        assertEquals(listOf(80.0 to 8, 80.0 to 7), lastSets("bench"))
        assertEquals(emptyList<Pair<Double, Int>>(), lastSets("row"))

        runBlocking { repository.start(push.copy(id = "now", exercises = listOf(bench.copy(id = "x", sets = listOf(set(90.0, 5, 99)))))) }
        assertEquals(listOf(80.0 to 8, 80.0 to 7), lastSets("bench"))
        assertEquals("new", runBlocking { repository.latest.first() }?.id)
    }

    @Test
    fun `a machine has its own last time in every gym`() {
        listOf("a" to 100.0, "b" to 60.0, null to 40.0).forEachIndexed { day, (gymId, kg) ->
            val at = start.plusSeconds(day * 90_000L)
            runBlocking {
                repository.start(push.copy(id = "$gymId", gymId = gymId, startedAt = at, exercises = listOf(bench.copy(id = "in $gymId", sets = listOf(DoneSet(kg, 8, at))))))
                repository.end("$gymId", at.plusSeconds(600))
            }
        }
        assertEquals(listOf(100.0 to 8), lastSets(HistoryKey("bench", isPerGym = true, "a")))
        assertEquals(listOf(60.0 to 8), lastSets(HistoryKey("bench", isPerGym = true, "b")))
        assertEquals("trained without a gym", listOf(40.0 to 8), lastSets(HistoryKey("bench", isPerGym = true, null)))
        assertEquals(emptyList<Pair<Double, Int>>(), lastSets(HistoryKey("bench", isPerGym = true, "new")))
        assertEquals("the newest of all", listOf(40.0 to 8), lastSets(HistoryKey("bench")))
    }

    @Test
    fun `ending and deleting`() {
        runBlocking {
            repository.start(push)
            repository.end("t", start.plusSeconds(1800))
        }
        assertNull(running())
        assertEquals(start.plusSeconds(1800), runBlocking { repository.training("t").first() }?.endedAt)
        runBlocking { repository.delete("t") }
        assertNull(runBlocking { repository.training("t").first() })
        assertEquals(emptyList<Pair<Double, Int>>(), lastSets("bench"))
    }
}
