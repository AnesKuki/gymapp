package io.github.aneskuki.gymapp.plans

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.Workout
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Speichert jede Änderung an Plänen und Workouts sofort. */
class PlansViewModel(private val repository: PlanRepository) : ViewModel() {
    /** `null`, solange die Datenbank noch lädt. */
    val plans = repository.plans.stateIn(viewModelScope, SharingStarted.Lazily, null)
    val workouts = repository.workouts.stateIn(viewModelScope, SharingStarted.Lazily, null)

    fun change(plan: Plan, change: (Plan) -> Plan) = write { repository.change(plan, change) }

    fun change(workout: Workout, plan: Plan?, change: (Workout) -> Workout) = write { repository.change(workout, plan, change) }

    fun copy(plan: Plan, name: String) = write { repository.copy(plan.id, name) }

    fun swap(plannedId: String, exerciseId: String) = write { repository.swap(plannedId, exerciseId) }

    fun delete(plan: Plan) = write { repository.deletePlan(plan.id) }

    fun delete(workout: Workout) = write { repository.deleteWorkout(workout.id) }

    private fun write(action: suspend () -> Unit) {
        viewModelScope.launch { action() }
    }
}
