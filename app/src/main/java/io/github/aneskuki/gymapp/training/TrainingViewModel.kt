package io.github.aneskuki.gymapp.training

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.plan.newId
import io.github.aneskuki.gymapp.domain.progress.HistoryKey
import io.github.aneskuki.gymapp.domain.progress.Record
import io.github.aneskuki.gymapp.domain.progress.historyKey
import io.github.aneskuki.gymapp.domain.progress.of
import io.github.aneskuki.gymapp.domain.progress.recordOf
import io.github.aneskuki.gymapp.domain.training.TrainedExercise
import io.github.aneskuki.gymapp.domain.training.Training
import java.time.Instant
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Speichert jede Änderung am laufenden Training sofort. */
class TrainingViewModel(private val repository: TrainingRepository, restAlarm: RestAlarm) : ViewModel() {
    val running = repository.running.stateIn(viewModelScope, SharingStarted.Lazily, null)
    val latest = repository.latest.stateIn(viewModelScope, SharingStarted.Lazily, null)
    val finished = repository.finished.stateIn(viewModelScope, SharingStarted.Lazily, null)
    val trained = repository.trained.stateIn(viewModelScope, SharingStarted.Lazily, null)
    val histories = repository.histories.stateIn(viewModelScope, SharingStarted.Lazily, null)

    /** Die Übung, die gerade auf dem Bildschirm steht. Nach einem Neustart sagt [Training.current], wo es weitergeht. */
    var shownId by mutableStateOf<String?>(null)

    // Hängt an der Datenbank und nicht an der Oberfläche, sonst fehlt der Wecker, wenn der Bildschirm gleich nach dem Satz ausgeht.
    init {
        viewModelScope.launch { repository.running.map { it?.restEndsAt }.distinctUntilChanged().collect(restAlarm::set) }
    }

    fun training(id: String) = repository.training(id)

    fun history(exerciseId: String) = repository.history(exerciseId)

    /** Was in [training] besser war als je zuvor, in der Reihenfolge der Übungen. */
    suspend fun records(training: Training, catalog: ExerciseCatalog): List<Record> =
        training.exercises.filter { it.sets.isNotEmpty() }.map { it.exerciseId }.distinct().mapNotNull { id ->
            val sessions = history(id).first().of(catalog[id]?.historyKey(training.gymId) ?: HistoryKey(id))
            val new = sessions.find { it.trainingId == training.id } ?: return@mapNotNull null
            recordOf(id, new, sessions.filter { it.startedAt < new.startedAt })
        }

    fun start(training: Training) {
        shownId = null
        write { repository.start(training) }
    }

    fun change(training: Training, change: (Training) -> Training) = write { repository.change(training.id, change) }

    /** Zeigt danach gleich die neue Übung. */
    fun swap(training: Training, old: TrainedExercise, exerciseId: String) {
        val id = newId()
        change(training) { it.swapped(old.id, exerciseId, id) }
        shownId = id
    }

    fun end(training: Training) = write { repository.end(training.id, Instant.now()) }

    fun resume(training: Training) = write { repository.resume(training.id) }

    fun delete(training: Training) = write { repository.delete(training.id) }

    private fun write(action: suspend () -> Unit) {
        viewModelScope.launch { action() }
    }
}
