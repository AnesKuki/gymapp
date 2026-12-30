package io.github.aneskuki.gymapp.nutrition

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.FoodEntry
import io.github.aneskuki.gymapp.domain.food.MAX_AMOUNT
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.domain.food.stepAmount
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.ui.Amount
import io.github.aneskuki.gymapp.ui.DeleteButton
import io.github.aneskuki.gymapp.ui.ErrorText
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.OneOf
import io.github.aneskuki.gymapp.ui.Rolling
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.Value
import io.github.aneskuki.gymapp.ui.rememberAnswers
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

/** Wie viel davon und zu welcher Mahlzeit. Was dabei herauskommt, rechnet oben sofort mit. Ohne [onDelete] ist es ein neuer Eintrag. [onSaved] führt danach weiter. */
@Composable
fun FoodAmountScreen(entry: FoodEntry, onSave: (FoodEntry) -> Unit, onDelete: (() -> Unit)?, onBack: () -> Unit, onSaved: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val haptics = LocalHapticFeedback.current
    var isPortions by rememberSaveable { mutableStateOf(entry.isPortions) }
    var text by rememberSaveable { mutableStateOf(format(if (entry.isPortions) entry.grams / entry.portionGrams else entry.grams, locale)) }
    var meal by rememberSaveable { mutableStateOf(entry.meal) }

    val amount = text.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }
    val grams = amount?.let { if (isPortions) it * entry.portionGrams else it }?.takeIf { it <= MAX_AMOUNT }
    val answers = rememberAnswers(listOfNotNull("amount".takeIf { grams == null }))
    val nutrients = entry.per100 * ((grams ?: 0.0) / 100)

    FormPage(
        title = entry.name,
        onBack = onBack,
        scene = Photo.FOOD,
        coverHeight = 230.dp,
        buttons = {
            MainButton(stringResource(if (onDelete == null) R.string.food_add else R.string.save)) {
                answers.ifComplete {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onSave(entry.copy(grams = checkNotNull(grams), isPortions = isPortions, meal = meal))
                    onSaved()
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
        val theme = AppTheme.current
        Rolling(nutrients.kcal.roundToInt()) { kcal ->
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.spacedBy(8.dp)) {
                Text(numberText(kcal), Modifier.alignByBaseline(), theme.colors.onBackground, style = theme.type.title.copy(fontFeatureSettings = "tnum"))
                Text(stringResource(R.string.unit_kcal), Modifier.alignByBaseline(), theme.colors.onBackground, style = theme.type.section)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp), Arrangement.spacedBy(12.dp)) {
            Value(stringResource(R.string.protein), gramsText(nutrients.protein), Modifier.weight(1f), isOneLine = true)
            Value(stringResource(R.string.carbs), gramsText(nutrients.carbs), Modifier.weight(1f), isOneLine = true)
            Value(stringResource(R.string.fat), gramsText(nutrients.fat), Modifier.weight(1f), isOneLine = true)
        }

        fun step(isMore: Boolean) {
            text = format(stepAmount(amount ?: 0.0, isMore, isPortions), locale)
        }
        Amount(
            label = stringResource(R.string.amount),
            unit = if (isPortions) portionsText(amount ?: 0.0) else stringResource(R.string.unit_gram),
            text = text,
            isDecimal = true,
            onType = { text = it },
            onLess = { step(false) },
            onMore = { step(true) },
        )
        ErrorText(stringResource(R.string.error_amount).takeIf { answers.isWrong("amount") }, answers.scrollKey("amount"))
        Column(Modifier.padding(top = 16.dp)) {
            OneOf(
                options = listOf(true, false),
                selected = isPortions,
                label = { if (it) stringResource(R.string.portion_of, gramsText(entry.portionGrams)) else stringResource(R.string.in_grams) },
            ) { wanted ->
                if (wanted == isPortions) return@OneOf
                // Dieselbe Menge in der anderen Einheit, Portionen auf halbe gerundet.
                if (grams != null) text = format(if (wanted) ((grams / entry.portionGrams * 2).roundToInt() / 2.0).coerceAtLeast(.5) else grams, locale)
                isPortions = wanted
            }
        }

        SectionTitle(stringResource(R.string.meal))
        OneOf(MealTime.entries, meal, { stringResource(it.label) }) { meal = it }
    }
}

/** Ohne Tausenderpunkt, damit es im Eingabefeld stehen kann. */
private fun format(amount: Double, locale: Locale): String =
    NumberFormat.getNumberInstance(locale).apply { isGroupingUsed = false; maximumFractionDigits = 2 }.format(amount)
