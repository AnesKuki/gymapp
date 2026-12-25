package io.github.aneskuki.gymapp.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Body
import io.github.aneskuki.gymapp.ui.theme.Photo
import io.github.aneskuki.gymapp.ui.theme.Scene

val CoverHeight = 270.dp

/**
 * Hintergrund einer Seite mit Bild. Das Bild steht fest, Titel und Inhalt gleiten darüber: Ab [titleEnd], der
 * Unterkante des Titels, liegt der normale Seitenhintergrund darauf. So bleibt auch beim Ziehen keine Lücke.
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
    }
    // Die Symbole der Statusleiste sind dunkel, das Bild ist es dort manchmal auch. Ist der Titel weggescrollt, verschwindet es dort ganz.
    val veil = theme.colors.background
    Box(
        Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).drawBehind {
            drawRect(Brush.verticalGradient(listOf(veil.copy(alpha = .75f), veil.copy(alpha = 0f))))
            drawRect(veil, alpha = 1 - (titleEnd() / 96.dp.toPx()).coerceIn(0f, 1f))
        },
    )
    Box(
        Modifier
            .fillMaxSize()
            .drawWithContent { clipRect(top = (statusBar + titleEnd()).coerceAtLeast(0f)) { this@drawWithContent.drawContent() } }
            .then(theme.pageBackground),
    )
}

/** Heller Schein, damit ein dunkles Symbol auch auf dunklen Stellen im Bild zu sehen ist. */
@Composable
fun Modifier.lightBehind(): Modifier {
    val light = AppTheme.current.colors.background
    return drawBehind { drawCircle(Brush.radialGradient(.3f to light.copy(alpha = .8f), 1f to light.copy(alpha = 0f)), size.width * .6f) }
}

/** Zurück-Pfeil und Titel, groß über dem Bild. */
@Composable
fun CoverTitle(title: String, onBack: () -> Unit, height: Dp, onHeight: (Int) -> Unit) {
    Box(Modifier.fillMaxWidth().onSizeChanged { onHeight(it.height) }.heightIn(min = height)) {
        IconAction(R.drawable.ic_back, stringResource(R.string.back), onBack, Modifier.padding(8.dp).lightBehind())
        PosterText(title)
    }
}

/** Ein einzelnes Wort füllt die Zeile. Mehrere stehen kleiner, damit vom Bild etwas übrig bleibt. Umbrochen wird nie mitten im Wort. */
@Composable
private fun BoxScope.PosterText(text: String) {
    val theme = AppTheme.current
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val dark = theme.colors.heat.first()
    BoxWithConstraints(
        Modifier
            .align(Alignment.BottomStart)
            .padding(top = 72.dp)
            .fillMaxWidth()
            .drawBehind {
                // Der Schatten beginnt über dem Titel, das Bild darüber bleibt klar.
                val top = -96.dp.toPx()
                val textStart = -top / (size.height - top)
                val shade = Brush.verticalGradient(
                    0f to dark.copy(alpha = 0f), textStart * .5f to dark.copy(alpha = .16f), textStart to dark.copy(alpha = .54f), 1f to dark.copy(alpha = .9f),
                    startY = top, endY = size.height,
                )
                drawRect(shade, Offset(0f, top), Size(size.width, size.height - top))
            }
            .padding(start = PageMargin, end = PageMargin, bottom = 14.dp),
    ) {
        val width = constraints.maxWidth
        val size = remember(text, width, density, theme) {
            val largest = with(density) { (if (' ' in text) 60.dp else 104.dp).toSp() }
            fun style(): TextStyle = theme.type.title.copy(fontSize = largest)
            val widest = text.split(' ').maxOf { measurer.measure(it, style(), softWrap = false).size.width }
            largest * (.97f * width / widest).coerceAtMost(1f)
        }
        Text(
            text = text,
            style = theme.type.title.copy(fontSize = size, hyphens = Hyphens.None),
            color = theme.colors.onPanel,
            modifier = Modifier.semantics { heading() },
        )
    }
}
