package io.github.aneskuki.gymapp.nutrition

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.domain.food.Serving
import io.github.aneskuki.gymapp.onboarding.numberText
import java.text.NumberFormat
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
fun amountText(serving: Serving): String {
    val grams = gramsText(serving.grams)
    if (!serving.isPortions) return grams
    val portions = serving.grams / serving.portionGrams
    return stringResource(R.string.exercise_summary, "${numberText((portions * 100).roundToInt() / 100.0)} ${portionsText(portions)}", grams)
}

@Composable
fun portionsText(portions: Double): String = pluralStringResource(R.plurals.portions, if (portions == 1.0) 1 else 2)

/** Für Eingabefelder: ohne Tausenderpunkt und mit höchstens zwei Stellen hinter dem Komma. */
@Composable
fun inputFormat(): NumberFormat = NumberFormat.getNumberInstance(LocalConfiguration.current.locales[0]).apply { isGroupingUsed = false; maximumFractionDigits = 2 }

/** Was in einem Eingabefeld steht, mit Komma oder Punkt. */
fun parseAmount(text: String): Double? = text.replace(',', '.').toDoubleOrNull()
