package io.github.aneskuki.gymapp.nutrition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RiseTest {
    @Test
    fun `more food takes longer, but never more than two and a half seconds`() {
        val times = listOf(95.0, 209.0, 833.0, 2000.0, 9999.0).map { riseMillis(it, goal = 2752) }
        assertTrue(times.toString(), times[0] in 900..1200 && times[0] < times[1] && times[1] < times[2] && times[2] < 2500)
        assertEquals(listOf(2500, 2500), times.drop(3))
        assertEquals("Löschen läuft genauso zurück", riseMillis(209.0, 2752), riseMillis(-209.0, 2752))
        assertEquals(900, riseMillis(209.0, goal = 0))
    }
}
