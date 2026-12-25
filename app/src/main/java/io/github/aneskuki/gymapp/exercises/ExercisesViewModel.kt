package io.github.aneskuki.gymapp.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aneskuki.gymapp.data.OwnExercise
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Lädt die Übungen, sobald sie das erste Mal gebraucht werden, und behält sie dann. */
class ExercisesViewModel(private val repository: ExerciseRepository, isGerman: Boolean) : ViewModel() {
    /** `null`, solange die Übungen noch laden. */
    val catalog = repository.exercises
        .map { ExerciseCatalog(it, isGerman) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun save(exercise: OwnExercise) {
        viewModelScope.launch { repository.save(exercise) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repository.delete(id) }
    }
}
