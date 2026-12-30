package io.github.aneskuki.gymapp.health

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.health.connect.client.records.ExerciseSessionRecord
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.WatchWorkout
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.onboarding.hoursText
import io.github.aneskuki.gymapp.onboarding.numberText
import java.time.Duration
import kotlin.math.roundToInt

@get:StringRes
val HealthKind.label
    get() = when (this) {
        HealthKind.STEPS -> R.string.health_steps
        HealthKind.SLEEP -> R.string.health_sleep
        HealthKind.WEIGHT -> R.string.weight
        HealthKind.BODY_FAT -> R.string.body_fat
        HealthKind.PULSE -> R.string.pulse
        HealthKind.OXYGEN -> R.string.oxygen
        HealthKind.VO2MAX -> R.string.vo2max
        HealthKind.RESTING_KCAL -> R.string.resting_energy
        HealthKind.WORKOUT -> R.string.watch_workouts
    }

/** Leer, wenn die Einheit schon in der Zahl oder im Namen steckt. */
@Composable
fun HealthKind.unit(): String = when (this) {
    HealthKind.STEPS, HealthKind.SLEEP, HealthKind.VO2MAX, HealthKind.WORKOUT -> ""
    HealthKind.WEIGHT -> stringResource(R.string.unit_kg)
    HealthKind.BODY_FAT, HealthKind.OXYGEN -> "%"
    HealthKind.PULSE -> stringResource(R.string.unit_pulse)
    HealthKind.RESTING_KCAL -> stringResource(R.string.unit_kcal)
}

@Composable
fun HealthKind.number(value: Double): String = when (this) {
    HealthKind.SLEEP -> hoursText(value.roundToInt())
    HealthKind.WEIGHT, HealthKind.BODY_FAT, HealthKind.VO2MAX -> numberText((value * 10).roundToInt() / 10.0)
    HealthKind.STEPS, HealthKind.PULSE, HealthKind.OXYGEN, HealthKind.RESTING_KCAL, HealthKind.WORKOUT -> numberText(value.roundToInt())
}

@Composable
fun HealthKind.text(value: Double): String = "${number(value)} ${unit()}".trim()

/** Wie die Uhr das Workout nennt. */
@Composable
fun WatchWorkout.name(): String {
    val known = when (sport) {
        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> R.string.sport_walking
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING -> R.string.sport_running
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> R.string.sport_treadmill
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING -> R.string.sport_cycling
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> R.string.sport_exercise_bike
        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> R.string.sport_hiking
        ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_POOL, ExerciseSessionRecord.EXERCISE_TYPE_SWIMMING_OPEN_WATER -> R.string.sport_swimming
        ExerciseSessionRecord.EXERCISE_TYPE_ROWING, ExerciseSessionRecord.EXERCISE_TYPE_ROWING_MACHINE -> R.string.sport_rowing
        ExerciseSessionRecord.EXERCISE_TYPE_ELLIPTICAL -> R.string.sport_elliptical
        ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING, ExerciseSessionRecord.EXERCISE_TYPE_STAIR_CLIMBING_MACHINE -> R.string.sport_stairs
        ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING, ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING, ExerciseSessionRecord.EXERCISE_TYPE_CALISTHENICS -> R.string.sport_strength
        ExerciseSessionRecord.EXERCISE_TYPE_HIGH_INTENSITY_INTERVAL_TRAINING -> R.string.sport_hiit
        ExerciseSessionRecord.EXERCISE_TYPE_YOGA -> R.string.sport_yoga
        ExerciseSessionRecord.EXERCISE_TYPE_PILATES -> R.string.sport_pilates
        ExerciseSessionRecord.EXERCISE_TYPE_STRETCHING -> R.string.sport_stretching
        ExerciseSessionRecord.EXERCISE_TYPE_DANCING -> R.string.sport_dancing
        ExerciseSessionRecord.EXERCISE_TYPE_SOCCER -> R.string.sport_soccer
        ExerciseSessionRecord.EXERCISE_TYPE_BASKETBALL -> R.string.sport_basketball
        ExerciseSessionRecord.EXERCISE_TYPE_VOLLEYBALL -> R.string.sport_volleyball
        ExerciseSessionRecord.EXERCISE_TYPE_TENNIS -> R.string.sport_tennis
        ExerciseSessionRecord.EXERCISE_TYPE_TABLE_TENNIS -> R.string.sport_table_tennis
        ExerciseSessionRecord.EXERCISE_TYPE_BADMINTON -> R.string.sport_badminton
        ExerciseSessionRecord.EXERCISE_TYPE_ROCK_CLIMBING -> R.string.sport_climbing
        ExerciseSessionRecord.EXERCISE_TYPE_BOXING, ExerciseSessionRecord.EXERCISE_TYPE_MARTIAL_ARTS -> R.string.sport_martial_arts
        ExerciseSessionRecord.EXERCISE_TYPE_SKIING -> R.string.sport_skiing
        ExerciseSessionRecord.EXERCISE_TYPE_SNOWBOARDING -> R.string.sport_snowboarding
        ExerciseSessionRecord.EXERCISE_TYPE_SKATING, ExerciseSessionRecord.EXERCISE_TYPE_ICE_SKATING -> R.string.sport_skating
        else -> null
    }
    return if (known != null) stringResource(known) else title.ifBlank { stringResource(R.string.sport_other) }
}

/** Was gemessen wurde, als Beschriftung und Wert. */
@Composable
fun WatchWorkout.facts(): List<Pair<String, String>> = buildList {
    val minutes = Duration.between(startedAt, endedAt).toMinutes().toInt()
    add(stringResource(R.string.duration) to if (minutes < 60) stringResource(R.string.minutes, minutes) else hoursText(minutes))
    meters?.takeIf { it > 0 }?.let {
        add(stringResource(R.string.distance) to if (it < 1000) stringResource(R.string.meters, numberText(it.roundToInt())) else stringResource(R.string.kilometers, numberText((it / 10).roundToInt() / 100.0)))
    }
    kcal?.takeIf { it > 0 }?.let { add(stringResource(R.string.calories) to stringResource(R.string.kilocalories, numberText(it.roundToInt()))) }
    pulse?.let { add(stringResource(R.string.pulse) to numberText(it)) }
}
