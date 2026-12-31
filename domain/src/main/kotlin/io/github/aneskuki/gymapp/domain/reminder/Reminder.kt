package io.github.aneskuki.gymapp.domain.reminder

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

/** Woran die App erinnern kann, jeden Tag oder nur am [weekday]. */
enum class ReminderKind(val usualMinute: Int, val weekday: DayOfWeek? = null) {
    TRAINING(17 * 60),
    FOOD(20 * 60),

    /** Montags ist die Woche davor abgeschlossen. */
    REPORT(9 * 60, DayOfWeek.MONDAY);

    /** Wann es nach [now] das nächste Mal so weit ist. */
    fun next(now: LocalDateTime, minuteOfDay: Int): LocalDateTime {
        fun at(day: LocalDate) = day.atStartOfDay().plusMinutes(minuteOfDay.toLong())
        return generateSequence(now.toLocalDate()) { it.plusDays(1) }.map(::at).first { it > now && (weekday == null || it.dayOfWeek == weekday) }
    }
}
