package io.github.aneskuki.gymapp.progress

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.text.style.TextAlign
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
import java.time.LocalDate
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

/** So weit geht die Kurve zurück, `null` ist alles. */
enum class Period(@param:StringRes val label: Int, val days: Long?) {
    MONTH(R.string.period_month, 30),
    THREE_MONTHS(R.string.period_months, 91),
    YEAR(R.string.period_year, 365),
    ALL(R.string.period_all, null),
}

/** Die Kurve einer Übung für die dunkle Tafel, darüber groß der Wert. Ohne [selected] ist es der neueste, und er zählt hoch. */
@Composable
fun ProgressPanel(sessions: List<Session>, metric: Metric, label: String, height: Dp, selected: Int? = null, onSelect: ((Int) -> Unit)? = null) {
    val points = remember(sessions, metric) { sessions.mapNotNull { session -> metric.of(session)?.let { ChartPoint(session.startedAt, it) } } }
    if (points.isEmpty()) {
        Text(stringResource(R.string.period_empty), Modifier.padding(vertical = 24.dp), LocalContentColor.current, style = AppTheme.current.type.body)
        return
    }
    // Halbe Kilo zählen mit.
    ValueOverChart(label, points, selected, step = .5, unit = stringResource(metric.unit), number = { numberText(it) }) { place, spoken ->
        LineChart(points, place, { metric.text(it) }, spoken, Modifier.fillMaxWidth().height(height), onSelect = onSelect)
    }
}

/**
 * Groß der Wert, darunter das [chart] über die Zeit und dessen erster und letzter Tag. Ohne [selected] ist es der neueste
 * Wert, und er zählt in Schritten von [step] hoch.
 */
@Composable
fun ValueOverChart(
    label: String,
    points: List<ChartPoint>,
    selected: Int?,
    step: Double,
    unit: String,
    number: @Composable (Double) -> String,
    numberHeight: Dp = 96.dp,
    date: @Composable (LocalDate) -> String = { dayText(it) },
    chart: @Composable (selected: Int, description: String) -> Unit,
) {
    val theme = AppTheme.current
    val place = (selected ?: points.lastIndex).coerceIn(points.indices)
    val shown = points[place]
    val counted = countUp((points.last().value / step).roundToInt()) * step
    val large = number(if (selected == null) counted else shown.value)

    @Composable
    fun text(value: Double) = "${number(value)} $unit".trim()

    val spoken = "$label, ${text(shown.value)}, ${date(shown.at.day())}"
    Column(Modifier.clearAndSetSemantics { contentDescription = spoken }) {
        // Bei großer Schrift rutscht der Tag in die nächste Zeile.
        FlowRow(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.SpaceBetween) {
            MarkedLabel(label, Modifier.padding(end = 8.dp))
            Text(date(shown.at.day()), color = LocalContentColor.current, style = theme.type.label)
        }
        BasicText(
            text = buildAnnotatedString {
                append(large)
                if (unit.isNotEmpty()) withStyle(SpanStyle(fontSize = .3.em)) { append(" $unit") }
            },
            style = theme.type.title.copy(color = LocalContentColor.current, fontFeatureSettings = "tnum", lineHeight = 1.1.em),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 84.sp),
            modifier = Modifier.fillMaxWidth().height(numberHeight),
        )
    }
    val first = points.first()
    val last = points.last()
    chart(place, stringResource(R.string.chart_spoken, label, text(first.value), date(first.at.day()), text(last.value), date(last.at.day())))
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp).clearAndSetSemantics { }, Arrangement.spacedBy(12.dp)) {
        Text(date(first.at.day()), Modifier.weight(1f), LocalContentColor.current, style = theme.type.label)
        if (last != first) Text(date(last.at.day()), Modifier.weight(1f), LocalContentColor.current, textAlign = TextAlign.End, style = theme.type.label)
    }
}
