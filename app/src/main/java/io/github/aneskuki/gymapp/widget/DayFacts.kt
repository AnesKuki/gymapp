package io.github.aneskuki.gymapp.widget

import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.domain.targets.dailyTargets
import io.github.aneskuki.gymapp.domain.training.NextWorkout
import io.github.aneskuki.gymapp.domain.training.nextWorkout
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** Der heutige Tag auf einen Blick, für Widgets und Erinnerungen. */
data class DayFacts(
    val kcal: Int,
    val kcalTarget: Int,
    val protein: Int,
    val proteinTarget: Int,
    /** `null`, solange Samsung Health für heute nichts geliefert hat. */
    val steps: Int?,
    /** Wann die App die Schritte zuletzt gelesen hat. */
    val stepsReadAt: Instant?,
    /** `null` ohne aktiven Plan. */
    val next: NextWorkout?,
    val hasTrainedToday: Boolean,
    /** Gibt es in den letzten sieben Tagen ein Training oder etwas Gegessenes? */
    val hasWeek: Boolean,
)

/** `null`, solange das Onboarding nicht fertig ist. */
fun GymApplication.dayFacts(): Flow<DayFacts?> = combine(
    database.profileDao().observe(), foods.days, combine(health.values, health.syncs, ::Pair), plans.plans, trainings.latest,
) { saved, food, (values, syncs), plans, latest ->
    if (saved == null || saved.openStep != null) return@combine null
    val today = LocalDate.now()
    val targets = dailyTargets(saved.profile, today.year)
    val eaten = food.find { it.day == today }
    val latestDay = latest?.startedAt?.atZone(ZoneId.systemDefault())?.toLocalDate()
    DayFacts(
        kcal = eaten?.kcal?.roundToInt() ?: 0,
        kcalTarget = targets.kcal,
        protein = eaten?.protein?.roundToInt() ?: 0,
        proteinTarget = targets.proteinGrams,
        steps = values[HealthKind.STEPS]?.find { it.day == today }?.value?.roundToInt(),
        stepsReadAt = syncs[HealthKind.STEPS]?.at,
        next = plans.find { it.isActive }?.nextWorkout(today, latest),
        hasTrainedToday = latestDay == today,
        hasWeek = listOfNotNull(latestDay, food.maxOfOrNull { it.day }).any { it >= today.minusDays(7) },
    )
}.distinctUntilChanged()
