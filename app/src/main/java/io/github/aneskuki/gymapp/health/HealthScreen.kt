package io.github.aneskuki.gymapp.health

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.HealthSyncRow
import io.github.aneskuki.gymapp.data.HealthValue
import io.github.aneskuki.gymapp.data.WatchWorkout
import io.github.aneskuki.gymapp.domain.exercise.Muscle
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.progress.relativeDayText
import io.github.aneskuki.gymapp.ui.Action
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.Panel
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.SubPage
import io.github.aneskuki.gymapp.ui.Value
import io.github.aneskuki.gymapp.ui.day
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Body
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Was aus Samsung Health ankommt, wann zuletzt gelesen wurde und welche Rechte noch fehlen. */
@Composable
fun HealthScreen(
    state: SyncState,
    values: Map<HealthKind, List<HealthValue>>,
    workouts: List<WatchWorkout>,
    syncs: Map<HealthKind, HealthSyncRow>,
    permissions: () -> Set<String>,
    /** Mit `true` wird alles noch einmal gelesen. */
    onSync: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    SubPage(stringResource(R.string.health), onBack, Body(hot = setOf(Muscle.CHEST), warm = Muscle.entries.toSet())) {
        when (state.isAvailable) {
            null -> return@SubPage
            false -> {
                Note(stringResource(R.string.health_unavailable))
                return@SubPage
            }
            true -> Unit
        }
        val permissionDialog = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { onSync(false) }
        val latest = syncs.values.maxOfOrNull { it.at }
        Panel {
            val time = when {
                state.isRunning -> stringResource(R.string.health_loading)
                latest == null -> stringResource(R.string.health_never)
                else -> momentText(latest)
            }
            Value(stringResource(R.string.health_updated), time, Modifier.padding(vertical = 20.dp))
        }
        if (state.failure != null) Note(stringResource(R.string.health_failed, state.failure))
        if (!state.access.isComplete) {
            Note(stringResource(if (state.access.kinds.isEmpty()) R.string.samsung_connect_text_all else R.string.health_access_hint))
            Action(stringResource(R.string.health_allow)) { permissionDialog.launch(permissions()) }
        }

        GroupTitle(stringResource(R.string.health_values))
        HealthKind.entries.forEach { kind ->
            val newest = if (kind == HealthKind.WORKOUT) workouts.lastOrNull()?.let { it.name() to it.startedAt.day() } else values[kind]?.lastOrNull { !it.isManual }?.let { kind.text(it.value) to it.day }
            val note = when {
                kind !in state.access.kinds -> stringResource(R.string.health_not_allowed)
                newest == null -> stringResource(R.string.health_empty)
                else -> relativeDayText(newest.second)
            }
            KindRow(stringResource(kind.label), note, newest?.first)
        }
        Note(stringResource(R.string.health_missing_hint))
        Action(stringResource(R.string.health_reload)) { if (!state.isRunning) onSync(true) }
    }
}

@Composable
private fun KindRow(label: String, note: String, value: String?) {
    val theme = AppTheme.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 8.dp).semantics(mergeDescendants = true) {},
        Arrangement.spacedBy(14.dp),
        Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = theme.colors.onBackground, style = theme.type.section)
            SmallText(note)
        }
        if (value != null) Text(value, color = theme.colors.onBackground, style = theme.type.section)
    }
    HorizontalDivider(color = theme.colors.line)
}

/** Zum Beispiel „Heute, 14:32“. */
@Composable
private fun momentText(at: Instant): String {
    val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(LocalConfiguration.current.locales[0])
    return stringResource(R.string.exercise_summary, relativeDayText(at.day()), time.format(at.atZone(ZoneId.systemDefault())))
}
