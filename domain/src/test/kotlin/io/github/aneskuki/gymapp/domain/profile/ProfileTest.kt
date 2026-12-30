package io.github.aneskuki.gymapp.domain.profile

import io.github.aneskuki.gymapp.domain.profile.Equipment.BARBELL_AND_BENCH
import io.github.aneskuki.gymapp.domain.profile.Equipment.TRAP_BAR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileTest {
    private val year = 2026
    private val complete = Profile(
        goal = Goal.BUILD_MUSCLE,
        sex = Sex.FEMALE,
        birthYear = 1996,
        heightCm = 180,
        weightKg = 80.0,
        targetWeightKg = 84.0,
        experience = Experience.UP_TO_TWO_YEARS,
        trainingDays = 4,
        sessionMinutes = 60,
        place = TrainingPlace.GYM,
    )

    private fun accepts(profile: Profile) = profile.invalidAnswers(year).isEmpty()

    @Test
    fun `a new profile misses every answer without a default`() {
        assertEquals(Answer.entries.toSet(), Profile().invalidAnswers(year))
    }

    @Test
    fun `accepts a complete profile`() {
        assertEquals(emptySet<Answer>(), complete.invalidAnswers(year))
    }

    @Test
    fun `accepts heights from 120 to 230 cm`() {
        listOf(120, 205, 230).forEach { assertTrue("$it", accepts(complete.copy(heightCm = it))) }
        listOf(0, 18, 119, 231).forEach {
            assertEquals(setOf(Answer.HEIGHT), complete.copy(heightCm = it).invalidAnswers(year))
        }
    }

    @Test
    fun `accepts weights from 30 to 300 kg`() {
        listOf(30.0, 82.5, 300.0).forEach { assertTrue("$it", accepts(complete.copy(weightKg = it, targetWeightKg = it))) }
        listOf(8.0, 29.9, 300.1).forEach {
            assertEquals(setOf(Answer.WEIGHT, Answer.TARGET_WEIGHT), complete.copy(weightKg = it, targetWeightKg = it).invalidAnswers(year))
        }
    }

    @Test
    fun `accepts ages from 14 to 100`() {
        listOf(1926, 1996, 2012).forEach { assertTrue("$it", accepts(complete.copy(birthYear = it))) }
        listOf(96, 1925, 2013, 2027).forEach {
            assertEquals(setOf(Answer.BIRTH_YEAR), complete.copy(birthYear = it).invalidAnswers(year))
        }
    }

    @Test
    fun `a gym starts with the usual equipment and home with none`() {
        assertEquals(Equipment.entries.toSet() - TRAP_BAR, Profile().withPlace(TrainingPlace.GYM).equipment)
        assertEquals(emptySet<Equipment>(), Profile().withPlace(TrainingPlace.GYM).withPlace(TrainingPlace.HOME).equipment)
    }

    @Test
    fun `changing the place keeps equipment that was picked by hand`() {
        val picked = setOf(BARBELL_AND_BENCH, TRAP_BAR)

        val moved = Profile().withPlace(TrainingPlace.GYM).copy(equipment = picked).withPlace(TrainingPlace.HOME)

        assertEquals(picked, moved.equipment)
    }

    @Test
    fun `every answer is asked for in exactly one step`() {
        assertEquals(Answer.entries, OnboardingStep.entries.flatMap { it.answers })
    }

    @Test
    fun `the sleep goal stays between 5 and 12 hours`() {
        assertEquals(510, Profile().withMoreSleep().sleepGoalMinutes)
        assertEquals(450, Profile().withLessSleep().sleepGoalMinutes)
        assertEquals(720, Profile(sleepGoalMinutes = 720).withMoreSleep().sleepGoalMinutes)
        assertEquals(300, Profile(sleepGoalMinutes = 300).withLessSleep().sleepGoalMinutes)
    }

    @Test
    fun `only someone who is surely 18 counts as an adult`() {
        assertEquals(listOf(true, false, false), listOf(2007, 2008, 2010).map { Profile(birthYear = it).isAdult(2026) })
        assertFalse(Profile().isAdult(2026))
    }

    @Test
    fun `reads weights with a comma or a point`() {
        assertEquals(82.5, parseKilograms("82,5"))
        assertEquals(82.5, parseKilograms("82.5"))
        assertEquals(82.0, parseKilograms("82,"))
        listOf("", ",", "8,2,5").forEach { assertEquals(it, null, parseKilograms(it)) }
        assertFalse(accepts(complete.copy(weightKg = parseKilograms(""))))
    }
}
