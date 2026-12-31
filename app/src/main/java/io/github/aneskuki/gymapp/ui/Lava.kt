package io.github.aneskuki.gymapp.ui

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import io.github.aneskuki.gymapp.ui.theme.AppColors
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.currentCoroutineContext

/** Schwarze Kruste mit glühenden Rissen, die langsam fließt. Ohne Animationen steht sie still. */
@Composable
fun LavaCrust(modifier: Modifier) {
    val time by rememberInfiniteTransition().animateFloat(0f, 600f, infiniteRepeatable(tween(600_000, easing = LinearEasing)))
    Lava(modifier, isCrust = true, { time }, { 0f }, { 0f })
}

/** Flüssige Lava, die bis [level] steht, von 0 bis 1. Sie fließt nur, solange der Pegel steigt. */
@Composable
fun LavaPool(level: () -> Float, modifier: Modifier) = Lava(modifier, isCrust = false, { level() * 4 }, { -.4f }, level)

/**
 * Wechselt zu [page], indem Lava aufsteigt, alles zudeckt und oben wieder abläuft. Rückwärts läuft sie andersherum.
 * Solange sie fließt, nimmt die Seite keine Tipps an.
 */
@Composable
fun LavaChange(page: Int, content: @Composable (Int) -> Unit) {
    var shown by remember { mutableIntStateOf(page) }
    var isUp by remember { mutableStateOf(true) }
    val flow = remember { Animatable(0f) }
    val isFlowing by remember { derivedStateOf { flow.value > 0f } }
    LaunchedEffect(page) {
        if (page == shown && !isFlowing) return@LaunchedEffect
        if (currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) {
            // Ohne Animationen würde es sonst einmal grell aufblitzen.
            shown = page
            flow.snapTo(0f)
            return@LaunchedEffect
        }
        if (page != shown) {
            isUp = page > shown
            // Läuft die Lava gerade ab, steigt sie von dort aus wieder.
            if (flow.value > .5f) flow.snapTo(1 - flow.value)
            flow.animateTo(.5f, tween(520, easing = Rise))
            shown = page
        }
        flow.animateTo(1f, tween(620, easing = Drain))
        flow.snapTo(0f)
    }
    Box(Modifier.fillMaxSize()) {
        key(shown) { content(shown) }
        if (isFlowing) {
            // In der ersten Hälfte steigt die Vorderkante, in der zweiten folgt die hintere.
            fun front() = -.2f + 1.5f * (flow.value * 2).coerceAtMost(1f)
            fun end() = -.3f + 1.6f * (flow.value * 2 - 1).coerceAtLeast(0f)
            Lava(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } }
                },
                isCrust = false,
                time = { flow.value * 1.2f },
                low = { if (isUp) end() else 1 - front() },
                high = { if (isUp) front() else 1 - end() },
            )
        }
    }
}

private val Rise = CubicBezierEasing(.33f, 1f, .68f, 1f)
private val Drain = CubicBezierEasing(.32f, 0f, .67f, 0f)

/** Zwischen [low] und [high] fließt es, gemessen von unten und als Anteil der Höhe. */
@Composable
private fun Lava(modifier: Modifier, isCrust: Boolean, time: () -> Float, low: () -> Float, high: () -> Float) {
    val colors = AppTheme.current.colors
    val drawPlain: DrawScope.() -> Unit = { if (isCrust) drawPlainCrust(colors) else drawPlainFlow(colors, low(), high()) }
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Canvas(modifier, drawPlain)
        return
    }
    val lava = remember(colors) { LavaShader(colors) }
    // Lava ist weich. In voller Auflösung sähe sie gleich aus und kostete ein Vielfaches.
    val shrink = (LocalDensity.current.density / 1.25f).coerceAtLeast(1f)
    Canvas(modifier.drawSmaller(shrink)) {
        // Ohne Grafikchip gibt es keine Shader, dort würde das Zeichnen abstürzen.
        if (drawContext.canvas.nativeCanvas.isHardwareAccelerated) drawRect(lava.at(size, isCrust, time(), low(), high())) else drawPlain()
    }
}

private fun Modifier.drawSmaller(factor: Float) = layout { measurable, constraints ->
    val small = measurable.measure(Constraints.fixed((constraints.maxWidth / factor).roundToInt(), (constraints.maxHeight / factor).roundToInt()))
    layout(constraints.maxWidth, constraints.maxHeight) {
        small.placeWithLayer(0, 0) {
            compositingStrategy = CompositingStrategy.Offscreen
            transformOrigin = TransformOrigin(0f, 0f)
            scaleX = constraints.maxWidth / small.width.toFloat()
            scaleY = constraints.maxHeight / small.height.toFloat()
        }
    }
}

private fun DrawScope.drawPlainCrust(colors: AppColors) {
    val (dark, ember) = colors.heat
    drawRect(Brush.verticalGradient(0f to colors.night, .45f to colors.night, .85f to dark, 1f to ember))
}

private fun DrawScope.drawPlainFlow(colors: AppColors, low: Float, high: Float) {
    val top = (1 - high).coerceIn(0f, 1f) * size.height
    val bottom = (1 - low).coerceIn(0f, 1f) * size.height
    if (bottom > top) drawRect(Brush.verticalGradient(colors.heat.reversed(), top, bottom), Offset(0f, top), Size(size.width, bottom - top))
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class LavaShader(colors: AppColors) {
    private val shader = RuntimeShader(LAVA).apply {
        (listOf(colors.night) + colors.heat).forEachIndexed { index, color -> setColorUniform("tone$index", color.toArgb()) }
    }
    private val brush = ShaderBrush(shader)

    fun at(size: Size, isCrust: Boolean, time: Float, low: Float, high: Float): ShaderBrush {
        shader.setFloatUniform("size", size.width, size.height)
        shader.setFloatUniform("time", time)
        shader.setFloatUniform("crust", if (isCrust) 1f else 0f)
        shader.setFloatUniform("low", low)
        shader.setFloatUniform("high", high)
        return brush
    }
}

private const val LAVA = """
uniform float2 size;
uniform float time;
uniform float crust;
uniform float low;
uniform float high;
layout(color) uniform half4 tone0;
layout(color) uniform half4 tone1;
layout(color) uniform half4 tone2;
layout(color) uniform half4 tone3;

float random(float2 p) {
    float3 q = fract(p.xyx * .1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3 - 2 * f);
    return mix(mix(random(i), random(i + float2(1, 0)), f.x), mix(random(i + float2(0, 1)), random(i + 1), f.x), f.y);
}

float clouds(float2 p) {
    float sum = 0;
    float share = .5;
    for (int i = 0; i < 4; i++) {
        sum += share * noise(p);
        p = p * 2.03 + 7.1;
        share *= .5;
    }
    return sum;
}

half3 glow(float heat) {
    half3 color = mix(tone0.rgb, tone1.rgb, half(smoothstep(.05, .35, heat)));
    color = mix(color, tone2.rgb, half(smoothstep(.3, .62, heat)));
    return mix(color, tone3.rgb, half(smoothstep(.72, 1.15, heat)));
}

half4 main(float2 xy) {
    float2 p = float2(xy.x, size.y - xy.y) / size.y;
    float2 drift = float2(clouds(p * 3 + float2(0, -time * .05)), clouds(p * 3 + float2(5.2, time * .04)));
    float flow = clouds(p * 4.5 + drift * 2.2 + float2(0, -time * .06));
    float edge = p.y + (drift.x - .47) * .22 + .012 * sin(p.x * 9 + time * 2);
    float inside = smoothstep(low - .004, low + .004, edge) * (1 - smoothstep(high - .004, high + .004, edge));
    float rim = inside * ((1 - smoothstep(0, .07, abs(edge - high))) + (1 - smoothstep(0, .07, abs(edge - low))));
    float heat = inside * (.02 + 1.05 * flow) + rim * .35;
    if (crust > .5) {
        float crack = pow(max(1 - abs(2 * flow - .95), 0), 16);
        float grain = clouds(p * 16 + drift * 4);
        heat += crack * .5 + (grain - .5) * .1 + .04;
    }
    float alpha = max(crust, inside);
    return half4(glow(heat) * half(alpha), half(alpha));
}
"""
