package io.github.aneskuki.gymapp.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import io.github.aneskuki.gymapp.ui.HeatIndication

/**
 * Alles, was sich zwischen den Themes unterscheidet. Seiten greifen nur hierauf zu und enthalten
 * keine eigenen Farben oder Schriften. Ein neues Theme ist ein weiteres `object`, siehe [Waermebild].
 */
@Stable
interface AppTheme {
    val colors: AppColors
    val type: AppType
    val shapes: AppShapes

    /** Hintergrund einer normalen Seite. */
    val pageBackground: Modifier

    /** Das große Bild der Startseite samt Titel. Der Titel muss als Überschrift lesbar sein. */
    @Composable
    fun Motif(title: String, modifier: Modifier)

    /** Fortschrittsbalken, [fraction] von 0 bis 1. */
    @Composable
    fun Progress(fraction: Float, modifier: Modifier)

    /** Restzeit der Satzpause. */
    @Composable
    fun RestTimer(remainingSeconds: Int, modifier: Modifier)

    companion object {
        val current: AppTheme
            @Composable @ReadOnlyComposable
            get() = LocalAppTheme.current
    }
}

@Immutable
data class AppColors(
    val background: Color,
    val onBackground: Color,
    val panel: Color,
    val onPanel: Color,
    val accent: Color,
    val line: Color,
    val error: Color,
)

@Immutable
data class AppType(
    val title: TextStyle,
    val section: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
)

@Immutable
data class AppShapes(
    val control: Shape,
    val marker: Shape,
    val radio: Shape,
)

private val LocalAppTheme = staticCompositionLocalOf<AppTheme> { error("ProvideAppTheme fehlt") }

@Composable
fun ProvideAppTheme(theme: AppTheme, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppTheme provides theme) {
        MaterialTheme(
            colorScheme = lightColorScheme(
                primary = theme.colors.accent,
                background = theme.colors.background,
                onBackground = theme.colors.onBackground,
                surface = theme.colors.background,
                onSurface = theme.colors.onBackground,
            ),
            content = { CompositionLocalProvider(LocalIndication provides HeatIndication(theme.colors.accent), content) },
        )
    }
}
