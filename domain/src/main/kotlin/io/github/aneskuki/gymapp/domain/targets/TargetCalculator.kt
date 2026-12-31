package io.github.aneskuki.gymapp.domain.targets

import io.github.aneskuki.gymapp.domain.profile.Goal
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.profile.Sex
import java.time.LocalDate
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

/** Kalorien- und Nährstoffziele für einen Tag, samt den Zwischenwerten, aus denen es entsteht. */
data class DailyTargets(
    val restingKcal: Int,
    val activityFactor: Double,
    val goalPercent: Int,
    val proteinPerKg: Double,
    val proteinWeightKg: Double,
    val kcal: Int,
    val proteinGrams: Int,
    val fatGrams: Int,
    val carbGrams: Int,
)

/** Braucht ein vollständiges Profil. Woher die Werte stammen, steht in `docs/adr/0003-zielwerte.md`. */
fun dailyTargets(profile: Profile, currentYear: Int): DailyTargets {
    val goal = requireNotNull(profile.goal)
    val weightKg = requireNotNull(profile.weightKg)
    val age = currentYear - requireNotNull(profile.birthYear)

    val resting = profile.measuredRestingKcal?.toDouble()
        ?: (10 * weightKg + 6.25 * requireNotNull(profile.heightCm) - 5 * age + requireNotNull(profile.sex).restingOffset)
    val activityFactor = activityFactor(requireNotNull(profile.trainingDays))
    val goalPercent = if (profile.isAdult(currentYear)) goal.kcalPercent else goal.kcalPercent.coerceAtLeast(0)
    val proteinWeightKg = minOf(weightKg, requireNotNull(profile.targetWeightKg))

    // Auch eine Anpassung nach unten endet beim Grundumsatz.
    val kcal = ((resting * activityFactor * (100 + goalPercent) / 100).roundToInt() + (profile.kcalCorrection ?: 0)).coerceAtLeast(resting.roundToInt())
    val proteinPerKg = profile.proteinPerKg ?: goal.proteinPerKg
    val proteinGrams = (proteinWeightKg * proteinPerKg).roundToInt()
    val fatGrams = (kcal * FAT_SHARE / 9).roundToInt()

    return DailyTargets(
        restingKcal = resting.roundToInt(),
        activityFactor = activityFactor,
        goalPercent = goalPercent,
        proteinPerKg = proteinPerKg,
        proteinWeightKg = proteinWeightKg,
        kcal = kcal,
        proteinGrams = proteinGrams,
        fatGrams = fatGrams,
        // Was nach Protein und Fett übrig ist.
        carbGrams = ((kcal - 4 * proteinGrams - 9 * fatGrams) / 4).coerceAtLeast(0),
    )
}

/**
 * Das Profil mit dem gemessenen Grundumsatz [kcal], wenn sich das Übernehmen lohnt. Sonst `null`: Die Messung weicht kaum
 * von dem ab, womit die App schon rechnet, oder so weit von der Formel, dass sie nicht stimmen kann.
 */
fun Profile.withMeasuredRest(kcal: Int, currentYear: Int): Profile? {
    val formula = dailyTargets(withFormulaRest(), currentYear).restingKcal
    val current = measuredRestingKcal ?: formula
    return withFormulaRest().copy(measuredRestingKcal = kcal).takeIf { (kcal - current).absoluteValue >= 25 && kcal in (formula * .7).toInt()..(formula * 1.3).toInt() }
}

/** Die App rechnet den Grundumsatz selbst. Mit einem anderen Grundumsatz beginnt auch die Anpassung nach dem Gewicht von vorne. */
fun Profile.withFormulaRest() = copy(measuredRestingKcal = null, kcalCorrection = null, kcalCorrectedOn = null)

/** Das Profil, mit dem genau [kcal] als Tagesziel herauskommt. */
fun Profile.withKcal(kcal: Int, today: LocalDate) =
    copy(kcalCorrection = kcal - dailyTargets(copy(kcalCorrection = null), today.year).kcal, kcalCorrectedOn = today)

/** Anteil der Kalorien, der aus Fett kommt. */
private const val FAT_SHARE = .3

private val Sex.restingOffset
    get() = when (this) {
        Sex.MALE -> 5
        Sex.FEMALE -> -161
        Sex.DIVERSE_OR_UNSTATED -> -78
    }

private fun activityFactor(trainingDays: Int) = when {
    trainingDays <= 3 -> 1.45
    trainingDays == 4 -> 1.55
    else -> 1.65
}

private val Goal.kcalPercent
    get() = when (this) {
        Goal.BUILD_MUSCLE -> 10
        Goal.LOSE_WEIGHT -> -15
        Goal.STRENGTH -> 5
        Goal.FITNESS -> 0
    }

private val Goal.proteinPerKg
    get() = when (this) {
        Goal.LOSE_WEIGHT -> 2.0
        Goal.BUILD_MUSCLE, Goal.STRENGTH -> 1.8
        Goal.FITNESS -> 1.4
    }
