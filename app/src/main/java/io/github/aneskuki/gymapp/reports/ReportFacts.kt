package io.github.aneskuki.gymapp.reports

import io.github.aneskuki.gymapp.data.FinishedRow
import io.github.aneskuki.gymapp.data.GymWithDevices
import io.github.aneskuki.gymapp.data.HealthValue
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.health.DayValue
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.progress.Session
import io.github.aneskuki.gymapp.domain.progress.historyKey
import io.github.aneskuki.gymapp.domain.report.FoodDay
import io.github.aneskuki.gymapp.domain.report.Lift
import io.github.aneskuki.gymapp.domain.report.ReportData
import io.github.aneskuki.gymapp.training.deviceFor
import io.github.aneskuki.gymapp.training.stepsAt
import io.github.aneskuki.gymapp.ui.day
import java.time.ZoneId

/** Trägt zusammen, woraus die Berichte entstehen. An Maschinen hat jedes Studio seinen eigenen Verlauf. */
fun reportData(
    profile: Profile,
    finished: List<FinishedRow>,
    food: List<FoodDay>,
    values: Map<HealthKind, List<HealthValue>>,
    histories: Map<String, List<Session>>,
    catalog: ExerciseCatalog,
    gyms: List<GymWithDevices>,
): ReportData {
    fun days(kind: HealthKind) = values[kind].orEmpty().map { DayValue(it.day, it.value) }
    val lifts = histories.flatMap { (id, sessions) ->
        val exercise = catalog[id] ?: return@flatMap emptyList()
        sessions.groupBy { exercise.historyKey(it.gymId) }.values.map { own ->
            val gym = gyms.find { it.gym.id == own.last().gymId }
            Lift(exercise, own, exercise.stepsAt(gym?.deviceFor(exercise)))
        }
    }
    return ReportData(
        profile, finished.map { it.startedAt.day() }, food, days(HealthKind.SLEEP), days(HealthKind.WEIGHT), days(HealthKind.STEPS), lifts, ZoneId.systemDefault(),
    )
}
