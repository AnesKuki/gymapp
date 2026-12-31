package io.github.aneskuki.gymapp.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.profile.Answer
import io.github.aneskuki.gymapp.domain.profile.Equipment
import io.github.aneskuki.gymapp.domain.profile.Goal
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.profile.TrainingPlace
import io.github.aneskuki.gymapp.ui.Answers
import io.github.aneskuki.gymapp.ui.BarHeight
import io.github.aneskuki.gymapp.ui.LavaCrust
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.MissingChoice
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.OneOf
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.PictureStrip
import io.github.aneskuki.gymapp.ui.PictureTile
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.StatusBarIcons
import io.github.aneskuki.gymapp.ui.TopBar
import io.github.aneskuki.gymapp.ui.WorldButtons
import io.github.aneskuki.gymapp.ui.WorldPage
import io.github.aneskuki.gymapp.ui.posterSize
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import io.github.aneskuki.gymapp.ui.theme.ProvideColors
import io.github.aneskuki.gymapp.ui.theme.onDark

/** Schwarze Kruste mit glühenden Rissen, darauf groß der Name der App. */
@Composable
fun WelcomePage(onStart: () -> Unit, onRestore: () -> Unit) = ProvideColors(AppTheme.current.colors.onDark()) {
    val theme = AppTheme.current
    StatusBarIcons(isLight = true)
    Box(Modifier.fillMaxSize().background(theme.colors.background)) {
        LavaCrust(Modifier.fillMaxSize())
        // Unter der kleinen Schrift glüht es nur noch schwach, sonst wäre sie über den Rissen schlecht zu lesen.
        val night = theme.colors.background
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.55f to night.copy(alpha = 0f), .76f to night.copy(alpha = .8f), 1f to night.copy(alpha = .55f))))
        Column(Modifier.fillMaxSize(), Arrangement.Bottom) {
            BoxWithConstraints(Modifier.padding(horizontal = PageMargin)) {
                val name = stringResource(R.string.app_name)
                Text(
                    text = name,
                    modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(name); heading() },
                    color = theme.colors.onBackground,
                    style = theme.type.title.copy(fontSize = posterSize(name, constraints.maxWidth, largest = 200.dp, wrapped = 60.dp)),
                )
            }
            Text(stringResource(R.string.welcome_text), Modifier.padding(horizontal = PageMargin).padding(top = 4.dp, bottom = 16.dp), theme.colors.onBackground, style = theme.type.body)
            WorldButtons(isDark = true) {
                MainButton(stringResource(R.string.welcome_start), onStart)
                SecondButton(stringResource(R.string.backup_restore), onRestore)
            }
        }
    }
}

private val Goal.photo
    get() = when (this) {
        Goal.BUILD_MUSCLE -> Photo.GOAL_MUSCLE
        Goal.LOSE_WEIGHT -> Photo.GOAL_LOSE
        Goal.STRENGTH -> Photo.GOAL_STRENGTH
        Goal.FITNESS -> Photo.GOAL_FITNESS
    }

/** So viel höher als die anderen ist der gewählte Streifen. */
private const val CHOSEN = 3.4f

/** Vier Bildstreifen, sonst nichts. Der Titel wird nur vorgelesen. */
@Composable
fun GoalPage(profile: Profile, onChange: (Profile) -> Unit, answers: Answers<Answer>, frame: StepFrame) = ProvideColors(AppTheme.current.colors.onDark()) {
    val theme = AppTheme.current
    // Glüht der oberste Streifen, ist es unter der Statusleiste hell.
    val isBrightOnTop = profile.goal == Goal.entries.first()
    StatusBarIcons(isLight = !isBrightOnTop)
    Column(Modifier.fillMaxSize().background(theme.colors.background)) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val density = LocalDensity.current
            // Der oberste Streifen reicht unter die Leiste mit dem Zurückknopf.
            val bar = with(density) { WindowInsets.statusBars.getTop(this).toDp() } + BarHeight - 28.dp
            val least = with(density) { (theme.type.large.fontSize * 1.2f).toDp() } + 28.dp
            val shares = Goal.entries.map { animateFloatAsState(if (it == profile.goal) CHOSEN else 1f, tween(550, easing = Motion.EaseOut)).value }
            val room = maxHeight - bar
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                Goal.entries.forEachIndexed { index, goal ->
                    val height = maxOf(least, room * (shares[index] / shares.sum()))
                    PictureStrip(
                        goal.photo, stringResource(goal.label), stringResource(goal.hint), goal == profile.goal, { onChange(profile.copy(goal = goal)) },
                        Modifier.height(if (index == 0) height + bar else height).padding(bottom = 1.dp),
                    )
                }
            }
            Box(Modifier.size(1.dp).clearAndSetSemantics { text = AnnotatedString(frame.title); heading() })
            TopBar("", frame.onBack, { 1000f }) { Text(frame.position, color = if (isBrightOnTop) theme.colors.background else theme.colors.onBackground, style = theme.type.label) }
        }
        WorldButtons(isDark = true) {
            Box(Modifier.padding(bottom = 4.dp)) { MissingChoice(Answer.GOAL, answers) }
            frame.buttons(this)
        }
    }
}

private val Equipment.photo
    get() = when (this) {
        Equipment.BARBELL_AND_BENCH -> Photo.GEAR_BENCH
        Equipment.DUMBBELLS -> Photo.GOAL_MUSCLE
        Equipment.CABLE -> Photo.GEAR_CABLE
        Equipment.MACHINES -> Photo.GEAR_MACHINES
        Equipment.PULL_UP_BAR -> Photo.GEAR_PULL_UP
        Equipment.TRAP_BAR -> Photo.GEAR_TRAP_BAR
    }

private const val SCAN_MILLIS = 900

/** Röntgenbilder der Geräte. Nach der Wahl des Orts fährt ein Lichtstrahl darüber, und was es dort gibt, glüht auf. */
@Composable
fun PlacePage(profile: Profile, onChange: (Profile) -> Unit, answers: Answers<Answer>, frame: StepFrame) {
    val colors = AppTheme.current.colors
    var isScanning by remember { mutableStateOf(false) }
    val beam = remember { Animatable(0f) }
    LaunchedEffect(profile.place, isScanning) {
        if (!isScanning) return@LaunchedEffect
        beam.snapTo(0f)
        beam.animateTo(1f, tween(SCAN_MILLIS, easing = LinearEasing))
        isScanning = false
    }
    WorldPage(
        title = frame.title,
        onBack = frame.onBack,
        buttons = frame.buttons,
        position = frame.position,
        colors = colors.onDark(colors.cold.first()),
        isDark = true,
        smallest = 360.dp,
        above = {
            Box(Modifier.padding(top = 16.dp)) {
                OneOf(TrainingPlace.entries, profile.place, { stringResource(it.label) }) {
                    isScanning = true
                    onChange(profile.withPlace(it))
                }
            }
            MissingChoice(Answer.PLACE, answers)
            SectionTitle(stringResource(R.string.equipment))
        },
    ) {
        val rows = Equipment.entries.chunked(2)
        val light = colors.onPanel
        val halo = colors.cold[1]
        Column(
            Modifier.fillMaxSize().drawWithContent {
                drawContent()
                if (!isScanning) return@drawWithContent
                val y = beam.value * size.height
                val glow = 48.dp.toPx()
                drawRect(Brush.verticalGradient(listOf(halo.copy(alpha = 0f), halo.copy(alpha = .7f), halo.copy(alpha = 0f)), y - glow, y + glow), Offset(0f, y - glow), Size(size.width, glow * 2))
                drawRect(light, Offset(0f, y), Size(size.width, 2.dp.toPx()))
            },
            Arrangement.spacedBy(1.dp),
        ) {
            rows.forEachIndexed { index, row ->
                Row(Modifier.weight(1f), Arrangement.spacedBy(1.dp)) {
                    row.forEach { item ->
                        PictureTile(
                            photo = item.photo,
                            label = stringResource(item.label),
                            isOn = item in profile.equipment,
                            // Jede Zeile wartet, bis der Strahl bei ihr ist.
                            delay = if (isScanning) SCAN_MILLIS * index / rows.size else 0,
                            onChange = { onChange(profile.copy(equipment = if (it) profile.equipment + item else profile.equipment - item)) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}
