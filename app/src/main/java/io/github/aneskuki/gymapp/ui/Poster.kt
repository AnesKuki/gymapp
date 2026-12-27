package io.github.aneskuki.gymapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Body
import io.github.aneskuki.gymapp.ui.theme.Guides
import io.github.aneskuki.gymapp.ui.theme.drawGuides
import kotlinx.coroutines.flow.map

/** Worauf eine Karte liegt. Glühen darf nur, was gerade dran oder gewählt ist. */
enum class Ground { GLOW, STONE, PANEL }

/** Die Fläche für alles, was gerade dran oder gewählt ist. */
@Composable
fun glow(): Brush {
    val (_, ember, light) = AppTheme.current.colors.heat
    return Brush.linearGradient(0f to ember, .55f to ember, 1f to light)
}

/**
 * Plakat über die ganze Breite: der Körper zwischen zwei Messlinien, darüber groß der [title]. [mark] steht oben
 * links, [facts] rechts neben dem Bild.
 */
@Composable
fun PosterCard(
    title: String,
    figure: Figure,
    body: Body,
    ground: Ground,
    modifier: Modifier = Modifier,
    mark: String? = null,
    facts: List<String> = emptyList(),
    onClick: () -> Unit,
) {
    val theme = AppTheme.current
    val colors = theme.colors
    val background = when (ground) {
        Ground.GLOW -> glow()
        Ground.STONE -> SolidColor(colors.stone)
        Ground.PANEL -> SolidColor(colors.panel)
    }
    val lines = if (ground == Ground.PANEL) colors.onPanel.copy(alpha = .13f) else colors.line
    val marker = if (ground == Ground.GLOW) colors.onBackground else colors.accent
    BoxWithConstraints(
        modifier
            .fullWidth()
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .background(background)
            .drawBehind { drawGuides(lines) }
            .heightIn(min = 280.dp),
    ) {
        val (left, right) = Guides.map { maxWidth * it }
        val shade = if (ground == Ground.GLOW) Modifier else Modifier.titleShade()
        WarmingBody(figure, body, Modifier.padding(start = left).then(shade).size(right - left, (right - left) * 1.6f))
        CompositionLocalProvider(LocalContentColor provides if (ground == Ground.PANEL) colors.onPanel else colors.onBackground) {
            if (mark != null) MarkedLabel(mark, Modifier.padding(start = PageMargin - MarkerHalf, top = 20.dp).widthIn(max = left - PageMargin), marker, isOneLine = true)
            Column(Modifier.padding(start = right - MarkerHalf, top = 56.dp, end = 8.dp), Arrangement.spacedBy(18.dp)) {
                facts.forEach { MarkedLabel(it, marker = marker, isOneLine = true) }
            }
        }
        Text(
            text = title,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = PageMargin, end = PageMargin, top = 128.dp, bottom = 14.dp),
            color = if (ground == Ground.GLOW) colors.onBackground else colors.onPanel,
            overflow = TextOverflow.Ellipsis,
            maxLines = 2,
            style = theme.type.title.copy(
                fontSize = posterSize(title, constraints.maxWidth - with(LocalDensity.current) { (PageMargin * 2).roundToPx() }, largest = 64.dp, wrapped = 44.dp),
                hyphens = Hyphens.None,
            ),
        )
    }
}

/** Platzhalter, bis Übungen und Muskeln geladen sind. */
@Composable
fun PosterSkeleton() = SkeletonLine(0.dp, 280.dp, Modifier.fullWidth())

/** Seite mit großem Titel ohne Bild, für Plakate darunter. [facts] stehen oben auf den Messlinien. */
@Composable
fun PosterPage(title: String, onBack: () -> Unit, facts: List<String>, buttons: @Composable ColumnScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val theme = AppTheme.current
    val scroll = rememberScrollState()
    var titleHeight by remember { mutableIntStateOf(0) }
    val titleEnd = { (titleHeight - scroll.value).toFloat() }
    Column(Modifier.fillMaxSize().then(theme.pageBackground).imePadding()) {
        Box {
            TopBar(title, onBack, titleEnd)
            // Sie machen dem kleinen Titel Platz.
            BoxWithConstraints(Modifier.statusBarsPadding().fillMaxWidth().graphicsLayer { alpha = 1 - goneShare(titleEnd()) }) {
                facts.zip(Guides).forEach { (fact, guide) ->
                    MarkedLabel(fact, Modifier.padding(start = maxWidth * guide - MarkerHalf).heightIn(min = BarHeight))
                }
            }
        }
        Column(Modifier.weight(1f).bouncyScroll(scroll, rememberBounce()).padding(bottom = 24.dp)) {
            BoxWithConstraints(Modifier.onSizeChanged { titleHeight = it.height }.padding(start = PageMargin, end = PageMargin, bottom = 28.dp).fillMaxWidth()) {
                Text(
                    text = title,
                    style = theme.type.title.copy(fontSize = posterSize(title, constraints.maxWidth, largest = 64.dp, wrapped = 50.dp), hyphens = Hyphens.None),
                    color = theme.colors.onBackground,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Column(Modifier.padding(horizontal = PageMargin), content = content)
        }
        BottomBar(buttons)
    }
}
