package io.github.aneskuki.gymapp.plans

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.exercises.body
import io.github.aneskuki.gymapp.onboarding.label
import io.github.aneskuki.gymapp.ui.CheckRow
import io.github.aneskuki.gymapp.ui.DeleteButton
import io.github.aneskuki.gymapp.ui.Ground
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.NameField
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.PosterCard
import io.github.aneskuki.gymapp.ui.PosterPage
import io.github.aneskuki.gymapp.ui.PosterSkeleton
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.rememberFigure
import io.github.aneskuki.gymapp.ui.riseIn
import java.time.LocalDate

/** Ein Plan mit seinen Tagen. Jede Änderung wird sofort gespeichert, ein neuer entsteht erst mit der ersten Änderung oder mit „Fertig“. */
@Composable
fun PlanEditScreen(
    plan: Plan,
    isNew: Boolean,
    catalog: ExerciseCatalog?,
    onChange: ((Plan) -> Plan) -> Unit,
    onOpenDay: (Workout) -> Unit,
    onAddDay: () -> Unit,
    onShare: () -> Unit,
    onCopy: (String) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
) {
    // Bleibt das Feld leer, gilt der Name, mit dem die Seite aufging.
    val nameBefore = rememberSaveable { plan.name }
    var name by rememberSaveable { mutableStateOf(plan.name) }
    val shownName = name.trim().ifEmpty { nameBefore }
    val figure = rememberFigure()

    PosterPage(
        title = shownName,
        onBack = onBack,
        facts = listOfNotNull(plan.dayCount(), stringResource(R.string.plan_active).takeIf { plan.isActive }),
        buttons = {
            MainButton(stringResource(R.string.done)) {
                onChange { it.copy(name = shownName) }
                onBack()
            }
        },
    ) {
        if (catalog == null && plan.days.isNotEmpty()) PosterSkeleton()
        val today = LocalDate.now().dayOfWeek
        val next = plan.nextDay(today).takeIf { plan.isActive }
        val grounds = restingGrounds()
        if (catalog != null) {
            plan.days.forEachIndexed { order, day ->
                key(day.id) {
                    val isToday = plan.isActive && day.weekday == today
                    PosterCard(
                        title = day.name,
                        figure = figure,
                        body = listOf(day).body(catalog),
                        ground = if (day == next) Ground.GLOW else grounds.next(),
                        modifier = Modifier.riseIn(order),
                        mark = if (isToday) stringResource(R.string.tab_today) else day.weekday?.label(),
                        facts = day.facts(),
                    ) { onOpenDay(day) }
                }
            }
        }
        if (plan.days.isEmpty()) Note(stringResource(R.string.plan_empty))
        SecondButton(stringResource(R.string.day_add), onAddDay, Modifier.padding(top = 24.dp))
        NameField(
            label = stringResource(R.string.exercise_name),
            text = name,
            onChange = { typed ->
                name = typed
                onChange { it.copy(name = typed.trim().ifEmpty { nameBefore }) }
            },
        )
        CheckRow(stringResource(R.string.plan_use), plan.isActive) { isActive -> onChange { it.copy(isActive = isActive) } }
        if (!isNew) {
            val copyName = stringResource(R.string.plan_copy_name, shownName)
            if (plan.days.any { it.exercises.isNotEmpty() }) SecondButton(stringResource(R.string.plan_share), onShare, Modifier.padding(top = 24.dp))
            SecondButton(stringResource(R.string.plan_copy), { onCopy(copyName) })
            DeleteButton(onDelete = onDelete)
        }
    }
}
