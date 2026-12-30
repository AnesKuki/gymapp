package io.github.aneskuki.gymapp.domain.health

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Was die App aus Samsung Health liest. */
enum class HealthKind {
    STEPS,

    /** In Minuten. Eine Nacht zählt zu dem Tag, an dem man aufwacht. */
    SLEEP,
    WEIGHT,
    BODY_FAT,

    /** Schnitt des Tages. */
    PULSE,

    /** Blutsauerstoff in Prozent, Schnitt des Tages. */
    OXYGEN,
    VO2MAX,

    /** Gemessener Grundumsatz in kcal am Tag. */
    RESTING_KCAL,

    /** Workouts der Uhr. Sie haben keinen Tageswert und stehen für sich. */
    WORKOUT,
}

/** Der Wert eines Tages. */
data class DayValue(val day: LocalDate, val value: Double)

/** Zu jedem Tag der Schnitt aus ihm und den sechs Tagen davor. Tage ohne Wert zählen nicht mit. Der neueste Tag steht am Ende. */
fun List<DayValue>.sevenDayAverages(): List<DayValue> = mapIndexed { place, (day) ->
    DayValue(day, subList(maxOf(0, place - 6), place + 1).filter { it.day > day.minusDays(7) }.map { it.value }.average())
}

/** Ein Schnitt je Woche, mit dem Montag als Tag. */
fun List<DayValue>.byWeek(): List<DayValue> =
    groupBy { it.day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }.map { (monday, days) -> DayValue(monday, days.map { it.value }.average()) }

/** Wie viele Minuten die Zeiträume zusammen dauern. Was sich überschneidet, zählt einmal. */
fun minutesTogether(spans: List<Pair<Instant, Instant>>): Long {
    var seconds = 0L
    var end = Instant.MIN
    spans.sortedBy { it.first }.forEach { (from, to) ->
        val start = maxOf(from, end)
        if (to > start) {
            seconds += to.epochSecond - start.epochSecond
            end = to
        }
    }
    return seconds / 60
}
