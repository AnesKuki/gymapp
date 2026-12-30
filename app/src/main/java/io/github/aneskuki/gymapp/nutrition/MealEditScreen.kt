package io.github.aneskuki.gymapp.nutrition

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.food.Ingredient
import io.github.aneskuki.gymapp.domain.food.Meal
import io.github.aneskuki.gymapp.ui.DeleteButton
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.NameField
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.theme.Photo

/** Eine Mahlzeit mit ihren Zutaten. Jede Änderung wird sofort gespeichert, eine neue entsteht mit der ersten Zutat. */
@Composable
fun MealEditScreen(meal: Meal, onChange: ((Meal) -> Meal) -> Unit, onAdd: () -> Unit, onOpen: (Ingredient) -> Unit, onDelete: () -> Unit, onBack: () -> Unit) {
    // Bleibt das Feld leer, gilt der Name, mit dem die Seite aufging.
    val nameBefore = rememberSaveable { meal.name }
    var name by rememberSaveable { mutableStateOf(meal.name) }
    val shownName = name.trim().ifEmpty { nameBefore }
    val isSaved = meal.ingredients.isNotEmpty()
    // Der Name kann vor der ersten Zutat da sein, dann gibt es zum Speichern erst jetzt etwas.
    LaunchedEffect(isSaved) { if (isSaved && meal.name != shownName) onChange { it.copy(name = shownName) } }
    val haptics = LocalHapticFeedback.current

    FormPage(
        title = shownName,
        onBack = onBack,
        scene = Photo.MEAL,
        coverHeight = 230.dp,
        buttons = {
            if (isSaved) {
                MainButton(stringResource(R.string.done)) {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onBack()
                }
            } else {
                MainButton(stringResource(R.string.ingredient_add), onAdd)
            }
        },
    ) {
        if (isSaved) {
            NutrientsHead(meal.nutrients)
            SmallText(stringResource(R.string.meal_portion, gramsText(meal.grams)), Modifier.padding(top = 8.dp))
        }
        NameField(
            label = stringResource(R.string.exercise_name),
            text = name,
            onChange = { typed ->
                name = typed
                if (isSaved) onChange { it.copy(name = typed.trim().ifEmpty { nameBefore }) }
            },
        )
        SectionTitle(stringResource(R.string.ingredients))
        if (!isSaved) Note(stringResource(R.string.ingredients_none))
        val most = meal.ingredients.maxOfOrNull { it.serving.nutrients.kcal } ?: 0.0
        Column(Modifier.animateContentSize(Motion.page())) {
            meal.ingredients.forEachIndexed { order, it -> key(it.id) { ServingRow(it.serving, order, most, isEstimate = false) { onOpen(it) } } }
        }
        if (isSaved) {
            SecondButton(stringResource(R.string.ingredient_add), onAdd, Modifier.padding(top = 8.dp))
            DeleteButton(stringResource(R.string.meal_delete), onDelete = onDelete)
        }
    }
}
