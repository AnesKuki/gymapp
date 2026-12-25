package io.github.aneskuki.gymapp.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.formatClock
import io.github.aneskuki.gymapp.ui.Motion

private val Bone = Color(0xFFEFEFE8)
private val Ink = Color(0xFF181816)
private val Ember = Color(0xFFFF4B05)
private val DeepRed = Color(0xFF8E1A00)
private val Peach = Color(0xFFFFC79C)

@OptIn(ExperimentalTextApi::class)
private fun hostGrotesk(weight: FontWeight) = Font(
    resId = R.font.host_grotesk,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

private val HostGrotesk = FontFamily(
    hostGrotesk(FontWeight.Light),
    hostGrotesk(FontWeight.Normal),
    hostGrotesk(FontWeight.Medium),
)

private fun hostGroteskStyle(size: Int, weight: FontWeight, lineHeight: Float = 1.3f, tracking: Float = 0f) = TextStyle(
    fontFamily = HostGrotesk,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.em,
    letterSpacing = tracking.em,
)

/** Durchscheinendes Orange-Rot auf Pfirsich, große dünne Schrift. Das Standard-Theme. */
object Waermebild : AppTheme {
    override val colors = AppColors(
        background = Bone,
        onBackground = Ink,
        panel = Ink,
        onPanel = Bone,
        accent = Ember,
        line = Ink.copy(alpha = .13f),
        error = DeepRed,
    )

    override val type = AppType(
        title = hostGroteskStyle(50, FontWeight.Light, lineHeight = 1.05f, tracking = -.04f).copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Heading),
        section = hostGroteskStyle(18, FontWeight.Medium),
        body = hostGroteskStyle(18, FontWeight.Normal),
        label = hostGroteskStyle(14, FontWeight.Medium),
    )

    override val shapes = AppShapes(control = RectangleShape, marker = RectangleShape, radio = CircleShape)

    /** Vier Spalten mit feinen Linien, unten wärmer werdend. */
    override val pageBackground = Modifier.drawBehind {
        drawRect(Brush.verticalGradient(0f to Bone, .55f to Color(0xFFF3E9DC), 1f to Color(0xFFFFD3AE)))
        val margin = 24.dp.toPx()
        val column = (size.width - 2 * margin) / 4
        repeat(5) { i ->
            val x = margin + i * column
            drawLine(colors.line, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
        }
    }

    @Composable
    override fun Motif(title: String, modifier: Modifier) {
        // Das Bild kommt beim Öffnen langsam zur Ruhe.
        val zoom = remember { Animatable(1.12f) }
        LaunchedEffect(Unit) { zoom.animateTo(1f, tween(1400, easing = Motion.EaseOut)) }
        Box(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(R.drawable.motif_waermebild),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = zoom.value
                    scaleY = zoom.value
                },
            )
            BasicText(
                text = title,
                style = type.title.copy(color = Bone, textAlign = TextAlign.Center, lineHeight = 1.em),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 32.sp, maxFontSize = 132.sp),
                modifier = Modifier
                    .fillMaxHeight(.7f)
                    .readDownwards()
                    .semantics { heading() },
            )
        }
    }

    @Composable
    override fun Progress(fraction: Float, modifier: Modifier) {
        Box(modifier.height(15.dp).fillMaxWidth().background(Color.White.copy(alpha = .14f))) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(DeepRed, Ember, Peach))),
            )
        }
    }

    /** Die Ziffern glühen: ein weiter und ein enger Lichtschein, darüber der dunkelrote Kern. */
    @Composable
    override fun RestTimer(remainingSeconds: Int, modifier: Modifier) {
        val clock = formatClock(remainingSeconds)
        val digits = type.title.copy(
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            fontFeatureSettings = "tnum",
            lineHeight = 1.em,
        )
        Box(modifier.clearAndSetSemantics { text = AnnotatedString(clock) }, contentAlignment = Alignment.Center) {
            listOf(
                digits.copy(color = Color(0xFFFF8A4A), shadow = Shadow(Color(0xFFFF8A4A), blurRadius = 90f)),
                digits.copy(color = Ember, shadow = Shadow(Ember, blurRadius = 28f)),
                digits.copy(brush = Brush.verticalGradient(listOf(Color(0xFFC42A04), DeepRed, Color(0xFFD93402)))),
            ).forEach { layer ->
                BasicText(
                    text = clock,
                    style = layer,
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 48.sp, maxFontSize = 190.sp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Dreht Text um 90 Grad, sodass er von oben nach unten läuft. */
private fun Modifier.readDownwards() = layout { measurable, constraints ->
    val placeable = measurable.measure(
        Constraints(maxWidth = constraints.maxHeight, maxHeight = constraints.maxWidth),
    )
    layout(placeable.height, placeable.width) {
        placeable.placeWithLayer(
            x = (placeable.height - placeable.width) / 2,
            y = (placeable.width - placeable.height) / 2,
        ) { rotationZ = 90f }
    }
}
