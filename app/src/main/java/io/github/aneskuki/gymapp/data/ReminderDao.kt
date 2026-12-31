package io.github.aneskuki.gymapp.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import io.github.aneskuki.gymapp.domain.reminder.ReminderKind
import kotlinx.coroutines.flow.Flow

/** Eine Erinnerung, die schon einmal eingestellt wurde. Fehlt sie, ist sie aus. */
@Entity(tableName = "reminder")
data class Reminder(@PrimaryKey val kind: ReminderKind, val minuteOfDay: Int = kind.usualMinute, val isOn: Boolean = false) {
    init {
        require(minuteOfDay in 0 until 24 * 60) { "Keine Uhrzeit" }
    }
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminder")
    fun all(): Flow<List<Reminder>>

    @Upsert
    suspend fun save(reminder: Reminder)
}
