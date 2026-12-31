package io.github.aneskuki.gymapp.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.health.HealthConnectReader
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.StepButton
import io.github.aneskuki.gymapp.ui.WorldPage
import io.github.aneskuki.gymapp.ui.dragSteps
import io.github.aneskuki.gymapp.ui.fullWidth
import io.github.aneskuki.gymapp.ui.posterSize
import io.github.aneskuki.gymapp.ui.rememberTick
import io.github.aneskuki.gymapp.ui.theme.AppColors
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import io.github.aneskuki.gymapp.ui.theme.ProvideColors
import io.github.aneskuki.gymapp.ui.theme.onDark

/** Macht den hellen Grund des Bilds durchsichtig. Übrig bleibt der rote Wecker, durch den der Himmel scheint. */
private val Glass = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        this[3, 2] = -2.6f
        this[3, 3] = 0f
        this[3, 4] = 1.9f * 255
    },
)

/** In diesen Schritten ändert sich das Schlafziel. */
private const val STEP_MINUTES = 30

/** Ab so vielen Minuten ist der Himmel dunkel genug für helle Schrift. */
private const val NIGHT_FROM = 8 * 60

/**
 * Sonnenuntergang: Je länger man schlafen will, desto tiefer steht die Sonne hinter dem Wecker. Mit [onConnected]
 * folgt darunter Samsung Health, und die Knöpfe fragen danach.
 */
@Composable
fun SleepPage(profile: Profile, onChange: (Profile) -> Unit, frame: StepFrame, onConnected: (() -> Unit)? = null) {
    val base = AppTheme.current.colors
    val minutes = profile.sleepGoalMinutes
    val range = Profile.SLEEP_MINUTES
    val isDark = minutes >= NIGHT_FROM
    val night by animateFloatAsState((minutes - range.first).toFloat() / (range.last - range.first), tween(400, easing = Motion.EaseOut))
    WorldPage(
        title = frame.title,
        onBack = frame.onBack,
        buttons = if (onConnected == null) frame.buttons else ({ ConnectButtons(onConnected) }),
        position = frame.position,
        hint = stringResource(R.string.hint_sleep),
        colors = if (isDark) base.onDark() else base,
        isDark = isDark,
        ground = {
            val sky = sky(night, base)
            drawRect(sky.edge)
            val center = Offset(size.width / 2, size.height * (.42f + .1f * night))
            drawRect(Brush.radialGradient(0f to sky.sun, .3f to sky.sun, .62f to sky.halo, 1f to sky.edge, center = center, radius = size.width * .8f))
        },
        smallest = 330.dp,
        peek = 72.dp,
        below = { if (onConnected != null) ProvideColors(base) { SamsungHealthInfo() } },
    ) {
        val tick = rememberTick()
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Unter dem Wecker bleibt Platz für die Stunden.
            val room = maxHeight - 72.dp
            val clock = minOf(maxWidth * .82f, room * .85f)
            val way = room - clock
            AppTheme.current.Cutout(
                Photo.SLEEP,
                Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, (way * night).roundToPx()) }
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .size(clock)
                    .dragSteps(Orientation.Vertical, 16.dp, minutes / STEP_MINUTES, range.first / STEP_MINUTES..range.last / STEP_MINUTES, isMoreDown = true) {
                        onChange(profile.copy(sleepGoalMinutes = it * STEP_MINUTES))
                    }
                    .drawWithContent {
                        drawContent()
                        drawRect(Brush.radialGradient(.72f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                    },
                Glass,
            )
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = PageMargin).padding(bottom = 12.dp), Arrangement.spacedBy(8.dp), Alignment.Bottom) {
                val theme = AppTheme.current
                val text = hoursText(minutes)
                BoxWithConstraints(Modifier.weight(1f)) {
                    Text(
                        text = text,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = theme.colors.onBackground,
                        style = theme.type.title.copy(fontSize = posterSize(text, constraints.maxWidth, largest = 96.dp, wrapped = 1.dp)),
                    )
                }
                val size = DpSize(56.dp, 56.dp)
                StepButton("−", stringResource(R.string.sleep_less), size) { tick(); onChange(profile.withLessSleep()) }
                StepButton("+", stringResource(R.string.sleep_more), size) { tick(); onChange(profile.withMoreSleep()) }
            }
        }
    }
}

private class Sky(val sun: Color, val halo: Color, val edge: Color)

/** Vom hellen Nachmittag über das Abendrot bis in die Nacht. */
private fun sky(night: Float, colors: AppColors): Sky {
    val (dark, ember, light) = colors.heat
    val day = Sky(colors.background, lerp(light, colors.background, .6f), lerp(light, colors.background, .3f))
    val dusk = Sky(lerp(light, colors.background, .4f), lerp(ember, light, .4f), lerp(dark, ember, .85f))
    val deep = Sky(ember, lerp(colors.night, dark, .6f), colors.night)
    // Abendrot ist, kurz bevor die Schrift hell wird. Der eine Schritt danach macht es schlagartig dunkel, der Rest langsam.
    val range = Profile.SLEEP_MINUTES
    val minutes = range.first + night * (range.last - range.first)
    val before = (NIGHT_FROM - STEP_MINUTES).toFloat()
    val steps = (minutes - before) / STEP_MINUTES
    val (from, to, share) = when {
        steps <= 0 -> Triple(day, dusk, (minutes - range.first) / (before - range.first))
        steps <= 1 -> Triple(dusk, deep, steps / 2)
        else -> Triple(dusk, deep, (.5f + (steps - 1) / 12).coerceAtMost(1f))
    }
    return Sky(lerp(from.sun, to.sun, share), lerp(from.halo, to.halo, share), lerp(from.edge, to.edge, share))
}

@Composable
private fun isHealthConnectAvailable() = HealthConnectClient.getSdkStatus(LocalContext.current) == HealthConnectClient.SDK_AVAILABLE

@Composable
private fun SamsungHealthInfo() {
    val theme = AppTheme.current
    Column(Modifier.fullWidth().background(theme.colors.background).padding(horizontal = PageMargin).padding(bottom = 24.dp)) {
        SectionTitle(stringResource(R.string.samsung_connect))
        if (!isHealthConnectAvailable()) {
            Text(stringResource(R.string.health_unavailable), style = theme.type.body, color = theme.colors.onBackground)
            return@Column
        }
        Text(stringResource(R.string.samsung_connect_text), style = theme.type.body, color = theme.colors.onBackground)
        listOf(R.string.health_steps, R.string.health_sleep, R.string.samsung_body, R.string.samsung_pulse, R.string.watch_workouts).forEach {
            Text(stringResource(it), style = theme.type.body, color = theme.colors.onBackground, modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp))
            HorizontalDivider(color = theme.colors.line)
        }
        SmallText(stringResource(R.string.samsung_connect_privacy), Modifier.padding(top = 12.dp))
    }
}

/** Egal, was im Fenster von Health Connect erlaubt wird: Danach geht es weiter, ändern lässt es sich später. */
@Composable
private fun ConnectButtons(onDone: () -> Unit) {
    if (!isHealthConnectAvailable()) {
        MainButton(stringResource(R.string.next), onDone)
        return
    }
    val context = LocalContext.current
    val reader = remember { HealthConnectReader(HealthConnectClient.getOrCreate(context)) }
    val permissionDialog = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { onDone() }
    MainButton(stringResource(R.string.connect)) { permissionDialog.launch(reader.permissions()) }
    SecondButton(stringResource(R.string.later), onDone)
}
