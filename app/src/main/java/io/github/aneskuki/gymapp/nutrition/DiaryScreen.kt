package io.github.aneskuki.gymapp.nutrition

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.FoodEntry
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.domain.food.Serving
import io.github.aneskuki.gymapp.domain.targets.DailyTargets
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.ui.BarHeight
import io.github.aneskuki.gymapp.ui.IconAction
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.Panel
import io.github.aneskuki.gymapp.ui.Rolling
import io.github.aneskuki.gymapp.ui.SmallButton
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.Turn
import io.github.aneskuki.gymapp.ui.Value
import io.github.aneskuki.gymapp.ui.bouncyScroll
import io.github.aneskuki.gymapp.ui.buttonFrame
import io.github.aneskuki.gymapp.ui.dayText
import io.github.aneskuki.gymapp.ui.posterSize
import io.github.aneskuki.gymapp.ui.rememberBounce
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import java.time.LocalDate
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

/** Der Tab „Essen“: Hinter der Zahl steigt Glut auf, je mehr vom Tagesziel gegessen ist. Darunter stehen die Mahlzeiten. */
@Composable
fun DiaryScreen(
    log: DayLog,
    targets: DailyTargets,
    onShow: (LocalDate) -> Unit,
    onAdd: (MealTime) -> Unit,
    onOpen: (FoodEntry) -> Unit,
    onSaveMeal: (MealTime, List<FoodEntry>) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val theme = AppTheme.current
    val eaten = log.entries.fold(Nutrients()) { sum, entry -> sum + entry.serving.nutrients }
    Column(Modifier.fillMaxSize().then(theme.pageBackground).bouncyScroll(rememberScrollState(), rememberBounce()).statusBarsPadding().padding(bottom = 24.dp)) {
        val rise = rememberRise(eaten, targets.kcal)
        Column(Modifier.heatField(rise, targets.kcal)) {
            DayHeader(log.day, onShow, onOpenSettings)
            Calories(eaten.kcal, rise.shown.kcal, targets.kcal)
        }
        Column(Modifier.padding(horizontal = PageMargin)) {
            Panel {
                Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), Arrangement.spacedBy(16.dp), Alignment.Bottom) {
                    Macro(stringResource(R.string.protein), rise.shown.protein, targets.proteinGrams, Modifier.weight(1f))
                    Macro(stringResource(R.string.carbs), rise.shown.carbs, targets.carbGrams, Modifier.weight(1f))
                    Macro(stringResource(R.string.fat), rise.shown.fat, targets.fatGrams, Modifier.weight(1f))
                }
            }
            val most = log.entries.maxOfOrNull { it.serving.nutrients.kcal } ?: 0.0
            MealTime.entries.forEach { meal ->
                val entries = log.entries.filter { it.meal == meal }
                Meal(meal, entries, most, { onAdd(meal) }, onOpen) { onSaveMeal(meal, entries) }
            }
        }
    }
}

@Composable
private fun DayHeader(day: LocalDate, onShow: (LocalDate) -> Unit, onOpenSettings: () -> Unit) {
    val theme = AppTheme.current
    val today = LocalDate.now()
    Row(Modifier.fillMaxWidth().height(BarHeight).padding(horizontal = PageMargin), verticalAlignment = Alignment.CenterVertically) {
        MarkedLabel(if (day >= today.minusDays(1)) dayText(day) else stringResource(R.string.tab_food), Modifier.weight(1f))
        IconAction(R.drawable.ic_settings, stringResource(R.string.settings), onOpenSettings)
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = PageMargin), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        BoxWithConstraints(Modifier.weight(1f)) {
            Rolling(day) { shown ->
                val name = when (shown) {
                    today -> stringResource(R.string.tab_today)
                    today.minusDays(1) -> stringResource(R.string.yesterday)
                    else -> dayText(shown)
                }
                Text(
                    text = name,
                    style = theme.type.title.copy(fontSize = posterSize(name, constraints.maxWidth, largest = 60.dp, wrapped = 24.dp)),
                    color = theme.colors.onBackground,
                    maxLines = 1,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }
        Turn(R.drawable.ic_back, stringResource(R.string.day_before), isPossible = true) { onShow(day.minusDays(1)) }
        Turn(R.drawable.ic_forward, stringResource(R.string.day_after), isPossible = day < today) { onShow(day.plusDays(1)) }
    }
}

/** Groß, was noch übrig ist. [shown] zählt zum gegessenen Stand [eaten], vorgelesen wird gleich der richtige. */
@Composable
private fun Calories(eaten: Double, shown: Double, goal: Int) {
    val theme = AppTheme.current
    val (number, label, ofGoal) = caloriesText(shown.roundToInt(), goal)
    val spoken = caloriesText(eaten.roundToInt(), goal).let { (number, label, ofGoal) -> "$number $label, $ofGoal" }
    Box(Modifier.fillMaxWidth().heightIn(min = 236.dp).semantics(mergeDescendants = true) { contentDescription = spoken }, Alignment.BottomStart) {
        Column(Modifier.padding(start = PageMargin, end = PageMargin, bottom = 20.dp).clearAndSetSemantics { }) {
            BasicText(
                text = number,
                style = theme.type.title.copy(color = theme.colors.onBackground, fontSize = 104.sp, lineHeight = 108.sp, fontFeatureSettings = "tnum"),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 104.sp),
            )
            Text(label, style = theme.type.large, color = theme.colors.onBackground)
            SmallText(ofGoal, Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun caloriesText(eaten: Int, goal: Int) = Triple(
    numberText((goal - eaten).absoluteValue),
    stringResource(if (goal >= eaten) R.string.kcal_left else R.string.kcal_over),
    stringResource(R.string.amount_of_goal, numberText(eaten), numberText(goal)),
)

@Composable
private fun Macro(label: String, eaten: Double, goal: Int, modifier: Modifier) {
    Column(modifier) {
        Value(label, gramsText(eaten.roundToInt().toDouble()), isOneLine = true)
        SmallText(stringResource(R.string.of_goal, gramsText(goal.toDouble())))
        AppTheme.current.Progress(0f, if (goal > 0) (eaten / goal).toFloat().coerceIn(0f, 1f) else 0f, Modifier.padding(top = 8.dp).height(8.dp))
    }
}

/** Ein Tipp auf die Überschrift trägt etwas ein, ein Tipp auf einen Eintrag ändert ihn. Mehrere zusammen lassen sich als Mahlzeit merken. */
@Composable
private fun Meal(meal: MealTime, entries: List<FoodEntry>, most: Double, onAdd: () -> Unit, onOpen: (FoodEntry) -> Unit, onSave: () -> Unit) {
    val theme = AppTheme.current
    val add = stringResource(R.string.food_add_to, stringResource(meal.label))
    Column(Modifier.animateContentSize(Motion.page())) {
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = add, role = Role.Button, onClick = onAdd).heightIn(min = 72.dp),
            Arrangement.spacedBy(14.dp),
            Alignment.CenterVertically,
        ) {
            Text(stringResource(meal.label), Modifier.weight(1f), theme.colors.onBackground, style = theme.type.large)
            if (entries.isNotEmpty()) SmallText(kcalText(entries.sumOf { it.serving.nutrients.kcal }))
            Box(Modifier.size(48.dp).buttonFrame(), Alignment.Center) { Icon(painterResource(R.drawable.ic_add), contentDescription = null, tint = theme.colors.onBackground) }
        }
        entries.forEachIndexed { order, entry -> key(entry.id) { ServingRow(entry.serving, order, most, entry.isEstimate) { onOpen(entry) } } }
        if (entries.size > 1) SmallButton(stringResource(R.string.meal_save), onSave, Modifier.padding(vertical = 12.dp))
        HorizontalDivider(color = theme.colors.line)
    }
}

/** Darunter glüht ein Streifen, je mehr Kalorien, desto länger. Der größte der Liste hat [most]. */
@Composable
fun ServingRow(serving: Serving, order: Int, most: Double, isEstimate: Boolean, onOpen: () -> Unit) {
    val theme = AppTheme.current
    val length by animateFloatAsState(if (most > 0) (serving.nutrients.kcal / most).toFloat() else 0f, Motion.page())
    Row(
        Modifier
            .riseIn(order)
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
            .drawBehind {
                val thick = 3.dp.toPx()
                val end = size.width * length
                if (end > 0) drawRect(Brush.horizontalGradient(theme.colors.heat, 0f, end), Offset(0f, size.height - thick), Size(end, thick))
            }
            .heightIn(min = 60.dp)
            .padding(top = 8.dp, bottom = 11.dp),
        Arrangement.spacedBy(14.dp),
        Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(serving.name, style = theme.type.body, color = theme.colors.onBackground)
            SmallText(if (isEstimate) stringResource(R.string.exercise_summary, stringResource(R.string.estimate), amountText(serving)) else amountText(serving))
        }
        Text(kcalText(serving.nutrients.kcal), style = theme.type.section, color = theme.colors.onBackground)
    }
}
