package io.github.aneskuki.gymapp.backup

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.data.AppDatabase
import io.github.aneskuki.gymapp.data.FavoriteFood
import io.github.aneskuki.gymapp.data.FoodEntry
import io.github.aneskuki.gymapp.data.Gym
import io.github.aneskuki.gymapp.data.GymDevice
import io.github.aneskuki.gymapp.data.HealthReading
import io.github.aneskuki.gymapp.data.HealthSyncRow
import io.github.aneskuki.gymapp.data.HealthValue
import io.github.aneskuki.gymapp.data.IngredientRow
import io.github.aneskuki.gymapp.data.MealRow
import io.github.aneskuki.gymapp.data.MealWithIngredients
import io.github.aneskuki.gymapp.data.OwnExercise
import io.github.aneskuki.gymapp.data.OwnFood
import io.github.aneskuki.gymapp.data.Reminder
import io.github.aneskuki.gymapp.data.SavedProfile
import io.github.aneskuki.gymapp.data.SavedServing
import io.github.aneskuki.gymapp.data.WatchWorkout
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.domain.food.Serving
import io.github.aneskuki.gymapp.domain.gym.SeatSettings
import io.github.aneskuki.gymapp.domain.gym.WeightSteps
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.domain.reminder.ReminderKind
import io.github.aneskuki.gymapp.domain.training.DoneSet
import io.github.aneskuki.gymapp.domain.training.TrainedExercise
import io.github.aneskuki.gymapp.domain.training.Training
import io.github.aneskuki.gymapp.plans.PlanRepository
import io.github.aneskuki.gymapp.sampleProfile
import io.github.aneskuki.gymapp.training.TrainingRepository
import java.io.ByteArrayOutputStream
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BackupServiceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val old = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    private val new = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    private val start = Instant.parse("2026-03-02T17:00:00Z")
    private val banana = Serving("F503100", "Banane", Nutrients(79.0, 1.3, 15.9, .4), 120.0, 60.0, isPortions = true)

    /** Alles, was sich speichern lässt, auch leere Werte, Umlaute und ein laufendes Training. */
    @Before
    fun fill() = runBlocking {
        old.profileDao().save(SavedProfile(sampleProfile.copy(complaints = setOf(Complaint.entries.first()), weightKg = 80.4, proteinPerKg = 1.9), openStep = null))
        old.ownExerciseDao().save(OwnExercise("own", "Züge \"am\" Türrahmen \uD83D\uDCAA", FocusArea.BACK, Movement.PULL, Gear.MACHINE))
        old.gymDao().save(
            Gym("g", "Studio Nord", true),
            listOf(GymDevice("g", "LEG_PRESS", weights = WeightSteps(20.0, 200.0, 2.5), seat = SeatSettings()), GymDevice("g", "x", ownName = "Turm", isThere = false)),
        )
        val goal = SetGoal(3, 8, 12, 120)
        PlanRepository(old.planDao()).change(Plan("p", "Mein Plan", isActive = true, days = listOf(Workout("d", "Tag A", DayOfWeek.MONDAY, listOf(PlannedExercise("e", "own", goal)))))) { it }
        val trainings = TrainingRepository(old.trainingDao())
        trainings.start(Training("t", "Tag A", "d", "g", start, exercises = listOf(TrainedExercise("a", "own", goal, "e", listOf(DoneSet(82.5, 8, start), DoneSet(0.0, 12, start)))), note = "Lief gut"))
        trainings.end("t", start.plusSeconds(3600))
        old.foodDao().save(FoodEntry("f", LocalDate.of(2026, 3, 2), MealTime.SNACK, banana, start, isEstimate = true))
        old.foodDao().save(OwnFood("ean1", "Müsli „Hausmarke“", Nutrients(360.0, 10.0, 60.0, 8.0), 50.0, isScanned = true))
        old.foodDao().save(MealWithIngredients(MealRow("m", "Frühstück"), listOf(IngredientRow("i", "m", 0, SavedServing(banana)))))
        old.foodDao().saveFavorite(FavoriteFood("m"))
        old.healthDao().replace(
            listOf(
                HealthReading(HealthSyncRow(HealthKind.WEIGHT, start, hadHistory = true), null, null, values = listOf(HealthValue(HealthKind.WEIGHT, LocalDate.of(2026, 3, 2), 80.4, start))),
                HealthReading(HealthSyncRow(HealthKind.WORKOUT, start, hadHistory = false), null, null, workouts = listOf(WatchWorkout("w", 79, "Gehen", start, start.plusSeconds(1800), 2100.5, null, 104))),
            ),
        )
        old.healthDao().saveValues(listOf(HealthValue(HealthKind.WEIGHT, LocalDate.of(2026, 3, 2), 80.1, start.plusSeconds(60), isManual = true)))
        old.reminderDao().save(Reminder(ReminderKind.FOOD, 19 * 60, isOn = true))
        trainings.start(Training("now", "Tag A", null, null, start.plusSeconds(90_000), restEndsAt = start.plusSeconds(90_100)))
    }

    @After
    fun close() {
        old.close()
        new.close()
    }

    private fun AppDatabase.content() = runBlocking {
        listOf(
            profileDao().load(), ownExerciseDao().all().first(), gymDao().all().first(), planDao().plans().first(), planDao().workouts().first(),
            trainingDao().training("t").first(), trainingDao().running().first(), trainingDao().finished().first(), foodDao().all(),
            foodDao().ownFoods().first(), foodDao().meals().first(), foodDao().favorites().first(),
            healthDao().values().first(), healthDao().syncs().first(), healthDao().workouts().first(), reminderDao().all().first(),
        )
    }

    private fun create() = runBlocking { BackupService(context, old).create() }

    private fun restore(file: ByteArray) = runBlocking { BackupService(context, new).run { read(file).also { restore(it) } } }

    private fun problem(file: ByteArray) = assertThrows(BackupException::class.java) { restore(file) }.problem

    /** Eine heile Datei mit falschem Inhalt. */
    private fun changed(change: (JSONObject) -> Unit): ByteArray {
        val json = JSONObject(GZIPInputStream(create().inputStream()).use { it.readBytes() }.decodeToString()).also(change)
        return ByteArrayOutputStream().also { packed -> GZIPOutputStream(packed).use { it.write(json.toString().toByteArray()) } }.toByteArray()
    }

    private fun JSONObject.table(name: String) = getJSONObject("tables").getJSONObject(name)

    /** Setzt in der ersten Zeile einer Tabelle einen anderen Wert ein. */
    private fun JSONObject.put(table: String, column: String, value: Any) {
        val columns = table(table).getJSONArray("columns")
        table(table).getJSONArray("rows").getJSONArray(0).put((0 until columns.length()).first { columns.getString(it) == column }, value)
    }

    @Test
    fun `after a restore everything is as before`() {
        assertNotEquals(old.content(), new.content())
        val backup = restore(create())
        assertEquals(old.content(), new.content())
        assertEquals(listOf(1, 1, 1), listOf(backup.trainings, backup.plans, backup.gyms))
    }

    @Test
    fun `a restore replaces what was there before`() {
        runBlocking { TrainingRepository(new.trainingDao()).start(Training("other", "Weg", null, null, start)) }
        restore(create())
        assertEquals(old.content(), new.content())
        assertEquals(null, runBlocking { new.trainingDao().training("other").first() })
    }

    @Test
    fun `every table is in the file, together with the version`() {
        val json = JSONObject(GZIPInputStream(create().inputStream()).use { it.readBytes() }.decodeToString())
        assertEquals(old.openHelper.readableDatabase.version, json.getInt("database"))
        val expected = setOf("profile", "own_exercise", "gym", "gym_device", "plan", "workout", "planned_exercise", "training", "trained_exercise", "done_set", "food_entry", "own_food", "favorite_food", "meal", "ingredient", "health_value", "health_sync", "watch_workout", "reminder")
        assertEquals(expected, json.getJSONObject("tables").keys().asSequence().toSet())
    }

    @Test
    fun `a damaged file changes nothing`() {
        restore(create())
        val before = new.content()
        val file = create()
        val damaged = listOf(
            file.copyOf(file.size / 2),
            file.copyOf(file.size - 4),
            file.copyOf().also { it[file.size / 2] = (it[file.size / 2] + 1).toByte() },
            changed { it.put("profile", "goal", "NAP") },
            changed { it.put("reminder", "kind", "NAP") },
            changed { it.put("reminder", "minuteOfDay", 99_999) },
            changed { it.put("trained_exercise", "trainingId", "gone") },
            changed { it.put("done_set", "reps", JSONObject.NULL) },
            changed { it.table("gym").getJSONArray("rows").getJSONArray(0).put("one too many") },
            changed { it.getJSONObject("tables").put("sqlite_master", it.table("gym")) },
            changed { it.table("gym").getJSONArray("columns").put(0, "id`) VALUES ('x'); --") },
            changed { it.getJSONObject("tables").remove("profile") },
            changed { it.remove("tables") },
        )
        damaged.forEachIndexed { i, it -> assertEquals("Fall $i", BackupProblem.DAMAGED, problem(it)) }
        assertEquals(before, new.content())
    }

    @Test
    fun `other files and newer versions are refused`() {
        assertEquals(BackupProblem.NOT_A_BACKUP, problem(ByteArray(0)))
        assertEquals(BackupProblem.NOT_A_BACKUP, problem("Kein Backup".toByteArray()))
        assertEquals(BackupProblem.NOT_A_BACKUP, problem(changed { it.put("app", "other") }))
        assertEquals(BackupProblem.TOO_NEW, problem(changed { it.put("database", it.getInt("database") + 1) }))
    }

    @Test
    fun `a backup from an older version fits, missing columns get their default`() {
        restore(
            changed { json ->
                json.put("database", 5)
                val plan = json.table("plan")
                val place = (0 until plan.getJSONArray("columns").length()).first { plan.getJSONArray("columns").getString(it) == "isDraft" }
                plan.getJSONArray("columns").remove(place)
                plan.getJSONArray("rows").getJSONArray(0).remove(place)
            },
        )
        assertEquals(old.content(), new.content())
    }
}
