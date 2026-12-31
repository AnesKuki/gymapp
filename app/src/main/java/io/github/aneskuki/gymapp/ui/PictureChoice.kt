package io.github.aneskuki.gymapp.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo

/** Ein Streifen quer über den Bildschirm. Gewählt glüht er auf und zeigt [hint], sonst ist er grau und dunkel. */
@Composable
fun PictureStrip(photo: Photo, label: String, hint: String, isSelected: Boolean, onSelect: () -> Unit, modifier: Modifier) {
    val theme = AppTheme.current
    val tick = rememberTick()
    val glow by animateFloatAsState(if (isSelected) 1f else 0f, tween(500, easing = Motion.EaseOut))
    val ink by animateColorAsState(if (isSelected) theme.colors.background else theme.colors.onBackground, Motion.quick())
    Box(modifier.fillMaxWidth().clipToBounds().selectable(isSelected, role = Role.RadioButton) { tick(); onSelect() }, Alignment.BottomStart) {
        theme.Cutout(photo, Modifier.fillMaxSize(), towards(Ash, 1 - glow))
        // Heller Grund, damit die Schrift auch über dem Gegenstand lesbar ist.
        val light = theme.colors.onBackground
        Column(
            Modifier.fillMaxWidth()
                .drawBehind { drawRect(Brush.verticalGradient(0f to light.copy(alpha = 0f), .4f to light.copy(alpha = .8f), 1f to light.copy(alpha = .9f)), alpha = glow) }
                .padding(horizontal = PageMargin)
                .padding(top = 32.dp, bottom = 12.dp),
        ) {
            Text(label, color = ink, style = theme.type.large)
            AnimatedVisibility(isSelected, enter = expandVertically(Motion.quick()) + fadeIn(Motion.quick()), exit = shrinkVertically(Motion.quick()) + fadeOut(Motion.quick())) {
                Text(hint, color = ink, style = theme.type.label)
            }
        }
    }
}

/** Ein Röntgenbild: Was fehlt, ist ein kaltes Negativ, was da ist, glüht. Umgeschaltet wird nach [delay] Millisekunden. */
@Composable
fun PictureTile(photo: Photo, label: String, isOn: Boolean, delay: Int, onChange: (Boolean) -> Unit, modifier: Modifier) {
    val theme = AppTheme.current
    val tick = rememberTick()
    val glow by animateFloatAsState(if (isOn) 1f else 0f, tween(400, delay, Motion.EaseOut))
    val ground by animateColorAsState(if (isOn) theme.colors.panel else theme.colors.background, tween(180, delay))
    val ink by animateColorAsState(if (isOn) theme.colors.onPanel else theme.colors.onBackground, tween(180, delay))
    Box(modifier.clipToBounds().toggleable(isOn, role = Role.Checkbox) { tick(); onChange(it) }, Alignment.BottomStart) {
        theme.Cutout(photo, Modifier.fillMaxSize(), towards(XRay, 1 - glow))
        Text(label, Modifier.background(ground).padding(horizontal = 10.dp, vertical = 4.dp), ink, style = theme.type.label.copy(hyphens = Hyphens.Auto))
    }
}

private val Plain = ColorMatrix().values

private val Ash = FloatArray(20).also { matrix -> for (row in 0..2) floatArrayOf(.1f, .32f, .03f).copyInto(matrix, row * 5) }.also { it[18] = 1f }

/** Helles wird dunkel und Dunkles bläulich hell. */
private val XRay = FloatArray(20).also { matrix ->
    listOf(.8f, .9f, 1.15f).forEachIndexed { row, tint ->
        floatArrayOf(-.2f * tint, -.67f * tint, -.07f * tint, 0f, .78f * tint * 255).copyInto(matrix, row * 5)
    }
}.also { it[18] = 1f }

/** Mischt die Farben eines Bilds: 0 lässt es, wie es ist, 1 ist ganz [look]. */
private fun towards(look: FloatArray, share: Float): ColorFilter? =
    if (share <= 0f) null else ColorFilter.colorMatrix(ColorMatrix(FloatArray(20) { Plain[it] + (look[it] - Plain[it]) * share }))
