package io.github.aneskuki.gymapp.onboarding

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.domain.profile.Equipment
import io.github.aneskuki.gymapp.domain.profile.Experience
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.domain.profile.Goal
import io.github.aneskuki.gymapp.domain.profile.Sex
import io.github.aneskuki.gymapp.domain.profile.TrainingPlace
import java.text.NumberFormat
import java.util.Locale

@get:StringRes
val Goal.label
    get() = when (this) {
        Goal.BUILD_MUSCLE -> R.string.goal_build_muscle
        Goal.LOSE_WEIGHT -> R.string.goal_lose_weight
        Goal.STRENGTH -> R.string.goal_strength
        Goal.FITNESS -> R.string.goal_fitness
    }

@get:StringRes
val Goal.hint
    get() = when (this) {
        Goal.BUILD_MUSCLE -> R.string.goal_build_muscle_hint
        Goal.LOSE_WEIGHT -> R.string.goal_lose_weight_hint
        Goal.STRENGTH -> R.string.goal_strength_hint
        Goal.FITNESS -> R.string.goal_fitness_hint
    }

@get:StringRes
val Sex.label
    get() = when (this) {
        Sex.MALE -> R.string.sex_male
        Sex.FEMALE -> R.string.sex_female
        Sex.DIVERSE_OR_UNSTATED -> R.string.sex_diverse
    }

@get:StringRes
val Experience.label
    get() = when (this) {
        Experience.BEGINNER -> R.string.experience_beginner
        Experience.UP_TO_TWO_YEARS -> R.string.experience_two_years
        Experience.LONGER -> R.string.experience_longer
    }

@get:StringRes
val TrainingPlace.label
    get() = when (this) {
        TrainingPlace.GYM -> R.string.place_gym
        TrainingPlace.HOME -> R.string.place_home
        TrainingPlace.BOTH -> R.string.place_both
    }

@get:StringRes
val Equipment.label
    get() = when (this) {
        Equipment.BARBELL_AND_BENCH -> R.string.equipment_barbell
        Equipment.DUMBBELLS -> R.string.equipment_dumbbells
        Equipment.CABLE -> R.string.equipment_cable
        Equipment.MACHINES -> R.string.equipment_machines
        Equipment.PULL_UP_BAR -> R.string.equipment_pull_up_bar
        Equipment.TRAP_BAR -> R.string.equipment_trap_bar
    }

@get:StringRes
val FocusArea.label
    get() = when (this) {
        FocusArea.CHEST -> R.string.focus_chest
        FocusArea.BACK -> R.string.focus_back
        FocusArea.SHOULDERS -> R.string.focus_shoulders
        FocusArea.ARMS -> R.string.focus_arms
        FocusArea.LEGS -> R.string.focus_legs
        FocusArea.GLUTES -> R.string.focus_glutes
        FocusArea.ABS -> R.string.focus_abs
    }

@get:StringRes
val Complaint.label
    get() = when (this) {
        Complaint.SHOULDER -> R.string.complaint_shoulder
        Complaint.LOWER_BACK -> R.string.complaint_lower_back
        Complaint.KNEE -> R.string.complaint_knee
        Complaint.WRIST -> R.string.complaint_wrist
    }

@Composable
fun hoursText(minutes: Int): String =
    if (minutes % 60 == 0) stringResource(R.string.hours, minutes / 60) else stringResource(R.string.hours_minutes, minutes / 60, minutes % 60)

/** Eine Zahl, wie man sie in der Sprache der App schreibt. */
@Composable
fun numberText(number: Number): String = NumberFormat.getNumberInstance(LocalConfiguration.current.locales[0]).format(number)

/** Gewicht ohne Einheit und ohne Tausenderpunkt, damit es auch in einem Eingabefeld stehen kann. */
@Composable
fun kilogramsText(kilograms: Double): String = formatKilograms(kilograms, LocalConfiguration.current.locales[0])

private fun formatKilograms(kilograms: Double, locale: Locale): String =
    NumberFormat.getNumberInstance(locale).apply { isGroupingUsed = false; maximumFractionDigits = 2 }.format(kilograms)
