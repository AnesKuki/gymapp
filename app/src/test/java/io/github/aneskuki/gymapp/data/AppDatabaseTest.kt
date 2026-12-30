package io.github.aneskuki.gymapp.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.gym.SeatSettings
import io.github.aneskuki.gymapp.domain.gym.WeightSteps
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.domain.profile.Goal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.Instant
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class AppDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    /** Legt eine Datenbank an, wie sie die alte Fassung [version] der App hinterlassen hat. */
    private fun createOld(name: String, version: Int, fill: (SQLiteDatabase) -> Unit) {
        val schema = JSONObject(File("schemas/${AppDatabase::class.java.name}/$version.json").readText()).getJSONObject("database")
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { old ->
            val tables = schema.getJSONArray("entities")
            repeat(tables.length()) { i ->
                val table = tables.getJSONObject(i)
                val indices = table.optJSONArray("indices") ?: JSONArray()
                (listOf(table) + List(indices.length()) { indices.getJSONObject(it) }).forEach {
                    old.execSQL(it.getString("createSql").replace("\${TABLE_NAME}", table.getString("tableName")))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            repeat(setup.length()) { old.execSQL(setup.getString(it)) }
            fill(old)
            old.version = version
        }
    }

    @Test
    fun `an update from version 1 keeps the profile and adds own exercises`() = runBlocking {
        createOld("update.db", version = 1) { old ->
            val profile = ContentValues().apply {
                put("id", 1)
                put("goal", "STRENGTH")
                put("heightCm", 205)
                put("equipment", "CABLE")
                put("focusAreas", "")
                put("complaints", "")
                put("sleepGoalMinutes", 450)
            }
            old.insertOrThrow("profile", null, profile)
        }

        val database = Room.databaseBuilder(context, AppDatabase::class.java, "update.db").build()
        val saved = checkNotNull(database.profileDao().load())
        assertEquals(Goal.STRENGTH, saved.profile.goal)
        assertEquals(205, saved.profile.heightCm)
        assertEquals(450, saved.profile.sleepGoalMinutes)
        assertNull(saved.openStep)

        val own = OwnExercise("a", "Zugturm", FocusArea.BACK, Movement.PULL, Gear.MACHINE)
        database.ownExerciseDao().save(own)
        assertEquals(listOf(own), database.ownExerciseDao().all().first())
        database.close()
    }

    @Test
    fun `an update from version 2 keeps own exercises and adds gyms`() = runBlocking {
        createOld("gyms.db", version = 2) { old ->
            val exercise = ContentValues().apply {
                put("id", "a")
                put("name", "Zugturm")
                put("area", "BACK")
                put("movement", "PULL")
                put("gear", "MACHINE")
            }
            old.insertOrThrow("own_exercise", null, exercise)
        }

        val database = Room.databaseBuilder(context, AppDatabase::class.java, "gyms.db").build()
        assertEquals(listOf(OwnExercise("a", "Zugturm", FocusArea.BACK, Movement.PULL, Gear.MACHINE)), database.ownExerciseDao().all().first())
        assertEquals(emptyList<GymWithDevices>(), database.gymDao().all().first())
        database.close()
    }

    @Test
    fun `an update from version 3 keeps gyms and adds plans`() = runBlocking {
        createOld("plans.db", version = 3) { old ->
            val gym = ContentValues().apply {
                put("id", "n")
                put("name", "Nord")
                put("isDefault", 1)
            }
            old.insertOrThrow("gym", null, gym)
        }

        val database = Room.databaseBuilder(context, AppDatabase::class.java, "plans.db").build()
        assertEquals(Gym("n", "Nord", isDefault = true), database.gymDao().all().first().single().gym)

        val plan = PlanWithDays(PlanRow("p", "Kraftplan", isActive = true), emptyList())
        database.planDao().save(plan)
        assertEquals(listOf(plan), database.planDao().plans().first())
        database.close()
    }

    @Test
    fun `an update from version 4 keeps plans and adds trainings`() = runBlocking {
        createOld("trainings.db", version = 4) { old ->
            val plan = ContentValues().apply {
                put("id", "p")
                put("name", "Kraftplan")
                put("isActive", 1)
            }
            old.insertOrThrow("plan", null, plan)
        }

        val database = Room.databaseBuilder(context, AppDatabase::class.java, "trainings.db").build()
        assertEquals(PlanRow("p", "Kraftplan", isActive = true, isDraft = false), database.planDao().plans().first().single().plan)

        val training = TrainingWithExercises(TrainingRow("t", "Push", null, null, Instant.ofEpochMilli(5), endedAt = null, note = ""), emptyList())
        database.trainingDao().save(training)
        assertEquals(training, database.trainingDao().running().first())
        database.close()
    }

    @Test
    fun `an update from version 5 keeps a running training, without a rest`() = runBlocking {
        createOld("rests.db", version = 5) { old ->
            val training = ContentValues().apply {
                put("id", "t")
                put("name", "Push")
                put("startedAt", 5)
                put("note", "")
            }
            old.insertOrThrow("training", null, training)
        }

        val database = Room.databaseBuilder(context, AppDatabase::class.java, "rests.db").build()
        assertEquals(TrainingRow("t", "Push", null, null, Instant.ofEpochMilli(5), endedAt = null, note = "", restEndsAt = null), database.trainingDao().running().first()?.training)
        database.close()
    }

    @Test
    fun `an update from version 6 keeps trainings and adds food`() = runBlocking {
        createOld("food.db", version = 6) { old ->
            val training = ContentValues().apply {
                put("id", "t")
                put("name", "Push")
                put("startedAt", 5)
                put("note", "")
            }
            old.insertOrThrow("training", null, training)
        }

        val database = Room.databaseBuilder(context, AppDatabase::class.java, "food.db").build()
        assertEquals("Push", database.trainingDao().running().first()?.training?.name)
        database.foodDao().save(entry("a"))
        assertEquals(listOf(entry("a")), database.foodDao().all())
        database.close()
    }

    private fun entry(id: String, day: Long = 0, foodId: String = "F503100", at: Long = 5) =
        FoodEntry(id, LocalDate.of(2026, 3, 2).plusDays(day), MealTime.LUNCH, foodId, "Banane", Nutrients(79.0, 1.3, 15.9, .4), 120.0, 60.0, isPortions = true, Instant.ofEpochMilli(at))

    @Test
    fun `food belongs to its day, and the latest list has each food once`() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val dao = database.foodDao()
        val first = entry("a", at = 5)
        val again = entry("b", day = 1, at = 9)
        val other = entry("c", day = 1, foodId = "F110100", at = 7)
        listOf(first, again, other).forEach { dao.save(it) }

        assertEquals(listOf(first), dao.on(first.day).first())
        assertEquals(listOf(other, again), dao.on(again.day).first())
        assertEquals(listOf(again, other), dao.latest().first())
        assertEquals(47.4, first.nutrients.kcal, .001)
        database.close()
    }

    @Test
    fun `each gym has its own devices, and only one is the default`() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val dao = database.gymDao()
        val north = Gym("n", "Nord", isDefault = true)
        val west = Gym("w", "West", isDefault = true)
        val press = GymDevice("n", Device.LEG_PRESS.name, weights = WeightSteps(5.0, 200.0, 5.0), seat = SeatSettings(seat = 4, pad = 3))
        val bench = GymDevice("n", Device.BENCH.name)
        dao.save(north, listOf(press, bench))
        dao.save(west, listOf(press.copy(gymId = "w", weights = WeightSteps(10.0, 300.0, 10.0), seat = SeatSettings())))

        // Umbenennen darf die Geräte nicht mitnehmen.
        dao.save(north.copy(name = "Nordbad", isDefault = false), emptyList())
        val (first, second) = dao.all().first()
        assertEquals(west, first.gym)
        assertEquals(WeightSteps(10.0, 300.0, 10.0), first.devices.single().weights)
        assertEquals(Gym("n", "Nordbad", isDefault = false), second.gym)
        assertEquals(setOf(press, bench), second.devices.toSet())

        dao.delete(second.gym)
        assertEquals(listOf(first), dao.all().first())
        dao.save(north, emptyList())
        assertEquals(emptyList<GymDevice>(), dao.all().first().single { it.gym.id == "n" }.devices)
        database.close()
    }
}
