package io.github.aneskuki.gymapp.reminders

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.Reminder
import io.github.aneskuki.gymapp.domain.formatClock
import io.github.aneskuki.gymapp.domain.reminder.ReminderKind
import io.github.aneskuki.gymapp.training.MutedNote
import io.github.aneskuki.gymapp.training.rememberMuted
import io.github.aneskuki.gymapp.ui.CheckLinkRow
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.Stepper
import io.github.aneskuki.gymapp.ui.SubPage
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.Photo

private const val STEP = 30
private const val LAST = 24 * 60 - STEP

/** Jede Erinnerung einzeln einschalten und auf eine Uhrzeit legen. Am Anfang sind alle aus. */
@Composable
fun RemindersScreen(reminders: List<Reminder>, onChange: (Reminder) -> Unit, onBack: () -> Unit) {
    var isMuted by rememberMuted()
    val dialog = rememberLauncherForActivityResult(RequestPermission()) { isMuted = !it }
    SubPage(stringResource(R.string.reminders), onBack, Photo.SETTINGS) {
        Note(stringResource(R.string.reminders_note))
        if (isMuted && reminders.any { it.isOn }) MutedNote(stringResource(R.string.reminders_muted), Modifier.padding(top = 12.dp))
        ReminderKind.entries.forEachIndexed { order, kind ->
            val reminder = reminders.find { it.kind == kind } ?: Reminder(kind)
            Column(Modifier.riseIn(order).padding(top = 12.dp)) {
                CheckLinkRow(
                    label = stringResource(kind.label),
                    hint = stringResource(kind.note),
                    bar = null,
                    isChecked = reminder.isOn,
                    onChange = { isOn ->
                        onChange(reminder.copy(isOn = isOn))
                        // Gefragt wird erst, wenn wirklich eine Mitteilung kommen soll.
                        if (isOn && isMuted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) dialog.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    onOpen = null,
                )
                AnimatedVisibility(reminder.isOn, enter = expandVertically(Motion.page()) + fadeIn(Motion.page()), exit = shrinkVertically(Motion.page()) + fadeOut(Motion.quick())) {
                    Stepper(
                        label = stringResource(R.string.reminder_time),
                        // Stunden und Minuten, geschrieben wie Minuten und Sekunden.
                        value = formatClock(reminder.minuteOfDay),
                        lessLabel = stringResource(R.string.reminder_earlier),
                        moreLabel = stringResource(R.string.reminder_later),
                        onLess = { onChange(reminder.copy(minuteOfDay = (reminder.minuteOfDay - STEP).coerceAtLeast(0))) },
                        onMore = { onChange(reminder.copy(minuteOfDay = (reminder.minuteOfDay + STEP).coerceAtMost(LAST))) },
                    )
                }
            }
        }
    }
}

private val ReminderKind.label
    get() = when (this) {
        ReminderKind.TRAINING -> R.string.tab_training
        ReminderKind.FOOD -> R.string.tab_food
        ReminderKind.REPORT -> R.string.reminder_report
    }

private val ReminderKind.note
    get() = when (this) {
        ReminderKind.TRAINING -> R.string.reminder_training_note
        ReminderKind.FOOD -> R.string.reminder_food_note
        ReminderKind.REPORT -> R.string.reminder_report_note
    }
