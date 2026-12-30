package io.github.aneskuki.gymapp.domain.food

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Prüft die Suche mit den echten Daten, damit auch ein neuer Import auffällt. */
class FoodCatalogTest {
    private val foods = parseFoods(File("../app/src/main/assets/foods.tsv").useLines { it.toList() })
    private val german = FoodCatalog(foods, isGerman = true)
    private val english = FoodCatalog(foods, isGerman = false)

    private fun first(text: String) = german.find(text).first().german

    @Test
    fun `everyday words find the everyday food first`() {
        val expected = mapOf(
            "Haferflocken" to "Haferflocken", "hafer flocken" to "Haferflocken", "ei" to "Ei", "Eier" to "Ei", "Milch" to "Milch 1,5 %", "banane" to "Banane",
            "bananen" to "Banane", "Apfel" to "Apfel", "äpfel" to "Apfel", "skyr" to "Skyr", "quark" to "Magerquark", "hähnchenbrust" to "Hähnchenbrust, roh",
            "haehnchenbrust gebraten" to "Hähnchenbrust, gebraten ohne Fett", "brokkoli" to "Brokkoli, roh", "Nutella" to "Nuss-Nougat-Creme", "chia" to "Chiasamen",
            "hafermilch" to "Haferdrink", "spaghetti bolognese" to "Nudeln mit Bolognese",
        )
        assertEquals(expected, expected.mapValues { first(it.key) })
    }

    @Test
    fun `both languages work, whatever the app speaks`() {
        assertEquals("Haferflocken", first("rolled oats"))
        assertEquals("Rolled oats", english.find("oats").first().english)
        assertEquals("Rolled oats", english.find("Haferflocken").first().english)
        // Die Quelle nennt das Ei „Chicken egg“, gemeint ist hier aber Fleisch.
        val chicken = english.find("chicken").map { it.english }
        assertTrue(chicken.indexOf("Egg") > chicken.indexOf("Chicken doner kebab"))
        assertEquals("Egg", english.find("eggs").first().english)
    }

    @Test
    fun `the original name still finds a food with a short name`() {
        assertTrue(german.find("Hühnerei roh").any { it.german == "Ei" })
        assertTrue(german.find("Speisequark Magerstufe").any { it.german == "Magerquark" })
    }

    @Test
    fun `own food and meals are found first and have their own lists`() {
        val own = Food("own", "Haferflocken Hausmarke", "Haferflocken Hausmarke", Nutrients(360.0), 50.0, origin = Origin.OWN)
        val scanned = Food("ean1", "Skyr", "Skyr", Nutrients(62.0), 150.0, origin = Origin.SCANNED)
        val meal = Food("meal", "Overnight Oats", "Overnight Oats", Nutrients(120.0), 400.0, origin = Origin.MEAL)
        val all = german + listOf(own, scanned, meal)

        assertEquals(own, all.find("hafer").first())
        assertEquals(meal, all.find("overnight").first())
        assertEquals(scanned, all["ean1"])
        assertEquals(listOf(own) to listOf(meal), all.own to all.meals)
        assertEquals(german.common, all.common)
        assertEquals(emptyList<Food>(), german.own + german.meals)
    }

    @Test
    fun `nonsense and an empty search find nothing`() {
        assertEquals(emptyList<Food>(), german.find("xyzxyz"))
        assertEquals(emptyList<Food>(), german.find("  "))
    }

    @Test
    fun `the values are those of the source`() {
        // Aus der BLS-Tabelle abgelesen: kcal, Protein, Kohlenhydrate, Fett.
        assertEquals(Nutrients(348.0, 13.2, 53.3, 6.7), german["C133000"]?.per100)
        assertEquals(Nutrients(79.0, 1.3, 15.9, 0.4), german["F503100"]?.per100)
        assertEquals(Nutrients(137.0, 30.8, 0.0, 1.6), german["V416182"]?.per100)
        assertEquals(7137, foods.size)
        assertTrue(foods.all { it.portionGrams > 0 && it.german.isNotBlank() && it.english.isNotBlank() })
    }
}
