package io.github.aneskuki.gymapp.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import io.github.aneskuki.gymapp.ui.theme.AppColors
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.ProvideColors

/**
 * Eine Seite des Onboardings, die ganz eigen aussieht. Nur Zurück, Titel und Knöpfe sitzen immer gleich.
 * [big] bekommt die Höhe, die [above] und [below] frei lassen, mindestens aber [smallest] oder ohne Angabe das, was sein Inhalt braucht.
 * Ist [below] höher als [peek], schaut davon erst einmal nur so viel hervor.
 * Reicht der Bildschirm dafür nicht, scrollt die Seite.
 */
@Composable
fun WorldPage(
    title: String,
    onBack: (() -> Unit)?,
    buttons: @Composable ColumnScope.() -> Unit,
    position: String = "",
    hint: String? = null,
    colors: AppColors = AppTheme.current.colors,
    isDark: Boolean = false,
    ground: DrawScope.() -> Unit = { drawRect(colors.background) },
    smallest: Dp? = null,
    peek: Dp = Dp.Infinity,
    above: @Composable ColumnScope.() -> Unit = {},
    below: @Composable ColumnScope.() -> Unit = {},
    big: @Composable BoxScope.() -> Unit,
) = ProvideColors(colors) {
    val theme = AppTheme.current
    val scroll = rememberScrollState()
    var titleHeight by remember { mutableIntStateOf(0) }
    StatusBarIcons(isLight = isDark)
    Column(Modifier.fillMaxSize().drawBehind(ground).imePadding()) {
        TopBar(title, onBack, { (titleHeight - scroll.value).toFloat() }) { Text(position, color = colors.onBackground, style = theme.type.label) }
        val top: @Composable () -> Unit = {
            Column(Modifier.padding(horizontal = PageMargin)) {
                Text(title, Modifier.onSizeChanged { titleHeight = it.height }.semantics { heading() }, colors.onBackground, style = theme.type.title)
                if (hint != null) SmallText(hint, Modifier.padding(top = 8.dp))
                above()
            }
        }
        val rest: @Composable () -> Unit = { Column(Modifier.padding(horizontal = PageMargin).fillMaxWidth(), content = below) }
        Layout(listOf(top, { Box(content = big) }, rest), Modifier.weight(1f).fillMaxWidth().bouncyScroll(scroll, rememberBounce())) { (tops, bigs, rests), constraints ->
            // Beim Scrollen ist die Höhe des Bildschirms die kleinste erlaubte.
            val room = constraints.minHeight
            val loose = Constraints.fixedWidth(constraints.maxWidth)
            val first = tops.single().measure(loose)
            val last = rests.single().measure(loose)
            val least = smallest?.roundToPx() ?: bigs.single().minIntrinsicHeight(constraints.maxWidth)
            val visible = if (peek == Dp.Infinity) last.height else minOf(last.height, peek.roundToPx())
            val middle = bigs.single().measure(Constraints.fixed(constraints.maxWidth, maxOf(least, room - first.height - visible)))
            layout(constraints.maxWidth, first.height + middle.height + last.height) {
                first.place(0, 0)
                middle.place(0, first.height)
                last.place(0, first.height + middle.height)
            }
        }
        WorldButtons(isDark, buttons)
    }
}

/** Die Knöpfe unten. Auf einer dunklen Seite braucht die Systemleiste keinen eigenen Streifen. */
@Composable
fun WorldButtons(isDark: Boolean, buttons: @Composable ColumnScope.() -> Unit) {
    if (!isDark) return BottomBar(buttons)
    Column(Modifier.padding(horizontal = PageMargin, vertical = 8.dp), content = buttons)
    Spacer(Modifier.navigationBarsPadding())
}

/** Helle Symbole in der Statusleiste, solange eine dunkle Seite offen ist. Überall sonst sind sie dunkel. */
@Composable
fun StatusBarIcons(isLight: Boolean) {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window, isLight) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.isAppearanceLightStatusBars = !isLight
        onDispose { bars.isAppearanceLightStatusBars = true }
    }
}
