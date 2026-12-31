package io.github.aneskuki.gymapp.exchange

import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.gym.AnyWeight
import io.github.aneskuki.gymapp.domain.health.DayValue
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.domain.progress.Session
import io.github.aneskuki.gymapp.domain.report.FoodDay
import io.github.aneskuki.gymapp.domain.report.Lift
import io.github.aneskuki.gymapp.domain.report.ReportData
import io.github.aneskuki.gymapp.domain.training.DoneSet
import io.github.aneskuki.gymapp.sampleProfile
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de")
class MarkdownExporterTest {
    private val today = LocalDate.of(2026, 12, 31)
    private val bench = Exercise("bench", "Bankdrücken", "Bench Press", setOf(FocusArea.CHEST), Gear.BARBELL, Movement.PUSH)
    private val press = Exercise("press", "Brustpresse", "Chest Press", setOf(FocusArea.CHEST), Gear.MACHINE, Movement.PUSH)

    private fun session(day: LocalDate, gymId: String?, vararg sets: Pair<Double, Int>) = day.atTime(10, 0).toInstant(ZoneOffset.UTC).let { at ->
        Session("t$day", gymId, at, SetGoal(3, 8, 12), sets.map { (kg, reps) -> DoneSet(kg, reps, at) })
    }

    private fun facts(food: List<FoodDay> = emptyList(), sleep: List<DayValue> = emptyList(), gymNames: Map<String, String> = emptyMap()) = ExportFacts(
        ReportData(
            sampleProfile, trainings = listOf(today.minusDays(200), today.minusDays(3)), food, sleep, weight = emptyList(), steps = emptyList(),
            lifts = listOf(
                Lift(bench, listOf(session(today.minusDays(200), "a", 60.0 to 8), session(today.minusDays(3), "a", 80.0 to 8, 80.0 to 7, 72.5 to 9)), AnyWeight),
                Lift(press, listOf(session(today.minusDays(4), "a", 50.0 to 10)), AnyWeight),
            ),
            zone = ZoneOffset.UTC,
        ),
        Plan("p", "Plan", isActive = true, days = listOf(Workout("w", "Push | A", DayOfWeek.MONDAY, listOf(PlannedExercise("e", "bench", SetGoal(3, 6, 8, 120)))))),
        ExerciseCatalog(listOf(bench, press), isGerman = true), tips = listOf("Mehr Schlaf: 6 h statt 8 h"), gymNames,
    )

    private fun write(facts: ExportFacts, parts: Set<ExportPart> = ExportPart.entries.toSet(), span: ExportSpan = ExportSpan.QUARTER) =
        MarkdownExporter(RuntimeEnvironment.getApplication().resources, facts, today).write(parts, span)

    @Test
    fun `everything is in the text with its real numbers`() {
        val text = write(facts(listOf(FoodDay(today.minusDays(1), 2400.4, 120.6)), listOf(DayValue(today.minusDays(1), 390.0)), mapOf("a" to "Nord")))
        listOf(
            "Daten vom 2026-10-02 bis 2026-12-31", "- Ziel: Muskelaufbau", "- Alter: 30", "- Protein pro Tag: 144 g",
            "### Montag: Push / A", "| Bankdrücken | 3 | 6–8 | 120 s |",
            "Trainings in diesem Zeitraum: 1", "### Bankdrücken\n", "| 2026-12-28 | 80 kg × 8, 7; 72,5 kg × 9 | 101,5 kg |", "### Brustpresse, Nord\n",
            "| Tag | Kalorien kcal | Protein g | Schlaf h |", "| 2026-12-30 | 2400 | 121 | 6,5 |", "- Mehr Schlaf: 6 h statt 8 h",
        ).forEach { assertTrue("$it fehlt in\n$text", it in text) }
        assertFalse("2026-06-14" in text)
    }

    @Test
    fun `only what was chosen goes in, and gyms can stay without a name`() {
        val text = write(facts(sleep = listOf(DayValue(today, 390.0))), setOf(ExportPart.TRAININGS))
        assertTrue("### Brustpresse, Studio 1\n" in text)
        listOf("Muskelaufbau", "Montag", "Schlaf").forEach { assertFalse(it, it in text) }
    }

    @Test
    fun `a long time becomes one row per week`() {
        val days = List(140) { FoodDay(today.minusDays(139L - it), 2000.0, 100.0) }
        val rows = write(facts(days), setOf(ExportPart.FOOD), ExportSpan.ALL).lines().filter { it.startsWith("| 2026") }
        assertEquals(21, rows.size)
        assertTrue(rows.all { it.endsWith("| 2000 | 100 |") })
    }
}
