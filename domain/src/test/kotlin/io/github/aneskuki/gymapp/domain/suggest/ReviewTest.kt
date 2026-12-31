package io.github.aneskuki.gymapp.domain.suggest

import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.profile.Experience
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.domain.profile.Goal
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.profile.Sex
import io.github.aneskuki.gymapp.domain.targets.dailyTargets
import io.github.aneskuki.gymapp.domain.targets.withKcal
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewTest {
    private val year = 2026
    private val profile = Profile(Goal.BUILD_MUSCLE, Sex.MALE, 1996, 180, 80.0, 84.0, Experience.BEGINNER, 3, 60)
    private val now = dailyTargets(profile, year)
    private val catalog = ExerciseCatalog(listOf("bench", "squat", "row").map { Exercise(it, it, it, setOf(FocusArea.CHEST), Gear.BARBELL, Movement.PUSH) }, isGerman = true)

    private fun day(weekday: DayOfWeek?, vararg exercises: Pair<String, SetGoal>) =
        Workout("$weekday", "Tag", weekday, exercises.mapIndexed { place, (id, goal) -> PlannedExercise("$place", id, goal) })

    private fun plan(vararg days: Workout) = Plan("p", "Plan", days = days.toList())

    private fun review(plan: Plan? = null, kcal: Int? = null, protein: Int? = null, current: Plan? = null) =
        Proposal(listOf("Weil."), plan, kcal, protein).review(profile, current, catalog, year)

    @Test
    fun `good changes pass, what stays the same is no change`() {
        val new = plan(day(DayOfWeek.MONDAY, "bench" to SetGoal(4, 6, 8, 150)))
        val good = review(new, now.kcal + 150, 160)
        assertEquals(Review(listOf("Weil."), new, now.kcal + 150, 2.0, emptyList()), good)
        assertTrue(good.hasChanges)

        val same = review(new, now.kcal, now.proteinGrams, current = new.copy(id = "other", name = "Anders"))
        assertFalse(same.hasChanges)
        assertEquals(emptyList<Refusal>(), same.refusals)
    }

    @Test
    fun `a bad plan is refused as a whole, but the targets still count`() {
        val fine = "bench" to SetGoal()
        val unknown = review(plan(day(DayOfWeek.MONDAY, fine, "made_up" to SetGoal())), now.kcal + 100)
        assertNull(unknown.plan)
        assertEquals(now.kcal + 100, unknown.kcal)
        assertEquals(listOf(Refusal.UNKNOWN_EXERCISE), unknown.refusals)

        listOf(
            plan(), plan(day(DayOfWeek.MONDAY)), plan(day(DayOfWeek.MONDAY, fine), day(DayOfWeek.MONDAY, fine)),
            plan(day(null, "bench" to SetGoal(0, 8, 12, 90))), plan(day(null, "bench" to SetGoal(3, 12, 8, 90))), plan(day(null, "bench" to SetGoal(3, 8, 12, 5000))),
            plan(*Array(8) { day(null, fine) }), plan(day(null, *Array(21) { fine })),
        ).forEach { assertEquals("$it", listOf(Refusal.IMPOSSIBLE_PLAN), review(it).refusals) }
    }

    @Test
    fun `targets stay inside safe limits`() {
        assertEquals(now.kcal + 500, review(kcal = now.kcal + 500).kcal)
        listOf(now.kcal + 501, now.kcal - 501, 0, -5).forEach { assertEquals("$it", listOf(Refusal.KCAL), review(kcal = it).refusals) }
        // Unter dem Grundumsatz zählt auch ein kleiner Schritt nicht.
        val low = profile.withKcal(now.restingKcal + 50, LocalDate.of(year, 5, 1))
        assertEquals(listOf(Refusal.KCAL), Proposal(emptyList(), kcal = now.restingKcal - 1).review(low, null, catalog, year).refusals)

        assertEquals(listOf(1.2, 2.4), listOf(96, 192).map { review(protein = it).proteinPerKg })
        listOf(80, 200).forEach { assertEquals("$it", listOf(Refusal.PROTEIN), review(protein = it).refusals) }
    }

    @Test
    fun `what was taken over is exactly the new target`() {
        val day = LocalDate.of(year, 5, 1)
        val taken = profile.withKcal(now.kcal + 200, day).copy(proteinPerKg = 2.2)
        assertEquals(listOf(now.kcal + 200, 176), dailyTargets(taken, year).let { listOf(it.kcal, it.proteinGrams) })
        assertEquals(now.kcal - 100, dailyTargets(taken.withKcal(now.kcal - 100, day), year).kcal)
    }

    @Test
    fun `days are compared by weekday, then in order`() {
        val goal = SetGoal()
        val more = SetGoal(4, 8, 12, 90)
        val old = plan(day(DayOfWeek.MONDAY, "bench" to goal, "row" to goal), day(DayOfWeek.WEDNESDAY, "squat" to goal), day(DayOfWeek.FRIDAY, "row" to goal))
        val new = plan(day(DayOfWeek.WEDNESDAY, "squat" to more, "bench" to goal), day(DayOfWeek.THURSDAY, "bench" to goal))
        assertEquals(
            listOf(
                DayChange(old.days[1], new.days[0], listOf(ExerciseChange("squat", goal, more), ExerciseChange("bench", null, goal))),
                DayChange(old.days[0], new.days[1], listOf(ExerciseChange("bench", goal, goal), ExerciseChange("row", goal, null))),
                DayChange(old.days[2], null, listOf(ExerciseChange("row", goal, null))),
            ),
            old.changesTo(new),
        )
        assertEquals(listOf(null, null), (null as Plan?).changesTo(new).map { it.old })
    }
}
