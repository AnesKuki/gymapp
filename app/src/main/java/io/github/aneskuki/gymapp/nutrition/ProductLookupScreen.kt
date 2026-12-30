package io.github.aneskuki.gymapp.nutrition

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.SubPage
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo

/** Steht da, solange nach einem neuen Produkt gesucht wird. */
@Composable
fun ProductLookupScreen(barcode: String, onBack: () -> Unit) {
    val ink = AppTheme.current.colors.onBackground
    SubPage(stringResource(R.string.scan_looking), onBack, Photo.FOOD) {
        Note(stringResource(R.string.scan_looking_note))
        Spacer(
            Modifier
                .padding(top = 32.dp)
                .fillMaxWidth()
                .height(120.dp)
                .heatSweep(strength = 1f)
                .drawBehind {
                    // Nur nachempfunden: Jede Ziffer gibt einen Strich und eine Lücke.
                    val bars = barcode.map { it.digitToInt() }.flatMap { listOf(1 + it % 4 to 1 + it / 4, 1 to 1 + it % 3) }
                    val unit = size.width / bars.sumOf { it.first + it.second }
                    bars.fold(0f) { left, (bar, gap) ->
                        drawRect(ink, Offset(left, 0f), Size(bar * unit, size.height))
                        left + (bar + gap) * unit
                    }
                },
        )
        SmallText(barcode, Modifier.padding(top = 10.dp))
    }
}

/** Ein Streifen Glut, der ruhig über den Inhalt hin- und herwandert, solange etwas geprüft wird. */
@Composable
fun Modifier.heatSweep(strength: Float): Modifier {
    val (deep, ember, peach) = AppTheme.current.colors.heat
    val place by rememberInfiniteTransition().animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse))
    return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val half = size.width * .28f
        val middle = -half / 2 + (size.width + half) * place
        val glow = Brush.horizontalGradient(
            0f to deep.copy(alpha = 0f), .3f to deep, .45f to ember, .5f to peach, .55f to ember, .7f to deep, 1f to deep.copy(alpha = 0f),
            startX = middle - half, endX = middle + half,
        )
        drawRect(glow, Offset(middle - half, 0f), Size(2 * half, size.height), alpha = strength, blendMode = BlendMode.SrcAtop)
    }
}
