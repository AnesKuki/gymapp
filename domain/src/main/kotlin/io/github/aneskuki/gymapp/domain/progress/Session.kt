package io.github.aneskuki.gymapp.domain.progress

import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.training.DoneSet
import java.time.Instant
import kotlin.math.roundToInt

/** Eine Übung in einem fertigen Training, mit mindestens einem Satz. [goal] galt damals. */
data class Session(val trainingId: String, val gymId: String?, val startedAt: Instant, val goal: SetGoal, val sets: List<DoneSet>) {
    /** Das schwerste Gewicht, 0 mit dem eigenen Körper. */
    val topKg get() = sets.maxOf { it.weightKg }

    val topReps get() = sets.maxOf { it.reps }

    val volumeKg get() = sets.sumOf { it.weightKg * it.reps }

    /** `null`, wenn sich aus keinem Satz etwas schätzen lässt. */
    val oneRepMax get() = sets.mapNotNull { it.oneRepMax }.maxOrNull()
}

/** Was in diesen Verlauf gehört. */
fun List<Session>.of(key: HistoryKey) = filter { !key.isPerGym || it.gymId == key.gymId }

/**
 * Das geschätzte Gewicht für genau eine Wiederholung, nach Epley, auf 0,5 kg gerundet. Über 12 Wiederholungen wird es zu
 * ungenau, und ohne Gewicht gibt es nichts zu schätzen.
 */
val DoneSet.oneRepMax: Double?
    get() = when {
        weightKg <= 0 || reps !in 1..12 -> null
        reps == 1 -> weightKg
        else -> (weightKg * (1 + reps / 30.0) * 2).roundToInt() / 2.0
    }

/** Eine Zahl, die sich über die Zeit verfolgen lässt. */
enum class Metric(val of: (Session) -> Double?) {
    ONE_REP_MAX(Session::oneRepMax),
    WEIGHT({ session -> session.topKg.takeIf { it > 0 } }),
    VOLUME({ session -> session.volumeKg.takeIf { it > 0 } }),
    REPS({ it.topReps.toDouble() }),
}

/** Mit dem eigenen Körper zählen nur die Wiederholungen. Ein 1RM fehlt, wenn alle Sätze dafür zu lang waren. */
fun List<Session>.metrics(): List<Metric> =
    if (all { it.topKg == 0.0 }) listOf(Metric.REPS) else listOf(Metric.ONE_REP_MAX, Metric.WEIGHT, Metric.VOLUME).filter { metric -> any { metric.of(it) != null } }
