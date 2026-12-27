package io.github.aneskuki.gymapp.backup

import android.content.ContentResolver
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aneskuki.gymapp.R
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface BackupState {
    data object Ready : BackupState
    data object Working : BackupState
    data object Saved : BackupState

    /** Gelesen und in Ordnung, aber noch nicht übernommen. */
    data class Found(val backup: Backup) : BackupState
    data object Restored : BackupState
    data class Failed(@param:StringRes val text: Int) : BackupState
}

class BackupViewModel(private val service: BackupService, private val files: ContentResolver) : ViewModel() {
    private val current = MutableStateFlow<BackupState>(BackupState.Ready)
    val state = current.asStateFlow()

    fun save(target: Uri) = work(R.string.backup_save_failed) {
        // Erst wenn alles gepackt ist, wird die Datei angefasst.
        val content = service.create()
        withContext(Dispatchers.IO) { (files.openOutputStream(target, "wt") ?: throw IOException("Kein Ziel")).use { it.write(content) } }
        BackupState.Saved
    }

    fun open(source: Uri) = work(R.string.backup_open_failed) {
        val content = withContext(Dispatchers.IO) {
            (files.openInputStream(source) ?: throw IOException("Keine Quelle")).use { it.readAtMost(BackupService.MAX_BYTES) }
        }
        BackupState.Found(service.read(content))
    }

    /** Danach muss [onRestored] alles neu laden, was nicht von allein auf die Datenbank hört. */
    fun restore(backup: Backup, onRestored: () -> Unit) = work(R.string.backup_restore_failed) {
        // Wer die Seite jetzt verlässt, hätte sonst die neuen Daten, aber noch das alte Profil im Speicher.
        withContext(NonCancellable) {
            service.restore(backup)
            onRestored()
        }
        BackupState.Restored
    }

    fun reset() {
        current.value = BackupState.Ready
    }

    private fun work(@StringRes failed: Int, action: suspend () -> BackupState) {
        current.value = BackupState.Working
        viewModelScope.launch {
            current.value = try {
                action()
            } catch (e: BackupException) {
                BackupState.Failed(
                    when (e.problem) {
                        BackupProblem.NOT_A_BACKUP -> R.string.backup_unknown
                        BackupProblem.DAMAGED -> R.string.backup_damaged
                        BackupProblem.TOO_NEW -> R.string.backup_too_new
                    },
                )
            } catch (_: IOException) {
                BackupState.Failed(failed)
            } catch (_: SecurityException) {
                BackupState.Failed(failed)
            } catch (_: android.database.SQLException) {
                BackupState.Failed(failed)
            }
        }
    }

    /** Eine Datei, die so groß ist, kann kein Backup sein. Dann reicht der Anfang, um das zu merken. */
    private fun java.io.InputStream.readAtMost(limit: Int): ByteArray {
        val content = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (content.size() < limit) {
            val count = read(buffer)
            if (count < 0) break
            content.write(buffer, 0, count)
        }
        return content.toByteArray()
    }
}
