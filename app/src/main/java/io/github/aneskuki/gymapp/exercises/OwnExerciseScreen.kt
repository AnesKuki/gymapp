package io.github.aneskuki.gymapp.exercises

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.OwnExercise
import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.onboarding.label
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.MissingChoice
import io.github.aneskuki.gymapp.ui.NameField
import io.github.aneskuki.gymapp.ui.OneOf
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.rememberAnswers
import java.util.UUID

private enum class Field { NAME, AREA, MOVEMENT, GEAR }

/** Legt eine Übung an oder ändert [exercise]. */
@Composable
fun OwnExerciseScreen(exercise: Exercise?, suggestedName: String, onSave: (OwnExercise) -> Unit, onDelete: (String) -> Unit, onBack: () -> Unit) {
    val id = rememberSaveable { exercise?.id ?: UUID.randomUUID().toString() }
    var name by rememberSaveable { mutableStateOf(exercise?.german ?: suggestedName) }
    var area by rememberSaveable { mutableStateOf(exercise?.areas?.first()) }
    var movement by rememberSaveable { mutableStateOf(exercise?.movement) }
    var gear by rememberSaveable { mutableStateOf(exercise?.gear) }
    var isSureToDelete by rememberSaveable { mutableStateOf(false) }

    val haptics = LocalHapticFeedback.current
    val answers = rememberAnswers(
        listOfNotNull(
            Field.NAME.takeIf { name.isBlank() },
            Field.AREA.takeIf { area == null },
            Field.MOVEMENT.takeIf { movement == null },
            Field.GEAR.takeIf { gear == null },
        ),
    )
    FormPage(
        title = stringResource(R.string.exercise_own),
        onBack = onBack,
        buttons = {
            MainButton(stringResource(R.string.save)) {
                answers.ifComplete {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onSave(OwnExercise(id, name.trim(), checkNotNull(area), checkNotNull(movement), checkNotNull(gear)))
                    onBack()
                }
            }
            if (exercise != null) {
                SecondButton(stringResource(if (isSureToDelete) R.string.delete_sure else R.string.delete)) {
                    if (isSureToDelete) {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onDelete(id)
                        onBack()
                    }
                    isSureToDelete = true
                }
            }
        },
    ) {
        NameField(
            label = stringResource(R.string.exercise_name),
            text = name,
            onChange = { name = it },
            error = stringResource(R.string.error_name).takeIf { answers.isWrong(Field.NAME) },
            scrollKey = answers.scrollKey(Field.NAME),
        )
        SectionTitle(stringResource(R.string.main_muscle))
        OneOf(FocusArea.entries, area, { stringResource(it.label) }) { area = it }
        MissingChoice(Field.AREA, answers)

        SectionTitle(stringResource(R.string.movement))
        OneOf(Movement.entries, movement, { stringResource(it.label) }) { movement = it }
        MissingChoice(Field.MOVEMENT, answers)

        SectionTitle(stringResource(R.string.gear))
        OneOf(Gear.entries, gear, { stringResource(it.label) }) { gear = it }
        MissingChoice(Field.GEAR, answers)
    }
}
