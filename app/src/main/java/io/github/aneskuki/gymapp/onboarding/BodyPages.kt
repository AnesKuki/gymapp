package io.github.aneskuki.gymapp.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.ui.AnyOf
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.Seismograph
import io.github.aneskuki.gymapp.ui.SmallButton
import io.github.aneskuki.gymapp.ui.ThermalBody
import io.github.aneskuki.gymapp.ui.WorldPage
import io.github.aneskuki.gymapp.ui.isSeen
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.onDark

/** Ein Körper in der Wärmekamera, kalt und blau. Was man warm reibt, ist einem wichtig. */
@Composable
fun PrioritiesPage(profile: Profile, onChange: (Profile) -> Unit, frame: StepFrame) {
    val colors = AppTheme.current.colors
    var isFront by rememberSaveable { mutableStateOf(true) }
    val selected = profile.focusAreas
    WorldPage(frame.title, frame.onBack, frame.buttons, frame.position, stringResource(R.string.hint_rub), colors.onDark(colors.cold.first()), isDark = true) {
        Row(Modifier.fillMaxSize().padding(start = 8.dp, top = 16.dp, end = PageMargin, bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight(), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                ThermalBody(
                    selected = selected,
                    isFront = isFront,
                    onToggle = { onChange(profile.copy(focusAreas = if (it in selected) selected - it else selected + it)) },
                    onTurn = { isFront = !isFront },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                SmallButton(stringResource(R.string.turn_around), { isFront = !isFront })
            }
            AnyOf(
                options = FocusArea.entries,
                selected = selected,
                label = { stringResource(it.label) },
                onChange = { new ->
                    // Was man von hier aus nicht sieht, dreht den Körper um.
                    (new - selected).firstOrNull()?.let { if (!it.isSeen(isFront)) isFront = !isFront }
                    onChange(profile.copy(focusAreas = new))
                },
                isColumn = true,
            )
        }
    }
}

/** So viel der Breite gehört dem Körper, daneben stehen die Namen. */
private const val BODY_SHARE = .55f

/** Ein Seismograf, der ausschlägt, wo es zwickt. */
@Composable
fun ComplaintsPage(profile: Profile, onChange: (Profile) -> Unit, frame: StepFrame) {
    val selected = profile.complaints
    WorldPage(frame.title, frame.onBack, frame.buttons, frame.position, stringResource(R.string.complaints_hint)) {
        Box(Modifier.fillMaxSize().padding(top = 16.dp, bottom = 8.dp), Alignment.CenterEnd) {
            Seismograph(selected, BODY_SHARE, { onChange(profile.copy(complaints = if (it in selected) selected - it else selected + it)) }, Modifier.matchParentSize())
            Box(Modifier.fillMaxWidth(1 - BODY_SHARE).padding(start = 12.dp, end = 16.dp)) {
                AnyOf(
                    options = Complaint.entries,
                    selected = selected,
                    label = { stringResource(it.label) },
                    onChange = { onChange(profile.copy(complaints = it)) },
                    none = stringResource(R.string.complaints_none),
                    isColumn = true,
                )
            }
        }
    }
}
