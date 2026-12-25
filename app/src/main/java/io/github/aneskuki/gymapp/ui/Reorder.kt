package io.github.aneskuki.gymapp.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.offset
import androidx.compose.ui.zIndex
import io.github.aneskuki.gymapp.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** [grip] gehört an den Griff, [actions] an die Zeile. Damit lässt sie sich auch ohne Ziehen verschieben, zum Beispiel mit TalkBack. */
class ReorderHandle(val grip: Modifier, val actions: Modifier, val isLifted: Boolean)

/**
 * Zeilen untereinander, die sich am Griff umsortieren lassen. [onReorder] bekommt nach dem Loslassen die neue Reihenfolge.
 * shortcut: Die Seite scrollt beim Ziehen nicht mit. Das lohnt sich, sobald ein Workout länger als der Bildschirm wird.
 */
@Composable
fun <T> ReorderColumn(items: List<T>, id: (T) -> String, onReorder: (List<String>) -> Unit, row: @Composable (T, ReorderHandle) -> Unit) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val save by rememberUpdatedState(onReorder)
    val state = remember { ReorderState(scope, { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) }) { save(it) } }
    val byId = items.associateBy(id)
    state.show(items.map(id))
    val up = stringResource(R.string.move_up)
    val down = stringResource(R.string.move_down)

    Column {
        state.order.forEach { rowId ->
            val item = byId[rowId] ?: return@forEach
            key(rowId) {
                val isLifted = state.lifted == rowId
                val lift by animateFloatAsState(if (isLifted) 1.03f else 1f, Motion.quick())
                val grip = Modifier.pointerInput(rowId) {
                    detectVerticalDragGestures(
                        onDragStart = { state.lifted = rowId },
                        onDragEnd = { state.drop(rowId) },
                        onDragCancel = { state.drop(rowId) },
                    ) { change, distance ->
                        change.consume()
                        state.drag(rowId, distance)
                    }
                }
                val actions = Modifier.semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(up) { state.step(rowId, -1) },
                        CustomAccessibilityAction(down) { state.step(rowId, 1) },
                    )
                }
                Box(
                    Modifier
                        .zIndex(if (isLifted) 1f else 0f)
                        .onSizeChanged { state.heights[rowId] = it.height }
                        .graphicsLayer {
                            translationY = state.shift(rowId).value
                            scaleX = lift
                            scaleY = lift
                        },
                ) { row(item, ReorderHandle(grip, actions, isLifted)) }
            }
        }
    }
}

private class ReorderState(private val scope: CoroutineScope, private val onSwap: () -> Unit, private val save: (List<String>) -> Unit) {
    var order by mutableStateOf(emptyList<String>())
    private var shown by mutableStateOf(emptyList<String>())
    var lifted by mutableStateOf<String?>(null)
    val heights = mutableMapOf<String, Int>()

    /** Wie weit eine Zeile gerade neben ihrem Platz liegt. */
    private val shifts = mutableMapOf<String, Animatable<Float, AnimationVector1D>>()

    /** Übernimmt die gespeicherte Reihenfolge, aber nur wenn sie neu ist. Sonst spränge eine gerade gezogene Zeile zurück. */
    fun show(ids: List<String>) {
        if (ids == shown) return
        shown = ids
        order = ids
    }

    fun shift(id: String) = shifts.getOrPut(id) { Animatable(0f) }

    fun drag(id: String, distance: Float) {
        var offset = shift(id).value + distance
        val index = order.indexOf(id)
        val below = order.getOrNull(index + 1)?.let(heights::get)
        val above = order.getOrNull(index - 1)?.let(heights::get)
        // Ab der halben Nachbarzeile tauschen die beiden den Platz. Unter dem Finger bleibt die gezogene dabei stehen.
        if (below != null && offset > below / 2) {
            swap(id, 1)
            offset -= below
        } else if (above != null && offset < -above / 2) {
            swap(id, -1)
            offset += above
        }
        now { shift(id).snapTo(offset) }
    }

    fun drop(id: String) {
        lifted = null
        now { shift(id).animateTo(0f, Motion.springy()) }
        save(order)
    }

    fun step(id: String, by: Int): Boolean {
        if (order.indexOf(id) + by !in order.indices) return false
        val neighbour = heights[order[order.indexOf(id) + by]] ?: 0
        swap(id, by)
        slide(id, -by * neighbour)
        save(order)
        return true
    }

    private fun swap(id: String, by: Int) {
        val index = order.indexOf(id)
        val neighbour = order[index + by]
        order = order.toMutableList().apply { add(index + by, removeAt(index)) }
        slide(neighbour, by * (heights[id] ?: 0))
        onSwap()
    }

    /** Die Zeile hat schon ihren neuen Platz und gleitet vom alten dorthin. */
    private fun slide(id: String, from: Int) = now {
        shift(id).snapTo(from.toFloat())
        shift(id).animateTo(0f, Motion.quick())
    }

    /** Fängt noch vor dem nächsten Bild an, sonst blitzt die Zeile kurz an der falschen Stelle auf. */
    private fun now(action: suspend () -> Unit) {
        scope.launch(start = CoroutineStart.UNDISPATCHED) { action() }
    }
}
