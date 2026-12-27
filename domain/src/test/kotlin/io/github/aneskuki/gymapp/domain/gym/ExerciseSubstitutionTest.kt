package io.github.aneskuki.gymapp.domain.gym

import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.exercise.Muscle
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.profile.Complaint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseSubstitutionTest {
    private fun exercise(id: String, gear: Gear, movement: Movement, muscle: Muscle) = Exercise(id, id, id, setOf(muscle.area), gear, movement, listOf(muscle))

    private val catalog = ExerciseCatalog(
        listOf(
            exercise("Leg_Press", Gear.MACHINE, Movement.SQUAT, Muscle.QUADS),
            exercise("Barbell_Squat", Gear.BARBELL, Movement.SQUAT, Muscle.QUADS),
            exercise("Dumbbell_Lunges", Gear.DUMBBELLS, Movement.SQUAT, Muscle.QUADS),
            exercise("Bodyweight_Squat", Gear.NONE, Movement.SQUAT, Muscle.QUADS),
            exercise("Strange Machine", Gear.MACHINE, Movement.SQUAT, Muscle.QUADS),
            exercise("Seated_Cable_Rows", Gear.CABLE, Movement.PULL, Muscle.MIDDLE_BACK),
            exercise("Superman", Gear.NONE, Movement.STRETCH, Muscle.LOWER_BACK),
        ),
        isGerman = true,
    )

    private fun workout(vararg ids: String) = Workout("w", "Beine", exercises = ids.map { PlannedExercise("planned $it", it, SetGoal(4, 6, 8, 120)) })

    private fun Workout.newIds(vararg there: Device, complaints: Set<Complaint> = emptySet()) = replacements(there.toSet(), complaints, catalog).map { it.new?.id }

    @Test
    fun `everything there means nothing to replace`() {
        assertEquals(emptyList<String>(), workout("Leg_Press", "Bodyweight_Squat").newIds(Device.LEG_PRESS))
        assertEquals("the app does not know this one", emptyList<String>(), workout("Strange Machine", "deleted").newIds())
    }

    @Test
    fun `a missing machine is replaced by the same movement with a device that is there`() {
        val replacement = workout("Leg_Press").replacements(setOf(Device.BARBELL), emptySet(), catalog).single()
        assertEquals(setOf(Device.LEG_PRESS), replacement.missing)
        assertEquals("Barbell_Squat", replacement.new?.id)
        assertEquals("without any device only if nothing else works", listOf("Bodyweight_Squat"), workout("Leg_Press").newIds(Device.BENCH))
        assertNull("a stretch is no replacement for a row", workout("Seated_Cable_Rows").replacements(setOf(Device.BARBELL), emptySet(), catalog).single().new)
    }

    @Test
    fun `no exercise appears twice`() {
        assertEquals(listOf("Dumbbell_Lunges"), workout("Barbell_Squat", "Leg_Press").newIds(Device.BARBELL, Device.DUMBBELLS))
        assertEquals(listOf("Dumbbell_Lunges", "Bodyweight_Squat"), workout("Barbell_Squat", "Leg_Press").newIds(Device.DUMBBELLS))
    }

    @Test
    fun `a sore knee gets no squat instead of the leg press`() {
        assertEquals(listOf(null), workout("Leg_Press").newIds(Device.BARBELL, Device.DUMBBELLS, complaints = setOf(Complaint.KNEE)))
        assertEquals(listOf("Barbell_Squat"), workout("Leg_Press").newIds(Device.BARBELL, complaints = setOf(Complaint.WRIST)))
    }

    @Test
    fun `goals and order stay the same`() {
        val before = workout("Seated_Cable_Rows", "Leg_Press")
        val after = before.with(before.replacements(setOf(Device.BARBELL), emptySet(), catalog))
        assertEquals(listOf("Seated_Cable_Rows", "Barbell_Squat"), after.exercises.map { it.exerciseId })
        assertEquals(before.exercises.map { it.id to it.goal }, after.exercises.map { it.id to it.goal })
    }
}
