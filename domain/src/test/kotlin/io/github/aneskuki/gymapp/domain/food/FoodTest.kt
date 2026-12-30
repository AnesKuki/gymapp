package io.github.aneskuki.gymapp.domain.food

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodTest {
    @Test
    fun `nutrients scale with the amount and add up`() {
        val oats = Nutrients(348.0, 13.0, 56.0, 7.0) * .5
        assertEquals(Nutrients(174.0, 6.5, 28.0, 3.5), oats)
        assertEquals(Nutrients(184.0, 7.5, 30.0, 6.5), oats + Nutrients(10.0, 1.0, 2.0, 3.0))
    }

    @Test
    fun `grams step finely when small, portions by halves`() {
        fun more(amount: Double) = stepAmount(amount, isMore = true, isPortions = false)
        fun less(amount: Double) = stepAmount(amount, isMore = false, isPortions = false)
        assertEquals(listOf(6.0, 15.0, 60.0, 130.0), listOf(5.0, 10.0, 50.0, 120.0).map(::more))
        assertEquals(listOf(1.0, 9.0, 45.0, 50.0), listOf(1.0, 10.0, 50.0, 60.0).map(::less))
        assertEquals(1.5, stepAmount(1.0, isMore = true, isPortions = true), 0.0)
        assertEquals(.5, stepAmount(.5, isMore = false, isPortions = true), 0.0)
        assertEquals(MAX_AMOUNT, more(MAX_AMOUNT), 0.0)
    }

    private val oats = Food("oats", "Haferflocken", "Rolled oats", Nutrients(350.0, 13.0, 56.0, 7.0), 60.0)
    private val milk = Food("milk", "Milch", "Milk", Nutrients(50.0, 3.0, 5.0, 2.0), 200.0)

    @Test
    fun `a meal counts as one food, and one portion is all of it`() {
        val meal = Meal("m", "Overnight Oats", listOf(Ingredient("a", suggestServing(oats, "Haferflocken", null)), Ingredient("b", suggestServing(milk, "Milch", null))))
        val food = checkNotNull(meal.toFood())
        assertEquals(260.0, food.portionGrams, 0.0)
        // 60 g mit 350 kcal und 200 g mit 50 kcal pro 100 g.
        val portion = suggestServing(food, food.german, null)
        assertEquals(310.0, portion.nutrients.kcal, .001)
        assertEquals(13.8, portion.nutrients.protein, .001)
        assertEquals(155.0, portion.copy(grams = 130.0).nutrients.kcal, .001)
        assertNull(Meal("m", "Leer").toFood())
    }

    @Test
    fun `the suggestion is the amount from last time, or one portion`() {
        assertEquals(60.0, suggestServing(oats, "Hafer", null).grams, 0.0)
        val twoPortions = suggestServing(oats, "Hafer", null).copy(grams = 120.0)
        assertEquals(120.0, suggestServing(oats, "Hafer", twoPortions).grams, 0.0)
        // Zwei Portionen bleiben zwei, auch wenn eine inzwischen größer ist.
        assertEquals(160.0, suggestServing(oats.copy(portionGrams = 80.0), "Hafer", twoPortions).grams, 0.0)
        assertEquals(75.0, suggestServing(oats.copy(portionGrams = 80.0), "Hafer", twoPortions.copy(grams = 75.0, isPortions = false)).grams, 0.0)
    }

    @Test
    fun `an estimate needs a name, an amount and possible values`() {
        val curry = Nutrients(110.0, 6.0, 9.0, 5.0)
        val serving = checkNotNull(estimatedServing("x", " Curry\nmit Reis ", 250.0, curry))
        assertEquals("Curry mit Reis", serving.name)
        assertEquals(275.0, serving.nutrients.kcal, .001)
        assertEquals(250.0, serving.portionGrams, 0.0)
        assertNull(estimatedServing("x", " ", 250.0, curry))
        assertNull(estimatedServing("x", "Curry", 0.0, curry))
        assertNull(estimatedServing("x", "Curry", Double.NaN, curry))
        assertNull(estimatedServing("x", "Curry", 250.0, curry.copy(kcal = 1100.0)))
    }

    @Test
    fun `impossible values are noticed`() {
        assertTrue(Nutrients(900.0, 0.0, 0.0, 100.0).isPossibleIn100Grams)
        assertTrue(Nutrients().isPossibleIn100Grams)
        listOf(Nutrients(2200.0, 5.0, 5.0, 5.0), Nutrients(-1.0), Nutrients(300.0, 101.0), Nutrients(300.0, 60.0, 60.0, 0.0), Nutrients(Double.NaN)).forEach {
            assertFalse("$it", it.isPossibleIn100Grams)
        }
    }
}
