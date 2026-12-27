package io.github.aneskuki.gymapp.training

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.GymDevice
import io.github.aneskuki.gymapp.data.GymWithDevices
import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.gym.AnyMachine
import io.github.aneskuki.gymapp.domain.gym.AnyWeight
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.gym.SeatSettings
import io.github.aneskuki.gymapp.domain.gym.WeightSteps
import io.github.aneskuki.gymapp.domain.gym.above
import io.github.aneskuki.gymapp.domain.gym.below
import io.github.aneskuki.gymapp.domain.gym.weightDevice
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.devices
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.domain.profile.parseKilograms
import io.github.aneskuki.gymapp.domain.progress.Advice
import io.github.aneskuki.gymapp.domain.progress.HistoryKey
import io.github.aneskuki.gymapp.domain.progress.Target
import io.github.aneskuki.gymapp.domain.progress.adviceFor
import io.github.aneskuki.gymapp.domain.progress.historyKey
import io.github.aneskuki.gymapp.domain.progress.of
import io.github.aneskuki.gymapp.domain.progress.plateauWeeks
import io.github.aneskuki.gymapp.domain.training.DoneSet
import io.github.aneskuki.gymapp.domain.training.TrainedExercise
import io.github.aneskuki.gymapp.domain.training.Training
import io.github.aneskuki.gymapp.onboarding.kilogramsText
import io.github.aneskuki.gymapp.plans.reps
import io.github.aneskuki.gymapp.ui.BodyPicture
import io.github.aneskuki.gymapp.ui.BottomBar
import io.github.aneskuki.gymapp.ui.IconAction
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.MarkerHalf
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.Rolling
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SmallButton
import io.github.aneskuki.gymapp.ui.StepButton
import io.github.aneskuki.gymapp.ui.bouncyScroll
import io.github.aneskuki.gymapp.ui.crossfade
import io.github.aneskuki.gymapp.ui.glow
import io.github.aneskuki.gymapp.ui.pageChange
import io.github.aneskuki.gymapp.ui.posterSize
import io.github.aneskuki.gymapp.ui.rememberBounce
import io.github.aneskuki.gymapp.ui.rememberLast
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Guides
import java.time.Instant
import kotlinx.coroutines.flow.map

/** Was sich an der Übung ändern lässt, die gerade offen ist. */
interface SetActions {
    fun add(weightKg: Double, reps: Int)
    fun change(index: Int, weightKg: Double, reps: Int)
    fun delete(index: Int)

    /** Heute ein Satz mehr als geplant. */
    fun addExtra()

    fun restLonger()
    fun endRest()

    /** Sitz, Lehne und Polster an dem Gerät ändern, an dem man gerade sitzt. */
    fun openDevice()
}

/** Ein Vorschlag und das Studio, von dem er spricht. */
class ShownAdvice(val advice: Advice, val gymName: String?)

/** Das laufende Training. Die nächste Übung schiebt sich über die alte, jede hat ihren eigenen Stand. */
@Composable
fun TrainingPage(
    training: Training,
    shown: TrainedExercise,
    catalog: ExerciseCatalog,
    gyms: List<GymWithDevices>,
    complaints: Set<Complaint>,
    trainings: TrainingViewModel,
    onEnd: () -> Unit,
    onDiscard: () -> Unit,
    onOpenList: () -> Unit,
    onSwap: (TrainedExercise) -> Unit,
    onOpenDevice: (GymDevice) -> Unit,
    onBack: () -> Unit,
) {
    // Ab jetzt bleibt diese Übung stehen, auch wenn ihr letzter Satz geschafft ist.
    LaunchedEffect(shown.id) { if (trainings.shownId == null) trainings.shownId = shown.id }
    val isMuted = isRestMuted(training)
    val gym = gyms.find { it.gym.id == training.gymId }
    AnimatedContent(
        targetState = shown.id,
        transitionSpec = {
            fun place(id: String) = training.exercises.indexOfFirst { it.id == id }
            pageChange(forward = place(targetState) >= place(initialState), zIndex = place(targetState).toFloat())
        },
    ) { id ->
        val exercise = rememberLast(training.exercises.find { it.id == id }) ?: return@AnimatedContent
        val known = catalog[exercise.exerciseId]
        val device = known?.weightDevice?.let { kind -> gym?.devices?.find { it.kind == kind && it.isThere } }
        val key = known?.historyKey(training.gymId) ?: HistoryKey(exercise.exerciseId)
        val history = remember(exercise.exerciseId) { trainings.history(exercise.exerciseId) }.collectAsState(null).value
        val sessions = history?.of(key)
        val advice = remember(known, exercise.goal, history, key, device, complaints) {
            if (known == null || sessions == null || known.movement == Movement.CARDIO || known.movement == Movement.STRETCH) return@remember null
            // Ohne Gerät im Studio ist das Höchstgewicht nur geraten.
            val steps = device?.weights ?: (known.usualWeights ?: AnyWeight).copy(maxKg = Double.MAX_VALUE)
            adviceFor(known, exercise.goal, sessions, history - sessions.toSet(), steps, complaints, training.startedAt) ?: sessions.plateauWeeks()?.let(Advice::Plateau)
        }
        val actions = object : SetActions {
            override fun add(weightKg: Double, reps: Int) {
                val set = DoneSet(weightKg, reps, Instant.now())
                trainings.change(training) { it.withSet(id, set) }
            }

            override fun change(index: Int, weightKg: Double, reps: Int) =
                changeSets { sets -> sets.mapIndexed { place, set -> if (place == index) set.copy(weightKg = weightKg, reps = reps) else set } }

            override fun delete(index: Int) = trainings.change(training) { it.withoutSet(id, index) }

            override fun addExtra() = trainings.change(training) { all -> all.changed(id) { it.copy(goal = it.goal.withSets(it.sets.size + 1)) } }

            override fun restLonger() = trainings.change(training) { it.restLonger(REST_STEP, Instant.now()) }

            override fun endRest() = trainings.change(training) { it.copy(restEndsAt = null) }

            override fun openDevice() {
                device?.let(onOpenDevice)
            }

            private fun changeSets(change: (List<DoneSet>) -> List<DoneSet>) =
                trainings.change(training) { all -> all.changed(id) { it.copy(sets = change(it.sets)) } }
        }
        TrainingScreen(
            training = training,
            exercise = exercise,
            catalog = catalog,
            lastSets = sessions?.let { it.lastOrNull()?.sets.orEmpty() },
            isPerGym = key.gymId != null,
            advice = advice?.let { shownAdvice -> ShownAdvice(shownAdvice, gyms.find { it.gym.id == (shownAdvice as? Advice.Elsewhere)?.gymId }?.gym?.name) },
            weights = device?.weights ?: known?.usualWeights,
            seat = device?.takeIf { it.hasSeat }?.seat,
            isMuted = isMuted,
            actions = actions,
            onOpen = { trainings.shownId = it.id },
            onEnd = onEnd,
            onDiscard = onDiscard,
            onOpenList = onOpenList,
            onSwap = { onSwap(exercise) },
            onBack = onBack,
        )
    }
}

/** Übliche Stufen, wenn das Studio keine eigenen hat. `null`, wenn kein Gewicht dazugehört. */
private val Exercise.usualWeights: WeightSteps? get() = weightDevice?.weights ?: AnyMachine.takeIf { gear == Gear.MACHINE }

/** Am Kabelzug und an der Multipresse gibt es meist nichts einzustellen. Wer es doch tut, sieht es trotzdem. */
private val GymDevice.hasSeat get() = seat != SeatSettings() || (kind?.group == Device.Group.MACHINES && kind != Device.CABLE && kind != Device.SMITH_MACHINE)

/**
 * Eine Übung im laufenden Training. Oben der Körper, in der Mitte die Sätze, und unten in Reichweite des Daumens die
 * Werte für den nächsten Satz. Sie stehen schon so da wie beim letzten Mal.
 */
@Composable
fun TrainingScreen(
    training: Training,
    exercise: TrainedExercise,
    catalog: ExerciseCatalog,
    /** Vom letzten Mal, `null`, solange sie laden. */
    lastSets: List<DoneSet>?,
    /** Die Übung hat in jedem Studio einen eigenen Verlauf. */
    isPerGym: Boolean,
    /** Steht nur vor dem ersten Satz da. */
    advice: ShownAdvice?,
    /** `null`, wenn die Übung kein bekanntes Gerät hat, zum Beispiel mit dem eigenen Körper. */
    weights: WeightSteps?,
    /** `null`, wenn es an dem Gerät nichts einzustellen gibt. */
    seat: SeatSettings?,
    /** Mitteilungen sind aus. */
    isMuted: Boolean,
    actions: SetActions,
    onOpen: (TrainedExercise) -> Unit,
    onEnd: () -> Unit,
    onDiscard: () -> Unit,
    onOpenList: () -> Unit,
    onSwap: () -> Unit,
    onBack: () -> Unit,
) {
    val focus = LocalFocusManager.current
    val last = lastSets.orEmpty()
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    val edited = editing?.let { exercise.sets.getOrNull(it) }
    val start = edited?.let { it.weightKg to it.reps } ?: exercise.nextSet(last, firstKg = weights?.minKg ?: 0.0)
    // Verstellt gilt nur für diesen einen Satz.
    var changedKg by rememberSaveable(exercise.sets.size, editing) { mutableStateOf<Double?>(null) }
    var changedReps by rememberSaveable(exercise.sets.size, editing) { mutableStateOf<Int?>(null) }
    val kg = changedKg ?: start.first
    val reps = changedReps ?: start.second
    // „Beenden“ fragt unten, wie. Bis dahin läuft das Training weiter.
    var isLeaving by rememberSaveable { mutableStateOf(false) }
    val isAsking = !isLeaving && (edited != null || !exercise.isDone)
    // „Zurück“ schließt erst die Frage und das Ändern eines Satzes.
    fun back() = if (isLeaving) isLeaving = false else if (edited != null) editing = null else onBack()

    BoxWithConstraints(Modifier.fillMaxSize().then(AppTheme.current.pageBackground).imePadding()) {
        // Das Bild nimmt, was Sätze und Knöpfe übrig lassen. Mit offener Tastatur oder auf kleinen Bildschirmen bleibt ihm wenig.
        val rows = maxOf(exercise.goal.sets, exercise.sets.size)
        // Noch nichts eingestellt: Das ist nur vor dem ersten Satz eine Frage wert.
        val hasSeatRow = seat != null && (seat != SeatSettings() || exercise.sets.isEmpty())
        // Ist der Vorschlag angenommen, steht das neue Gewicht schon im Satz.
        val shownAdvice = advice?.takeIf { exercise.sets.isEmpty() && (it.advice.target == null || it.advice.target?.kg != kg) }
        val hasNote = advice == null && lastSets?.isEmpty() == true && exercise.sets.isEmpty() && weights != null
        val bars = WindowInsets.systemBars
        val controls = with(LocalDensity.current) { 196.dp + (if (hasNote || shownAdvice != null) 200 else 120).sp.toDp() + (if (shownAdvice?.hasButton == true && fontScale > 1.3f) 56.dp else 0.dp) + (bars.getTop(this) + bars.getBottom(this)).toDp() }
        val headerHeight by animateDpAsState(if (maxHeight < 720.dp) 140.dp else (maxHeight - controls - 60.dp * rows - if (hasSeatRow) SeatHeight else 0.dp).coerceIn(232.dp, 360.dp), Motion.page())
        Column(Modifier.fillMaxSize()) {
            Header(training, exercise, catalog, last.takeIf { lastSets != null }, isPerGym, headerHeight, actions, ::back) {
                focus.clearFocus()
                editing = null
                isLeaving = !isLeaving
            }
            Column(Modifier.weight(1f).clipToBounds().bouncyScroll(rememberScrollState(), rememberBounce())) {
                AnimatedVisibility(hasSeatRow, enter = expandVertically(Motion.quick()) + fadeIn(Motion.quick()), exit = shrinkVertically(Motion.page()) + fadeOut(Motion.quick())) {
                    SeatRow(rememberLast(seat) ?: SeatSettings(), actions::openDevice)
                }
                AnimatedVisibility(shownAdvice != null, enter = expandVertically(Motion.page()) + fadeIn(Motion.quick()), exit = shrinkVertically(Motion.page()) + fadeOut(Motion.quick())) {
                    rememberLast(shownAdvice)?.let { shown ->
                        AdviceRow(shown, exercise.goal, actions::openDevice) {
                            changedKg = it.kg
                            changedReps = it.reps
                        }
                    }
                }
                repeat(rows) { index ->
                    val done = exercise.sets.getOrNull(index)
                    val isCurrent = if (edited != null) index == editing else index == exercise.sets.size
                    when {
                        isCurrent -> SetRow(index, kg, reps, isDone = false, isCurrent = true)
                        done != null -> SetRow(index, done.weightKg, done.reps, isDone = true, isCurrent = false) { editing = index }
                        else -> {
                            val before = last.getOrNull(index)?.takeIf { last[index - 1].weightKg == kg }
                            SetRow(index, before?.weightKg ?: kg, before?.reps ?: reps, isDone = false, isCurrent = false)
                        }
                    }
                }
                if (hasNote) {
                    Text(
                        text = stringResource(R.string.first_time_note, exercise.goal.reps),
                        modifier = Modifier.padding(horizontal = PageMargin, vertical = 16.dp),
                        style = AppTheme.current.type.body,
                        color = AppTheme.current.colors.onBackground,
                    )
                }
                if (isMuted && training.restEndsAt != null) RestMutedNote()
            }
            AnimatedVisibility(isAsking, enter = expandVertically(Motion.quick()) + fadeIn(Motion.quick()), exit = shrinkVertically(Motion.quick()) + fadeOut(Motion.quick())) {
                val steps = weights ?: AnyWeight
                Column(Modifier.padding(start = PageMargin, end = PageMargin, top = 8.dp), Arrangement.spacedBy(8.dp)) {
                    Amount(
                        label = stringResource(R.string.weight),
                        unit = stringResource(R.string.unit_kg),
                        text = kilogramsText(kg),
                        isDecimal = true,
                        onType = { typed -> parseKilograms(typed)?.let { changedKg = it } },
                        onLess = { changedKg = steps.below(kg) },
                        onMore = { changedKg = steps.above(kg) },
                    )
                    Amount(
                        label = stringResource(R.string.reps),
                        unit = stringResource(R.string.reps_short),
                        text = "$reps",
                        isDecimal = false,
                        onType = { typed -> typed.toIntOrNull()?.takeIf { it > 0 }?.let { changedReps = it } },
                        onLess = { changedReps = (reps - 1).coerceAtLeast(1) },
                        onMore = { changedReps = reps + 1 },
                    )
                }
            }
            BottomBar {
                AnimatedVisibility(!isLeaving, enter = expandVertically(Motion.quick()) + fadeIn(Motion.quick()), exit = shrinkVertically(Motion.quick()) + fadeOut(Motion.quick())) {
                    Buttons(
                        exercise = exercise,
                        next = training.nextAfter(exercise.id),
                        catalog = catalog,
                        isEditing = edited != null,
                        isReady = lastSets != null,
                        onSave = {
                            val index = editing
                            if (edited != null && index != null) actions.change(index, kg, reps) else actions.add(kg, reps)
                            editing = null
                        },
                        onDelete = {
                            editing?.let(actions::delete)
                            editing = null
                        },
                        onExtra = actions::addExtra,
                        onOpen = onOpen,
                        onEnd = onEnd,
                        onOpenList = onOpenList,
                        onSwap = onSwap,
                    )
                }
                AnimatedVisibility(isLeaving, enter = expandVertically(Motion.quick()) + fadeIn(Motion.quick()), exit = shrinkVertically(Motion.quick()) + fadeOut(Motion.quick())) {
                    Column {
                        Text(
                            text = stringResource(R.string.training_leave_title),
                            modifier = Modifier.padding(bottom = 12.dp).semantics { heading() },
                            color = AppTheme.current.colors.onBackground,
                            style = AppTheme.current.type.large,
                        )
                        if (training.setCount > 0) MainButton(stringResource(R.string.training_save), onEnd)
                        DiscardButton(training, onDiscard)
                        SecondButton(stringResource(R.string.training_continue), { isLeaving = false })
                    }
                }
            }
        }
    }
    BackHandler(isLeaving || edited != null) { back() }
}

/** Der Körper als Säule, der Name greift ins Bild. Links steht, was geplant ist, rechts, was zuletzt war. In der Pause steht dort die Restzeit. */
@Composable
private fun Header(
    training: Training,
    exercise: TrainedExercise,
    catalog: ExerciseCatalog,
    last: List<DoneSet>?,
    isPerGym: Boolean,
    height: Dp,
    actions: SetActions,
    onBack: () -> Unit,
    onLeave: () -> Unit,
) {
    val theme = AppTheme.current
    val statusBar = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
    val rest = restLeft(training)
    BoxWithConstraints(Modifier.fillMaxWidth().height(statusBar + height)) {
        val (left, _, end) = Guides.map { maxWidth * it }
        val right = maxWidth * Guides[1]
        val isTall = height > 200.dp
        val buttonTop = if (isTall) 8.dp else 4.dp
        val buttonEnd = Modifier.align(Alignment.TopEnd).padding(top = statusBar + buttonTop, end = PageMargin)
        AnimatedContent(rest > 0, transitionSpec = { crossfade() }) { isResting ->
            if (isResting) {
                Box(Modifier.padding(top = statusBar + if (isTall) 0.dp else buttonTop).fillMaxWidth().height((height - NameHeight).coerceAtLeast(48.dp))) {
                    RestPanel(rest, training.restSeconds, height, actions::restLonger, actions::endRest)
                }
                return@AnimatedContent
            }
            Box(Modifier.fillMaxSize()) {
                BodyPicture(catalog.bodyOf(exercise.exerciseId), height, Modifier.padding(start = left).size(right - left, statusBar + height - 40.dp))
                // Ist es flach, fehlt der Platz. Die Werte vom letzten Mal stehen dann nur unten bei den Sätzen.
                if (isTall) {
                    Column(Modifier.padding(start = PageMargin - MarkerHalf, top = statusBar + 72.dp).width(left - PageMargin), Arrangement.spacedBy(12.dp)) {
                        MarkedLabel(stringResource(R.string.position, training.exercises.indexOf(exercise) + 1, training.exercises.size), isOneLine = true)
                        MarkedLabel("${exercise.goal.sets} × ${exercise.goal.reps}", isOneLine = true)
                    }
                    Column(Modifier.padding(start = right - MarkerHalf, top = statusBar + 72.dp).width(end - right + 64.dp), Arrangement.spacedBy(12.dp)) {
                        val best = last?.maxByOrNull { it.weightKg }
                        when {
                            best != null && best.weightKg > 0 -> MarkedLabel(stringResource(R.string.last_time, weightText(best.weightKg)), isOneLine = true)
                            best != null -> MarkedLabel(stringResource(R.string.last_time, "${last.maxOf { it.reps }} ${stringResource(R.string.reps_short)}"), isOneLine = true)
                            last != null -> MarkedLabel(stringResource(if (isPerGym) R.string.first_time_here else R.string.first_time), isOneLine = true)
                        }
                        MarkedLabel(durationText(training), isOneLine = true)
                    }
                }
            }
        }
        if (isTall) {
            SmallButton(stringResource(R.string.training_leave), onLeave, buttonEnd.widthIn(max = maxWidth - right - PageMargin - 8.dp))
        } else if (rest == 0) {
            // shortcut: In der flachen Pause steht hier „Pause beenden“, das Training endet dann über „Alle Übungen“. Stört das, braucht die Pause eine zweite Zeile.
            IconAction(R.drawable.ic_clear, stringResource(R.string.training_leave), onLeave, buttonEnd)
        }
        Box(Modifier.padding(top = statusBar).fillMaxSize()) {
            IconAction(R.drawable.ic_back, stringResource(R.string.back), onBack, Modifier.padding(start = PageMargin, top = buttonTop))
            val name = catalog.nameOf(exercise.exerciseId)
            BoxWithConstraints(Modifier.align(Alignment.BottomStart).padding(start = PageMargin, end = PageMargin, bottom = 10.dp).fillMaxWidth()) {
                Text(
                    text = name,
                    style = theme.type.title.copy(fontSize = posterSize(name, constraints.maxWidth, largest = 64.dp, wrapped = 38.dp), hyphens = Hyphens.None),
                    color = theme.colors.onBackground,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 2,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
    }
}

/** So viel Platz braucht der Name der Übung unten im Kopf höchstens. */
private val NameHeight = 98.dp

private val SeatHeight = 64.dp

/** Wie man sich das Gerät einstellt, auf denselben Messlinien wie die Sätze. Ein Tipp führt zum Ändern. */
@Composable
private fun SeatRow(seat: SeatSettings, onOpen: () -> Unit) {
    val theme = AppTheme.current
    val colors = theme.colors
    val values = listOfNotNull(
        seat.seat?.let { stringResource(R.string.seat) to it },
        seat.back?.let { stringResource(R.string.seat_back) to it },
        seat.pad?.let { stringResource(R.string.seat_pad) to it },
    )
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.seat_change), role = Role.Button, onClick = onOpen)
            .drawBehind { drawLine(colors.line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
            .heightIn(min = SeatHeight),
        contentAlignment = Alignment.CenterStart,
    ) {
        val (left, right, end) = Guides.map { maxWidth * it }
        val widths = listOf(left - PageMargin, right - left, end - right)
        Row(Modifier.padding(start = PageMargin), verticalAlignment = Alignment.CenterVertically) {
            values.forEachIndexed { place, (label, value) ->
                Column(Modifier.width(widths[place]).padding(end = 6.dp)) {
                    BasicText(label, style = theme.type.label.copy(color = colors.onBackground), maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = theme.type.label.fontSize))
                    Rolling(value) { Text("$it", color = colors.onBackground, maxLines = 1, style = theme.type.title.copy(fontSize = 28.sp, lineHeight = 1.1.em, fontFeatureSettings = "tnum")) }
                }
            }
            if (values.isEmpty()) Text(stringResource(R.string.seat_empty), Modifier.width(end - PageMargin), colors.onBackground, style = theme.type.body)
        }
        Box(Modifier.padding(start = end).size(48.dp), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_forward), contentDescription = null, tint = colors.onBackground)
        }
    }
}

private val ShownAdvice.hasButton get() = advice.target != null || advice is Advice.AtMaximum

/** Was die App rät und warum. Erst der Knopf ändert etwas. */
@Composable
private fun AdviceRow(shown: ShownAdvice, goal: SetGoal, onOpenDevice: () -> Unit, onTake: (Target) -> Unit) {
    val theme = AppTheme.current
    val advice = shown.advice
    val reason = when (advice) {
        is Advice.Increase -> {
            val reps = if (advice.trainings == 1) goal.maxReps + Advice.TooLightReps else goal.maxReps
            pluralStringResource(R.plurals.advice_increase, advice.trainings, advice.trainings, reps)
        }
        is Advice.MoreReps -> stringResource(R.string.advice_more_reps, advice.reps, weightText(advice.nextKg))
        is Advice.Soon -> pluralStringResource(R.plurals.advice_soon, advice.trainings, advice.trainings, goal.maxReps, weightText(advice.nextKg))
        is Advice.AtMaximum -> stringResource(R.string.advice_maximum, weightText(advice.maxKg))
        is Advice.Decrease -> stringResource(R.string.advice_decrease, goal.minReps)
        is Advice.EaseIn -> pluralStringResource(R.plurals.advice_ease_in, advice.weeks, advice.weeks)
        is Advice.Elsewhere -> stringResource(R.string.advice_elsewhere, shown.gymName ?: stringResource(R.string.gym_other), weightText(advice.kg))
        is Advice.Plateau -> pluralStringResource(R.plurals.advice_plateau, advice.weeks, advice.weeks)
    }
    val isBigStep = (advice as? Advice.Increase)?.isBigStep == true || (advice as? Advice.MoreReps)?.isBigStep == true
    val text = if (isBigStep) "$reason ${stringResource(R.string.advice_big_step)}" else reason
    val haptics = LocalHapticFeedback.current
    val button: @Composable () -> Unit = {
        advice.target?.let { target ->
            val label = if ((advice as? Advice.Increase)?.fromKg == 0.0) R.string.advice_take_extra else R.string.advice_take
            SmallButton(stringResource(label, weightText(target.kg)), {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onTake(target)
            })
        }
        if (advice is Advice.AtMaximum) SmallButton(stringResource(R.string.advice_change_weights), onOpenDevice)
    }
    val frame = Modifier
        .fillMaxWidth()
        .drawBehind { drawLine(theme.colors.line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
        .padding(horizontal = PageMargin, vertical = 12.dp)
    // Mit großer Schrift bliebe neben dem Knopf kaum Platz für den Text.
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(frame, Arrangement.spacedBy(10.dp)) {
            MarkedLabel(text)
            button()
        }
    } else {
        Row(frame, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            MarkedLabel(text, Modifier.weight(1f))
            button()
        }
    }
}

/** Ein Satz auf den Messlinien. Der jetzige glüht und ist größer, geschaffte haben ein glühendes Kästchen. Mit [onClick] lässt er sich ändern. */
@Composable
private fun SetRow(index: Int, kg: Double, reps: Int, isDone: Boolean, isCurrent: Boolean, onClick: (() -> Unit)? = null) {
    val theme = AppTheme.current
    val colors = theme.colors
    val heat by animateFloatAsState(if (isCurrent) 1f else 0f, Motion.quick())
    val check by animateFloatAsState(if (isDone) 1f else 0f, Motion.springy())
    val ink by animateColorAsState(if (isDone || isCurrent) colors.onBackground else colors.quiet, Motion.quick())
    val glow = glow()
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(isCurrent) { if (isCurrent) requester.bringIntoView() }

    val spoken = stringResource(R.string.set_row, index + 1, stringResource(R.string.set_value, weightText(kg), reps))
    val changeLabel = stringResource(R.string.set_change)
    val doneLabel = stringResource(R.string.summary)
    BoxWithConstraints(
        Modifier
            .bringIntoViewRequester(requester)
            .fillMaxWidth()
            .then(if (onClick == null) Modifier else Modifier.clickable(onClickLabel = changeLabel, role = Role.Button, onClick = onClick))
            .semantics(mergeDescendants = true) {
                contentDescription = spoken
                if (isDone) stateDescription = doneLabel
            }
            .drawBehind {
                drawRect(glow, alpha = heat)
                drawLine(colors.line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            }
            .heightIn(min = lerp(60.dp, 96.dp, heat)),
        contentAlignment = Alignment.CenterStart,
    ) {
        val (left, right, end) = Guides.map { maxWidth * it }
        val size = lerp(28.sp, 48.sp, heat)
        Row(Modifier.clearAndSetSemantics { }, verticalAlignment = Alignment.CenterVertically) {
            Figure("${index + 1}", null, stringResource(R.string.set), size, ink, isCurrent, Modifier.padding(start = PageMargin).width(left - PageMargin))
            Rolling(kg) { shown ->
                if (shown == 0.0) {
                    Figure(stringResource(R.string.bodyweight), null, null, size * .6f, ink, isCurrent, Modifier.width(right - left))
                } else {
                    Figure(kilogramsText(shown), stringResource(R.string.unit_kg), stringResource(R.string.unit_kg), size, ink, isCurrent, Modifier.width(right - left))
                }
            }
            Rolling(reps) { shown -> Figure("$shown", stringResource(R.string.reps_short), stringResource(R.string.reps_short), size, ink, isCurrent, Modifier.width(end - right)) }
            Box(
                Modifier.size(48.dp).border(1.5.dp, if (isCurrent) colors.onBackground else lerp(colors.quiet, colors.accent, check.coerceIn(0f, 1f)), theme.shapes.control),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .graphicsLayer {
                            scaleX = check
                            scaleY = check
                            alpha = check.coerceIn(0f, 1f)
                        }
                        .background(colors.accent, theme.shapes.control),
                    contentAlignment = Alignment.Center,
                ) { Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = colors.onBackground) }
            }
        }
    }
}

/** Eine Zahl. Im jetzigen Satz steht darunter, was sie bedeutet, sonst dahinter klein die Einheit. */
@Composable
private fun Figure(number: String, unit: String?, label: String?, size: TextUnit, color: Color, isCurrent: Boolean, modifier: Modifier) {
    val theme = AppTheme.current
    Column(modifier.padding(end = 6.dp)) {
        BasicText(
            text = buildAnnotatedString {
                append(number)
                if (unit != null && !isCurrent) withStyle(theme.type.label.toSpanStyle().copy(fontSize = .5.em)) { append(" $unit") }
            },
            style = theme.type.title.copy(color = color, fontSize = size, lineHeight = 1.1.em, fontFeatureSettings = "tnum"),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = size),
        )
        AnimatedVisibility(isCurrent && label != null, enter = expandVertically(Motion.quick()) + fadeIn(Motion.quick()), exit = shrinkVertically(Motion.quick()) + fadeOut(Motion.quick())) {
            BasicText(label.orEmpty(), style = theme.type.label.copy(color = color), maxLines = 1)
        }
    }
}

/** Ein großer Wert zwischen Minus und Plus. Ein Tipp auf die Zahl öffnet die Tastatur. */
@Composable
private fun Amount(label: String, unit: String, text: String, isDecimal: Boolean, onType: (String) -> Unit, onLess: () -> Unit, onMore: () -> Unit) {
    val theme = AppTheme.current
    val focus = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val interactions = remember { MutableInteractionSource() }
    val isTyping by interactions.collectIsFocusedAsState()
    var field by remember { mutableStateOf(TextFieldValue(text)) }
    // Nur beim Tippen gilt das Feld, sonst der Wert von außen.
    if (!isTyping && field.text != text) field = TextFieldValue(text)
    LaunchedEffect(isTyping) { if (isTyping) field = field.copy(selection = TextRange(0, field.text.length)) }
    fun step(change: () -> Unit) {
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        focus.clearFocus()
        change()
    }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        StepButton("−", stringResource(R.string.less, label), StepSize) { step(onLess) }
        Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            BasicTextField(
                value = field,
                onValueChange = { typed ->
                    val allowed = typed.text.filter { it.isDigit() || (isDecimal && it in ",.") }.take(if (isDecimal) 6 else 3)
                    field = typed.copy(text = allowed)
                    onType(allowed)
                },
                modifier = Modifier.width(IntrinsicSize.Min).alignByBaseline().semantics { contentDescription = label },
                textStyle = theme.type.title.copy(fontSize = 44.sp, lineHeight = 1.1.em, color = theme.colors.onBackground, fontFeatureSettings = "tnum"),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions { focus.clearFocus() },
                interactionSource = interactions,
                cursorBrush = SolidColor(theme.colors.accent),
            )
            Text(unit, Modifier.alignByBaseline(), theme.colors.onBackground, style = theme.type.section)
        }
        StepButton("+", stringResource(R.string.more, label), StepSize) { step(onMore) }
    }
}

private val StepSize = DpSize(80.dp, 64.dp)

@Composable
private fun Buttons(
    exercise: TrainedExercise,
    next: TrainedExercise?,
    catalog: ExerciseCatalog,
    isEditing: Boolean,
    isReady: Boolean,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onExtra: () -> Unit,
    onOpen: (TrainedExercise) -> Unit,
    onEnd: () -> Unit,
    onOpenList: () -> Unit,
    onSwap: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val focus = LocalFocusManager.current
    // Kurz nach einem Satz zählt kein Tipp, sonst trägt ein Doppeltipp zwei Sätze ein oder springt schon weiter.
    val settle = remember { Animatable(1f) }
    val before = remember { mutableIntStateOf(exercise.sets.size) }
    LaunchedEffect(exercise.sets.size) {
        if (before.intValue == exercise.sets.size) return@LaunchedEffect
        before.intValue = exercise.sets.size
        settle.snapTo(0f)
        settle.animateTo(1f, tween(400))
    }
    // Auch bis der letzte Tipp gespeichert ist, zählt keiner.
    var isSaving by remember(exercise.sets, isEditing) { mutableStateOf(false) }
    fun tap(action: () -> Unit) {
        if (!isReady || isSaving || settle.isRunning) return
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        focus.clearFocus()
        action()
    }
    fun change(action: () -> Unit) = tap {
        isSaving = true
        action()
    }

    Column {
        when {
            isEditing -> {
                MainButton(stringResource(R.string.save)) { change(onSave) }
                SecondButton(stringResource(R.string.set_delete), { change(onDelete) })
            }
            !exercise.isDone -> MainButton(stringResource(R.string.set_done)) { change(onSave) }
            else -> {
                if (next != null) {
                    MainButton(stringResource(R.string.training_next, catalog.nameOf(next.exerciseId))) { tap { onOpen(next) } }
                } else {
                    MainButton(stringResource(R.string.training_end)) { tap(onEnd) }
                }
                SecondButton(stringResource(R.string.set_extra), { tap(onExtra) })
            }
        }
        if (!isEditing) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondButton(stringResource(R.string.exercise_swap), onSwap, Modifier.weight(1f))
                SecondButton(stringResource(R.string.training_all), onOpenList, Modifier.weight(1f))
            }
        }
    }
}
