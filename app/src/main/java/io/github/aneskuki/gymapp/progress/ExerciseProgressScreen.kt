package io.github.aneskuki.gymapp.progress

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.progress.HistoryKey
import io.github.aneskuki.gymapp.domain.progress.Metric
import io.github.aneskuki.gymapp.domain.progress.Session
import io.github.aneskuki.gymapp.domain.progress.historyKey
import io.github.aneskuki.gymapp.domain.progress.metrics
import io.github.aneskuki.gymapp.domain.progress.of
import io.github.aneskuki.gymapp.domain.progress.plateauWeeks
import io.github.aneskuki.gymapp.training.bodyOf
import io.github.aneskuki.gymapp.training.nameOf
import io.github.aneskuki.gymapp.training.setsText
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.ListPage
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.OneOf
import io.github.aneskuki.gymapp.ui.Panel
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.Value
import io.github.aneskuki.gymapp.ui.day
import io.github.aneskuki.gymapp.ui.dayText
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Pillar
import java.time.Duration
import java.time.Instant

/** So weit geht die Kurve zurück, `null` ist alles. */
private enum class Period(@param:StringRes val label: Int, val days: Long?) {
    THREE_MONTHS(R.string.period_months, 91),
    YEAR(R.string.period_year, 365),
    ALL(R.string.period_all, null),
}

/** Wie sich eine Übung entwickelt. An Maschinen zählt jedes Studio für sich, das zuletzt besuchte steht zuerst da. */
@Composable
fun ExerciseProgressScreen(
    exerciseId: String,
    catalog: ExerciseCatalog,
    /** Der ganze Verlauf in allen Studios, das neueste am Ende. */
    history: List<Session>,
    gymNames: Map<String, String>,
    onOpen: (Session) -> Unit,
    onBack: () -> Unit,
) {
    val isPerGym = catalog[exerciseId]?.historyKey(null)?.isPerGym == true
    val gymIds = if (isPerGym) history.map { it.gymId }.distinct() else emptyList()
    var gymPlace by rememberSaveable { mutableIntStateOf(gymIds.indexOf(history.lastOrNull()?.gymId)) }
    val gymId = gymIds.getOrNull(gymPlace)
    val known = remember(history, isPerGym, gymId) { history.of(HistoryKey(exerciseId, isPerGym, gymId)) }
    val metrics = known.metrics()
    var chosenMetric by rememberSaveable { mutableStateOf(Metric.ONE_REP_MAX) }
    val metric = chosenMetric.takeIf { it in metrics } ?: metrics.first()
    var period by rememberSaveable { mutableStateOf(Period.ALL) }
    val sessions = remember(known, period) {
        val since = period.days?.let { Instant.now().minus(Duration.ofDays(it)) }
        if (since == null) known else known.filter { it.startedAt >= since }
    }
    // Zählt nur die Trainings, die in der Kurve einen Punkt haben.
    var selected by rememberSaveable(metric, period, gymPlace) { mutableStateOf<Int?>(null) }
    val haptics = LocalHapticFeedback.current

    ListPage(
        title = catalog.nameOf(exerciseId),
        onBack = onBack,
        scene = Pillar(catalog.bodyOf(exerciseId)),
        buttons = {},
    ) { row ->
        item {
            Column(row) {
                Panel {
                    ProgressPanel(sessions, metric, stringResource(metric.label), 200.dp, selected) {
                        if (it != selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        selected = it
                    }
                }
                Column(Modifier.padding(top = 16.dp), Arrangement.spacedBy(12.dp)) {
                    if (metrics.size > 1) OneOf(metrics, metric, { stringResource(it.label) }) { chosenMetric = it }
                    OneOf(Period.entries, period, { stringResource(it.label) }) { period = it }
                    val elsewhere = stringResource(R.string.gym_none)
                    if (gymIds.size > 1) OneOf(gymIds.indices.toList(), gymPlace, { gymNames[gymIds[it]] ?: elsewhere }) { gymPlace = it }
                    val hint = when (metric) {
                        Metric.ONE_REP_MAX -> R.string.one_rep_max_hint
                        Metric.VOLUME -> R.string.volume_hint
                        Metric.WEIGHT, Metric.REPS -> null
                    }
                    if (hint != null) SmallText(stringResource(hint))
                }
                known.plateauWeeks()?.let { weeks ->
                    MarkedLabel(stringResource(R.string.plateau), Modifier.padding(top = 24.dp))
                    Text(pluralStringResource(R.plurals.advice_plateau, weeks, weeks), Modifier.padding(top = 4.dp), LocalContentColor.current, style = AppTheme.current.type.body)
                }
                GroupTitle(stringResource(R.string.best_values))
                Row(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(16.dp)) {
                    metrics.forEach { shown -> Value(stringResource(shown.label), shown.text(known.maxOf { shown.of(it) ?: 0.0 }), Modifier.weight(1f), isOneLine = true) }
                }
                GroupTitle(pluralStringResource(R.plurals.trainings, sessions.size, sessions.size))
            }
        }
        items(sessions.asReversed(), key = { it.trainingId }) { session ->
            PastRow(dayText(session.startedAt.day()), setsText(session.sets), row.animateItem()) { onOpen(session) }
        }
    }
}
