package io.github.aneskuki.gymapp.reports

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.domain.report.Measure
import io.github.aneskuki.gymapp.domain.report.Span
import io.github.aneskuki.gymapp.domain.report.Tip
import io.github.aneskuki.gymapp.domain.report.Topic
import io.github.aneskuki.gymapp.health.number
import io.github.aneskuki.gymapp.health.text
import io.github.aneskuki.gymapp.onboarding.hoursText
import io.github.aneskuki.gymapp.onboarding.kilogramsText
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.training.nameOf
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

@get:StringRes
internal val Span.label
    get() = when (this) {
        Span.WEEK -> R.string.span_week
        Span.MONTH -> R.string.span_month
        Span.QUARTER -> R.string.span_quarter
    }

@get:StringRes
internal val Span.comparedWith
    get() = when (this) {
        Span.WEEK -> R.string.compared_week
        Span.MONTH -> R.string.compared_month
        Span.QUARTER -> R.string.compared_quarter
    }

@get:StringRes
internal val Measure.label
    get() = when (this) {
        Measure.SLEEP -> R.string.health_sleep
        Measure.PROTEIN -> R.string.protein
        Measure.KCAL -> R.string.calories
        Measure.WEIGHT -> R.string.weight
        Measure.STEPS -> R.string.health_steps
    }

/** Schlaf steht im Graphen in Stunden, sonst stehen krumme Minuten an den Linien. */
internal val Measure.scale get() = if (this == Measure.SLEEP) 60.0 else 1.0

/** In solchen Schritten zählt der Wert im Graphen hoch. */
internal val Measure.step
    get() = when (this) {
        Measure.SLEEP -> 1 / 60.0
        Measure.WEIGHT -> .1
        Measure.STEPS -> 10.0
        Measure.PROTEIN, Measure.KCAL -> 1.0
    }

@Composable
internal fun Measure.unit(): String = when (this) {
    Measure.SLEEP, Measure.STEPS -> ""
    Measure.PROTEIN -> stringResource(R.string.unit_g)
    Measure.KCAL -> stringResource(R.string.unit_kcal)
    Measure.WEIGHT -> stringResource(R.string.unit_kg)
}

@Composable
internal fun Measure.number(value: Double): String = when (this) {
    Measure.SLEEP -> hoursText(value.roundToInt())
    Measure.WEIGHT -> HealthKind.WEIGHT.number(value)
    Measure.PROTEIN, Measure.KCAL, Measure.STEPS -> numberText(value.roundToInt())
}

@Composable
internal fun Measure.text(value: Double): String = "${number(value)} ${unit()}".trim()

/** Die Beschriftung einer Linie im Graphen. */
@Composable
internal fun Measure.axis(value: Double): String = if (this == Measure.SLEEP) "${numberText(value)} ${stringResource(R.string.unit_hours)}" else text(value)

@get:StringRes
internal val Topic.label
    get() = when (this) {
        Topic.TRAININGS -> R.string.tab_training
        Topic.PROTEIN -> R.string.protein
        Topic.SLEEP -> R.string.health_sleep
        Topic.WEIGHT -> R.string.weight
        Topic.PROGRESS -> R.string.gap_progress
    }

@get:StringRes
internal val Topic.unit
    get() = when (this) {
        Topic.TRAININGS -> R.string.gap_days
        Topic.PROTEIN -> R.string.gap_food
        Topic.SLEEP -> R.string.gap_nights
        Topic.WEIGHT -> R.string.gap_weights
        Topic.PROGRESS -> R.string.gap_same_exercise
    }

/** Ein Tipp in Worten, zuerst die Zahl. */
internal class TipWords(val number: String, val title: String, val text: String)

@Composable
internal fun Tip.words(catalog: ExerciseCatalog): TipWords = when (this) {
    is Tip.TrainMore -> TipWords(
        stringResource(R.string.amount_of_goal, numberText(done), numberText(planned)),
        stringResource(R.string.tip_train),
        pluralStringResource(R.plurals.tip_train_text, planned, planned),
    )

    is Tip.MoreProtein -> TipWords(
        "−" + stringResource(R.string.grams, numberText(goalGrams - grams)),
        stringResource(R.string.tip_protein),
        stringResource(R.string.tip_average, stringResource(R.string.grams, numberText(grams)), stringResource(R.string.grams, numberText(goalGrams))) + " " +
            pluralStringResource(R.plurals.tip_food_days, days, days),
    )

    is Tip.MoreSleep -> {
        val missing = goalMinutes - minutes
        TipWords(
            // Ist der Schnitt in Ordnung, liegt es an den kurzen Nächten.
            if (missing > 30) "−" + if (missing < 60) stringResource(R.string.minutes, missing) else hoursText(missing) else pluralStringResource(R.plurals.nights, shortNights, shortNights),
            stringResource(R.string.tip_sleep),
            stringResource(R.string.tip_average, hoursText(minutes), hoursText(goalMinutes)) + " " +
                if (shortNights == 0) pluralStringResource(R.plurals.tip_nights, nights, nights) else pluralStringResource(R.plurals.tip_nights_short, nights, nights, shortNights),
        )
    }

    is Tip.ChangeKcal -> TipWords(
        (if (kcal > 0) "+" else "−") + stringResource(R.string.kilocalories, numberText(kcal.absoluteValue)),
        stringResource(if (kcal > 0) R.string.tip_eat_more else R.string.tip_eat_less),
        stringResource(R.string.tip_weight_trend, HealthKind.WEIGHT.text(fromKg), HealthKind.WEIGHT.text(toKg)) + " " + stringResource(
            when {
                state == Tip.ChangeKcal.State.TAKEN -> R.string.tip_kcal_taken
                kcal > 0 -> R.string.tip_eat_more_text
                else -> R.string.tip_eat_less_text
            },
        ),
    )

    is Tip.MoreWeight -> {
        val first = steps.first()
        val name = catalog.nameOf(first.exerciseId)
        val reason = pluralStringResource(R.plurals.tip_good_trainings, first.trainings, first.trainings)
        val target = if (first.fromKg == 0.0) stringResource(R.string.tip_extra_weight, name, kilogramsText(first.toKg)) else stringResource(R.string.tip_more_weight, name, kilogramsText(first.toKg), kilogramsText(first.fromKg))
        val others = steps.drop(1).map { catalog.nameOf(it.exerciseId) }
        TipWords(
            "+" + stringResource(R.string.kilograms, kilogramsText(first.toKg - first.fromKg)),
            stringResource(R.string.tip_weight),
            if (others.isEmpty()) "$target $reason" else "$target $reason " + stringResource(R.string.tip_also_ready, others.joinToString()),
        )
    }

    is Tip.Plateau -> TipWords(
        pluralStringResource(R.plurals.weeks, weeks, weeks),
        stringResource(R.string.plateau),
        "${catalog.nameOf(exerciseId)}: ${pluralStringResource(R.plurals.advice_plateau, weeks, weeks)}",
    )
}
