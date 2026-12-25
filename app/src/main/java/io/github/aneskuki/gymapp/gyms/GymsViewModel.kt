package io.github.aneskuki.gymapp.gyms

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aneskuki.gymapp.data.Gym
import io.github.aneskuki.gymapp.data.GymDao
import io.github.aneskuki.gymapp.data.GymDevice
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Speichert jede Änderung an den Studios sofort. */
class GymsViewModel(private val dao: GymDao) : ViewModel() {
    /** `null`, solange die Datenbank noch lädt. */
    val gyms = dao.all().stateIn(viewModelScope, SharingStarted.Lazily, null)

    /** Hält beim schnellen Tippen die Reihenfolge ein, damit die letzte Änderung gilt. */
    private val writing = Mutex()

    /** Legt das Studio auch an, falls es noch neu ist. */
    fun save(gym: Gym, devices: List<GymDevice>) = write { dao.save(gym, devices) }

    fun delete(gym: Gym) = write { dao.delete(gym) }

    fun delete(device: GymDevice) = write { dao.delete(device) }

    private fun write(change: suspend () -> Unit) {
        viewModelScope.launch { writing.withLock { change() } }
    }
}
