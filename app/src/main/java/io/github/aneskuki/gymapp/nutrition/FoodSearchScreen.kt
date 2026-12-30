package io.github.aneskuki.gymapp.nutrition

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.FoodEntry
import io.github.aneskuki.gymapp.domain.food.Food
import io.github.aneskuki.gymapp.domain.food.FoodCatalog
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.exercises.isGerman
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.ListPage
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.SearchField
import io.github.aneskuki.gymapp.ui.SkeletonLine
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo

/** Ohne Suche steht oben, was zuletzt gegessen wurde, dann Alltägliches. [catalog] und [latest] sind `null`, solange sie laden. */
@Composable
fun FoodSearchScreen(meal: MealTime, catalog: FoodCatalog?, latest: List<FoodEntry>?, onBack: () -> Unit, onOpen: (Food) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val found = remember(catalog, text) { catalog?.find(text) }

    ListPage(title = stringResource(meal.label), onBack = onBack, scene = Photo.FOOD, buttons = {}) { row ->
        item(key = "search") {
            Column(row.padding(bottom = 8.dp)) { SearchField(stringResource(R.string.food_search), text) { text = it } }
        }
        when {
            catalog == null || latest == null || found == null -> item(key = "loading") { LoadingRows(row) }
            text.isBlank() -> {
                val eaten = latest.mapNotNull { entry -> catalog[entry.foodId]?.let { it to entry } }
                if (eaten.isNotEmpty()) {
                    item(key = "latest") { GlidingRow(row) { GroupTitle(stringResource(R.string.food_latest)) } }
                    items(eaten, key = { "latest ${it.first.id}" }) { (food, entry) ->
                        GlidingRow(row) { FoodRow(food, stringResource(R.string.exercise_summary, amountText(entry), kcalText(entry.nutrients.kcal)), onOpen) }
                    }
                }
                item(key = "common") { GlidingRow(row) { GroupTitle(stringResource(R.string.food_common)) } }
                items(catalog.common, key = { it.id }) { GlidingRow(row) { FoodRow(it, per100Text(it), onOpen) } }
                item(key = "source") { GlidingRow(row) { SmallText(stringResource(R.string.food_source), Modifier.padding(top = 16.dp)) } }
            }
            found.isEmpty() -> item(key = "none") { GlidingRow(row) { Note(stringResource(R.string.food_none)) } }
            else -> items(found, key = { it.id }) { GlidingRow(row) { FoodRow(it, per100Text(it), onOpen) } }
        }
    }
}

@Composable
private fun per100Text(food: Food) = stringResource(R.string.food_per_100, kcalText(food.per100.kcal), gramsText(food.per100.protein))

@Composable
private fun LazyItemScope.GlidingRow(modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier.animateItem(Motion.quick(), Motion.quick(), Motion.press())) { content() }
}

@Composable
private fun FoodRow(food: Food, hint: String, onOpen: (Food) -> Unit) {
    val theme = AppTheme.current
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(food) }.heightIn(min = 68.dp).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(food.name(isGerman()), style = theme.type.section, color = theme.colors.onBackground)
            SmallText(hint)
        }
        Icon(painterResource(R.drawable.ic_forward), contentDescription = null, tint = theme.colors.accent)
    }
    HorizontalDivider(color = theme.colors.line)
}

@Composable
private fun LoadingRows(modifier: Modifier) {
    val loading = stringResource(R.string.food_loading)
    Column(modifier.semantics { contentDescription = loading }) {
        listOf(150.dp, 210.dp, 130.dp, 180.dp, 160.dp).forEach { width ->
            Column(Modifier.heightIn(min = 68.dp), Arrangement.Center) {
                SkeletonLine(width, 15.dp)
                SkeletonLine(170.dp, 11.dp, Modifier.padding(top = 9.dp))
            }
        }
    }
}
