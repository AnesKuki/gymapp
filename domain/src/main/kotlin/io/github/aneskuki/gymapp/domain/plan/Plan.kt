package io.github.aneskuki.gymapp.domain.plan

import java.time.DayOfWeek
import java.util.UUID
import kotlin.math.ceil

/** Wie viele Sätze mit wie vielen Wiederholungen, und wie lange dazwischen Pause ist. */
data class SetGoal(val sets: Int = 3, val minReps: Int = 8, val maxReps: Int = 12, val restSeconds: Int = 90) {
    val seconds get() = sets * (maxReps * SECONDS_PER_REP + restSeconds)

    /** Für Ziele, die von außen kommen: Ließe sich das auch in der App einstellen? */
    val isPossible get() = sets in Sets && minReps in Reps && maxReps in minReps..Reps.last && restSeconds in Rest

    fun withSets(value: Int) = copy(sets = value.coerceIn(Sets))

    /** Die beiden Grenzen schieben sich gegenseitig weiter, statt sich zu überholen. */
    fun withMinReps(value: Int) = value.coerceIn(Reps).let { copy(minReps = it, maxReps = maxOf(it, maxReps)) }

    fun withMaxReps(value: Int) = value.coerceIn(Reps).let { copy(minReps = minOf(it, minReps), maxReps = it) }

    fun withRest(seconds: Int) = copy(restSeconds = seconds.coerceIn(Rest))

    companion object {
        /** Schrittweite beim Einstellen der Pause. */
        const val REST_STEP = 15
        private const val SECONDS_PER_REP = 4
        private val Sets = 1..10
        private val Reps = 1..50
        private val Rest = 0..600
    }
}

/** Eine Übung in einem Workout. Die [id] gehört zu diesem Platz, dieselbe Übung kann mehrmals vorkommen. */
data class PlannedExercise(val id: String, val exerciseId: String, val goal: SetGoal = SetGoal())

/** Ein Trainingstag in einem Plan oder ein einzelnes Workout ohne Plan. */
data class Workout(
    val id: String,
    val name: String,
    /** `null`, wenn es an keinen Tag gebunden ist. */
    val weekday: DayOfWeek? = null,
    val exercises: List<PlannedExercise> = emptyList(),
) {
    /** Geschätzte Dauer, auf 5 Minuten aufgerundet. */
    val minutes get() = ceil(exercises.sumOf { it.goal.seconds } / 300.0).toInt() * 5
}

data class Plan(
    val id: String,
    val name: String,
    val isActive: Boolean = false,
    val days: List<Workout> = emptyList(),
    /** Ein Vorschlag, der noch nicht übernommen ist. */
    val isDraft: Boolean = false,
) {
    /** Ersetzt den Tag mit derselben ID oder fügt ihn an. Tage ohne Wochentag stehen hinten. */
    fun withDay(day: Workout): Plan {
        val changed = if (days.any { it.id == day.id }) days.map { if (it.id == day.id) day else it } else days + day
        return copy(days = changed.sortedBy { it.weekday?.value ?: 8 })
    }

    /** Ein Vorschlag für den nächsten Tag, erst mit Pausen dazwischen, dann die übrigen. */
    fun freeWeekday(): DayOfWeek? = SpreadOut.firstOrNull { free -> days.none { it.weekday == free } }

    /** Der Tag, der an [today] oder als Nächstes dran ist. */
    fun nextDay(today: DayOfWeek): Workout? =
        days.minByOrNull { day -> day.weekday?.let { (it.value - today.value + 7) % 7 } ?: 7 }

    /** Eine unabhängige Kopie mit lauter neuen IDs. */
    fun duplicate(name: String) = Plan(
        id = newId(),
        name = name,
        days = days.map { day -> day.copy(id = newId(), exercises = day.exercises.map { it.copy(id = newId()) }) },
    )

    private companion object {
        val SpreadOut = listOf(
            DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY, DayOfWeek.TUESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY,
        )
    }
}

fun newId(): String = UUID.randomUUID().toString()
