package io.github.aneskuki.gymapp.health

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.FinishedOnboarding
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.data.SavedProfile
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.domain.training.Training
import io.github.aneskuki.gymapp.onboarding.Measured
import io.github.aneskuki.gymapp.sampleProfile
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import io.github.aneskuki.gymapp.waitUntilSaved
import java.time.Instant
import java.time.LocalDate
import java.util.TimeZone
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class BodyPagesTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<GymApplication>()

    // Die Nachbauten rechnen in UTC. So liegt Mitternacht immer in der Vergangenheit und trotzdem am heutigen Tag.
    private val usualZone = TimeZone.getDefault().also { TimeZone.setDefault(TimeZone.getTimeZone("UTC")) }
    private val today = LocalDate.now()
    private var scenario: ActivityScenario<MainActivity>? = null

    private fun open(client: HealthConnectClient?) {
        app.healthConnect = { client }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.waitForText("Protein")
    }

    private fun shows(text: String) = compose.waitFor { compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    @After
    fun closeApp() {
        scenario?.close()
        TimeZone.setDefault(usualZone)
    }

    @Test
    fun `today shows what the watch measured and leads to its trend`() {
        val samsung = FakeSamsung().apply { steps = mapOf(today to 9000L) }
        runBlocking {
            samsung.insertRecords(listOf<Record>(steps("${today}T00:00:00Z", "${today}T00:00:01Z", 10), sleep("${today.minusDays(1)}T16:15:00Z", "${today}T00:00:00Z"), weight("${today}T00:00:00Z", 80.4)))
        }
        open(samsung)

        shows("9.000")
        shows("7 h 45 min")
        shows("80,4 kg")
        compose.onNodeWithText("Samsung Health verbinden").assertDoesNotExist()
        compose.onNodeWithText("Schlaf").performScrollTo().performClick()
        shows("Niedrigster")
    }

    @Test
    fun `today says so when access was taken away`() {
        val samsung = FakeSamsung()
        runBlocking { samsung.insertRecords(listOf(weight("${today}T00:00:00Z", 80.4))) }
        app.healthConnect = { samsung }
        runBlocking { app.health.sync() }
        samsung.allow(emptySet())
        open(samsung)

        shows("Zugriff wieder erlauben")
        shows("80,4 kg")
        compose.onNodeWithText("Zugriff wieder erlauben").performScrollTo().performClick()
        shows("Zuletzt aktualisiert")
    }

    @Test
    fun `a weight goes in by hand, changes the targets only when confirmed, and can be deleted`() {
        open(null)
        compose.onNodeWithText("Gewicht").performScrollTo().performClick()
        shows("Noch kein Gewicht")
        compose.onNodeWithText("Gewicht eintragen").performClick()
        compose.waitForText("Speichern")
        compose.onNode(hasSetTextAction()).performTextReplacement("20")
        compose.onNodeWithText("Speichern").performClick()
        assertEquals(emptyMap<HealthKind, Any>(), runBlocking { app.health.values.first() })
        compose.onNode(hasSetTextAction()).performTextReplacement("82,4")
        compose.onNodeWithText("Speichern").performClick()
        shows("Tagesziele prüfen")
        assertEquals(82.4, runBlocking { app.health.values.first() }.getValue(HealthKind.WEIGHT).single().value, .0)

        compose.onNodeWithText("Tagesziele prüfen").performScrollTo().performClick()
        compose.waitForText("Übernehmen")
        assertEquals(80.0, runBlocking { app.database.profileDao().load() }?.profile?.weightKg)
        compose.onNodeWithText("Übernehmen").performScrollTo().performClick()
        compose.waitUntilSaved(SavedProfile(sampleProfile.copy(weightKg = 82.4), openStep = null))
        compose.onNodeWithContentDescription("Zurück").performClick()

        shows("7-Tage-Schnitt")
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Von Hand", substring = true))
        compose.onNodeWithText("Von Hand", substring = true).performClick()
        compose.waitForText("Eintrag ändern")
        compose.onNodeWithText("Löschen").performClick()
        compose.onNodeWithText("Wirklich löschen?").performClick()
        shows("Noch kein Gewicht")
    }

    @Test
    fun `a walk gets its own page and does not count as a training`() {
        val samsung = FakeSamsung()
        val from = "${today}T00:00:00Z"
        val to = "${today}T00:00:01Z"
        runBlocking { samsung.insertRecords(listOf<Record>(workout(from, to, ExerciseSessionRecord.EXERCISE_TYPE_WALKING), distance(from, to, 5500.0))) }
        open(samsung)
        compose.onNodeWithTag("tab_progress").performClick()
        val day = hasContentDescription("Gehen", substring = true)
        compose.waitFor { compose.onAllNodes(day).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasContentDescription("1 von 4 Trainings", substring = true)).fetchSemanticsNodes().let { assertEquals(0, it.size) }
        compose.onNode(day).performScrollTo().performClick()
        shows("5,5 km")
    }

    @Test
    fun `a training that the watch recorded too is there only once`() {
        val at = Instant.parse("${today.minusDays(1)}T10:00:00Z")
        runBlocking {
            app.trainings.start(Training("t", "Drücken", null, null, at))
            app.trainings.end("t", at.plusSeconds(3600))
        }
        val samsung = FakeSamsung()
        runBlocking { samsung.insertRecords(listOf(workout("${today.minusDays(1)}T10:05:00Z", "${today.minusDays(1)}T11:10:00Z", ExerciseSessionRecord.EXERCISE_TYPE_WEIGHTLIFTING))) }
        open(samsung)
        compose.onNodeWithTag("tab_progress").performClick()
        val day = hasContentDescription("Drücken", substring = true)
        compose.waitFor { runBlocking { app.health.workouts.first() }.size == 1 && compose.onAllNodes(day).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(0, compose.onAllNodes(hasContentDescription("Krafttraining", substring = true)).fetchSemanticsNodes().size)
        compose.onNode(day).performScrollTo().performClick()
        shows("Von der Uhr aufgezeichnet")
        compose.onNodeWithText("Workouts der Uhr").assertDoesNotExist()
    }

    @Test
    fun `only clear differences lead to a suggestion`() {
        assertEquals(emptyList<Any>(), Measured(weightKg = 80.6, restingKcal = null).suggestions(sampleProfile))
        assertEquals(listOf(78.5), Measured(weightKg = 78.5, restingKcal = null).suggestions(sampleProfile).map { it.weightKg })
    }
}
