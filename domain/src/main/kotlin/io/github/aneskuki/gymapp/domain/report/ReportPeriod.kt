package io.github.aneskuki.gymapp.domain.report

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Wie lang der Zeitraum eines Berichts ist. */
enum class Span { WEEK, MONTH, QUARTER }

/** Eine Woche von Montag bis Sonntag, ein Monat oder ein Quartal. */
data class ReportPeriod(val span: Span, val first: LocalDate) {
    val last: LocalDate get() = next().first.minusDays(1)

    fun next() = moved(1)

    fun previous() = moved(-1)

    private fun moved(by: Long) = copy(
        first = when (span) {
            Span.WEEK -> first.plusWeeks(by)
            Span.MONTH -> first.plusMonths(by)
            Span.QUARTER -> first.plusMonths(3 * by)
        },
    )
}

/** Der Zeitraum, in dem [day] liegt. */
fun Span.of(day: LocalDate) = ReportPeriod(
    this,
    when (this) {
        Span.WEEK -> day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        Span.MONTH -> day.withDayOfMonth(1)
        Span.QUARTER -> LocalDate.of(day.year, (day.monthValue - 1) / 3 * 3 + 1, 1)
    },
)
