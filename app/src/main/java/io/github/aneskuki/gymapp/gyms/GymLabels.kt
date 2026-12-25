package io.github.aneskuki.gymapp.gyms

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.GymDevice
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.gym.WeightSteps
import io.github.aneskuki.gymapp.onboarding.kilogramsText

@get:StringRes
val Device.label
    get() = when (this) {
        Device.LEG_PRESS -> R.string.device_leg_press
        Device.HACK_SQUAT -> R.string.device_hack_squat
        Device.LEG_EXTENSION -> R.string.device_leg_extension
        Device.SEATED_LEG_CURL -> R.string.device_seated_leg_curl
        Device.LYING_LEG_CURL -> R.string.device_lying_leg_curl
        Device.ABDUCTOR -> R.string.device_abductor
        Device.ADDUCTOR -> R.string.device_adductor
        Device.STANDING_CALF_RAISE -> R.string.device_standing_calf_raise
        Device.SEATED_CALF_RAISE -> R.string.device_seated_calf_raise
        Device.CHEST_PRESS -> R.string.device_chest_press
        Device.BUTTERFLY -> R.string.device_butterfly
        Device.SHOULDER_PRESS -> R.string.device_shoulder_press
        Device.DIP_MACHINE -> R.string.device_dip_machine
        Device.LAT_PULLDOWN -> R.string.device_lat_pulldown
        Device.CABLE_ROW -> R.string.device_cable_row
        Device.ROW_MACHINE -> R.string.device_row_machine
        Device.CABLE -> R.string.equipment_cable
        Device.SMITH_MACHINE -> R.string.device_smith_machine
        Device.BICEPS_MACHINE -> R.string.device_biceps_machine
        Device.TRICEPS_MACHINE -> R.string.device_triceps_machine
        Device.CRUNCH_MACHINE -> R.string.device_crunch_machine
        Device.BARBELL -> R.string.gear_barbell
        Device.DUMBBELLS -> R.string.gear_dumbbells
        Device.KETTLEBELLS -> R.string.device_kettlebells
        Device.TRAP_BAR -> R.string.equipment_trap_bar
        Device.BENCH -> R.string.device_bench
        Device.PULL_UP_BAR -> R.string.gear_pull_up_bar
        Device.DIP_BARS -> R.string.device_dip_bars
        Device.BACK_EXTENSION -> R.string.device_back_extension
        Device.BANDS -> R.string.device_bands
        Device.TREADMILL -> R.string.device_treadmill
        Device.BIKE -> R.string.device_bike
        Device.CROSSTRAINER -> R.string.device_crosstrainer
        Device.ROWING_ERGOMETER -> R.string.device_rowing_ergometer
        Device.STAIR_CLIMBER -> R.string.device_stair_climber
    }

@get:StringRes
val Device.Group.label
    get() = when (this) {
        Device.Group.MACHINES -> R.string.equipment_machines
        Device.Group.FREE_WEIGHTS -> R.string.devices_free_weights
        Device.Group.NO_WEIGHTS -> R.string.devices_no_weights
        Device.Group.CARDIO -> R.string.movement_cardio
    }

@Composable
fun GymDevice.name(): String = kind?.let { stringResource(it.label) } ?: ownName

@Composable
fun weightStepsText(weights: WeightSteps): String =
    stringResource(R.string.weight_steps, kilogramsText(weights.minKg), kilogramsText(weights.maxKg), kilogramsText(weights.stepKg))
