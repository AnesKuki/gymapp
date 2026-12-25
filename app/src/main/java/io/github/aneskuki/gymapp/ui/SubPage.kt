package io.github.aneskuki.gymapp.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Scene

/** Seite mit Bild, Zurück-Pfeil und Titel, zum Beispiel die Einstellungen. Unter ihr stehen die Tabs. */
@Composable
fun SubPage(title: String, onBack: () -> Unit, scene: Scene, content: @Composable ColumnScope.() -> Unit) = CoverPage(title, onBack, scene, content = content)

/** Ein Symbol zum Antippen. */
@Composable
fun IconAction(@DrawableRes icon: Int, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.size(48.dp).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), description, tint = AppTheme.current.colors.onBackground)
    }
}

@Composable
fun Note(text: String) {
    Text(text, style = AppTheme.current.type.body, color = LocalContentColor.current, modifier = Modifier.padding(top = 16.dp))
}

@Composable
fun Action(label: String, onClick: () -> Unit) {
    val theme = AppTheme.current
    Row(
        modifier = Modifier
            .padding(top = 16.dp)
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .background(theme.colors.panel, theme.shapes.control)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = theme.type.section, color = theme.colors.onPanel, modifier = Modifier.weight(1f))
        Icon(painterResource(R.drawable.ic_forward), contentDescription = null, tint = theme.colors.accent)
    }
}

/** Dunkle Tafel über die ganze Breite. Alles darin wird hell. */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = AppTheme.current.colors
    CompositionLocalProvider(LocalContentColor provides colors.onPanel) {
        Column(modifier.fullWidth().background(colors.panel).padding(horizontal = PageMargin), content = content)
    }
}

val PageMargin = 24.dp

/** Reicht über den Seitenrand hinaus bis an die Kanten. */
fun Modifier.fullWidth() = layout { measurable, constraints ->
    val margin = PageMargin.roundToPx()
    val placeable = measurable.measure(constraints.offset(horizontal = 2 * margin).copy(minWidth = constraints.maxWidth + 2 * margin))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-margin, 0) }
}

@Composable
private fun Line() = HorizontalDivider(color = LocalContentColor.current.copy(alpha = .15f))

/** Überschrift über einer Gruppe von Zeilen. */
@Composable
fun GroupTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(top = 32.dp, bottom = 8.dp).semantics { heading() }, LocalContentColor.current, style = AppTheme.current.type.large)
}

/** Steht die Marke um so viel weiter links, liegt sie mittig auf einer Messlinie. */
val MarkerHalf = 4.dp

/** Kleine Beschriftung mit der Marke des Themes davor. Mit [isOneLine] wird sie lieber kleiner, als umzubrechen. */
@Composable
fun MarkedLabel(text: String, modifier: Modifier = Modifier, marker: Color = AppTheme.current.colors.accent, isOneLine: Boolean = false) {
    val theme = AppTheme.current
    Row(modifier, Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
        Box(Modifier.size(MarkerHalf * 2).background(marker, theme.shapes.marker))
        BasicText(
            text = text,
            style = theme.type.label.copy(color = LocalContentColor.current),
            maxLines = if (isOneLine) 1 else Int.MAX_VALUE,
            autoSize = if (isOneLine) TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = theme.type.label.fontSize) else null,
        )
    }
}

/** Ein Wert, groß unter seiner Beschriftung. */
@Composable
fun Value(label: String, value: String, modifier: Modifier = Modifier, isOneLine: Boolean = false) {
    Column(modifier) {
        MarkedLabel(label, isOneLine = isOneLine)
        Text(value, style = AppTheme.current.type.large, color = LocalContentColor.current, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Zeile, die eine andere Seite öffnet, auf Wunsch mit dem jetzigen Wert oder der Anzahl dahinter. Die Anzahl zählt hoch, vorgelesen wird sofort der Endwert. */
@Composable
fun LinkRow(label: String, onClick: () -> Unit, value: String? = null, count: Int? = null, style: TextStyle = AppTheme.current.type.large) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (value == null) {
            Text(label, style = style, color = LocalContentColor.current, modifier = Modifier.weight(1f))
        } else {
            Value(label, value, Modifier.weight(1f))
        }
        if (count != null) {
            val total = numberText(count)
            Text(
                text = numberText(countUp(count)),
                modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(total) },
                color = LocalContentColor.current,
                style = style.copy(fontFeatureSettings = "tnum"),
            )
        }
        Icon(painterResource(R.drawable.ic_forward), contentDescription = null, tint = AppTheme.current.colors.accent)
    }
    Line()
}

/** Öffnet eine Seite und zeigt groß die Zahl dahinter. Sie zählt hoch, vorgelesen wird sofort der Endwert. */
@Composable
fun RowScope.Door(label: String, number: Int?, format: @Composable (Int) -> String, onClick: () -> Unit) {
    val theme = AppTheme.current
    val shown = countUp(number ?: 0)
    Column(
        Modifier.weight(1f).clickable(role = Role.Button, onClick = onClick).padding(vertical = 16.dp),
    ) {
        val spoken = number?.let { format(it) }.orEmpty()
        Row(Modifier.heightIn(min = 68.dp).padding(end = 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            BasicText(
                text = if (number == null) "" else format(shown),
                style = theme.type.title.copy(color = LocalContentColor.current, fontFeatureSettings = "tnum"),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 54.sp),
                modifier = Modifier.weight(1f).clearAndSetSemantics { text = AnnotatedString(spoken) },
            )
            Icon(painterResource(R.drawable.ic_forward), contentDescription = null, tint = theme.colors.accent)
        }
        Text(label, Modifier.padding(end = 8.dp), LocalContentColor.current, style = theme.type.section)
    }
}
