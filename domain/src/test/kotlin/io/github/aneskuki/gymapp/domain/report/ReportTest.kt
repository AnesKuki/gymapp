package io.github.aneskuki.gymapp.domain.report

import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.exercise.Muscle
import io.github.aneskuki.gymapp.domain.gym.WeightSteps
import io.github.aneskuki.gymapp.domain.health.DayValue
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.profile.Goal
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.profile.Sex
import io.github.aneskuki.gymapp.domain.progress.Session
import io.github.aneskuki.gymapp.domain.report.Tip.ChangeKcal.State
import io.github.aneskuki.gymapp.domain.targets.dailyTargets
import io.github.aneskuki.gymapp.domain.training.DoneSet
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportTest {
    // Die Woche vom 1. bis 7. Juni 2026 ist gerade vorbei.
    private val monday = LocalDate.of(2026, 6, 1)
    private val today = monday.plusDays(7)
    private val week = Span.WEEK.of(monday)
    private val range = SetGoal(sets = 3, minReps = 8, maxReps = 12)

    // 144 g Protein am Tag.
    private val profile = Profile(Goal.BUILD_MUSCLE, Sex.MALE, 1996, 180, 80.0, 84.0, trainingDays = 4, sleepGoalMinutes = 8 * 60)

    /** Ein Wert je Tag, der letzte am Sonntag dieser Woche. */
    private fun untilSunday(vararg values: Number) = values.mapIndexed { place, it -> DayValue(week.last.minusDays(values.size - 1L - place), it.toDouble()) }

    private fun lift(id: String, vararg trainings: Pair<Long, Pair<Double, Int>>) = Lift(
        Exercise(id, id, id, setOf(Muscle.CHEST.area), Gear.BARBELL, Movement.PUSH, listOf(Muscle.CHEST)),
        trainings.map { (day, set) ->
            val at = monday.plusDays(day).atTime(18, 0).toInstant(ZoneOffset.UTC)
            Session("$day", null, at, range, List(3) { DoneSet(set.first, set.second, at) })
        },
        WeightSteps(20.0, 200.0, 2.5),
    )

    private fun data(
        profile: Profile = this.profile,
        trainings: List<LocalDate> = emptyList(),
        protein: List<DayValue> = emptyList(),
        sleep: List<DayValue> = emptyList(),
        weight: List<DayValue> = emptyList(),
        steps: List<DayValue> = emptyList(),
        lifts: List<Lift> = emptyList(),
    ) = ReportData(profile, trainings, protein.map { FoodDay(it.day, 2500.0, it.value) }, sleep, weight, steps, lifts, ZoneOffset.UTC)

    private fun ReportData.tips(period: ReportPeriod = week, on: LocalDate = today) = report(period, on).tips

    private fun ReportData.gap(topic: Topic, on: LocalDate = today) = report(week, on).gaps.find { it.topic == topic }

    @Test
    fun `periods follow the calendar`() {
        assertEquals(ReportPeriod(Span.WEEK, LocalDate.of(2026, 12, 28)), Span.WEEK.of(LocalDate.of(2027, 1, 3)))
        assertEquals(LocalDate.of(2028, 2, 29), Span.MONTH.of(LocalDate.of(2028, 2, 10)).last)
        val quarter = Span.QUARTER.of(LocalDate.of(2026, 12, 31))
        assertEquals(LocalDate.of(2026, 10, 1) to LocalDate.of(2026, 12, 31), quarter.first to quarter.last)
        assertEquals(LocalDate.of(2026, 7, 1), quarter.previous().first)
    }

    @Test
    fun `reports begin with the first own entry, and the last finished one is always there`() {
        assertEquals(week, data(sleep = listOf(DayValue(monday.minusYears(2), 400.0))).oldest(Span.WEEK, today))
        assertEquals(LocalDate.of(2026, 3, 1), data(trainings = listOf(LocalDate.of(2026, 3, 9))).oldest(Span.MONTH, today).first)
    }

    @Test
    fun `values are compared with the period before, and an unfinished day does not count`() {
        val data = data(
            trainings = listOf(monday.minusDays(2), monday, monday.plusDays(3)),
            sleep = untilSunday(400, 440, 480) + DayValue(today, 300.0),
            steps = listOf(DayValue(monday.minusDays(1), 4000.0)) + untilSunday(6000, 8000) + DayValue(today, 12.0),
        )

        val report = data.report(week, today)
        assertEquals(2 to 1, report.trainings to report.trainingsBefore)
        assertEquals(listOf(Comparison(Measure.SLEEP, 440.0, null), Comparison(Measure.STEPS, 7000.0, 4000.0)), report.comparisons)
        assertFalse(report.isRunning)

        // Die Nacht ist schon vorbei, die Schritte von heute nicht.
        val running = data.report(week.next(), today)
        assertEquals(listOf(Comparison(Measure.SLEEP, 300.0, 440.0)), running.comparisons)
        assertTrue(running.isRunning)
    }

    @Test
    fun `fewer trainings than planned`() {
        val before = monday.minusDays(3)
        fun tips(vararg days: Long) = data(trainings = listOf(before) + days.map { monday.plusDays(it) }).tips()

        assertEquals(listOf(Tip.TrainMore(3, 4)), tips(0, 2, 4))
        assertEquals(emptyList<Tip>(), tips(0, 2, 4, 6))
        assertEquals("the week is not over", emptyList<Tip>(), data(trainings = listOf(before)).tips(on = monday.plusDays(3)))
        assertEquals("a month has more", Tip.TrainMore(1, 18), data(trainings = listOf(before.minusMonths(1), before)).tips(Span.MONTH.of(before)).first())
    }

    @Test
    fun `the first broken week is not too little training`() {
        val data = data(trainings = listOf(monday.plusDays(4)))
        assertEquals(emptyList<Tip>(), data.tips())
        assertEquals(Gap(Topic.TRAININGS, 3, 7), data.gap(Topic.TRAININGS))
        assertEquals("never trained", null, data().gap(Topic.TRAININGS))
    }

    @Test
    fun `too little protein`() {
        assertEquals(listOf(Tip.MoreProtein(120, 144, 4)), data(protein = untilSunday(110, 130, 120, 120)).tips())
        assertEquals("90 % is enough", emptyList<Tip>(), data(protein = untilSunday(130, 130, 130, 130)).tips())

        val three = data(protein = untilSunday(50, 50, 50))
        assertEquals(emptyList<Tip>(), three.tips())
        assertEquals(Gap(Topic.PROTEIN, 3, 4), three.gap(Topic.PROTEIN))
    }

    @Test
    fun `too little sleep`() {
        assertEquals(listOf(Tip.MoreSleep(440, 480, 0, 4)), data(sleep = untilSunday(440, 440, 440, 440)).tips())
        assertEquals("30 minutes are fine", emptyList<Tip>(), data(sleep = untilSunday(450, 450, 450, 450)).tips())
        assertEquals("three short nights", listOf(Tip.MoreSleep(471, 480, 3, 7)), data(sleep = untilSunday(350, 350, 350, 562, 562, 562, 561)).tips())
        assertEquals("two are not enough", emptyList<Tip>(), data(sleep = untilSunday(350, 350, 520, 520, 520, 520, 520)).tips())

        val month = List(30) { if (it < 3) 350 else 490 }.toTypedArray()
        assertEquals("three in a month are rare", emptyList<Tip>(), data(sleep = untilSunday(*month)).tips(Span.MONTH.of(monday.minusDays(1))))

        val three = data(sleep = untilSunday(300, 300, 300))
        assertEquals(emptyList<Tip>(), three.tips())
        assertEquals(Gap(Topic.SLEEP, 3, 4), three.gap(Topic.SLEEP))
    }

    /** Je zwei Werte in der Woche davor und in dieser. */
    private fun weights(before: Double, now: Double) = listOf(-7L to before, -1L to before, 0L to now, 6L to now).map { (day, kg) -> DayValue(monday.plusDays(day), kg) }

    private fun kcal(profile: Profile, before: Double, now: Double) = data(profile, weight = weights(before, now)).tips().map { (it as Tip.ChangeKcal).kcal }

    @Test
    fun `calories follow the weight`() {
        assertEquals(listOf(Tip.ChangeKcal(100, 80.0, 80.0, State.OPEN)), data(weight = weights(80.0, 80.0)).tips())
        assertEquals("gains well", emptyList<Int>(), kcal(profile, 80.0, 80.2))
        assertEquals("gains too fast", listOf(-200), kcal(profile, 80.0, 80.6))

        val losing = profile.copy(goal = Goal.LOSE_WEIGHT, targetWeightKg = 75.0)
        assertEquals("loses well", emptyList<Int>(), kcal(losing, 80.0, 79.5))
        assertEquals("does not lose", listOf(-200), kcal(losing, 80.0, 80.0))
        assertEquals("one step is never larger", listOf(-300), kcal(losing, 80.0, 81.0))
        assertEquals("loses too fast", listOf(200), kcal(losing, 80.0, 79.0))
        assertEquals("has arrived", emptyList<Int>(), kcal(losing.copy(targetWeightKg = 80.0), 80.0, 80.0))
    }

    @Test
    fun `calories never fall below resting energy, and not at all under 18`() {
        val losing = profile.copy(goal = Goal.LOSE_WEIGHT, targetWeightKg = 75.0, trainingDays = 2)
        val low = losing.withCorrectedKcal(-10_000, monday.minusDays(60))
        assertEquals(dailyTargets(low, 2026).restingKcal, dailyTargets(low, 2026).kcal)
        assertEquals(emptyList<Int>(), kcal(low, 80.0, 81.0))
        assertEquals(emptyList<Int>(), kcal(losing.copy(birthYear = 2010), 80.0, 81.0))
    }

    @Test
    fun `without enough weights there is no calorie tip`() {
        val data = data(weight = weights(80.0, 82.0).drop(1))
        assertEquals(emptyList<Tip>(), data.tips())
        assertEquals(Gap(Topic.WEIGHT, 3, 4), data.gap(Topic.WEIGHT))
    }

    @Test
    fun `an accepted correction needs two new weeks before the next one`() {
        fun states(changedOn: LocalDate?, on: LocalDate = today) =
            data(profile.copy(kcalCorrection = 50, kcalCorrectedOn = changedOn), weight = weights(80.0, 80.0)).tips(on = on).map { (it as Tip.ChangeKcal).state }

        assertEquals(listOf(State.OPEN), states(changedOn = null))
        assertEquals("before both weeks", listOf(State.OPEN), states(monday.minusDays(7)))
        assertEquals("in between", emptyList<State>(), states(monday))
        assertEquals("just now", listOf(State.TAKEN), states(today))
        assertEquals("an old report", listOf(State.OLD), states(changedOn = null, on = today.plusDays(30)))
        assertEquals("changed because of a later one", listOf(State.OLD), states(changedOn = today.plusDays(30), on = today.plusDays(30)))
    }

    @Test
    fun `an exercise is ready for more weight`() {
        val ready = lift("Bench", -3L to (80.0 to 12), 2L to (80.0 to 12))
        val almost = lift("Row", -3L to (60.0 to 10), 2L to (60.0 to 12))
        assertEquals(listOf(Tip.MoreWeight(listOf(Tip.MoreWeight.Step("Bench", 80.0, 82.5, 2)))), data(lifts = listOf(almost, ready)).tips())
        assertEquals(emptyList<Tip>(), data(lifts = listOf(almost)).tips())
        assertEquals("not trained in this week", emptyList<Tip>(), data(lifts = listOf(lift("Bench", -8L to (80.0 to 12), -5L to (80.0 to 12)))).tips())
        assertEquals("later trainings do not change it", 1, data(lifts = listOf(lift("Bench", -3L to (80.0 to 12), 2L to (80.0 to 12), 7L to (82.5 to 5)))).tips().size)

        val once = data(lifts = listOf(lift("Bench", 2L to (80.0 to 12))))
        assertEquals(emptyList<Tip>(), once.tips())
        assertEquals(Gap(Topic.PROGRESS, 1, 2), once.gap(Topic.PROGRESS))
    }

    @Test
    fun `an exercise is stuck`() {
        val stuck = arrayOf(-33L to (80.0 to 10), -24L to (80.0 to 9), -14L to (80.0 to 9), -5L to (80.0 to 9), 2L to (80.0 to 9))
        assertEquals(listOf(Tip.Plateau("Bench", 5)), data(lifts = listOf(lift("Bench", *stuck))).tips())
        assertEquals("a new best", emptyList<Tip>(), data(lifts = listOf(lift("Bench", *stuck, 4L to (80.0 to 11)))).tips())
        assertEquals("too few trainings", emptyList<Tip>(), data(lifts = listOf(lift("Bench", stuck[0], stuck[4]))).tips())
    }

    @Test
    fun `at most three tips, the most important first`() {
        val tips = data(
            trainings = listOf(monday.minusDays(3)),
            protein = untilSunday(50, 50, 50, 50),
            sleep = untilSunday(300, 300, 300, 300),
            weight = weights(80.0, 80.0),
            lifts = listOf(lift("Bench", -3L to (80.0 to 12), 2L to (80.0 to 12))),
        ).tips()
        assertEquals(listOf(Tip.TrainMore(0, 4), Tip.MoreProtein(50, 144, 4), Tip.MoreSleep(300, 480, 4, 4)), tips)
    }
}
