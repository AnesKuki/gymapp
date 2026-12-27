package io.github.aneskuki.gymapp.backup

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.ui.DeleteButton
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.Panel
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SkeletonLine
import io.github.aneskuki.gymapp.ui.Value
import io.github.aneskuki.gymapp.ui.countUp
import io.github.aneskuki.gymapp.ui.crossfade
import io.github.aneskuki.gymapp.ui.day
import io.github.aneskuki.gymapp.ui.dayText
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import java.time.LocalDate

/** Alles in eine Datei sichern und von dort zurückholen. Ohne [canSave] nur zurückholen, dann ist die App noch leer. */
@Composable
fun BackupScreen(canSave: Boolean, onRestored: () -> Unit, onBack: () -> Unit) {
    val application = LocalContext.current.applicationContext as GymApplication
    val backups = viewModel { BackupViewModel(application.backups, application.contentResolver) }
    val state = backups.state.collectAsState().value
    val haptics = LocalHapticFeedback.current
    val saver = rememberLauncherForActivityResult(CreateDocument("application/gzip")) { if (it != null) backups.save(it) }
    // Manche Dateimanager kennen den Typ der Datei nicht mehr, deshalb ist jede wählbar.
    val opener = rememberLauncherForActivityResult(OpenDocument()) { if (it != null) backups.open(it) }
    val found = (state as? BackupState.Found)?.backup
    fun back() = if (found != null) backups.reset() else onBack()
    BackHandler { back() }

    FormPage(
        title = stringResource(R.string.backup),
        onBack = ::back,
        scene = Photo.BACKUP,
        buttons = {
            AnimatedContent(found, transitionSpec = { crossfade() }) { shown ->
                Column {
                    if (shown != null) {
                        val restore = {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            backups.restore(shown, onRestored)
                        }
                        // In der leeren App gibt es nichts zu verlieren, also auch keine Rückfrage.
                        if (canSave) DeleteButton(stringResource(R.string.backup_replace), stringResource(R.string.backup_replace_sure), restore) else MainButton(stringResource(R.string.backup_restore), restore)
                        SecondButton(stringResource(R.string.cancel), backups::reset)
                    } else {
                        if (canSave) MainButton(stringResource(R.string.backup_save)) { if (state != BackupState.Working) saver.launch("gym-backup-${LocalDate.now()}.json.gz") }
                        val open = { if (state != BackupState.Working) opener.launch(arrayOf("*/*")) }
                        if (canSave) SecondButton(stringResource(R.string.backup_open), open) else MainButton(stringResource(R.string.backup_open), open)
                    }
                }
            }
        },
    ) {
        AnimatedContent(state, transitionSpec = { crossfade() }) { shown ->
            Column {
                when (shown) {
                    is BackupState.Found -> {
                        FoundPanel(shown.backup)
                        if (canSave) Note(stringResource(R.string.backup_replace_note))
                    }
                    else -> {
                        Status(shown)
                        if (canSave) {
                            Note(stringResource(R.string.backup_intro))
                            MarkedLabel(stringResource(R.string.backup_health_title), Modifier.padding(top = 24.dp))
                            Text(stringResource(R.string.backup_health_text), Modifier.padding(top = 4.dp), LocalContentColor.current, style = AppTheme.current.type.body)
                        } else {
                            Note(stringResource(R.string.backup_restore_intro))
                        }
                    }
                }
            }
        }
    }
}

/** Was gerade passiert oder zuletzt herauskam. */
@Composable
private fun Status(state: BackupState) {
    val theme = AppTheme.current
    val text = when (state) {
        BackupState.Saved -> R.string.backup_saved
        BackupState.Restored -> R.string.backup_restored
        is BackupState.Failed -> state.text
        else -> null
    }
    if (state == BackupState.Working) SkeletonLine(200.dp, 22.dp, Modifier.padding(top = 20.dp))
    if (text != null) {
        Text(
            text = stringResource(text),
            modifier = Modifier.padding(top = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
            color = if (state is BackupState.Failed) theme.colors.error else LocalContentColor.current,
            style = theme.type.large,
        )
    }
}

@Composable
private fun FoundPanel(backup: Backup) {
    Panel {
        Text(stringResource(R.string.backup_from, dayText(backup.createdAt.day())), Modifier.padding(top = 20.dp), LocalContentColor.current, style = AppTheme.current.type.large)
        Row(Modifier.padding(top = 20.dp, bottom = 24.dp), Arrangement.spacedBy(16.dp)) {
            val counts = listOf(R.string.backup_trainings to backup.trainings, R.string.plans to backup.plans, R.string.gyms to backup.gyms)
            counts.forEach { (label, count) -> Value(stringResource(label), numberText(countUp(count)), Modifier.weight(1f), isOneLine = true) }
        }
    }
}
