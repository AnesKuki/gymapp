package io.github.aneskuki.gymapp.calendar

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.FinishedRow
import io.github.aneskuki.gymapp.data.WatchWorkout
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.training.Training
import io.github.aneskuki.gymapp.health.facts
import io.github.aneskuki.gymapp.progress.PastRow
import io.github.aneskuki.gymapp.training.NoteField
import io.github.aneskuki.gymapp.training.TrainingNumbers
import io.github.aneskuki.gymapp.training.bodyOf
import io.github.aneskuki.gymapp.training.nameOf
import io.github.aneskuki.gymapp.training.setsText
import io.github.aneskuki.gymapp.ui.DeleteButton
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.LinkRow
import io.github.aneskuki.gymapp.ui.Value
import io.github.aneskuki.gymapp.ui.day
import io.github.aneskuki.gymapp.ui.shortDayText
import io.github.aneskuki.gymapp.ui.rememberFigure
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.Body
import io.github.aneskuki.gymapp.ui.theme.Pillar

/** Ein fertiges Training aus dem Kalender. Warm ist jeder Muskel, der dran war. [others] sind weitere vom selben Tag. */
@Composable
fun DoneTrainingScreen(
    training: Training,
    catalog: ExerciseCatalog,
    gymName: String?,
    others: List<FinishedRow>,
    /** Dasselbe Training, wie es die Uhr aufgezeichnet hat. */
    watch: WatchWorkout?,
    onOpen: (FinishedRow) -> Unit,
    /** Zeigt, was die Uhr an diesem Tag noch aufgezeichnet hat. `null`, wenn da nichts ist. */
    onOpenMoved: (() -> Unit)?,
    onOpenExercise: (String) -> Unit,
    onNote: (String) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
) {
    val done = training.exercises.filter { it.sets.isNotEmpty() }
    val body = remember(done, catalog) { Body(done.flatMapTo(mutableSetOf()) { catalog.bodyOf(it.exerciseId).hot }) }
    FormPage(title = training.name, onBack = onBack, scene = Pillar(body, shortDayText(training.startedAt.day())), buttons = {}, coverHeight = 330.dp) {
        TrainingNumbers(training)
        val figure = rememberFigure()
        done.forEachIndexed { place, exercise ->
            PastRow(
                title = catalog.nameOf(exercise.exerciseId),
                text = setsText(exercise.sets),
                modifier = Modifier.riseIn(place),
                figure = figure,
                body = catalog.bodyOf(exercise.exerciseId),
            ) { onOpenExercise(exercise.exerciseId) }
        }
        if (gymName != null) Value(stringResource(R.string.gym), gymName, Modifier.padding(top = 20.dp))
        if (watch != null) Value(stringResource(R.string.with_watch), watch.facts().drop(1).ifEmpty { watch.facts() }.joinToString { (label, value) -> "$label $value" }, Modifier.padding(top = 20.dp))
        NoteField(training, onNote)
        if (others.isNotEmpty() || onOpenMoved != null) {
            GroupTitle(stringResource(R.string.same_day))
            others.forEach { LinkRow(it.name, { onOpen(it) }) }
            if (onOpenMoved != null) LinkRow(stringResource(R.string.watch_workouts), onOpenMoved)
        }
        Spacer(Modifier.height(24.dp))
        DeleteButton(stringResource(R.string.training_delete), onDelete = onDelete)
    }
}
