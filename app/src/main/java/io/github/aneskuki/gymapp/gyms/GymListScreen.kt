package io.github.aneskuki.gymapp.gyms

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.Gym
import io.github.aneskuki.gymapp.data.GymWithDevices
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.LinkRow
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.riseIn

/** [gyms] ist `null`, solange die Datenbank noch lädt. */
@Composable
fun GymListScreen(gyms: List<GymWithDevices>?, onBack: () -> Unit, onOpen: (Gym) -> Unit, onCreate: () -> Unit) {
    FormPage(
        title = stringResource(R.string.gyms),
        onBack = onBack,
        buttons = { MainButton(stringResource(R.string.gym_add), onCreate) },
    ) {
        gyms?.forEachIndexed { order, (gym, devices) ->
            val count = devices.count { it.isThere }
            Column(Modifier.riseIn(order).padding(top = 8.dp)) {
                LinkRow(
                    label = gym.name,
                    onClick = { onOpen(gym) },
                    value = stringResource(R.string.gym_default_short).takeIf { gym.isDefault },
                    hint = pluralStringResource(R.plurals.devices, count, count),
                )
            }
        }
        if (gyms != null) Note(stringResource(if (gyms.isEmpty()) R.string.gyms_empty else R.string.gyms_note))
    }
}
