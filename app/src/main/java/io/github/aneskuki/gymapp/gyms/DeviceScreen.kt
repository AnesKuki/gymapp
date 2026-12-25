package io.github.aneskuki.gymapp.gyms

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.GymDevice
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.gym.SeatSettings
import io.github.aneskuki.gymapp.domain.gym.WeightSteps
import io.github.aneskuki.gymapp.domain.profile.parseKilograms
import io.github.aneskuki.gymapp.onboarding.kilogramsText
import io.github.aneskuki.gymapp.ui.DeleteButton
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.HeatBar
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.NameField
import io.github.aneskuki.gymapp.ui.NumberField
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.Stepper
import io.github.aneskuki.gymapp.ui.rememberAnswers
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo

private enum class Field { NAME, MIN, MAX, STEP }

private const val HEAVIEST_KG = 1000.0
private const val SMALLEST_STEP_KG = .25

/** Gewichte und Sitz an einem Gerät. Eigene Geräte haben hier auch ihren Namen, [onDelete] fehlt bei neuen und bekannten. */
@Composable
fun DeviceScreen(device: GymDevice, gymName: String, onSave: (GymDevice) -> Unit, onDelete: (() -> Unit)?, onBack: () -> Unit) {
    val weights = checkNotNull(device.weights)
    var name by rememberSaveable { mutableStateOf(device.ownName) }
    var min by rememberSaveable { mutableStateOf<Double?>(weights.minKg) }
    var max by rememberSaveable { mutableStateOf<Double?>(weights.maxKg) }
    var step by rememberSaveable { mutableStateOf<Double?>(weights.stepKg) }
    var seat by rememberSaveable { mutableStateOf(device.seat.seat) }
    var back by rememberSaveable { mutableStateOf(device.seat.back) }
    var pad by rememberSaveable { mutableStateOf(device.seat.pad) }

    val mins = 0.0..HEAVIEST_KG
    val maxes = (min?.takeIf { it in mins } ?: 0.0)..HEAVIEST_KG
    val steps = SMALLEST_STEP_KG..(max?.takeIf { it in maxes } ?: HEAVIEST_KG).coerceAtLeast(SMALLEST_STEP_KG)
    val answers = rememberAnswers(
        listOfNotNull(
            Field.NAME.takeIf { device.kind == null && name.isBlank() },
            Field.MIN.takeIf { min.let { it == null || it !in mins } },
            Field.MAX.takeIf { max.let { it == null || it !in maxes } },
            Field.STEP.takeIf { step.let { it == null || it !in steps } },
        ),
    )
    val haptics = LocalHapticFeedback.current

    FormPage(
        title = if (device.kind == null) stringResource(R.string.device_own) else device.name(),
        onBack = onBack,
        scene = Photo.GYMS,
        buttons = {
            MainButton(stringResource(R.string.save)) {
                answers.ifComplete {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    val saved = WeightSteps(checkNotNull(min), checkNotNull(max), checkNotNull(step))
                    onSave(device.copy(ownName = name.trim(), weights = saved, seat = SeatSettings(seat, back, pad)))
                    onBack()
                }
            }
            if (onDelete != null) {
                DeleteButton {
                    onDelete()
                    onBack()
                }
            }
        },
    ) {
        MarkedLabel(gymName, Modifier.padding(top = 20.dp))
        WeightSpan(min, max)
        if (device.kind == null) {
            NameField(
                label = stringResource(R.string.exercise_name),
                text = name,
                onChange = { name = it },
                error = stringResource(R.string.error_name).takeIf { answers.isWrong(Field.NAME) },
                scrollKey = answers.scrollKey(Field.NAME),
            )
        }

        SectionTitle(stringResource(R.string.weights))
        @Composable
        fun WeightField(field: Field, label: Int, start: Double, range: ClosedFloatingPointRange<Double>, onChange: (Double?) -> Unit) = NumberField(
            label = stringResource(label),
            value = kilogramsText(start),
            onChange = { onChange(parseKilograms(it)) },
            unit = stringResource(R.string.unit_kg),
            decimal = true,
            isLast = field == Field.STEP,
            error = stringResource(R.string.error_weight, kilogramsText(range.start), kilogramsText(range.endInclusive)).takeIf { answers.isWrong(field) },
            scrollKey = answers.scrollKey(field),
        )
        WeightField(Field.MIN, R.string.weight_min, weights.minKg, mins) { min = it }
        WeightField(Field.MAX, R.string.weight_max, weights.maxKg, maxes) { max = it }
        WeightField(Field.STEP, R.string.weight_step, weights.stepKg, steps) { step = it }

        if (device.kind == null || device.kind?.group == Device.Group.MACHINES) {
            SectionTitle(stringResource(R.string.seat_settings))
            SeatStepper(stringResource(R.string.seat), seat) { seat = it }
            SeatStepper(stringResource(R.string.seat_back), back) { back = it }
            SeatStepper(stringResource(R.string.seat_pad), pad) { pad = it }
        }
    }
}

/** Kleinstes und größtes Gewicht als Bild, geht beim Tippen mit. Vorgelesen werden die Felder darunter. */
@Composable
private fun WeightSpan(min: Double?, max: Double?) {
    val theme = AppTheme.current
    val lightest = min?.coerceIn(0.0, HEAVIEST_KG) ?: 0.0
    val heaviest = max?.coerceIn(0.0, HEAVIEST_KG) ?: 0.0
    Column(Modifier.padding(top = 8.dp).clearAndSetSemantics { }) {
        BasicText(
            text = stringResource(R.string.weight_span, kilogramsText(lightest), kilogramsText(heaviest)),
            style = theme.type.title.copy(color = theme.colors.onBackground, fontFeatureSettings = "tnum"),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 88.sp),
        )
        HeatBar((if (heaviest > 0) (lightest / heaviest).toFloat().coerceAtMost(1f) else 0f)..(if (heaviest > 0) 1f else 0f), Modifier.padding(top = 8.dp))
    }
}

/** Unter 1 geht es zurück auf „nicht eingestellt“. */
@Composable
private fun SeatStepper(label: String, value: Int?, onChange: (Int?) -> Unit) = Stepper(
    label = label,
    value = value?.toString() ?: stringResource(R.string.not_set),
    lessLabel = stringResource(R.string.setting_less, label),
    moreLabel = stringResource(R.string.setting_more, label),
    onLess = { onChange(value?.minus(1)?.takeIf { it > 0 }) },
    onMore = { onChange(((value ?: 0) + 1).coerceAtMost(99)) },
)
