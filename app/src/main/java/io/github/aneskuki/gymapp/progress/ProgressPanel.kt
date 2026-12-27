package io.github.aneskuki.gymapp.progress

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.progress.Metric
import io.github.aneskuki.gymapp.domain.progress.Session
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.charts.ChartPoint
import io.github.aneskuki.gymapp.ui.charts.LineChart
import io.github.aneskuki.gymapp.ui.countUp
import io.github.aneskuki.gymapp.ui.day
import io.github.aneskuki.gymapp.ui.dayText
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import kotlin.math.roundToInt

@get:StringRes
val Metric.label
    get() = when (this) {
        Metric.ONE_REP_MAX -> R.string.one_rep_max
        Metric.WEIGHT -> R.string.weight
        Metric.VOLUME -> R.string.volume
        Metric.REPS -> R.string.reps
    }

@get:StringRes
private val Metric.unit get() = if (this == Metric.REPS) R.string.reps_short else R.string.unit_kg

/** Der Wert mit Einheit. */
@Composable
fun Metric.text(value: Double): String = "${numberText(value)} ${stringResource(unit)}"

/** Die Kurve einer Übung für die dunkle Tafel, darüber groß der Wert. Ohne [selected] ist es der neueste, und er zählt hoch. */
@Composable
fun ProgressPanel(sessions: List<Session>, metric: Metric, label: String, height: Dp, selected: Int? = null, onSelect: ((Int) -> Unit)? = null) {
    val theme = AppTheme.current
    val points = remember(sessions, metric) { sessions.mapNotNull { session -> metric.of(session)?.let { ChartPoint(session.startedAt, it) } } }
    if (points.isEmpty()) {
        Text(stringResource(R.string.period_empty), Modifier.padding(vertical = 24.dp), LocalContentColor.current, style = theme.type.body)
        return
    }
    val shown = points[(selected ?: points.lastIndex).coerceIn(points.indices)]
    // Halbe Kilo zählen mit.
    val counted = countUp((points.last().value * 2).roundToInt()) / 2.0
    val number = numberText(if (selected == null) counted else shown.value)
    val spoken = "$label, ${metric.text(shown.value)}, ${dayText(shown.at.day())}"
    Column(Modifier.clearAndSetSemantics { contentDescription = spoken }) {
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.spacedBy(8.dp)) {
            MarkedLabel(label, Modifier.weight(1f))
            Text(dayText(shown.at.day()), color = LocalContentColor.current, style = theme.type.label)
        }
        BasicText(
            text = buildAnnotatedString {
                append(number)
                withStyle(SpanStyle(fontSize = .3.em)) { append(" ${stringResource(metric.unit)}") }
            },
            style = theme.type.title.copy(color = LocalContentColor.current, fontFeatureSettings = "tnum", lineHeight = 1.1.em),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 32.sp, maxFontSize = 84.sp),
            modifier = Modifier.fillMaxWidth().height(96.dp),
        )
    }
    val first = points.first()
    val last = points.last()
    LineChart(
        points = points,
        selected = selected ?: points.lastIndex,
        label = { metric.text(it) },
        description = stringResource(R.string.chart_spoken, label, metric.text(first.value), dayText(first.at.day()), metric.text(last.value), dayText(last.at.day())),
        modifier = Modifier.fillMaxWidth().height(height),
        onSelect = onSelect,
    )
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp).clearAndSetSemantics { }, Arrangement.SpaceBetween) {
        listOf(first, last).distinct().forEach { Text(dayText(it.at.day()), color = LocalContentColor.current, style = theme.type.label) }
    }
}
