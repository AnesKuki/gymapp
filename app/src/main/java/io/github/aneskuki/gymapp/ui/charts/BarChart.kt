package io.github.aneskuki.gymapp.ui.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import java.time.Duration

/**
 * Ein Balken je Tag oder Woche, für die dunkle Tafel. Je höher er reicht, desto heißer wird er, [selected] glüht. Fehlt ein
 * Tag, bleibt dort eine Lücke. [goal] ist gestrichelt. Mit [onSelect] wählt ein Tipp oder ein Wisch den nächsten Balken.
 */
@Composable
fun BarChart(
    points: List<ChartPoint>,
    selected: Int,
    label: @Composable (Double) -> String,
    description: String,
    /** Wie viele Tage ein Balken umfasst. */
    days: Int,
    modifier: Modifier = Modifier,
    goal: Double? = null,
    onSelect: ((Int) -> Unit)? = null,
) {
    val theme = AppTheme.current
    val (deep, ember, peach) = theme.colors.heat
    val ink = LocalContentColor.current
    val lines = remember(points, goal) { gridLines(0.0, maxOf(points.maxOf { it.value }, goal ?: 0.0)) }
    val measurer = rememberTextMeasurer()
    val style = theme.type.label.copy(color = ink.copy(alpha = .75f), fontFeatureSettings = "tnum")
    val labels = lines.map { measurer.measure(label(it), style) }
    val gutter = labels.maxOf { it.size.width } + with(LocalDensity.current) { 16.dp.toPx() }
    val grown = remember(points) { Animatable(0f) }
    LaunchedEffect(points) { grown.animateTo(1f, tween(900, delayMillis = 150, easing = LinearEasing)) }

    fun slot(point: ChartPoint) = (Duration.between(points.first().at, point.at).toHours() / 24f / days).let { Math.round(it) }
    val slots = slot(points.last()) + 1
    fun x(point: ChartPoint, width: Float) = (width - gutter) / slots * (slot(point) + .5f)

    Canvas(modifier.selectNearest(points, onSelect, ::x).semantics { contentDescription = description }) {
        val top = 8.dp.toPx()
        val bottom = size.height - labels.last().size.height
        fun y(value: Double) = bottom - (value / lines.last()).toFloat() * (bottom - top)
        val every = labelEvery(labels.first().size.height, y(lines[0]) - y(lines[1]))
        lines.forEachIndexed { place, value ->
            drawLine(ink.copy(alpha = .2f), Offset(0f, y(value)), Offset(size.width, y(value)), 1.dp.toPx())
            if (place < lines.lastIndex && place % every == 0) drawText(labels[place], topLeft = Offset(size.width - labels[place].size.width, y(value) + 2.dp.toPx()))
        }

        val width = ((size.width - gutter) / slots * .72f).coerceAtLeast(1f).coerceAtMost(28.dp.toPx())
        val warm = Brush.verticalGradient(0f to ember, 1f to deep, startY = top, endY = bottom)
        val hot = Brush.verticalGradient(0f to peach, 1f to ember, startY = top, endY = bottom)
        points.forEachIndexed { place, point ->
            // Die Balken wachsen einer nach dem anderen.
            val share = Motion.EaseOut.transform(((grown.value - .6f * place / points.size) / .4f).coerceIn(0f, 1f))
            val height = (bottom - y(point.value)) * share
            val left = x(point, size.width) - width / 2
            if (place == selected) {
                val tip = Offset(left + width / 2, bottom - height)
                drawCircle(Brush.radialGradient(listOf(ember.copy(alpha = .5f * share), ember.copy(alpha = 0f)), tip, EndGlow.toPx()), EndGlow.toPx(), tip)
            }
            drawRect(if (place == selected) hot else warm, Offset(left, bottom - height), Size(width, height), alpha = if (place == selected) 1f else .75f)
        }
        if (goal != null) {
            val dashes = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
            drawLine(ink, Offset(0f, y(goal)), Offset(size.width - gutter, y(goal)), 1.5.dp.toPx(), pathEffect = dashes)
        }
    }
}
