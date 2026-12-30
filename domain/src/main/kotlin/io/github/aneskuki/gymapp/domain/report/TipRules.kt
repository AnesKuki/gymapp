package io.github.aneskuki.gymapp.domain.report

import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.health.DayValue
import io.github.aneskuki.gymapp.domain.profile.Goal
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.progress.Advice
import io.github.aneskuki.gymapp.domain.progress.Session
import io.github.aneskuki.gymapp.domain.progress.adviceFor
import io.github.aneskuki.gymapp.domain.progress.plateauWeeks
import io.github.aneskuki.gymapp.domain.targets.dailyTargets
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** Was eine Regel ergibt: ein Tipp oder der Hinweis, dass noch Daten fehlen. */
sealed interface Outcome

/** Jeder Tipp nennt die Zahlen, auf denen er beruht. Die Regeln stehen in SPEC A7. */
sealed interface Tip : Outcome {
    data class TrainMore(val done: Int, val planned: Int) : Tip

    data class MoreProtein(val grams: Int, val goalGrams: Int, val days: Int) : Tip

    /** [shortNights] waren kürzer als sechs Stunden. */
    data class MoreSleep(val minutes: Int, val goalMinutes: Int, val shortNights: Int, val nights: Int) : Tip

    /** So viel mehr oder, mit Minus, weniger am Tag. Die Gewichte sind die Schnitte der letzten beiden Wochen. */
    data class ChangeKcal(val kcal: Int, val fromKg: Double, val toKg: Double, val state: State) : Tip {
        /** Übernehmen lässt sich nur ein frischer Vorschlag, und nur einmal. */
        enum class State { OPEN, TAKEN, OLD }
    }

    /** Diese Übungen sind bereit für mehr, die sicherste zuerst. */
    data class MoreWeight(val steps: List<Step>) : Tip {
        data class Step(val exerciseId: String, val fromKg: Double, val toKg: Double, val trainings: Int)
    }

    data class Plateau(val exerciseId: String, val weeks: Int) : Tip
}

enum class Topic { TRAININGS, PROTEIN, SLEEP, WEIGHT, PROGRESS }

/** Es sind erst [have] von [need] Tagen, Nächten oder Trainings da. */
data class Gap(val topic: Topic, val have: Int, val need: Int) : Outcome

/** Alle Regeln, die wichtigste zuerst. Wer nicht trainiert, isst und schläft, dem hilft auch mehr Gewicht nicht. */
internal fun ReportData.outcomes(period: ReportPeriod, today: LocalDate): List<Outcome> {
    val days = daysIn(period, today)
    val end = minOf(period.last, today)
    return listOfNotNull(
        trainMore(period, today),
        moreProtein(days[Measure.PROTEIN].orEmpty(), dailyTargets(profile, today.year).proteinGrams),
        moreSleep(days[Measure.SLEEP].orEmpty(), profile.sleepGoalMinutes),
        changeKcal(end, today),
    ) + progress(period.first, end)
}

/** Zählt erst ab dem ersten Training, sonst wäre schon die erste angebrochene Woche zu wenig. */
private fun ReportData.trainMore(period: ReportPeriod, today: LocalDate): Outcome? {
    val since = maxOf(period.first, trainings.firstOrNull() ?: return null)
    if (period.last >= today || since > period.last) return null
    val days = ChronoUnit.DAYS.between(since, period.last).toInt() + 1
    if (days < 7) return Gap(Topic.TRAININGS, days, 7)
    val done = trainings.count { it in since..period.last }
    val planned = (checkNotNull(profile.trainingDays) * days / 7.0).roundToInt()
    return if (done < planned) Tip.TrainMore(done, planned) else null
}

private fun moreProtein(days: List<DayValue>, goalGrams: Int): Outcome? = when {
    days.size < ENOUGH_DAYS -> Gap(Topic.PROTEIN, days.size, ENOUGH_DAYS)
    days.average() < .9 * goalGrams -> Tip.MoreProtein(days.average().roundToInt(), goalGrams, days.size)
    else -> null
}

private fun moreSleep(nights: List<DayValue>, goalMinutes: Int): Outcome? {
    if (nights.size < ENOUGH_DAYS) return Gap(Topic.SLEEP, nights.size, ENOUGH_DAYS)
    val short = nights.count { it.value < 6 * 60 }
    // Drei in der Woche, über längere Zeit entsprechend mehr.
    val isOftenShort = short >= 3 && short * 7 >= nights.size * 3
    return if (nights.average() < goalMinutes - 30 || isOftenShort) Tip.MoreSleep(nights.average().roundToInt(), goalMinutes, short, nights.size) else null
}

/** Vergleicht die Schnitte der letzten beiden Wochen. Woher die Grenzen kommen, steht in `docs/adr/0003-zielwerte.md`. */
private fun ReportData.changeKcal(end: LocalDate, today: LocalDate): Outcome? {
    val middle = end.minusDays(7)
    val start = end.minusDays(13)
    val earlier = weight.filter { it.day in start..middle }
    val later = weight.filter { it.day > middle && it.day <= end }
    if (earlier.size < 2 || later.size < 2) return Gap(Topic.WEIGHT, minOf(earlier.size, 2) + minOf(later.size, 2), 4)

    // Nach einer Anpassung braucht es erst wieder zwei volle Wochen.
    val changedOn = profile.kcalCorrectedOn
    if (changedOn != null && changedOn > start && changedOn < end) return null

    val from = earlier.average()
    val to = later.average()
    val percent = (to - from) / from * 100
    val missingKg = (percent.coerceIn(profile.pace(to)) - percent) / 100 * from
    val targets = dailyTargets(profile, today.year)
    // Unter 18 gibt es keinen Vorschlag für weniger, und nie geht es unter den Grundumsatz.
    val lowest = if (profile.isAdult(today.year)) targets.restingKcal - targets.kcal else 0
    val kcal = ((missingKg * KCAL_PER_KG / 7 / 50).roundToInt() * 50).coerceIn(-MOST_KCAL, MOST_KCAL).coerceAtLeast(lowest)
    if (kcal in -49..49) return null
    val state = when {
        end <= today.minusDays(14) -> Tip.ChangeKcal.State.OLD
        changedOn != null && changedOn >= end -> Tip.ChangeKcal.State.TAKEN
        else -> Tip.ChangeKcal.State.OPEN
    }
    return Tip.ChangeKcal(kcal, from, to, state)
}

/** Um wie viel Prozent sich das Gewicht in einer Woche ändern soll. Ist das Zielgewicht erreicht, soll es halten. */
private fun Profile.pace(kg: Double): ClosedRange<Double> {
    val target = checkNotNull(targetWeightKg)
    return when (goal) {
        Goal.LOSE_WEIGHT if kg > target -> -1.0..-.25
        Goal.BUILD_MUSCLE if kg < target -> .1..0.5
        Goal.STRENGTH -> -.25..0.5
        else -> -.5..0.5
    }
}

/** Die Regeln aus SPEC A13 für alles, was in diesem Zeitraum trainiert wurde. */
private fun ReportData.progress(first: LocalDate, end: LocalDate): List<Outcome> {
    fun Session.day() = startedAt.atZone(zone).toLocalDate()
    val trained = lifts.filter { it.exercise.movement != Movement.CARDIO && it.exercise.movement != Movement.STRETCH }
        .map { Lift(it.exercise, it.sessions.filter { session -> session.day() <= end }, it.steps) }
        .filter { lift -> lift.sessions.lastOrNull()?.let { it.day() >= first } == true }
        .sortedByDescending { it.sessions.last().startedAt }
    val most = trained.maxOfOrNull { it.sessions.size } ?: return emptyList()
    if (most < 2) return listOf(Gap(Topic.PROGRESS, most, 2))

    val now = end.plusDays(1).atStartOfDay(zone).toInstant()
    val advice = trained.map { it to adviceFor(it.exercise, it.sessions.last().goal, it.sessions, emptyList(), it.steps, profile.complaints, now) }
    val ready = advice.mapNotNull { (lift, advice) -> (advice as? Advice.Increase)?.let { Tip.MoreWeight.Step(lift.exercise.id, it.fromKg, it.target.kg, it.trainings) } }
    val stuck = advice.filter { it.second == null }.mapNotNull { (lift) -> lift.sessions.plateauWeeks()?.let { Tip.Plateau(lift.exercise.id, it) } }
    return listOfNotNull(
        ready.sortedByDescending { it.trainings }.distinctBy { it.exerciseId }.ifEmpty { null }?.let(Tip::MoreWeight),
        stuck.maxByOrNull { it.weeks },
    )
}

/** So viele Tage oder Nächte braucht ein Schnitt mindestens. */
private const val ENOUGH_DAYS = 4

/** So viel Energie steckt ungefähr in einem Kilo Körpergewicht. */
private const val KCAL_PER_KG = 7700

/** Größer wird ein einzelner Schritt nicht. */
private const val MOST_KCAL = 300
