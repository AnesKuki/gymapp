package io.github.aneskuki.gymapp.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.domain.profile.Equipment
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.domain.profile.OnboardingStep
import io.github.aneskuki.gymapp.domain.profile.Profile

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

    @Upsert
    suspend fun save(profile: SavedProfile)
}

@Database(entities = [SavedProfile::class], version = 1)
@TypeConverters(EnumSets::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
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
