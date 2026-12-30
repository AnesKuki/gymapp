package io.github.aneskuki.gymapp.nutrition

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.food.MAX_AMOUNT
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.domain.food.Serving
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
import kotlin.math.roundToInt

/**
 * Wie viel davon und zu welcher Mahlzeit. Was dabei herauskommt, rechnet oben sofort mit. Ohne [mealTime] fehlt die Frage nach der Mahlzeit.
 * Ohne [onDelete] ist es neu. [saveLabel] steht auf dem Knopf, und unter allem steht [more].
 */
@Composable
fun FoodAmountScreen(
    serving: Serving,
    mealTime: MealTime?,
    saveLabel: String,
    onSave: (Serving, MealTime?) -> Unit,
    onDelete: (() -> Unit)?,
    onBack: () -> Unit,
    more: @Composable ColumnScope.() -> Unit = {},
) {
    val format = inputFormat()
    val haptics = LocalHapticFeedback.current
    var isPortions by rememberSaveable { mutableStateOf(serving.isPortions) }
    var text by rememberSaveable { mutableStateOf(format.format(if (serving.isPortions) serving.grams / serving.portionGrams else serving.grams)) }
    var meal by rememberSaveable { mutableStateOf(mealTime) }

    val amount = parseAmount(text)?.takeIf { it > 0 }
    val grams = amount?.let { if (isPortions) it * serving.portionGrams else it }?.takeIf { it <= MAX_AMOUNT }
    val answers = rememberAnswers(listOfNotNull("amount".takeIf { grams == null }))

    FormPage(
        title = serving.name,
        onBack = onBack,
        scene = Photo.FOOD,
        coverHeight = 230.dp,
        buttons = {
            MainButton(saveLabel) {
                answers.ifComplete {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onSave(serving.copy(grams = checkNotNull(grams), isPortions = isPortions), meal)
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
        NutrientsHead(serving.per100 * ((grams ?: 0.0) / 100), Modifier.padding(bottom = 24.dp))

        fun step(isMore: Boolean) {
            text = format.format(stepAmount(amount ?: 0.0, isMore, isPortions))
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
                label = { if (it) stringResource(R.string.portion_of, gramsText(serving.portionGrams)) else stringResource(R.string.in_grams) },
            ) { wanted ->
                if (wanted == isPortions) return@OneOf
                // Dieselbe Menge in der anderen Einheit, Portionen auf halbe gerundet.
                if (grams != null) text = format.format(if (wanted) ((grams / serving.portionGrams * 2).roundToInt() / 2.0).coerceAtLeast(.5) else grams)
                isPortions = wanted
            }
        }

        if (mealTime != null) {
            SectionTitle(stringResource(R.string.meal))
            OneOf(MealTime.entries, meal, { stringResource(it.label) }) { meal = it }
        }
        more()
    }
}

/** Groß die Kalorien, darunter die Nährstoffe. */
@Composable
fun NutrientsHead(nutrients: Nutrients, modifier: Modifier = Modifier) {
    val theme = AppTheme.current
    Column(modifier) {
        Rolling(nutrients.kcal.roundToInt()) { kcal ->
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), Arrangement.spacedBy(8.dp)) {
                Text(numberText(kcal), Modifier.alignByBaseline(), theme.colors.onBackground, style = theme.type.title.copy(fontFeatureSettings = "tnum"))
                Text(stringResource(R.string.unit_kcal), Modifier.alignByBaseline(), theme.colors.onBackground, style = theme.type.section)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(12.dp)) {
            Value(stringResource(R.string.protein), gramsText(nutrients.protein), Modifier.weight(1f), isOneLine = true)
            Value(stringResource(R.string.carbs), gramsText(nutrients.carbs), Modifier.weight(1f), isOneLine = true)
            Value(stringResource(R.string.fat), gramsText(nutrients.fat), Modifier.weight(1f), isOneLine = true)
        }
    }
}
