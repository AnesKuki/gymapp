package io.github.aneskuki.gymapp.training

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.progress.Record
import io.github.aneskuki.gymapp.domain.training.Training
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.plans.reps
import io.github.aneskuki.gymapp.progress.label
import io.github.aneskuki.gymapp.progress.text
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.NameField
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.Panel
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.Value
import io.github.aneskuki.gymapp.ui.countUp
import io.github.aneskuki.gymapp.ui.fullWidth
import io.github.aneskuki.gymapp.ui.glow
import io.github.aneskuki.gymapp.ui.posterSize
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import kotlin.math.roundToInt

/** Der große Moment nach dem Training: Zuerst glühen neue Rekorde, dann zählt hoch, was bewegt wurde. */
@Composable
fun SummaryScreen(
    training: Training,
    records: List<Record>,
    catalog: ExerciseCatalog,
    onOpenExercise: (String) -> Unit,
    onNote: (String) -> Unit,
    onContinue: () -> Unit,
    onDone: () -> Unit,
) {
    FormPage(
        title = stringResource(R.string.summary),
        onBack = onDone,
        scene = Photo.DONE,
        coverHeight = if (records.isEmpty()) 400.dp else 250.dp,
        buttons = {
            MainButton(stringResource(R.string.done), onDone)
            SecondButton(stringResource(R.string.training_continue), onContinue)
        },
    ) {
        records.forEachIndexed { place, record -> RecordRow(record, catalog, Modifier.riseIn(place)) { onOpenExercise(record.exerciseId) } }
        TrainingNumbers(training)
        NoteField(training, onNote)
    }
}

/** Ein neuer Rekord, glühend über die ganze Breite. Der Wert rollt vom alten zum neuen. */
@Composable
private fun RecordRow(record: Record, catalog: ExerciseCatalog, modifier: Modifier, onClick: () -> Unit) {
    val theme = AppTheme.current
    val ink = theme.colors.onBackground
    val name = catalog.nameOf(record.exerciseId)
    val title = stringResource(R.string.record_new, stringResource(record.metric.label))
    val before = stringResource(R.string.record_before, record.metric.text(record.before))
    val spoken = "$title. $name, ${record.metric.text(record.value)}. $before"
    // Halbe Kilo zählen mit.
    val shown = countUp((record.value * 2).roundToInt(), start = (record.before * 2).roundToInt()) / 2.0
    CompositionLocalProvider(LocalContentColor provides ink) {
        Row(
            modifier
                .fullWidth()
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .background(glow())
                .drawBehind { drawLine(ink, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
                .padding(horizontal = PageMargin, vertical = 14.dp)
                .clearAndSetSemantics { contentDescription = spoken },
            Arrangement.spacedBy(12.dp),
            Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                MarkedLabel(title, marker = ink)
                Text(name, Modifier.padding(top = 2.dp), overflow = TextOverflow.Ellipsis, maxLines = 2, style = theme.type.section)
                SmallText(before)
            }
            Text(record.metric.text(shown), maxLines = 1, style = theme.type.title.copy(fontSize = 38.sp, fontFeatureSettings = "tnum"))
            Icon(painterResource(R.drawable.ic_forward), contentDescription = null)
        }
    }
}

/** Die dunkle Tafel mit allem, was zusammenkam. */
@Composable
fun TrainingNumbers(training: Training) {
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
}

@Composable
fun NoteField(training: Training, onNote: (String) -> Unit) {
    var note by rememberSaveable { mutableStateOf(training.note) }
    NameField(stringResource(R.string.note), note, { typed ->
        note = typed
        onNote(typed.trim())
    })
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
