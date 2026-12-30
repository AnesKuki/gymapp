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
import io.github.aneskuki.gymapp.domain.health.Timed
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import java.time.Instant
import kotlinx.coroutines.flow.Flow

/** Ein Training. Workout und Studio dürfen später gelöscht werden, das Training bleibt trotzdem stehen. */
@Entity(tableName = "training")
data class TrainingRow(
    @PrimaryKey val id: String,
    val name: String,
    val workoutId: String?,
    val gymId: String?,
    val startedAt: Instant,
    /** `null`, solange es läuft. */
    val endedAt: Instant?,
    val note: String,
    val restEndsAt: Instant? = null,
)

@Entity(
    tableName = "trained_exercise",
    foreignKeys = [ForeignKey(entity = TrainingRow::class, parentColumns = ["id"], childColumns = ["trainingId"], onDelete = ForeignKey.CASCADE)],
)
data class TrainedExerciseRow(
    @PrimaryKey val id: String,
    @ColumnInfo(index = true) val trainingId: String,
    val position: Int,
    @ColumnInfo(index = true) val exerciseId: String,
    val plannedId: String?,
    @Embedded val goal: SetGoal,
    val isSkipped: Boolean,
)

@Entity(
    tableName = "done_set",
    primaryKeys = ["trainedId", "position"],
    foreignKeys = [ForeignKey(entity = TrainedExerciseRow::class, parentColumns = ["id"], childColumns = ["trainedId"], onDelete = ForeignKey.CASCADE)],
)
data class DoneSetRow(val trainedId: String, val position: Int, val weightKg: Double, val reps: Int, val doneAt: Instant)

data class TrainedExerciseWithSets(
    @Embedded val exercise: TrainedExerciseRow,
    @Relation(parentColumn = "id", entityColumn = "trainedId") val sets: List<DoneSetRow>,
)

data class TrainingWithExercises(
    @Embedded val training: TrainingRow,
    @Relation(entity = TrainedExerciseRow::class, parentColumn = "id", entityColumn = "trainingId") val exercises: List<TrainedExerciseWithSets>,
)

/** Ein Satz aus einem fertigen Training, mit allem, was für den Verlauf der Übung zählt. */
data class HistoryRow(
    val exerciseId: String,
    val trainingId: String,
    val gymId: String?,
    val startedAt: Instant,
    @Embedded val goal: SetGoal,
    @Embedded val set: DoneSetRow,
)

/** Ein fertiges Training in Kurzform. */
data class FinishedRow(val id: String, val name: String, override val startedAt: Instant, override val endedAt: Instant, val setCount: Int) : Timed

/** Wie oft und wann zuletzt eine Übung dran war. */
data class TrainedCount(val exerciseId: String, val trainings: Int, val latestAt: Instant)

@Dao
interface TrainingDao {
    /** Höchstens eins, darauf achtet das Repository. */
    @Transaction
    @Query("SELECT * FROM training WHERE endedAt IS NULL LIMIT 1")
    fun running(): Flow<TrainingWithExercises?>

    @Transaction
    @Query("SELECT * FROM training WHERE endedAt IS NOT NULL ORDER BY endedAt DESC LIMIT 1")
    fun latest(): Flow<TrainingWithExercises?>

    @Transaction
    @Query("SELECT * FROM training WHERE id = :id")
    fun training(id: String): Flow<TrainingWithExercises?>

    /** Alle Sätze einer Übung aus fertigen Trainings, die ältesten zuerst. */
    @Query(
        """
        SELECT exerciseId, trainingId, gymId, startedAt, sets, minReps, maxReps, restSeconds, done_set.*
        FROM done_set JOIN trained_exercise ON trained_exercise.id = trainedId JOIN training ON training.id = trainingId
        WHERE exerciseId = :exerciseId AND endedAt IS NOT NULL ORDER BY startedAt, doneAt
        """,
    )
    fun history(exerciseId: String): Flow<List<HistoryRow>>

    /** Dasselbe für alle Übungen. */
    @Query(
        """
        SELECT exerciseId, trainingId, gymId, startedAt, sets, minReps, maxReps, restSeconds, done_set.*
        FROM done_set JOIN trained_exercise ON trained_exercise.id = trainedId JOIN training ON training.id = trainingId
        WHERE endedAt IS NOT NULL ORDER BY startedAt, doneAt
        """,
    )
    fun histories(): Flow<List<HistoryRow>>

    /** Alle fertigen Trainings, die ältesten zuerst. */
    @Query(
        """
        SELECT training.id, name, startedAt, endedAt, COUNT(trainedId) AS setCount
        FROM training LEFT JOIN trained_exercise ON trainingId = training.id LEFT JOIN done_set ON trainedId = trained_exercise.id
        WHERE endedAt IS NOT NULL GROUP BY training.id ORDER BY startedAt
        """,
    )
    fun finished(): Flow<List<FinishedRow>>

    /** Alle Übungen mit mindestens einem Satz in einem fertigen Training, die zuletzt trainierten zuerst. */
    @Query(
        """
        SELECT exerciseId, COUNT(DISTINCT trainingId) AS trainings, MAX(startedAt) AS latestAt
        FROM done_set JOIN trained_exercise ON trained_exercise.id = trainedId JOIN training ON training.id = trainingId
        WHERE endedAt IS NOT NULL GROUP BY exerciseId ORDER BY latestAt DESC
        """,
    )
    fun trained(): Flow<List<TrainedCount>>

    /** Übungen und Sätze, die in [new] fehlen, verschwinden. */
    @Transaction
    suspend fun save(new: TrainingWithExercises) {
        save(new.training)
        deleteOtherExercises(new.training.id, new.exercises.map { it.exercise.id })
        new.exercises.forEach {
            save(it.exercise)
            deleteSetsFrom(it.exercise.id, it.sets.size)
            saveSets(it.sets)
        }
    }

    @Upsert
    suspend fun save(training: TrainingRow)

    @Upsert
    suspend fun save(exercise: TrainedExerciseRow)

    @Upsert
    suspend fun saveSets(sets: List<DoneSetRow>)

    @Query("DELETE FROM trained_exercise WHERE trainingId = :trainingId AND id NOT IN (:keep)")
    suspend fun deleteOtherExercises(trainingId: String, keep: List<String>)

    @Query("DELETE FROM done_set WHERE trainedId = :trainedId AND position >= :count")
    suspend fun deleteSetsFrom(trainedId: String, count: Int)

    @Query("DELETE FROM training WHERE id = :id")
    suspend fun delete(id: String)
}
