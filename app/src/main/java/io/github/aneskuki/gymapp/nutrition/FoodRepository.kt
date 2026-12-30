package io.github.aneskuki.gymapp.nutrition

import android.content.res.AssetManager
import io.github.aneskuki.gymapp.data.FoodDao
import io.github.aneskuki.gymapp.data.FoodEntry
import io.github.aneskuki.gymapp.domain.food.parseFoods
import java.time.LocalDate

/** Tagebuch und Lebensmittel. Die mitgelieferten baut `tools/import-bls.py`. */
class FoodRepository(private val assets: AssetManager, private val dao: FoodDao) {
    val foods by lazy { parseFoods(assets.open("foods.tsv").bufferedReader().use { it.readLines() }) }

    val latest = dao.latest()

    fun on(day: LocalDate) = dao.on(day)

    suspend fun save(entry: FoodEntry) = dao.save(entry)

    suspend fun delete(id: String) = dao.delete(id)
}
