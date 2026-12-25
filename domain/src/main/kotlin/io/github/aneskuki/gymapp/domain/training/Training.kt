package io.github.aneskuki.gymapp.domain.training

import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.plan.newId
import java.time.Duration
import java.time.Instant
import kotlin.math.ceil

/** Ein geschaffter Satz. [weightKg] ist 0, wenn nur der eigene Körper das Gewicht ist. */
data class DoneSet(val weightKg: Double, val reps: Int, val doneAt: Instant)

/** Eine Übung in einem Training. [goal] ist das Ziel für heute, [sets] was davon geschafft ist. */
data class TrainedExercise(
    val id: String,
    val exerciseId: String,
    val goal: SetGoal,
    /** Der Platz im Workout, aus dem sie kommt. `null`, wenn sie erst im Training dazukam. */
    val plannedId: String? = null,
    val sets: List<DoneSet> = emptyList(),
    val isSkipped: Boolean = false,
) {
    val isDone get() = sets.size >= goal.sets
    val isOpen get() = !isDone && !isSkipped

    /**
     * Gewicht und Wiederholungen für den nächsten Satz, so wie beim [last] Mal. Liegt heute schon ein anderes Gewicht
     * auf, gilt das von heute. Beim ersten Mal ist es [firstKg].
     */
    fun nextSet(last: List<DoneSet>, firstKg: Double): Pair<Double, Int> {
        val today = sets.lastOrNull()
        val before = last.getOrNull(sets.size)
        val model = when {
            today == null -> before
            before != null && last[sets.size - 1].weightKg == today.weightKg -> before
            else -> today
        }
        return if (model == null) firstKg to goal.maxReps else model.weightKg to model.reps
    }
}

/** Ein laufendes oder, mit [endedAt], ein fertiges Training. */
data class Training(
    val id: String,
    val name: String,
    /** `null` bei einem freien Training. */
    val workoutId: String?,
    val gymId: String?,
    val startedAt: Instant,
    val endedAt: Instant? = null,
    val exercises: List<TrainedExercise> = emptyList(),
    val note: String = "",
    /** Bis wann die Satzpause dauert. `null` ohne Pause. */
    val restEndsAt: Instant? = null,
) {
    val setCount get() = exercises.sumOf { it.sets.size }

    private val lastSetAt get() = exercises.flatMap { it.sets }.maxOfOrNull { it.doneAt }

    /** Alles Gewicht zusammen, jede Wiederholung zählt. */
    val movedKg get() = exercises.sumOf { exercise -> exercise.sets.sumOf { it.weightKg * it.reps } }

    /** Wo es weitergeht: bei der zuletzt trainierten Übung, solange dort noch Sätze offen sind, sonst bei der nächsten. */
    fun current(): TrainedExercise? {
        val latest = exercises.filter { it.sets.isNotEmpty() }.maxByOrNull { it.sets.last().doneAt }
        return latest?.takeIf { it.isOpen } ?: nextAfter(latest?.id)
    }

    /** Die nächste offene Übung hinter [id], am Ende geht es vorne weiter. `null`, wenn keine mehr offen ist. */
    fun nextAfter(id: String?): TrainedExercise? {
        val place = exercises.indexOfFirst { it.id == id } + 1
        return (exercises.drop(place) + exercises.take(place)).firstOrNull { it.isOpen && it.id != id }
    }

    fun changed(id: String, change: (TrainedExercise) -> TrainedExercise) = copy(exercises = exercises.map { if (it.id == id) change(it) else it })

    /** Danach beginnt die Pause der Übung, außer es ist alles geschafft. */
    fun withSet(id: String, set: DoneSet): Training {
        val changed = changed(id) { it.copy(sets = it.sets + set, isSkipped = false) }
        val seconds = changed.exercises.find { it.id == id }?.goal?.restSeconds ?: 0
        return changed.copy(restEndsAt = set.doneAt.plusSeconds(seconds.toLong()).takeIf { seconds > 0 && changed.current() != null })
    }

    /** Fällt der jüngste Satz weg, endet auch seine Pause. */
    fun withoutSet(id: String, index: Int): Training {
        val changed = changed(id) { it.copy(sets = it.sets.filterIndexed { place, _ -> place != index }) }
        return if (changed.lastSetAt == lastSetAt) changed else changed.copy(restEndsAt = null)
    }

    /** Was von der Pause übrig ist, angefangene Sekunden zählen voll. */
    fun restLeft(now: Instant): Int =
        restEndsAt?.let { ceil(Duration.between(now, it).toMillis() / 1000.0).toInt().coerceAtLeast(0) } ?: 0

    /** Die ganze Pause vom letzten Satz bis zum Ende, mit Verlängerung. */
    val restSeconds get() = lastSetAt?.let(::restLeft) ?: 0

    fun restLonger(seconds: Int, now: Instant) = copy(restEndsAt = maxOf(restEndsAt ?: now, now).plusSeconds(seconds.toLong()))

    /** Tauscht die Übung aus. Sind schon Sätze eingetragen, bleiben sie stehen und nur der Rest wechselt, als neue Übung mit der ID [newId]. */
    fun swapped(id: String, exerciseId: String, newId: String) = copy(
        exercises = exercises.flatMap { old ->
            when {
                old.id != id -> listOf(old)
                old.sets.isEmpty() -> listOf(TrainedExercise(newId, exerciseId, old.goal, old.plannedId))
                else -> listOf(
                    old.copy(goal = old.goal.withSets(old.sets.size)),
                    TrainedExercise(newId, exerciseId, old.goal.withSets(old.goal.sets - old.sets.size), old.plannedId),
                )
            }
        },
    )

    /** Wer vergisst, das Training zu beenden, hat nicht bis [now] trainiert, sondern bis zum letzten Satz. */
    fun ended(now: Instant): Training {
        return copy(endedAt = lastSetAt?.takeIf { Duration.between(it, now) > Forgotten } ?: now, restEndsAt = null)
    }

    companion object {
        private val Forgotten: Duration = Duration.ofHours(1)

        fun of(workout: Workout?, name: String, gymId: String?, now: Instant) =
            Training(newId(), name, workout?.id, gymId, now, exercises = workout?.exercises.orEmpty().map(::of))

        private fun of(planned: PlannedExercise) = TrainedExercise(newId(), planned.exerciseId, planned.goal, planned.id)
    }
}
