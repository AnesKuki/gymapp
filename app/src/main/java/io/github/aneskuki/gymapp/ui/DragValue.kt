package io.github.aneskuki.gymapp.ui

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first

/**
 * Ziehen ändert [value], alle [step] um eins und mit einem Ruck. Schon das Anfassen meldet den jetzigen Wert, damit ein
 * Startwert ab dann zählt. Mehr ist rechts oder oben, mit [isMoreDown] unten.
 */
@Composable
fun Modifier.dragSteps(orientation: Orientation, step: Dp, value: Int, range: IntRange, isMoreDown: Boolean = false, onChange: (Int) -> Unit): Modifier {
    val haptics = LocalHapticFeedback.current
    val focus = LocalFocusManager.current
    val pixels = with(LocalDensity.current) { step.toPx() } * if (orientation == Orientation.Vertical && !isMoreDown) -1 else 1
    val latest by rememberUpdatedState(value)
    val report by rememberUpdatedState(onChange)
    val drag = remember { Drag() }
    return draggable(
        state = rememberDraggableState { delta ->
            drag.moved += delta
            val new = (drag.start + drag.moved / pixels).roundToInt().coerceIn(range)
            if (new != drag.last) {
                drag.last = new
                haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                report(new)
            }
        },
        orientation = orientation,
        onDragStarted = {
            focus.clearFocus()
            drag.moved = 0f
            drag.start = latest.coerceIn(range)
            drag.last = drag.start
            report(drag.start)
        },
    )
}

private class Drag {
    var start = 0
    var last = 0
    var moved = 0f
}

/**
 * Die große Zahl selbst, ein Tipp darauf öffnet die Tastatur. Ohne [text] steht blass [start] da. Er zählt erst,
 * wenn man die Zahl berührt hat.
 */
@Composable
fun TypedNumber(label: String, text: String?, start: String, isDecimal: Boolean, style: TextStyle, onType: (String) -> Unit, modifier: Modifier = Modifier, error: String? = null, interactions: MutableInteractionSource = remember { MutableInteractionSource() }) {
    val colors = AppTheme.current.colors
    val focus = LocalFocusManager.current
    val keyboard = WindowInsets.ime
    val density = LocalDensity.current
    val isTyping by interactions.collectIsFocusedAsState()
    val shown = text ?: start
    var field by remember { mutableStateOf(TextFieldValue(shown)) }
    // Nur beim Tippen gilt das Feld, sonst der Wert von außen.
    if (!isTyping && field.text != shown) field = TextFieldValue(shown)
    LaunchedEffect(isTyping) {
        if (!isTyping) return@LaunchedEffect
        if (text == null) onType(start)
        field = field.copy(selection = TextRange(0, field.text.length))
        // Schließt man die Tastatur mit Zurück, ist das Tippen zu Ende und man kann wieder ziehen.
        snapshotFlow { keyboard.getBottom(density) > 0 }.dropWhile { !it }.first { !it }
        focus.clearFocus()
    }
    BasicTextField(
        value = field,
        onValueChange = { typed ->
            val allowed = typed.text.filter { it.isDigit() || (isDecimal && it in ",.") }.take(if (isDecimal) 6 else 3)
            val isNew = allowed != field.text
            field = typed.copy(text = allowed)
            if (isNew) onType(allowed)
        },
        modifier = modifier.width(IntrinsicSize.Min).semantics {
            contentDescription = label
            if (error != null) error(error)
        },
        textStyle = style.copy(color = colors.onBackground.copy(alpha = if (text == null && !isTyping) .5f else 1f), fontFeatureSettings = "tnum"),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions { focus.clearFocus() },
        interactionSource = interactions,
        cursorBrush = SolidColor(colors.onBackground),
    )
}
