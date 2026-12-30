package io.github.aneskuki.gymapp.domain.targets

import io.github.aneskuki.gymapp.domain.profile.Goal
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.profile.Sex
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TargetCalculatorTest {
    private val year = 2026
    private val profile = Profile(
        goal = Goal.BUILD_MUSCLE,
        sex = Sex.MALE,
        birthYear = 1996,
        heightCm = 180,
        weightKg = 80.0,
        targetWeightKg = 84.0,
        trainingDays = 4,
    )

    private fun targets(profile: Profile) = dailyTargets(profile, year)

    @Test
    fun `calculates calories and protein with every step in between`() {
        assertEquals(
            DailyTargets(
                restingKcal = 1780,
                activityFactor = 1.55,
                goalPercent = 10,
                proteinPerKg = 1.8,
                proteinWeightKg = 80.0,
                kcal = 3035,
                proteinGrams = 144,
                fatGrams = 101,
                carbGrams = 387,
            ),
            targets(profile),
        )
    }

    @Test
    fun `resting energy follows height and sex`() {
        val expected = mapOf(
            Sex.MALE to listOf(1593, 1780, 1968),
            Sex.FEMALE to listOf(1427, 1614, 1802),
            Sex.DIVERSE_OR_UNSTATED to listOf(1510, 1697, 1885),
        )

        expected.forEach { (sex, values) ->
            assertEquals(sex.name, values, listOf(150, 180, 210).map { targets(profile.copy(sex = sex, heightCm = it)).restingKcal })
        }
    }

    @Test
    fun `a measured resting energy replaces the formula once it is accepted`() {
        val accepted = checkNotNull(profile.withMeasuredRest(1900, year))

        assertEquals(1900, targets(accepted).restingKcal)
        assertEquals(3240, targets(accepted).kcal)
        // Erst eine deutlich andere Messung lohnt eine neue Frage.
        assertNull(accepted.withMeasuredRest(1910, year))
        assertEquals(1850, accepted.withMeasuredRest(1850, year)?.measuredRestingKcal)
    }

    @Test
    fun `a measurement is only offered when it differs and is plausible`() {
        listOf(1780, 1800, 900, 3000, 0).forEach { assertNull("$it", profile.withMeasuredRest(it, year)) }
    }

    @Test
    fun `more training days raise the activity`() {
        assertEquals(listOf(1.45, 1.45, 1.55, 1.65, 1.65), (2..6).map { targets(profile.copy(trainingDays = it)).activityFactor })
    }

    @Test
    fun `every goal changes calories and protein`() {
        val expected = mapOf(
            Goal.BUILD_MUSCLE to (3035 to 144),
            Goal.LOSE_WEIGHT to (2345 to 160),
            Goal.STRENGTH to (2897 to 144),
            Goal.FITNESS to (2759 to 112),
        )

        assertEquals(expected, Goal.entries.associateWith { goal -> targets(profile.copy(goal = goal)).let { it.kcal to it.proteinGrams } })
    }

    @Test
    fun `protein uses the target weight only when it is lower`() {
        assertEquals(126, targets(profile.copy(targetWeightKg = 70.0)).proteinGrams)
        assertEquals(144, targets(profile.copy(targetWeightKg = 90.0)).proteinGrams)
    }

    /** Aus dem Geburtsjahr allein ist 18 oder noch 17 nicht zu unterscheiden, deshalb gilt der Schutz das ganze Jahr. */
    @Test
    fun `there is no deficit until the person is surely an adult`() {
        val percents = listOf(14, 17, 18, 19).map { age -> targets(profile.copy(goal = Goal.LOSE_WEIGHT, birthYear = year - age)).goalPercent }

        assertEquals(listOf(0, 0, 0, -15), percents)
    }

    @Test
    fun `the surplus stays for young people`() {
        assertEquals(10, targets(profile.copy(birthYear = year - 16)).goalPercent)
    }

    @Test
    fun `a correction adds up, and a new resting energy starts it over`() {
        val day = LocalDate.of(year, 6, 1)
        val corrected = profile.withCorrectedKcal(100, day).withCorrectedKcal(-250, day.plusDays(14))
        assertEquals(targets(profile).kcal - 150, targets(corrected).kcal)
        assertEquals(day.plusDays(14), corrected.kcalCorrectedOn)
        val measured = checkNotNull(corrected.withMeasuredRest(targets(profile).restingKcal + 100, year))
        assertEquals(listOf(null, null), listOf(measured.kcalCorrection, measured.kcalCorrectedOn))
        assertEquals("back to the formula", profile, measured.withCorrectedKcal(100, day).withFormulaRest())
    }

    @Test
    fun `calories never fall below the resting energy`() {
        for (goal in Goal.entries) for (sex in Sex.entries) for (days in Profile.TRAINING_DAYS)
            for (height in Profile.HEIGHT_CM step 10) for (weight in 30..300 step 30) for (age in listOf(14, 18, 19, 60, 100)) {
                val person = profile.copy(
                    goal = goal,
                    sex = sex,
                    trainingDays = days,
                    heightCm = height,
                    weightKg = weight.toDouble(),
                    birthYear = year - age,
                )
                val result = targets(person)
                assertTrue("$result für $person", result.kcal >= result.restingKcal)
            }
    }
}
