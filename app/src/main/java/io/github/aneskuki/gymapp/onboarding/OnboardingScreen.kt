package io.github.aneskuki.gymapp.onboarding

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.ai.KeyScreen
import io.github.aneskuki.gymapp.ai.KeyViewModel
import io.github.aneskuki.gymapp.backup.BackupScreen
import io.github.aneskuki.gymapp.domain.profile.Answer
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.domain.profile.Equipment
import io.github.aneskuki.gymapp.domain.profile.Experience
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.domain.profile.Goal
import io.github.aneskuki.gymapp.domain.profile.OnboardingStep
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.profile.Sex
import io.github.aneskuki.gymapp.domain.profile.TrainingPlace
import io.github.aneskuki.gymapp.domain.profile.parseKilograms
import io.github.aneskuki.gymapp.health.HealthConnectReader
import io.github.aneskuki.gymapp.ui.Answers
import io.github.aneskuki.gymapp.ui.AnyOf
import io.github.aneskuki.gymapp.ui.CheckRow
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.MissingChoice
import io.github.aneskuki.gymapp.ui.NumberField
import io.github.aneskuki.gymapp.ui.OneOf
import io.github.aneskuki.gymapp.ui.RadioRow
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.Stepper
import io.github.aneskuki.gymapp.ui.pageChange
import io.github.aneskuki.gymapp.ui.rememberAnswers
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import java.time.Year

@get:StringRes
private val OnboardingStep.title
    get() = when (this) {
        OnboardingStep.GOAL -> R.string.step_goal
        OnboardingStep.ABOUT -> R.string.step_about
        OnboardingStep.TRAINING -> R.string.step_training
        OnboardingStep.PLACE -> R.string.step_place
        OnboardingStep.PRIORITIES -> R.string.step_priorities
        OnboardingStep.SLEEP -> R.string.step_sleep
    }

/**
 * Führt durch alle Schritte bis zu den Tageszielen. [onOpen] bekommt den nächsten Schritt oder `null`, wenn alles fertig ist.
 * Wer schon ein Backup hat, kommt vom ersten Schritt aus direkt dorthin.
 */
@Composable
fun OnboardingScreen(step: OnboardingStep, profile: Profile, key: KeyViewModel, onChange: (Profile) -> Unit, onOpen: (OnboardingStep?) -> Unit, onRestored: () -> Unit) {
    val steps = OnboardingStep.entries
    val previous = steps.getOrNull(step.ordinal - 1)
    var showTargets by rememberSaveable { mutableStateOf(false) }
    var isAddingKey by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = previous != null) { if (isAddingKey) isAddingKey = false else if (showTargets) showTargets = false else onOpen(previous) }

    var isRestoring by rememberSaveable { mutableStateOf(false) }
    val page = when {
        isRestoring -> steps.size + 1
        isAddingKey -> steps.size + 2
        showTargets -> steps.size
        else -> step.ordinal
    }
    AnimatedContent(page, transitionSpec = { pageChange(forward = targetState > initialState, zIndex = targetState.toFloat()) }) { shown ->
        if (shown == steps.size + 2) {
            KeyScreen(key, onSaved = { isAddingKey = false }, onBack = { isAddingKey = false })
        } else if (shown == steps.size + 1) {
            BackupScreen(canSave = false, onRestored = onRestored, onBack = { isRestoring = false })
        } else if (shown == steps.size) {
            OnboardingTargetsScreen(
                profile = profile,
                hasKey = !key.lastFour.collectAsState().value.isNullOrEmpty(),
                onOpenKey = if (profile.isAdult(Year.now().value)) ({ isAddingKey = true }) else null,
                onBack = { showTargets = false },
                onDone = { onOpen(null) },
            )
        } else {
            StepPage(steps[shown], profile, onChange, onOpen, onFinish = { showTargets = true }, onRestore = { isRestoring = true })
        }
    }
}

@Composable
private fun StepPage(
    step: OnboardingStep,
    profile: Profile,
    onChange: (Profile) -> Unit,
    onOpen: (OnboardingStep) -> Unit,
    onFinish: () -> Unit,
    onRestore: () -> Unit,
) {
    val steps = OnboardingStep.entries
    val previous = steps.getOrNull(step.ordinal - 1)
    val answers = rememberAnswers(step, profile)
    FormPage(
        title = stringResource(step.title),
        position = stringResource(R.string.position, step.ordinal + 1, steps.size),
        onBack = previous?.let { { onOpen(it) } },
        buttons = {
            if (step == OnboardingStep.SLEEP) {
                ConnectButtons(onDone = onFinish)
            } else {
                MainButton(stringResource(R.string.next)) { answers.ifComplete { onOpen(steps[step.ordinal + 1]) } }
                if (previous == null) SecondButton(stringResource(R.string.backup_restore), onRestore)
            }
        },
    ) {
        StepContent(step, profile, onChange, answers)
        if (step == OnboardingStep.SLEEP) SamsungHealthInfo()
    }
}

/** Ein einzelner Schritt zum Ändern. Übernommen wird erst mit dem Knopf und nur, wenn alles stimmt. */
@Composable
fun ProfileEditScreen(step: OnboardingStep, profile: Profile, onSave: (Profile) -> Unit, onBack: () -> Unit) {
    var draft by rememberSaveable { mutableStateOf(profile) }
    val haptics = LocalHapticFeedback.current
    val answers = rememberAnswers(step, draft)
    FormPage(
        title = stringResource(if (step == OnboardingStep.SLEEP) R.string.sleep_goal else step.title),
        onBack = onBack,
        buttons = {
            MainButton(stringResource(R.string.save)) {
                answers.ifComplete {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onSave(draft)
                    onBack()
                }
            }
        },
    ) {
        StepContent(step, draft, { draft = it }, answers)
    }
}

@Composable
private fun rememberAnswers(step: OnboardingStep, profile: Profile): Answers<Answer> {
    val invalid = profile.invalidAnswers(Year.now().value)
    return rememberAnswers(step.answers.filter { it in invalid })
}

@Composable
private fun StepContent(step: OnboardingStep, profile: Profile, onChange: (Profile) -> Unit, answers: Answers<Answer>) {
    when (step) {
        OnboardingStep.GOAL -> GoalStep(profile, onChange, answers)
        OnboardingStep.ABOUT -> AboutStep(profile, onChange, answers)
        OnboardingStep.TRAINING -> TrainingStep(profile, onChange, answers)
        OnboardingStep.PLACE -> PlaceStep(profile, onChange, answers)
        OnboardingStep.PRIORITIES -> PrioritiesStep(profile, onChange)
        OnboardingStep.SLEEP -> Stepper(
            label = stringResource(R.string.sleep_goal),
            value = hoursText(profile.sleepGoalMinutes),
            lessLabel = stringResource(R.string.sleep_less),
            moreLabel = stringResource(R.string.sleep_more),
            onLess = { onChange(profile.withLessSleep()) },
            onMore = { onChange(profile.withMoreSleep()) },
        )
    }
}

@Composable
private fun GoalStep(profile: Profile, onChange: (Profile) -> Unit, answers: Answers<Answer>) {
    Column(Modifier.padding(top = 16.dp).selectableGroup()) {
        Goal.entries.forEach { goal ->
            RadioRow(stringResource(goal.label), stringResource(goal.hint), goal == profile.goal) { onChange(profile.copy(goal = goal)) }
        }
    }
    MissingChoice(Answer.GOAL, answers)
}

@Composable
private fun AboutStep(profile: Profile, onChange: (Profile) -> Unit, answers: Answers<Answer>) {
    val years = Profile.birthYears(Year.now().value)
    val weights = Profile.WEIGHT_KG
    val weightError = stringResource(R.string.error_weight, weights.start.toInt(), weights.endInclusive.toInt())

    SmallText(stringResource(R.string.sex), Modifier.padding(top = 16.dp, bottom = 6.dp))
    OneOf(Sex.entries, profile.sex, { stringResource(it.label) }) { onChange(profile.copy(sex = it)) }
    MissingChoice(Answer.SEX, answers)

    NumberField(
        label = stringResource(R.string.birth_year),
        value = profile.birthYear?.toString().orEmpty(),
        onChange = { onChange(profile.copy(birthYear = it.toIntOrNull())) },
        error = stringResource(R.string.error_birth_year, years.first.toString(), years.last.toString()).takeIf { answers.isWrong(Answer.BIRTH_YEAR) },
        scrollKey = answers.scrollKey(Answer.BIRTH_YEAR),
    )
    NumberField(
        label = stringResource(R.string.height),
        value = profile.heightCm?.toString().orEmpty(),
        onChange = { onChange(profile.copy(heightCm = it.toIntOrNull())) },
        unit = stringResource(R.string.unit_cm),
        error = stringResource(R.string.error_height, Profile.HEIGHT_CM.first, Profile.HEIGHT_CM.last).takeIf { answers.isWrong(Answer.HEIGHT) },
        scrollKey = answers.scrollKey(Answer.HEIGHT),
    )
    NumberField(
        label = stringResource(R.string.weight),
        value = profile.weightKg?.let { kilogramsText(it) }.orEmpty(),
        onChange = { onChange(profile.copy(weightKg = parseKilograms(it))) },
        unit = stringResource(R.string.unit_kg),
        decimal = true,
        error = weightError.takeIf { answers.isWrong(Answer.WEIGHT) },
        scrollKey = answers.scrollKey(Answer.WEIGHT),
    )
    NumberField(
        label = stringResource(R.string.target_weight),
        value = profile.targetWeightKg?.let { kilogramsText(it) }.orEmpty(),
        onChange = { onChange(profile.copy(targetWeightKg = parseKilograms(it))) },
        unit = stringResource(R.string.unit_kg),
        decimal = true,
        isLast = true,
        error = weightError.takeIf { answers.isWrong(Answer.TARGET_WEIGHT) },
        scrollKey = answers.scrollKey(Answer.TARGET_WEIGHT),
    )
}

@Composable
private fun TrainingStep(profile: Profile, onChange: (Profile) -> Unit, answers: Answers<Answer>) {
    SectionTitle(stringResource(R.string.experience))
    OneOf(Experience.entries, profile.experience, { stringResource(it.label) }) { onChange(profile.copy(experience = it)) }
    MissingChoice(Answer.EXPERIENCE, answers)

    SectionTitle(stringResource(R.string.training_days))
    OneOf(Profile.TRAINING_DAYS.toList(), profile.trainingDays, { it.toString() }) { onChange(profile.copy(trainingDays = it)) }
    MissingChoice(Answer.TRAINING_DAYS, answers)

    SectionTitle(stringResource(R.string.session_minutes))
    OneOf(Profile.SESSION_MINUTES, profile.sessionMinutes, { stringResource(R.string.minutes, it) }) { onChange(profile.copy(sessionMinutes = it)) }
    MissingChoice(Answer.SESSION_MINUTES, answers)
}

@Composable
private fun PlaceStep(profile: Profile, onChange: (Profile) -> Unit, answers: Answers<Answer>) {
    Column(Modifier.padding(top = 16.dp)) {
        OneOf(TrainingPlace.entries, profile.place, { stringResource(it.label) }) { onChange(profile.withPlace(it)) }
    }
    MissingChoice(Answer.PLACE, answers)

    SectionTitle(stringResource(R.string.equipment))
    Equipment.entries.forEach { item ->
        CheckRow(stringResource(item.label), item in profile.equipment) { isChecked ->
            onChange(profile.copy(equipment = if (isChecked) profile.equipment + item else profile.equipment - item))
        }
    }
}

@Composable
private fun PrioritiesStep(profile: Profile, onChange: (Profile) -> Unit) {
    SectionTitle(stringResource(R.string.focus_areas))
    AnyOf(FocusArea.entries, profile.focusAreas, { stringResource(it.label) }, { onChange(profile.copy(focusAreas = it)) })

    SectionTitle(stringResource(R.string.complaints))
    AnyOf(
        options = Complaint.entries,
        selected = profile.complaints,
        label = { stringResource(it.label) },
        onChange = { onChange(profile.copy(complaints = it)) },
        none = stringResource(R.string.complaints_none),
    )
    SmallText(stringResource(R.string.complaints_hint), Modifier.padding(top = 12.dp))
}

@Composable
private fun isHealthConnectAvailable() = HealthConnectClient.getSdkStatus(LocalContext.current) == HealthConnectClient.SDK_AVAILABLE

@Composable
private fun SamsungHealthInfo() {
    val theme = AppTheme.current
    SectionTitle(stringResource(R.string.samsung_connect))
    if (!isHealthConnectAvailable()) {
        Text(stringResource(R.string.health_unavailable), style = theme.type.body, color = theme.colors.onBackground)
        return
    }
    Text(stringResource(R.string.samsung_connect_text), style = theme.type.body, color = theme.colors.onBackground)
    listOf(R.string.health_steps, R.string.health_sleep, R.string.samsung_body, R.string.samsung_pulse, R.string.watch_workouts).forEach {
        Text(stringResource(it), style = theme.type.body, color = theme.colors.onBackground, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp))
        HorizontalDivider(color = theme.colors.line)
    }
    SmallText(stringResource(R.string.samsung_connect_privacy), Modifier.padding(top = 12.dp))
}

/** Egal, was im Fenster von Health Connect erlaubt wird: Danach geht es weiter, ändern lässt es sich später. */
@Composable
private fun ConnectButtons(onDone: () -> Unit) {
    if (!isHealthConnectAvailable()) {
        MainButton(stringResource(R.string.next), onDone)
        return
    }
    val context = LocalContext.current
    val reader = remember { HealthConnectReader(HealthConnectClient.getOrCreate(context)) }
    val permissionDialog = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { onDone() }
    MainButton(stringResource(R.string.connect)) { permissionDialog.launch(reader.permissions()) }
    SecondButton(stringResource(R.string.later), onDone)
}
