package io.github.aneskuki.gymapp.onboarding

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.FinishedOnboarding
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.domain.plan.suggestPlan
import io.github.aneskuki.gymapp.domain.profile.Equipment
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.sampleProfile
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class PlanSuggestionTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val app = ApplicationProvider.getApplicationContext<GymApplication>()

    private fun plans() = runBlocking { app.plans.plans.first() }

    private fun scrollAndClick(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun openSuggestion() {
        compose.waitForText("Verlauf")
        compose.onNodeWithTag("tab_training").performClick()
        compose.waitForText("892")
        compose.onNodeWithText("Pläne und Workouts").performClick()
        compose.waitForText("Plan vorschlagen lassen")
        scrollAndClick("Plan vorschlagen lassen")
        compose.waitForText("Oberkörper A")
    }

    @Test
    fun `the suggestion can be changed before it becomes the active plan`() {
        openSuggestion()
        val before = plans().single()
        assertEquals(listOf("Oberkörper A", "Unterkörper A", "Oberkörper B", "Unterkörper B"), before.days.map { it.name })
        assertEquals(true to false, before.isDraft to before.isActive)

        scrollAndClick("Oberkörper A")
        compose.waitForText("Wochentag")
        compose.onNodeWithText("Bankdrücken", substring = true).performScrollTo().performClick()
        compose.waitForText("Aus dem Workout entfernen")
        scrollAndClick("Aus dem Workout entfernen")
        scrollAndClick("Wirklich entfernen?")
        compose.waitFor { plans().single().days.first().exercises.size == before.days.first().exercises.size - 1 }
        compose.waitForText("Wochentag")
        compose.onNodeWithContentDescription("Zurück").performScrollTo().performClick()

        compose.waitForText("Plan übernehmen")
        compose.onNodeWithText("Plan übernehmen").performClick()
        compose.waitFor { plans().single().let { it.isActive && !it.isDraft } }
        compose.waitForText("Aktiv")
    }

    @Test
    fun `a discarded suggestion leaves nothing behind`() {
        openSuggestion()
        compose.onNodeWithText("Vorschlag verwerfen").performClick()
        compose.waitForText("Wirklich verwerfen?")
        compose.onNodeWithText("Wirklich verwerfen?").performClick()
        compose.waitFor { plans().isEmpty() }
        compose.waitForText("Noch kein Plan")
    }

    @Test
    fun `every suggested exercise is in the catalog`() {
        val known = runBlocking { app.exercises.exercises.first() }.map { it.id }.toSet()
        val equipment = listOf(emptySet(), Equipment.entries.toSet()) + Equipment.entries.map { setOf(it) }
        val suggested = equipment.flatMap { devices ->
            Profile.TRAINING_DAYS.flatMap { days -> suggestPlan(sampleProfile.copy(equipment = devices, trainingDays = days, sessionMinutes = 90)).days }
        }
        assertEquals(emptyList<String>(), suggested.flatMap { it.exercises }.map { it.exerciseId }.distinct().filterNot { it in known })
    }
}
