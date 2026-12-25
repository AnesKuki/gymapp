package io.github.aneskuki.gymapp.plans

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.exercises.body
import io.github.aneskuki.gymapp.ui.theme.Body
import java.time.DayOfWeek
import java.time.format.TextStyle

@Composable
fun DayOfWeek.label(style: TextStyle = TextStyle.FULL_STANDALONE): String = getDisplayName(style, LocalConfiguration.current.locales[0])

/** Zum Beispiel „6–8“, oder nur „8“, wenn beides gleich ist. */
val SetGoal.reps get() = if (minReps == maxReps) "$minReps" else "$minReps–$maxReps"

/** Was ein Workout trainiert: alle Hauptmuskeln heiß, die übrigen beteiligten warm. */
fun List<Workout>.body(catalog: ExerciseCatalog): Body {
    val bodies = flatMap { it.exercises }.mapNotNull { catalog[it.exerciseId]?.body() }
    val hot = bodies.flatMapTo(mutableSetOf()) { it.hot }
    return Body(hot, warm = bodies.flatMapTo(mutableSetOf()) { it.warm } - hot)
}

/** Anzahl der Übungen und geschätzte Dauer. */
@Composable
fun Workout.facts(): List<String> = listOfNotNull(
    pluralStringResource(R.plurals.exercise_count, exercises.size, exercises.size),
    stringResource(R.string.minutes, minutes).takeIf { exercises.isNotEmpty() },
)

@Composable
fun Plan.dayCount(): String = pluralStringResource(R.plurals.days, days.size, days.size)
