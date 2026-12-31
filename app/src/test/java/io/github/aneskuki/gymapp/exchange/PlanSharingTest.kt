package io.github.aneskuki.gymapp.exchange

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.AppLink
import io.github.aneskuki.gymapp.FinishedOnboarding
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.data.Gym
import io.github.aneskuki.gymapp.data.GymDevice
import io.github.aneskuki.gymapp.data.OwnExercise
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.nutrition.BarcodeScanner
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import java.io.ByteArrayInputStream
import java.time.DayOfWeek
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class PlanSharingTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<GymApplication>().apply { healthConnect = { null } }
    private var scenario: ActivityScenario<MainActivity>? = null
    private val tower = OwnExercise("own-1", "Zugturm", FocusArea.BACK, Movement.PULL, Gear.OTHER)
    private val plan = Plan("p", "Kraftplan", days = listOf(Workout("a", "Tag A", DayOfWeek.MONDAY, listOf(PlannedExercise("1", "Barbell_Bench_Press_-_Medium_Grip"), PlannedExercise("2", "own-1")))))

    private fun plans() = runBlocking { app.plans.plans.first() }

    private fun openGet() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.waitForText("Verlauf")
        compose.onNodeWithTag("tab_training").performClick()
        compose.waitForText("Pläne und Workouts")
        compose.onNodeWithText("Pläne und Workouts").performScrollTo().performClick()
        compose.waitForText("Plan von Freunden holen")
        compose.onNodeWithText("Plan von Freunden holen").performScrollTo().performClick()
        compose.waitForText("QR-Code scannen")
    }

    @After
    fun closeApp() {
        scenario?.close()
    }

    @Test
    fun `a scanned plan replaces what is missing here and brings its own exercises`() {
        // Hier gibt es nur Kurzhanteln und eine Bank.
        runBlocking { app.database.gymDao().save(Gym("g", "Nord", isDefault = true), listOf(Device.DUMBBELLS, Device.BENCH).map { GymDevice("g", it.name) }) }
        app.qrScanner = BarcodeScanner { PlanFormat.writeQr(plan, listOf(tower)) }
        openGet()
        compose.onNodeWithText("QR-Code scannen").performClick()

        compose.waitForText("Kraftplan")
        compose.waitForText("Zugturm", substring = true)
        compose.waitForText("In Nord fehlt: Langhantel.", substring = true)
        assertEquals(emptyList<Plan>(), plans())
        compose.onNodeWithText("Plan übernehmen").performClick()

        compose.waitFor { plans().isNotEmpty() }
        val taken = plans().single()
        assertEquals("Kraftplan" to true, taken.name to taken.isActive)
        val (press, own) = taken.days.single().exercises.map { it.exerciseId }
        assertEquals("own-1", own)
        assertEquals(false, press == "Barbell_Bench_Press_-_Medium_Grip")
        compose.waitFor { runBlocking { app.database.ownExerciseDao().all().first() } == listOf(tower) }
    }

    @Test
    fun `a wrong code says so and changes nothing`() {
        app.qrScanner = BarcodeScanner { "https://example.org" }
        openGet()
        compose.onNodeWithText("QR-Code scannen").performClick()
        compose.waitForText("Das ist kein Plan aus dieser App.")
        assertEquals(emptyList<Plan>(), plans())
    }

    @Test
    fun `a file tapped in another app opens the plan`() {
        val file = Uri.parse("content://chat/plan.json")
        shadowOf(app.contentResolver).registerInputStream(file, ByteArrayInputStream(PlanFormat.write(plan, listOf(tower)).toByteArray()))
        Robolectric.buildActivity(OpenPlan, Intent(Intent.ACTION_VIEW, file)).create()
        val next = shadowOf(app).nextStartedActivity
        assertEquals(AppLink(AppLink.Page.PLAN_FILE, file), AppLink.of(next))

        scenario = ActivityScenario.launch(next)
        compose.waitFor { compose.onAllNodes(isHeading() and hasText("Kraftplan")).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `a path to a file is never opened for another app`() {
        Robolectric.buildActivity(OpenPlan, Intent(Intent.ACTION_VIEW, Uri.parse("file:///data/data/io.github.aneskuki.gymapp/databases/gym.db"))).create()
        assertNull(shadowOf(app).nextStartedActivity)
    }

    @Test
    fun `an own plan shows its code and goes out as a file`() {
        runBlocking {
            app.exercises.save(tower)
            app.plans.change(plan) { it }
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.waitForText("Verlauf")
        compose.onNodeWithTag("tab_training").performClick()
        compose.waitForText("Pläne und Workouts")
        compose.onNodeWithText("Pläne und Workouts").performScrollTo().performClick()
        compose.waitForText("Kraftplan")
        compose.onNodeWithText("Kraftplan").performScrollTo().performClick()
        compose.waitForText("Plan teilen")
        compose.onNodeWithText("Plan teilen").performScrollTo().performClick()
        compose.waitForText("Als Datei schicken")
        compose.onNodeWithContentDescription("QR-Code mit dem Plan").assertExists()
    }

    private companion object {
        val OpenPlan = io.github.aneskuki.gymapp.OpenPlanActivity::class.java
    }
}
