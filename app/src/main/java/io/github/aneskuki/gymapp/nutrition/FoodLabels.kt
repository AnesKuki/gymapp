package io.github.aneskuki.gymapp.nutrition

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.FoodEntry
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.onboarding.numberText
import kotlin.math.roundToInt

val MealTime.label
    get() = when (this) {
        MealTime.BREAKFAST -> R.string.breakfast
        MealTime.LUNCH -> R.string.lunch
        MealTime.DINNER -> R.string.dinner
        MealTime.SNACK -> R.string.snack
    }

@Composable
fun kcalText(kcal: Double): String = stringResource(R.string.kilocalories, numberText(kcal.roundToInt()))

/** Kleine Mengen mit einer Stelle hinter dem Komma. */
@Composable
fun gramsText(grams: Double): String = stringResource(R.string.grams, numberText(if (grams < 10) (grams * 10).roundToInt() / 10.0 else grams.roundToInt()))

/** Zum Beispiel „60 g“ oder „2 Portionen, 240 g“. */
@Composable
fun amountText(entry: FoodEntry): String {
    val grams = gramsText(entry.grams)
    if (!entry.isPortions) return grams
    val portions = entry.grams / entry.portionGrams
    return stringResource(R.string.exercise_summary, "${numberText((portions * 100).roundToInt() / 100.0)} ${portionsText(portions)}", grams)
}

@Composable
fun portionsText(portions: Double): String = pluralStringResource(R.plurals.portions, if (portions == 1.0) 1 else 2)
