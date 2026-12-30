package io.github.aneskuki.gymapp.domain.food

import io.github.aneskuki.gymapp.domain.exercise.plain
import io.github.aneskuki.gymapp.domain.exercise.withoutEnding

/** Alle Lebensmittel mit Suche in beiden Sprachen. */
class FoodCatalog private constructor(private val isGerman: Boolean, private val entries: List<Entry>) {
    constructor(foods: List<Food>, isGerman: Boolean) : this(isGerman, foods.map { Entry(it, isGerman) })

    private class Entry(val food: Food, isGerman: Boolean) {
        val name = plain(food.name(isGerman))
        val everything = " " + plain("${food.name(isGerman)} ${food.name(!isGerman)} ${food.synonyms}")

        /** Damit „Haferflocken“ auch „Hafer Flocken“ findet. */
        val inOneWord = everything.replace(" ", "")
    }

    private val byId = entries.associate { it.food.id to it.food }

    /** Was viele oft essen. */
    val common = sorted { it.isCommon }

    /** Selbst angelegt, ohne gescannte Produkte. */
    val own = sorted { it.origin == Origin.OWN }

    val meals = sorted { it.origin == Origin.MEAL }

    private fun sorted(isIn: (Food) -> Boolean) = entries.filter { isIn(it.food) }.sortedBy { it.name }.map { it.food }

    /** Mit eigenen Lebensmitteln und Mahlzeiten dazu. */
    operator fun plus(more: List<Food>) = FoodCatalog(isGerman, entries + more.map { Entry(it, isGerman) })

    operator fun get(id: String): Food? = byId[id]

    /** Zuerst, was so anfängt, dann was ein passendes Wort hat, dann der Rest. Innerhalb davon Eigenes, dann Alltägliches und kurze Namen zuerst. */
    fun find(text: String): List<Food> {
        val words = plain(text).split(' ').filter { it.isNotEmpty() }.map(::withoutEnding)
        if (words.isEmpty()) return emptyList()
        return entries
            .filter { entry -> words.all { it in entry.everything || it in entry.inOneWord } }
            .sortedWith(
                compareBy<Entry> { entry -> if (entry.name == plain(text)) 0 else if (words.all { " $it" in entry.everything }) 1 else 2 }
                    .thenBy { it.food.origin == Origin.BUNDLED }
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
