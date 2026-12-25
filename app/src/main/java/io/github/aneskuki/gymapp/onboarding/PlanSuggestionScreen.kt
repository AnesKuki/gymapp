package io.github.aneskuki.gymapp.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.plan.DayKind
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlanSuggestion
import io.github.aneskuki.gymapp.domain.plan.Split
import io.github.aneskuki.gymapp.domain.plan.TALL_CM
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.plan.newId
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.gyms.name
import io.github.aneskuki.gymapp.plans.body
import io.github.aneskuki.gymapp.plans.dayCount
import io.github.aneskuki.gymapp.plans.facts
import io.github.aneskuki.gymapp.plans.label
import io.github.aneskuki.gymapp.plans.restingGrounds
import io.github.aneskuki.gymapp.ui.DeleteButton
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.MarkerHalf
import io.github.aneskuki.gymapp.ui.PosterCard
import io.github.aneskuki.gymapp.ui.PosterSkeleton
import io.github.aneskuki.gymapp.ui.rememberFigure
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Body
import io.github.aneskuki.gymapp.ui.theme.Pillar
import kotlinx.coroutines.flow.map

private val DayKind.label
    get() = when (this) {
        DayKind.FULL_BODY -> R.string.day_full_body
        DayKind.UPPER_BODY -> R.string.day_upper_body
        DayKind.LOWER_BODY -> R.string.day_lower_body
        DayKind.PUSH -> R.string.day_push
        DayKind.PULL -> R.string.day_pull
        DayKind.LEGS -> R.string.day_legs
    }

/** Der Vorschlag als Entwurf, den man wie jeden Plan ändern kann. Bleibt derselbe, solange sich [suggestion] nicht ändert. */
@Composable
fun rememberDraft(suggestion: PlanSuggestion, name: String): Plan {
    val names = suggestion.days.map { day -> stringResource(day.kind.label).let { kind -> day.letter?.let { stringResource(R.string.day_letter, kind, it) } ?: kind } }
    return remember(suggestion) {
        Plan(newId(), name, days = suggestion.days.zip(names) { day, dayName -> Workout(newId(), dayName, day.weekday, day.exercises) }, isDraft = true)
    }
}

/** Der vorgeschlagene Plan. Ein Tipp auf einen Tag ändert ihn, aktiv wird er erst mit [onTake]. */
@Composable
fun PlanSuggestionScreen(
    plan: Plan,
    /** Woraus der Plan entstanden ist, für die Begründung. */
    suggestion: PlanSuggestion,
    profile: Profile,
    catalog: ExerciseCatalog?,
    onOpenDay: (Workout) -> Unit,
    onTake: () -> Unit,
    onDiscard: () -> Unit,
    onBack: () -> Unit,
) {
    val figure = rememberFigure()
    val haptics = LocalHapticFeedback.current
    FormPage(
        title = stringResource(R.string.plan_suggested),
        onBack = onBack,
        scene = Pillar(catalog?.let { plan.days.body(it) } ?: Body(emptySet()), plan.dayCount()),
        coverHeight = 320.dp,
        buttons = {
            MainButton(stringResource(R.string.plan_take)) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onTake()
            }
            DeleteButton(stringResource(R.string.plan_discard), stringResource(R.string.discard_sure), onDiscard)
        },
    ) {
        GroupTitle(
            stringResource(
                when (suggestion.split) {
                    Split.FULL_BODY -> R.string.split_full_body
                    Split.UPPER_LOWER -> R.string.split_upper_lower
                    Split.PUSH_PULL_LEGS -> R.string.split_push_pull_legs
                },
            ),
        )
        Text(stringResource(R.string.plan_suggested_note), Modifier.padding(bottom = 24.dp), AppTheme.current.colors.onBackground, style = AppTheme.current.type.body)
        if (catalog == null) PosterSkeleton()
        val grounds = restingGrounds()
        if (catalog != null) {
            plan.days.forEachIndexed { order, day ->
                key(day.id) {
                    PosterCard(day.name, figure, listOf(day).body(catalog), grounds.next(), Modifier.riseIn(order), day.weekday?.label(), day.facts()) { onOpenDay(day) }
                }
            }
        }
        Reasons(suggestion, profile)
    }
}

@Composable
private fun Reasons(suggestion: PlanSuggestion, profile: Profile) {
    @Composable
    fun <T> Collection<T>.names(label: (T) -> Int) = map { stringResource(label(it)) }.joinToString()

    val reasons = listOfNotNull(
        stringResource(
            when (suggestion.split) {
                Split.FULL_BODY -> R.string.why_full_body
                Split.UPPER_LOWER -> R.string.why_upper_lower
                Split.PUSH_PULL_LEGS -> R.string.why_push_pull_legs
            },
        ),
        profile.goal?.let { stringResource(R.string.why_goal, stringResource(it.label)) },
        if (profile.focusAreas.isEmpty()) null else stringResource(R.string.why_focus, profile.focusAreas.names { it.label }),
        if (profile.complaints.isEmpty()) null else stringResource(R.string.why_complaints, profile.complaints.names { it.label }),
        if ((profile.heightCm ?: 0) < TALL_CM) null else stringResource(R.string.why_tall, TALL_CM),
        if (suggestion.canPull) null else stringResource(R.string.why_no_pull),
    )
    val theme = AppTheme.current
    GroupTitle(stringResource(R.string.why_title))
    reasons.forEachIndexed { order, reason ->
        Row(Modifier.riseIn(order).padding(vertical = 10.dp), Arrangement.spacedBy(14.dp)) {
            Box(Modifier.padding(top = 8.dp).size(MarkerHalf * 2).background(theme.colors.accent, theme.shapes.marker))
            Text(reason, style = theme.type.body, color = theme.colors.onBackground)
        }
    }
}
