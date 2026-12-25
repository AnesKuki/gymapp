package io.github.aneskuki.gymapp.domain.training

import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.Workout
import java.time.LocalDate
import java.time.ZoneId

/** Was als Nächstes dran ist, [isToday] heißt: heute noch. */
data class NextWorkout(val workout: Workout, val isToday: Boolean)

/** Nach dem Wochentag. Haben die Tage keinen, geht es reihum weiter. Wer heute schon einen Tag aus dem Plan trainiert hat, ist für heute fertig. */
fun Plan.nextWorkout(today: LocalDate, latest: Training?, zone: ZoneId = ZoneId.systemDefault()): NextWorkout? {
    val filled = days.filter { it.exercises.isNotEmpty() }
    if (filled.isEmpty()) return null
    val place = filled.indexOfFirst { it.id == latest?.workoutId }
    val isDone = place >= 0 && latest?.startedAt?.atZone(zone)?.toLocalDate() == today
    val next = if (filled.all { it.weekday == null }) {
        filled[(place + 1) % filled.size]
    } else {
        copy(days = filled).nextDay((if (isDone) today.plusDays(1) else today).dayOfWeek)
    }
    return next?.let { NextWorkout(it, isToday = !isDone && (it.weekday == null || it.weekday == today.dayOfWeek)) }
}
