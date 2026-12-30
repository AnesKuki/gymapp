package io.github.aneskuki.gymapp.ui.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import java.time.Instant
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

data class ChartPoint(val at: Instant, val value: Double)

/**
 * Eine Kurve über die Zeit, für die dunkle Tafel. Sie wird nach rechts immer heißer, der Punkt [selected] glüht. Mit
 * [onSelect] wählt ein Tipp oder ein Wisch den nächsten Punkt. Rechts stehen die Werte der Linien. Mit [trend], einem
 * Schnitt zu jedem Punkt, ist dieser die Kurve, und die Werte selbst sind nur noch Punkte.
 */
@Composable
fun LineChart(
    points: List<ChartPoint>,
    selected: Int,
    label: @Composable (Double) -> String,
    description: String,
    modifier: Modifier = Modifier,
    trend: List<Double>? = null,
    onSelect: ((Int) -> Unit)? = null,
) {
    val theme = AppTheme.current
    val ember = theme.colors.heat[1]
    val ink = LocalContentColor.current
    val lines = remember(points) { gridLines(points.minOf { it.value }, points.maxOf { it.value }) }
    val measurer = rememberTextMeasurer()
    val style = theme.type.label.copy(color = ink.copy(alpha = .75f), fontFeatureSettings = "tnum")
    val labels = lines.map { measurer.measure(label(it), style) }
    val gutter = labels.maxOf { it.size.width } + with(LocalDensity.current) { 16.dp.toPx() }
    val progress = remember(points) { Animatable(0f) }
    LaunchedEffect(points) { progress.animateTo(1f, tween(900, delayMillis = 150, easing = Motion.EaseOut)) }

    val start = points.first().at.epochSecond
    val span = points.last().at.epochSecond - start
    fun x(point: ChartPoint, width: Float) = (width - gutter) * if (span == 0L) 1f else (point.at.epochSecond - start) / span.toFloat()

    Canvas(modifier.selectNearest(points, onSelect, ::x).semantics { contentDescription = description }) {
        // Oben bleibt Platz für das Glühen, unten für die Beschriftung der letzten Linie.
        val top = 8.dp.toPx()
        val bottom = size.height - labels.last().size.height
        fun y(value: Double) = bottom - ((value - lines.first()) / (lines.last() - lines.first())).toFloat() * (bottom - top)
        val every = labelEvery(labels.first().size.height, y(lines[0]) - y(lines[1]))
        lines.forEachIndexed { place, value ->
            drawLine(ink.copy(alpha = .2f), Offset(0f, y(value)), Offset(size.width, y(value)), 1.dp.toPx())
            // Über der obersten Linie ist nichts mehr, ihre Zahl fehlt deshalb.
            if (place < lines.lastIndex && place % every == 0) drawText(labels[place], topLeft = Offset(size.width - labels[place].size.width, y(value) + 2.dp.toPx()))
        }

        val places = points.map { Offset(x(it, size.width), y(it.value)) }
        val end = size.width - gutter
        clipRect(left = -EndGlow.toPx(), right = (end + EndGlow.toPx()) * progress.value, top = -EndGlow.toPx(), bottom = size.height + EndGlow.toPx()) {
            val chosen = places[selected.coerceIn(places.indices)]
            drawCircle(Brush.radialGradient(listOf(ember.copy(alpha = .55f), ember.copy(alpha = 0f)), chosen, EndGlow.toPx()), EndGlow.toPx(), chosen)
            drawLine(ink.copy(alpha = .35f), Offset(chosen.x, top), Offset(chosen.x, bottom), 1.dp.toPx())
            val path = Path().apply {
                val curve = trend?.zip(places) { value, place -> Offset(place.x, y(value)) } ?: places
                moveTo(curve.first().x, curve.first().y)
                curve.drop(1).forEach { lineTo(it.x, it.y) }
            }
            if (places.size > 1) drawPath(path, Brush.horizontalGradient(listOf(theme.colors.stone, ember), 0f, end.coerceAtLeast(1f)), style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
            // Bei vielen Trainings wären die Punkte nur noch ein Strich.
            if (places.size <= 24) places.forEach { square(it, 6.dp.toPx(), SolidColor(ink)) } else if (trend != null) places.forEach { square(it, 3.dp.toPx(), SolidColor(ink.copy(alpha = .55f))) }
            square(chosen, 11.dp.toPx(), SolidColor(ember))
        }
    }
}

internal val EndGlow = 44.dp

/** Stehen die Linien enger als ihre Zahlen hoch sind, bekommt nur jede zweite, dritte und so weiter eine. */
internal fun labelEvery(labelHeight: Int, lineDistance: Float): Int = ceil(labelHeight / lineDistance.coerceAtLeast(1f)).toInt().coerceAtLeast(1)

/** Ein Tipp oder ein Wisch wählt den Punkt, der ihm am nächsten liegt. [x] ist sein Platz auf der Breite. */
internal fun Modifier.selectNearest(points: List<ChartPoint>, onSelect: ((Int) -> Unit)?, x: (ChartPoint, Float) -> Float): Modifier {
    if (onSelect == null) return this
    fun select(at: Offset, width: Int) = onSelect(points.indices.minBy { abs(x(points[it], width.toFloat()) - at.x) })
    return this
        .pointerInput(points) { detectTapGestures { select(it, size.width) } }
        .pointerInput(points) { detectHorizontalDragGestures { change, _ -> select(change.position, size.width) } }
}

private fun DrawScope.square(center: Offset, side: Float, brush: Brush) = drawRect(brush, center - Offset(side / 2, side / 2), Size(side, side))

/** Runde Werte wie 70, 75, 80, die [min] und [max] einrahmen. Es sind zwei bis fünf. */
internal fun gridLines(min: Double, max: Double): List<Double> {
    val rough = maxOf(max - min, max * .05, 1.0) / 3
    val power = 10.0.pow(floor(log10(rough)))
    val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).first { it * power >= rough * .999 } * power
    return (floor(min / step + 1e-9).toLong()..floor(max / step + 1e-9).toLong() + 1).map { it * step }
}
