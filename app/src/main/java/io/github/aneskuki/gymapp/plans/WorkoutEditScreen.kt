package io.github.aneskuki.gymapp.plans

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.formatClock
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.exercises.body
import io.github.aneskuki.gymapp.exercises.isGerman
import io.github.aneskuki.gymapp.onboarding.label
import io.github.aneskuki.gymapp.ui.DeleteButton
import io.github.aneskuki.gymapp.ui.Figure
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.MuscleThumb
import io.github.aneskuki.gymapp.ui.NameField
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.OneOf
import io.github.aneskuki.gymapp.ui.OutlineButton
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.ReorderColumn
import io.github.aneskuki.gymapp.ui.ReorderHandle
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.SkeletonLine
import io.github.aneskuki.gymapp.ui.glow
import io.github.aneskuki.gymapp.ui.rememberFigure
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Body
import io.github.aneskuki.gymapp.ui.theme.Guides
import io.github.aneskuki.gymapp.ui.theme.Pillar
import java.time.DayOfWeek
import java.time.format.TextStyle
import kotlinx.coroutines.flow.first

/** Ein Trainingstag oder ein einzelnes Workout. Gespeichert wird wie bei [PlanEditScreen]. */
@Composable
fun WorkoutEditScreen(
    workout: Workout,
    isInPlan: Boolean,
    isNew: Boolean,
    catalog: ExerciseCatalog?,
    onChange: ((Workout) -> Workout) -> Unit,
    onOpenExercise: (PlannedExercise) -> Unit,
    onAddExercise: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
) {
    val nameBefore = rememberSaveable { workout.name }
    var name by rememberSaveable { mutableStateOf(workout.name) }
    val shownName = name.trim().ifEmpty { nameBefore }
    val figure = rememberFigure()

    FormPage(
        title = shownName,
        onBack = onBack,
        scene = Pillar(
            body = catalog?.let { listOf(workout).body(it) } ?: Body(emptySet()),
            fact = stringResource(R.string.minutes, workout.minutes).takeIf { workout.exercises.isNotEmpty() },
        ),
        coverHeight = 300.dp,
        buttons = {
            MainButton(stringResource(R.string.done)) {
                onChange { it.copy(name = shownName) }
                onBack()
            }
        },
    ) {
        if (workout.exercises.isEmpty()) Note(stringResource(R.string.workout_empty))
        Column(Modifier.padding(top = 12.dp)) {
            ReorderColumn(
                items = workout.exercises,
                id = { it.id },
                onReorder = { ids -> onChange { stored -> stored.copy(exercises = stored.exercises.sortedBy { ids.indexOf(it.id) }) } },
            ) { planned, handle ->
                PlannedRow(planned, catalog, figure, handle) { onOpenExercise(planned) }
            }
        }
        OutlineButton(stringResource(R.string.exercise_add), onAddExercise, Modifier.padding(top = 24.dp))
        NameField(
            label = stringResource(R.string.exercise_name),
            text = name,
            onChange = { typed ->
                name = typed
                onChange { it.copy(name = typed.trim().ifEmpty { nameBefore }) }
            },
        )
        if (isInPlan) {
            SectionTitle(stringResource(R.string.weekday))
            OneOf(DayOfWeek.entries + null, workout.weekday, { it?.label(TextStyle.SHORT_STANDALONE) ?: stringResource(R.string.weekday_none) }) { weekday ->
                onChange { it.copy(weekday = weekday) }
            }
        }
        if (!isNew) Column(Modifier.padding(top = 24.dp)) { DeleteButton(onDelete = onDelete) }
    }
}

/** Die Bilder füllen die erste Spalte ohne Lücke. Was gerade gezogen wird, glüht. */
@Composable
private fun PlannedRow(planned: PlannedExercise, catalog: ExerciseCatalog?, figure: Figure, handle: ReorderHandle, onClick: () -> Unit) {
    val theme = AppTheme.current
    val exercise = catalog?.get(planned.exerciseId)
    val heat by animateFloatAsState(if (handle.isLifted) 1f else 0f, Motion.quick())
    val glow = glow()
    val pictureGround = lerp(theme.colors.background, theme.colors.heat.last(), .5f)
    BoxWithConstraints {
        // Bis zur ersten Messlinie.
        val pictureSize = (maxWidth + PageMargin * 2) * Guides.first() - PageMargin
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .then(handle.actions)
                .drawBehind {
                    drawRect(glow, alpha = heat)
                    drawRect(pictureGround, size = size.copy(width = pictureSize.toPx()))
                    drawLine(theme.colors.line, Offset(pictureSize.toPx() + 12.dp.toPx(), size.height), Offset(size.width, size.height), 1.dp.toPx())
                }
                .heightIn(min = pictureSize),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MuscleThumb(figure, exercise?.body() ?: Body(emptySet()), pictureSize)
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                if (catalog == null) {
                    SkeletonLine(150.dp, 15.dp, Modifier.padding(bottom = 9.dp))
                } else {
                    Text(exercise?.name(isGerman()) ?: stringResource(R.string.exercise_deleted), style = theme.type.section, color = theme.colors.onBackground)
                }
                val goal = planned.goal
                Text(
                    text = stringResource(R.string.goal_summary, goal.sets, goal.reps, formatClock(goal.restSeconds)),
                    style = theme.type.label,
                    color = lerp(theme.colors.quiet, theme.colors.onBackground, heat),
                )
            }
            Box(handle.grip.size(48.dp, pictureSize), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_drag), contentDescription = null, tint = theme.colors.onBackground)
            }
        }
    }
}
