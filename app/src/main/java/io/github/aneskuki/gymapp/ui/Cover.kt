package io.github.aneskuki.gymapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Body
import io.github.aneskuki.gymapp.ui.theme.Guides
import io.github.aneskuki.gymapp.ui.theme.Photo
import io.github.aneskuki.gymapp.ui.theme.Pillar
import io.github.aneskuki.gymapp.ui.theme.Scene
import io.github.aneskuki.gymapp.ui.theme.drawGuides

val CoverHeight = 270.dp

/**
 * Hintergrund einer Seite mit Bild. Das Bild steht fest, Titel und Inhalt gleiten darüber: Ab [titleEnd], der
 * Unterkante des Titels unter der [TopBar], liegt der normale Seitenhintergrund darauf. So bleibt auch beim Ziehen keine Lücke.
 */
@Composable
fun CoverBackground(scene: Scene, height: Dp, titleEnd: () -> Float) {
    val theme = AppTheme.current
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
    // Höher als der Titel: Dahinter liegen noch die Statusleiste und alles, was beim Ziehen frei wird.
    val picture = Modifier.fillMaxWidth().height(height + 200.dp)
    when (scene) {
        is Photo -> theme.Picture(scene, picture)
        is Body -> BodyPicture(scene, height, picture)
        is Pillar -> PillarPicture(scene, height, picture)
    }
    // Die Symbole der Statusleiste sind dunkel, das Bild ist es dort manchmal auch.
    val veil = theme.colors.background
    Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(Brush.verticalGradient(listOf(veil.copy(alpha = .75f), veil.copy(alpha = 0f)))))
    // Das Bild bleibt hinter der Leiste stehen. Es wird nur dunkler, erst passend zum Schatten des
    // großen Titels, dann für den kleinen hellen Titel in der Leiste.
    val dark = theme.colors.heat.first()
    Box(
        Modifier.fillMaxWidth().statusBarsPadding().height(BarHeight).drawBehind {
            drawRect(Brush.verticalGradient(0f to dark.copy(alpha = 0f), .4f to dark.copy(alpha = .7f), 1f to dark.copy(alpha = .85f)), alpha = (1 - (titleEnd() - 48.dp.toPx()) / 100.dp.toPx()).coerceIn(0f, 1f))
        },
    )
    Box(
        Modifier
            .fillMaxSize()
            .drawWithContent { clipRect(top = statusBar + BarHeight.toPx() + titleEnd().coerceAtLeast(0f)) { this@drawWithContent.drawContent() } }
            .then(theme.pageBackground),
    )
}

@Composable
private fun PillarPicture(scene: Pillar, height: Dp, modifier: Modifier) {
    val colors = AppTheme.current.colors
    val statusBar = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
    BoxWithConstraints(modifier.background(colors.stone).drawBehind { drawGuides(colors.line) }) {
        val (left, _, right) = Guides.map { maxWidth * it }
        // Der Titel steht halb im Bild und halb auf dem Stein.
        BodyPicture(scene.body, height, Modifier.padding(start = left).size(right - left, statusBar + height - 56.dp).titleShade())
        if (scene.fact != null) {
            CompositionLocalProvider(LocalContentColor provides colors.onBackground) {
                MarkedLabel(scene.fact, Modifier.padding(start = right - MarkerHalf, top = statusBar + 72.dp, end = 4.dp), isOneLine = true)
            }
        }
    }
}

/** Unten dunkelrot, damit ein heller Titel auf dem Bild lesbar bleibt. */
@Composable
fun Modifier.titleShade(): Modifier {
    val dark = AppTheme.current.colors.heat.first()
    return drawWithContent {
        drawContent()
        drawRect(Brush.verticalGradient(.55f to dark.copy(alpha = 0f), 1f to dark.copy(alpha = .85f)))
    }
}

/** Der Titel, groß über dem Bild. Er beginnt unter der [TopBar], [height] zählt sie mit. */
@Composable
fun CoverTitle(title: String, scene: Scene, height: Dp, onHeight: (Int) -> Unit) {
    val room = height - BarHeight
    Box(Modifier.fillMaxWidth().onSizeChanged { onHeight(it.height) }.heightIn(min = room)) {
        PosterText(title, isOnPillar = scene is Pillar, room)
    }
}

/**
 * Die Schriftgröße eines Titels, der [width] Pixel füllt, höchstens [largest]. Müsste er für eine Zeile kleiner als
 * [wrapped] werden, bricht er in dieser Größe um, aber nie mitten im Wort.
 */
@Composable
fun posterSize(text: String, width: Int, largest: Dp, wrapped: Dp): TextUnit {
    val theme = AppTheme.current
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(text, width, density, theme, largest, wrapped) {
        val style = theme.type.title.copy(fontSize = with(density) { largest.toSp() })
        /** Wie viel kleiner als [largest] es sein muss, um hineinzupassen. */
        fun shrink(part: String) = (.97f * width / measurer.measure(part, style, softWrap = false).size.width).coerceAtMost(1f)
        val inOneLine = largest * shrink(text)
        val size = if (inOneLine >= wrapped) inOneLine else minOf(wrapped, largest * text.split(' ').minOf(::shrink))
        with(density) { size.toSp() }
    }
}

/** Die Säule hat ihren Schatten schon im Bild, er reicht für zwei Zeilen. */
@Composable
private fun BoxScope.PosterText(text: String, isOnPillar: Boolean, room: Dp) {
    val theme = AppTheme.current
    val dark = theme.colors.heat.first()
    BoxWithConstraints(
        Modifier
            .align(Alignment.BottomStart)
            .padding(top = 8.dp)
            .fillMaxWidth()
            .drawBehind {
                if (isOnPillar) return@drawBehind
                // Der Schatten beginnt über dem Titel, das Bild darüber bleibt klar. Unter der Leiste endet er, sonst sähe man dort eine Kante.
                val top = -(room.toPx() - size.height).coerceIn(0f, 96.dp.toPx())
                val textStart = -top / (size.height - top)
                val shade = Brush.verticalGradient(
                    0f to dark.copy(alpha = 0f), textStart * .5f to dark.copy(alpha = .16f), textStart to dark.copy(alpha = .54f), 1f to dark.copy(alpha = .9f),
                    startY = top, endY = size.height,
                )
                drawRect(shade, Offset(0f, top), Size(size.width, size.height - top))
            }
            .padding(start = PageMargin, end = PageMargin, bottom = 14.dp),
    ) {
        Text(
            text = text,
            style = theme.type.title.copy(fontSize = posterSize(text, constraints.maxWidth, largest = 104.dp, wrapped = 60.dp), hyphens = Hyphens.None),
            color = theme.colors.onPanel,
            overflow = TextOverflow.Ellipsis,
            maxLines = if (isOnPillar) 2 else Int.MAX_VALUE,
            modifier = Modifier.semantics { heading() },
        )
    }
}
