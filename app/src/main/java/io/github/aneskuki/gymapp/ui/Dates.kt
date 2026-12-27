package io.github.aneskuki.gymapp.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Der Tag nach der Uhr des Handys. */
fun Instant.day(): LocalDate = atZone(ZoneId.systemDefault()).toLocalDate()

/** Ein Tag wie „8. Juni“, in einem anderen Jahr mit Jahreszahl. */
@Composable
fun dayText(day: LocalDate): String = dateText(day, if (day.year == LocalDate.now().year) "dMMMM" else "dMMMMy")

/** Ein Tag wie „8. Dez.“, für wenig Platz. */
@Composable
fun shortDayText(day: LocalDate): String = dateText(day, "dMMM")

@Composable
private fun dateText(day: LocalDate, parts: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, parts), locale).format(day)
}
