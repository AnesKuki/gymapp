package io.github.aneskuki.gymapp.training

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.formatClock
import io.github.aneskuki.gymapp.domain.training.DoneSet
import io.github.aneskuki.gymapp.domain.training.Training
import io.github.aneskuki.gymapp.exercises.body
import io.github.aneskuki.gymapp.exercises.isGerman
import io.github.aneskuki.gymapp.gyms.name
import io.github.aneskuki.gymapp.onboarding.kilogramsText
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.glow
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Body
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay

/** Wie lange das Training dauert. Läuft es noch, tickt die Zeit weiter. */
@Composable
fun durationText(training: Training): String {
    val end by produceState(training.endedAt ?: Instant.now(), training.endedAt) {
        value = training.endedAt ?: Instant.now()
        while (training.endedAt == null) {
            delay(1000)
            value = Instant.now()
        }
    }
    return formatClock(Duration.between(training.startedAt, end).seconds.toInt())
}

/** Gewicht mit Einheit, ohne Gewicht „Eigengewicht“. */
@Composable
fun weightText(kg: Double): String = if (kg == 0.0) stringResource(R.string.bodyweight) else stringResource(R.string.kilograms, kilogramsText(kg))

/** Alle Sätze einer Übung. Solange das Gewicht gleich bleibt, steht es nur einmal da, zum Beispiel „80 kg × 8, 8, 7“. */
@Composable
fun setsText(sets: List<DoneSet>): String = sets.groupedByWeight().map { (kg, reps) -> "${weightText(kg)} × ${reps.joinToString()}" }.joinToString("\n")

/** Aufeinanderfolgende Sätze mit demselben Gewicht und ihre Wiederholungen. */
fun List<DoneSet>.groupedByWeight(): List<Pair<Double, List<Int>>> {
    val groups = mutableListOf<Pair<Double, MutableList<Int>>>()
    forEach { if (groups.lastOrNull()?.first == it.weightKg) groups.last().second += it.reps else groups += it.weightKg to mutableListOf(it.reps) }
    return groups
}

@Composable
fun ExerciseCatalog.nameOf(exerciseId: String): String = get(exerciseId)?.name(isGerman()) ?: stringResource(R.string.exercise_deleted)

fun ExerciseCatalog.bodyOf(exerciseId: String): Body = get(exerciseId)?.body() ?: Body(emptySet())

/** Glühender Streifen für das, was gerade dran ist: das nächste oder das laufende Training. */
@Composable
fun GlowRow(label: String, title: String, onClick: () -> Unit, modifier: Modifier = Modifier, trailing: String? = null) {
    val theme = AppTheme.current
    val ink = theme.colors.onBackground
    CompositionLocalProvider(LocalContentColor provides ink) {
        Row(
            modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .background(glow())
                .heightIn(min = 84.dp)
                .padding(horizontal = PageMargin, vertical = 12.dp),
            Arrangement.spacedBy(12.dp),
            Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                MarkedLabel(label, marker = ink)
                Text(title, Modifier.padding(top = 2.dp), overflow = TextOverflow.Ellipsis, maxLines = 1, style = theme.type.large)
            }
            if (trailing != null) Text(trailing, style = theme.type.large.copy(fontFeatureSettings = "tnum"))
            Icon(painterResource(R.drawable.ic_forward), contentDescription = null)
        }
    }
}
