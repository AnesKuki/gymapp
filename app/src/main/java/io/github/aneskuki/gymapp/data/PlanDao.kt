package io.github.aneskuki.gymapp.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import java.time.DayOfWeek
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "plan")
data class PlanRow(
    @PrimaryKey val id: String,
    val name: String,
    val isActive: Boolean,
    /** Ein Vorschlag, der noch nicht übernommen ist. */
    @ColumnInfo(defaultValue = "0") val isDraft: Boolean = false,
)

/** Ein Trainingstag oder, ohne [planId], ein einzelnes Workout. */
@Entity(
    tableName = "workout",
    foreignKeys = [ForeignKey(entity = PlanRow::class, parentColumns = ["id"], childColumns = ["planId"], onDelete = ForeignKey.CASCADE)],
)
data class WorkoutRow(
    @PrimaryKey val id: String,
    @ColumnInfo(index = true) val planId: String?,
    val position: Int,
    val name: String,
    val weekday: DayOfWeek?,
)

@Entity(
    tableName = "planned_exercise",
    foreignKeys = [ForeignKey(entity = WorkoutRow::class, parentColumns = ["id"], childColumns = ["workoutId"], onDelete = ForeignKey.CASCADE)],
)
data class PlannedExerciseRow(
    @PrimaryKey val id: String,
    @ColumnInfo(index = true) val workoutId: String,
    val position: Int,
    /** Eigene und mitgelieferte Übungen, die mitgelieferten stehen nicht in der Datenbank. */
    val exerciseId: String,
    @Embedded val goal: SetGoal,
)

data class WorkoutWithExercises(
    @Embedded val workout: WorkoutRow,
    @Relation(parentColumn = "id", entityColumn = "workoutId") val exercises: List<PlannedExerciseRow>,
)

data class PlanWithDays(
    @Embedded val plan: PlanRow,
    @Relation(entity = WorkoutRow::class, parentColumn = "id", entityColumn = "planId") val days: List<WorkoutWithExercises>,
)

@Dao
interface PlanDao {
    @Transaction
    @Query("SELECT * FROM `plan` ORDER BY isDraft DESC, isActive DESC, name COLLATE NOCASE")
    fun plans(): Flow<List<PlanWithDays>>

    /** Nur Workouts ohne Plan. */
    @Transaction
    @Query("SELECT * FROM workout WHERE planId IS NULL ORDER BY name COLLATE NOCASE")
    fun workouts(): Flow<List<WorkoutWithExercises>>

    @Transaction
    @Query("SELECT * FROM `plan` WHERE id = :id")
    suspend fun plan(id: String): PlanWithDays?

    @Transaction
    @Query("SELECT * FROM workout WHERE id = :id")
    suspend fun workout(id: String): WorkoutWithExercises?

    /** Höchstens ein Plan ist aktiv. Tage, die in [new] fehlen, verschwinden. */
    @Transaction
    suspend fun save(new: PlanWithDays) {
        if (new.plan.isActive) deactivateAll()
        save(new.plan)
        deleteOtherDays(new.plan.id, new.days.map { it.workout.id })
        new.days.forEach { save(it) }
    }

    @Transaction
    suspend fun save(new: WorkoutWithExercises) {
        save(new.workout)
        deleteOtherExercises(new.workout.id, new.exercises.map { it.id })
        save(new.exercises)
    }

    @Query("UPDATE `plan` SET isActive = 0")
    suspend fun deactivateAll()

    @Upsert
    suspend fun save(plan: PlanRow)

    @Upsert
    suspend fun save(workout: WorkoutRow)

    @Upsert
    suspend fun save(exercises: List<PlannedExerciseRow>)

    @Query("DELETE FROM workout WHERE planId = :planId AND id NOT IN (:keep)")
    suspend fun deleteOtherDays(planId: String, keep: List<String>)

    @Query("DELETE FROM planned_exercise WHERE workoutId = :workoutId AND id NOT IN (:keep)")
    suspend fun deleteOtherExercises(workoutId: String, keep: List<String>)

    /** Setzt an einen Platz eine andere Übung, egal in welchem Plan oder Workout er liegt. */
    @Query("UPDATE planned_exercise SET exerciseId = :exerciseId WHERE id = :plannedId")
    suspend fun swap(plannedId: String, exerciseId: String)

    @Query("DELETE FROM `plan` WHERE id = :id")
    suspend fun deletePlan(id: String)

    /** Auch ein einzelner Tag eines Plans. */
    @Query("DELETE FROM workout WHERE id = :id")
    suspend fun deleteWorkout(id: String)
}
