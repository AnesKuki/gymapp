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

    /** Die Sätze aus dem letzten fertigen Training, in dem die Übung vorkam. Mit [isPerGym] nur aus dem Studio [gymId], auch wenn das `null` ist. */
    @Query(
        """
        SELECT done_set.* FROM done_set JOIN trained_exercise ON trained_exercise.id = trainedId
        WHERE exerciseId = :exerciseId AND trainingId = (
            SELECT training.id FROM training JOIN trained_exercise ON trainingId = training.id JOIN done_set ON trainedId = trained_exercise.id
            WHERE exerciseId = :exerciseId AND endedAt IS NOT NULL AND (NOT :isPerGym OR gymId IS :gymId) ORDER BY startedAt DESC LIMIT 1
        )
        ORDER BY doneAt
        """,
    )
    fun lastSets(exerciseId: String, isPerGym: Boolean, gymId: String?): Flow<List<DoneSetRow>>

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
