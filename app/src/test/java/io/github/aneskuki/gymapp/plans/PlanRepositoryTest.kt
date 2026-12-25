package io.github.aneskuki.gymapp.plans

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.data.AppDatabase
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import java.time.DayOfWeek
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlanRepositoryTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).build()
    private val repository = PlanRepository(database.planDao())

    private val bench = PlannedExercise("e1", "bench", SetGoal(sets = 4, minReps = 6, maxReps = 8, restSeconds = 150))
    private val row = PlannedExercise("e2", "row")
    private val upper = Workout("d1", "Oberkörper", DayOfWeek.MONDAY, listOf(bench, row))
    private val lower = Workout("d2", "Unterkörper", DayOfWeek.WEDNESDAY, listOf(PlannedExercise("e3", "squat")))
    private val arms = Workout("d3", "Arme", exercises = listOf(PlannedExercise("e4", "curl")))
    private val plan = Plan("p", "Kraftplan", isActive = true, days = listOf(upper, lower, arms))

    private fun plans() = runBlocking { repository.plans.first() }

    private fun workouts() = runBlocking { repository.workouts.first() }

    private fun save(plan: Plan) = runBlocking { repository.change(plan) { it } }

    @After
    fun close() = database.close()

    @Test
    fun `a plan comes back exactly as it was saved`() {
        save(plan)
        assertEquals(listOf(plan), plans())
    }

    @Test
    fun `changing a copy leaves the original alone`() {
        save(plan)
        runBlocking { repository.copy("p", "Kopie") }
        val copy = plans().single { it.name == "Kopie" }
        assertFalse(copy.isActive)
        assertEquals(3, copy.days.size)

        runBlocking {
            repository.change(copy.days.first(), copy) { it.copy(name = "Push", exercises = it.exercises.drop(1)) }
            repository.deleteWorkout(copy.days.last().id)
        }

        assertEquals(listOf("Push", "Unterkörper"), plans().single { it.name == "Kopie" }.days.map { it.name })
        assertEquals(plan, plans().single { it.id == "p" })
    }

    @Test
    fun `only one plan is active`() {
        save(plan)
        save(Plan("q", "Ganzkörper", isActive = true))
        assertEquals(listOf("Ganzkörper" to true, "Kraftplan" to false), plans().map { it.name to it.isActive })
    }

    @Test
    fun `a suggestion stays a draft until it is taken`() {
        save(plan)
        save(Plan("d", "Vorschlag", days = listOf(Workout("d9", "Beine", exercises = listOf(PlannedExercise("e9", "squat")))), isDraft = true))
        assertEquals(listOf("d" to true, "p" to false), plans().map { it.id to it.isDraft })

        runBlocking {
            repository.swap("e9", "leg press")
            repository.change(plans().first()) { it.copy(isDraft = false, isActive = true) }
        }
        assertEquals(listOf("d" to true, "p" to false), plans().map { it.id to it.isActive })
        assertEquals("leg press", plans().first().days.single().exercises.single().exerciseId)
    }

    @Test
    fun `quick changes build on each other, even from an old state of the page`() {
        runBlocking {
            repository.change(upper, plan) { day -> day.copy(exercises = day.exercises + PlannedExercise("e5", "fly")) }
            repository.change(upper, plan) { it.copy(name = "Push", exercises = it.exercises.reversed()) }
        }
        val day = plans().single().days.first()
        assertEquals("Push", day.name)
        assertEquals(listOf("e5", "e2", "e1"), day.exercises.map { it.id })
    }

    @Test
    fun `workouts without a plan stay on their own`() {
        save(plan)
        runBlocking { repository.change(Workout("w", "Hotel"), plan = null) { it.copy(exercises = listOf(PlannedExercise("e6", "dip"))) } }

        assertEquals(listOf(Workout("w", "Hotel", exercises = listOf(PlannedExercise("e6", "dip")))), workouts())
        assertEquals(listOf(plan), plans())

        runBlocking { repository.deletePlan("p") }
        assertTrue(plans().isEmpty())
        assertEquals("w", workouts().single().id)
        runBlocking { repository.deleteWorkout("w") }
        assertTrue(workouts().isEmpty())
    }
}
