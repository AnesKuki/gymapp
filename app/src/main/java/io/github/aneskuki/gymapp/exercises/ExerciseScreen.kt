package io.github.aneskuki.gymapp.exercises

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Value
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.AppTheme

/** Eine mitgelieferte Übung. Mit [onOpenProgress] gibt es schon einen Verlauf. */
@Composable
fun ExerciseScreen(exercise: Exercise, onOpenProgress: (() -> Unit)?, onBack: () -> Unit) {
    val isGerman = isGerman()
    val helpers = exercise.helpers.map { stringResource(it.label) }.joinToString()
    FormPage(title = exercise.name(isGerman), onBack = onBack, scene = exercise.body(), buttons = { if (onOpenProgress != null) MainButton(stringResource(R.string.progress_show), onOpenProgress) }, coverHeight = 420.dp) {
        Fact(0, stringResource(R.string.main_muscle), mainMuscles(exercise))
        if (helpers.isNotEmpty()) Fact(1, stringResource(R.string.helping_muscles), helpers)
        Fact(2, stringResource(R.string.gear), stringResource(exercise.gear.label))
        Fact(3, stringResource(R.string.exercise_other_language), exercise.name(!isGerman))
    }
}

@Composable
private fun Fact(order: Int, label: String, text: String) {
    Column(Modifier.riseIn(order).fillMaxWidth().padding(top = 14.dp).semantics(mergeDescendants = true) {}) {
        Value(label, text, Modifier.padding(bottom = 14.dp))
        HorizontalDivider(color = AppTheme.current.colors.line)
    }
}
