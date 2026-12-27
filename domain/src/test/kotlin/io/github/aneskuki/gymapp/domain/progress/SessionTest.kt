package io.github.aneskuki.gymapp.domain.progress

import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.training.DoneSet
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionTest {
    private val start = Instant.parse("2026-01-05T17:00:00Z")

    /** Woche für Woche ein Training, jeder Satz ist Gewicht und Wiederholungen. */
    private fun session(week: Int, vararg sets: Pair<Double, Int>, gymId: String? = null) = start.plusSeconds(week * 604_800L).let { at ->
        Session("t$week", gymId, at, SetGoal(), sets.map { (kg, reps) -> DoneSet(kg, reps, at) })
    }

    @Test
    fun `the one repetition maximum follows Epley up to 12 repetitions`() {
        fun oneRepMax(kg: Double, reps: Int) = DoneSet(kg, reps, start).oneRepMax
        // 80 × (1 + 12 / 30) = 112
        assertEquals(112.0, oneRepMax(80.0, 12))
        // 82,5 × (1 + 7 / 30) = 101,75, gerundet auf 0,5
        assertEquals(102.0, oneRepMax(82.5, 7))
        assertEquals("one repetition is no estimate", 100.0, oneRepMax(100.0, 1))
        assertNull(oneRepMax(60.0, 13))
        assertNull("the own body", oneRepMax(0.0, 8))
        assertNull(oneRepMax(60.0, 0))
    }

    @Test
    fun `a session knows its best weight, volume and maximum`() {
        val session = session(0, 80.0 to 12, 90.0 to 5, 60.0 to 20)
        assertEquals(90.0, session.topKg, 0.0)
        // 960 + 450 + 1200
        assertEquals(2610.0, session.volumeKg, 0.0)
        // Aus 80 × 12, denn 90 × 5 ergibt nur 105.
        assertEquals(112.0, session.oneRepMax)
        assertEquals(20, session.topReps)
    }

    @Test
    fun `the own body has only repetitions to follow`() {
        assertEquals(listOf(Metric.REPS), listOf(session(0, 0.0 to 8)).metrics())
        assertEquals(listOf(Metric.ONE_REP_MAX, Metric.WEIGHT, Metric.VOLUME), listOf(session(0, 0.0 to 8), session(1, 5.0 to 8)).metrics())
        assertEquals(listOf(Metric.WEIGHT, Metric.VOLUME), listOf(session(0, 20.0 to 25)).metrics())
        assertNull("no point in the graph for the weight", Metric.WEIGHT.of(session(0, 0.0 to 8)))
    }

    @Test
    fun `machines count per gym, everything else together`() {
        val all = listOf(session(0, 100.0 to 8, gymId = "n"), session(1, 60.0 to 8, gymId = "w"), session(2, 40.0 to 8))
        assertEquals(listOf("t0"), all.of(HistoryKey("press", isPerGym = true, "n")).map { it.trainingId })
        assertEquals(listOf("t2"), all.of(HistoryKey("press", isPerGym = true, null)).map { it.trainingId })
        assertEquals(all, all.of(HistoryKey("squat")))
    }

    /** Zwölf Wochen Bankdrücken: 70 kg, alle vier Wochen 2,5 kg mehr, dazwischen immer eine Wiederholung mehr. */
    private val twelveWeeks = List(12) { week -> session(week, 70.0 + week / 4 * 2.5 to 8 + week % 4, 70.0 + week / 4 * 2.5 to 8) }

    @Test
    fun `records over twelve weeks`() {
        val records = twelveWeeks.indices.map { week -> recordOf("bench", twelveWeeks[week], twelveWeeks.take(week)) }
        assertNull("the first time beats nothing", records[0])
        // 70 × 8 ergibt 88,67 und 70 × 9 genau 91.
        assertEquals(Record("bench", Metric.ONE_REP_MAX, 91.0, 88.5), records[1])
        assertEquals(Record("bench", Metric.WEIGHT, 72.5, 70.0), records[4])
        // 72,5 × 8 ergibt 91,83, das schaffte 70 × 11 mit 95,67 schon. Ab 72,5 × 10 (96,67) ist es wieder mehr.
        assertNull(records[5])
        assertEquals(Record("bench", Metric.ONE_REP_MAX, 96.5, 95.5), records[6])
        assertEquals(Record("bench", Metric.WEIGHT, 75.0, 72.5), records[8])
        // 75 × 11 = 102,5 gegen 75 × 10 = 100
        assertEquals(Record("bench", Metric.ONE_REP_MAX, 102.5, 100.0), records[11])
        assertNull("the same again", recordOf("bench", twelveWeeks[11], twelveWeeks))
    }

    @Test
    fun `with the own body more repetitions are a record`() {
        val before = listOf(session(0, 0.0 to 8), session(1, 0.0 to 10, 0.0 to 7))
        assertEquals(Record("pull-up", Metric.REPS, 11.0, 10.0), recordOf("pull-up", session(2, 0.0 to 11), before))
        assertNull(recordOf("pull-up", session(2, 0.0 to 10), before))
        assertNull("the first added weight has nothing to compare with", recordOf("pull-up", session(2, 2.5 to 6), before))
    }
}
