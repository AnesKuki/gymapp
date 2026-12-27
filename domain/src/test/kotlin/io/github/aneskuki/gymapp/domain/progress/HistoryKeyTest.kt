package io.github.aneskuki.gymapp.domain.progress

import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class HistoryKeyTest {
    private fun exercise(id: String, gear: Gear) = Exercise(id, id, id, emptySet(), gear, Movement.PUSH)

    @Test
    fun `machines count per gym, everything else counts everywhere`() {
        listOf(exercise("Leg_Press", Gear.MACHINE), exercise("own", Gear.MACHINE), exercise("Triceps_Pushdown", Gear.CABLE), exercise("Calf_Press_On_The_Leg_Press_Machine", Gear.OTHER)).forEach {
            assertNotEquals(it.id, it.historyKey("a"), it.historyKey("b"))
            assertNotEquals(it.id, it.historyKey("a"), it.historyKey(null))
        }
        listOf(exercise("Barbell_Bench_Press_-_Medium_Grip", Gear.BARBELL), exercise("own", Gear.DUMBBELLS), exercise("Pullups", Gear.PULL_UP_BAR), exercise("Plank", Gear.NONE)).forEach {
            assertEquals(it.id, it.historyKey("a"), it.historyKey("b"))
        }
    }
}
