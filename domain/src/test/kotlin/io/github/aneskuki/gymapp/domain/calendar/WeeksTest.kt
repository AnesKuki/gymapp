package io.github.aneskuki.gymapp.domain.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class WeeksTest {
    @Test
    fun `a week in two months is complete in both`() {
        // Der 30. September 2026 ist ein Mittwoch.
        val shared = List(7) { LocalDate.of(2026, 9, 28).plusDays(it.toLong()) }
        assertEquals(shared, YearMonth.of(2026, 9).weeks().last())
        assertEquals(shared, YearMonth.of(2026, 10).weeks().first())
        assertEquals(LocalDate.of(2026, 10, 4), shared.last())
    }

    @Test
    fun `a month has four to six weeks, all from Monday to Sunday`() {
        // Februar 2027 beginnt an einem Montag und hat 28 Tage.
        assertEquals(4, YearMonth.of(2027, 2).weeks().size)
        assertEquals(5, YearMonth.of(2026, 9).weeks().size)
        assertEquals(6, YearMonth.of(2026, 8).weeks().size)
        val days = YearMonth.of(2026, 8).weeks()
        days.forEach { assertEquals(DayOfWeek.entries, it.map(LocalDate::getDayOfWeek)) }
        assertEquals("no day is missing or twice", days.flatten().distinct().size, days.flatten().size)
    }
}
