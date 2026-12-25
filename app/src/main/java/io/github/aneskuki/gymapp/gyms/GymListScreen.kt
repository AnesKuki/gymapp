package io.github.aneskuki.gymapp.gyms

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.Gym
import io.github.aneskuki.gymapp.data.GymWithDevices
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo

/** [gyms] ist `null`, solange die Datenbank noch lädt. */
@Composable
fun GymListScreen(gyms: List<GymWithDevices>?, onBack: () -> Unit, onOpen: (Gym) -> Unit, onCreate: () -> Unit) {
    FormPage(
        title = stringResource(R.string.gyms),
        onBack = onBack,
        scene = Photo.GYMS,
        buttons = { MainButton(stringResource(R.string.gym_add), onCreate) },
    ) {
        gyms?.forEachIndexed { order, (gym, devices) ->
            GymCard(gym, devices.count { it.isThere }, Modifier.riseIn(order).padding(top = 16.dp)) { onOpen(gym) }
        }
        if (gyms != null) Note(stringResource(if (gyms.isEmpty()) R.string.gyms_empty else R.string.gyms_note))
    }
}

/** Das Standard-Studio glüht, die anderen sind dunkel. */
@Composable
private fun GymCard(gym: Gym, count: Int, modifier: Modifier, onClick: () -> Unit) {
    val theme = AppTheme.current
    val ground = if (gym.isDefault) Brush.linearGradient(theme.colors.heat.drop(1)) else SolidColor(theme.colors.panel)
    CompositionLocalProvider(LocalContentColor provides if (gym.isDefault) theme.colors.onBackground else theme.colors.onPanel) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .background(ground, theme.shapes.control)
                .heightIn(min = 132.dp)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f)) {
                Text(gym.name, style = theme.type.large)
                SmallText(pluralStringResource(R.plurals.devices, count, count))
                if (gym.isDefault) SmallText(stringResource(R.string.gym_default_short))
            }
            // Die Zahl steht schon links als Text.
            Text(numberText(count), Modifier.clearAndSetSemantics { }, style = theme.type.title.copy(fontSize = theme.type.title.fontSize * 1.6f, lineHeight = .9.em))
        }
    }
}
