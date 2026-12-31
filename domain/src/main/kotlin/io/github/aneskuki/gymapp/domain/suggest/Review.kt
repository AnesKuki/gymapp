package io.github.aneskuki.gymapp.domain.suggest

import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.targets.dailyTargets
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

/** Was eine KI vorschlägt, noch ungeprüft. `null` heißt: so lassen. */
data class Proposal(val reasons: List<String>, val plan: Plan? = null, val kcal: Int? = null, val proteinGrams: Int? = null)

/** Warum ein Teil des Vorschlags nicht übernommen werden kann. */
enum class Refusal { UNKNOWN_EXERCISE, IMPOSSIBLE_PLAN, KCAL, PROTEIN }

/** Was davon brauchbar ist und sich vom jetzigen Stand unterscheidet. */
data class Review(val reasons: List<String>, val plan: Plan?, val kcal: Int?, val proteinPerKg: Double?, val refusals: List<Refusal>) {
    val hasChanges get() = plan != null || kcal != null || proteinPerKg != null
}

/** Weiter weg vom jetzigen Ziel ist ein Vorschlag eher ein Irrtum. */
private const val MOST_KCAL_CHANGE = 500
private val ProteinPerKg = 1.2..2.4
private const val MOST_EXERCISES = 20

/** Jeder Teil zählt für sich: Ein unbrauchbarer Plan verdirbt die Ziele nicht. */
fun Proposal.review(profile: Profile, current: Plan?, catalog: ExerciseCatalog, currentYear: Int): Review {
    val now = dailyTargets(profile, currentYear)
    val refusals = mutableListOf<Refusal>()

    val planProblem = plan?.problem(catalog)
    if (planProblem != null) refusals += planProblem
    val newPlan = plan.takeIf { planProblem == null && plan?.content() != current?.content() }

    val newKcal = kcal?.takeIf { it != now.kcal }
    val isKcalFine = newKcal == null || ((newKcal - now.kcal).absoluteValue <= MOST_KCAL_CHANGE && newKcal >= now.restingKcal)
    if (!isKcalFine) refusals += Refusal.KCAL

    val perKg = proteinGrams?.takeIf { it != now.proteinGrams }?.let { (it / now.proteinWeightKg * 20).roundToInt() / 20.0 }?.takeIf { it != now.proteinPerKg }
    val isProteinFine = perKg == null || perKg in ProteinPerKg
    if (!isProteinFine) refusals += Refusal.PROTEIN

    return Review(reasons, newPlan, newKcal.takeIf { isKcalFine }, perKg.takeIf { isProteinFine }, refusals)
}

private fun Plan.problem(catalog: ExerciseCatalog): Refusal? {
    val weekdays = days.mapNotNull { it.weekday }
    return when {
        days.any { day -> day.exercises.any { catalog[it.exerciseId] == null } } -> Refusal.UNKNOWN_EXERCISE
        days.size !in 1..7 || weekdays.distinct().size != weekdays.size -> Refusal.IMPOSSIBLE_PLAN
        days.any { day -> day.exercises.size !in 1..MOST_EXERCISES || day.exercises.any { !it.goal.isPossible } } -> Refusal.IMPOSSIBLE_PLAN
        else -> null
    }
}

/** Ohne Namen und IDs, denn die ändern nichts am Training. */
private fun Plan.content() = days.map { day -> day.weekday to day.exercises.map { it.exerciseId to it.goal } }

/** Ein Trainingstag, wie er war und wie er werden soll. Ohne [new] fällt er weg, ohne [old] ist er neu. */
data class DayChange(val old: Workout?, val new: Workout?, val exercises: List<ExerciseChange>)

/** Ohne [new] fällt die Übung weg, ohne [old] ist sie neu. */
data class ExerciseChange(val exerciseId: String, val old: SetGoal?, val new: SetGoal?)

/** Stellt die Tage gegenüber, zuerst die am selben Wochentag, die übrigen der Reihe nach. */
fun Plan?.changesTo(new: Plan): List<DayChange> {
    val left = this?.days.orEmpty().toMutableList()
    val sameWeekday = new.days.associateWith { day -> left.find { day.weekday != null && it.weekday == day.weekday }?.also(left::remove) }
    val changes = new.days.map { day -> (sameWeekday[day] ?: left.removeFirstOrNull()).let { DayChange(it, day, exerciseChanges(it, day)) } }
    return changes + left.map { DayChange(it, null, exerciseChanges(it, null)) }
}

private fun exerciseChanges(old: Workout?, new: Workout?): List<ExerciseChange> {
    val left = old?.exercises.orEmpty().toMutableList()
    val changes = new?.exercises.orEmpty().map { exercise ->
        val before = left.find { it.exerciseId == exercise.exerciseId }?.also(left::remove)
        ExerciseChange(exercise.exerciseId, before?.goal, exercise.goal)
    }
    return changes + left.map { ExerciseChange(it.exerciseId, it.goal, null) }
}
