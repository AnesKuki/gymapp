package io.github.aneskuki.gymapp.domain.progress

import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.gym.WeightSteps
import io.github.aneskuki.gymapp.domain.gym.above
import io.github.aneskuki.gymapp.domain.gym.below
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.stressOf
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import java.time.Duration
import java.time.Instant
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/** Womit der nächste Satz beginnen soll. */
data class Target(val kg: Double, val reps: Int)

/** Was die App vor dem ersten Satz rät. Die Regeln stehen in SPEC A13, die Quellen in `docs/adr/0006-gewicht-steigern.md`. */
sealed interface Advice {
    /** Diese Werte lassen sich mit einem Tipp übernehmen, sonst `null`. */
    val target: Target? get() = null

    /** Mehr Gewicht, nach [trainings] guten Trainings hintereinander. [isBigStep] heißt: Kleinere Stufen wären besser. */
    data class Increase(val fromKg: Double, override val target: Target, val trainings: Int, val isBigStep: Boolean) : Advice

    /** Der Sprung auf [nextKg] ist noch zu groß, erst müssen alle Sätze [reps] haben. */
    data class MoreReps(val reps: Int, val nextKg: Double, val isBigStep: Boolean) : Advice

    /** Es fehlen noch [trainings] gute Trainings bis [nextKg]. */
    data class Soon(val trainings: Int, val nextKg: Double) : Advice

    /** Bereit für mehr, aber das Gerät endet hier. */
    data class AtMaximum(val maxKg: Double) : Advice

    /** Zweimal zu schwer, zurück zum Gewicht davor. */
    data class Decrease(override val target: Target) : Advice

    /** Leichter einsteigen nach [weeks] Wochen Pause. */
    data class EaseIn(val weeks: Int, override val target: Target) : Advice

    /** Hier zum ersten Mal, im Studio [gymId] waren es [kg]. */
    data class Elsewhere(val kg: Double, val gymId: String?) : Advice

    /** Seit [weeks] Wochen kein besseres 1RM. */
    data class Plateau(val weeks: Int) : Advice

    companion object {
        /** So viele Wiederholungen über dem Bereich in jedem Satz heißen: viel zu leicht. */
        const val TooLightReps = 3
    }
}

/**
 * [sessions] ist der Verlauf, der hier zählt, [elsewhere] der aus anderen Studios, beide mit dem neuesten am Ende. [steps]
 * sind die Gewichte, die es am Gerät gibt.
 */
fun adviceFor(
    exercise: Exercise,
    goal: SetGoal,
    sessions: List<Session>,
    elsewhere: List<Session>,
    steps: WeightSteps,
    complaints: Set<Complaint>,
    now: Instant,
): Advice? {
    val last = sessions.lastOrNull() ?: return elsewhere.lastOrNull()?.takeIf { it.topKg > 0 }?.let { Advice.Elsewhere(it.topKg, it.gymId) }
    val kg = last.topKg
    val weakest = last.sets.minOf { it.reps }
    fun target(newKg: Double) = Target(newKg, floor(repsAt(newKg, kg, weakest) + Tiny).toInt().coerceIn(goal.minReps, goal.maxReps))

    val pause = Duration.between(last.startedAt, now)
    if (pause >= LongPause) {
        val lighter = steps.atMost(kg * (1 - EaseInShare))
        return if (kg > 0 && lighter < kg) Advice.EaseIn((pause.toDays() / 7).toInt(), target(lighter)) else null
    }

    val same = sessions.takeLastWhile { it.topKg isAbout kg }
    if (kg > 0 && same.size >= 2 && same.takeLast(2).all { it.isBelow(goal) }) {
        val lighter = sessions.lastOrNull { it.topKg < kg - Tiny && it.topKg > 0 }?.topKg ?: steps.below(kg)
        return if (lighter < kg) Advice.Decrease(target(lighter)) else null
    }

    val good = same.takeLastWhile { it.isAtTop(goal) }.size
    if (good == 0) return null
    val isStressed = stressOf(exercise.id)?.any { it in complaints } == true
    val missing = (if (isStressed) 3 else 2) - good
    val isReady = missing <= 0 || (!isStressed && weakest >= goal.maxReps + Advice.TooLightReps)
    val next = steps.nextFrom(kg, exercise.largestStep)
    if (next > steps.maxKg + Tiny) return if (isReady) Advice.AtMaximum(steps.maxKg) else null

    // Wie viel leichter ein paar Kilo am eigenen Körper sind, weiß die App nicht. Dort gibt es nichts zu rechnen.
    if (kg == 0.0) return if (isReady) Advice.Increase(0.0, Target(next, goal.minReps), good, isBigStep = false) else Advice.Soon(missing, next)
    val isBigStep = next / kg - 1 >= BigStep - Tiny
    return when {
        repsAt(next, kg, weakest) < goal.minReps - Tiny -> Advice.MoreReps(ceil(repsAt(kg, next, goal.minReps) - Tiny).toInt(), next, isBigStep)
        isReady -> Advice.Increase(kg, target(next), good, isBigStep)
        else -> Advice.Soon(missing, next)
    }
}

/** Seit wie vielen Wochen das geschätzte 1RM nicht mehr steigt. `null`, solange es keine vier Wochen und vier Trainings sind. */
fun List<Session>.plateauWeeks(): Int? {
    val known = filter { it.oneRepMax != null }
    val best = known.maxOfOrNull { it.oneRepMax ?: 0.0 } ?: return null
    val since = known.dropWhile { it.oneRepMax != best }
    val days = Duration.between(since.first().startedAt, since.last().startedAt).toDays()
    return (days / 7).toInt().takeIf { days >= 28 && since.size > 4 }
}

/** Alle geplanten Sätze am oberen Ende. Wer zum Schluss Gewicht abnimmt, war nicht so weit. */
private fun Session.isAtTop(range: SetGoal) = sets.size >= goal.sets && sets.all { it.reps >= range.maxReps } && sets.last().weightKg isAbout topKg

/** Mehr als die Hälfte der Sätze unter dem Bereich. */
private fun Session.isBelow(range: SetGoal) = sets.count { it.reps < range.minReps } * 2 > sets.size

/** Wie viele Wiederholungen nach Epley mit [newKg] gehen, wenn mit [kg] [reps] gingen. */
private fun repsAt(newKg: Double, kg: Double, reps: Int) = 30 * (kg * (1 + reps / 30.0) / newKg - 1)

/** Höchstens so viel mehr auf einmal, als Anteil. Beine und Po vertragen mehr. */
private val Exercise.largestStep
    get() = if (movement == Movement.SQUAT || movement == Movement.HINGE || areas.any { it == FocusArea.LEGS || it == FocusArea.GLUTES }) .1 else .05

/** Mindestens die nächste Stufe. Ist die winzig, geht es weiter bis zur Hälfte von [largest], aber nie darüber hinaus. */
private fun WeightSteps.nextFrom(kg: Double, largest: Double): Double {
    var next = above(kg)
    while (next < kg * (1 + largest / 2) - Tiny && above(next) <= kg * (1 + largest) + Tiny) next = above(next)
    return next
}

private fun WeightSteps.atMost(kg: Double) = if (kg < minKg) minKg else minKg + floor((kg - minKg) / stepKg + Tiny) * stepKg

private infix fun Double.isAbout(other: Double) = abs(this - other) < Tiny

private val LongPause: Duration = Duration.ofDays(21)
private const val EaseInShare = .1
private const val BigStep = .15

/** Fängt Rundungsfehler ab. */
private const val Tiny = 1e-6
