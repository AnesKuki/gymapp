package io.github.aneskuki.gymapp.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Antwort auf jeden Druck: Die Fläche gibt nach und glüht unter dem Finger in [color], beim Loslassen
 * federt sie zurück und kühlt ab. Damit auch der Hintergrund nachgibt, gehört `clickable` vor `background`.
 */
data class HeatIndication(private val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = HeatNode(interactionSource, color)
}

private class HeatNode(private val source: InteractionSource, private val color: Color) : Modifier.Node(), DrawModifierNode {
    private val depth = Animatable(0f)
    private val heat = Animatable(0f)
    private var finger = Offset.Unspecified
    private var warming: Job? = null
    private var cooling: Job? = null

    override fun onAttach() {
        coroutineScope.launch {
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> warm(interaction.pressPosition)
                    is PressInteraction.Release, is PressInteraction.Cancel -> cool()
                }
            }
        }
    }

    private fun warm(position: Offset) {
        finger = position
        cooling?.cancel()
        warming = coroutineScope.launch {
            launch { depth.animateTo(1f, Motion.press()) }
            heat.animateTo(1f, Motion.press())
        }
    }

    private fun cool() {
        cooling = coroutineScope.launch {
            // Bei einem schnellen Tipp kommen Druck und Loslassen zugleich an, gesehen werden soll er trotzdem.
            warming?.join()
            launch { depth.animateTo(0f, Motion.springy()) }
            heat.animateTo(0f, tween(500, easing = Motion.EaseOut))
        }
    }

    override fun ContentDrawScope.draw() {
        // Überall gleich tief, egal wie groß die Fläche ist.
        val inset = (8.dp.toPx() / size.maxDimension).coerceAtMost(.08f)
        scale(1 - inset * depth.value) {
            this@draw.drawContent()
            if (heat.value > 0f) {
                val center = if (finger.isSpecified) finger else this.center
                val radius = (60 + 60 * heat.value).dp.toPx()
                val glow = Brush.radialGradient(listOf(color.copy(alpha = .55f), color.copy(alpha = 0f)), center, radius)
                clipRect { drawCircle(glow, radius, center, alpha = heat.value) }
            }
        }
    }
}
