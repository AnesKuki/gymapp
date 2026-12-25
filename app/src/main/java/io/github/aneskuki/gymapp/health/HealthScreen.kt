package io.github.aneskuki.gymapp.health

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.ui.Action
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.SkeletonLine
import io.github.aneskuki.gymapp.ui.SubPage
import io.github.aneskuki.gymapp.ui.crossfade
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import kotlinx.coroutines.CancellationException
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

sealed interface HealthState {
    data object Unavailable : HealthState
    data object Loading : HealthState
    data class Failed(val reason: String) : HealthState
    data class Loaded(val overview: HealthOverview) : HealthState
}

@Composable
fun HealthScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) {
        HealthContent(HealthState.Unavailable, onBack, onRequestAccess = {}, onReload = {})
        return
    }

    val reader = remember { HealthConnectReader(HealthConnectClient.getOrCreate(context)) }
    var state by remember { mutableStateOf<HealthState>(HealthState.Loading) }
    var reload by remember { mutableIntStateOf(0) }
    val permissionDialog = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { reload++ }

    LaunchedEffect(reload) {
        state = HealthState.Loading
        state = try {
            HealthState.Loaded(reader.read())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            HealthState.Failed(e.javaClass.simpleName)
        }
    }
    HealthContent(state, onBack, onRequestAccess = { permissionDialog.launch(reader.permissions()) }, onReload = { reload++ })
}

@Composable
fun HealthContent(state: HealthState, onBack: () -> Unit, onRequestAccess: () -> Unit, onReload: () -> Unit) {
    SubPage(stringResource(R.string.health), onBack) {
        AnimatedContent(state, transitionSpec = { crossfade() }, contentKey = { it::class }) { shown ->
            Column {
                when (shown) {
                    HealthState.Unavailable -> Note(stringResource(R.string.health_unavailable))
                    HealthState.Loading -> LoadingOverview()
                    is HealthState.Failed -> {
                        Note(stringResource(R.string.health_failed, shown.reason))
                        Action(stringResource(R.string.health_reload), onReload)
                    }
                    is HealthState.Loaded -> Overview(shown.overview, onRequestAccess, onReload)
                }
            }
        }
    }
}

/** Steht genau dort, wo gleich die Werte erscheinen. */
@Composable
private fun LoadingOverview() {
    val loading = stringResource(R.string.health_loading)
    Note(stringResource(R.string.health_intro))
    Column(Modifier.semantics { contentDescription = loading }) {
        listOf(R.string.health_steps, R.string.health_sleep, R.string.health_weight).forEach { title ->
            ReadingTitle(stringResource(title))
            repeat(2) {
                SkeletonLine(width = 170.dp, height = 12.dp, Modifier.padding(start = 8.dp, top = 16.dp))
                SkeletonLine(width = 120.dp, height = 17.dp, Modifier.padding(start = 8.dp, top = 7.dp))
            }
        }
    }
}

@Composable
private fun Overview(overview: HealthOverview, onRequestAccess: () -> Unit, onReload: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val whole = NumberFormat.getIntegerInstance(locale)
    val oneDecimal = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 }
    val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)

    Note(stringResource(R.string.health_intro))
    ReadingSection(stringResource(R.string.health_steps), overview.steps, locale, { it.date }) {
        stringResource(R.string.health_steps_value, whole.format(it.count))
    }
    ReadingSection(stringResource(R.string.health_sleep), overview.sleep, locale, { it.date }) {
        val minutes = it.duration.toMinutes()
        stringResource(R.string.health_sleep_value, minutes / 60, minutes % 60, time.format(it.start), time.format(it.end))
    }
    ReadingSection(stringResource(R.string.health_weight), overview.weight, locale, { it.date }) {
        stringResource(R.string.health_weight_value, oneDecimal.format(it.kilograms))
    }

    val accessMissing = !overview.historyAllowed ||
        listOf(overview.steps, overview.sleep, overview.weight).any { it == Reading.NotAllowed }
    if (accessMissing) {
        Note(stringResource(R.string.health_access_hint))
        Action(stringResource(R.string.health_allow), onRequestAccess)
    }
    Action(stringResource(R.string.health_reload), onReload)
}

@Composable
private fun <T> ReadingSection(
    title: String,
    reading: Reading<T>,
    locale: Locale,
    date: (T) -> LocalDate,
    value: @Composable (T) -> String,
) {
    val day = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    ReadingTitle(title)
    when (reading) {
        Reading.NotAllowed -> Note(stringResource(R.string.health_not_allowed))
        Reading.Empty -> Note(stringResource(R.string.health_empty))
        is Reading.Found -> {
            Entry(stringResource(R.string.health_newest, day.format(date(reading.newest))), value(reading.newest))
            Entry(stringResource(R.string.health_oldest, day.format(date(reading.oldest))), value(reading.oldest))
        }
    }
}

@Composable
private fun ReadingTitle(title: String) {
    val theme = AppTheme.current
    Text(
        text = title,
        style = theme.type.section,
        color = theme.colors.onBackground,
        modifier = Modifier.padding(start = 8.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
    )
    HorizontalDivider(color = theme.colors.line)
}

@Composable
private fun Entry(caption: String, value: String) {
    val theme = AppTheme.current
    Text(caption, style = theme.type.label, color = theme.colors.onBackground, modifier = Modifier.padding(start = 8.dp, top = 12.dp))
    Text(value, style = theme.type.body, color = theme.colors.onBackground, modifier = Modifier.padding(horizontal = 8.dp))
}
