package io.github.aneskuki.gymapp.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.onboarding.hint
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Scene
import kotlin.math.sign

/** Schlichte Seite mit Eingaben, wie im Onboarding. Die Knöpfe in [buttons] bleiben unten stehen, auch über der Tastatur. */
@Composable
fun FormPage(
    title: String,
    onBack: (() -> Unit)?,
    buttons: @Composable ColumnScope.() -> Unit,
    position: String = "",
    content: @Composable ColumnScope.() -> Unit,
) {
    val theme = AppTheme.current
    val scroll = rememberScrollState()
    var titleHeight by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().then(theme.pageBackground).imePadding()) {
        TopBar(title, onBack, { (titleHeight - scroll.value).toFloat() }) { Text(position, color = theme.colors.onBackground, style = theme.type.label) }
        Column(Modifier.weight(1f).bouncyScroll(scroll, rememberBounce()).padding(bottom = 24.dp)) {
            Text(
                text = title,
                style = theme.type.title,
                color = theme.colors.onBackground,
                modifier = Modifier.onSizeChanged { titleHeight = it.height }.padding(horizontal = PageMargin).semantics { heading() },
            )
            Column(Modifier.padding(horizontal = PageMargin), content = content)
        }
        BottomBar(buttons)
    }
}

/** Wie [FormPage], aber mit Bild. */
@Composable
fun FormPage(
    title: String,
    onBack: () -> Unit,
    scene: Scene,
    buttons: @Composable ColumnScope.() -> Unit,
    coverHeight: Dp = CoverHeight,
    content: @Composable ColumnScope.() -> Unit,
) = CoverPage(title, onBack, scene, { BottomBar(buttons) }, coverHeight, content)

@Composable
fun CoverPage(
    title: String,
    onBack: () -> Unit,
    scene: Scene,
    footer: @Composable () -> Unit = {},
    coverHeight: Dp = CoverHeight,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    val bounce = rememberBounce()
    var titleHeight by remember { mutableIntStateOf(0) }
    val titleEnd = { titleHeight - scroll.value + bounce.offset() }
    Box(Modifier.fillMaxSize()) {
        CoverBackground(scene, coverHeight, titleEnd)
        Column(Modifier.fillMaxSize().imePadding()) {
            TopBar(title, onBack, titleEnd, isOnPicture = true)
            Column(Modifier.weight(1f).bouncyScroll(scroll, bounce).padding(bottom = 24.dp)) {
                CoverTitle(title, scene, coverHeight) { titleHeight = it }
                Column(Modifier.padding(horizontal = PageMargin), content = content)
            }
            footer()
        }
    }
}

/**
 * Wie [FormPage], aber für lange Listen. Jede Zeile in [content] bekommt den [Modifier], damit sie sich am Rand
 * mitzieht. Beim Tippen machen Bild und Knöpfe Platz für die Liste, beim Scrollen geht die Tastatur zu.
 */
@Composable
fun ListPage(title: String, onBack: () -> Unit, scene: Scene, buttons: @Composable ColumnScope.() -> Unit, content: LazyListScope.(Modifier) -> Unit) {
    val list = rememberLazyListState()
    val bounce = rememberBounce()
    val focus = LocalFocusManager.current
    val isDragged by list.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isDragged) { if (isDragged) focus.clearFocus() }

    val keyboard = WindowInsets.ime
    val density = LocalDensity.current
    val isTyping by remember(keyboard, density) { derivedStateOf { keyboard.getBottom(density) > 0 } }
    LaunchedEffect(isTyping) { if (isTyping && list.firstVisibleItemIndex == 0) list.animateScrollToItem(1) }

    var titleHeight by remember { mutableIntStateOf(0) }
    // Der Titel ist die erste Zeile.
    val titleEnd = { if (list.firstVisibleItemIndex == 0) titleHeight - list.firstVisibleItemScrollOffset + bounce.offset() else 0f }
    Box(Modifier.fillMaxSize()) {
        CoverBackground(scene, CoverHeight, titleEnd)
        Column(Modifier.fillMaxSize().imePadding()) {
            TopBar(title, onBack, titleEnd, isOnPicture = true)
            LazyColumn(
                // Zeilen, die beim Gleiten unten hinausrutschen, zeichnet die Liste sonst über die Knöpfe.
                modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds().then(bounce.list),
                state = list,
                contentPadding = PaddingValues(bottom = 24.dp),
                overscrollEffect = null,
            ) {
                item { Column(bounce.row) { CoverTitle(title, scene, CoverHeight) { titleHeight = it } } }
                content(bounce.row.padding(horizontal = PageMargin))
            }
            AnimatedVisibility(!isTyping, enter = expandVertically(Motion.quick()) + fadeIn(Motion.quick()), exit = shrinkVertically(Motion.quick()) + fadeOut(Motion.quick())) {
                Column(Modifier.padding(horizontal = PageMargin, vertical = 8.dp), content = buttons)
            }
            SystemBarStrip()
        }
    }
}

@Composable
fun BottomBar(buttons: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(horizontal = PageMargin, vertical = 8.dp), content = buttons)
    SystemBarStrip()
}

/** Dunkler Streifen hinter der Systemleiste, passend zu ihren hellen Symbolen. */
@Composable
private fun SystemBarStrip() {
    Box(Modifier.fillMaxWidth().background(AppTheme.current.colors.panel).navigationBarsPadding())
}

@Composable
fun MainButton(label: String, onClick: () -> Unit) {
    val theme = AppTheme.current
    WideButton(label, onClick, theme.colors.onPanel, Modifier, Modifier.background(theme.colors.panel, theme.shapes.control))
}

/** Für alles neben dem [MainButton]. Den Abstand nach oben bringt er mit. */
@Composable
fun SecondButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    WideButton(label, onClick, AppTheme.current.colors.onBackground, modifier.padding(top = 8.dp), Modifier.buttonFrame())
}

/** Fragt nach und löscht erst beim zweiten Tipp. */
@Composable
fun DeleteButton(label: String = stringResource(R.string.delete), sureLabel: String = stringResource(R.string.delete_sure), onDelete: () -> Unit) {
    var isSure by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    SecondButton(
        label = if (isSure) sureLabel else label,
        onClick = {
            if (isSure) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onDelete()
            }
            isSure = true
        },
    )
}

@Composable
private fun WideButton(label: String, onClick: () -> Unit, color: Color, modifier: Modifier, frame: Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .then(frame)
            .heightIn(min = 56.dp)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = AppTheme.current.type.section, color = color, textAlign = TextAlign.Center)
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
    Text(text, style = theme.type.label, color = LocalContentColor.current, modifier = modifier)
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

/** Beliebig viele Antworten. [none] ist gewählt, solange nichts anderes gewählt ist. Mit [isColumn] stehen sie untereinander. */
@Composable
fun <T> AnyOf(options: List<T>, selected: Set<T>, label: @Composable (T) -> String, onChange: (Set<T>) -> Unit, none: String? = null, isColumn: Boolean = false) {
    val tick = rememberTick()
    ChipRow(maxInRow = if (isColumn) 1 else Int.MAX_VALUE) {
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
fun rememberTick(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    return { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) }
}

private fun <T> Set<T>.toggle(option: T, isOn: Boolean) = if (isOn) this + option else this - option

@Composable
private fun ChipRow(modifier: Modifier = Modifier, maxInRow: Int = Int.MAX_VALUE, content: @Composable () -> Unit) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = maxInRow) { content() }
}

/** Zeigt die jetzige Auswahl und klappt die anderen auf. */
@Composable
fun OpenerChip(label: String, isSelected: Boolean, isOpen: Boolean, onClick: () -> Unit) {
    val tick = rememberTick()
    val turn by animateFloatAsState(if (isOpen) -90f else 90f, Motion.quick())
    Chip(label, isSelected, Modifier.clickable(role = Role.DropdownList) { tick(); onClick() }) { color ->
        Icon(painterResource(R.drawable.ic_forward), null, Modifier.padding(start = 6.dp).size(18.dp).graphicsLayer { rotationZ = turn }, color)
    }
}

@Composable
private fun Chip(label: String, isSelected: Boolean, modifier: Modifier, trailing: @Composable (Color) -> Unit = {}) {
    val theme = AppTheme.current
    val background by animateColorAsState(if (isSelected) theme.colors.panel else theme.colors.background, Motion.quick())
    val content by animateColorAsState(if (isSelected) theme.colors.onPanel else theme.colors.onBackground, Motion.quick())
    Row(
        modifier = modifier
            .background(background, theme.shapes.control)
            .border(1.dp, theme.colors.onBackground, theme.shapes.control)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = theme.type.body.copy(hyphens = Hyphens.Auto), color = content)
        trailing(content)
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

/**
 * Wie [CheckRow], aber mit [onOpen] hakt nur das Kästchen ab und der Rest der Zeile öffnet eine andere Seite.
 * [bar] glüht darunter auf, von 0 bis 1.
 */
@Composable
fun CheckLinkRow(label: String, hint: String?, bar: ClosedFloatingPointRange<Float>?, isChecked: Boolean, onChange: (Boolean) -> Unit, onOpen: (() -> Unit)?) {
    val theme = AppTheme.current
    val tick = rememberTick()
    val toggle = Modifier.toggleable(isChecked, role = Role.Checkbox) { tick(); onChange(it) }
    Row(
        modifier = Modifier.fillMaxWidth().then(if (onOpen == null) toggle else Modifier.clickable(role = Role.Button, onClick = onOpen)).heightIn(min = 60.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(48.dp).then(if (onOpen == null) Modifier else toggle.semantics { contentDescription = label }),
            contentAlignment = Alignment.CenterStart,
        ) {
            Marker(isChecked, theme.shapes.marker)
        }
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(label, style = theme.type.body, color = theme.colors.onBackground)
            AnimatedContent(hint, transitionSpec = { crossfade() }) { if (it != null) SmallText(it) }
            var lastBar by remember { mutableStateOf(bar) }
            if (bar != null) lastBar = bar
            AnimatedVisibility(bar != null, enter = expandVertically(Motion.quick()) + fadeIn(Motion.quick()), exit = shrinkVertically(Motion.quick()) + fadeOut(Motion.quick())) {
                lastBar?.let { HeatBar(it, Modifier.padding(top = 8.dp, end = 12.dp, bottom = 4.dp).height(8.dp)) }
            }
        }
        AnimatedVisibility(onOpen != null, enter = fadeIn(Motion.quick()), exit = fadeOut(Motion.quick())) {
            Icon(painterResource(R.drawable.ic_forward), contentDescription = null, tint = theme.colors.onBackground)
        }
    }
    HorizontalDivider(color = theme.colors.line)
}

/** Balken, der beim Erscheinen vom Anfang bis zum Ende seiner Spanne aufglüht. */
@Composable
fun HeatBar(range: ClosedFloatingPointRange<Float>, modifier: Modifier) {
    var isOn by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { isOn = true }
    val end by animateFloatAsState(if (isOn) range.endInclusive else range.start, tween(700, easing = Motion.EaseOut))
    val start by animateFloatAsState(range.start, tween(700, easing = Motion.EaseOut))
    AppTheme.current.Progress(start, end, modifier)
}

@Composable
fun Marker(isOn: Boolean, shape: Shape) {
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

/** Welche Angaben fehlen oder nicht stimmen. Gezeigt wird das erst nach dem ersten Versuch weiterzugehen. */
class Answers<T>(private val invalid: List<T>, private val attempts: Int, private val onFailedAttempt: () -> Unit) {
    fun ifComplete(action: () -> Unit) = if (invalid.isEmpty()) action() else onFailedAttempt()

    fun isWrong(answer: T) = attempts > 0 && answer in invalid

    /** Nur der erste Fehler scrollt ins Bild, und zwar bei jedem Versuch neu. */
    fun scrollKey(answer: T) = attempts.takeIf { answer == invalid.firstOrNull() }
}

/** [invalid] in der Reihenfolge, in der die Angaben auf der Seite stehen. */
@Composable
fun <T> rememberAnswers(invalid: List<T>): Answers<T> {
    var attempts by rememberSaveable { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current
    return Answers(invalid, attempts) {
        haptics.performHapticFeedback(HapticFeedbackType.Reject)
        attempts++
    }
}

@Composable
fun <T> MissingChoice(answer: T, answers: Answers<T>) {
    ErrorText(stringResource(R.string.error_choose).takeIf { answers.isWrong(answer) }, answers.scrollKey(answer))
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
    var text by rememberSaveable { mutableStateOf(value) }
    InputField(
        label = label,
        text = text,
        onChange = { typed ->
            text = typed.filter { it.isDigit() || (decimal && it in ",.") }.take(6)
            onChange(text)
        },
        keyboard = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
            imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
        ),
        transformation = UnitSuffix(unit),
        error = error,
        scrollKey = scrollKey,
    )
}

/** Feld für einen kurzen Namen. */
@Composable
fun NameField(label: String, text: String, onChange: (String) -> Unit, error: String? = null, scrollKey: Any? = null, maxLength: Int = 60) {
    InputField(
        label = label,
        text = text,
        onChange = { onChange(it.take(maxLength)) },
        keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        error = error,
        scrollKey = scrollKey,
    )
}

/** Suchfeld. Sobald etwas drinsteht, erscheint rechts ein Kreuz zum Leeren. */
@Composable
fun SearchField(label: String, text: String, onChange: (String) -> Unit) {
    InputField(label, text, onChange, KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search)) {
        AnimatedVisibility(
            visible = text.isNotEmpty(),
            enter = scaleIn(Motion.quick(), initialScale = .6f) + fadeIn(Motion.quick()),
            exit = scaleOut(Motion.quick(), targetScale = .6f) + fadeOut(Motion.quick()),
        ) {
            IconAction(R.drawable.ic_clear, stringResource(R.string.clear_search), { onChange("") }, isFramed = false)
        }
    }
}

/** Zeigt nur Punkte, und die Tastatur merkt sich nichts davon. */
@Composable
fun SecretField(label: String, text: String, onChange: (String) -> Unit, error: String? = null, scrollKey: Any? = null) = InputField(
    label = label,
    text = text,
    onChange = onChange,
    keyboard = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
    transformation = PasswordVisualTransformation(),
    error = error,
    scrollKey = scrollKey,
)

@Composable
private fun InputField(
    label: String,
    text: String,
    onChange: (String) -> Unit,
    keyboard: KeyboardOptions,
    transformation: VisualTransformation = VisualTransformation.None,
    error: String? = null,
    scrollKey: Any? = null,
    trailing: @Composable () -> Unit = {},
) {
    val theme = AppTheme.current
    val focus = LocalFocusManager.current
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
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().semantics {
            contentDescription = label
            if (error != null) error(error)
        },
        textStyle = theme.type.body.copy(color = theme.colors.onBackground),
        singleLine = true,
        keyboardOptions = keyboard,
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        visualTransformation = transformation,
        interactionSource = interactions,
        cursorBrush = SolidColor(theme.colors.accent),
        decorationBox = { field ->
            Row(
                modifier = Modifier
                    .shakeOn(scrollKey.takeIf { error != null })
                    .background(theme.colors.background, theme.shapes.control)
                    .border(lineWidth, lineColor, theme.shapes.control)
                    .heightIn(min = 52.dp)
                    .padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f).padding(end = 16.dp)) { field() }
                trailing()
            }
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

/** Ein großer Wert zwischen Minus und Plus. Ein Tipp auf die Zahl öffnet die Tastatur. */
@Composable
fun Amount(label: String, unit: String, text: String, isDecimal: Boolean, onType: (String) -> Unit, onLess: () -> Unit, onMore: () -> Unit) {
    val theme = AppTheme.current
    val focus = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val interactions = remember { MutableInteractionSource() }
    val isTyping by interactions.collectIsFocusedAsState()
    var field by remember { mutableStateOf(TextFieldValue(text)) }
    // Nur beim Tippen gilt das Feld, sonst der Wert von außen.
    if (!isTyping && field.text != text) field = TextFieldValue(text)
    LaunchedEffect(isTyping) { if (isTyping) field = field.copy(selection = TextRange(0, field.text.length)) }
    fun step(change: () -> Unit) {
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        focus.clearFocus()
        change()
    }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        StepButton("−", stringResource(R.string.less, label), StepSize) { step(onLess) }
        Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            BasicTextField(
                value = field,
                onValueChange = { typed ->
                    val allowed = typed.text.filter { it.isDigit() || (isDecimal && it in ",.") }.take(if (isDecimal) 6 else 3)
                    field = typed.copy(text = allowed)
                    onType(allowed)
                },
                modifier = Modifier.width(IntrinsicSize.Min).alignByBaseline().semantics { contentDescription = label },
                textStyle = theme.type.title.copy(fontSize = 44.sp, lineHeight = 1.1.em, color = theme.colors.onBackground, fontFeatureSettings = "tnum"),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions { focus.clearFocus() },
                interactionSource = interactions,
                cursorBrush = SolidColor(theme.colors.accent),
            )
            Text(unit, Modifier.alignByBaseline(), theme.colors.onBackground, style = theme.type.section)
        }
        StepButton("+", stringResource(R.string.more, label), StepSize) { step(onMore) }
    }
}

private val StepSize = DpSize(80.dp, 64.dp)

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
fun StepButton(sign: String, label: String, size: DpSize = DpSize(48.dp, 48.dp), onClick: () -> Unit) {
    val theme = AppTheme.current
    Box(
        modifier = Modifier
            .size(size)
            .clickable(role = Role.Button, onClick = onClick)
            .buttonFrame()
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(sign, style = if (size.width > 48.dp) theme.type.large else theme.type.section, color = theme.colors.onBackground, modifier = Modifier.clearAndSetSemantics { })
    }
}
