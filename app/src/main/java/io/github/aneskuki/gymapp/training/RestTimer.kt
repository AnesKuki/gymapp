package io.github.aneskuki.gymapp.training

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.training.Training
import io.github.aneskuki.gymapp.ui.IconAction
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SmallButton
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay

/** Um so viele Sekunden verlängert ein Tipp die Pause. Steht auch in `rest_longer` und `rest_longer_spoken`. */
const val REST_STEP = 15

/** Die Sekunden, die von der Pause übrig sind. Sie zählen von allein herunter, 0 heißt: keine Pause. */
@Composable
fun restLeft(training: Training): Int {
    val left by produceState(training.restLeft(Instant.now()), training.restEndsAt) {
        val endsAt = training.restEndsAt
        value = training.restLeft(Instant.now())
        while (endsAt != null && value > 0) {
            // Genau bis zur nächsten vollen Sekunde.
            delay((Duration.between(Instant.now(), endsAt).toMillis() - 1).mod(1000L) + 1)
            value = training.restLeft(Instant.now())
        }
    }
    return left
}

/**
 * Die Pause über dem Namen der Übung. Groß genug, um sie vom Boden oder von der Bank aus zu lesen. Der glühende Balken
 * kühlt mit der Zeit ab. Oben bleibt Platz für die Knöpfe der Seite. In einem flachen [height] steht alles nebeneinander.
 */
@Composable
fun RestPanel(left: Int, total: Int, height: Dp, onLonger: () -> Unit, onSkip: () -> Unit) {
    val theme = AppTheme.current
    val heat by animateFloatAsState(if (total == 0) 0f else (left.toFloat() / total).coerceIn(0f, 1f), tween(1000, easing = LinearEasing))
    val longer = stringResource(R.string.rest_longer)
    val longerSpoken = stringResource(R.string.rest_longer_spoken)
    if (height < 200.dp) {
        Row(Modifier.fillMaxWidth().padding(start = PageMargin + 56.dp, end = PageMargin).height(48.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            theme.RestTimer(left, Modifier.weight(1f))
            SmallButton(longer, onLonger, Modifier.semantics { contentDescription = longerSpoken })
            IconAction(R.drawable.ic_clear, stringResource(R.string.rest_skip), onSkip)
        }
        return
    }
    Column(Modifier.fillMaxSize().padding(horizontal = PageMargin), Arrangement.spacedBy(8.dp)) {
        // Unter den Knöpfen der Seite, oder zwischen ihnen, wenn die Uhr dort größer wird.
        val room = if (height < 300.dp) Modifier.padding(start = 56.dp, end = 104.dp) else Modifier.padding(top = 56.dp)
        theme.RestTimer(left, Modifier.weight(1f).fillMaxWidth().then(room))
        theme.Progress(0f, heat, Modifier.fillMaxWidth().height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallButton(longer, onLonger, Modifier.weight(1f).semantics { contentDescription = longerSpoken })
            SmallButton(stringResource(R.string.rest_skip), onSkip, Modifier.weight(1f))
        }
    }
}

/** Fragt in der ersten Pause nach Mitteilungen. `true`, solange sie aus sind und die Pause sich deshalb nur in der offenen App zeigt. */
@Composable
fun isRestMuted(training: Training): Boolean {
    val activity = LocalActivity.current
    var isMuted by rememberMuted()
    val dialog = rememberLauncherForActivityResult(RequestPermission()) { isMuted = !it }
    LaunchedEffect(training.restEndsAt) {
        val isResting = training.restLeft(Instant.now()) > 0
        // Wer schon einmal abgelehnt hat, wird nicht noch einmal gefragt und kann über den Hinweis in die Einstellungen.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && isMuted && isResting &&
            activity?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == false
        ) {
            dialog.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    return isMuted
}

/** Ob Mitteilungen aus sind, nach jedem Zurückkommen neu geprüft. */
@Composable
fun rememberMuted(): MutableState<Boolean> {
    val context = LocalContext.current
    val isMuted = remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        isMuted.value = !NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose { }
    }
    return isMuted
}

/** Sagt mit [text], was stumm bleibt, und führt zu den Mitteilungen in den Einstellungen des Handys. */
@Composable
fun MutedNote(text: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    SecondButton(
        label = text,
        onClick = { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) },
        modifier = modifier,
    )
}
