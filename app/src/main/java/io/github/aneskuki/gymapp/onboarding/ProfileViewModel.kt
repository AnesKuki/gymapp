package io.github.aneskuki.gymapp.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aneskuki.gymapp.data.ProfileDao
import io.github.aneskuki.gymapp.data.SavedProfile
import io.github.aneskuki.gymapp.domain.profile.OnboardingStep
import io.github.aneskuki.gymapp.domain.profile.Profile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Hält das Profil und speichert jede Änderung sofort, damit ein Abbruch nichts verliert. */
class ProfileViewModel(private val dao: ProfileDao) : ViewModel() {
    private val saved = MutableStateFlow<SavedProfile?>(null)

    /** `null`, solange die Datenbank noch lädt. */
    val state = saved.asStateFlow()

    init {
        viewModelScope.launch {
            saved.value = dao.load() ?: SavedProfile()
            // Ein einziger Sammler, damit die letzte Änderung auch als letzte gespeichert wird.
            saved.filterNotNull().collect(dao::save)
        }
    }

    /** Nach dem Wiederherstellen eines Backups steht in der Datenbank ein anderes Profil. */
    fun reload() {
        viewModelScope.launch { saved.value = dao.load() ?: SavedProfile() }
    }

    fun change(profile: Profile) = saved.update { it?.copy(profile = profile) }

    /** Ohne [step] ist das Onboarding fertig. */
    fun open(step: OnboardingStep?) = saved.update { it?.copy(openStep = step) }
}
