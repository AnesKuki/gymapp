package io.github.aneskuki.gymapp.training

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.GymWithDevices
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.plan.devices
import io.github.aneskuki.gymapp.gyms.name
import io.github.aneskuki.gymapp.plans.body
import io.github.aneskuki.gymapp.plans.facts
import io.github.aneskuki.gymapp.plans.label
import io.github.aneskuki.gymapp.plans.restingGrounds
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.PosterCard
import io.github.aneskuki.gymapp.ui.PosterSkeleton
import io.github.aneskuki.gymapp.ui.RadioRow
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.rememberFigure
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import kotlinx.coroutines.flow.map

/** Kurz vor dem Training: was dran ist und wo es stattfindet. */
@Composable
fun StartScreen(
    /** `null` für ein freies Training. */
    workout: Workout?,
    catalog: ExerciseCatalog?,
    gyms: List<GymWithDevices>,
    gymId: String?,
    onSelectGym: (String) -> Unit,
    onStart: () -> Unit,
    onChooseOther: () -> Unit,
    onBack: () -> Unit,
) {
    val theme = AppTheme.current
    val haptics = LocalHapticFeedback.current
    FormPage(
        title = workout?.name ?: stringResource(R.string.training_free),
        onBack = onBack,
        scene = Photo.START,
        coverHeight = 400.dp,
        buttons = {
            MainButton(stringResource(R.string.training_start)) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onStart()
            }
            SecondButton(stringResource(R.string.training_other), onChooseOther)
        },
    ) {
        if (workout == null) {
            Note(stringResource(R.string.training_free_note))
        } else {
            Row(Modifier.riseIn(0).padding(top = 20.dp), Arrangement.spacedBy(24.dp)) { workout.facts().forEach { MarkedLabel(it) } }
            if (catalog != null) {
                val names = workout.exercises.map { catalog.nameOf(it.exerciseId) }
                Text(names.joinToString(), Modifier.riseIn(1).padding(top = 12.dp), theme.colors.onBackground, style = theme.type.body)
            }
        }
        if (gyms.isNotEmpty()) {
            GroupTitle(stringResource(R.string.training_where))
            Column(Modifier.riseIn(2).selectableGroup()) {
                gyms.forEach { (gym, devices) ->
                    val count = devices.count { it.isThere }
                    RadioRow(gym.name, pluralStringResource(R.plurals.devices, count, count), gym.id == gymId) { onSelectGym(gym.id) }
                }
            }
        }
    }
}

/** Alle Workouts zur Auswahl, der aktive Plan zuerst. [onPick] bekommt `null` für ein freies Training. */
@Composable
fun WorkoutPickScreen(plans: List<Plan>, workouts: List<Workout>, catalog: ExerciseCatalog?, onPick: (Workout?) -> Unit, onBack: () -> Unit) {
    val figure = rememberFigure()
    FormPage(
        title = stringResource(R.string.training_which),
        onBack = onBack,
        scene = Photo.TRAINING,
        buttons = { MainButton(stringResource(R.string.training_free)) { onPick(null) } },
    ) {
        if (catalog == null) {
            PosterSkeleton()
            return@FormPage
        }
        val groups = plans.map { it.name to it.days } + (stringResource(R.string.workouts_own) to workouts)
        val grounds = restingGrounds()
        groups.forEach { (name, all) ->
            val filled = all.filter { it.exercises.isNotEmpty() }
            if (filled.isEmpty()) return@forEach
            GroupTitle(name, Modifier.padding(bottom = 8.dp))
            filled.forEachIndexed { order, workout ->
                key(workout.id) {
                    PosterCard(workout.name, figure, listOf(workout).body(catalog), grounds.next(), Modifier.riseIn(order), workout.weekday?.label(), workout.facts()) { onPick(workout) }
                }
            }
        }
        if (groups.all { (_, all) -> all.all { it.exercises.isEmpty() } }) Note(stringResource(R.string.training_free_note))
    }
}
