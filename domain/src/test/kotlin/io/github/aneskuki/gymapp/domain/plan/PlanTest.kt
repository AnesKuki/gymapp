package io.github.aneskuki.gymapp.domain.plan

import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanTest {
    private val bench = PlannedExercise("e1", "bench", SetGoal(sets = 4, minReps = 6, maxReps = 8, restSeconds = 150))
    private val row = PlannedExercise("e2", "row")
    private val upper = Workout("d1", "Oberkörper", DayOfWeek.MONDAY, listOf(bench, row))
    private val lower = Workout("d2", "Unterkörper", DayOfWeek.WEDNESDAY)
    private val plan = Plan("p", "Kraftplan", isActive = true, days = listOf(upper, lower))

    @Test
    fun `a goal stays within its limits`() {
        val goal = SetGoal()
        assertEquals(1, goal.withSets(0).sets)
        assertEquals(10, goal.withSets(11).sets)
        assertEquals(1, goal.withMinReps(0).minReps)
        assertEquals(50, goal.withMaxReps(51).maxReps)
        assertEquals(0, goal.withRest(-15).restSeconds)
        assertEquals(600, goal.withRest(615).restSeconds)
    }

    @Test
    fun `lower and upper reps push each other instead of crossing`() {
        val goal = SetGoal(minReps = 8, maxReps = 8)
        assertEquals(SetGoal(minReps = 9, maxReps = 9), goal.withMinReps(9))
        assertEquals(SetGoal(minReps = 7, maxReps = 7), goal.withMaxReps(7))
    }

    @Test
    fun `the length of a workout comes from sets, reps and rest`() {
        // 4 × (8 × 4 s + 150 s) + 3 × (12 × 4 s + 90 s) = 1142 s, also gut 19 Minuten.
        assertEquals(20, upper.minutes)
        assertEquals(0, lower.minutes)
    }

    @Test
    fun `days are sorted by weekday, those without one come last`() {
        val free = Workout("d3", "Arme")
        val early = Workout("d4", "Beine", DayOfWeek.TUESDAY)
        assertEquals(listOf(upper, early, lower, free), plan.withDay(free).withDay(early).days)
    }

    @Test
    fun `a changed day replaces the old one`() {
        val renamed = upper.copy(name = "Push")
        assertEquals(listOf(renamed, lower), plan.withDay(renamed).days)
    }

    @Test
    fun `a new day gets a weekday with room around it`() {
        assertEquals(DayOfWeek.FRIDAY, plan.freeWeekday())
        assertEquals(DayOfWeek.MONDAY, plan.copy(days = emptyList()).freeWeekday())
        val full = DayOfWeek.entries.fold(plan) { filled, day -> filled.withDay(Workout(day.name, "", day)) }
        assertNull(full.freeWeekday())
    }

    @Test
    fun `the next day is today or the closest one after it`() {
        assertEquals(upper, plan.nextDay(DayOfWeek.MONDAY))
        assertEquals(lower, plan.nextDay(DayOfWeek.TUESDAY))
        assertEquals(upper, plan.nextDay(DayOfWeek.SUNDAY))
        assertEquals("d3", Plan("p", "", days = listOf(Workout("d3", ""), Workout("d4", ""))).nextDay(DayOfWeek.MONDAY)?.id)
        assertNull(Plan("p", "").nextDay(DayOfWeek.MONDAY))
    }

    @Test
    fun `a copy has the same content, but nothing in common with the original`() {
        val copy = plan.duplicate("Kraftplan Kopie")

        assertEquals("Kraftplan Kopie", copy.name)
        assertEquals(false, copy.isActive)
        fun Plan.content() = days.map { day -> Triple(day.name, day.weekday, day.exercises.map { it.exerciseId to it.goal }) }
        assertEquals(plan.content(), copy.content())

        fun Plan.ids() = days.flatMap { day -> day.exercises.map { it.id } + day.id } + id
        assertTrue(plan.ids().intersect(copy.ids().toSet()).isEmpty())
        assertEquals(copy.ids().size, copy.ids().distinct().size)
    }
}
