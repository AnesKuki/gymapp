package io.github.aneskuki.gymapp.ai

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.suggest.DayChange
import io.github.aneskuki.gymapp.domain.suggest.ExerciseChange
import io.github.aneskuki.gymapp.domain.suggest.Refusal
import io.github.aneskuki.gymapp.domain.suggest.Review
import io.github.aneskuki.gymapp.domain.suggest.changesTo
import io.github.aneskuki.gymapp.domain.suggest.review
import io.github.aneskuki.gymapp.domain.targets.dailyTargets
import io.github.aneskuki.gymapp.domain.targets.withKcal
import io.github.aneskuki.gymapp.exchange.ExportFacts
import io.github.aneskuki.gymapp.exchange.ExportPart
import io.github.aneskuki.gymapp.exchange.ExportSpan
import io.github.aneskuki.gymapp.exchange.PartRows
import io.github.aneskuki.gymapp.exchange.TextPage
import io.github.aneskuki.gymapp.exchange.rememberExport
import io.github.aneskuki.gymapp.exercises.isGerman
import io.github.aneskuki.gymapp.nutrition.heatSweep
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.plans.body
import io.github.aneskuki.gymapp.plans.dayCount
import io.github.aneskuki.gymapp.plans.label
import io.github.aneskuki.gymapp.plans.reps
import io.github.aneskuki.gymapp.training.nameOf
import io.github.aneskuki.gymapp.ui.CheckRow
import io.github.aneskuki.gymapp.ui.ErrorText
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.NameField
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.crossfade
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import io.github.aneskuki.gymapp.ui.theme.Pillar
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Wie es um die Anfrage steht. [attempt] zählt mit, damit derselbe Fehler beim nächsten Mal wieder auffällt. */
data class Suggesting(val isRunning: Boolean = false, val problem: AiProblem? = null, val detail: String? = null, val attempt: Int = 0)

/** Fragt weiter, auch wenn man die Seite verlässt. Die Antwort hat Geld gekostet, deshalb übersteht sie ein Beenden durch Android. */
class SuggestViewModel(private val saved: SavedStateHandle, private val keys: KeyStore, private val gemini: GeminiClient, private val isGerman: Boolean) : ViewModel() {
    private val mutableState = MutableStateFlow(Suggesting())
    val state: StateFlow<Suggesting> = mutableState

    /** Für [readProposal], `null` ohne Vorschlag. */
    val answer: StateFlow<String?> = saved.getStateFlow(ANSWER, null)

    fun ask(text: String) {
        val before = state.value
        if (before.isRunning) return
        mutableState.value = before.copy(isRunning = true, problem = null, detail = null)
        viewModelScope.launch {
            mutableState.value = try {
                saved[ANSWER] = gemini.suggest(keys.read() ?: throw AiException(AiProblem.WRONG_KEY), text, isGerman)
                Suggesting()
            } catch (e: AiException) {
                Suggesting(problem = e.problem, detail = e.detail, attempt = before.attempt + 1)
            }
        }
    }

    fun forget() {
        saved[ANSWER] = null
    }

    private companion object {
        const val ANSWER = "answer"
    }
}

/** Was mitgeht und wegbleiben darf. Profil und Plan braucht jeder Vorschlag. */
private val Optional = listOf(ExportPart.TRAININGS, ExportPart.FOOD, ExportPart.BODY)
private val Needed = setOf(ExportPart.PROFILE, ExportPart.PLAN)

/** Fragt Google nach Änderungen an Plan und Zielen und zeigt sie erst alt gegen neu. Übernommen wird nur, was angehakt ist. */
@Composable
fun SuggestScreen(
    viewModel: SuggestViewModel,
    hasKey: Boolean,
    /** Ohne Namen von Studios. */
    facts: ExportFacts,
    /** Was es dort gibt, wo man trainiert. */
    devices: Set<Device>,
    onOpenKey: () -> Unit,
    /** Der neue Plan und das neue Profil, `null` heißt: bleibt. */
    onTake: (Plan?, Profile?) -> Unit,
    onBack: () -> Unit,
) {
    val answer by viewModel.answer.collectAsState()
    AnimatedContent(answer, transitionSpec = { crossfade() }) { shown ->
        if (shown == null) {
            AskPage(viewModel, hasKey, facts, devices, onOpenKey, onBack)
        } else {
            val review = remember(shown, facts) { readProposal(shown).review(facts.data.profile, facts.plan, facts.catalog, LocalDate.now().year) }
            ReviewPage(review, facts, onTake = { plan, profile ->
                viewModel.forget()
                onTake(plan, profile)
            }, onDiscard = viewModel::forget, onBack)
        }
    }
}

@Composable
private fun AskPage(viewModel: SuggestViewModel, hasKey: Boolean, facts: ExportFacts, devices: Set<Device>, onOpenKey: () -> Unit, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val resources = LocalResources.current
    val isGerman = isGerman()
    var left by rememberSaveable { mutableStateOf(emptyList<ExportPart>()) }
    var wish by rememberSaveable { mutableStateOf("") }
    var isShown by rememberSaveable { mutableStateOf(false) }
    val parts = Needed + (Optional - left.toSet())
    val exported = rememberExport(facts, parts, ExportSpan.QUARTER)
    val choices = remember(facts, devices) { facts.catalog.choices(facts.plan, devices) }
    val text = remember(exported, wish, choices) { exported?.let { suggestionText(resources, it, wish, choices, isGerman) } }

    AnimatedContent(isShown, transitionSpec = { crossfade() }) { showsText ->
        if (showsText) {
            TextPage(stringResource(R.string.suggest_text), text.orEmpty()) { isShown = false }
            return@AnimatedContent
        }
        FormPage(
            title = stringResource(R.string.suggest_ai),
            onBack = onBack,
            scene = Photo.START,
            buttons = {
                if (hasKey) {
                    MainButton(stringResource(if (state.isRunning) R.string.suggest_running else R.string.suggest_ask)) { text?.let(viewModel::ask) }
                } else {
                    MainButton(stringResource(R.string.key_offer_button), onOpenKey)
                }
            },
        ) {
            Column(Modifier.animateContentSize(Motion.page())) {
                if (!hasKey) {
                    Note(stringResource(R.string.suggest_key_needed))
                    return@Column
                }
                if (state.isRunning) {
                    Column(Modifier.fillMaxWidth().heatSweep(strength = .8f).semantics { liveRegion = LiveRegionMode.Polite }) {
                        Text(stringResource(R.string.suggest_thinking), Modifier.padding(vertical = 32.dp), AppTheme.current.colors.onBackground, style = AppTheme.current.type.large)
                    }
                    SmallText(stringResource(R.string.suggest_thinking_note))
                    return@Column
                }
                Note(stringResource(R.string.suggest_intro))
                ErrorText(state.problem?.let { stringResource(if (it == AiProblem.UNCLEAR) R.string.suggest_unclear else it.text) }, state.attempt.takeIf { state.problem != null })
                // Woran es bei einem Limit liegt, weiß nur Google.
                if (state.problem in listOf(AiProblem.LIMIT, AiProblem.NOT_FREE, AiProblem.BILLING, AiProblem.OTHER)) state.detail?.let { SmallText(stringResource(R.string.ai_google_says, it), Modifier.padding(top = 6.dp)) }
                if (state.problem?.isAboutKey == true) SecondButton(stringResource(R.string.photo_key), onOpenKey)
                NameField(stringResource(R.string.suggest_wish), wish, { wish = it }, maxLength = 300)
                SmallText(stringResource(R.string.suggest_wish_example), Modifier.padding(top = 6.dp))
                GroupTitle(stringResource(R.string.suggest_parts))
                PartRows(facts, Optional, parts, ExportSpan.QUARTER) { part, isOn -> left = if (isOn) left - part else left + part }
                SecondButton(stringResource(R.string.export_look), { isShown = true }, Modifier.padding(top = 16.dp))
                GroupTitle(stringResource(R.string.key_know))
                SmallText(stringResource(R.string.suggest_privacy))
                SmallText(stringResource(R.string.suggest_cost), Modifier.padding(top = 10.dp))
            }
        }
    }
}

@Composable
private fun ReviewPage(review: Review, facts: ExportFacts, onTake: (Plan?, Profile?) -> Unit, onDiscard: () -> Unit, onBack: () -> Unit) {
    val profile = facts.data.profile
    val haptics = LocalHapticFeedback.current
    val today = LocalDate.now()
    val now = remember(profile) { dailyTargets(profile, today.year) }
    var takesPlan by rememberSaveable { mutableStateOf(true) }
    var takesKcal by rememberSaveable { mutableStateOf(true) }
    var takesProtein by rememberSaveable { mutableStateOf(true) }
    val newPlan = review.plan
    val newKcal = review.kcal
    val newProtein = review.proteinPerKg
    val plan = newPlan.takeIf { takesPlan }
    val kcal = newKcal.takeIf { takesKcal }
    val protein = newProtein.takeIf { takesProtein }
    BackHandler(onBack = onBack)

    FormPage(
        title = stringResource(R.string.suggest_result),
        onBack = onBack,
        scene = newPlan?.let { Pillar(it.days.body(facts.catalog), it.dayCount()) } ?: Photo.TARGETS,
        coverHeight = 320.dp,
        buttons = {
            if (plan != null || kcal != null || protein != null) {
                MainButton(stringResource(R.string.take_over)) {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    val withKcal = if (kcal == null) profile else profile.withKcal(kcal, today)
                    val changed = if (protein == null) withKcal else withKcal.copy(proteinPerKg = protein)
                    onTake(plan, changed.takeIf { it != profile })
                }
            }
            SecondButton(stringResource(R.string.suggest_discard), onDiscard)
        },
    ) {
        if (!review.hasChanges && review.refusals.isEmpty()) Note(stringResource(R.string.suggest_nothing))
        review.reasons.forEachIndexed { order, reason -> Column(Modifier.riseIn(order)) { Note(reason) } }
        review.refusals.forEach { Note(stringResource(it.text)) }

        if (newKcal != null) {
            TargetChange(stringResource(R.string.calories_per_day), stringResource(R.string.kilocalories, numberText(now.kcal)), stringResource(R.string.kilocalories, numberText(newKcal)), takesKcal) { takesKcal = it }
        }
        if (newProtein != null) {
            val grams = (now.proteinWeightKg * newProtein).roundToInt()
            TargetChange(stringResource(R.string.protein_per_day), stringResource(R.string.grams, numberText(now.proteinGrams)), stringResource(R.string.grams, numberText(grams)), takesProtein) { takesProtein = it }
        }
        if (newPlan != null) {
            GroupTitle(stringResource(R.string.suggest_plan))
            CheckRow(newPlan.name, takesPlan) { takesPlan = it }
            SmallText(stringResource(if (facts.plan == null) R.string.suggest_plan_first else R.string.suggest_plan_beside))
            facts.plan.changesTo(newPlan).forEachIndexed { order, change -> DayComparison(change, facts.catalog, Modifier.riseIn(order)) }
        }
        SmallText(stringResource(R.string.targets_disclaimer), Modifier.padding(top = 24.dp))
    }
}

private val Refusal.text
    get() = when (this) {
        Refusal.UNKNOWN_EXERCISE -> R.string.suggest_unknown_exercise
        Refusal.IMPOSSIBLE_PLAN -> R.string.suggest_impossible_plan
        Refusal.KCAL -> R.string.suggest_bad_kcal
        Refusal.PROTEIN -> R.string.suggest_bad_protein
    }

@Composable
private fun TargetChange(label: String, old: String, new: String, isChecked: Boolean, onChange: (Boolean) -> Unit) {
    val theme = AppTheme.current
    Column(Modifier.padding(top = 20.dp)) {
        CheckRow(label, isChecked, onChange)
        Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, Arrangement.spacedBy(24.dp), Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                MarkedLabel(stringResource(R.string.suggest_before))
                Text(old, color = theme.colors.quiet, style = theme.type.large)
            }
            Column(Modifier.weight(1f)) {
                MarkedLabel(stringResource(R.string.suggest_after))
                Text(new, color = theme.colors.onBackground, style = theme.type.large)
            }
        }
    }
}

/** Jede Übung mit dem, was sich ändert. Was wegfällt, steht durchgestrichen am Ende. */
@Composable
private fun DayComparison(change: DayChange, catalog: ExerciseCatalog, modifier: Modifier) {
    val day = change.new ?: change.old ?: return
    Column(modifier) {
        GroupTitle(listOfNotNull(day.weekday?.label(), day.name).joinToString(": "))
        if (change.old == null) SmallText(stringResource(R.string.suggest_day_new))
        if (change.new == null) SmallText(stringResource(R.string.suggest_day_gone))
        change.exercises.forEach { ExerciseRow(it, catalog.nameOf(it.exerciseId)) }
    }
}

@Composable
private fun ExerciseRow(change: ExerciseChange, name: String) {
    val theme = AppTheme.current
    val old = change.old
    val new = change.new
    val hint = when {
        new == null -> stringResource(R.string.suggest_exercise_gone)
        old == null -> stringResource(R.string.suggest_exercise_new, new.words())
        old == new -> new.words()
        else -> stringResource(R.string.suggest_exercise_changed, new.words(), old.words())
    }
    Column(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 8.dp).semantics(mergeDescendants = true) {}) {
        Text(
            text = name,
            color = if (new == null) theme.colors.quiet else LocalContentColor.current,
            textDecoration = if (new == null) TextDecoration.LineThrough else null,
            style = theme.type.body,
        )
        if (old != new) MarkedLabel(hint) else SmallText(hint)
    }
    HorizontalDivider(color = theme.colors.line)
}

@Composable
private fun SetGoal.words() = stringResource(R.string.suggest_sets, numberText(sets), reps, numberText(restSeconds))
