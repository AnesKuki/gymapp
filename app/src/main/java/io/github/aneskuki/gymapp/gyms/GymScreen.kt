package io.github.aneskuki.gymapp.gyms

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.Gym
import io.github.aneskuki.gymapp.data.GymDevice
import io.github.aneskuki.gymapp.data.GymWithDevices
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.ui.Action
import io.github.aneskuki.gymapp.ui.CheckLinkRow
import io.github.aneskuki.gymapp.ui.CheckRow
import io.github.aneskuki.gymapp.ui.DeleteButton
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.LinkRow
import io.github.aneskuki.gymapp.ui.ListPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.NameField
import io.github.aneskuki.gymapp.ui.countUp
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo

/** Ändert ein Studio und speichert jede Änderung sofort. Ein neues entsteht erst mit der ersten Änderung oder mit „Fertig“. */
@Composable
fun GymScreen(
    shown: GymWithDevices,
    isNew: Boolean,
    onSave: (Gym, List<GymDevice>) -> Unit,
    onOpenDevice: (GymDevice) -> Unit,
    onCreateDevice: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
) {
    val (gym, devices) = shown
    // Bleibt das Feld leer, gilt der Name, mit dem die Seite aufging.
    val nameBefore = rememberSaveable { gym.name }
    var name by rememberSaveable { mutableStateOf(gym.name) }
    fun save(isDefault: Boolean = gym.isDefault, changed: List<GymDevice> = emptyList()) =
        onSave(gym.copy(name = name.trim().ifEmpty { nameBefore }, isDefault = isDefault), changed)

    val own = devices.filter { it.kind == null }.sortedBy { it.ownName.lowercase() }
    val known = devices.associateBy { it.kind }

    // Der Balken unter einem Gerät zeigt sein Gewicht im Vergleich zum schwersten hier.
    val heaviest = devices.filter { it.isThere }.maxOfOrNull { it.weights?.maxKg ?: 0.0 } ?: 0.0

    ListPage(
        title = stringResource(R.string.gym),
        onBack = onBack,
        scene = Photo.GYMS,
        buttons = {
            MainButton(stringResource(R.string.done)) {
                save()
                onBack()
            }
            if (!isNew) {
                DeleteButton {
                    onDelete()
                    onBack()
                }
            }
        },
    ) { row ->
        item(key = "gym") {
            Column(row) {
                NameField(
                    label = stringResource(R.string.exercise_name),
                    text = name,
                    onChange = {
                        name = it
                        save()
                    },
                )
                CheckRow(stringResource(R.string.gym_default), gym.isDefault) { save(isDefault = it) }
            }
        }
        item(key = "devices") {
            Column(row) {
                val count = devices.count { it.isThere }
                val counted = countUp(count, start = count)
                GroupTitle(pluralStringResource(R.plurals.devices, counted, counted))
                TemplateButton(isVisible = devices.none { it.kind != null && it.isThere }) {
                    // Was hier schon einmal eingestellt war, bleibt so.
                    save(changed = Device.typical.map { known[it]?.copy(isThere = true) ?: GymDevice(gym.id, it.name, weights = it.weights) })
                }
                LinkRow(stringResource(R.string.device_add), onCreateDevice, style = AppTheme.current.type.section)
            }
        }
        @Composable
        fun DeviceRow(device: GymDevice) = CheckLinkRow(
            label = device.name(),
            hint = device.weights?.takeIf { device.isThere }?.let { weightStepsText(it) },
            bar = device.weights?.takeIf { device.isThere && it.maxKg > 0 }?.let { (it.minKg / heaviest).toFloat()..(it.maxKg / heaviest).toFloat() },
            isChecked = device.isThere,
            onChange = { save(changed = listOf(device.copy(isThere = it))) },
            onOpen = { onOpenDevice(device) }.takeIf { device.kind == null || (device.isThere && device.weights != null) },
        )
        if (own.isNotEmpty()) {
            item(key = "own") { Column(row) { GroupTitle(stringResource(R.string.exercises_own)) } }
            items(own, key = { it.id }) { Column(row) { DeviceRow(it) } }
        }
        Device.entries.groupBy { it.group }.forEach { (group, kinds) ->
            item(key = group) { Column(row) { GroupTitle(stringResource(group.label)) } }
            items(kinds, key = { it.name }) { kind ->
                Column(row) { DeviceRow(known[kind] ?: GymDevice(gym.id, kind.name, isThere = false, weights = kind.weights)) }
            }
        }
    }
}

@Composable
private fun TemplateButton(isVisible: Boolean, onClick: () -> Unit) {
    AnimatedVisibility(isVisible, exit = shrinkVertically(Motion.quick()) + fadeOut(Motion.quick())) {
        Action(stringResource(R.string.gym_template), onClick)
    }
}
