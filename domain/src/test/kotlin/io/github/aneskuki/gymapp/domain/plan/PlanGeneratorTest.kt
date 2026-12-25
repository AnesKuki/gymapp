package io.github.aneskuki.gymapp.domain.plan

import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.domain.profile.Equipment
import io.github.aneskuki.gymapp.domain.profile.Experience
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.domain.profile.Goal
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.profile.TrainingPlace
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanGeneratorTest {
    private val gym = Profile(goal = Goal.BUILD_MUSCLE, experience = Experience.UP_TO_TWO_YEARS, heightCm = 178, trainingDays = 4, sessionMinutes = 60)
        .withPlace(TrainingPlace.GYM)
    private val options = Slot.entries.flatMap { it.options.toList() }

    private fun PlanSuggestion.ids() = days.flatMap { it.exercises }.map { it.exerciseId }

    /** Alle Teilmengen der Ausstattung. */
    private val everyEquipment = Equipment.entries.fold(listOf(emptySet<Equipment>())) { sets, item -> sets + sets.map { it + item } }

    private fun everyProfile() = everyEquipment.asSequence().flatMap { equipment ->
        Profile.TRAINING_DAYS.asSequence().flatMap { days ->
            Profile.SESSION_MINUTES.asSequence().flatMap { minutes ->
                Goal.entries.asSequence().map { gym.copy(equipment = equipment, trainingDays = days, sessionMinutes = minutes, goal = it) }
            }
        }
    }

    @Test
    fun `every combination gives full days that fit into the session`() {
        everyProfile().forEach { profile ->
            val plan = suggestPlan(profile)
            assertEquals("$profile", profile.trainingDays, plan.days.size)
            plan.days.forEach { day ->
                val case = "${profile.equipment} ${profile.trainingDays} ${profile.sessionMinutes} ${profile.goal} ${day.kind}"
                assertTrue("zu wenig: $case", day.exercises.size >= 3)
                assertTrue("zu lang: $case", day.exercises.sumOf { it.goal.seconds } <= checkNotNull(profile.sessionMinutes) * 60)
                assertEquals("doppelt: $case", day.exercises.size, day.exercises.distinctBy { it.exerciseId }.size)
            }
        }
    }

    @Test
    fun `only exercises with available equipment appear`() {
        everyProfile().forEach { profile ->
            val devices = profile.equipment.flatMapTo(mutableSetOf()) { it.devices }
            suggestPlan(profile).ids().forEach { id ->
                assertTrue("$id mit ${profile.equipment}", options.any { it.exerciseId == id && devices.containsAll(it.needs) })
            }
        }
        // Mit einem Studio zählen dessen Geräte statt der Angaben im Profil.
        val onlyDumbbells = suggestPlan(gym, setOf(Device.DUMBBELLS, Device.BENCH)).ids()
        assertFalse("Barbell_Bench_Press_-_Medium_Grip" in onlyDumbbells)
        assertTrue("Dumbbell_Bench_Press" in onlyDumbbells)
    }

    @Test
    fun `complaints leave out exercises that often hurt there`() {
        Complaint.entries.forEach { complaint ->
            everyEquipment.forEach { equipment ->
                val plan = suggestPlan(gym.copy(equipment = equipment, complaints = setOf(complaint)))
                plan.ids().forEach { id -> assertTrue("$id bei $complaint", options.any { it.exerciseId == id && complaint !in it.stress }) }
                assertTrue("$complaint mit $equipment", plan.days.all { it.exercises.size >= 2 })
            }
        }
        val all = suggestPlan(gym.copy(equipment = emptySet(), complaints = Complaint.entries.toSet()))
        assertTrue(all.days.isNotEmpty())
    }

    @Test
    fun `from 190 cm on, exercises that suit long limbs come first`() {
        val average = suggestPlan(gym).ids()
        val tall = suggestPlan(gym.copy(heightCm = 205, equipment = Equipment.entries.toSet())).ids()
        assertTrue("Barbell_Bench_Press_-_Medium_Grip" in average && "Barbell_Deadlift" in average)
        assertTrue("Dumbbell_Bench_Press" in tall && "Romanian_Deadlift" in tall && "Trap_Bar_Deadlift" in tall)
        assertFalse("Barbell_Bench_Press_-_Medium_Grip" in tall || "Barbell_Deadlift" in tall)
        // Nur eine Vorliebe: Gibt es nichts anderes, bleibt die Langhantelbank.
        val onlyBarbell = suggestPlan(gym.copy(heightCm = 205, equipment = setOf(Equipment.BARBELL_AND_BENCH))).ids()
        assertTrue("Barbell_Bench_Press_-_Medium_Grip" in onlyBarbell)
    }

    @Test
    fun `the split follows the number of days`() {
        fun kinds(days: Int) = suggestPlan(gym.copy(trainingDays = days)).days.map { "${it.kind} ${it.letter ?: ""}".trim() }
        assertEquals(listOf("FULL_BODY A", "FULL_BODY B"), kinds(2))
        assertEquals(listOf("FULL_BODY A", "FULL_BODY B", "FULL_BODY C"), kinds(3))
        assertEquals(listOf("UPPER_BODY A", "LOWER_BODY A", "UPPER_BODY B", "LOWER_BODY B"), kinds(4))
        assertEquals(listOf("PUSH", "PULL", "LEGS", "UPPER_BODY", "LOWER_BODY"), kinds(5))
        assertEquals(listOf("PUSH A", "PULL A", "LEGS A", "PUSH B", "PULL B", "LEGS B"), kinds(6))
        assertEquals(listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY), suggestPlan(gym).days.map { it.weekday })
    }

    @Test
    fun `without anything to pull, every day trains the whole body`() {
        val plan = suggestPlan(gym.copy(trainingDays = 6, equipment = emptySet()))
        assertEquals(Split.FULL_BODY, plan.split)
        assertFalse(plan.canPull)
        assertTrue(suggestPlan(gym.copy(equipment = setOf(Equipment.PULL_UP_BAR))).canPull)
    }

    @Test
    fun `with a full gym, every big area is trained at least twice a week`() {
        Profile.TRAINING_DAYS.forEach { days ->
            val plan = suggestPlan(gym.copy(trainingDays = days))
            listOf(FocusArea.CHEST, FocusArea.BACK, FocusArea.SHOULDERS, FocusArea.LEGS).forEach { area ->
                val ids = Slot.entries.filter { it.area == area }.flatMap { slot -> slot.options.map { it.exerciseId } }
                assertTrue("$area bei $days Tagen", plan.days.count { day -> day.exercises.any { it.exerciseId in ids } } >= 2)
            }
        }
    }

    @Test
    fun `heavy squats and heavy deadlifts never share a day`() {
        everyProfile().forEach { profile ->
            suggestPlan(profile).days.forEach { day -> assertFalse("$profile", day.exercises.map { it.exerciseId }.containsAll(listOf("Barbell_Squat", "Barbell_Deadlift"))) }
        }
    }

    @Test
    fun `goal, experience and focus change sets and reps`() {
        fun chest(profile: Profile) = suggestPlan(profile).days.first().exercises.first().goal
        assertEquals(SetGoal(3, 8, 12, 120), chest(gym))
        assertEquals(SetGoal(3, 3, 6, 180), chest(gym.copy(goal = Goal.STRENGTH)))
        assertEquals(SetGoal(3, 8, 12, 120), chest(gym.copy(goal = Goal.STRENGTH, experience = Experience.BEGINNER)))
        assertEquals(4, chest(gym.copy(experience = Experience.LONGER)).sets)
        assertEquals(3, chest(gym.copy(experience = Experience.LONGER, sessionMinutes = 45)).sets)
        assertEquals(4, chest(gym.copy(focusAreas = setOf(FocusArea.CHEST))).sets)
        // Wenige Wiederholungen nur mit der Stange, ohne Gewicht dafür mehr.
        assertEquals(SetGoal(3, 6, 10, 120), chest(gym.copy(goal = Goal.STRENGTH, equipment = setOf(Equipment.DUMBBELLS))))
        assertEquals(SetGoal(3, 10, 20, 60), suggestPlan(gym.copy(equipment = emptySet())).days.first().exercises.first().goal)
    }
}
