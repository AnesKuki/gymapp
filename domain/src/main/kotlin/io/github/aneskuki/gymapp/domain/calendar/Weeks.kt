package io.github.aneskuki.gymapp.domain.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/** Alle Wochen, die in den Monat hineinreichen. Jede geht ganz von Montag bis Sonntag, auch über den Monatswechsel. */
fun YearMonth.weeks(): List<List<LocalDate>> {
    val first = atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    return generateSequence(first) { it.plusWeeks(1) }.takeWhile { it <= atEndOfMonth() }.map { monday -> List(7) { monday.plusDays(it.toLong()) } }.toList()
}
