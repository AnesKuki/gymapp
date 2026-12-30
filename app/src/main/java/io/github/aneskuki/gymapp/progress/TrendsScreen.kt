package io.github.aneskuki.gymapp.progress

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.HealthValue
import io.github.aneskuki.gymapp.domain.health.DayValue
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.domain.health.byWeek
import io.github.aneskuki.gymapp.domain.health.sevenDayAverages
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.health.label
import io.github.aneskuki.gymapp.health.number
import io.github.aneskuki.gymapp.health.text
import io.github.aneskuki.gymapp.health.unit
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.LinkRow
import io.github.aneskuki.gymapp.ui.ListPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.OneOf
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.Panel
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.SubPage
import io.github.aneskuki.gymapp.ui.Value
import io.github.aneskuki.gymapp.ui.charts.BarChart
import io.github.aneskuki.gymapp.ui.charts.ChartPoint
import io.github.aneskuki.gymapp.ui.charts.LineChart
import io.github.aneskuki.gymapp.ui.dayText
import io.github.aneskuki.gymapp.ui.fullWidth
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/** Was einen eigenen Verlauf bekommt, in dieser Reihenfolge. */
val TrendKinds = listOf(HealthKind.WEIGHT, HealthKind.SLEEP, HealthKind.STEPS, HealthKind.BODY_FAT, HealthKind.PULSE, HealthKind.OXYGEN, HealthKind.VO2MAX)

private val HealthKind.photo
    get() = when (this) {
        HealthKind.WEIGHT, HealthKind.BODY_FAT -> Photo.TARGETS
        HealthKind.STEPS, HealthKind.VO2MAX -> Photo.START
        else -> Photo.DONE
    }

/** Alle Werte, die es gibt, mit ihrem letzten Monat. Wer etwas nicht misst, sieht es hier nicht. */
@Composable
fun TrendsScreen(values: Map<HealthKind, List<HealthValue>>, profile: Profile, onOpen: (HealthKind) -> Unit, onBack: () -> Unit) {
    SubPage(stringResource(R.string.body_and_sleep), onBack, Photo.TARGETS) {
        Panel {
            TrendKinds.filter { !values[it].isNullOrEmpty() }.forEachIndexed { place, kind ->
                Column(Modifier.riseIn(place)) {
                    Column(Modifier.fullWidth().clickable(role = Role.Button) { onOpen(kind) }.padding(horizontal = PageMargin)) {
                        TrendPanel(kind, rememberSpan(values.getValue(kind), Period.MONTH), profile, 96.dp, isSmall = true)
                    }
                    HorizontalDivider(color = LocalContentColor.current.copy(alpha = .15f))
                }
            }
        }
    }
}

/** Ein Wert über die Zeit. Das Gewicht lässt sich hier auch eintragen, [onEdit] bekommt den Tag oder `null` für einen neuen Eintrag. */
@Composable
fun TrendScreen(kind: HealthKind, values: List<HealthValue>, profile: Profile, onEdit: (LocalDate?) -> Unit, onOpenTargets: (() -> Unit)?, onBack: () -> Unit) {
    var period by rememberSaveable { mutableStateOf(Period.MONTH) }
    val span = rememberSpan(values, period)
    var selected by rememberSaveable(period) { mutableStateOf<Int?>(null) }
    val haptics = LocalHapticFeedback.current
    val isWeight = kind == HealthKind.WEIGHT
    ListPage(
        title = stringResource(kind.label),
        onBack = onBack,
        scene = kind.photo,
        buttons = { if (isWeight) MainButton(stringResource(R.string.weight_add)) { onEdit(null) } },
    ) { row ->
        item {
            Column(row) {
                if (span.days.isEmpty()) {
                    Note(stringResource(if (isWeight) R.string.weight_empty else R.string.trend_empty))
                    return@Column
                }
                Panel {
                    TrendPanel(kind, span, profile, 200.dp, selected = selected) {
                        if (it != selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        selected = it
                    }
                }
                Column(Modifier.padding(top = 16.dp)) { OneOf(Period.entries - Period.ALL, period, { stringResource(it.label) }) { period = it } }
                Row(Modifier.padding(top = 20.dp), Arrangement.spacedBy(16.dp)) {
                    val all = span.days.map { it.value }
                    if (isWeight) {
                        Value(stringResource(R.string.seven_day_average), kind.text(values.sevenDayAverage()), Modifier.weight(1f), isOneLine = true)
                        Value(stringResource(R.string.change), signedText(all.last() - all.first()), Modifier.weight(1f), isOneLine = true)
                        profile.targetWeightKg?.let { Value(stringResource(R.string.goal), kind.text(it), Modifier.weight(1f), isOneLine = true) }
                    } else {
                        Value(stringResource(R.string.average), kind.text(all.average()), Modifier.weight(1f), isOneLine = true)
                        Value(stringResource(R.string.lowest), kind.text(all.min()), Modifier.weight(1f), isOneLine = true)
                        Value(stringResource(R.string.highest), kind.text(all.max()), Modifier.weight(1f), isOneLine = true)
                    }
                }
                if (onOpenTargets != null) LinkRow(stringResource(R.string.targets_check), onOpenTargets, style = AppTheme.current.type.section)
                GroupTitle(stringResource(R.string.entries))
            }
        }
        items(span.entries, key = { it.day.toEpochDay() }) { entry -> EntryRow(kind, entry, row.animateItem(), onEdit) }
    }
}

/** Nur was von Hand kam, lässt sich ändern. */
@Composable
private fun EntryRow(kind: HealthKind, entry: HealthValue, modifier: Modifier, onEdit: (LocalDate?) -> Unit) {
    val theme = AppTheme.current
    val open = if (entry.isManual) Modifier.clickable(role = Role.Button) { onEdit(entry.day) } else Modifier.semantics(mergeDescendants = true) {}
    Column(modifier) {
        Row(open.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(relativeDayText(entry.day), color = theme.colors.onBackground, style = theme.type.section)
                SmallText(stringResource(if (entry.isManual) R.string.by_hand else R.string.samsung_health))
            }
            Text(kind.text(entry.value), color = theme.colors.onBackground, style = theme.type.section)
            if (entry.isManual) Icon(painterResource(R.drawable.ic_forward), contentDescription = null, tint = theme.colors.accent)
        }
        HorizontalDivider(color = theme.colors.line)
    }
}

/** „Heute“, „Gestern“ oder der Tag. */
@Composable
fun relativeDayText(day: LocalDate): String = when (day) {
    LocalDate.now() -> stringResource(R.string.tab_today)
    LocalDate.now().minusDays(1) -> stringResource(R.string.yesterday)
    else -> dayText(day)
}

@Composable
private fun signedText(change: Double): String {
    val rounded = Math.round(change * 10) / 10.0
    val sign = if (rounded > 0) "+" else if (rounded < 0) "−" else "±"
    return "$sign${HealthKind.WEIGHT.text(abs(rounded))}"
}

fun List<HealthValue>.sevenDayAverage(): Double = map { DayValue(it.day, it.value) }.takeLast(7).sevenDayAverages().last().value

/** Die Einträge eines Zeitraums. [days] sind die Punkte dazu, über längere Zeit einer je Woche. */
private class Span(val entries: List<HealthValue>, val days: List<DayValue>, val averages: List<DayValue>, val isWeekly: Boolean)

@Composable
private fun rememberSpan(values: List<HealthValue>, period: Period): Span = remember(values, period) {
    // Wer länger nichts gemessen hat, sieht den letzten Monat mit Werten.
    val since = period.days?.let { days -> values.lastOrNull()?.day?.minusDays(days - 1) }
    val shown = if (since == null) values else values.filter { it.day >= since }
    val days = shown.map { DayValue(it.day, it.value) }
    val all = values.map { DayValue(it.day, it.value) }
    val averages = all.sevenDayAverages().takeLast(days.size)
    val isWeekly = days.isNotEmpty() && days.last().day.toEpochDay() - days.first().day.toEpochDay() > 120
    if (isWeekly) Span(shown.asReversed(), days.byWeek(), averages.byWeek(), true) else Span(shown.asReversed(), days, averages, false)
}

/** Schritte und Schlaf stehen als Balken da, alles andere als Kurve. Beim Gewicht ist die Kurve der 7-Tage-Schnitt. */
@Composable
private fun TrendPanel(kind: HealthKind, span: Span, profile: Profile, height: Dp, isSmall: Boolean = false, selected: Int? = null, onSelect: ((Int) -> Unit)? = null) {
    val isSleep = kind == HealthKind.SLEEP
    // Schlaf in Stunden, sonst stehen krumme Minuten an den Linien.
    val scale = if (isSleep) 60.0 else 1.0
    val points = remember(span) { span.days.map { ChartPoint(it.day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant(), it.value / scale) } }
    val hours = stringResource(R.string.unit_hours)
    val axis: @Composable (Double) -> String = { if (isSleep) "${numberText(it)} $hours" else kind.text(it) }
    val step = when (kind) {
        HealthKind.SLEEP -> 1 / 60.0
        HealthKind.STEPS -> 10.0
        else -> .1
    }
    ValueOverChart(
        label = stringResource(kind.label),
        points = points,
        selected = selected,
        step = step,
        unit = kind.unit(),
        number = { kind.number(it * scale) },
        numberHeight = if (isSmall) 60.dp else 96.dp,
        date = { if (span.isWeekly) stringResource(R.string.week_of, dayText(it)) else dayText(it) },
    ) { place, spoken ->
        val size = Modifier.fillMaxWidth().height(height)
        if (isSleep || kind == HealthKind.STEPS) {
            BarChart(points, place, axis, spoken, if (span.isWeekly) 7 else 1, size, goal = if (isSleep) profile.sleepGoalMinutes / 60.0 else null, onSelect = onSelect)
        } else {
            LineChart(points, place, axis, spoken, size, trend = if (kind == HealthKind.WEIGHT) span.averages.map { it.value } else null, onSelect = onSelect)
        }
    }
}
