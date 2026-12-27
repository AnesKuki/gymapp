package io.github.aneskuki.gymapp.domain.progress

import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.exercise.Muscle
import io.github.aneskuki.gymapp.domain.gym.AnyWeight
import io.github.aneskuki.gymapp.domain.gym.WeightSteps
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.domain.training.DoneSet
import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgressionRulesTest {
    private val now = Instant.parse("2026-06-01T17:00:00Z")
    private val goal = SetGoal(sets = 3, minReps = 8, maxReps = 12)
    private val barbell = WeightSteps(20.0, 200.0, 2.5)
    private val dumbbells = WeightSteps(2.0, 40.0, 2.0)
    private val machine = WeightSteps(5.0, 100.0, 5.0)

    private fun exercise(id: String, movement: Movement, muscle: Muscle) = Exercise(id, id, id, setOf(muscle.area), Gear.BARBELL, movement, listOf(muscle))
    private val bench = exercise("Barbell_Bench_Press_-_Medium_Grip", Movement.PUSH, Muscle.CHEST)
    private val raise = exercise("Side_Lateral_Raise", Movement.PUSH, Muscle.SHOULDERS)
    private val squat = exercise("Barbell_Squat", Movement.SQUAT, Muscle.QUADS)
    private val pullUp = exercise("Pullups", Movement.PULL, Muscle.LATS)

    /** Drei Sätze mit [kg]. */
    private fun sets(kg: Double, vararg reps: Int) = reps.map { DoneSet(kg, it, now) }

    /** Trainings im Abstand von drei Tagen, das letzte war vor [daysAgo] Tagen. */
    private fun sessions(vararg trainings: List<DoneSet>, daysAgo: Long = 3, gymId: String? = null) = trainings.mapIndexed { place, sets ->
        Session("t$place", gymId, now.minus(Duration.ofDays(daysAgo + 3L * (trainings.size - 1 - place))), goal, sets)
    }

    private fun advice(
        exercise: Exercise,
        sessions: List<Session>,
        steps: WeightSteps = barbell,
        complaints: Set<Complaint> = emptySet(),
        elsewhere: List<Session> = emptyList(),
        range: SetGoal = goal,
    ) = adviceFor(exercise, range, sessions, elsewhere, steps, complaints, now)

    private val good = sets(80.0, 12, 12, 12)

    @Test
    fun `after two good trainings there is more weight`() {
        // 80 × 12 sind 112 kg für eine Wiederholung, mit 82,5 kg gehen davon noch 10.
        assertEquals(Advice.Increase(80.0, Target(82.5, 10), 2, isBigStep = false), advice(bench, sessions(good, good)))
    }

    @Test
    fun `one good training is not enough, but shows how close it is`() {
        assertEquals(Advice.Soon(1, 82.5), advice(bench, sessions(good)))
        assertEquals("the one before was not good", Advice.Soon(1, 82.5), advice(bench, sessions(good, sets(80.0, 12, 12, 11), good)))
        assertNull(advice(bench, sessions(good, sets(80.0, 12, 12, 11))))
    }

    @Test
    fun `counting starts again after more weight`() {
        assertNull(advice(bench, sessions(good, good, sets(82.5, 10, 9, 8))))
        assertEquals(Advice.Soon(1, 85.0), advice(bench, sessions(good, good, sets(82.5, 12, 12, 12))))
    }

    @Test
    fun `a missing set or less weight at the end does not count as good`() {
        assertNull(advice(bench, sessions(good, sets(80.0, 12, 12))))
        assertNull(advice(bench, sessions(good, sets(80.0, 12, 12) + sets(70.0, 12))))
        assertEquals("a lighter start is fine", Advice.Increase(80.0, Target(82.5, 10), 2, isBigStep = false), advice(bench, sessions(good, sets(60.0, 15) + sets(80.0, 12, 12))))
    }

    @Test
    fun `if the step is too big, more repetitions come first`() {
        val twelve = sets(10.0, 12, 12, 12)
        assertEquals(Advice.MoreReps(16, 12.0, isBigStep = true), advice(raise, sessions(twelve, twelve), dumbbells))
        assertEquals("one training is enough to name the goal", Advice.MoreReps(16, 12.0, isBigStep = true), advice(raise, sessions(twelve), dumbbells))
        assertEquals(Advice.MoreReps(16, 12.0, isBigStep = true), advice(raise, sessions(twelve, sets(10.0, 16, 16, 15)), dumbbells))
        assertEquals(Advice.Increase(10.0, Target(12.0, 8), 2, isBigStep = true), advice(raise, sessions(twelve, sets(10.0, 16, 16, 16)), dumbbells))
        assertEquals("ten percent are not big", Advice.Increase(50.0, Target(55.0, 8), 2, isBigStep = false), sets(50.0, 12, 12, 12).let { advice(raise, sessions(it, it), machine) })
    }

    @Test
    fun `far too light needs only one training`() {
        assertEquals(Advice.Increase(80.0, Target(82.5, 12), 1, isBigStep = false), advice(bench, sessions(sets(80.0, 15, 16, 15))))
        assertEquals(Advice.Soon(1, 82.5), advice(bench, sessions(sets(80.0, 15, 16, 14))))
    }

    @Test
    fun `with a complaint it takes three trainings`() {
        val shoulder = setOf(Complaint.SHOULDER)
        assertEquals(Advice.Soon(1, 82.5), advice(bench, sessions(good, good), complaints = shoulder))
        assertEquals(Advice.Increase(80.0, Target(82.5, 10), 3, isBigStep = false), advice(bench, sessions(good, good, good), complaints = shoulder))
        assertEquals("another complaint does not matter", Advice.Increase(80.0, Target(82.5, 10), 2, isBigStep = false), advice(bench, sessions(good, good), complaints = setOf(Complaint.KNEE)))
        assertEquals("far too light is no shortcut", Advice.Soon(2, 82.5), advice(bench, sessions(sets(80.0, 15, 15, 15)), complaints = shoulder))
    }

    @Test
    fun `legs take bigger steps than the upper body`() {
        val heavy = sets(100.0, 12, 12, 12)
        // 140 kg für eine Wiederholung: 102,5 kg gehen 10,98 Mal, das zählt als 10.
        assertEquals(Target(102.5, 10), advice(bench, sessions(heavy, heavy))?.target)
        assertEquals(Target(105.0, 10), advice(squat, sessions(heavy, heavy))?.target)
        // Mit feinen Scheiben bleibt es trotzdem unter 5 %.
        assertEquals(103.0, advice(bench, sessions(heavy, heavy), WeightSteps(20.0, 200.0, 1.0))?.target?.kg)
    }

    @Test
    fun `more than the machine has is never proposed`() {
        val full = sets(100.0, 12, 12, 12)
        assertEquals(Advice.AtMaximum(100.0), advice(raise, sessions(full, full), machine))
        assertNull("not ready yet", advice(raise, sessions(full), machine))
        assertEquals(Target(100.0, 9), sets(95.0, 12, 12, 12).let { advice(raise, sessions(it, it), machine) }?.target)
    }

    @Test
    fun `the own body gets more repetitions first, then weight`() {
        assertNull(advice(pullUp, sessions(sets(0.0, 10, 9, 8)), AnyWeight))
        assertEquals(Advice.Soon(1, 2.5), advice(pullUp, sessions(sets(0.0, 12, 12, 12)), AnyWeight))
        assertEquals(Advice.Increase(0.0, Target(2.5, 8), 2, isBigStep = false), sets(0.0, 12, 12, 12).let { advice(pullUp, sessions(it, it), AnyWeight) })
    }

    @Test
    fun `twice too heavy goes back to the weight before`() {
        val heavy = sets(85.0, 8, 7, 6)
        assertEquals(Advice.Decrease(Target(80.0, 8)), advice(bench, sessions(good, heavy, heavy)))
        assertEquals("without one before it is the next step down", 82.5, advice(bench, sessions(heavy, heavy))?.target?.kg)
        assertNull("once can happen", advice(bench, sessions(good, heavy)))
        assertNull("only the last set was short", sets(85.0, 9, 8, 7).let { advice(bench, sessions(good, it, it)) })
    }

    @Test
    fun `after three weeks without training it starts lighter`() {
        // 10 % weniger als 80 sind 72, die nächste Stufe darunter ist 70.
        assertEquals(Advice.EaseIn(3, Target(70.0, 12)), advice(bench, sessions(good, good, daysAgo = 21)))
        assertEquals(Advice.Increase(80.0, Target(82.5, 10), 2, isBigStep = false), advice(bench, sessions(good, good, daysAgo = 20)))
        assertNull("nothing lighter than the own body", advice(pullUp, sessions(sets(0.0, 12, 12, 12), daysAgo = 40), AnyWeight))
        assertNull("nothing lighter on the machine", advice(raise, sessions(sets(5.0, 12, 12, 12), daysAgo = 40), machine))
    }

    @Test
    fun `a new gym shows the weight of the other one`() {
        val north = sessions(sets(120.0, 10, 10, 10), gymId = "north")
        assertEquals(Advice.Elsewhere(120.0, "north"), advice(raise, emptyList(), machine, elsewhere = north))
        assertNull("known here", advice(raise, sessions(sets(60.0, 10, 10, 10)), machine, elsewhere = north))
        assertNull("never done", advice(raise, emptyList(), machine))
    }

    /** Ein Training pro Woche, jede Zahl sind die Wiederholungen mit 80 kg. */
    private fun weekly(vararg reps: Int) = reps.mapIndexed { week, it -> Session("w$week", null, now.plus(Duration.ofDays(7L * week)), goal, sets(80.0, it)) }

    @Test
    fun `four weeks and four trainings without a better maximum are a plateau`() {
        assertEquals(4, weekly(8, 10, 9, 10, 9, 8).plateauWeeks())
        assertNull("only three weeks", weekly(8, 10, 9, 10, 9).plateauWeeks())
        assertNull("still getting better", weekly(8, 9, 10, 11, 12, 12).plateauWeeks())
        val rare = weekly(10, 9, 8, 9).mapIndexed { place, it -> it.copy(startedAt = now.plus(Duration.ofDays(20L * place))) }
        assertNull("three trainings after the best are too few", rare.plateauWeeks())
        assertNull(emptyList<Session>().plateauWeeks())
    }
}
