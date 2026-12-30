package io.github.aneskuki.gymapp.nutrition

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.ui.theme.AppColors
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Guides
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.currentCoroutineContext

private const val SHORTEST = 900
private const val LONGEST = 2500

/** Die Seite soll erst stehen, bevor es losgeht. Die Pause zählt mit. */
private const val PAUSE = 150

/** Wie lange die Glut steigt: je mehr dazukommt, desto länger. Ab einem Drittel des Tagesziels bleibt es bei [LONGEST]. */
internal fun riseMillis(change: Double, goal: Int): Int =
    if (goal <= 0) SHORTEST else (SHORTEST + (LONGEST - SHORTEST) * (abs(change) * 3 / goal).coerceAtMost(1.0)).roundToInt()

private fun easeInOut(part: Float) = .5f - .5f * cos(PI.toFloat() * part)

/** Der Weg vom alten zum neuen Stand. Glut, Zahlen und Balken lesen alle hier, damit sie zusammen ankommen. */
@Stable
class Rise(start: Nutrients) {
    var shown by mutableStateOf(start)
        private set
    var from = start
        private set
    var to = start
        private set

    /** Läuft gleichmäßig von 0 bis 1. */
    var progress by mutableFloatStateOf(1f)
        private set

    suspend fun riseTo(target: Nutrients, goal: Int) {
        if (target == shown) return
        from = shown
        to = target
        progress = 0f
        animate(0f, 1f, animationSpec = tween(riseMillis(to.kcal - from.kcal, goal) - PAUSE, PAUSE, LinearEasing)) { value, _ ->
            progress = value
            val part = easeInOut(value).toDouble()
            shown = if (value == 1f) to else from * (1 - part) + to * part
        }
    }

    companion object {
        val Saver = listSaver<Rise, Double>({ listOf(it.shown.kcal, it.shown.protein, it.shown.carbs, it.shown.fat) }) { (kcal, protein, carbs, fat) ->
            Rise(Nutrients(kcal, protein, carbs, fat))
        }
    }
}

/** Beginnt bei null. Wer nach dem Eintragen zurückkommt, sieht es vom alten Stand aus steigen. */
@Composable
fun rememberRise(target: Nutrients, goal: Int): Rise {
    val rise = rememberSaveable(saver = Rise.Saver) { Rise(Nutrients()) }
    LaunchedEffect(target, goal) { rise.riseTo(target, goal) }
    return rise
}

/** Sekunden für die ruhige Bewegung, 30 Bilder pro Sekunde reichen dafür. Steht still, wenn Animationen im Handy aus sind. */
@Composable
private fun rememberSeconds(): () -> Float {
    var seconds by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        if (currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        val start = withInfiniteAnimationFrameMillis { it }
        while (true) {
            withInfiniteAnimationFrameMillis { now ->
                val passed = (now - start) / 1000f
                if (passed - seconds > .03f) seconds = passed
            }
        }
    }
    return { seconds }
}

/** Glut, die hinter dem Inhalt von unten aufsteigt, je mehr vom Tagesziel gegessen ist. */
@Composable
fun Modifier.heatField(rise: Rise, goal: Int): Modifier {
    val colors = AppTheme.current.colors
    val seconds = rememberSeconds()
    val line = remember { Path() }
    fun share(kcal: Double) = if (goal > 0) (kcal / goal).toFloat().coerceIn(0f, 1f) else 0f
    return clipToBounds().drawBehind {
        val now = share(rise.shown.kcal)
        val time = seconds()
        if (now > 0) drawField(colors, now, time, swell = if (rise.to.kcal > rise.from.kcal) sin(PI.toFloat() * rise.progress) else 0f)
        if (rise.to.kcal > rise.from.kcal && rise.progress < 1f) drawWaves(line, colors, share(rise.from.kcal), share(rise.to.kcal), rise.progress, time)
    }
}

/** Wo die Glut bei [share] steht: am Anfang ein Streifen am unteren Rand, voll reicht sie bis unter die Überschrift. */
private fun DrawScope.level(share: Float) = size.height + lerp((-14).dp.toPx(), (-230).dp.toPx(), share)

/** Eine Schulter: links der Mitte am höchsten, zu den Seiten fällt sie ab. */
private fun DrawScope.shoulder(x: Float) = 30.dp.toPx() * (abs(x / size.width - .44f) * 1.8f).pow(2)

private fun DrawScope.drawField(colors: AppColors, share: Float, time: Float, swell: Float) {
    val (deep, ember, peach) = colors.heat
    val light = lerp(ember, peach, .35f)
    val dark = lerp(ember, deep, .45f)
    val halo = lerp(peach, Color.White, .8f)
    val breath = sin(time * .55f)
    // Erst der helle Schein, dann die weiche Kante, dann volle Glut.
    val above = 90.dp.toPx()
    val below = 76.dp.toPx()
    val strength = (share / .05f).coerceAtMost(1f)
    val edge = Brush.verticalGradient(
        0f to halo.copy(alpha = 0f),
        .28f to halo.copy(alpha = .3f * strength),
        .46f to halo.copy(alpha = .9f * strength),
        .54f to lerp(halo, light, .35f).copy(alpha = strength),
        .68f to lerp(light, peach, .12f).copy(alpha = strength),
        1f to ember.copy(alpha = strength),
        startY = -above,
        endY = below,
    )
    fun top(x: Float) = level(share) + shoulder(x) + 5.dp.toPx() * sin(x / size.width * 3.4f + time * .22f) + (4 * breath - 12 * swell).dp.toPx()

    // shortcut: die gebogene Kante besteht aus schmalen Säulen mit demselben Verlauf, ein Shader ginge erst ab Android 13.
    val column = 3.dp.toPx().roundToInt().coerceAtLeast(1)
    for (x in 0 until size.width.roundToInt() step column) {
        val y = top(x.toFloat())
        translate(x.toFloat(), y) {
            // Unterhalb des Verlaufs geht seine letzte Farbe weiter, die volle Glut.
            drawRect(edge, Offset(0f, -above), Size(column.toFloat(), size.height - y + above))
        }
    }
    val warmth = .5f + .5f * breath
    val middle = top(size.width * .3f)
    glow(light, (.42f + .3f * warmth + .28f * swell) * strength, Offset(size.width * .29f, middle + 96.dp.toPx()), 260.dp.toPx(), .5f)
    glow(dark, (.62f - .22f * warmth) * strength, Offset(size.width * .86f, middle + 166.dp.toPx()), 210.dp.toPx(), .75f)

    // Die Messlinien der Seite laufen über die Glut weiter.
    (listOf(24.dp.toPx()) + Guides.map { it * size.width }).forEach { x ->
        val y = top(x)
        drawLine(Brush.verticalGradient(listOf(Color.Transparent, colors.line), y, y + below), Offset(x, y), Offset(x, size.height), 1.dp.toPx())
    }
}

private fun DrawScope.glow(color: Color, alpha: Float, center: Offset, radius: Float, flat: Float) = scale(1f, flat, center) {
    val brush = Brush.radialGradient(0f to color.copy(alpha = alpha), .3f to color.copy(alpha = alpha * .7f), .6f to color.copy(alpha = alpha * .22f), 1f to color.copy(alpha = 0f), center = center, radius = radius)
    drawCircle(brush, radius, center)
}

/** Dünne helle Wellen, die mit der Glut aufsteigen, über die Kante hinausgehen und dort verwehen. Mehr Essen, mehr Wellen. */
private fun DrawScope.drawWaves(line: Path, colors: AppColors, from: Float, to: Float, progress: Float, time: Float) {
    val white = lerp(colors.heat.last(), Color.White, .85f)
    val much = ((to - from) * 3).coerceIn(0f, 1f)
    val waves = 3 + (3 * much).roundToInt()
    val gap = .1f
    repeat(waves) { index ->
        // Die letzte Welle verweht genau dann, wenn die Zahl steht.
        val part = (progress - index * gap) / (1 - gap * (waves - 1))
        if (part <= 0f || part >= 1f) return@repeat
        val base = lerp(min(level(from) + 24.dp.toPx(), size.height), level(to) - (56 + 14 * much).dp.toPx(), easeInOut(part))
        val height = (4 + 8 * part).dp.toPx() * (.75f + .25f * (index % 3))
        line.rewind()
        var x = 0f
        while (x <= size.width + 4.dp.toPx()) {
            val along = x / size.width
            val y = base + shoulder(x) + height * sin(along * (7f + index * .9f) + index * 2.1f + time * 1.1f) + height * .45f * sin(along * (14f - index) + index * 4.7f - time * 1.5f)
            if (x == 0f) line.moveTo(x, y) else line.lineTo(x, y)
            x += 4.dp.toPx()
        }
        val alpha = min(part / .12f, 1f) * (1 - part).pow(.8f)
        // Beim Verwehen wird der Strich breiter und zugleich blasser.
        val haze = part.pow(2)
        val brush = { color: Color, strength: Float ->
            Brush.horizontalGradient(
                0f to color.copy(alpha = strength * if (index % 2 == 0) .35f else 1f),
                .3f + .1f * (index % 4) to color.copy(alpha = strength),
                1f to color.copy(alpha = strength * if (index % 2 == 0) .9f else .3f),
            )
        }
        // Der weite Hauch ist warm, sonst verschwände die Welle auf dem hellen Grund.
        drawPath(line, brush(colors.heat.last(), alpha * .3f), style = Stroke((5 + 18 * haze).dp.toPx()))
        drawPath(line, brush(white, alpha * .26f), style = Stroke((2.6f + 8 * haze).dp.toPx()))
        drawPath(line, brush(white, alpha * .9f * (1 - .7f * haze)), style = Stroke((1.3f + 1.5f * haze).dp.toPx()))
    }
}
