package io.github.aneskuki.gymapp.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.domain.food.Serving
import io.github.aneskuki.gymapp.domain.report.FoodDay
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** [Serving] in der Form, die Room speichern kann. */
data class SavedServing(
    val foodId: String,
    val name: String,
    @Embedded val per100: Nutrients,
    val portionGrams: Double,
    val grams: Double,
    val isPortions: Boolean,
) {
    @Ignore
    constructor(serving: Serving) : this(serving.foodId, serving.name, serving.per100, serving.portionGrams, serving.grams, serving.isPortions)

    fun toServing() = Serving(foodId, name, per100, portionGrams, grams, isPortions)
}

/** Einmal gegessen. */
@Entity(tableName = "food_entry", indices = [Index("day"), Index("foodId")])
data class FoodEntry(
    @PrimaryKey val id: String,
    val day: LocalDate,
    val meal: MealTime,
    @Embedded val saved: SavedServing,
    val addedAt: Instant,
    /** Von einem Foto geschätzt. */
    @ColumnInfo(defaultValue = "0") val isEstimate: Boolean = false,
) {
    @Ignore
    constructor(id: String, day: LocalDate, meal: MealTime, serving: Serving, addedAt: Instant, isEstimate: Boolean = false) :
        this(id, day, meal, SavedServing(serving), addedAt, isEstimate)

    val serving get() = saved.toServing()
}

/** Selbst angelegt oder gescannt. Gescannte haben als [id] ihren Barcode, siehe [barcodeId]. */
@Entity(tableName = "own_food")
data class OwnFood(
    @PrimaryKey val id: String,
    val name: String,
    @Embedded val per100: Nutrients,
    val portionGrams: Double,
    /** Die Werte kommen von Open Food Facts. */
    val isScanned: Boolean = false,
)

fun barcodeId(barcode: String) = "ean$barcode"

/** Auch für mitgelieferte Lebensmittel und Mahlzeiten. */
@Entity(tableName = "favorite_food")
data class FavoriteFood(@PrimaryKey val foodId: String)

@Entity(tableName = "meal")
data class MealRow(@PrimaryKey val id: String, val name: String)

@Entity(
    tableName = "ingredient",
    foreignKeys = [ForeignKey(entity = MealRow::class, parentColumns = ["id"], childColumns = ["mealId"], onDelete = ForeignKey.CASCADE)],
)
data class IngredientRow(
    @PrimaryKey val id: String,
    @ColumnInfo(index = true) val mealId: String,
    val position: Int,
    @Embedded val saved: SavedServing,
)

data class MealWithIngredients(
    @Embedded val meal: MealRow,
    @Relation(parentColumn = "id", entityColumn = "mealId") val ingredients: List<IngredientRow>,
)

@Dao
interface FoodDao {
    @Query("SELECT * FROM food_entry WHERE day = :day ORDER BY addedAt")
    fun on(day: LocalDate): Flow<List<FoodEntry>>

    /** Jedes Lebensmittel einmal, so wie es zuletzt eingetragen wurde. Schätzungen gehören zu keinem Lebensmittel. */
    @Query("SELECT * FROM food_entry AS entry WHERE isEstimate = 0 AND NOT EXISTS (SELECT 1 FROM food_entry WHERE foodId = entry.foodId AND (addedAt > entry.addedAt OR (addedAt = entry.addedAt AND id > entry.id))) ORDER BY addedAt DESC LIMIT 20")
    fun latest(): Flow<List<FoodEntry>>

    /** Kalorien und Protein je Tag, der älteste zuerst. */
    @Query("SELECT day, SUM(kcal * grams) / 100 AS kcal, SUM(protein * grams) / 100 AS protein FROM food_entry GROUP BY day ORDER BY day")
    fun days(): Flow<List<FoodDay>>

    @Query("SELECT * FROM food_entry")
    suspend fun all(): List<FoodEntry>

    @Upsert
    suspend fun save(entry: FoodEntry)

    @Query("DELETE FROM food_entry WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM own_food")
    fun ownFoods(): Flow<List<OwnFood>>

    @Query("SELECT * FROM own_food WHERE id = :id")
    suspend fun ownFood(id: String): OwnFood?

    /** Neue Werte gelten auch in Mahlzeiten. Was schon gegessen ist, bleibt, wie es war. */
    @Transaction
    suspend fun save(food: OwnFood) {
        saveOnly(food)
        updateIngredients(food.id, food.name, food.per100.kcal, food.per100.protein, food.per100.carbs, food.per100.fat, food.portionGrams)
    }

    @Upsert
    suspend fun saveOnly(food: OwnFood)

    @Query("UPDATE ingredient SET name = :name, kcal = :kcal, protein = :protein, carbs = :carbs, fat = :fat, portionGrams = :portionGrams WHERE foodId = :foodId")
    suspend fun updateIngredients(foodId: String, name: String, kcal: Double, protein: Double, carbs: Double, fat: Double, portionGrams: Double)

    @Transaction
    suspend fun deleteOwnFood(id: String) {
        deleteOnlyOwnFood(id)
        removeFavorite(id)
    }

    @Query("DELETE FROM own_food WHERE id = :id")
    suspend fun deleteOnlyOwnFood(id: String)

    @Query("SELECT foodId FROM favorite_food")
    fun favorites(): Flow<List<String>>

    @Upsert
    suspend fun saveFavorite(food: FavoriteFood)

    @Query("DELETE FROM favorite_food WHERE foodId = :foodId")
    suspend fun removeFavorite(foodId: String)

    @Transaction
    @Query("SELECT * FROM meal")
    fun meals(): Flow<List<MealWithIngredients>>

    @Transaction
    @Query("SELECT * FROM meal WHERE id = :id")
    suspend fun meal(id: String): MealWithIngredients?

    /** Zutaten, die in [new] fehlen, verschwinden. */
    @Transaction
    suspend fun save(new: MealWithIngredients) {
        save(new.meal)
        deleteOtherIngredients(new.meal.id, new.ingredients.map { it.id })
        save(new.ingredients)
    }

    @Upsert
    suspend fun save(meal: MealRow)

    @Upsert
    suspend fun save(ingredients: List<IngredientRow>)

    @Query("DELETE FROM ingredient WHERE mealId = :mealId AND id NOT IN (:keep)")
    suspend fun deleteOtherIngredients(mealId: String, keep: List<String>)

    @Transaction
    suspend fun deleteMeal(id: String) {
        deleteOnlyMeal(id)
        removeFavorite(id)
    }

    @Query("DELETE FROM meal WHERE id = :id")
    suspend fun deleteOnlyMeal(id: String)
}
