package io.github.aneskuki.gymapp.nutrition

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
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
import io.github.aneskuki.gymapp.domain.food.Food
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.domain.food.Origin
import io.github.aneskuki.gymapp.ui.CheckRow
import io.github.aneskuki.gymapp.ui.DeleteButton
import io.github.aneskuki.gymapp.ui.ErrorText
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.NameField
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.NumberField
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.rememberAnswers
import io.github.aneskuki.gymapp.ui.theme.Photo

private enum class Field { NAME, KCAL, PROTEIN, CARBS, FAT, SUM, PORTION }

/** Die Werte von der Packung. Was in [facts] schon steht, ist ausgefüllt, [note] sagt, warum der Rest fehlt. */
@Composable
fun FoodEditScreen(title: String, note: String?, facts: FoodFacts, onSave: (name: String, per100: Nutrients, portionGrams: Double) -> Unit, onDelete: (() -> Unit)?, onBack: () -> Unit) {
    val format = inputFormat()
    var name by rememberSaveable { mutableStateOf(facts.name) }
    @Composable
    fun text(value: Double?) = rememberSaveable { mutableStateOf(value?.let(format::format).orEmpty()) }
    var kcal by text(facts.kcal)
    var protein by text(facts.protein)
    var carbs by text(facts.carbs)
    var fat by text(facts.fat)
    var portion by text(facts.portionGrams)

    fun inRange(text: String, range: ClosedFloatingPointRange<Double>) = parseAmount(text)?.takeIf { it in range }
    val entered = FoodFacts(name.trim(), inRange(kcal, 0.0..950.0), inRange(protein, 0.0..100.0), inRange(carbs, 0.0..100.0), inRange(fat, 0.0..100.0), inRange(portion, 1.0..9999.0))
    val missing = listOfNotNull(
        Field.NAME.takeIf { entered.name.isEmpty() },
        Field.KCAL.takeIf { entered.kcal == null },
        Field.PROTEIN.takeIf { entered.protein == null },
        Field.CARBS.takeIf { entered.carbs == null },
        Field.FAT.takeIf { entered.fat == null },
        Field.PORTION.takeIf { entered.portionGrams == null },
    )
    val answers = rememberAnswers(missing.ifEmpty { listOfNotNull(Field.SUM.takeIf { entered.per100 == null }) })
    val haptics = LocalHapticFeedback.current

    FormPage(
        title = title,
        onBack = onBack,
        scene = Photo.FOOD,
        coverHeight = 230.dp,
        buttons = {
            MainButton(stringResource(R.string.save)) {
                answers.ifComplete {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onSave(entered.name, checkNotNull(entered.per100), checkNotNull(entered.portionGrams))
                }
            }
            if (onDelete != null) DeleteButton(onDelete = onDelete)
        },
    ) {
        val grams = stringResource(R.string.unit_gram)
        val gramsError = stringResource(R.string.error_per_100, 100)
        if (note != null) Note(note)
        NameField(
            label = stringResource(R.string.exercise_name),
            text = name,
            onChange = { name = it },
            error = stringResource(R.string.error_name).takeIf { answers.isWrong(Field.NAME) },
            scrollKey = answers.scrollKey(Field.NAME),
        )

        @Composable
        fun ColumnScope.number(field: Field, label: String, value: String, unit: String, error: String, isLast: Boolean = false, onChange: (String) -> Unit) = NumberField(
            label = label,
            value = value,
            onChange = onChange,
            unit = unit,
            decimal = true,
            isLast = isLast,
            error = error.takeIf { answers.isWrong(field) },
            scrollKey = answers.scrollKey(field),
        )
        SectionTitle(stringResource(R.string.per_100))
        Row(Modifier, Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f)) { number(Field.KCAL, stringResource(R.string.calories), kcal, stringResource(R.string.unit_kcal), stringResource(R.string.error_per_100, 950)) { kcal = it } }
            Column(Modifier.weight(1f)) { number(Field.PROTEIN, stringResource(R.string.protein), protein, grams, gramsError) { protein = it } }
        }
        Row(Modifier, Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f)) { number(Field.CARBS, stringResource(R.string.carbs), carbs, grams, gramsError) { carbs = it } }
            Column(Modifier.weight(1f)) { number(Field.FAT, stringResource(R.string.fat), fat, grams, gramsError) { fat = it } }
        }
        ErrorText(stringResource(R.string.error_sum).takeIf { answers.isWrong(Field.SUM) }, answers.scrollKey(Field.SUM))

        SectionTitle(stringResource(R.string.portion_one))
        SmallText(stringResource(R.string.portion_hint))
        number(Field.PORTION, stringResource(R.string.amount), portion, grams, stringResource(R.string.error_amount), isLast = true) { portion = it }
    }
}

/** Steht unter der Menge: merken, ändern und bei gescannten Produkten die Quelle. Mitgelieferte Lebensmittel lassen sich nicht ändern, dann ist [onEdit] `null`. */
@Composable
fun FoodOptions(food: Food, isFavorite: Boolean, onFavorite: (Boolean) -> Unit, onEdit: (() -> Unit)?) {
    Column(Modifier.padding(top = 24.dp)) {
        CheckRow(stringResource(R.string.favorite), isFavorite, onFavorite)
        if (onEdit != null) SecondButton(stringResource(if (food.origin == Origin.MEAL) R.string.meal_change else R.string.food_change), onEdit, Modifier.padding(top = 8.dp))
        if (food.origin == Origin.SCANNED) SmallText(stringResource(R.string.scan_source), Modifier.padding(top = 16.dp))
    }
}
