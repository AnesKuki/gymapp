package io.github.aneskuki.gymapp.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.ai.KeyScreen
import io.github.aneskuki.gymapp.ai.KeyViewModel
import io.github.aneskuki.gymapp.backup.BackupScreen
import io.github.aneskuki.gymapp.domain.profile.Answer
import io.github.aneskuki.gymapp.domain.profile.OnboardingStep
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.ui.Answers
import io.github.aneskuki.gymapp.ui.LavaChange
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.pageChange
import io.github.aneskuki.gymapp.ui.rememberAnswers
import java.time.Year

@get:StringRes
private val OnboardingStep.title
    get() = when (this) {
        OnboardingStep.WELCOME -> R.string.app_name
        OnboardingStep.GOAL -> R.string.step_goal
        OnboardingStep.PRIORITIES -> R.string.step_priorities
        OnboardingStep.COMPLAINTS -> R.string.step_complaints
        OnboardingStep.ABOUT -> R.string.step_about
        OnboardingStep.WEIGHT -> R.string.step_weight
        OnboardingStep.TRAINING -> R.string.step_training
        OnboardingStep.PLACE -> R.string.step_place
        OnboardingStep.SLEEP -> R.string.step_sleep
    }

/** Was auf jeder Seite gleich ist, egal wie sie aussieht. [onConfirm] geht weiter oder speichert, wenn alles stimmt. */
class StepFrame(val title: String, val position: String, val onBack: (() -> Unit)?, private val confirmLabel: String, val onConfirm: () -> Unit) {
    val buttons = buttons(onConfirm)

    fun buttons(onClick: () -> Unit): @Composable ColumnScope.() -> Unit = { MainButton(confirmLabel, onClick) }
}

/** Was gerade über dem Onboarding liegt. */
private enum class Aside { NONE, RESTORE, KEY }

/**
 * Führt durch alle Schritte bis zu den Tageszielen. [onOpen] bekommt den nächsten Schritt oder `null`, wenn alles fertig ist.
 * Wer schon ein Backup hat, kommt vom ersten Schritt aus direkt dorthin.
 */
@Composable
fun OnboardingScreen(step: OnboardingStep, profile: Profile, key: KeyViewModel, onChange: (Profile) -> Unit, onOpen: (OnboardingStep?) -> Unit, onRestored: () -> Unit) {
    val steps = OnboardingStep.entries
    val previous = steps.getOrNull(step.ordinal - 1)
    var showTargets by rememberSaveable { mutableStateOf(false) }
    var aside by rememberSaveable { mutableStateOf(Aside.NONE) }
    BackHandler(enabled = previous != null || aside != Aside.NONE) {
        if (aside != Aside.NONE) aside = Aside.NONE else if (showTargets) showTargets = false else onOpen(previous)
    }

    AnimatedContent(aside, transitionSpec = { pageChange(forward = targetState > initialState, zIndex = targetState.ordinal.toFloat()) }) { shown ->
        when (shown) {
            Aside.KEY -> KeyScreen(key, onSaved = { aside = Aside.NONE }, onBack = { aside = Aside.NONE })
            Aside.RESTORE -> BackupScreen(canSave = false, onRestored = onRestored, onBack = { aside = Aside.NONE })
            Aside.NONE -> LavaChange(if (showTargets) steps.size else step.ordinal) { page ->
                when (val open = steps.getOrNull(page)) {
                    null -> OnboardingTargetsScreen(
                        profile = profile,
                        hasKey = !key.lastFour.collectAsState().value.isNullOrEmpty(),
                        onOpenKey = if (profile.isAdult(Year.now().value)) ({ aside = Aside.KEY }) else null,
                        onBack = { showTargets = false },
                        onDone = { onOpen(null) },
                    )
                    OnboardingStep.WELCOME -> WelcomePage(onStart = { onOpen(steps[1]) }, onRestore = { aside = Aside.RESTORE })
                    else -> {
                        val answers = rememberAnswers(open, profile)
                        val frame = StepFrame(
                            title = stringResource(open.title),
                            position = stringResource(R.string.position, page, steps.size - 1),
                            onBack = { onOpen(steps[page - 1]) },
                            confirmLabel = stringResource(R.string.next),
                            onConfirm = { answers.ifComplete { onOpen(steps[page + 1]) } },
                        )
                        if (open == OnboardingStep.SLEEP) SleepPage(profile, onChange, frame, onConnected = { showTargets = true }) else StepPage(open, profile, onChange, answers, frame)
                    }
                }
            }
        }
    }
}

/** Ein einzelner Schritt zum Ändern. Übernommen wird erst mit dem Knopf und nur, wenn alles stimmt. */
@Composable
fun ProfileEditScreen(step: OnboardingStep, profile: Profile, onSave: (Profile) -> Unit, onBack: () -> Unit) {
    var draft by rememberSaveable { mutableStateOf(profile) }
    val haptics = LocalHapticFeedback.current
    val answers = rememberAnswers(step, draft)
    val frame = StepFrame(stringResource(step.title), position = "", onBack, stringResource(R.string.save)) {
        answers.ifComplete {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            onSave(draft)
            onBack()
        }
    }
    StepPage(step, draft, { draft = it }, answers, frame)
}

@Composable
private fun rememberAnswers(step: OnboardingStep, profile: Profile): Answers<Answer> {
    val invalid = profile.invalidAnswers(Year.now().value)
    return rememberAnswers(step.answers.filter { it in invalid })
}

@Composable
private fun StepPage(step: OnboardingStep, profile: Profile, onChange: (Profile) -> Unit, answers: Answers<Answer>, frame: StepFrame) {
    when (step) {
        OnboardingStep.WELCOME -> error("Hier gibt es nichts zu ändern")
        OnboardingStep.GOAL -> GoalPage(profile, onChange, answers, frame)
        OnboardingStep.PRIORITIES -> PrioritiesPage(profile, onChange, frame)
        OnboardingStep.COMPLAINTS -> ComplaintsPage(profile, onChange, frame)
        OnboardingStep.ABOUT -> AboutPage(profile, onChange, answers, frame)
        OnboardingStep.WEIGHT -> WeightPage(profile, onChange, answers, frame)
        OnboardingStep.TRAINING -> TrainingPage(profile, onChange, answers, frame)
        OnboardingStep.PLACE -> PlacePage(profile, onChange, answers, frame)
        OnboardingStep.SLEEP -> SleepPage(profile, onChange, frame)
    }
}
