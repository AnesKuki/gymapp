package io.github.aneskuki.gymapp.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.profile.Goal
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.targets.DailyTargets
import io.github.aneskuki.gymapp.domain.targets.dailyTargets
import io.github.aneskuki.gymapp.domain.targets.withFormulaRest
import io.github.aneskuki.gymapp.domain.targets.withMeasuredRest
import io.github.aneskuki.gymapp.ui.LavaPool
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.SubPage
import io.github.aneskuki.gymapp.ui.WorldPage
import io.github.aneskuki.gymapp.ui.countUp
import io.github.aneskuki.gymapp.ui.dayText
import io.github.aneskuki.gymapp.ui.fullWidth
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import io.github.aneskuki.gymapp.ui.theme.ProvideColors
import io.github.aneskuki.gymapp.ui.theme.onDark
import kotlin.math.absoluteValue
import java.time.Year

/** Das Ergebnis des Onboardings. Mit [onOpenKey] steht darunter noch das freiwillige Angebot für einen Google-Schlüssel, [hasKey] heißt: schon erledigt. */
@Composable
fun OnboardingTargetsScreen(profile: Profile, hasKey: Boolean, onOpenKey: (() -> Unit)?, onBack: () -> Unit, onDone: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val base = AppTheme.current.colors
    val level = remember { Animatable(0f) }
    // Die Lava steigt, während die Zahlen hochzählen, und steht dann still.
    LaunchedEffect(Unit) { level.animateTo(1f, tween(2200, delayMillis = 200, easing = Motion.EaseOut)) }
    WorldPage(
        title = stringResource(R.string.targets_title),
        onBack = onBack,
        buttons = {
            MainButton(stringResource(R.string.done)) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onDone()
            }
        },
        colors = base.onDark(),
        isDark = true,
        smallest = 260.dp,
        above = { TargetNumbers(dailyTargets(profile, Year.now().value)) },
        below = {
            ProvideColors(base) {
                Column(Modifier.fullWidth().background(base.background).padding(horizontal = PageMargin).padding(bottom = 24.dp)) {
                    TargetsHow(profile)
                    if (onOpenKey != null) {
                        SectionTitle(stringResource(R.string.key_offer))
                        SmallText(stringResource(if (hasKey) R.string.key_offer_done else R.string.key_offer_note))
                        if (!hasKey) SecondButton(stringResource(R.string.key_offer_button), onOpenKey, Modifier.padding(top = 8.dp))
                    }
                }
            }
        },
    ) { LavaPool({ level.value * .9f }, Modifier.fillMaxSize()) }
}

/** Dieselben Zahlen später, aus dem Profil heraus. Passt das Profil nicht mehr zu den Messungen, schlägt die Seite neue Ziele vor. */
@Composable
fun TargetsScreen(profile: Profile, measured: Measured, onChange: (Profile) -> Unit, onBack: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    SubPage(stringResource(R.string.targets_title), onBack, Photo.TARGETS) {
        TargetsContent(profile) {
            measured.suggestions(profile).forEach { new ->
                val kcal = numberText(dailyTargets(new, Year.now().value).kcal)
                val rest = new.measuredRestingKcal
                val text = if (rest != null && rest != profile.measuredRestingKcal) {
                    stringResource(R.string.suggest_rest, numberText(rest), kcal)
                } else {
                    stringResource(R.string.suggest_weight, kilogramsText(checkNotNull(new.weightKg)), kilogramsText(checkNotNull(profile.weightKg)), kcal)
                }
                Column(Modifier.riseIn(0).padding(top = 20.dp).fillMaxWidth().border(1.dp, AppTheme.current.colors.onBackground, AppTheme.current.shapes.control).padding(16.dp)) {
                    MarkedLabel(stringResource(R.string.suggestion))
                    Text(text, Modifier.padding(top = 8.dp), AppTheme.current.colors.onBackground, style = AppTheme.current.type.body)
                    SecondButton(stringResource(R.string.take_over), {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onChange(new)
                    })
                }
            }
            if (profile.measuredRestingKcal != null) SecondButton(stringResource(R.string.rest_by_formula), { onChange(profile.withFormulaRest()) }, Modifier.padding(top = 12.dp))
            if (profile.proteinPerKg != null) SecondButton(stringResource(R.string.protein_by_goal), { onChange(profile.copy(proteinPerKg = null)) }, Modifier.padding(top = 12.dp))
            if (profile.kcalCorrection != null) SecondButton(stringResource(R.string.kcal_correction_undo), { onChange(profile.copy(kcalCorrection = null, kcalCorrectedOn = null)) }, Modifier.padding(top = 12.dp))
        }
    }
}

/** Was die App inzwischen gemessen hat, `null` ohne neuere Werte. */
class Measured(private val weightKg: Double?, private val restingKcal: Int?) {
    /** Das Profil mit je einer Messung, wenn sie sich vom jetzigen deutlich unterscheidet. Übernommen wird sie erst mit einem Tipp. */
    fun suggestions(profile: Profile): List<Profile> = listOfNotNull(
        weightKg?.takeIf { it in Profile.WEIGHT_KG && (it - (profile.weightKg ?: it)).absoluteValue >= 1 }?.let { profile.copy(weightKg = it) },
        restingKcal?.let { profile.withMeasuredRest(it, Year.now().value) },
    )
}

@Composable
private fun TargetsContent(profile: Profile, suggestions: @Composable () -> Unit = {}) {
    TargetNumbers(dailyTargets(profile, Year.now().value))
    suggestions()
    TargetsHow(profile)
}

@Composable
private fun TargetNumbers(targets: DailyTargets) {
    // Bei großer Schrift rutscht die zweite Zahl unter die erste.
    FlowRow(Modifier.padding(top = 16.dp), Arrangement.spacedBy(24.dp), Arrangement.spacedBy(16.dp)) {
        BigNumber(targets.kcal, { numberText(it) }, stringResource(R.string.calories_per_day), Modifier.weight(1f))
        BigNumber(targets.proteinGrams, { stringResource(R.string.grams, numberText(it)) }, stringResource(R.string.protein_per_day), Modifier.weight(1f))
    }
}

@Composable
private fun TargetsHow(profile: Profile) {
    val targets = dailyTargets(profile, Year.now().value)
    SectionTitle(stringResource(R.string.targets_how))
    // Der Rechenweg baut sich Zeile für Zeile auf.
    CalculationRow(
        order = 0,
        label = stringResource(R.string.resting_energy),
        hint = stringResource(if (profile.measuredRestingKcal == null) R.string.resting_energy_hint else R.string.resting_energy_measured),
        value = stringResource(R.string.kilocalories, numberText(targets.restingKcal)),
    )
    CalculationRow(
        order = 1,
        label = stringResource(R.string.activity),
        hint = stringResource(R.string.activity_hint, profile.trainingDays.toString()),
        value = stringResource(R.string.activity_factor, numberText(targets.activityFactor)),
    )
    GoalRow(profile.goal, targets.goalPercent)
    profile.kcalCorrection?.let { change ->
        CalculationRow(
            order = 3,
            label = stringResource(R.string.kcal_correction),
            hint = profile.kcalCorrectedOn?.let { stringResource(R.string.kcal_correction_since, dayText(it)) },
            value = (if (change < 0) "−" else "+") + stringResource(R.string.kilocalories, numberText(change.absoluteValue)),
        )
    }
    ProteinRow(profile, targets)

    val theme = AppTheme.current
    Text(
        text = stringResource(R.string.targets_disclaimer),
        style = theme.type.body,
        color = theme.colors.onBackground,
        modifier = Modifier.riseIn(4).padding(top = 16.dp).fillMaxWidth().border(1.dp, theme.colors.line, theme.shapes.control).padding(16.dp),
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
        order = 2,
        label = goal?.let { stringResource(it.label) }.orEmpty(),
        hint = stringResource(R.string.no_deficit_hint).takeIf { goal == Goal.LOSE_WEIGHT && percent == 0 },
        value = stringResource(R.string.goal_change, sign, numberText(percent.absoluteValue)),
    )
}

@Composable
private fun ProteinRow(profile: Profile, targets: DailyTargets) {
    val usesTargetWeight = targets.proteinWeightKg != profile.weightKg
    CalculationRow(
        order = 3,
        label = stringResource(R.string.protein),
        hint = stringResource(
            if (usesTargetWeight) R.string.protein_target_weight_hint else R.string.protein_weight_hint,
            stringResource(R.string.kilograms, kilogramsText(targets.proteinWeightKg)),
        ),
        value = stringResource(R.string.protein_per_kg, numberText(targets.proteinPerKg)),
    )
}

/** Die Zahl schießt glühend nach oben und kühlt am Ziel ab. Vorgelesen wird nur das Ziel. */
@Composable
private fun BigNumber(target: Int, format: @Composable (Int) -> String, label: String, modifier: Modifier) {
    val theme = AppTheme.current
    val style = theme.type.title.copy(fontFeatureSettings = "tnum")
    val shown = countUp(target)
    val color by animateColorAsState(if (shown == target) theme.colors.onBackground else theme.colors.accent, tween(500))
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Box {
            // Hält den Platz der fertigen Zahl frei, damit beim Zählen nichts verrutscht.
            Text(format(target), style = style, softWrap = false, modifier = Modifier.drawWithContent { })
            Text(format(shown), style = style, color = color, softWrap = false, modifier = Modifier.clearAndSetSemantics { })
        }
        SmallText(label)
    }
}

@Composable
private fun CalculationRow(order: Int, label: String, hint: String?, value: String) {
    val theme = AppTheme.current
    Row(
        modifier = Modifier.riseIn(order).fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp).semantics(mergeDescendants = true) {},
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
