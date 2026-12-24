package io.github.aneskuki.gymapp.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ClockFormatTest {
    @Test
    fun `shows minutes and two digit seconds`() {
        assertEquals("1:32", formatClock(92))
    }

    @Test
    fun `pads single digit seconds`() {
        assertEquals("0:05", formatClock(5))
    }

    @Test
    fun `keeps counting minutes past one hour`() {
        assertEquals("61:01", formatClock(3661))
    }

    @Test
    fun `never shows a negative time`() {
        assertEquals("0:00", formatClock(-3))
    }
}
