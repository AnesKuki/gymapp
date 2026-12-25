package io.github.aneskuki.gymapp.exercises

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.exercise.Muscle
import io.github.aneskuki.gymapp.onboarding.label
import io.github.aneskuki.gymapp.ui.muscles
import io.github.aneskuki.gymapp.ui.theme.Body

@get:StringRes
val Muscle.label
    get() = when (this) {
        Muscle.CHEST -> R.string.focus_chest
        Muscle.LATS -> R.string.muscle_lats
        Muscle.MIDDLE_BACK -> R.string.muscle_middle_back
        Muscle.LOWER_BACK -> R.string.muscle_lower_back
        Muscle.TRAPS -> R.string.muscle_traps
        Muscle.NECK -> R.string.muscle_neck
        Muscle.SHOULDERS -> R.string.focus_shoulders
        Muscle.BICEPS -> R.string.muscle_biceps
        Muscle.TRICEPS -> R.string.muscle_triceps
        Muscle.FOREARMS -> R.string.muscle_forearms
        Muscle.QUADS -> R.string.muscle_quads
        Muscle.HAMSTRINGS -> R.string.muscle_hamstrings
        Muscle.CALVES -> R.string.muscle_calves
        Muscle.ADDUCTORS -> R.string.muscle_adductors
        Muscle.ABDUCTORS -> R.string.muscle_abductors
        Muscle.GLUTES -> R.string.focus_glutes
        Muscle.ABS -> R.string.focus_abs
    }

@get:StringRes
val Gear.label
    get() = when (this) {
        Gear.BARBELL -> R.string.gear_barbell
        Gear.DUMBBELLS -> R.string.gear_dumbbells
        Gear.MACHINE -> R.string.gear_machine
        Gear.CABLE -> R.string.gear_cable
        Gear.NONE -> R.string.gear_none
        Gear.PULL_UP_BAR -> R.string.gear_pull_up_bar
        Gear.KETTLEBELL -> R.string.gear_kettlebell
        Gear.BAND -> R.string.gear_band
        Gear.OTHER -> R.string.gear_other
    }

@get:StringRes
val Movement.label
    get() = when (this) {
        Movement.PUSH -> R.string.movement_push
        Movement.PULL -> R.string.movement_pull
        Movement.SQUAT -> R.string.movement_squat
        Movement.HINGE -> R.string.movement_hinge
        Movement.CORE -> R.string.movement_core
        Movement.CARDIO -> R.string.movement_cardio
        Movement.STRETCH -> R.string.movement_stretch
    }

/** Was bei einer Übung warm wird. Eigene Übungen kennen nur den Bereich. */
fun Exercise.body() = Body(hot = muscles.ifEmpty { areas.flatMap { it.muscles } }.toSet(), warm = helpers.toSet())

/** Übungsnamen gibt es auf Deutsch und Englisch, wie alle Texte der App. */
@Composable
fun isGerman(): Boolean = LocalConfiguration.current.locales[0].language == "de"

/** Die Hauptmuskeln, bei eigenen Übungen der Bereich. */
@Composable
fun mainMuscles(exercise: Exercise): String {
    val labels = exercise.muscles.map { it.label }.ifEmpty { exercise.areas.map { it.label } }
    return labels.map { stringResource(it) }.joinToString()
}
