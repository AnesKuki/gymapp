package io.github.aneskuki.gymapp.onboarding

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.profile.Answer
import io.github.aneskuki.gymapp.domain.profile.Experience
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.ui.Answers
import io.github.aneskuki.gymapp.ui.MissingChoice
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.OneOf
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.WorldPage
import io.github.aneskuki.gymapp.ui.rememberTick
import io.github.aneskuki.gymapp.ui.theme.AppColors
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.onDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Dunkel wie eine Feuerstelle: Für jeden Trainingstag glüht eine Kohle, die Dauer ist eine Zündschnur. */
@Composable
fun TrainingPage(profile: Profile, onChange: (Profile) -> Unit, answers: Answers<Answer>, frame: StepFrame) = WorldPage(
    title = frame.title,
    onBack = frame.onBack,
    buttons = frame.buttons,
    position = frame.position,
    colors = AppTheme.current.colors.onDark(),
    isDark = true,
    smallest = 150.dp,
    above = {
        SectionTitle(stringResource(R.string.experience))
        OneOf(Experience.entries, profile.experience, { stringResource(it.label) }) { onChange(profile.copy(experience = it)) }
        MissingChoice(Answer.EXPERIENCE, answers)

        SectionTitle(stringResource(R.string.training_days))
        Coals(profile.trainingDays) { onChange(profile.copy(trainingDays = it)) }
        MissingChoice(Answer.TRAINING_DAYS, answers)

        SectionTitle(stringResource(R.string.session_minutes))
        MissingChoice(Answer.SESSION_MINUTES, answers)
    },
) { Fuse(profile.sessionMinutes) { onChange(profile.copy(sessionMinutes = it)) } }

/** Tippt man die vierte Kohle an, glühen vier. Die erste allein gibt es nicht, sie gehört zum kleinsten Wert. */
@Composable
private fun Coals(days: Int?, onChange: (Int) -> Unit) {
    val theme = AppTheme.current
    val tick = rememberTick()
    val range = Profile.TRAINING_DAYS
    Row(Modifier.fillMaxWidth().widthIn(max = 480.dp).selectableGroup(), Arrangement.spacedBy(4.dp)) {
        for (day in 1..range.last) {
            val isHot = days != null && day <= days
            val heat by animateFloatAsState(if (isHot) 1f else 0f, Motion.springy())
            val choose = { tick(); onChange(day.coerceAtLeast(range.first)) }
            val action = Modifier.selectable(day == days, role = Role.RadioButton, onClick = choose)
            Box(Modifier.weight(1f).aspectRatio(.92f).then(if (day in range) action else Modifier.clearAndSetSemantics { }.then(action)), Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) { drawCoal(day, heat.coerceIn(0f, 1f), theme.colors) }
                Text(day.toString(), color = lerp(theme.colors.onBackground, theme.colors.night, heat.coerceIn(0f, 1f)), style = theme.type.section)
            }
        }
    }
}

/** Ein kantiges Stück Kohle, jedes etwas anders. */
private fun DrawScope.drawCoal(seed: Int, heat: Float, colors: AppColors) {
    val corners = 9
    fun corner(index: Int, share: Float): Offset {
        val wobble = .86f + .14f * sin(seed * 2.7f + index * 2.1f)
        val angle = 2 * PI.toFloat() * index / corners + seed
        return center + Offset(cos(angle) * size.width / 2 * wobble * share, sin(angle) * size.height / 2 * wobble * share)
    }
    val shape = Path().apply {
        for (index in 0 until corners) corner(index, 1f).let { if (index == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) }
        close()
    }
    val (dark, ember, light) = colors.heat
    drawPath(shape, lerp(colors.night, colors.stone, .35f))
    drawPath(shape, Brush.radialGradient(0f to light, .45f to lerp(ember, light, .35f), .8f to ember, 1f to dark, center = center, radius = size.minDimension * .56f), alpha = heat)
    // Bruchkanten
    val edge = lerp(lerp(colors.night, colors.stone, .75f), dark, heat)
    for (index in 0 until corners step 3) drawLine(edge, corner(index, .96f), corner(index + 1, .58f), 1.dp.toPx())
    drawPath(shape, edge, style = Stroke(1.dp.toPx()))
}

/** Die Zündschnur brennt bis zur gewählten Dauer. Ziehen oder tippen. */
@Composable
private fun Fuse(minutes: Int?, onChange: (Int) -> Unit) {
    val theme = AppTheme.current
    val tick = rememberTick()
    val options = Profile.SESSION_MINUTES
    val latest by rememberUpdatedState(minutes)
    val report by rememberUpdatedState(onChange)
    val burnt by animateFloatAsState(if (minutes == null) 0f else (options.indexOf(minutes) + .5f) / options.size, Motion.springy())
    Box(
        Modifier
            .fillMaxSize()
            .padding(horizontal = PageMargin)
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val option = options[(change.position.x / size.width * options.size).toInt().coerceIn(options.indices)]
                    if (option != latest) {
                        tick()
                        report(option)
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) { drawFuse(burnt.coerceIn(0f, 1f), theme.colors) }
        Row(Modifier.fillMaxSize().selectableGroup()) {
            options.forEach { option ->
                Box(Modifier.weight(1f).fillMaxHeight().selectable(option == minutes, role = Role.RadioButton) { tick(); onChange(option) }.padding(bottom = 12.dp), Alignment.BottomCenter) {
                    Text(stringResource(R.string.minutes, option), color = theme.colors.onBackground, textAlign = TextAlign.Center, style = theme.type.section)
                }
            }
        }
    }
}

private fun DrawScope.drawFuse(burnt: Float, colors: AppColors) {
    val (dark, ember, light) = colors.heat
    fun at(share: Float) = Offset(share * size.width, size.height * .36f + sin(share * PI.toFloat() * 5) * size.height * .14f)
    fun cord(from: Float, to: Float) = Path().apply {
        val steps = 80
        for (step in 0..steps) at(from + (to - from) * step / steps).let { if (step == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) }
    }
    drawPath(cord(burnt, 1f), lerp(colors.night, colors.stone, .8f), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
    if (burnt <= 0f) return
    val end = at(burnt)
    drawPath(cord(0f, burnt), Brush.horizontalGradient(listOf(dark, ember, light), 0f, end.x), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
    val glow = 34.dp.toPx()
    drawCircle(Brush.radialGradient(listOf(ember.copy(alpha = .8f), ember.copy(alpha = 0f)), end, glow), glow, end)
    for (ray in 0 until 10) {
        val angle = 2 * PI.toFloat() * ray / 10 + .3f
        val way = Offset(cos(angle), sin(angle))
        drawLine(light, end + way * 9.dp.toPx(), end + way * (if (ray % 2 == 0) 20.dp else 14.dp).toPx(), 2.dp.toPx(), StrokeCap.Round)
    }
    drawCircle(light, 7.dp.toPx(), end)
}
