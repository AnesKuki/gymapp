package io.github.aneskuki.gymapp.health

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.profile.parseKilograms
import io.github.aneskuki.gymapp.nutrition.inputFormat
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.progress.relativeDayText
import io.github.aneskuki.gymapp.ui.Amount
import io.github.aneskuki.gymapp.ui.DeleteButton
import io.github.aneskuki.gymapp.ui.ErrorText
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.Turn
import io.github.aneskuki.gymapp.ui.Value
import io.github.aneskuki.gymapp.ui.rememberAnswers
import io.github.aneskuki.gymapp.ui.theme.Photo
import java.time.LocalDate
import kotlin.math.roundToInt

/** Ein Gewicht von Hand, anfangs mit dem letzten bekannten Wert. Mit [onDelete] gibt es den Eintrag schon, dann steht der Tag fest. */
@Composable
fun WeightScreen(day: LocalDate, kilograms: Double, onSave: (LocalDate, Double) -> Unit, onDelete: (() -> Unit)?, onBack: () -> Unit) {
    val format = inputFormat()
    val haptics = LocalHapticFeedback.current
    var text by rememberSaveable { mutableStateOf(format.format((kilograms * 10).roundToInt() / 10.0)) }
    var shownDay by rememberSaveable { mutableStateOf(day) }
    val value = parseKilograms(text)?.takeIf { it in Profile.WEIGHT_KG }
    val answers = rememberAnswers(listOfNotNull("weight".takeIf { value == null }))

    FormPage(
        title = stringResource(R.string.weight),
        onBack = onBack,
        scene = Photo.TARGETS,
        buttons = {
            MainButton(stringResource(R.string.save)) {
                answers.ifComplete {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onSave(shownDay, checkNotNull(value))
                }
            }
            if (onDelete != null) DeleteButton(onDelete = onDelete)
        },
    ) {
        fun step(by: Double) {
            text = format.format((((value ?: kilograms) + by).coerceIn(Profile.WEIGHT_KG) * 10).roundToInt() / 10.0)
        }
        SectionTitle(stringResource(if (onDelete == null) R.string.weight_add else R.string.weight_change))
        Amount(stringResource(R.string.weight), stringResource(R.string.unit_kg), text, isDecimal = true, onType = { text = it }, onLess = { step(-.1) }, onMore = { step(.1) })
        val range = Profile.WEIGHT_KG
        ErrorText(stringResource(R.string.error_weight, numberText(range.start), numberText(range.endInclusive)).takeIf { answers.isWrong("weight") }, answers.scrollKey("weight"))
        Row(Modifier.fillMaxWidth().padding(top = 28.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Value(stringResource(R.string.date), relativeDayText(shownDay), Modifier.weight(1f))
            if (onDelete == null) {
                Turn(R.drawable.ic_back, stringResource(R.string.day_before), isPossible = true) { shownDay = shownDay.minusDays(1) }
                Turn(R.drawable.ic_forward, stringResource(R.string.day_after), isPossible = shownDay < LocalDate.now()) { shownDay = shownDay.plusDays(1) }
            }
        }
    }
}
