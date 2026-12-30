package io.github.aneskuki.gymapp.nutrition

import android.content.res.AssetManager
import io.github.aneskuki.gymapp.data.FavoriteFood
import io.github.aneskuki.gymapp.data.FoodDao
import io.github.aneskuki.gymapp.data.FoodEntry
import io.github.aneskuki.gymapp.data.IngredientRow
import io.github.aneskuki.gymapp.data.MealRow
import io.github.aneskuki.gymapp.data.MealWithIngredients
import io.github.aneskuki.gymapp.data.OwnFood
import io.github.aneskuki.gymapp.data.SavedServing
import io.github.aneskuki.gymapp.data.barcodeId
import io.github.aneskuki.gymapp.domain.food.Ingredient
import io.github.aneskuki.gymapp.domain.food.Meal
import io.github.aneskuki.gymapp.domain.food.parseFoods
import java.time.LocalDate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Tagebuch, Lebensmittel und Mahlzeiten. Die mitgelieferten Lebensmittel baut `tools/import-bls.py`. */
class FoodRepository(private val assets: AssetManager, private val dao: FoodDao, private val products: OpenFoodFactsClient) {
    val foods by lazy { parseFoods(assets.open("foods.tsv").bufferedReader().use { it.readLines() }) }

    val latest = dao.latest()
    val days = dao.days()
    val ownFoods = dao.ownFoods()
    val favorites = dao.favorites().map { it.toSet() }
    val meals = dao.meals().map { meals -> meals.map { it.toMeal() } }

    private val writing = Mutex()

    fun on(day: LocalDate) = dao.on(day)

    suspend fun save(entry: FoodEntry) = dao.save(entry)

    suspend fun delete(id: String) = dao.delete(id)

    suspend fun save(food: OwnFood) = dao.save(food)

    suspend fun deleteOwnFood(id: String) = dao.deleteOwnFood(id)

    suspend fun setFavorite(foodId: String, isFavorite: Boolean) = if (isFavorite) dao.saveFavorite(FavoriteFood(foodId)) else dao.removeFavorite(foodId)

    /** Einmal Gescanntes kommt vom Handy, erst danach wird im Internet gefragt. */
    suspend fun lookUp(barcode: String, isGerman: Boolean): ScanResult {
        dao.ownFood(barcodeId(barcode))?.let { return ScanResult.Found(it) }
        return products.find(barcode, isGerman).also { if (it is ScanResult.Found) dao.save(it.food) }
    }

    /**
     * Geändert wird der gespeicherte Stand, gibt es [meal] noch nicht, wird sie dabei angelegt.
     * Ohne Zutaten gibt es keine Mahlzeit, mit der letzten verschwindet sie also.
     */
    suspend fun change(meal: Meal, change: (Meal) -> Meal) = writing.withLock {
        val new = change(dao.meal(meal.id)?.toMeal() ?: meal)
        if (new.ingredients.isEmpty()) dao.deleteMeal(new.id) else dao.save(new.toRows())
    }

    suspend fun deleteMeal(id: String) = writing.withLock { dao.deleteMeal(id) }
}

private fun MealWithIngredients.toMeal() = Meal(meal.id, meal.name, ingredients.sortedBy { it.position }.map { Ingredient(it.id, it.saved.toServing()) })

private fun Meal.toRows() = MealWithIngredients(MealRow(id, name), ingredients.mapIndexed { position, it -> IngredientRow(it.id, id, position, SavedServing(it.serving)) })
