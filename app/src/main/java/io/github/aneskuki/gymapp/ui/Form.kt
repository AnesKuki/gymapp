package io.github.aneskuki.gymapp.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.ui.theme.AppTheme

/** Seite mit Eingaben. Die Knöpfe in [buttons] bleiben unten stehen, auch über der Tastatur. */
@Composable
fun FormPage(
    title: String,
    onBack: (() -> Unit)?,
    buttons: @Composable ColumnScope.() -> Unit,
    position: String = "",
    content: @Composable ColumnScope.() -> Unit,
) {
    val theme = AppTheme.current
    Column(Modifier.fillMaxSize().then(theme.pageBackground).imePadding()) {
        Column(Modifier.weight(1f).statusBarsPadding().bouncyScroll().padding(bottom = 24.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconAction(R.drawable.ic_back, stringResource(R.string.back), onBack)
                }
                Box(Modifier.weight(1f))
                Text(position, style = theme.type.label, color = theme.colors.onBackground, modifier = Modifier.padding(end = 16.dp))
            }
            Column(Modifier.padding(horizontal = 24.dp)) {
                Text(title, style = theme.type.title, color = theme.colors.onBackground, modifier = Modifier.semantics { heading() })
                content()
            }
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), content = buttons)
        // Dunkler Streifen hinter der Systemleiste, passend zu ihren hellen Symbolen.
        Box(Modifier.fillMaxWidth().background(theme.colors.panel).navigationBarsPadding())
    }
}

@Composable
fun MainButton(label: String, onClick: () -> Unit) {
    val colors = AppTheme.current.colors
    BottomButton(label, onClick, background = colors.panel, content = colors.onPanel)
}

@Composable
fun SecondButton(label: String, onClick: () -> Unit) {
    BottomButton(label, onClick, background = Color.Transparent, content = AppTheme.current.colors.onBackground)
}

@Composable
private fun BottomButton(label: String, onClick: () -> Unit, background: Color, content: Color) {
    val theme = AppTheme.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .background(background, theme.shapes.control)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = theme.type.section, color = content)
    }
}

@Composable
fun SectionTitle(text: String) {
    val theme = AppTheme.current
    Text(
        text = text,
        style = theme.type.section,
        color = theme.colors.onBackground,
        modifier = Modifier.padding(top = 24.dp, bottom = 12.dp).semantics { heading() },
    )
}

@Composable
fun SmallText(text: String, modifier: Modifier = Modifier) {
    val theme = AppTheme.current
    Text(text, style = theme.type.label, color = theme.colors.onBackground, modifier = modifier)
}

/** Der Hinweis unter einer Eingabe, ohne [text] klappt er zu. Mit [scrollKey] rückt er ins Bild und schüttelt sich, sobald sich der Wert ändert. */
@Composable
fun ErrorText(text: String?, scrollKey: Any?) {
    val theme = AppTheme.current
    // Beim Zuklappen steht der letzte Hinweis noch da.
    var lastText by remember { mutableStateOf("") }
    if (text != null) lastText = text
    AnimatedVisibility(
        visible = text != null,
        modifier = Modifier.shakeOn(scrollKey),
        enter = expandVertically(Motion.quick()) + fadeIn(Motion.quick()),
        exit = shrinkVertically(Motion.quick()) + fadeOut(Motion.quick()),
    ) {
        val requester = remember { BringIntoViewRequester() }
        LaunchedEffect(scrollKey) { if (scrollKey != null) requester.bringIntoView() }
        Text(
            text = lastText,
            style = theme.type.label,
            color = theme.colors.error,
            modifier = Modifier
                .padding(top = 6.dp)
                .bringIntoViewRequester(requester)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/** Eine Antwort aus mehreren, als Knöpfe nebeneinander. */
@Composable
fun <T> OneOf(options: List<T>, selected: T?, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    val tick = rememberTick()
    ChipRow(Modifier.selectableGroup()) {
        options.forEach { option ->
            val isSelected = option == selected
            Chip(label(option), isSelected, Modifier.selectable(isSelected, role = Role.RadioButton) { tick(); onSelect(option) })
        }
    }
}

/** Beliebig viele Antworten. [none] ist gewählt, solange nichts anderes gewählt ist. */
@Composable
fun <T> AnyOf(options: List<T>, selected: Set<T>, label: @Composable (T) -> String, onChange: (Set<T>) -> Unit, none: String? = null) {
    val tick = rememberTick()
    ChipRow {
        if (none != null) {
            Chip(none, selected.isEmpty(), Modifier.toggleable(selected.isEmpty(), role = Role.Checkbox) { tick(); onChange(emptySet()) })
        }
        options.forEach { option ->
            val isSelected = option in selected
            Chip(label(option), isSelected, Modifier.toggleable(isSelected, role = Role.Checkbox) { tick(); onChange(selected.toggle(option, it)) })
        }
    }
}

/** Ein feiner Ruck in der Hand, wenn sich eine Auswahl ändert. */
@Composable
private fun rememberTick(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    return { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) }
}

private fun <T> Set<T>.toggle(option: T, isOn: Boolean) = if (isOn) this + option else this - option

@Composable
private fun ChipRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun Chip(label: String, isSelected: Boolean, modifier: Modifier) {
    val theme = AppTheme.current
    val background by animateColorAsState(if (isSelected) theme.colors.panel else theme.colors.background, Motion.quick())
    val content by animateColorAsState(if (isSelected) theme.colors.onPanel else theme.colors.onBackground, Motion.quick())
    Box(
        modifier = modifier
            .background(background, theme.shapes.control)
            .border(1.dp, theme.colors.onBackground, theme.shapes.control)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = theme.type.body, color = content)
    }
}

/** Eine Zeile mit rundem Punkt, für Antworten mit Erklärung. */
@Composable
fun RadioRow(label: String, hint: String, isSelected: Boolean, onSelect: () -> Unit) {
    val theme = AppTheme.current
    val tick = rememberTick()
    MarkedRow(label, hint, Modifier.selectable(isSelected, role = Role.RadioButton) { tick(); onSelect() }) {
        Marker(isSelected, theme.shapes.radio)
    }
}

/** Eine Zeile zum An- und Abhaken. */
@Composable
fun CheckRow(label: String, isChecked: Boolean, onChange: (Boolean) -> Unit) {
    val theme = AppTheme.current
    val tick = rememberTick()
    MarkedRow(label, null, Modifier.toggleable(isChecked, role = Role.Checkbox) { tick(); onChange(it) }) {
        Marker(isChecked, theme.shapes.marker)
    }
}

@Composable
private fun Marker(isOn: Boolean, shape: Shape) {
    val colors = AppTheme.current.colors
    val fill = animateFloatAsState(if (isOn) 1f else 0f, Motion.springy())
    Box(Modifier.size(22.dp).border(1.5.dp, colors.onBackground, shape), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(12.dp)
                .graphicsLayer {
                    scaleX = fill.value
                    scaleY = fill.value
                    alpha = fill.value.coerceIn(0f, 1f)
                }
                .background(colors.accent, shape),
        )
    }
}

@Composable
private fun MarkedRow(label: String, hint: String?, modifier: Modifier, marker: @Composable () -> Unit) {
    val theme = AppTheme.current
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        marker()
        Column {
            Text(label, style = theme.type.body, color = theme.colors.onBackground)
            if (hint != null) SmallText(hint)
        }
    }
    HorizontalDivider(color = theme.colors.line)
}

/** Zahlenfeld mit Einheit hinter der Zahl. [value] gilt nur für den Anfang, danach zählt das Getippte. */
@Composable
fun NumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    unit: String = "",
    decimal: Boolean = false,
    isLast: Boolean = false,
    error: String? = null,
    scrollKey: Any? = null,
) {
    val theme = AppTheme.current
    var text by rememberSaveable { mutableStateOf(value) }
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val lineWidth by animateDpAsState(if (error != null || isFocused) 2.dp else 1.dp, Motion.quick())
    val lineColor by animateColorAsState(
        when {
            error != null -> theme.colors.error
            isFocused -> theme.colors.accent
            else -> theme.colors.onBackground
        },
        Motion.quick(),
    )
    SmallText(label, Modifier.padding(top = 16.dp, bottom = 6.dp).clearAndSetSemantics { })
    BasicTextField(
        value = text,
        onValueChange = { typed ->
            text = typed.filter { it.isDigit() || (decimal && it in ",.") }.take(6)
            onChange(text)
        },
        modifier = Modifier.fillMaxWidth().semantics {
            contentDescription = label
            if (error != null) error(error)
        },
        textStyle = theme.type.body.copy(color = theme.colors.onBackground),
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
            imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
        ),
        visualTransformation = UnitSuffix(unit),
        interactionSource = interactions,
        cursorBrush = SolidColor(theme.colors.accent),
        decorationBox = { field ->
            Box(
                modifier = Modifier
                    .shakeOn(scrollKey.takeIf { error != null })
                    .background(theme.colors.background, theme.shapes.control)
                    .border(lineWidth, lineColor, theme.shapes.control)
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) { field() }
        },
    )
    ErrorText(error, scrollKey)
}

private data class UnitSuffix(private val unit: String) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (unit.isEmpty() || text.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        val keepBeforeUnit = object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = offset
            override fun transformedToOriginal(offset: Int) = offset.coerceAtMost(text.length)
        }
        return TransformedText(text + AnnotatedString(" $unit"), keepBeforeUnit)
    }
}

/** Wert mit Minus und Plus daneben. */
@Composable
fun Stepper(label: String, value: String, lessLabel: String, moreLabel: String, onLess: () -> Unit, onMore: () -> Unit) {
    val theme = AppTheme.current
    val tick = rememberTick()
    var goesUp by remember { mutableStateOf(true) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            SmallText(label)
            // Mehr schiebt den Wert nach oben, weniger nach unten.
            AnimatedContent(
                targetState = value,
                modifier = Modifier.fillMaxWidth(),
                transitionSpec = {
                    val direction = if (goesUp) 1 else -1
                    (slideInVertically(Motion.quick()) { it * direction } + fadeIn(Motion.quick())) togetherWith
                        (slideOutVertically(Motion.quick()) { -it * direction } + fadeOut(Motion.quick()))
                },
            ) { shown ->
                Text(
                    text = shown,
                    style = theme.type.section,
                    color = theme.colors.onBackground,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
        StepButton("−", lessLabel) { tick(); goesUp = false; onLess() }
        StepButton("+", moreLabel) { tick(); goesUp = true; onMore() }
    }
}

@Composable
private fun StepButton(sign: String, label: String, onClick: () -> Unit) {
    val theme = AppTheme.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .background(theme.colors.background, theme.shapes.control)
            .border(1.dp, theme.colors.onBackground, theme.shapes.control)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(sign, style = theme.type.section, color = theme.colors.onBackground, modifier = Modifier.clearAndSetSemantics { })
    }
}
