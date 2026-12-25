package io.github.aneskuki.gymapp.domain.training

import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingTest {
    private val start = Instant.parse("2026-03-02T17:00:00Z")
    private fun set(kg: Double, reps: Int = 8, minute: Long = 0) = DoneSet(kg, reps, start.plusSeconds(minute * 60))
    private fun exercise(id: String, sets: Int = 2, done: List<DoneSet> = emptyList()) = TrainedExercise(id, "exercise $id", SetGoal(sets), "planned $id", done)
    private fun training(vararg exercises: TrainedExercise) = Training("t", "Push", "w", null, start, exercises = exercises.toList())

    @Test
    fun `starts with everything from the workout`() {
        val workout = Workout("w", "Push", exercises = listOf(PlannedExercise("p", "Pushups", SetGoal(4))))
        val training = Training.of(workout, "Push", "gym", start)
        val only = training.exercises.single()
        assertEquals(listOf("Pushups", 4, "p"), listOf(only.exerciseId, only.goal.sets, only.plannedId))
        assertEquals("w", training.workoutId)
        assertTrue(Training.of(null, "Frei", null, start).exercises.isEmpty())
    }

    @Test
    fun `the next set starts with the values from last time`() {
        val last = listOf(set(80.0, 8), set(80.0, 7), set(75.0, 9))
        assertEquals(80.0 to 8, exercise("a").nextSet(last, 20.0))
        assertEquals(80.0 to 7, exercise("a", done = listOf(set(80.0, 10))).nextSet(last, 20.0))
        assertEquals(75.0 to 9, exercise("a", done = listOf(set(80.0), set(80.0))).nextSet(last, 20.0))
        // Heute liegt mehr auf, und mehr Sätze als letztes Mal gibt es auch.
        assertEquals(82.5 to 6, exercise("a", done = listOf(set(82.5, 6))).nextSet(last, 20.0))
        assertEquals(75.0 to 9, exercise("a", done = last).nextSet(last, 20.0))
        assertEquals(20.0 to 12, exercise("a").nextSet(emptyList(), 20.0))
    }

    @Test
    fun `continues with the exercise trained last, then with the next open one`() {
        val first = exercise("a")
        assertEquals("a", training(first, exercise("b")).current()?.id)
        // Die zweite Übung kam zuerst dran und ist noch nicht fertig.
        assertEquals("b", training(first, exercise("b", done = listOf(set(50.0)))).current()?.id)
        val done = exercise("b", done = listOf(set(50.0), set(50.0)))
        assertEquals("c", training(first, done, exercise("c")).current()?.id)
        assertEquals("a", training(first, done, exercise("c").copy(isSkipped = true)).current()?.id)
        assertNull(training(done).current())
    }

    @Test
    fun `swapping keeps the sets that are already done`() {
        val fresh = training(exercise("a", 3), exercise("b")).swapped("a", "new", "n")
        assertEquals(listOf("new", "exercise b"), fresh.exercises.map { it.exerciseId })
        assertEquals("planned a", fresh.exercises.first().plannedId)

        val started = training(exercise("a", 3, listOf(set(50.0))), exercise("b")).swapped("a", "new", "n")
        assertEquals(listOf("exercise a", "new", "exercise b"), started.exercises.map { it.exerciseId })
        assertEquals(listOf(1, 2, 2), started.exercises.map { it.goal.sets })
        assertTrue(started.exercises.first().isDone)
        assertEquals("n", started.current()?.id)
    }

    @Test
    fun `counts sets and moved weight, a new set brings a skipped exercise back`() {
        val training = training(exercise("a", done = listOf(set(80.0, 8), set(82.5, 6))), exercise("b").copy(isSkipped = true)).withSet("b", set(0.0, 12))
        assertEquals(3, training.setCount)
        assertEquals(1135.0, training.movedKg, 0.0)
        assertTrue(training.exercises.last().isOpen)
    }

    @Test
    fun `every set starts the rest of its exercise, except the very last one`() {
        val pair = training(exercise("a", 1).copy(goal = SetGoal(1, restSeconds = 120)), exercise("b", 2).copy(goal = SetGoal(2, restSeconds = 60)))
        val first = pair.withSet("a", set(80.0))
        assertEquals(120, first.restLeft(start))
        assertEquals(120, first.restSeconds)
        assertEquals(1, first.restLeft(start.plusMillis(119_001)))
        assertEquals(0, first.restLeft(start.plusSeconds(500)))

        // Der nächste Satz beginnt eine neue Pause, auch wenn die alte noch läuft.
        val second = first.withSet("b", set(50.0, minute = 1))
        assertEquals(60, second.restLeft(start.plusSeconds(60)))
        assertNull(second.withSet("b", set(50.0, minute = 3)).restEndsAt)
        assertNull(training(exercise("a").copy(goal = SetGoal(2, restSeconds = 0))).withSet("a", set(50.0)).restEndsAt)
        assertNull(second.ended(start.plusSeconds(70)).restEndsAt)
    }

    @Test
    fun `a rest can get longer, and it ends when its set is deleted`() {
        val resting = training(exercise("a", 3)).withSet("a", set(80.0)).withSet("a", set(80.0, minute = 2))
        val longer = resting.restLonger(15, start.plusSeconds(130))
        assertEquals(105, longer.restSeconds)
        assertEquals(95, longer.restLeft(start.plusSeconds(130)))
        // Ist sie schon vorbei, zählen die Sekunden ab jetzt.
        assertEquals(15, resting.restLonger(15, start.plusSeconds(900)).restLeft(start.plusSeconds(900)))

        assertEquals(resting.restEndsAt, resting.withoutSet("a", 0).restEndsAt)
        assertNull(resting.withoutSet("a", 1).restEndsAt)
    }

    @Test
    fun `a forgotten training ends with its last set`() {
        val training = training(exercise("a", done = listOf(set(80.0, minute = 40))))
        assertEquals(start.plusSeconds(3000), training.ended(start.plusSeconds(3000)).endedAt)
        assertEquals(start.plusSeconds(2400), training.ended(start.plusSeconds(90_000)).endedAt)
        assertEquals(start.plusSeconds(90_000), training().ended(start.plusSeconds(90_000)).endedAt)
    }
}
