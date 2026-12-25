package io.github.aneskuki.gymapp.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import io.github.aneskuki.gymapp.ui.theme.AppTheme

/** Platzhalter für einen Text, der noch lädt. Eine warme Welle läuft hindurch. */
@Composable
fun SkeletonLine(width: Dp, height: Dp, modifier: Modifier = Modifier) {
    val colors = AppTheme.current.colors
    val wave by rememberInfiniteTransition().animateFloat(-1f, 1.5f, infiniteRepeatable(tween(1400, easing = LinearEasing)))
    Box(
        modifier.size(width, height).drawBehind {
            drawRect(colors.line)
            val warm = listOf(Color.Transparent, colors.accent.copy(alpha = .4f), Color.Transparent)
            drawRect(Brush.horizontalGradient(warm, startX = wave * size.width, endX = (wave + 1) * size.width))
        },
    )
}
