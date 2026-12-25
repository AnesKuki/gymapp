package io.github.aneskuki.gymapp.domain.gym

import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeightChoiceTest {
    private val barbell = WeightSteps(20.0, 200.0, 2.5)

    @Test
    fun `steps to the next weight the device has`() {
        assertEquals(82.5, barbell.above(80.0), 1e-9)
        assertEquals(82.5, barbell.above(81.0), 1e-9)
        assertEquals(80.0, barbell.below(81.0), 1e-9)
        assertEquals(77.5, barbell.below(80.0), 1e-9)
        assertEquals(20.0, barbell.below(20.0), 1e-9)
        assertEquals(20.0, barbell.above(5.0), 1e-9)
        assertEquals(202.5, barbell.above(200.0), 1e-9)
        val odd = WeightSteps(0.0, 50.0, 1.1)
        assertEquals(3.3, odd.above(odd.above(odd.above(0.0))), 1e-9)
        assertEquals(0.0, odd.below(odd.below(odd.below(3.3))), 1e-9)
    }

    @Test
    fun `knows which device sets the weight`() {
        fun exercise(id: String, gear: Gear) = Exercise(id, id, id, emptySet(), gear, Movement.PUSH, emptyList())
        assertEquals(Device.LEG_PRESS, exercise("Leg_Press", Gear.MACHINE).weightDevice)
        assertEquals(Device.BARBELL, exercise("Barbell_Bench_Press_-_Medium_Grip", Gear.BARBELL).weightDevice)
        assertEquals(Device.DUMBBELLS, exercise("own", Gear.DUMBBELLS).weightDevice)
        assertNull(exercise("Pullups", Gear.PULL_UP_BAR).weightDevice)
    }
}
