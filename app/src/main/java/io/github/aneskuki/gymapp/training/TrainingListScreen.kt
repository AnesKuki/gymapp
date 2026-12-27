package io.github.aneskuki.gymapp.training

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.training.TrainedExercise
import io.github.aneskuki.gymapp.domain.training.Training
import io.github.aneskuki.gymapp.gyms.name
import io.github.aneskuki.gymapp.plans.facts
import io.github.aneskuki.gymapp.ui.DeleteButton
import io.github.aneskuki.gymapp.ui.Figure
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.MuscleThumb
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.PosterPage
import io.github.aneskuki.gymapp.ui.PosterSkeleton
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.fullWidth
import io.github.aneskuki.gymapp.ui.glow
import io.github.aneskuki.gymapp.ui.rememberFigure
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.AppTheme

/** Alle Übungen des laufenden Trainings, in beliebiger Reihenfolge zu öffnen. Je mehr Sätze geschafft sind, desto weiter glüht die Zeile. */
@Composable
fun TrainingListScreen(
    training: Training,
    catalog: ExerciseCatalog?,
    gymName: String?,
    onOpen: (TrainedExercise) -> Unit,
    onAdd: () -> Unit,
    onEnd: () -> Unit,
    onDiscard: () -> Unit,
    onBack: () -> Unit,
) {
    val figure = rememberFigure()
    PosterPage(
        title = training.name,
        onBack = onBack,
        facts = listOfNotNull(durationText(training), gymName),
        buttons = {
            if (training.setCount > 0) MainButton(stringResource(R.string.training_end), onEnd) else MainButton(stringResource(R.string.exercise_add), onAdd)
            DiscardButton(training, onDiscard)
        },
    ) {
        if (training.exercises.isEmpty()) Note(stringResource(R.string.training_empty))
        if (catalog == null) PosterSkeleton()
        if (catalog != null) {
            training.exercises.forEachIndexed { order, exercise ->
                key(exercise.id) { TrainedRow(exercise, catalog, figure, Modifier.riseIn(order)) { onOpen(exercise) } }
            }
        }
        if (training.setCount > 0) SecondButton(stringResource(R.string.exercise_add), onAdd, Modifier.padding(top = 16.dp))
    }
}

/** Beendet das Training, ohne etwas zu behalten. */
@Composable
fun DiscardButton(training: Training, onDiscard: () -> Unit) =
    DeleteButton(stringResource(if (training.setCount > 0) R.string.training_discard else R.string.training_cancel), stringResource(R.string.training_discard_sure), onDiscard)

@Composable
private fun TrainedRow(exercise: TrainedExercise, catalog: ExerciseCatalog, figure: Figure, modifier: Modifier, onClick: () -> Unit) {
    val theme = AppTheme.current
    val colors = theme.colors
    val progress by animateFloatAsState((exercise.sets.size.toFloat() / exercise.goal.sets).coerceAtMost(1f), Motion.page())
    val ink = if (exercise.isSkipped) colors.quiet else colors.onBackground
    val glow = glow()
    Row(
        modifier = modifier
            .fullWidth()
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .drawBehind {
                clipRect(right = size.width * progress) { drawRect(glow) }
                drawLine(colors.line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            }
            .heightIn(min = 88.dp)
            .padding(horizontal = PageMargin, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MuscleThumb(figure, catalog.bodyOf(exercise.exerciseId), 72.dp)
        Column(Modifier.weight(1f)) {
            Text(catalog.nameOf(exercise.exerciseId), style = theme.type.section, color = ink)
            Text(
                text = if (exercise.isSkipped) stringResource(R.string.skipped) else pluralStringResource(R.plurals.sets_done, exercise.goal.sets, exercise.sets.size, exercise.goal.sets),
                style = theme.type.label,
                color = ink,
            )
        }
        Icon(painterResource(if (exercise.isDone) R.drawable.ic_check else R.drawable.ic_forward), contentDescription = null, tint = ink)
    }
}
