package io.github.aneskuki.gymapp.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.formatClock
import io.github.aneskuki.gymapp.ui.Motion
import kotlin.math.roundToInt

private val Bone = Color(0xFFEFEFE8)
private val Ink = Color(0xFF181816)
private val Ember = Color(0xFFFF4B05)
private val DeepRed = Color(0xFF8E1A00)
private val Peach = Color(0xFFFFC79C)
private val Stone = Color(0xFF8C847D)
private val DarkStone = Color(0xFF635C57)
private val Midnight = Color(0xFF05060F)
private val ColdBlue = Color(0xFF2B3BB0)
private val Violet = Color(0xFF7A1E80)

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
        stone = Stone,
        quiet = DarkStone,
        line = Ink.copy(alpha = .13f),
        error = DeepRed,
        heat = listOf(DeepRed, Ember, Peach),
        cold = listOf(Midnight, ColdBlue, Violet),
        night = Ink,
    )

    override val type = AppType(
        title = hostGroteskStyle(50, FontWeight.Light, lineHeight = 1.05f, tracking = -.04f).copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Heading),
        large = hostGroteskStyle(30, FontWeight.Light, lineHeight = 1.15f, tracking = -.02f),
        section = hostGroteskStyle(18, FontWeight.Medium),
        body = hostGroteskStyle(18, FontWeight.Normal),
        label = hostGroteskStyle(14, FontWeight.Medium),
    )

    override val shapes = AppShapes(control = RectangleShape, marker = RectangleShape, radio = CircleShape)

    /** Vier ungleiche Messlinien, unten wärmer werdend. */
    override val pageBackground = Modifier.drawBehind {
        drawRect(Brush.verticalGradient(0f to Bone, .55f to Color(0xFFF3E9DC), 1f to Color(0xFFFFD3AE)))
        drawGuides(colors.line)
    }

    private val Photo.image
        get() = when (this) {
            Photo.TODAY -> R.drawable.motif_waermebild
            Photo.TRAINING -> R.drawable.motif_training
            Photo.FOOD -> R.drawable.motif_food
            Photo.PROGRESS -> R.drawable.motif_progress
            Photo.GYMS -> R.drawable.motif_gyms
            Photo.SETTINGS -> R.drawable.motif_settings
            Photo.BACKUP -> R.drawable.motif_backup
            Photo.START -> R.drawable.motif_start
            Photo.DONE -> R.drawable.motif_done
            Photo.TARGETS -> R.drawable.motif_targets
            Photo.PICK -> R.drawable.motif_pick
            Photo.MEAL -> R.drawable.motif_meal
            Photo.PLATE -> R.drawable.motif_plate
            Photo.GOAL_MUSCLE -> R.drawable.goal_muscle
            Photo.GOAL_LOSE -> R.drawable.goal_lose
            Photo.GOAL_STRENGTH -> R.drawable.goal_strength
            Photo.GOAL_FITNESS -> R.drawable.goal_fitness
            Photo.GEAR_BENCH -> R.drawable.gear_bench
            Photo.GEAR_CABLE -> R.drawable.gear_cable
            Photo.GEAR_MACHINES -> R.drawable.motif_settings
            Photo.GEAR_PULL_UP -> R.drawable.gear_pullup
            Photo.GEAR_TRAP_BAR -> R.drawable.gear_trapbar
            Photo.SLEEP -> R.drawable.sleep
        }

    /** Wo der Ausschnitt für eine Unterseite beginnt, als Anteil der Bildhöhe. */
    private val Photo.cut
        get() = when (this) {
            Photo.TODAY -> .02f
            Photo.TRAINING, Photo.PROGRESS -> .04f
            Photo.FOOD -> .1f
            Photo.GYMS -> .1f
            Photo.SETTINGS -> .36f
            Photo.BACKUP -> .19f
            Photo.START -> .06f
            Photo.DONE -> .06f
            Photo.TARGETS -> .14f
            Photo.PICK -> .06f
            Photo.MEAL -> .2f
            Photo.PLATE -> .19f
            else -> 0f
        }

    @Composable
    override fun Cutout(photo: Photo, modifier: Modifier, filter: ColorFilter?) =
        Image(painterResource(photo.image), contentDescription = null, modifier, contentScale = ContentScale.Crop, colorFilter = filter)

    @Composable
    override fun Motif(photo: Photo, title: String, modifier: Modifier) {
        BoxWithConstraints(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
            SettlingImage(photo.image, Alignment.TopCenter, Modifier.fillMaxSize())
            BasicText(
                text = title,
                style = type.title.copy(color = Bone, textAlign = TextAlign.Center, lineHeight = 1.em),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 32.sp, maxFontSize = 132.sp),
                modifier = Modifier
                    // Im Training steht der Titel auf Kopf und Rücken, darüber ist das Bild hell.
                    .then(if (photo == Photo.TRAINING) Modifier.padding(top = maxWidth * .6f, bottom = 8.dp) else Modifier.fillMaxHeight(.7f))
                    // Die Startseite ist unter dem Titel schon dunkel genug.
                    .then(if (photo == Photo.TODAY) Modifier else Modifier.softShade())
                    .readDownwards()
                    .semantics { heading() },
            )
        }
    }

    @Composable
    override fun Picture(photo: Photo, modifier: Modifier) {
        val fromCut = Alignment { size, space, _ ->
            IntOffset((space.width - size.width) / 2, (-photo.cut * size.height).roundToInt().coerceAtLeast(space.height - size.height))
        }
        SettlingImage(photo.image, fromCut, modifier.clipToBounds())
    }

    @Composable
    override fun Progress(from: Float, to: Float, modifier: Modifier) {
        val track = LocalContentColor.current.copy(alpha = .14f)
        Box(
            modifier.height(15.dp).fillMaxWidth().drawBehind {
                drawRect(track)
                val start = from.coerceIn(0f, 1f) * size.width
                val end = to.coerceIn(0f, 1f) * size.width
                if (end > start) drawRect(Brush.horizontalGradient(colors.heat, start, end), Offset(start, 0f), Size(end - start, size.height))
            },
        )
    }

    /** Die Ziffern glühen: ein weiter und ein enger Lichtschein, darüber der dunkelrote Kern. */
    @Composable
    override fun RestTimer(remainingSeconds: Int, modifier: Modifier) {
        val clock = formatClock(remainingSeconds)
        val digits = type.title.copy(
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            fontFeatureSettings = "tnum",
            letterSpacing = 0.em,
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
                    autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 190.sp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Der Seitenrand und die [Guides]. */
fun DrawScope.drawGuides(color: Color) = (listOf(24.dp.toPx()) + Guides.map { it * size.width }).forEach { x ->
    drawLine(color, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
}

/** Das Bild kommt beim Öffnen langsam zur Ruhe. */
@Composable
private fun SettlingImage(@DrawableRes image: Int, alignment: Alignment, modifier: Modifier) {
    val zoom = remember { Animatable(1.12f) }
    LaunchedEffect(Unit) { zoom.animateTo(1f, tween(1400, easing = Motion.EaseOut)) }
    Image(
        painter = painterResource(image),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = alignment,
        modifier = modifier.graphicsLayer {
            scaleX = zoom.value
            scaleY = zoom.value
        },
    )
}

/** Weicher, nach außen heißer Schatten, damit helle Schrift auch auf hellen Stellen im Bild lesbar bleibt. */
private fun Modifier.softShade() = drawBehind {
    val radius = size.width * .8f
    scale(1f, size.height * .62f / radius) {
        drawCircle(Brush.radialGradient(0f to DeepRed.copy(alpha = .72f), .45f to DeepRed.copy(alpha = .55f), .7f to lerp(DeepRed, Ember, .6f).copy(alpha = .3f), 1f to Ember.copy(alpha = 0f), center = center, radius = radius), radius)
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
