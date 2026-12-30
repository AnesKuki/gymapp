package io.github.aneskuki.gymapp.domain.food

import io.github.aneskuki.gymapp.domain.exercise.plain
import io.github.aneskuki.gymapp.domain.exercise.withoutEnding

/** Alle mitgelieferten Lebensmittel mit Suche in beiden Sprachen. */
class FoodCatalog(foods: List<Food>, isGerman: Boolean) {
    private class Entry(val food: Food, val name: String, val everything: String) {
        /** Damit „Haferflocken“ auch „Hafer Flocken“ findet. */
        val inOneWord = everything.replace(" ", "")
    }

    private val entries = foods.map { Entry(it, plain(it.name(isGerman)), " " + plain("${it.name(isGerman)} ${it.name(!isGerman)} ${it.synonyms}")) }
    private val byId = foods.associateBy { it.id }

    /** Was viele oft essen. */
    val common = foods.filter { it.isCommon }.sortedBy { plain(it.name(isGerman)) }

    operator fun get(id: String): Food? = byId[id]

    /** Zuerst, was so anfängt, dann was ein passendes Wort hat, dann der Rest. Innerhalb davon Alltägliches und kurze Namen zuerst. */
    fun find(text: String): List<Food> {
        val words = plain(text).split(' ').filter { it.isNotEmpty() }.map(::withoutEnding)
        if (words.isEmpty()) return emptyList()
        return entries
            .filter { entry -> words.all { it in entry.everything || it in entry.inOneWord } }
            .sortedWith(
                compareBy<Entry> { entry -> if (entry.name == plain(text)) 0 else if (words.all { " $it" in entry.everything }) 1 else 2 }
                    .thenBy { !it.food.isCommon }
                    .thenBy { !it.name.startsWith(words.first()) }
                    .thenBy { entry -> words.any { it !in entry.name } }
                    .thenBy { it.name.length },
            )
            .map { it.food }
            .take(MAX_HITS)
    }

    private companion object {
        /** Mehr liest niemand durch, ein Wort mehr hilft schneller. */
        const val MAX_HITS = 80
    }
}

/** Liest `foods.tsv`. Wie die Datei entsteht, steht in `tools/import-bls.py`. */
fun parseFoods(lines: List<String>): List<Food> = lines.map { line ->
    val (id, german, english, kcal, protein) = line.split('\t')
    val (carbs, fat, portion, synonyms) = line.split('\t').drop(5)
    Food(
        id, german, english,
        Nutrients(kcal.toDouble(), protein.toDouble(), carbs.toDouble(), fat.toDouble()),
        portion.toDouble(),
        // Nur Alltägliches hat einen eigenen kurzen Namen, der ursprüngliche steht dann hier.
        isCommon = synonyms.isNotEmpty(),
        synonyms,
    )
}
