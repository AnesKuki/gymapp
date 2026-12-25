package io.github.aneskuki.gymapp.exercises

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.exercise.Muscle
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.onboarding.label
import io.github.aneskuki.gymapp.ui.Figure
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.ListPage
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.MuscleThumb
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.OneOf
import io.github.aneskuki.gymapp.ui.OpenerChip
import io.github.aneskuki.gymapp.ui.SearchField
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SkeletonLine
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.crossfade
import io.github.aneskuki.gymapp.ui.glow
import io.github.aneskuki.gymapp.ui.muscles
import io.github.aneskuki.gymapp.ui.rememberFigure
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Body

/**
 * [catalog] ist `null`, solange die Übungen laden. [onCreate] bekommt mit, wonach gerade gesucht wurde. Mit [chosen]
 * hakt ein Tipp die Übung an oder ab, statt sie zu öffnen.
 */
@Composable
fun ExerciseListScreen(
    catalog: ExerciseCatalog?,
    onBack: () -> Unit,
    onOpen: (Exercise) -> Unit,
    onCreate: (String) -> Unit,
    title: String = stringResource(R.string.exercises),
    chosen: Collection<String>? = null,
    mainButton: @Composable ColumnScope.() -> Unit = {},
) {
    var text by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf<FocusArea?>(null) }
    var gear by rememberSaveable { mutableStateOf<Gear?>(null) }
    var open by rememberSaveable { mutableStateOf<Filter?>(null) }
    val filters = updateTransition(open)
    val found = remember(catalog, text, area, gear) { catalog?.find(text, area, gear) }
    val figure = rememberFigure()

    ListPage(
        title = title,
        onBack = onBack,
        // Der gefilterte Bereich glüht am Körper.
        scene = Body(hot = area?.muscles ?: Muscle.entries.toSet()),
        buttons = {
            mainButton()
            SecondButton(stringResource(R.string.exercise_create), { onCreate(text.trim()) })
        },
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
            text.isNotBlank() -> items(found, key = { it.id }) { GlidingRow(row, filters) { ExerciseRow(it, figure, chosen, onOpen) } }
            else -> found.groupBy { it.group }.forEach { (group, exercises) ->
                item(key = group) { GlidingRow(row, filters) { GroupTitle(stringResource(group.label)) } }
                items(exercises, key = { it.id }) { GlidingRow(row, filters) { ExerciseRow(it, figure, chosen, onOpen) } }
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

private val ThumbSize = 72.dp

@Composable
internal fun ExerciseRow(exercise: Exercise, figure: Figure, chosen: Collection<String>? = null, onOpen: (Exercise) -> Unit) {
    // Bei Ausdauer und Dehnen sagt das mehr als das Gerät.
    val kind = when (exercise.movement) {
        Movement.CARDIO, Movement.STRETCH -> exercise.movement.label
        else -> exercise.gear.label
    }
    val theme = AppTheme.current
    val haptics = LocalHapticFeedback.current
    val isChosen = chosen != null && exercise.id in chosen
    val heat by animateFloatAsState(if (isChosen) 1f else 0f, Motion.quick())
    val glow = glow()
    val tap = if (chosen == null) {
        Modifier.clickable(role = Role.Button) { onOpen(exercise) }
    } else {
        Modifier.toggleable(isChosen, role = Role.Checkbox) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onOpen(exercise)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().then(tap).drawBehind { drawRect(glow, alpha = heat) }.heightIn(min = 84.dp).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MuscleThumb(figure, exercise.body(), ThumbSize)
        Column(Modifier.weight(1f)) {
            Text(exercise.name(isGerman()), style = theme.type.section, color = theme.colors.onBackground)
            SmallText(stringResource(R.string.exercise_summary, mainMuscles(exercise), stringResource(kind)))
        }
        if (chosen == null) {
            Icon(painterResource(R.drawable.ic_forward), contentDescription = null, tint = theme.colors.accent)
        } else {
            AnimatedContent(isChosen, Modifier.padding(end = 12.dp), transitionSpec = { crossfade() }) {
                Icon(painterResource(if (it) R.drawable.ic_check else R.drawable.ic_add), contentDescription = null, tint = theme.colors.onBackground)
            }
        }
    }
}

@Composable
private fun LoadingRows(modifier: Modifier) {
    val loading = stringResource(R.string.exercises_loading)
    Column(modifier.semantics { contentDescription = loading }) {
        listOf(150.dp, 210.dp, 170.dp, 130.dp, 190.dp, 160.dp).forEach { width ->
            Row(Modifier.heightIn(min = 84.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                SkeletonLine(ThumbSize, ThumbSize)
                Column {
                    SkeletonLine(width, 15.dp)
                    SkeletonLine(110.dp, 11.dp, Modifier.padding(top = 9.dp))
                }
            }
        }
    }
}
