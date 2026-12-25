package io.github.aneskuki.gymapp.exercises

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.onboarding.label
import io.github.aneskuki.gymapp.ui.LinkRow
import io.github.aneskuki.gymapp.ui.ListPage
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.OneOf
import io.github.aneskuki.gymapp.ui.OpenerChip
import io.github.aneskuki.gymapp.ui.SearchField
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.SkeletonLine
import io.github.aneskuki.gymapp.ui.theme.AppTheme

/** [catalog] ist `null`, solange die Übungen laden. [onCreate] bekommt mit, wonach gerade gesucht wurde. */
@Composable
fun ExerciseListScreen(catalog: ExerciseCatalog?, onBack: () -> Unit, onOpen: (Exercise) -> Unit, onCreate: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf<FocusArea?>(null) }
    var gear by rememberSaveable { mutableStateOf<Gear?>(null) }
    var open by rememberSaveable { mutableStateOf<Filter?>(null) }
    val filters = updateTransition(open)
    val found = remember(catalog, text, area, gear) { catalog?.find(text, area, gear) }

    ListPage(
        title = stringResource(R.string.exercises),
        onBack = onBack,
        buttons = { SecondButton(stringResource(R.string.exercise_create)) { onCreate(text.trim()) } },
    ) { row ->
        item(key = "search") {
            Column(row.padding(bottom = 8.dp)) {
                SearchField(stringResource(R.string.exercises_search), text) { text = it }
                Filters(filters, { open = it }, area, { area = it }, gear, { gear = it })
            }
        }
        when {
            found == null -> item(key = "loading") { LoadingRows(row) }
            found.isEmpty() -> item(key = "none") { GlidingRow(row, filters) { Note(stringResource(R.string.exercises_none)) } }
            // Beim Suchen zählt nur, wie gut es passt.
            text.isNotBlank() -> items(found, key = { it.id }) { GlidingRow(row, filters) { ExerciseRow(it, onOpen) } }
            else -> found.groupBy { it.group }.forEach { (group, exercises) ->
                item(key = group) { GlidingRow(row.padding(start = 8.dp), filters) { SectionTitle(stringResource(group.label)) } }
                items(exercises, key = { it.id }) { GlidingRow(row, filters) { ExerciseRow(it, onOpen) } }
            }
        }
    }
}

private val Exercise.Group.label
    get() = when (this) {
        Exercise.Group.OWN -> R.string.exercises_own
        Exercise.Group.COMMON -> R.string.exercises_common
        Exercise.Group.MORE -> R.string.exercises_more
    }

/**
 * Neue Treffer blenden ein, die anderen gleiten an ihren neuen Platz. Während [filters] auf- oder zuklappt, gehen sie
 * direkt mit. Sonst liefen sie hinterher und lägen kurz über der Auswahl.
 */
@Composable
private fun LazyItemScope.GlidingRow(modifier: Modifier, filters: Transition<Filter?>, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.animateItem(Motion.quick(), if (filters.isRunning) null else Motion.quick(), Motion.press()), content = content)
}

private enum class Filter { MUSCLE, GEAR }

@Composable
private fun Filters(
    filters: Transition<Filter?>,
    onOpen: (Filter?) -> Unit,
    area: FocusArea?,
    onArea: (FocusArea?) -> Unit,
    gear: Gear?,
    onGear: (Gear?) -> Unit,
) {
    val open = filters.targetState
    fun toggle(filter: Filter) = onOpen(filter.takeIf { open != filter })
    val areaLabel: @Composable (FocusArea?) -> String = { stringResource(it?.label ?: R.string.filter_all_muscles) }
    val gearLabel: @Composable (Gear?) -> String = { stringResource(it?.label ?: R.string.filter_all_gear) }

    FlowRow(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
        OpenerChip(areaLabel(area), area != null, open == Filter.MUSCLE) { toggle(Filter.MUSCLE) }
        OpenerChip(gearLabel(gear), gear != null, open == Filter.GEAR) { toggle(Filter.GEAR) }
    }
    filters.Options(Filter.MUSCLE) {
        OneOf(listOf(null) + FocusArea.entries, area, areaLabel) { onArea(it); onOpen(null) }
    }
    filters.Options(Filter.GEAR) {
        OneOf(listOf(null) + Gear.entries, gear, gearLabel) { onGear(it); onOpen(null) }
    }
}

@Composable
private fun Transition<Filter?>.Options(filter: Filter, content: @Composable () -> Unit) {
    AnimatedVisibility({ it == filter }, enter = expandVertically(Motion.quick()) + fadeIn(Motion.quick()), exit = shrinkVertically(Motion.quick()) + fadeOut(Motion.quick())) {
        val line = AppTheme.current.colors.line
        Column {
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = line)
            content()
            HorizontalDivider(Modifier.padding(top = 12.dp), color = line)
        }
    }
}

@Composable
private fun ExerciseRow(exercise: Exercise, onOpen: (Exercise) -> Unit) {
    // Bei Ausdauer und Dehnen sagt das mehr als das Gerät.
    val kind = when (exercise.movement) {
        Movement.CARDIO, Movement.STRETCH -> exercise.movement.label
        else -> exercise.gear.label
    }
    LinkRow(
        label = exercise.name(isGerman()),
        onClick = { onOpen(exercise) },
        hint = stringResource(R.string.exercise_summary, mainMuscles(exercise), stringResource(kind)),
    )
}

@Composable
private fun LoadingRows(modifier: Modifier) {
    val loading = stringResource(R.string.exercises_loading)
    Column(modifier.semantics { contentDescription = loading }) {
        listOf(150.dp, 210.dp, 170.dp, 130.dp, 190.dp, 160.dp).forEach { width ->
            SkeletonLine(width, 15.dp, Modifier.padding(start = 8.dp, top = 16.dp))
            SkeletonLine(110.dp, 11.dp, Modifier.padding(start = 8.dp, top = 9.dp, bottom = 14.dp))
            HorizontalDivider(color = AppTheme.current.colors.line)
        }
    }
}
