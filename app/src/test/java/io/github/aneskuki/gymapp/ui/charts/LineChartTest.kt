package io.github.aneskuki.gymapp.ui.charts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LineChartTest {
    @Test
    fun `the lines are round and enclose every value`() {
        assertEquals(listOf(80.0, 90.0, 100.0, 110.0), gridLines(82.5, 109.5))
        assertEquals(listOf(7.0, 8.0, 9.0, 10.0, 11.0), gridLines(7.0, 10.0))
        assertEquals(listOf(1000.0, 2000.0, 3000.0), gridLines(1200.0, 2880.0))
    }

    @Test
    fun `a single value and zero still have a scale`() {
        listOf(0.0, 0.5, 80.0, 12_190.0).forEach { value ->
            val lines = gridLines(value, value)
            assertTrue("$value: $lines", lines.size in 2..5 && lines.first() <= value && lines.last() > value)
        }
    }

    @Test
    fun `numbers never overlap when the font is large`() {
        assertEquals(listOf(1, 1, 2, 3), listOf(18, 24, 36, 50).map { labelEvery(it, 24f) })
    }
}
