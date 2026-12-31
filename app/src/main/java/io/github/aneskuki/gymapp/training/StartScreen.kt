package io.github.aneskuki.gymapp.training

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.GymWithDevices
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.gym.Replacement
import io.github.aneskuki.gymapp.domain.gym.replacements
import io.github.aneskuki.gymapp.domain.gym.with
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.exercises.body
import io.github.aneskuki.gymapp.exercises.isGerman
import io.github.aneskuki.gymapp.gyms.label
import io.github.aneskuki.gymapp.gyms.name
import io.github.aneskuki.gymapp.plans.body
import io.github.aneskuki.gymapp.plans.facts
import io.github.aneskuki.gymapp.plans.label
import io.github.aneskuki.gymapp.plans.restingGrounds
import io.github.aneskuki.gymapp.ui.Figure
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.Marker
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.MuscleThumb
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.PosterCard
import io.github.aneskuki.gymapp.ui.PosterSkeleton
import io.github.aneskuki.gymapp.ui.RadioRow
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.crossfade
import io.github.aneskuki.gymapp.ui.fullWidth
import io.github.aneskuki.gymapp.ui.glow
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
    catalog: ExerciseCatalog,
    gyms: List<GymWithDevices>,
    gymId: String?,
    complaints: Set<Complaint>,
    onSelectGym: (String) -> Unit,
    /** Bekommt das Workout so, wie es in diesem Studio geht. */
    onStart: (Workout?) -> Unit,
    onChooseOther: () -> Unit,
    onBack: () -> Unit,
) {
    val theme = AppTheme.current
    val haptics = LocalHapticFeedback.current
    val gym = gyms.find { it.gym.id == gymId }
    val replacements = remember(workout, catalog, gym, complaints) {
        gym?.available?.let { workout?.replacements(it, complaints, catalog) }.orEmpty()
    }
    // Was trotzdem so bleiben soll, zum Beispiel, weil das Gerät nur in der Liste fehlt.
    var keptIds by rememberSaveable(gymId) { mutableStateOf(emptyList<String>()) }
    var isPicked by remember { mutableStateOf(false) }
    val today = workout?.with(replacements.filter { it.plannedId !in keptIds })
    FormPage(
        title = workout?.name ?: stringResource(R.string.training_free),
        onBack = onBack,
        scene = Photo.START,
        coverHeight = 400.dp,
        buttons = {
            MainButton(stringResource(R.string.training_start)) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onStart(today)
            }
            SecondButton(stringResource(R.string.training_other), onChooseOther)
        },
    ) {
        if (today == null) {
            Note(stringResource(R.string.training_free_note))
        } else {
            FlowRow(Modifier.riseIn(0).padding(top = 20.dp), Arrangement.spacedBy(24.dp), Arrangement.spacedBy(4.dp)) {
                today.facts().forEach { MarkedLabel(it) }
                val missing = replacements.flatMapTo(mutableSetOf()) { it.missing }.size
                if (missing > 0) MarkedLabel(pluralStringResource(R.plurals.devices_missing, missing, missing))
            }
            AnimatedContent(today.exercises.map { catalog.nameOf(it.exerciseId) }.joinToString(), Modifier.riseIn(1).padding(top = 12.dp), transitionSpec = { crossfade() }) {
                Text(it, color = theme.colors.onBackground, style = theme.type.body)
            }
        }
        if (gyms.isNotEmpty()) {
            GroupTitle(stringResource(R.string.training_where))
            Column(Modifier.riseIn(2).selectableGroup()) {
                gyms.forEach { (gym, devices) ->
                    val count = devices.count { it.isThere }
                    RadioRow(gym.name, pluralStringResource(R.plurals.devices, count, count), gym.id == gymId) {
                        isPicked = true
                        onSelectGym(gym.id)
                    }
                }
            }
        }
        if (gym != null && replacements.isNotEmpty()) {
            key(gymId) {
                Replacements(stringResource(R.string.replace_title), gym.gym.name, replacements, keptIds, isPicked) { id, isReplaced -> keptIds = if (isReplaced) keptIds - id else keptIds + id }
            }
        }
    }
}

/** Mit [isPicked] hat man das Studio gerade gewählt, dann scrollt die Seite hierher. */
@Composable
fun Replacements(title: String, gymName: String, replacements: List<Replacement>, keptIds: List<String>, isPicked: Boolean, onChange: (String, Boolean) -> Unit) {
    val figure = rememberFigure()
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) {
        if (!isPicked) return@LaunchedEffect
        // Erst nach dem nächsten Bild steht fest, wo der Abschnitt liegt.
        withFrameNanos { }
        requester.bringIntoView()
    }
    Column(Modifier.bringIntoViewRequester(requester)) {
        GroupTitle(title, Modifier.riseIn(0))
        replacements.forEachIndexed { order, it ->
            ReplacementRow(it, gymName, figure, it.plannedId !in keptIds, Modifier.riseIn(order + 1)) { isReplaced -> onChange(it.plannedId, isReplaced) }
        }
    }
}

/** Oben die alte Übung, durchgestrichen, darunter die von heute. Ohne den Haken bleibt es bei der alten. */
@Composable
private fun ReplacementRow(replacement: Replacement, gymName: String, figure: Figure, isReplaced: Boolean, modifier: Modifier, onChange: (Boolean) -> Unit) {
    val theme = AppTheme.current
    val colors = theme.colors
    val haptics = LocalHapticFeedback.current
    val isGerman = isGerman()
    val (_, old, missing, new) = replacement
    val glow = glow()
    var isShown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { isShown = true }
    // Der Strich und die Glut laufen erst los, wenn die Zeile schon steht.
    val heat by animateFloatAsState(if (new != null && isReplaced && isShown) 1f else 0f, tween(420, delayMillis = if (isShown) 0 else 300, easing = Motion.EaseOut))
    val gone = stringResource(R.string.replace_missing, missing.map { stringResource(it.label) }.joinToString(), gymName)
    val spoken = new?.let { stringResource(R.string.replace_spoken, it.name(isGerman), old.name(isGerman), gone) }
    val toggle = if (new == null || spoken == null) {
        Modifier.semantics(mergeDescendants = true) { }
    } else {
        Modifier
            .toggleable(isReplaced, role = Role.Checkbox) {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onChange(it)
            }
            .semantics { contentDescription = spoken }
    }
    Row(
        modifier = modifier
            .fullWidth()
            .fillMaxWidth()
            .then(toggle)
            .drawBehind {
                clipRect(right = size.width * heat) { drawRect(glow) }
                drawLine(colors.line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            }
            .heightIn(min = 104.dp)
            .padding(horizontal = PageMargin, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MuscleThumb(figure, (new ?: old).body(), 72.dp)
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            if (new != null) {
                Text(
                    text = old.name(isGerman),
                    modifier = Modifier.drawWithContent {
                        drawContent()
                        drawLine(colors.onBackground, Offset(0f, size.height * .55f), Offset(size.width * heat, size.height * .55f), 1.5.dp.toPx())
                    },
                    color = colors.onBackground,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    style = theme.type.body,
                )
            }
            Text((new ?: old).name(isGerman), color = lerp(if (new == null) colors.onBackground else colors.quiet, colors.onBackground, heat), style = theme.type.section)
            Text(if (new == null) "$gone ${stringResource(R.string.replace_none)}" else gone, color = colors.onBackground, style = theme.type.label)
        }
        if (new != null) Marker(isReplaced, theme.shapes.marker)
    }
}

/** Alle Workouts zur Auswahl, der aktive Plan zuerst. [onPick] bekommt `null` für ein freies Training. */
@Composable
fun WorkoutPickScreen(plans: List<Plan>, workouts: List<Workout>, catalog: ExerciseCatalog?, onPick: (Workout?) -> Unit, onBack: () -> Unit) {
    val figure = rememberFigure()
    FormPage(
        title = stringResource(R.string.training_which),
        onBack = onBack,
        scene = Photo.PICK,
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
