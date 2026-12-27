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
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

data class ChartPoint(val at: Instant, val value: Double)

/**
 * Eine Kurve über die Zeit, für die dunkle Tafel. Sie wird nach rechts immer heißer, der Punkt [selected] glüht. Mit
 * [onSelect] wählt ein Tipp oder ein Wisch den nächsten Punkt. Rechts stehen die Werte der Linien.
 */
@Composable
fun LineChart(
    points: List<ChartPoint>,
    selected: Int,
    label: @Composable (Double) -> String,
    description: String,
    modifier: Modifier = Modifier,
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
    val touch = if (onSelect == null) {
        Modifier
    } else {
        Modifier.pointerInput(points) {
            fun select(at: Offset) = onSelect(points.indices.minBy { abs(x(points[it], size.width.toFloat()) - at.x) })
            detectTapGestures { select(it) }
        }.pointerInput(points) {
            detectHorizontalDragGestures { change, _ -> onSelect(points.indices.minBy { abs(x(points[it], size.width.toFloat()) - change.position.x) }) }
        }
    }

    Canvas(modifier.then(touch).semantics { contentDescription = description }) {
        // Oben bleibt Platz für das Glühen, unten für die Beschriftung der letzten Linie.
        val top = 8.dp.toPx()
        val bottom = size.height - labels.last().size.height
        fun y(value: Double) = bottom - ((value - lines.first()) / (lines.last() - lines.first())).toFloat() * (bottom - top)
        lines.forEachIndexed { place, value ->
            drawLine(ink.copy(alpha = .2f), Offset(0f, y(value)), Offset(size.width, y(value)), 1.dp.toPx())
            // Über der obersten Linie ist nichts mehr, ihre Zahl fehlt deshalb.
            if (place < lines.lastIndex) drawText(labels[place], topLeft = Offset(size.width - labels[place].size.width, y(value) + 2.dp.toPx()))
        }

        val places = points.map { Offset(x(it, size.width), y(it.value)) }
        val end = size.width - gutter
        clipRect(left = -EndGlow.toPx(), right = (end + EndGlow.toPx()) * progress.value, top = -EndGlow.toPx(), bottom = size.height + EndGlow.toPx()) {
            val chosen = places[selected.coerceIn(places.indices)]
            drawCircle(Brush.radialGradient(listOf(ember.copy(alpha = .55f), ember.copy(alpha = 0f)), chosen, EndGlow.toPx()), EndGlow.toPx(), chosen)
            drawLine(ink.copy(alpha = .35f), Offset(chosen.x, top), Offset(chosen.x, bottom), 1.dp.toPx())
            val path = Path().apply {
                moveTo(places.first().x, places.first().y)
                places.drop(1).forEach { lineTo(it.x, it.y) }
            }
            if (places.size > 1) drawPath(path, Brush.horizontalGradient(listOf(theme.colors.stone, ember), 0f, end.coerceAtLeast(1f)), style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
            // Bei vielen Trainings wären die Punkte nur noch ein Strich.
            if (places.size <= 24) places.forEach { square(it, 6.dp.toPx(), Brush.verticalGradient(listOf(ink, ink))) }
            square(chosen, 11.dp.toPx(), Brush.verticalGradient(listOf(ember, ember)))
        }
    }
}

private val EndGlow = 44.dp

private fun DrawScope.square(center: Offset, side: Float, brush: Brush) = drawRect(brush, center - Offset(side / 2, side / 2), Size(side, side))

/** Runde Werte wie 70, 75, 80, die [min] und [max] einrahmen. Es sind zwei bis fünf. */
internal fun gridLines(min: Double, max: Double): List<Double> {
    val rough = maxOf(max - min, max * .05, 1.0) / 3
    val power = 10.0.pow(floor(log10(rough)))
    val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).first { it * power >= rough * .999 } * power
    return (floor(min / step + 1e-9).toLong()..floor(max / step + 1e-9).toLong() + 1).map { it * step }
}
