package io.github.aneskuki.gymapp.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HealthViewModel(private val repository: HealthRepository) : ViewModel() {
    /** `null`, solange die Datenbank noch lädt. */
    val values = repository.values.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val workouts = repository.workouts.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val syncs = repository.syncs.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val state = repository.state

    fun permissions() = repository.permissions()

    fun sync(everything: Boolean = false) {
        viewModelScope.launch { repository.sync(everything) }
    }

    fun saveWeight(day: LocalDate, kilograms: Double) {
        viewModelScope.launch { repository.saveWeight(day, kilograms) }
    }

    fun deleteWeight(day: LocalDate) {
        viewModelScope.launch { repository.deleteWeight(day) }
    }
}
