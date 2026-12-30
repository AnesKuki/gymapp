package io.github.aneskuki.gymapp.nutrition

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.FoodEntry
import io.github.aneskuki.gymapp.domain.food.Food
import io.github.aneskuki.gymapp.domain.food.FoodCatalog
import io.github.aneskuki.gymapp.domain.food.Origin
import io.github.aneskuki.gymapp.domain.food.Serving
import io.github.aneskuki.gymapp.exercises.isGerman
import io.github.aneskuki.gymapp.ui.Action
import io.github.aneskuki.gymapp.ui.ErrorText
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.IconAction
import io.github.aneskuki.gymapp.ui.ListPage
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.SearchField
import io.github.aneskuki.gymapp.ui.SkeletonLine
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.buttonFrame
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Ohne Suche steht oben, was man oft braucht: Favoriten, Mahlzeiten, zuletzt Gegessenes und Eigenes. Das Plus daneben trägt gleich die Menge ein,
 * die in der Zeile steht. [catalog], [latest] und [favorites] sind `null`, solange sie laden. Ohne [onCreateMeal] geht es um eine Zutat, dann fehlen
 * die Mahlzeiten. Ohne [onPhoto] fehlt das Essensfoto.
 */
@Composable
fun FoodSearchScreen(
    title: String,
    catalog: FoodCatalog?,
    latest: List<FoodEntry>?,
    favorites: Set<String>?,
    suggest: (Food) -> Serving,
    onOpen: (Food) -> Unit,
    onAdd: (Food) -> Unit,
    scan: suspend () -> Unit,
    onPhoto: (() -> Unit)?,
    onCreateFood: (String) -> Unit,
    onCreateMeal: (() -> Unit)?,
    onBack: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    val found = remember(catalog, text) { catalog?.find(text)?.filter { onCreateMeal != null || it.origin != Origin.MEAL } }
    val scope = rememberCoroutineScope()
    var scanning by remember { mutableStateOf<Job?>(null) }
    var failedScans by rememberSaveable { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current

    fun startScan() {
        if (scanning?.isActive == true) return
        scanning = scope.launch {
            try {
                scan()
                failedScans = 0
            } catch (_: ScannerException) {
                failedScans++
            }
        }
    }

    ListPage(
        title = title,
        onBack = onBack,
        scene = Photo.FOOD,
        buttons = {
            ErrorText(stringResource(R.string.scan_failed).takeIf { failedScans > 0 }, failedScans.takeIf { it > 0 })
            Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp)) {
                Tool(R.drawable.ic_barcode, stringResource(R.string.scan), Modifier.weight(1f), ::startScan)
                if (onPhoto != null) Tool(R.drawable.ic_camera, stringResource(R.string.food_photo), Modifier.weight(1f), onPhoto)
            }
        },
    ) { row ->
        /** Zeilen, deren Plus die gezeigte Menge einträgt. */
        fun quickRows(section: String, foods: List<Food>) = items(foods, key = { "$section ${it.id}" }) { food ->
            GlidingRow(row) {
                val serving = suggest(food)
                val hint = stringResource(R.string.exercise_summary, amountText(serving), kcalText(serving.nutrients.kcal))
                FoodRow(food, hint, onOpen) {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onAdd(food)
                }
            }
        }

        item(key = "search") {
            Column(row.padding(bottom = 8.dp)) { SearchField(stringResource(R.string.food_search), text) { text = it } }
        }
        when {
            catalog == null || latest == null || favorites == null || found == null -> item(key = "loading") { LoadingRows(row) }
            text.isBlank() -> {
                val meals = if (onCreateMeal == null) emptyList() else catalog.meals
                val liked = favorites.mapNotNull { catalog[it] }.filter { onCreateMeal != null || it.origin != Origin.MEAL }
                if (liked.isNotEmpty()) {
                    item(key = "favorites") { GlidingRow(row) { GroupTitle(stringResource(R.string.favorites)) } }
                    quickRows("favorite", liked.sortedBy { it.german.lowercase() })
                }
                if (onCreateMeal != null) {
                    item(key = "meals") { GlidingRow(row) { AddTitle(stringResource(R.string.meals), stringResource(R.string.meal_add), onCreateMeal) } }
                    quickRows("meal", meals - liked)
                    if (meals.isEmpty()) item(key = "meals hint") { GlidingRow(row) { SmallText(stringResource(R.string.meals_hint)) } }
                }
                val eaten = latest.mapNotNull { catalog[it.serving.foodId] }.filter { it !in liked && it.origin != Origin.MEAL }
                if (eaten.isNotEmpty()) {
                    item(key = "latest") { GlidingRow(row) { GroupTitle(stringResource(R.string.food_latest)) } }
                    quickRows("latest", eaten)
                }
                item(key = "own") { GlidingRow(row) { AddTitle(stringResource(R.string.food_own), stringResource(R.string.food_create)) { onCreateFood("") } } }
                quickRows("own", catalog.own - liked - eaten)
                item(key = "common") { GlidingRow(row) { GroupTitle(stringResource(R.string.food_common)) } }
                foodRows(row, catalog.common, onOpen)
                item(key = "source") { GlidingRow(row) { SmallText(stringResource(R.string.food_source), Modifier.padding(top = 16.dp)) } }
            }
            else -> {
                if (found.isEmpty()) item(key = "none") { GlidingRow(row) { Note(stringResource(R.string.food_none)) } }
                foodRows(row, found, onOpen)
                item(key = "create") { GlidingRow(row) { Action(stringResource(R.string.food_create_named, text.trim())) { onCreateFood(text.trim()) } } }
            }
        }
    }
}

private fun LazyListScope.foodRows(row: Modifier, foods: List<Food>, onOpen: (Food) -> Unit) = items(foods, key = { it.id }) { food ->
    GlidingRow(row) { FoodRow(food, stringResource(R.string.food_per_100, kcalText(food.per100.kcal), gramsText(food.per100.protein)), onOpen) }
}

@Composable
private fun LazyItemScope.GlidingRow(modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier.animateItem(Motion.quick(), Motion.quick(), Motion.press())) { content() }
}

/** Dunkler Knopf mit Symbol, unten in Reichweite des Daumens. */
@Composable
fun Tool(@DrawableRes icon: Int, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val theme = AppTheme.current
    Row(
        modifier = modifier
            .clickable(role = Role.Button, onClick = onClick)
            .background(theme.colors.panel, theme.shapes.control)
            .heightIn(min = 56.dp)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = theme.colors.accent)
        BasicText(
            text = label,
            style = theme.type.section.copy(color = theme.colors.onPanel),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = theme.type.section.fontSize),
        )
    }
}

/** Überschrift mit einem Plus dahinter, die ganze Zeile legt etwas Neues an. */
@Composable
private fun AddTitle(text: String, addLabel: String, onAdd: () -> Unit) {
    val theme = AppTheme.current
    Row(
        Modifier.padding(top = 16.dp).fillMaxWidth().clickable(onClickLabel = addLabel, role = Role.Button, onClick = onAdd).heightIn(min = 72.dp),
        Arrangement.spacedBy(14.dp),
        Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f).semantics { heading() }, theme.colors.onBackground, style = theme.type.large)
        Box(Modifier.size(48.dp).buttonFrame(), Alignment.Center) { Icon(painterResource(R.drawable.ic_add), contentDescription = null, tint = theme.colors.onBackground) }
    }
}

/** Mit [onAdd] steht rechts ein Plus statt des Pfeils. */
@Composable
private fun FoodRow(food: Food, hint: String, onOpen: (Food) -> Unit, onAdd: (() -> Unit)? = null) {
    val theme = AppTheme.current
    val name = food.name(isGerman())
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(food) }.heightIn(min = 68.dp).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = theme.type.section, color = theme.colors.onBackground)
            SmallText(hint)
        }
        if (onAdd == null) {
            Icon(painterResource(R.drawable.ic_forward), contentDescription = null, tint = theme.colors.accent)
        } else {
            IconAction(R.drawable.ic_add, stringResource(R.string.food_quick, name), onAdd)
        }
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
