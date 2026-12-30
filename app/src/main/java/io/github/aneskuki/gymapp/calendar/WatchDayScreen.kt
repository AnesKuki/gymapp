package io.github.aneskuki.gymapp.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.WatchWorkout
import io.github.aneskuki.gymapp.health.facts
import io.github.aneskuki.gymapp.health.name
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.Panel
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.SubPage
import io.github.aneskuki.gymapp.ui.Value
import io.github.aneskuki.gymapp.ui.dayText
import io.github.aneskuki.gymapp.ui.theme.Photo
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Alles, was die Uhr an einem Tag aufgezeichnet hat. Als Training zählt es nicht. */
@Composable
fun WatchDayScreen(day: LocalDate, workouts: List<WatchWorkout>, onBack: () -> Unit) {
    val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(LocalConfiguration.current.locales[0]).withZone(ZoneId.systemDefault())
    SubPage(dayText(day), onBack, Photo.START) {
        Panel(Modifier.padding(bottom = 8.dp)) {
            workouts.forEach { workout ->
                GroupTitle(workout.name())
                SmallText(stringResource(R.string.time_span, time.format(workout.startedAt), time.format(workout.endedAt)))
                FlowRow(Modifier.padding(top = 16.dp, bottom = 24.dp), Arrangement.spacedBy(28.dp), Arrangement.spacedBy(16.dp)) {
                    workout.facts().forEach { (label, value) -> Value(label, value, Modifier.widthIn(min = 96.dp)) }
                }
            }
        }
        Note(stringResource(R.string.watch_not_counted))
    }
}
