package io.github.aneskuki.gymapp.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.unveilIn
import androidx.compose.animation.veilOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Kurven und Zeiten für die ganze App, damit sich alles gleich anfühlt. Sind Animationen im Handy
 * ausgeschaltet, springt Compose überall von allein ans Ende.
 */
object Motion {
    val EaseOut = CubicBezierEasing(.23f, 1f, .32f, 1f)

    /** Nur für etwas, das verschwindet und gleich wiederkommt. */
    val EaseIn = CubicBezierEasing(.55f, 0f, 1f, .45f)
    private val EasePage = CubicBezierEasing(.32f, .72f, 0f, 1f)

    /** Antwort auf den Finger. */
    fun <T> press(): FiniteAnimationSpec<T> = tween(100, easing = EaseOut)

    /** Farbwechsel, Ein- und Ausblenden. */
    fun <T> quick(): FiniteAnimationSpec<T> = tween(180, easing = EaseOut)

    /** Eine ganze Seite. */
    fun <T> page(): FiniteAnimationSpec<T> = tween(320, easing = EasePage)

    /** Federt leicht nach. */
    fun <T> springy(): FiniteAnimationSpec<T> = spring(dampingRatio = .55f, stiffness = Spring.StiffnessMediumLow)
}

/**
 * Vorwärts schiebt sich die neue Seite von rechts über die alte, zurück gibt sie die alte wieder frei. Die untere wird
 * dunkler, damit man die Kante sieht. Verblassen darf sie nicht, sonst blitzt der helle Hintergrund durch.
 */
fun pageEnter(forward: Boolean): EnterTransition =
    if (forward) slideInHorizontally(Motion.page()) { it } else slideInHorizontally(Motion.page()) { -it / 4 } + lighten()

fun pageExit(forward: Boolean): ExitTransition =
    if (forward) slideOutHorizontally(Motion.page()) { -it / 4 } + darken() else slideOutHorizontally(Motion.page()) { it }

/**
 * Wechsel zwischen Tabs, die nebeneinander liegen: [direction] ist 1 nach rechts und -1 nach links. Nur die obere Seite
 * bewegt sich und blendet, die untere bleibt voll stehen. [forward] sagt, ob die neue oben liegt.
 */
fun tabEnter(direction: Int, forward: Boolean): EnterTransition =
    if (forward) slideInHorizontally(Motion.page()) { it * direction / 8 } + fadeIn(Motion.quick()) else EnterTransition.None

fun tabExit(direction: Int, forward: Boolean): ExitTransition =
    if (forward) darken() else slideOutHorizontally(Motion.page()) { -it * direction / 8 } + fadeOut(Motion.quick())

@OptIn(ExperimentalAnimationApi::class)
private fun lighten() = unveilIn(Motion.page())

@OptIn(ExperimentalAnimationApi::class)
private fun darken() = veilOut(Motion.page())

/** Seitenwechsel ohne Navigation. Die Seite mit dem höheren [zIndex] liegt oben. */
fun pageChange(forward: Boolean, zIndex: Float) = ContentTransform(pageEnter(forward), pageExit(forward), zIndex, sizeTransform = null)

fun crossfade() = ContentTransform(fadeIn(Motion.quick()), fadeOut(Motion.quick()), sizeTransform = null)

/** Rollt weiter, sobald sich [value] ändert: größer nach oben, kleiner nach unten. */
@Composable
fun <T : Comparable<T>> Rolling(value: T, content: @Composable (T) -> Unit) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            val direction = if (targetState > initialState) 1 else -1
            (slideInVertically(Motion.quick()) { it / 2 * direction } + fadeIn(Motion.quick())) togetherWith
                (slideOutVertically(Motion.quick()) { -it / 2 * direction } + fadeOut(Motion.quick()))
        },
    ) { content(it) }
}

/** Zählt von [start] bis [target]. Ändert sich das Ziel später, geht es von der letzten Zahl aus weiter. */
@Composable
fun countUp(target: Int, start: Int = 0): Int {
    var shown by rememberSaveable { mutableIntStateOf(start) }
    LaunchedEffect(target) {
        // Kurz warten, sonst ist das meiste vorbei, bevor die Seite steht.
        animate(shown.toFloat(), target.toFloat(), animationSpec = tween(900, delayMillis = 150, easing = Motion.EaseOut)) { value, _ ->
            shown = value.roundToInt()
        }
    }
    return shown
}

/** Lässt eine Zeile von unten auftauchen, mit höherer [order] etwas später. Nur beim ersten Mal, nicht nach dem Drehen. */
@Composable
fun Modifier.riseIn(order: Int): Modifier {
    var isDone by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (isDone) 1f else 0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(400, delayMillis = 120 + order * 60, easing = Motion.EaseOut))
        isDone = true
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1 - progress.value) * 20.dp.toPx()
    }
}

/** Schüttelt kurz den Kopf, sobald sich [key] ändert. */
@Composable
fun Modifier.shakeOn(key: Any?): Modifier {
    val shift = remember { Animatable(0f) }
    LaunchedEffect(key) {
        if (key == null) return@LaunchedEffect
        shift.animateTo(
            targetValue = 0f,
            animationSpec = keyframes {
                durationMillis = 360
                -8f at 50
                8f at 130
                -5f at 210
                3f at 290
            },
        )
    }
    return graphicsLayer { translationX = shift.value.dp.toPx() }
}

/** Zieht eine Seite am Rand ein Stück weiter: [list] gehört an das, was scrollt, [row] an den Inhalt. [offset] sagt, wie weit. */
class Bounce(val list: Modifier, val row: Modifier, val offset: () -> Float)

@Composable
fun rememberBounce(): Bounce {
    val limit = with(LocalDensity.current) { 120.dp.toPx() }
    return remember(limit) {
        val band = RubberBand(limit)
        Bounce(Modifier.nestedScroll(band), Modifier.graphicsLayer { translationY = band.offset }) { band.offset }
    }
}

/** Scrollt und federt am Rand, auch wenn die Seite ganz auf den Bildschirm passt. */
fun Modifier.bouncyScroll(state: ScrollState, bounce: Bounce) = then(bounce.list).verticalScroll(state, overscrollEffect = null).then(bounce.row)

/** Nimmt, was beim Scrollen am Rand übrig bleibt. Je weiter gezogen, desto zäher, höchstens [limit] Pixel. */
private class RubberBand(private val limit: Float) : NestedScrollConnection {
    var offset by mutableFloatStateOf(0f)
        private set
    private var release: Job? = null

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        release?.cancel()
        if (offset == 0f || available.y.sign == offset.sign) return Offset.Zero
        // Erst das Band entspannen, dann wieder scrollen.
        val used = if (abs(available.y) < abs(offset)) available.y else -offset
        offset += used
        return Offset(0f, used)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
        offset = (offset + available.y * .5f * (1 - abs(offset) / limit)).coerceIn(-limit, limit)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (offset == 0f) return Velocity.Zero
        springBack(0f)
        return available
    }

    /** Mit Schwung am Rand angekommen: kurz darüber hinaus und zurück. */
    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (available.y == 0f) return Velocity.Zero
        springBack(available.y.coerceIn(-limit * 20, limit * 20))
        return available
    }

    private suspend fun springBack(velocity: Float) = coroutineScope {
        release = launch {
            animate(offset, 0f, velocity, spring(stiffness = Spring.StiffnessMediumLow)) { value, _ -> offset = value }
        }
    }
}
