package io.github.aneskuki.gymapp.data

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.domain.food.Nutrients
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** Einmal gegessen. Name und Werte stehen mit drin, damit alte Tage bleiben, wie sie waren, auch wenn sich die Lebensmittel ändern. */
@Entity(tableName = "food_entry", indices = [Index("day"), Index("foodId")])
data class FoodEntry(
    @PrimaryKey val id: String,
    val day: LocalDate,
    val meal: MealTime,
    val foodId: String,
    val name: String,
    @Embedded val per100: Nutrients,
    val portionGrams: Double,
    val grams: Double,
    /** In Portionen eingetragen statt in Gramm. */
    val isPortions: Boolean,
    val addedAt: Instant,
) {
    val nutrients get() = per100 * (grams / 100)
}

@Dao
interface FoodDao {
    @Query("SELECT * FROM food_entry WHERE day = :day ORDER BY addedAt")
    fun on(day: LocalDate): Flow<List<FoodEntry>>

    /** Jedes Lebensmittel einmal, so wie es zuletzt eingetragen wurde. */
    @Query("SELECT * FROM food_entry AS entry WHERE NOT EXISTS (SELECT 1 FROM food_entry WHERE foodId = entry.foodId AND (addedAt > entry.addedAt OR (addedAt = entry.addedAt AND id > entry.id))) ORDER BY addedAt DESC LIMIT 20")
    fun latest(): Flow<List<FoodEntry>>

    @Query("SELECT * FROM food_entry")
    suspend fun all(): List<FoodEntry>

    @Upsert
    suspend fun save(entry: FoodEntry)

    @Query("DELETE FROM food_entry WHERE id = :id")
    suspend fun delete(id: String)
}
