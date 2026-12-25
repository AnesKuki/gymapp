package io.github.aneskuki.gymapp.plans

import io.github.aneskuki.gymapp.data.PlanDao
import io.github.aneskuki.gymapp.data.PlanRow
import io.github.aneskuki.gymapp.data.PlanWithDays
import io.github.aneskuki.gymapp.data.PlannedExerciseRow
import io.github.aneskuki.gymapp.data.WorkoutRow
import io.github.aneskuki.gymapp.data.WorkoutWithExercises
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.Workout
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Pläne und einzelne Workouts. Geändert wird immer der gespeicherte Stand und nicht der auf der Seite,
 * sonst ginge bei schnellem Tippen etwas verloren.
 */
class PlanRepository(private val dao: PlanDao) {
    val plans = dao.plans().map { plans -> plans.map { it.toPlan() } }

    /** Nur die ohne Plan. */
    val workouts = dao.workouts().map { workouts -> workouts.map { it.toWorkout() } }

    private val writing = Mutex()

    /** Gibt es [plan] noch nicht, wird er dabei angelegt. */
    suspend fun change(plan: Plan, change: (Plan) -> Plan) = writing.withLock {
        dao.save(change(dao.plan(plan.id)?.toPlan() ?: plan).toRows())
    }

    /** Ändert ein einzelnes Workout oder, mit [plan], einen Tag darin. Gibt es sie noch nicht, werden sie dabei angelegt. */
    suspend fun change(workout: Workout, plan: Plan?, change: (Workout) -> Workout) {
        if (plan != null) return change(plan) { stored -> stored.withDay(change(stored.days.find { it.id == workout.id } ?: workout)) }
        writing.withLock { dao.save(change(dao.workout(workout.id)?.toWorkout() ?: workout).toRows(planId = null, position = 0)) }
    }

    suspend fun copy(id: String, name: String) = writing.withLock { dao.plan(id)?.let { dao.save(it.toPlan().duplicate(name).toRows()) } }

    /** Setzt an den Platz [plannedId] eine andere Übung. */
    suspend fun swap(plannedId: String, exerciseId: String) = writing.withLock { dao.swap(plannedId, exerciseId) }

    suspend fun deletePlan(id: String) = writing.withLock { dao.deletePlan(id) }

    /** Ein einzelnes Workout oder ein Tag in einem Plan. */
    suspend fun deleteWorkout(id: String) = writing.withLock { dao.deleteWorkout(id) }
}

private fun PlanWithDays.toPlan() = Plan(plan.id, plan.name, plan.isActive, days.sortedBy { it.workout.position }.map { it.toWorkout() }, plan.isDraft)

private fun WorkoutWithExercises.toWorkout() =
    Workout(workout.id, workout.name, workout.weekday, exercises.sortedBy { it.position }.map { PlannedExercise(it.id, it.exerciseId, it.goal) })

private fun Plan.toRows() = PlanWithDays(PlanRow(id, name, isActive, isDraft), days.mapIndexed { position, day -> day.toRows(id, position) })

private fun Workout.toRows(planId: String?, position: Int) = WorkoutWithExercises(
    WorkoutRow(id, planId, position, name, weekday),
    exercises.mapIndexed { place, exercise -> PlannedExerciseRow(exercise.id, id, place, exercise.exerciseId, exercise.goal) },
)
