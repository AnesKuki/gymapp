package io.github.aneskuki.gymapp.domain.training

import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.Workout
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextWorkoutTest {
    private val monday = LocalDate.of(2026, 1, 5)

    private fun day(id: String, weekday: DayOfWeek?) = Workout(id, id, weekday, listOf(PlannedExercise("$id 1", "Squat")))

    private fun plan(vararg days: Workout) = Plan("plan", "Plan", days = days.toList())

    private fun trained(workoutId: String?, date: LocalDate) =
        Training("done", "done", workoutId, gymId = null, startedAt = date.atTime(18, 0).toInstant(ZoneOffset.UTC), endedAt = Instant.MAX)

    private fun Plan.next(today: LocalDate, latest: Training? = null) = nextWorkout(today, latest, ZoneOffset.UTC)?.let { it.workout.id to it.isToday }

    @Test
    fun `the day of the week decides, and after training the next one is up`() {
        val plan = plan(day("push", DayOfWeek.MONDAY), day("pull", DayOfWeek.WEDNESDAY))
        assertEquals("push" to true, plan.next(monday))
        assertEquals("pull" to false, plan.next(monday, trained("push", monday)))
        assertEquals("pull" to false, plan.next(monday.plusDays(1)))
        assertEquals("a free workout does not count", "push" to true, plan.next(monday, trained(null, monday)))
        assertEquals("last week does not count", "push" to true, plan.next(monday, trained("push", monday.minusDays(7))))
    }

    @Test
    fun `without days of the week the workouts take turns`() {
        val plan = plan(day("a", null), day("b", null))
        assertEquals("a" to true, plan.next(monday))
        assertEquals("b" to false, plan.next(monday, trained("a", monday)))
        assertEquals("a" to true, plan.next(monday.plusDays(2), trained("b", monday)))
    }

    @Test
    fun `days without exercises are left out`() {
        assertNull(plan(Workout("empty", "empty", DayOfWeek.MONDAY)).next(monday))
        assertEquals("pull" to false, plan(Workout("empty", "empty", DayOfWeek.MONDAY), day("pull", DayOfWeek.TUESDAY)).next(monday))
    }
}
