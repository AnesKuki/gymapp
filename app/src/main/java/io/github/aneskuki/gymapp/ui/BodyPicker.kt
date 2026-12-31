package io.github.aneskuki.gymapp.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/** Breite durch Höhe des Körperbilds. */
private const val BODY_SHAPE = 380f / 960f

/** So weit neben einem Bereich, gemessen an der Körpergröße, zählt ein Tipp noch dazu. */
private const val REACH = .09f

/** Zum Reiben muss der Finger genauer treffen, sonst bliebe neben dem Körper kein Platz zum Drehen. */
private const val RUB_REACH = .02f

/** So weit reibt man über einen Bereich, bis er warm ist. */
private val RubLength = 130.dp

/** Ob man den Bereich auf der gezeigten Seite des Körpers sieht. */
fun FocusArea.isSeen(fromFront: Boolean) = Spots.any { it.muscle.area == this && it.isFront == fromFront }

/** Wo der ganze Körper auf der Fläche steht. */
private fun bodyArea(size: Size): Rect {
    val height = minOf(size.height, size.width / BODY_SHAPE)
    return Rect(Offset((size.width - height * BODY_SHAPE) / 2, (size.height - height) / 2), Size(height * BODY_SHAPE, height))
}

/** Der Bereich unter dem Finger oder der nächste daneben. */
internal fun areaAt(position: Offset, size: Size, isFront: Boolean, reach: Float = REACH): FocusArea? {
    val body = bodyArea(size)
    val x = (position.x - body.left) / body.width
    val y = (position.y - body.top) / body.height
    fun distance(spot: Spot) = listOf(spot.x, 1 - spot.x).minOf { hypot((x - it) * BODY_SHAPE, y - spot.y) } - minOf(spot.width * BODY_SHAPE, spot.height)
    return Spots.filter { it.isFront == isFront }.minBy(::distance).takeIf { distance(it) < reach }?.muscle?.area
}

/**
 * Der Körper in der Wärmekamera. Reiben oder ein Tipp macht einen Bereich warm, noch ein Tipp kühlt ihn ab.
 * Wischen neben dem Körper dreht ihn um. Die Namen gehören als Knöpfe daneben, vorgelesen werden nur sie.
 */
@Composable
fun ThermalBody(selected: Set<FocusArea>, isFront: Boolean, onToggle: (FocusArea) -> Unit, onTurn: () -> Unit, modifier: Modifier) {
    val figure = rememberFigure()
    val colors = AppTheme.current.colors
    val tick = rememberTick()
    val latest by rememberUpdatedState(selected)
    val toggle by rememberUpdatedState(onToggle)
    val turnAround by rememberUpdatedState(onTurn)

    // Beim Drehen wird der Körper schmal, wechselt das Bild und wird wieder breit.
    var shownFront by remember { mutableStateOf(isFront) }
    val width = remember { Animatable(1f) }
    LaunchedEffect(isFront) {
        if (shownFront != isFront) width.animateTo(0f, tween(160, easing = Motion.EaseIn))
        shownFront = isFront
        width.animateTo(1f, tween(260, easing = Motion.EaseOut))
    }

    /** Wie weit ein Bereich schon warm gerieben ist. */
    val rubbed = remember { mutableStateMapOf<FocusArea, Float>() }
    val heat = FocusArea.entries.map { area ->
        animateFloatAsState(if (area in selected) 1f else (rubbed[area] ?: 0f) * .8f, tween(if (area in selected) 500 else 250, easing = Motion.EaseOut))
    }
    Canvas(
        modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val isRubbing = areaAt(down.position, size.toSize(), shownFront, RUB_REACH) != null
                    var distance = 0f
                    var hasTurned = false
                    while (true) {
                        val finger = awaitPointerEvent().changes.first()
                        if (finger.isConsumed) break
                        if (!finger.pressed) {
                            val tapped = areaAt(down.position, size.toSize(), shownFront)
                            if (distance < viewConfiguration.touchSlop && tapped != null) {
                                tick()
                                toggle(tapped)
                            }
                            break
                        }
                        val step = finger.positionChange().getDistance()
                        distance += step
                        if (distance < viewConfiguration.touchSlop) continue
                        if (!isRubbing) {
                            val moved = finger.position - down.position
                            // Senkrecht neben dem Körper scrollt die Seite.
                            if (abs(moved.y) > abs(moved.x)) break
                            finger.consume()
                            if (!hasTurned && abs(moved.x) > 32.dp.toPx()) {
                                hasTurned = true
                                tick()
                                turnAround()
                            }
                            continue
                        }
                        finger.consume()
                        val area = areaAt(finger.position, size.toSize(), shownFront) ?: continue
                        if (area in latest) continue
                        val warmth = (rubbed[area] ?: 0f) + step / RubLength.toPx()
                        rubbed[area] = warmth
                        if (warmth >= 1f) {
                            rubbed.remove(area)
                            tick()
                            toggle(area)
                        }
                    }
                    rubbed.clear()
                }
            }
            .graphicsLayer { scaleX = width.value }
            .keepDrawn(),
    ) {
        drawThermal(if (shownFront) figure.front else figure.back, shownFront, colors, bodyArea(size)) { heat[it.area.ordinal].value }
    }
}

/** Wo eine Beschwerde sitzt, als Anteil von Breite und Höhe des Körpers. Bis auf den Rücken gibt es sie links und rechts. */
private val Complaint.places
    get() = when (this) {
        Complaint.SHOULDER -> listOf(Offset(.195f, .205f), Offset(.805f, .205f))
        Complaint.LOWER_BACK -> listOf(Offset(.5f, .375f))
        Complaint.KNEE -> listOf(Offset(.33f, .7f), Offset(.67f, .7f))
        Complaint.WRIST -> listOf(Offset(.075f, .465f), Offset(.925f, .465f))
    }

internal fun complaintAt(position: Offset, size: Size): Complaint? {
    val body = bodyArea(size)
    fun distance(complaint: Complaint) = complaint.places.minOf { (Offset(body.left + it.x * body.width, body.top + it.y * body.height) - position).getDistance() } / body.height
    return Complaint.entries.minBy(::distance).takeIf { distance(it) < REACH * 1.2f }
}

/**
 * Ein Seismograf: ruhige Linien über die ganze Breite, davor der Umriss des Körpers. Wo es zwickt, schlagen sie aus.
 * Auch hier werden nur die Namen daneben vorgelesen. Der Körper steht im linken Teil, [bodyShare] der Breite.
 */
@Composable
fun Seismograph(selected: Set<Complaint>, bodyShare: Float, onToggle: (Complaint) -> Unit, modifier: Modifier) {
    val figure = rememberFigure()
    val colors = AppTheme.current.colors
    val tick = rememberTick()
    val toggle by rememberUpdatedState(onToggle)
    val quakes = Complaint.entries.map { animateFloatAsState(if (it in selected) 1f else 0f, Motion.springy()) }
    Canvas(
        modifier
            .pointerInput(bodyShare) {
                detectTapGestures { position ->
                    complaintAt(position, Size(size.width * bodyShare, size.height.toFloat()))?.let {
                        tick()
                        toggle(it)
                    }
                }
            }
            .keepDrawn(),
    ) {
        val body = bodyArea(Size(size.width * bodyShare, size.height))
        drawOutline(figure, body, colors.onBackground)
        val strong = Complaint.entries.flatMap { complaint ->
            complaint.places.map { Quake(Offset(body.left + it.x * body.width, body.top + it.y * body.height), quakes[complaint.ordinal].value) }
        }.filter { it.strength != 0f }
        drawLines(strong, minOf(30.dp.toPx(), body.width * .14f), colors.onBackground.copy(alpha = .4f), colors.heat.first())
    }
}

private class Quake(val center: Offset, val strength: Float)

private fun DrawScope.drawLines(quakes: List<Quake>, reach: Float, calm: Color, shaken: Color) {
    val gap = 15.dp.toPx()
    val step = 2.dp.toPx()
    var y = gap / 2
    while (y < size.height) {
        drawLine(calm, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        quakes.forEach { quake ->
            val near = exp(-((y - quake.center.y) / (reach * .8f)).let { it * it }) * quake.strength
            if (abs(near) < .05f) return@forEach
            val path = Path()
            var x = -reach
            while (x <= reach) {
                // Zackig wie ein Ausschlag, zum Rand hin ruhig, und in jeder Linie etwas anders.
                val wave = sin(x / reach * PI.toFloat() * 5 + y) + .6f * sin(x / reach * PI.toFloat() * 11 + y * 2)
                val height = wave * exp(-(x / (reach * .5f)).let { it * it }) * near * gap * 1.1f
                if (x == -reach) path.moveTo(quake.center.x + x, y + height) else path.lineTo(quake.center.x + x, y + height)
                x += step
            }
            drawPath(path, shaken, style = Stroke(2.dp.toPx()))
        }
        y += gap
    }
}

/** Nur der Rand der Figur: rundherum etwas größer gezeichnet und die Mitte wieder ausgeschnitten. */
private fun DrawScope.drawOutline(figure: Figure, area: Rect, color: Color) {
    val line = 1.5.dp.toPx()
    val dstSize = IntSize(area.width.roundToInt(), area.height.roundToInt())
    fun at(x: Float, y: Float) = IntOffset((area.left + x).roundToInt(), (area.top + y).roundToInt())
    drawIntoCanvas { canvas ->
        canvas.saveLayer(area.inflate(line * 2), Paint())
        for (x in -1..1) for (y in -1..1) drawImage(figure.front, dstOffset = at(x * line, y * line), dstSize = dstSize, colorFilter = tones(color, color))
        drawImage(figure.front, dstOffset = at(0f, 0f), dstSize = dstSize, blendMode = BlendMode.DstOut)
        canvas.restore()
    }
}
