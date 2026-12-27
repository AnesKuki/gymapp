package io.github.aneskuki.gymapp.training

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.gym.missingFrom
import io.github.aneskuki.gymapp.exercises.ExerciseRow
import io.github.aneskuki.gymapp.ui.CheckRow
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.rememberFigure
import io.github.aneskuki.gymapp.ui.riseIn

/** Tauscht die Übung [exerciseId] gegen eine ähnliche. [onPick] und [onOpenAll] bekommen mit, ob das auch für den Plan gilt. */
@Composable
fun SwapScreen(
    exerciseId: String,
    catalog: ExerciseCatalog,
    /** Was es im Studio gibt. `null`, wenn die App es nicht weiß. */
    devices: Set<Device>?,
    /** Nur Übungen aus einem Workout stehen auch in einem Plan. */
    canChangePlan: Boolean,
    onPick: (Exercise, Boolean) -> Unit,
    onOpenAll: (Boolean) -> Unit,
    onSkip: () -> Unit,
    onBack: () -> Unit,
) {
    var isForPlan by rememberSaveable { mutableStateOf(false) }
    val figure = rememberFigure()
    val similar = remember(catalog, exerciseId, devices) { catalog.alternatives(exerciseId) { devices == null || it.missingFrom(devices).isEmpty() } }
    FormPage(
        title = stringResource(R.string.exercise_swap),
        onBack = onBack,
        scene = catalog.bodyOf(exerciseId),
        buttons = {
            MainButton(stringResource(R.string.swap_other)) { onOpenAll(isForPlan) }
            SecondButton(stringResource(R.string.skip), onSkip)
        },
    ) {
        GroupTitle(catalog.nameOf(exerciseId))
        if (canChangePlan) CheckRow(stringResource(R.string.swap_in_plan), isForPlan) { isForPlan = it }
        if (similar.isEmpty()) Note(stringResource(R.string.swap_none))
        similar.forEachIndexed { order, exercise ->
            Column(Modifier.riseIn(order)) { ExerciseRow(exercise, figure) { onPick(it, isForPlan) } }
        }
    }
}
