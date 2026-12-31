package io.github.aneskuki.gymapp.reports

import android.icu.text.DateIntervalFormat
import android.icu.util.DateInterval
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.health.byWeek
import io.github.aneskuki.gymapp.domain.report.Gap
import io.github.aneskuki.gymapp.domain.report.Measure
import io.github.aneskuki.gymapp.domain.report.Report
import io.github.aneskuki.gymapp.domain.report.ReportData
import io.github.aneskuki.gymapp.domain.report.ReportPeriod
import io.github.aneskuki.gymapp.domain.report.Span
import io.github.aneskuki.gymapp.domain.report.Tip
import io.github.aneskuki.gymapp.domain.report.Topic
import io.github.aneskuki.gymapp.domain.report.of
import io.github.aneskuki.gymapp.domain.report.oldest
import io.github.aneskuki.gymapp.domain.report.report
import io.github.aneskuki.gymapp.domain.targets.dailyTargets
import io.github.aneskuki.gymapp.exercises.body
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.progress.ValueOverChart
import io.github.aneskuki.gymapp.ui.Ground
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.OneOf
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.Panel
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.SubPage
import io.github.aneskuki.gymapp.ui.Turn
import io.github.aneskuki.gymapp.ui.charts.BarChart
import io.github.aneskuki.gymapp.ui.charts.ChartPoint
import io.github.aneskuki.gymapp.ui.charts.LineChart
import io.github.aneskuki.gymapp.ui.crossfade
import io.github.aneskuki.gymapp.ui.day
import io.github.aneskuki.gymapp.ui.dayText
import io.github.aneskuki.gymapp.ui.fullWidth
import io.github.aneskuki.gymapp.ui.glow
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Body
import io.github.aneskuki.gymapp.ui.theme.Pillar
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.IsoFields

/** Alle Berichte auf einer Seite. Zuerst steht der letzte abgeschlossene da, mit den Pfeilen geht es zu den anderen. */
@Composable
fun ReportScreen(
    data: ReportData,
    catalog: ExerciseCatalog,
    onTakeKcal: (Int) -> Unit,
    /** Was hinter einem Tipp steckt, `null` ohne eigene Seite. */
    open: (Tip) -> (() -> Unit)?,
    onFill: (Topic) -> Unit,
    /** Fragt die KI nach Änderungen, `null`, wenn es das hier nicht gibt. */
    onSuggest: (() -> Unit)?,
    onBack: () -> Unit,
) {
    val today = LocalDate.now()
    var span by rememberSaveable { mutableStateOf(Span.WEEK) }
    var chosen by rememberSaveable(span) { mutableStateOf<LocalDate?>(null) }
    var measure by rememberSaveable { mutableStateOf<Measure?>(null) }
    val period = chosen?.let { ReportPeriod(span, it) } ?: remember(span, today) {
        // Ganz am Anfang ist davor noch nichts, dann ist der laufende spannender.
        val last = span.of(today).previous()
        val report = data.report(last, today)
        if (report.trainings == 0 && report.comparisons.isEmpty()) last.next() else last
    }

    AnimatedContent(period, transitionSpec = { crossfade() }) { shown ->
        val report = remember(shown, data) { data.report(shown, today) }
        val body = remember(shown, data) { data.trainedMuscles(shown) }
        SubPage(shown.title(), onBack, Pillar(body, pluralStringResource(R.plurals.tips, report.tips.size, report.tips.size))) {
            Column(Modifier.padding(top = 16.dp)) { OneOf(Span.entries, span, { stringResource(it.label) }) { span = it } }
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(shown.dates(), color = LocalContentColor.current, style = AppTheme.current.type.section)
                    if (report.isRunning) SmallText(stringResource(R.string.report_running))
                }
                Turn(R.drawable.ic_back, stringResource(R.string.report_before), isPossible = shown.first > data.oldest(span, today).first) { chosen = shown.previous().first }
                Turn(R.drawable.ic_forward, stringResource(R.string.report_after), isPossible = !report.isRunning) { chosen = shown.next().first }
            }
            Tips(report, catalog, onTakeKcal, open, onFill)
            if (onSuggest != null) SecondButton(stringResource(R.string.suggest_ai), onSuggest, Modifier.padding(top = 12.dp))
            Comparisons(report)
            Charts(report, data, measure) { measure = it }
            SmallText(stringResource(R.string.targets_disclaimer), Modifier.padding(top = 24.dp))
        }
    }
}

/** Was in dieser Zeit trainiert wurde, glüht. */
private fun ReportData.trainedMuscles(period: ReportPeriod): Body {
    val bodies = lifts.filter { lift -> lift.sessions.any { it.startedAt.day() in period.first..period.last } }.map { it.exercise.body() }
    val hot = bodies.flatMapTo(mutableSetOf()) { it.hot }
    return Body(hot, bodies.flatMapTo(mutableSetOf()) { it.warm } - hot)
}

@Composable
private fun Tips(report: Report, catalog: ExerciseCatalog, onTakeKcal: (Int) -> Unit, open: (Tip) -> (() -> Unit)?, onFill: (Topic) -> Unit) {
    report.tips.forEachIndexed { place, tip ->
        val words = tip.words(catalog)
        ReportCard(words.number, words.title, words.text, if (place == 0) Ground.GLOW else Ground.PANEL, Modifier.riseIn(place), open(tip)) {
            if (tip is Tip.ChangeKcal && tip.state == Tip.ChangeKcal.State.OPEN) {
                val haptics = LocalHapticFeedback.current
                SecondButton(stringResource(R.string.take_over), {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onTakeKcal(tip.kcal)
                }, Modifier.padding(top = 12.dp))
            }
        }
    }
    if (report.gaps.isEmpty()) {
        if (report.tips.isEmpty()) ReportCard(null, stringResource(R.string.report_fine), stringResource(R.string.report_fine_note), Ground.GLOW, Modifier.riseIn(0), onClick = null)
        return
    }
    val title = stringResource(if (report.tips.isEmpty()) R.string.report_too_little else R.string.report_more_tips)
    ReportCard(null, title, null, Ground.STONE, Modifier.riseIn(report.tips.size), onClick = null) {
        report.gaps.forEach { GapRow(it) { onFill(it.topic) } }
    }
}

/** Eine Fläche über die ganze Breite, oben riesig die Zahl, auf der alles beruht. */
@Composable
private fun ReportCard(number: String?, title: String, text: String?, ground: Ground, modifier: Modifier, onClick: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit = {}) {
    val theme = AppTheme.current
    val colors = theme.colors
    val background = when (ground) {
        Ground.GLOW -> glow()
        Ground.STONE -> SolidColor(colors.stone)
        Ground.PANEL -> SolidColor(colors.panel)
    }
    CompositionLocalProvider(LocalContentColor provides if (ground == Ground.PANEL) colors.onPanel else colors.onBackground) {
        Column(modifier.fullWidth().fillMaxWidth().background(background)) {
            Column(Modifier.fillMaxWidth().then(if (onClick == null) Modifier.semantics(mergeDescendants = true) {} else Modifier.clickable(role = Role.Button, onClick = onClick)).padding(horizontal = PageMargin).padding(top = 14.dp, bottom = 16.dp)) {
                if (number != null) {
                    BasicText(
                        text = number,
                        style = theme.type.title.copy(color = LocalContentColor.current, fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 60.sp),
                        modifier = Modifier.fillMaxWidth().height(72.dp),
                    )
                }
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f), LocalContentColor.current, style = theme.type.large)
                    if (onClick != null) Icon(painterResource(R.drawable.ic_forward), contentDescription = null, tint = if (ground == Ground.PANEL) colors.accent else LocalContentColor.current)
                }
                if (text != null) Text(text, Modifier.padding(top = 6.dp), LocalContentColor.current, style = theme.type.body)
            }
            Column(Modifier.padding(horizontal = PageMargin).padding(bottom = 8.dp), content = content)
            HorizontalDivider(color = LocalContentColor.current.copy(alpha = .15f))
        }
    }
}

/** Was noch fehlt, und der Weg dorthin, wo man es nachträgt. */
@Composable
private fun GapRow(gap: Gap, onFill: () -> Unit) {
    val theme = AppTheme.current
    val canFill = gap.topic != Topic.TRAININGS && gap.topic != Topic.PROGRESS
    HorizontalDivider(color = LocalContentColor.current.copy(alpha = .25f))
    Row(
        Modifier.fillMaxWidth().then(if (canFill) Modifier.clickable(role = Role.Button, onClick = onFill) else Modifier.semantics(mergeDescendants = true) {}).heightIn(min = 56.dp).padding(vertical = 8.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(gap.topic.label), color = LocalContentColor.current, style = theme.type.section)
            SmallText(stringResource(gap.topic.unit, numberText(gap.have), numberText(gap.need)))
        }
        if (canFill) Icon(painterResource(R.drawable.ic_forward), contentDescription = null)
    }
}

@Composable
private fun Comparisons(report: Report) {
    GroupTitle(stringResource(report.period.span.comparedWith))
    ComparedRow(stringResource(R.string.report_trainings), numberText(report.trainings), numberText(report.trainingsBefore))
    report.comparisons.forEach { ComparedRow(stringResource(it.measure.label), it.measure.text(it.now), it.before?.let { before -> it.measure.text(before) }) }
}

@Composable
private fun ComparedRow(label: String, now: String, before: String?) {
    val theme = AppTheme.current
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.heightIn(min = 64.dp).padding(vertical = 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = theme.colors.onBackground, style = theme.type.section)
            SmallText(if (before == null) stringResource(R.string.report_before_none) else stringResource(R.string.report_before_value, before))
        }
        Text(now, color = theme.colors.onBackground, style = theme.type.large.copy(fontFeatureSettings = "tnum"))
    }
    HorizontalDivider(color = theme.colors.line)
}

/** Ein Wert Tag für Tag, im Quartal je Woche ein Schnitt. */
@Composable
private fun Charts(report: Report, data: ReportData, chosen: Measure?, onChoose: (Measure) -> Unit) {
    val measures = report.days.filterValues { it.size > 1 }.keys.toList()
    val measure = chosen?.takeIf { it in measures } ?: measures.firstOrNull() ?: return
    var selected by remember(measure) { mutableStateOf<Int?>(null) }
    val haptics = LocalHapticFeedback.current
    GroupTitle(stringResource(R.string.report_course))
    OneOf(measures, measure, { stringResource(it.label) }, onChoose)
    val isWeekly = report.period.span == Span.QUARTER
    val points = remember(report, measure) {
        val days = report.days.getValue(measure)
        (if (isWeekly) days.byWeek() else days).map { ChartPoint(it.day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant(), it.value / measure.scale) }
    }
    val targets = dailyTargets(data.profile, LocalDate.now().year)
    val goal = when (measure) {
        Measure.SLEEP -> data.profile.sleepGoalMinutes / measure.scale
        Measure.PROTEIN -> targets.proteinGrams.toDouble()
        Measure.KCAL -> targets.kcal.toDouble()
        Measure.WEIGHT, Measure.STEPS -> null
    }
    Panel(Modifier.padding(top = 16.dp)) {
        ValueOverChart(
            label = stringResource(measure.label),
            points = points,
            selected = selected,
            step = measure.step,
            unit = measure.unit(),
            number = { measure.number(it * measure.scale) },
            date = { if (isWeekly) stringResource(R.string.week_of, dayText(it)) else dayText(it) },
        ) { place, spoken ->
            val size = Modifier.fillMaxWidth().height(180.dp)
            val select = { it: Int ->
                if (it != selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                selected = it
            }
            if (measure == Measure.WEIGHT) {
                LineChart(points, place, { measure.axis(it) }, spoken, size, onSelect = select)
            } else {
                BarChart(points, place, { measure.axis(it) }, spoken, if (isWeekly) 7 else 1, size, goal, select)
            }
        }
    }
}

/** „Woche 52“, „Dezember“ oder „4. Quartal“. Das Jahr steht bei den Tagen darunter. */
@Composable
private fun ReportPeriod.title(): String = when (span) {
    Span.WEEK -> stringResource(R.string.report_week, first.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR))
    Span.MONTH -> first.month.getDisplayName(TextStyle.FULL_STANDALONE, LocalConfiguration.current.locales[0])
    Span.QUARTER -> stringResource(R.string.report_quarter, first.get(IsoFields.QUARTER_OF_YEAR))
}

/** Der erste und der letzte Tag, zum Beispiel „21.–27. Dezember 2026“. */
@Composable
private fun ReportPeriod.dates(): String {
    val locale = LocalConfiguration.current.locales[0]
    fun millis(day: LocalDate) = day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    return remember(this, locale) { DateIntervalFormat.getInstance("dMMMMy", locale).format(DateInterval(millis(first), millis(last))) }
}
