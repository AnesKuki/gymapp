package io.github.aneskuki.gymapp.nutrition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aneskuki.gymapp.data.FoodEntry
import io.github.aneskuki.gymapp.data.OwnFood
import io.github.aneskuki.gymapp.domain.food.Food
import io.github.aneskuki.gymapp.domain.food.FoodCatalog
import io.github.aneskuki.gymapp.domain.food.Meal
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.domain.food.Origin
import io.github.aneskuki.gymapp.domain.food.Serving
import io.github.aneskuki.gymapp.domain.food.suggestServing
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Ein Tag im Tagebuch. */
data class DayLog(val day: LocalDate, val entries: List<FoodEntry>)

class FoodViewModel(private val repository: FoodRepository, private val isGerman: Boolean) : ViewModel() {
    private val today = MutableStateFlow(LocalDate.now())
    private val day = MutableStateFlow(today.value)

    /** Was heute gegessen wurde, egal welchen Tag das Tagebuch gerade zeigt. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val eatenToday = today.flatMapLatest { repository.on(it) }.map { entries -> entries.fold(Nutrients()) { sum, entry -> sum + entry.serving.nutrients } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Nutrients())

    /** Der gezeigte Tag. Beim Blättern bleibt der alte stehen, bis der neue geladen ist. `null` nur ganz am Anfang. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val log = day.flatMapLatest { shown -> repository.on(shown).map { DayLog(shown, it) } }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val days = repository.days.stateIn(viewModelScope, SharingStarted.Lazily, null)

    val meals = repository.meals.stateIn(viewModelScope, SharingStarted.Lazily, null)

    /** Auch mit eigenen Lebensmitteln und Mahlzeiten. `null`, solange sie noch laden. Das beginnt erst, wenn sie gebraucht werden. */
    val catalog = combine(flow { emit(FoodCatalog(repository.foods, isGerman)) }, repository.ownFoods, repository.meals) { bundled, own, meals ->
        bundled + (own.map { it.toFood() } + meals.mapNotNull { it.toFood() })
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.Lazily, null)

    val latest = repository.latest.stateIn(viewModelScope, SharingStarted.Lazily, null)

    val favorites = repository.favorites.stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun show(shown: LocalDate) {
        day.value = shown
    }

    /** Lag die App über Nacht offen, geht es mit dem neuen Tag weiter. */
    fun refreshToday() {
        val now = LocalDate.now()
        if (day.value == today.value) day.value = now
        today.value = now
    }

    fun suggest(food: Food): Serving = suggestServing(food, food.name(isGerman), latest.value?.find { it.serving.foodId == food.id }?.serving)

    /** Trägt am gezeigten Tag ein. */
    fun add(serving: Serving, meal: MealTime, isEstimate: Boolean = false) = save(FoodEntry(UUID.randomUUID().toString(), day.value, meal, serving, Instant.now(), isEstimate))

    fun save(entry: FoodEntry) = write { repository.save(entry) }

    fun delete(id: String) = write { repository.delete(id) }

    suspend fun lookUp(barcode: String) = repository.lookUp(barcode, isGerman)

    fun save(food: OwnFood) = write { repository.save(food) }

    fun deleteOwnFood(id: String) = write { repository.deleteOwnFood(id) }

    fun setFavorite(foodId: String, isFavorite: Boolean) = write { repository.setFavorite(foodId, isFavorite) }

    fun change(meal: Meal, change: (Meal) -> Meal) = write { repository.change(meal, change) }

    fun deleteMeal(id: String) = write { repository.deleteMeal(id) }

    private fun write(action: suspend () -> Unit) {
        viewModelScope.launch { action() }
    }
}

private fun OwnFood.toFood() = Food(id, name, name, per100, portionGrams, origin = if (isScanned) Origin.SCANNED else Origin.OWN)
