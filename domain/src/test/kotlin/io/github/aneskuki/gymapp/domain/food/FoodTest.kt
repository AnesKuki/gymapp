package io.github.aneskuki.gymapp.domain.food

import org.junit.Assert.assertEquals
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
}
