package io.github.aneskuki.gymapp.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.FinishedRow
import io.github.aneskuki.gymapp.data.WatchWorkout
import io.github.aneskuki.gymapp.ui.IconAction
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.bouncyScroll
import io.github.aneskuki.gymapp.ui.rememberBounce
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import java.time.DayOfWeek
import java.time.LocalDate

/** Der Tab „Verlauf“: oben der Monat, darunter auf der dunklen Tafel [content]. */
@Composable
fun CalendarScreen(
    trainings: List<FinishedRow>,
    /** Was die Uhr aufgezeichnet hat, ohne die eigenen Trainings. */
    moved: List<WatchWorkout>,
    goal: Int,
    planned: Set<DayOfWeek>,
    onOpen: (FinishedRow) -> Unit,
    onOpenMoved: (LocalDate) -> Unit,
    onOpenSettings: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val theme = AppTheme.current
    BoxWithConstraints(Modifier.fillMaxSize().then(theme.pageBackground)) {
        // Zieht man die Seite unten weiter, geht die Tafel weiter.
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(maxHeight / 3).background(theme.colors.panel))
        Column(Modifier.fillMaxSize().bouncyScroll(rememberScrollState(), rememberBounce())) {
            Column(Modifier.fillMaxWidth().then(theme.pageBackground).statusBarsPadding().padding(bottom = 24.dp)) {
                HeatCalendar(trainings, moved, goal, planned, onOpen, onOpenMoved) { IconAction(R.drawable.ic_settings, stringResource(R.string.settings), onOpenSettings) }
            }
            CompositionLocalProvider(LocalContentColor provides theme.colors.onPanel) {
                Column(Modifier.fillMaxWidth().background(theme.colors.panel).padding(horizontal = PageMargin, vertical = 8.dp), content = content)
            }
        }
    }
}
