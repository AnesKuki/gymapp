package io.github.aneskuki.gymapp.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.profile.OnboardingStep
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.targets.dailyTargets
import io.github.aneskuki.gymapp.onboarding.hoursText
import io.github.aneskuki.gymapp.onboarding.kilogramsText
import io.github.aneskuki.gymapp.onboarding.label
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.ui.Door
import io.github.aneskuki.gymapp.ui.LinkRow
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.Panel
import io.github.aneskuki.gymapp.ui.SubPage
import io.github.aneskuki.gymapp.ui.theme.Photo
import java.time.Year

/** Alle Angaben aus dem Onboarding und die Ziele daraus. Jede Angabe öffnet den Schritt, in dem sie sich ändern lässt. */
@Composable
fun ProfileScreen(profile: Profile, onBack: () -> Unit, onEdit: (OnboardingStep) -> Unit, onOpenTargets: () -> Unit) {
    val weight = stringResource(R.string.kilograms, profile.weightKg?.let { kilogramsText(it) }.orEmpty())
    val focusAreas = profile.focusAreas.sorted().map { stringResource(it.label) }
    val complaints = profile.complaints.sorted().map { stringResource(it.label) }
    val none = stringResource(R.string.complaints_none)
    val targets = dailyTargets(profile, Year.now().value)
    SubPage(stringResource(R.string.profile), onBack, Photo.TODAY) {
        Panel {
            MarkedLabel(stringResource(R.string.targets), Modifier.padding(top = 20.dp))
            Row {
                Door(stringResource(R.string.calories), targets.kcal, { numberText(it) }, onOpenTargets)
                Door(stringResource(R.string.protein), targets.proteinGrams, { stringResource(R.string.grams, numberText(it)) }, onOpenTargets)
            }
        }
        Column(Modifier.padding(top = 8.dp)) {
            LinkRow(stringResource(R.string.goal), { onEdit(OnboardingStep.GOAL) }, profile.goal?.let { stringResource(it.label) })
            LinkRow(
                label = stringResource(R.string.step_about),
                onClick = { onEdit(OnboardingStep.ABOUT) },
                value = stringResource(R.string.about_summary, profile.sex?.let { stringResource(it.label) }.orEmpty(), profile.birthYear.toString(), profile.heightCm.toString()),
            )
            LinkRow(stringResource(R.string.weight), { onEdit(OnboardingStep.WEIGHT) }, weight)
            LinkRow(
                label = stringResource(R.string.target_weight),
                onClick = { onEdit(OnboardingStep.WEIGHT) },
                value = stringResource(R.string.kilograms, profile.targetWeightKg?.let { kilogramsText(it) }.orEmpty()),
            )
            LinkRow(
                label = stringResource(R.string.tab_training),
                onClick = { onEdit(OnboardingStep.TRAINING) },
                value = stringResource(R.string.training_summary, profile.trainingDays.toString(), profile.sessionMinutes.toString()),
            )
            LinkRow(stringResource(R.string.place_and_equipment), { onEdit(OnboardingStep.PLACE) }, profile.place?.let { stringResource(it.label) })
            LinkRow(stringResource(R.string.focus_areas), { onEdit(OnboardingStep.PRIORITIES) }, focusAreas.joinToString().ifEmpty { none })
            LinkRow(stringResource(R.string.complaints), { onEdit(OnboardingStep.COMPLAINTS) }, complaints.joinToString().ifEmpty { none })
            LinkRow(stringResource(R.string.sleep_goal), { onEdit(OnboardingStep.SLEEP) }, hoursText(profile.sleepGoalMinutes))
        }
    }
}
