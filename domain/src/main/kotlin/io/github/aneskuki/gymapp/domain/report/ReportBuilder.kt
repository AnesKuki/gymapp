package io.github.aneskuki.gymapp.domain.report

import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.gym.WeightSteps
import io.github.aneskuki.gymapp.domain.health.DayValue
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.progress.Session
import java.time.LocalDate
import java.time.ZoneId

/** Was an einem Tag gegessen wurde. Tage ohne Eintrag gibt es nicht. */
data class FoodDay(val day: LocalDate, val kcal: Double, val protein: Double)

/** Eine Übung mit einem ihrer Verläufe, das neueste Training am Ende. [steps] sind die Gewichte, die es am Gerät gibt. */
class Lift(val exercise: Exercise, val sessions: List<Session>, val steps: WeightSteps)

/** Alles, woraus Berichte entstehen. Listen mit Tagen beginnen mit dem ältesten. */
class ReportData(
    val profile: Profile,
    /** Ein Tag je fertigem Training. */
    val trainings: List<LocalDate>,
    val food: List<FoodDay>,
    /** In Minuten. */
    val sleep: List<DayValue>,
    val weight: List<DayValue>,
    val steps: List<DayValue>,
    val lifts: List<Lift>,
    val zone: ZoneId,
)

enum class Measure { SLEEP, PROTEIN, KCAL, WEIGHT, STEPS }

/** Ein Schnitt je Tag und der aus dem Zeitraum davor. Fehlen dort Werte, ist [before] `null`. */
data class Comparison(val measure: Measure, val now: Double, val before: Double?)

class Report(
    val period: ReportPeriod,
    /** Der Zeitraum ist noch nicht vorbei. */
    val isRunning: Boolean,
    val trainings: Int,
    val trainingsBefore: Int,
    /** Nur was es in diesem Zeitraum gibt. */
    val comparisons: List<Comparison>,
    /** Dieselben Werte Tag für Tag. */
    val days: Map<Measure, List<DayValue>>,
    /** Höchstens drei, der wichtigste zuerst. */
    val tips: List<Tip>,
    /** Wofür die Daten noch nicht reichen. */
    val gaps: List<Gap>,
)

/** Mit dem ersten eigenen Eintrag beginnen die Berichte. Den letzten abgeschlossenen gibt es immer. */
fun ReportData.oldest(span: Span, today: LocalDate): ReportPeriod {
    val start = listOfNotNull(trainings.firstOrNull(), food.firstOrNull()?.day).minOrNull() ?: today
    return listOf(span.of(start), span.of(today).previous()).minBy { it.first }
}

// shortcut: auch ältere Berichte rechnen mit den Zielen von heute. Ziele mitspeichern, sobald das jemanden stört.
fun ReportData.report(period: ReportPeriod, today: LocalDate): Report {
    val days = daysIn(period, today)
    val before = daysIn(period.previous(), today)
    val outcomes = outcomes(period, today)
    return Report(
        period = period,
        isRunning = period.last >= today,
        trainings = trainings.count { it in period.first..period.last },
        trainingsBefore = period.previous().let { last -> trainings.count { it in last.first..last.last } },
        comparisons = Measure.entries.mapNotNull { measure -> days[measure]?.let { Comparison(measure, it.average(), before[measure]?.average()) } },
        days = days,
        tips = outcomes.filterIsInstance<Tip>().take(3),
        gaps = outcomes.filterIsInstance<Gap>(),
    )
}

/** Ohne Werte fehlt der Eintrag. Essen und Schritte von heute zählen noch nicht, denn der Tag ist nicht vorbei. */
internal fun ReportData.daysIn(period: ReportPeriod, today: LocalDate): Map<Measure, List<DayValue>> {
    fun List<DayValue>.shown(isWholeDay: Boolean) = filter { it.day in period.first..period.last && (!isWholeDay || it.day < today) }
    return mapOf(
        Measure.SLEEP to sleep.shown(isWholeDay = false),
        Measure.PROTEIN to food.map { DayValue(it.day, it.protein) }.shown(isWholeDay = true),
        Measure.KCAL to food.map { DayValue(it.day, it.kcal) }.shown(isWholeDay = true),
        Measure.WEIGHT to weight.shown(isWholeDay = false),
        Measure.STEPS to steps.shown(isWholeDay = true),
    ).filterValues { it.isNotEmpty() }
}

internal fun List<DayValue>.average() = map { it.value }.average()
