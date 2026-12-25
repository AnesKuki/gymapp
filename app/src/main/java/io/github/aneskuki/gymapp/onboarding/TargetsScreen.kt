package io.github.aneskuki.gymapp.onboarding

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.profile.Goal
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.targets.DailyTargets
import io.github.aneskuki.gymapp.domain.targets.dailyTargets
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.SubPage
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import java.time.Year
import kotlin.math.absoluteValue

/** Das Ergebnis des Onboardings. */
@Composable
fun OnboardingTargetsScreen(profile: Profile, onBack: () -> Unit, onDone: () -> Unit) {
    FormPage(
        title = stringResource(R.string.targets_title),
        onBack = onBack,
        buttons = { MainButton(stringResource(R.string.done), onDone) },
    ) {
        TargetsContent(profile)
    }
}

/** Dieselben Zahlen später, aus dem Profil heraus. */
@Composable
fun TargetsScreen(profile: Profile, onBack: () -> Unit) {
    SubPage(stringResource(R.string.targets_title), onBack) {
        Column(Modifier.padding(horizontal = 8.dp)) { TargetsContent(profile) }
    }
}

@Composable
private fun TargetsContent(profile: Profile) {
    val targets = dailyTargets(profile, Year.now().value)
    // Bei großer Schrift rutscht die zweite Zahl unter die erste.
    FlowRow(Modifier.padding(top = 16.dp), Arrangement.spacedBy(24.dp), Arrangement.spacedBy(16.dp)) {
        BigNumber(numberText(targets.kcal), stringResource(R.string.calories_per_day), Modifier.weight(1f))
        BigNumber(stringResource(R.string.grams, numberText(targets.proteinGrams)), stringResource(R.string.protein_per_day), Modifier.weight(1f))
    }

    SectionTitle(stringResource(R.string.targets_how))
    CalculationRow(
        label = stringResource(R.string.resting_energy),
        hint = stringResource(R.string.resting_energy_hint),
        value = stringResource(R.string.kilocalories, numberText(targets.restingKcal)),
    )
    CalculationRow(
        label = stringResource(R.string.activity),
        hint = stringResource(R.string.activity_hint, profile.trainingDays.toString()),
        value = stringResource(R.string.activity_factor, numberText(targets.activityFactor)),
    )
    GoalRow(profile.goal, targets.goalPercent)
    ProteinRow(profile, targets)

    val theme = AppTheme.current
    Text(
        text = stringResource(R.string.targets_disclaimer),
        style = theme.type.body,
        color = theme.colors.onBackground,
        modifier = Modifier.padding(top = 16.dp).fillMaxWidth().border(1.dp, theme.colors.line, theme.shapes.control).padding(16.dp),
    )
}

@Composable
private fun GoalRow(goal: Goal?, percent: Int) {
    val sign = when {
        percent > 0 -> "+"
        percent < 0 -> "−"
        else -> "±"
    }
    CalculationRow(
        label = goal?.let { stringResource(it.label) }.orEmpty(),
        hint = stringResource(R.string.no_deficit_hint).takeIf { goal == Goal.LOSE_WEIGHT && percent == 0 },
        value = stringResource(R.string.goal_change, sign, numberText(percent.absoluteValue)),
    )
}

@Composable
private fun ProteinRow(profile: Profile, targets: DailyTargets) {
    val usesTargetWeight = targets.proteinWeightKg != profile.weightKg
    CalculationRow(
        label = stringResource(R.string.protein),
        hint = stringResource(
            if (usesTargetWeight) R.string.protein_target_weight_hint else R.string.protein_weight_hint,
            stringResource(R.string.kilograms, kilogramsText(targets.proteinWeightKg)),
        ),
        value = stringResource(R.string.protein_per_kg, numberText(targets.proteinPerKg)),
    )
}

@Composable
private fun BigNumber(number: String, label: String, modifier: Modifier) {
    val theme = AppTheme.current
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(number, style = theme.type.title, color = theme.colors.onBackground, softWrap = false)
        SmallText(label)
    }
}

@Composable
private fun CalculationRow(label: String, hint: String?, value: String) {
    val theme = AppTheme.current
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = theme.type.body, color = theme.colors.onBackground)
            if (hint != null) SmallText(hint)
        }
        Text(value, style = theme.type.body, color = theme.colors.onBackground)
    }
    HorizontalDivider(color = theme.colors.line)
}
