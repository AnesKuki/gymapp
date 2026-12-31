package io.github.aneskuki.gymapp.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.Muscle
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.ui.theme.AppColors
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Body
import kotlin.math.roundToInt

/** Wo ein Muskel auf dem Bild liegt: Mitte und Halbachsen als Anteil von Breite und Höhe, auf der linken Bildhälfte. Rechts liegt er gespiegelt. */
internal class Spot(val muscle: Muscle, val isFront: Boolean, val x: Float, val y: Float, val width: Float, val height: Float, val turn: Float = 0f)

internal val Spots = listOf(
    Spot(Muscle.CHEST, true, .375f, .222f, .13f, .05f),
    Spot(Muscle.SHOULDERS, true, .195f, .205f, .085f, .046f),
    Spot(Muscle.SHOULDERS, false, .19f, .2f, .085f, .042f),
    Spot(Muscle.BICEPS, true, .17f, .3f, .07f, .052f, 14f),
    Spot(Muscle.TRICEPS, false, .175f, .29f, .075f, .06f, 14f),
    Spot(Muscle.FOREARMS, true, .105f, .405f, .065f, .075f, 14f),
    Spot(Muscle.FOREARMS, false, .1f, .405f, .065f, .075f, 14f),
    Spot(Muscle.ABS, true, .5f, .34f, .16f, .085f),
    Spot(Muscle.QUADS, true, .335f, .605f, .115f, .1f),
    Spot(Muscle.ADDUCTORS, true, .44f, .575f, .06f, .065f, -10f),
    Spot(Muscle.ABDUCTORS, true, .27f, .485f, .06f, .065f),
    Spot(Muscle.ABDUCTORS, false, .26f, .475f, .06f, .065f),
    Spot(Muscle.CALVES, false, .31f, .775f, .1f, .07f),
    Spot(Muscle.HAMSTRINGS, false, .345f, .635f, .115f, .085f),
    Spot(Muscle.GLUTES, false, .375f, .485f, .135f, .06f),
    Spot(Muscle.LATS, false, .335f, .315f, .115f, .075f),
    Spot(Muscle.MIDDLE_BACK, false, .43f, .24f, .1f, .06f),
    Spot(Muscle.LOWER_BACK, false, .5f, .365f, .12f, .045f),
    Spot(Muscle.TRAPS, false, .42f, .165f, .14f, .032f, -8f),
    Spot(Muscle.NECK, false, .5f, .125f, .09f, .028f),
    Spot(Muscle.NECK, true, .5f, .135f, .08f, .022f),
)

val FocusArea.muscles get() = Muscle.entries.filterTo(mutableSetOf()) { it.area == this }

/** Ein Körper von vorn und hinten. Einmal laden und an alle Zeilen geben. */
class Figure(val front: ImageBitmap, val back: ImageBitmap, private val colors: AppColors) {
    private val thumbs = mutableMapOf<Pair<Set<Muscle>, Int>, ImageBitmap>()

    /** Übungen mit demselben Hauptmuskel teilen sich ein fertiges Bild. Das spart beim Scrollen das Zeichnen der vielen Schichten. */
    fun thumb(body: Body, pixels: Int) = thumbs.getOrPut(body.hot to pixels) {
        ImageBitmap(pixels, pixels).also { image ->
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(pixels.toFloat(), pixels.toFloat())) { cutout(body, 1f) }
        }
    }

    /** Der Teil des Körpers, um den es in [body] geht, so breit wie die Fläche. */
    fun DrawScope.cutout(body: Body, warmth: Float) {
        val view = body.view()
        val height = size.width * 2.6f
        drawRect(lerp(colors.background, colors.heat.last(), .5f))
        drawFigure(if (view.isFront) front else back, view.isFront, colors, size.height / 2 - view.center * height, height) { if (it in body.hot) warmth else 0f }
    }
}

@Composable
fun rememberFigure(): Figure {
    val front = ImageBitmap.imageResource(R.drawable.body_front)
    val back = ImageBitmap.imageResource(R.drawable.body_back)
    val colors = AppTheme.current.colors
    return remember(front, back, colors) { Figure(front, back, colors) }
}

/** Ausschnitt: [center] ist die Höhe am Körper, die in der Mitte liegt. */
private class View(val isFront: Boolean, val center: Float)

private fun Body.view(): View {
    // Meistens sieht man den Hauptmuskel nur von einer Seite.
    val spots = Spots.filter { it.muscle in hot }
    val isFront = spots.count { it.isFront } >= spots.count { !it.isFront }
    val shown = spots.filter { it.isFront == isFront }
    // Ist fast alles warm, zeigt das Bild den Oberkörper.
    val from = shown.minOfOrNull { it.y } ?: 0f
    val to = shown.maxOfOrNull { it.y } ?: 1f
    return View(isFront, if (to - from > .5f) .24f else (from + to) / 2)
}

/** Das große Bild über einer Seite: Beim Öffnen und bei jeder neuen Auswahl werden die Muskeln langsam warm. [visible] ist der Teil, den kein Inhalt verdeckt. */
@Composable
fun BodyPicture(body: Body, visible: Dp, modifier: Modifier) {
    val colors = AppTheme.current.colors
    val figure = rememberFigure()
    var isOn by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { isOn = true }
    val heat = Muscle.entries.map { muscle ->
        val target = when {
            !isOn -> 0f
            muscle in body.hot -> 1f
            muscle in body.warm -> .45f
            else -> 0f
        }
        animateFloatAsState(target, tween(900, delayMillis = 150, easing = Motion.EaseOut))
    }
    val view = body.view()
    val center by animateFloatAsState(view.center, tween(700, easing = Motion.EaseOut))
    Canvas(modifier.keepDrawn().clipToBounds()) {
        drawRect(Brush.radialGradient(listOf(colors.background, colors.heat.last()), Offset(size.width / 2, size.height * .3f), size.height * .8f))
        val height = size.width * 2.05f
        // Der Muskel liegt über dem Titel. Der Kopf bleibt im Bild, solange der Muskel oben am Körper liegt.
        val top = (visible.toPx() * .46f - center * height).coerceAtMost(visible.toPx() * .1f)
        drawFigure(if (view.isFront) figure.front else figure.back, view.isFront, colors, top, height) { heat[it.ordinal].value }
    }
}

/** Der Hauptmuskel als kleiner Ausschnitt neben einer Übung. */
@Composable
fun MuscleThumb(figure: Figure, body: Body, size: Dp) {
    val pixels = with(LocalDensity.current) { size.roundToPx() }
    Image(remember(figure, body, pixels) { figure.thumb(body, pixels) }, contentDescription = null, Modifier.size(size))
}

/** Ein größerer Ausschnitt, dessen Muskeln beim Erscheinen langsam warm werden. */
@Composable
fun WarmingBody(figure: Figure, body: Body, modifier: Modifier) {
    var isOn by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { isOn = true }
    val warmth = animateFloatAsState(if (isOn) 1f else 0f, tween(900, delayMillis = 250, easing = Motion.EaseOut))
    Canvas(modifier.keepDrawn().clipToBounds()) { with(figure) { cutout(body, warmth.value) } }
}

/** Hebt das fertige Bild auf. Der Körper besteht aus vielen Schichten, die sonst bei jedem Scrollen neu entstehen. */
internal fun Modifier.keepDrawn() = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }

/** Zeichnet den Körper blass und legt die warmen Muskeln glühend darüber, waagerecht in der Mitte. */
private fun DrawScope.drawFigure(image: ImageBitmap, isFront: Boolean, colors: AppColors, top: Float, height: Float, heat: (Muscle) -> Float) {
    val (dark, ember, light) = colors.heat
    val width = height * image.width / image.height
    val area = Rect(Offset((size.width - width) / 2, top), Size(width, height))
    val position = IntOffset(area.left.roundToInt(), area.top.roundToInt())
    val imageSize = IntSize(width.roundToInt(), height.roundToInt())
    val spots = Spots.filter { it.isFront == isFront && heat(it.muscle) > 0f }

    // Nur ein schmaler Schein. Größer oder kräftiger steht er an der Schulter als Fleck neben dem Körper.
    spots.forEach { drawSpot(it, area, 1.6f, ember, .2f * heat(it.muscle)) }
    drawImage(
        image, dstOffset = position, dstSize = imageSize, filterQuality = FilterQuality.Medium,
        colorFilter = tones(lerp(light, dark, .62f), lerp(colors.background, light, .4f)),
    )
    drawHeat(image, area, spots, 1.25f, tones(dark, lerp(ember, light, .3f)), heat)
}

/** Derselbe Körper in einer Wärmekamera: kalt ist er blau, warme Muskeln gehen über Violett und Rot bis Gelb. */
internal fun DrawScope.drawThermal(image: ImageBitmap, isFront: Boolean, colors: AppColors, area: Rect, heat: (Muscle) -> Float) {
    val (dark, ember, light) = colors.heat
    val (night, blue, violet) = colors.cold
    val spots = Spots.filter { it.isFront == isFront && heat(it.muscle) > 0f }
    drawImage(
        image, dstOffset = IntOffset(area.left.roundToInt(), area.top.roundToInt()), dstSize = IntSize(area.width.roundToInt(), area.height.roundToInt()),
        filterQuality = FilterQuality.Medium, colorFilter = tones(night, blue),
    )
    drawHeat(image, area, spots, 1.9f, tones(lerp(night, violet, .5f), lerp(violet, dark, .4f)), heat)
    drawHeat(image, area, spots, 1.4f, tones(dark, ember), heat)
    drawHeat(image, area, spots, .85f, tones(ember, lerp(light, colors.onPanel, .3f)), heat)
}

/** Legt das Bild in anderen Farben über die warmen Stellen. [spread] macht sie größer als den Muskel. */
private fun DrawScope.drawHeat(image: ImageBitmap, area: Rect, spots: List<Spot>, spread: Float, filter: ColorFilter, heat: (Muscle) -> Float) = drawIntoCanvas { canvas ->
    canvas.saveLayer(area, Paint())
    spots.forEach { drawSpot(it, area, spread, Color.Black, heat(it.muscle)) }
    drawImage(
        image, dstOffset = IntOffset(area.left.roundToInt(), area.top.roundToInt()), dstSize = IntSize(area.width.roundToInt(), area.height.roundToInt()),
        filterQuality = FilterQuality.Medium, colorFilter = filter, blendMode = BlendMode.SrcIn,
    )
    canvas.restore()
}

/** Ein weicher Fleck, links und rechts. [spread] macht ihn größer als den Muskel. */
private fun DrawScope.drawSpot(spot: Spot, area: Rect, spread: Float, color: Color, alpha: Float) {
    val radius = spot.height * area.height * spread
    val squeeze = spot.width * area.width / (spot.height * area.height)
    val glow = Brush.radialGradient(0f to color, .55f to color.copy(alpha = .85f), 1f to color.copy(alpha = 0f), center = Offset.Zero, radius = radius)
    listOf(spot.x to spot.turn, 1 - spot.x to -spot.turn).distinct().forEach { (x, turn) ->
        withTransform({
            translate(area.left + x * area.width, area.top + spot.y * area.height)
            rotate(turn, Offset.Zero)
            scale(squeeze, 1f, Offset.Zero)
        }) { drawCircle(glow, radius, Offset.Zero, alpha) }
    }
}

/** Färbt ein graues Bild um: Schwarz wird [dark], Weiß wird [light]. */
internal fun tones(dark: Color, light: Color) = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            light.red - dark.red, 0f, 0f, 0f, dark.red * 255,
            light.green - dark.green, 0f, 0f, 0f, dark.green * 255,
            light.blue - dark.blue, 0f, 0f, 0f, dark.blue * 255,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)
