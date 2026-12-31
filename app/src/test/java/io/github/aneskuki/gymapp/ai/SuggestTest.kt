package io.github.aneskuki.gymapp.ai

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.FinishedOnboarding
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.data.Gym
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.targets.dailyTargets
import io.github.aneskuki.gymapp.net.FakeHttp
import io.github.aneskuki.gymapp.profileDao
import io.github.aneskuki.gymapp.sampleProfile
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import java.time.DayOfWeek
import java.time.Year
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONException
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val BENCH = "Barbell_Bench_Press_-_Medium_Grip"
private const val SQUAT = "Barbell_Squat"

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class SuggestTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val keyStore = TestKeyStore(TEST_KEY)

    @get:Rule(order = 2)
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<GymApplication>()
    private val http = FakeHttp()
    private val now = dailyTargets(sampleProfile, Year.now().value)
    private lateinit var scenario: ActivityScenario<MainActivity>

    private fun plans() = runBlocking { app.plans.plans.first() }

    private fun answer(exercise: String, kcal: Int) = geminiAnswer(
        """{"reasons":["Dein Bankdrücken steht seit vier Wochen."],"kcal":$kcal,"protein_grams":160,"plan":{"name":"Mehr Kraft","days":[
        {"name":"Drücken","weekday":1,"exercises":[{"id":"$exercise","sets":4,"min_reps":5,"max_reps":7,"rest_seconds":150}]}]}}""",
    )

    @Before
    fun openSuggestion() {
        app.http = http
        app.healthConnect = { null }
        runBlocking {
            app.database.gymDao().save(Gym("g", "Geheimes Studio", isDefault = true))
            app.plans.change(Plan("old", "Alter Plan", isActive = true, days = listOf(Workout("w", "Tag A", DayOfWeek.MONDAY, listOf(PlannedExercise("1", BENCH), PlannedExercise("2", SQUAT)))))) { it }
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.waitForText("Verlauf")
        compose.onNodeWithTag("tab_training").performClick()
        compose.waitForText("Pläne und Workouts")
        tap("Pläne und Workouts")
        compose.waitForText("KI-Vorschlag holen")
        tap("KI-Vorschlag holen")
        compose.waitForText("Vorschlag holen")
    }

    @After
    fun closeApp() = scenario.close()

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun ask() = compose.onNodeWithText("Vorschlag holen").performClick()

    @Test
    fun `a suggestion is shown old against new and taken over only after a tap`() {
        http.next = answer(BENCH, now.kcal + 100)
        // Der Text entsteht im Hintergrund, vorher bewirkt der Knopf nichts.
        compose.waitFor {
            if (http.requests.isEmpty()) ask()
            http.requests.isNotEmpty()
        }
        compose.waitForText("Dein Bankdrücken steht seit vier Wochen.")
        compose.waitForText("4 × 5–7, 150 s Pause statt 3 × 8–12, 90 s Pause")
        compose.waitForText("Fällt weg")
        assertEquals(1, http.requests.size)

        val body = checkNotNull(http.requests.single().body)
        assertEquals("gemini-helium", JSONObject(body).getString("model"))
        assertFalse(JSONObject(body).getBoolean("store"))
        assertFalse("Geheimes Studio" in body)
        assertTrue(BENCH in body)
        assertEquals(listOf("Alter Plan"), plans().map { it.name })
        assertEquals(sampleProfile, runBlocking { profileDao.load() }?.profile)

        // Das Protein soll bleiben, wie es ist.
        compose.onNode(isToggleable() and hasText("Protein pro Tag")).performScrollTo().performClick()
        compose.onNodeWithText("Übernehmen").performClick()
        compose.waitFor { plans().size == 2 }
        assertEquals(mapOf("Alter Plan" to false, "Mehr Kraft" to true), plans().associate { it.name to it.isActive })
        assertEquals(SetGoal(4, 5, 7, 150), plans().single { it.isActive }.days.single().exercises.single().goal)
        compose.waitFor { runBlocking { profileDao.load() }?.profile?.kcalCorrection == 100 }
        assertNull(runBlocking { profileDao.load() }?.profile?.proteinPerKg)
    }

    @Test
    fun `an unusable suggestion says why and changes nothing`() {
        http.next = answer("Made_Up", now.kcal + 2000)
        compose.waitFor {
            if (http.requests.isEmpty()) ask()
            http.requests.isNotEmpty()
        }
        compose.waitForText("Der vorgeschlagene Plan enthält eine Übung, die es hier nicht gibt.", substring = true)
        compose.waitForText("Das vorgeschlagene Kalorienziel liegt zu weit weg", substring = true)
        compose.onNodeWithText("Verwerfen").performClick()
        compose.waitForText("Vorschlag holen")
        assertEquals(listOf("Alter Plan"), plans().map { it.name })
        assertEquals(sampleProfile, runBlocking { profileDao.load() }?.profile)
    }

    @Test
    fun `without internet it says so, and the whole text can be read before`() {
        tap("Text ansehen")
        compose.waitForText("- Ziel: Muskelaufbau")
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.waitForText("Vorschlag holen")
        compose.waitFor {
            if (http.requests.isEmpty()) ask()
            http.requests.isNotEmpty()
        }
        compose.waitForText("Google ist gerade nicht erreichbar.", substring = true)
    }

    @Test
    fun `broken answers are never read as a suggestion`() {
        listOf("", "{}", """{"reasons":["x"],"plan":{}}""", """{"reasons":["x"],"plan":{"name":" ","days":[]}}""", """{"reasons":["x"],"kcal":"viel"}""", """{"reasons":["x"],"plan":{"name":"P","days":[{"na""")
            .forEach { assertThrows(it, JSONException::class.java) { readProposal(it) } }
        assertEquals(null, readProposal("""{"reasons":["x"],"kcal":null}""").kcal)
    }
}
