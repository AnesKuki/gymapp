package io.github.aneskuki.gymapp.domain.health

import java.time.Duration
import java.time.Instant

/** Etwas mit Anfang und Ende, zum Beispiel ein Training in der App oder ein Workout der Uhr. */
interface Timed {
    val startedAt: Instant
    val endedAt: Instant
}

/**
 * Ob beide dasselbe Training meinen: Sie überschneiden sich mindestens zur Hälfte des kürzeren. So passt es auch, wenn
 * die Uhr später startet oder danach vergessen weiterläuft.
 */
fun Timed.isSameAs(other: Timed): Boolean {
    val shared = Duration.between(maxOf(startedAt, other.startedAt), minOf(endedAt, other.endedAt))
    val shorter = minOf(Duration.between(startedAt, endedAt), Duration.between(other.startedAt, other.endedAt))
    return shared > Duration.ZERO && shared.multipliedBy(2) >= shorter
}

/** Die Workouts der Uhr ohne die, die schon als eigenes Training zählen. */
fun <T : Timed> List<T>.apartFrom(trainings: List<Timed>): List<T> = filter { workout -> trainings.none { it.isSameAs(workout) } }
