package io.github.aneskuki.gymapp.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.util.lerp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.profile.Answer
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.profile.Sex
import io.github.aneskuki.gymapp.domain.profile.parseKilograms
import io.github.aneskuki.gymapp.ui.Answers
import io.github.aneskuki.gymapp.ui.ErrorText
import io.github.aneskuki.gymapp.ui.MissingChoice
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.NumberField
import io.github.aneskuki.gymapp.ui.OneOf
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.TypedNumber
import io.github.aneskuki.gymapp.ui.WorldPage
import io.github.aneskuki.gymapp.ui.dragSteps
import io.github.aneskuki.gymapp.ui.posterSize
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import java.time.Year
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest

/** Steht blass da, bis man die Zahl berührt. */
private const val START_HEIGHT = 175
private const val START_WEIGHT = 75.0

/** Höhe einer Ziffer, gemessen an der Schriftgröße. */
private const val DIGIT = .7f

private val RulerWidth = 44.dp

/** Papierhell. Die Größe ist eine einzige Zahl, die so hoch steht, wie man groß ist. */
@Composable
fun AboutPage(profile: Profile, onChange: (Profile) -> Unit, answers: Answers<Answer>, frame: StepFrame) {
    val years = Profile.birthYears(Year.now().value)
    val heightError = stringResource(R.string.error_height, Profile.HEIGHT_CM.first, Profile.HEIGHT_CM.last).takeIf { answers.isWrong(Answer.HEIGHT) }
    WorldPage(
        title = frame.title,
        onBack = frame.onBack,
        buttons = frame.buttons,
        position = frame.position,
        smallest = 260.dp,
        above = {
            SmallText(stringResource(R.string.sex), Modifier.padding(top = 16.dp, bottom = 6.dp))
            OneOf(Sex.entries, profile.sex, { stringResource(it.label) }) { onChange(profile.copy(sex = it)) }
            MissingChoice(Answer.SEX, answers)
            NumberField(
                label = stringResource(R.string.birth_year),
                value = profile.birthYear?.toString().orEmpty(),
                onChange = { onChange(profile.copy(birthYear = it.toIntOrNull())) },
                isLast = true,
                error = stringResource(R.string.error_birth_year, years.first.toString(), years.last.toString()).takeIf { answers.isWrong(Answer.BIRTH_YEAR) },
                scrollKey = answers.scrollKey(Answer.BIRTH_YEAR),
            )
            SmallText(stringResource(R.string.hint_height), Modifier.padding(top = 16.dp))
            ErrorText(heightError, answers.scrollKey(Answer.HEIGHT))
        },
    ) { TallNumber(profile.heightCm, heightError) { onChange(profile.copy(heightCm = it)) } }
}

@Composable
private fun TallNumber(heightCm: Int?, error: String?, onChange: (Int?) -> Unit) {
    val theme = AppTheme.current
    val range = Profile.HEIGHT_CM
    val shown = (heightCm ?: START_HEIGHT).coerceIn(range)
    val share by animateFloatAsState(.32f + .68f * (shown - range.first) / (range.last - range.first), Motion.quick())
    BoxWithConstraints(Modifier.fillMaxSize().dragSteps(Orientation.Vertical, 4.dp, shown, range) { onChange(it) }) {
        val density = LocalDensity.current
        // Oben bleibt Platz für die Beschriftung der Marke.
        val room = constraints.maxHeight - with(density) { 32.dp.toPx() }
        val style = theme.type.title.copy(fontWeight = FontWeight.Normal, letterSpacing = (-.07f).em, lineHeight = 1.em)
        val measurer = rememberTextMeasurer()
        val fontSize = remember(constraints, density, style) {
            val hundred = with(density) { 100.dp.toSp() }
            val width = measurer.measure("200", style.copy(fontSize = hundred)).size.width
            val fits = (constraints.maxWidth - with(density) { (PageMargin * 2 + RulerWidth).toPx() }) / width
            // Auf breiten Bildschirmen begrenzt die Höhe.
            hundred * minOf(fits, room * .5f / (with(density) { hundred.toPx() } * DIGIT))
        }
        val digit = with(density) { fontSize.toPx() } * DIGIT
        // Beim Tippen steht die Zahl in normaler Höhe da, sonst passt sie nicht über die Tastatur.
        val interactions = remember { MutableInteractionSource() }
        val isTyping by interactions.collectIsFocusedAsState()
        val stretch by animateFloatAsState(if (isTyping) 0f else 1f, Motion.quick())
        val view = remember { BringIntoViewRequester() }
        val keyboard = WindowInsets.ime
        val area by rememberUpdatedState(Rect(0f, constraints.maxHeight - digit * 1.2f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()))
        LaunchedEffect(isTyping) {
            // Die Tastatur schiebt sich hoch, und die Zahl steht ganz unten.
            if (isTyping) snapshotFlow { keyboard.getBottom(density) }.collectLatest { view.bringIntoView(area) }
        }
        val line = theme.colors.onBackground
        val mark = theme.colors.accent
        Canvas(Modifier.fillMaxSize().bringIntoViewRequester(view)) {
            val count = range.last - range.first
            for (cm in 0..count) {
                val y = size.height - room * (.32f + .68f * cm / count)
                val length = if ((range.first + cm) % 10 == 0) RulerWidth else if ((range.first + cm) % 5 == 0) RulerWidth * .6f else RulerWidth * .35f
                drawLine(line, Offset(size.width - length.toPx(), y), Offset(size.width, y), 1.dp.toPx())
            }
            val y = size.height - room * share
            drawLine(mark, Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
        }
        TypedNumber(
            label = stringResource(R.string.height),
            text = heightCm?.toString(),
            start = START_HEIGHT.toString(),
            isDecimal = false,
            style = style.copy(fontSize = fontSize),
            onType = { onChange(it.toIntOrNull()) },
            error = error,
            interactions = interactions,
            modifier = Modifier.layout { measurable, limits ->
                val number = measurable.measure(Constraints())
                val baseline = number[FirstBaseline]
                layout(limits.maxWidth, limits.maxHeight) {
                    number.placeWithLayer(PageMargin.roundToPx(), limits.maxHeight - baseline) {
                        transformOrigin = TransformOrigin(0f, baseline / number.height.toFloat())
                        scaleY = lerp(1f, (room * share - 4.dp.toPx()) / digit, stretch)
                    }
                }
            },
        )
        val locale = LocalConfiguration.current.locales[0]
        Text(
            text = stringResource(R.string.meters, String.format(locale, "%.2f", shown / 100.0)),
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = RulerWidth + 8.dp).graphicsLayer { translationY = -room * share - 4.dp.toPx() }.clearAndSetSemantics { },
            color = line,
            style = theme.type.label,
        )
    }
}

/** Ganz in Orange. Das Gewicht hängt als Scheiben an einer Hantelstange, erst das jetzige, dann das Ziel. */
@Composable
fun WeightPage(profile: Profile, onChange: (Profile) -> Unit, answers: Answers<Answer>, frame: StepFrame) {
    val base = AppTheme.current.colors
    val range = Profile.WEIGHT_KG
    var isTarget by rememberSaveable { mutableStateOf(false) }
    var isTargetChecked by rememberSaveable { mutableStateOf(false) }
    val saved = if (isTarget) profile.targetWeightKg else profile.weightKg
    fun change(kilograms: Double?) = onChange(if (isTarget) profile.copy(targetWeightKg = kilograms) else profile.copy(weightKg = kilograms))
    val answer = if (isTarget) Answer.TARGET_WEIGHT else Answer.WEIGHT
    val error = stringResource(R.string.error_weight, range.start.toInt(), range.endInclusive.toInt()).takeIf { answers.isWrong(answer) && (!isTarget || isTargetChecked) }
    val invalid = profile.invalidAnswers(Year.now().value)
    WorldPage(
        title = frame.title,
        onBack = frame.onBack,
        buttons = frame.buttons {
            val isNowFine = Answer.WEIGHT !in invalid
            // Nach dem jetzigen Gewicht kommt das Ziel, und bei einem Fehler zeigt die Seite den richtigen Wert.
            val isMissingTarget = isNowFine && !isTarget && profile.targetWeightKg == null
            if (!isNowFine) isTarget = false else if (Answer.TARGET_WEIGHT in invalid) isTarget = true
            if (isNowFine && !isMissingTarget) isTargetChecked = true
            if (!isMissingTarget) frame.onConfirm()
        },
        position = frame.position,
        colors = base.copy(background = base.accent, accent = base.onPanel, error = base.onBackground, quiet = base.onBackground, line = base.onBackground.copy(alpha = .3f)),
        smallest = 190.dp,
        above = {
            Box(Modifier.padding(top = 16.dp)) {
                OneOf(listOf(false, true), isTarget, { stringResource(if (it) R.string.goal else R.string.weight_now) }) { isTarget = it }
            }
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                val theme = AppTheme.current
                val text = saved?.let { kilogramsText(it) }
                // Ein neues Ziel fängt beim jetzigen Gewicht an.
                val start = profile.weightKg?.takeIf { isTarget && it in range } ?: START_WEIGHT
                val unit = stringResource(R.string.unit_kg)
                val room = constraints.maxWidth - with(LocalDensity.current) { 48.dp.roundToPx() }
                val size = posterSize((text ?: kilogramsText(start)).replace(Regex("\\d"), "0").padEnd(2, '0'), room, largest = 170.dp, wrapped = 1.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    key(isTarget) {
                        TypedNumber(
                            label = stringResource(if (isTarget) R.string.target_weight else R.string.weight),
                            text = text,
                            start = kilogramsText(start),
                            isDecimal = true,
                            style = theme.type.title.copy(fontSize = size, letterSpacing = (-.06f).em),
                            onType = { change(parseKilograms(it)) },
                            modifier = Modifier.alignByBaseline(),
                            error = error,
                        )
                    }
                    Text(unit, Modifier.alignByBaseline(), theme.colors.onBackground, style = theme.type.large)
                }
            }
            SmallText(stringResource(R.string.hint_weight))
            ErrorText(error, answers.scrollKey(answer))
        },
    ) {
        val shown = (saved ?: profile.weightKg ?: START_WEIGHT).coerceIn(range)
        Barbell(
            shown,
            Modifier.fillMaxSize().dragSteps(Orientation.Horizontal, 5.dp, (shown * 2).roundToInt(), (range.start * 2).toInt()..(range.endInclusive * 2).toInt()) { change(it / 2.0) },
        )
    }
}

/** Eine Scheibe: Gewicht, Durchmesser und Dicke. */
private class Plate(val kilograms: Double, val size: Dp, val width: Dp)

private val Plates = listOf(
    Plate(25.0, 150.dp, 20.dp), Plate(20.0, 150.dp, 16.dp), Plate(15.0, 126.dp, 14.dp), Plate(10.0, 104.dp, 12.dp),
    Plate(5.0, 78.dp, 10.dp), Plate(2.5, 58.dp, 8.dp), Plate(1.25, 44.dp, 6.dp), Plate(.5, 32.dp, 5.dp), Plate(.25, 24.dp, 4.dp),
)

private const val BAR_KG = 20

/** Die Scheiben auf einer Seite der Stange, die schwerste zuerst. */
private fun platesFor(kilograms: Double): List<Plate> {
    var rest = (kilograms - BAR_KG) / 2
    return Plates.flatMap { plate ->
        val count = (rest / plate.kilograms + 1e-6).toInt()
        rest -= count * plate.kilograms
        List(count) { plate }
    }
}

/** Neue Scheiben fallen von oben auf die Stange. */
@Composable
private fun Barbell(kilograms: Double, modifier: Modifier) {
    val color = AppTheme.current.colors.onBackground
    Box(modifier, Alignment.Center) {
        Box(Modifier.fillMaxWidth().height(10.dp).background(color))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val plates = platesFor(kilograms)
            for (isLeft in listOf(true, false)) {
                Row(
                    // In der Mitte bleibt der Griff frei.
                    Modifier.weight(1f).padding(start = if (isLeft) 0.dp else 40.dp, end = if (isLeft) 40.dp else 0.dp),
                    Arrangement.spacedBy(2.dp, if (isLeft) Alignment.End else Alignment.Start),
                    Alignment.CenterVertically,
                ) {
                    val indices = if (isLeft) plates.indices.reversed() else plates.indices
                    for (index in indices) key(index, plates[index].kilograms) { DroppingPlate(plates[index]) }
                }
            }
        }
    }
}

@Composable
private fun DroppingPlate(plate: Plate) {
    val drop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drop.animateTo(1f, Motion.springy()) }
    Box(
        Modifier
            .size(plate.width, plate.size)
            .graphicsLayer {
                translationY = (drop.value - 1) * 60.dp.toPx()
                alpha = drop.value.coerceIn(0f, 1f)
            }
            .background(AppTheme.current.colors.onBackground, RoundedCornerShape(3.dp)),
    )
}
