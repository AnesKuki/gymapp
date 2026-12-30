package io.github.aneskuki.gymapp.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.domain.health.Timed
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** Der Wert eines Tages. Von Hand Eingetragenes liegt neben dem aus Samsung Health, es gilt der neuere, siehe [at]. */
@Entity(tableName = "health_value", primaryKeys = ["kind", "day", "isManual"])
data class HealthValue(
    val kind: HealthKind,
    val day: LocalDate,
    val value: Double,
    /** Wann gemessen oder eingetragen wurde. */
    val at: Instant,
    val isManual: Boolean = false,
)

/** Wann die App einen Wert zuletzt gelesen hat und ob sie dabei weiter als 30 Tage zurücksehen durfte. */
@Entity(tableName = "health_sync")
data class HealthSyncRow(@PrimaryKey val kind: HealthKind, val at: Instant, val hadHistory: Boolean)

/** Ein Workout der Uhr. Was nicht gemessen wurde, ist `null`. */
@Entity(tableName = "watch_workout")
data class WatchWorkout(
    @PrimaryKey val id: String,
    /** Die Nummer aus Health Connect, siehe `ExerciseSessionRecord`. */
    val sport: Int,
    val title: String,
    override val startedAt: Instant,
    override val endedAt: Instant,
    val meters: Double?,
    val kcal: Double?,
    val pulse: Int?,
) : Timed

/** Alles, was ab [from] neu gelesen wurde. Ohne [from] ist es der ganze Bestand. */
class HealthReading(val sync: HealthSyncRow, val from: LocalDate?, val fromInstant: Instant?, val values: List<HealthValue> = emptyList(), val workouts: List<WatchWorkout> = emptyList())

@Dao
interface HealthDao {
    /** Der neuere Wert eines Tages steht hinter dem älteren. */
    @Query("SELECT * FROM health_value ORDER BY day, at")
    fun values(): Flow<List<HealthValue>>

    @Query("SELECT * FROM watch_workout ORDER BY startedAt")
    fun workouts(): Flow<List<WatchWorkout>>

    @Query("SELECT * FROM health_sync")
    fun syncs(): Flow<List<HealthSyncRow>>

    /** Ersetzt den gelesenen Zeitraum. So verdoppelt sich nichts, und was in Samsung Health gelöscht wurde, verschwindet auch hier. */
    @Transaction
    suspend fun replace(readings: List<HealthReading>) = readings.forEach { reading ->
        if (reading.sync.kind == HealthKind.WORKOUT) {
            deleteWorkouts(reading.fromInstant ?: Instant.EPOCH)
            saveWorkouts(reading.workouts)
        } else {
            deleteRead(reading.sync.kind, reading.from ?: LocalDate.ofEpochDay(0))
            saveValues(reading.values)
        }
        save(reading.sync)
    }

    @Query("DELETE FROM health_value WHERE kind = :kind AND day >= :from AND isManual = 0")
    suspend fun deleteRead(kind: HealthKind, from: LocalDate)

    @Query("DELETE FROM watch_workout WHERE startedAt >= :from")
    suspend fun deleteWorkouts(from: Instant)

    @Upsert
    suspend fun saveValues(values: List<HealthValue>)

    @Upsert
    suspend fun saveWorkouts(workouts: List<WatchWorkout>)

    @Upsert
    suspend fun save(sync: HealthSyncRow)

    @Query("DELETE FROM health_value WHERE kind = :kind AND day = :day AND isManual = 1")
    suspend fun deleteManual(kind: HealthKind, day: LocalDate)
}
