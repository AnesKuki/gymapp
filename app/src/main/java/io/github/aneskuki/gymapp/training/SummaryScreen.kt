package io.github.aneskuki.gymapp.training

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.training.Training
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.plans.reps
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.NameField
import io.github.aneskuki.gymapp.ui.Panel
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.Value
import io.github.aneskuki.gymapp.ui.countUp
import io.github.aneskuki.gymapp.ui.posterSize
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import kotlin.math.roundToInt

/** Der große Moment nach dem Training: Was bewegt wurde, zählt glühend hoch. */
@Composable
fun SummaryScreen(training: Training, onNote: (String) -> Unit, onContinue: () -> Unit, onDone: () -> Unit) {
    FormPage(
        title = stringResource(R.string.summary),
        onBack = onDone,
        scene = Photo.DONE,
        coverHeight = 400.dp,
        buttons = {
            MainButton(stringResource(R.string.done), onDone)
            SecondButton(stringResource(R.string.training_continue), onContinue)
        },
    ) {
        Panel {
            val moved = training.movedKg.roundToInt()
            // Ganz ohne Gewicht zählen die Wiederholungen.
            if (moved > 0) {
                GlowingCount(moved, stringResource(R.string.moved))
            } else {
                GlowingCount(training.exercises.sumOf { exercise -> exercise.sets.sumOf { it.reps } }, stringResource(R.string.reps))
            }
            Row(Modifier.padding(top = 20.dp, bottom = 24.dp), Arrangement.spacedBy(16.dp)) {
                Value(stringResource(R.string.duration), durationText(training), Modifier.weight(1f), isOneLine = true)
                Value(stringResource(R.string.sets), "${training.setCount}", Modifier.weight(1f), isOneLine = true)
                Value(stringResource(R.string.exercises), "${training.exercises.count { it.sets.isNotEmpty() }}", Modifier.weight(1f), isOneLine = true)
            }
        }
        var note by rememberSaveable { mutableStateOf(training.note) }
        NameField(stringResource(R.string.note), note, { typed ->
            note = typed
            onNote(typed.trim())
        })
    }
}

/** Glühende Zahl über die ganze Breite. Vorgelesen wird sofort der Endwert. */
@Composable
private fun GlowingCount(target: Int, label: String) {
    val theme = AppTheme.current
    val (_, ember, light) = theme.colors.heat
    val total = numberText(target)
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 20.dp).clearAndSetSemantics { text = AnnotatedString("$total $label") }) {
        val style = theme.type.title.copy(
            fontSize = posterSize(total, constraints.maxWidth, largest = 132.dp, wrapped = 132.dp),
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
            lineHeight = 1.1.em,
        )
        val shown = numberText(countUp(target))
        // Unten der Lichtschein, darüber die Ziffern.
        Text(shown, softWrap = false, maxLines = 1, style = style.copy(color = ember, shadow = Shadow(ember, blurRadius = 60f)))
        Text(shown, softWrap = false, maxLines = 1, style = style.copy(brush = Brush.verticalGradient(listOf(light, ember, light))))
    }
    Text(label, Modifier.clearAndSetSemantics { }, LocalContentColor.current, style = theme.type.large)
}
