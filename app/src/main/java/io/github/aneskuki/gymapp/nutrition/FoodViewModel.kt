package io.github.aneskuki.gymapp.nutrition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aneskuki.gymapp.data.FoodEntry
import io.github.aneskuki.gymapp.domain.food.FoodCatalog
import io.github.aneskuki.gymapp.domain.food.Food
import io.github.aneskuki.gymapp.domain.food.MealTime
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Ein Tag im Tagebuch. */
data class DayLog(val day: LocalDate, val entries: List<FoodEntry>)

class FoodViewModel(private val repository: FoodRepository, private val isGerman: Boolean) : ViewModel() {
    private var today = LocalDate.now()
    private val day = MutableStateFlow(today)

    /** Der gezeigte Tag. Beim Blättern bleibt der alte stehen, bis der neue geladen ist. `null` nur ganz am Anfang. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val log = day.flatMapLatest { shown -> repository.on(shown).map { DayLog(shown, it) } }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** `null`, solange die Lebensmittel noch laden. Das beginnt erst, wenn sie gebraucht werden. */
    val catalog = flow { emit(FoodCatalog(repository.foods, isGerman)) }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.Lazily, null)

    val latest = repository.latest.stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun show(shown: LocalDate) {
        day.value = shown
    }

    /** Lag die App über Nacht offen, geht es mit dem neuen Tag weiter. */
    fun refreshToday() {
        val now = LocalDate.now()
        if (day.value == today) day.value = now
        today = now
    }

    /** Ein Vorschlag zum Eintragen am gezeigten Tag, mit der Menge vom letzten Mal, sonst mit einer Portion. */
    fun draft(food: Food, meal: MealTime): FoodEntry {
        val last = latest.value?.find { it.foodId == food.id }
        return FoodEntry(
            id = UUID.randomUUID().toString(),
            day = day.value,
            meal = meal,
            foodId = food.id,
            name = food.name(isGerman),
            per100 = food.per100,
            portionGrams = food.portionGrams,
            grams = last?.grams ?: food.portionGrams,
            isPortions = last?.isPortions ?: true,
            addedAt = Instant.now(),
        )
    }

    fun save(entry: FoodEntry) {
        viewModelScope.launch { repository.save(entry) }
    }

    fun delete(id: String) {
        viewModelScope.launch { repository.delete(id) }
    }
}
