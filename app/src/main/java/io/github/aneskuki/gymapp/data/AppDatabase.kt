package io.github.aneskuki.gymapp.data

import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.gym.SeatSettings
import io.github.aneskuki.gymapp.domain.gym.WeightSteps
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.domain.profile.Equipment
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.domain.profile.OnboardingStep
import io.github.aneskuki.gymapp.domain.profile.Profile
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** Es gibt genau ein Profil. [openStep] ist `null`, sobald das Onboarding fertig ist. */
@Entity(tableName = "profile")
data class SavedProfile(
    @Embedded val profile: Profile = Profile(),
    val openStep: OnboardingStep? = OnboardingStep.entries.first(),
    @PrimaryKey val id: Int = 1,
)

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profile")
    suspend fun load(): SavedProfile?

    @Query("SELECT * FROM profile")
    fun observe(): Flow<SavedProfile?>

    @Upsert
    suspend fun save(profile: SavedProfile)
}

/** Eine selbst angelegte Übung. Die [id] ist zufällig, damit sie auch beim Teilen mit Freunden eindeutig bleibt. */
@Entity(tableName = "own_exercise")
data class OwnExercise(
    @PrimaryKey val id: String,
    val name: String,
    val area: FocusArea,
    val movement: Movement,
    val gear: Gear,
)

@Dao
interface OwnExerciseDao {
    @Query("SELECT * FROM own_exercise")
    fun all(): Flow<List<OwnExercise>>

    @Upsert
    suspend fun save(exercise: OwnExercise)

    @Query("DELETE FROM own_exercise WHERE id = :id")
    suspend fun delete(id: String)
}

/** Ein Studio oder das Training zu Hause. */
@Entity(tableName = "gym")
data class Gym(@PrimaryKey val id: String, val name: String, val isDefault: Boolean)

/**
 * Ein Gerät in einem Studio. Bei bekannten Geräten ist die [id] der Name aus [Device], bei eigenen zufällig.
 * Gibt es ein Gerät nicht mehr, bleibt es mit [isThere] gleich `false` stehen und behält so seine Einstellungen.
 */
@Entity(
    tableName = "gym_device",
    primaryKeys = ["gymId", "id"],
    foreignKeys = [ForeignKey(entity = Gym::class, parentColumns = ["id"], childColumns = ["gymId"], onDelete = ForeignKey.CASCADE)],
)
data class GymDevice(
    val gymId: String,
    val id: String,
    /** Leer bei bekannten Geräten, die haben einen Namen je Sprache. */
    val ownName: String = "",
    val isThere: Boolean = true,
    /** `null` bei Geräten ohne Gewichte. */
    @Embedded val weights: WeightSteps? = null,
    @Embedded val seat: SeatSettings = SeatSettings(),
) {
    /** `null` bei eigenen Geräten. */
    val kind get() = Device.entries.find { it.name == id }
}

data class GymWithDevices(
    @Embedded val gym: Gym,
    @Relation(parentColumn = "id", entityColumn = "gymId") val devices: List<GymDevice>,
) {
    /** Die bekannten Geräte, die es hier gibt. `null`, solange noch keins angehakt ist, dann weiß die App nicht, was fehlt. */
    val available get() = devices.filter { it.isThere }.mapNotNullTo(mutableSetOf()) { it.kind }.ifEmpty { null }
}

@Dao
interface GymDao {
    @Transaction
    @Query("SELECT * FROM gym ORDER BY isDefault DESC, name COLLATE NOCASE")
    fun all(): Flow<List<GymWithDevices>>

    /** Höchstens ein Studio ist der Standard, deshalb verliert ihn das bisherige. */
    @Transaction
    suspend fun save(gym: Gym, devices: List<GymDevice>) {
        if (gym.isDefault) clearDefault()
        save(gym)
        save(devices)
    }

    @Query("UPDATE gym SET isDefault = 0")
    suspend fun clearDefault()

    @Upsert
    suspend fun save(gym: Gym)

    @Upsert
    suspend fun save(devices: List<GymDevice>)

    @Delete
    suspend fun delete(gym: Gym)

    @Delete
    suspend fun delete(device: GymDevice)
}

@Database(
    entities = [
        SavedProfile::class, OwnExercise::class, Gym::class, GymDevice::class, PlanRow::class, WorkoutRow::class, PlannedExerciseRow::class,
        TrainingRow::class, TrainedExerciseRow::class, DoneSetRow::class, FoodEntry::class,
        OwnFood::class, FavoriteFood::class, MealRow::class, IngredientRow::class,
        HealthValue::class, HealthSyncRow::class, WatchWorkout::class, Reminder::class,
    ],
    version = 11,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6), AutoMigration(from = 6, to = 7), AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9), AutoMigration(from = 9, to = 10), AutoMigration(from = 10, to = 11),
    ],
)
@TypeConverters(EnumSets::class, Times::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun ownExerciseDao(): OwnExerciseDao
    abstract fun gymDao(): GymDao
    abstract fun planDao(): PlanDao
    abstract fun trainingDao(): TrainingDao
    abstract fun foodDao(): FoodDao
    abstract fun healthDao(): HealthDao
    abstract fun reminderDao(): ReminderDao
}

class Times {
    @TypeConverter
    fun toMillis(value: Instant?) = value?.toEpochMilli()

    @TypeConverter
    fun toInstant(value: Long?) = value?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun toEpochDay(value: LocalDate) = value.toEpochDay()

    @TypeConverter
    fun toDate(value: Long): LocalDate = LocalDate.ofEpochDay(value)
}

/** Speichert Mehrfachauswahlen als Namen mit Komma dazwischen. */
class EnumSets {
    @TypeConverter
    fun equipmentToText(value: Set<Equipment>) = value.joinToString(",")

    @TypeConverter
    fun textToEquipment(value: String) = value.toEnumSet<Equipment>()

    @TypeConverter
    fun focusAreasToText(value: Set<FocusArea>) = value.joinToString(",")

    @TypeConverter
    fun textToFocusAreas(value: String) = value.toEnumSet<FocusArea>()

    @TypeConverter
    fun complaintsToText(value: Set<Complaint>) = value.joinToString(",")

    @TypeConverter
    fun textToComplaints(value: String) = value.toEnumSet<Complaint>()

    private inline fun <reified T : Enum<T>> String.toEnumSet(): Set<T> =
        split(",").filter { it.isNotEmpty() }.mapTo(mutableSetOf()) { enumValueOf<T>(it) }
}
