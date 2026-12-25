package io.github.aneskuki.gymapp.plans

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.formatClock
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.exercises.body
import io.github.aneskuki.gymapp.exercises.isGerman
import io.github.aneskuki.gymapp.ui.DeleteButton
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.OutlineButton
import io.github.aneskuki.gymapp.ui.Stepper
import io.github.aneskuki.gymapp.ui.posterSize
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Body

/** Sätze, Wiederholungen und Pause einer Übung. Oben steht das Ziel riesig, darunter wird es eingestellt. */
@Composable
fun GoalScreen(
    /** `null`, wenn es die eigene Übung nicht mehr gibt. */
    exercise: Exercise?,
    goal: SetGoal,
    onChange: ((SetGoal) -> SetGoal) -> Unit,
    onReplace: () -> Unit,
    onRemove: () -> Unit,
    onBack: () -> Unit,
) {
    FormPage(
        title = exercise?.name(isGerman()) ?: stringResource(R.string.exercise_deleted),
        onBack = onBack,
        scene = exercise?.body() ?: Body(emptySet()),
        buttons = { MainButton(stringResource(R.string.done), onBack) },
    ) {
        GoalPoster(goal)
        Step(R.string.sets, "${goal.sets}") { change -> onChange { it.withSets(it.sets + change) } }
        Step(R.string.reps_min, "${goal.minReps}") { change -> onChange { it.withMinReps(it.minReps + change) } }
        Step(R.string.reps_max, "${goal.maxReps}") { change -> onChange { it.withMaxReps(it.maxReps + change) } }
        Step(R.string.rest, formatClock(goal.restSeconds)) { change -> onChange { it.withRest(it.restSeconds + change * SetGoal.REST_STEP) } }
        OutlineButton(stringResource(R.string.exercise_replace), onReplace, Modifier.padding(top = 32.dp))
        DeleteButton(stringResource(R.string.exercise_remove), stringResource(R.string.remove_sure), onRemove)
    }
}

/** [onStep] bekommt 1 oder -1. */
@Composable
private fun Step(@StringRes label: Int, value: String, onStep: (Int) -> Unit) {
    val name = stringResource(label)
    Stepper(name, value, stringResource(R.string.less, name), stringResource(R.string.more, name), onLess = { onStep(-1) }, onMore = { onStep(1) })
}

/** Zum Beispiel „4 × 6–8“ über die ganze Breite. Jede Zahl rollt für sich weiter. */
@Composable
private fun GoalPoster(goal: SetGoal) {
    val theme = AppTheme.current
    val summary = "${goal.sets} × ${goal.reps}"
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 20.dp).clearAndSetSemantics { text = AnnotatedString(summary) }) {
        val style = theme.type.title.copy(
            color = theme.colors.onBackground,
            fontSize = posterSize(summary, constraints.maxWidth, largest = 104.dp, wrapped = 40.dp),
            fontFeatureSettings = "tnum",
        )
        Row {
            RollingNumber(goal.sets, style)
            Text(" × ", style = style.copy(color = theme.colors.accent), maxLines = 1)
            RollingNumber(goal.minReps, style)
            if (goal.maxReps != goal.minReps) {
                Text("–", style = style, maxLines = 1)
                RollingNumber(goal.maxReps, style)
            }
        }
    }
}

@Composable
private fun RollingNumber(value: Int, style: TextStyle) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            val direction = if (targetState > initialState) 1 else -1
            (slideInVertically(Motion.quick()) { it / 2 * direction } + fadeIn(Motion.quick())) togetherWith
                (slideOutVertically(Motion.quick()) { -it / 2 * direction } + fadeOut(Motion.quick()))
        },
    ) { Text("$it", style = style, maxLines = 1, softWrap = false) }
}
