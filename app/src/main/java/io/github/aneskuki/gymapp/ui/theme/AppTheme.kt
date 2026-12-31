package io.github.aneskuki.gymapp.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import io.github.aneskuki.gymapp.domain.exercise.Muscle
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

    /** Das große Bild eines Tabs samt Titel. Der Titel muss als Überschrift lesbar sein. */
    @Composable
    fun Motif(photo: Photo, title: String, modifier: Modifier)

    /** Das Bild hinter dem Titel einer Unterseite. */
    @Composable
    fun Picture(photo: Photo, modifier: Modifier)

    /** Der Gegenstand auf einem Bild, mittig in der Fläche, egal wie schmal sie ist. */
    @Composable
    fun Cutout(photo: Photo, modifier: Modifier, filter: ColorFilter?)

    /** Balken von [from] bis [to], beides von 0 bis 1. */
    @Composable
    fun Progress(from: Float, to: Float, modifier: Modifier)

    /** Restzeit der Satzpause. */
    @Composable
    fun RestTimer(remainingSeconds: Int, modifier: Modifier)

    companion object {
        val current: AppTheme
            @Composable @ReadOnlyComposable
            get() = LocalAppTheme.current
    }
}

/** Was oben auf einer Seite zu sehen ist. */
sealed interface Scene

/** Ein Bild. Welches das ist, entscheidet das Theme. */
enum class Photo : Scene {
    TODAY, TRAINING, FOOD, PROGRESS, GYMS, SETTINGS, BACKUP, START, DONE, TARGETS, PICK, MEAL, PLATE,
    GOAL_MUSCLE, GOAL_LOSE, GOAL_STRENGTH, GOAL_FITNESS, GEAR_BENCH, GEAR_CABLE, GEAR_MACHINES, GEAR_PULL_UP, GEAR_TRAP_BAR, SLEEP,
}

/** Ein Körper, dessen Muskeln warm werden: [hot] trainiert die Übung, [warm] hilft mit. */
data class Body(val hot: Set<Muscle>, val warm: Set<Muscle> = emptySet()) : Scene

/** Derselbe Körper als schmale Säule zwischen kühlem Stein. [fact] steht rechts daneben. */
data class Pillar(val body: Body, val fact: String? = null) : Scene

/** Die senkrechten Messlinien rechts vom Seitenrand, als Anteil der Breite. An ihnen stehen Bilder und Beschriftungen. */
val Guides = listOf(120f, 260f, 340f).map { it / 412f }

@Immutable
data class AppColors(
    val background: Color,
    val onBackground: Color,
    val panel: Color,
    val onPanel: Color,
    val accent: Color,
    /** Für das, was gerade ruht. */
    val stone: Color,
    /** Leise Schrift auf [background]. */
    val quiet: Color,
    val line: Color,
    val error: Color,
    /** Für alles, was glüht, von dunkel nach hell. */
    val heat: List<Color>,
    /** Für alles, was kalt ist, von dunkel nach hell: der Grund, Blau und Violett. */
    val cold: List<Color>,
    /** Grund einer dunklen Seite. */
    val night: Color,
)

/** Dieselben Farben umgekehrt, für eine dunkle Seite auf [ground]. Alle Bausteine passen sich damit von allein an. */
fun AppColors.onDark(ground: Color = night) = copy(
    background = ground,
    onBackground = onPanel,
    panel = onPanel,
    onPanel = ground,
    quiet = lerp(onPanel, ground, .3f),
    line = onPanel.copy(alpha = .2f),
    error = heat.last(),
)

@Immutable
data class AppType(
    val title: TextStyle,
    val large: TextStyle,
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

private class Recolored(theme: AppTheme, override val colors: AppColors) : AppTheme by theme

/** Alles in [content] benutzt [colors] statt der Farben des Themes. */
@Composable
fun ProvideColors(colors: AppColors, content: @Composable () -> Unit) {
    val theme = AppTheme.current
    CompositionLocalProvider(LocalAppTheme provides remember(theme, colors) { Recolored(theme, colors) }, LocalContentColor provides colors.onBackground, content = content)
}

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
            content = {
                CompositionLocalProvider(
                    LocalIndication provides HeatIndication(theme.colors.accent),
                    LocalContentColor provides theme.colors.onBackground,
                    content = content,
                )
            },
        )
    }
}
