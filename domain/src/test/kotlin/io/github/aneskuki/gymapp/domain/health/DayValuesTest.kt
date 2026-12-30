package io.github.aneskuki.gymapp.domain.health

import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class DayValuesTest {
    private val monday = LocalDate.of(2026, 3, 2)

    private fun value(day: Long, value: Double) = DayValue(monday.plusDays(day), value)

    @Test
    fun `the average covers seven days and skips days without a value`() {
        val averages = listOf(value(0, 80.0), value(3, 82.0), value(6, 84.0), value(7, 86.0), value(30, 90.0)).sevenDayAverages()

        assertEquals(listOf(value(0, 80.0), value(3, 81.0), value(6, 82.0), value(7, 84.0), value(30, 90.0)), averages)
    }

    @Test
    fun `a week starts on monday`() {
        val weeks = listOf(value(-1, 5000.0), value(0, 6000.0), value(6, 8000.0), value(7, 9000.0)).byWeek()

        assertEquals(listOf(value(-7, 5000.0), value(0, 7000.0), value(7, 9000.0)), weeks)
    }

    @Test
    fun `overlapping sleep counts once`() {
        fun at(time: String) = Instant.parse("2026-03-02T$time:00Z")

        val spans = listOf(at("13:00") to at("13:30"), at("00:00") to at("06:00"), at("01:00") to at("02:00"), at("05:00") to at("07:00"))

        assertEquals(7 * 60 + 30L, minutesTogether(spans))
        assertEquals(0L, minutesTogether(emptyList()))
    }
}
