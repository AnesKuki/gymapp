package io.github.aneskuki.gymapp.progress

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.TrainedCount
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.training.bodyOf
import io.github.aneskuki.gymapp.training.nameOf
import io.github.aneskuki.gymapp.ui.Figure
import io.github.aneskuki.gymapp.ui.ListPage
import io.github.aneskuki.gymapp.ui.MuscleThumb
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.day
import io.github.aneskuki.gymapp.ui.dayText
import io.github.aneskuki.gymapp.ui.rememberFigure
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Body
import io.github.aneskuki.gymapp.ui.theme.Photo

/** Alle Übungen, die es schon einmal gab, die zuletzt trainierten zuerst. */
@Composable
fun TrainedListScreen(trained: List<TrainedCount>, catalog: ExerciseCatalog, onOpen: (String) -> Unit, onBack: () -> Unit) {
    val figure = rememberFigure()
    ListPage(stringResource(R.string.exercises), onBack, Photo.PROGRESS, buttons = {}) { row ->
        itemsIndexed(trained, key = { _, it -> it.exerciseId }) { place, it ->
            PastRow(
                title = catalog.nameOf(it.exerciseId),
                text = pluralStringResource(R.plurals.trained_summary, it.trainings, it.trainings, dayText(it.latestAt.day())),
                // Weiter unten liegt beim Öffnen nichts im Bild.
                modifier = if (place < 8) row.riseIn(place) else row,
                figure = figure,
                body = catalog.bodyOf(it.exerciseId),
            ) { onOpen(it.exerciseId) }
        }
    }
}

/** Zeile im Verlauf, die eine andere Seite öffnet. Mit [figure] steht der Muskel daneben. */
@Composable
fun PastRow(title: String, text: String, modifier: Modifier = Modifier, figure: Figure? = null, body: Body = Body(emptySet()), onClick: () -> Unit) {
    val theme = AppTheme.current
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 72.dp).padding(vertical = 8.dp),
            Arrangement.spacedBy(14.dp),
            Alignment.CenterVertically,
        ) {
            if (figure != null) MuscleThumb(figure, body, 64.dp)
            Column(Modifier.weight(1f)) {
                Text(title, color = theme.colors.onBackground, style = theme.type.section)
                SmallText(text, Modifier.padding(top = 2.dp))
            }
            Icon(painterResource(R.drawable.ic_forward), contentDescription = null, tint = theme.colors.accent)
        }
        HorizontalDivider(color = theme.colors.line)
    }
}
