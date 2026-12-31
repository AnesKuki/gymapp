package io.github.aneskuki.gymapp.plans

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.exercises.body
import io.github.aneskuki.gymapp.gyms.name
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.Ground
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.PosterCard
import io.github.aneskuki.gymapp.ui.PosterSkeleton
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.rememberFigure
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.Body
import io.github.aneskuki.gymapp.ui.theme.Photo

/** Alles ist `null`, solange es noch lädt. */
@Composable
fun PlanListScreen(
    plans: List<Plan>?,
    workouts: List<Workout>?,
    catalog: ExerciseCatalog?,
    onBack: () -> Unit,
    onOpenPlan: (Plan) -> Unit,
    /** Zeigt den vorhandenen Vorschlag oder macht einen neuen. */
    onSuggest: () -> Unit,
    /** Fragt die KI nach Änderungen, `null`, wenn es das hier nicht gibt. */
    onAskAi: (() -> Unit)?,
    /** Holt einen Plan von Freunden. */
    onGet: () -> Unit,
    onCreatePlan: () -> Unit,
    onOpenWorkout: (Workout) -> Unit,
    onCreateWorkout: () -> Unit,
) {
    val figure = rememberFigure()
    FormPage(
        title = stringResource(R.string.plans),
        onBack = onBack,
        scene = Photo.TRAINING,
        buttons = {
            MainButton(stringResource(R.string.plan_new), onCreatePlan)
            SecondButton(stringResource(R.string.workout_new), onCreateWorkout)
        },
    ) {
        if (plans == null || workouts == null || catalog == null) {
            PosterSkeleton()
            return@FormPage
        }
        if (plans.isEmpty()) {
            PosterCard(stringResource(R.string.plan_none), figure, Body(emptySet()), Ground.STONE, Modifier.riseIn(0), onClick = onCreatePlan)
            Note(stringResource(R.string.plans_empty))
        }
        val grounds = restingGrounds()
        plans.forEachIndexed { order, plan ->
            key(plan.id) {
                PosterCard(
                    title = plan.name,
                    figure = figure,
                    body = plan.days.body(catalog),
                    ground = if (plan.isActive) Ground.GLOW else grounds.next(),
                    modifier = Modifier.riseIn(order),
                    mark = if (plan.isDraft) stringResource(R.string.plan_draft) else stringResource(R.string.plan_active).takeIf { plan.isActive },
                    facts = listOf(plan.dayCount()),
                ) { if (plan.isDraft) onSuggest() else onOpenPlan(plan) }
            }
        }
        if (plans.none { it.isDraft }) SecondButton(stringResource(R.string.plan_suggest), onSuggest, Modifier.padding(top = 16.dp))
        if (onAskAi != null) SecondButton(stringResource(R.string.suggest_ai), onAskAi)
        SecondButton(stringResource(R.string.plan_get), onGet)
        if (workouts.isNotEmpty()) {
            GroupTitle(stringResource(R.string.workouts_own), Modifier.padding(bottom = 8.dp))
            val workoutGrounds = restingGrounds()
            workouts.forEachIndexed { order, workout ->
                key(workout.id) {
                    PosterCard(workout.name, figure, listOf(workout).body(catalog), workoutGrounds.next(), Modifier.riseIn(plans.size + order), facts = workout.facts()) {
                        onOpenWorkout(workout)
                    }
                }
            }
        }
    }
}

/** Was ruht, wechselt zwischen Stein und Tafel, damit die Karten nicht zusammenlaufen. */
internal fun restingGrounds() = generateSequence(Ground.STONE) { if (it == Ground.STONE) Ground.PANEL else Ground.STONE }.iterator()
