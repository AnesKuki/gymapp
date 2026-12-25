package io.github.aneskuki.gymapp.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import io.github.aneskuki.gymapp.FinishedOnboarding
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.data.SavedProfile
import io.github.aneskuki.gymapp.profileDao
import io.github.aneskuki.gymapp.sampleProfile
import io.github.aneskuki.gymapp.waitForText
import io.github.aneskuki.gymapp.waitUntilSaved
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class ProfileScreenTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun openProfile() {
        compose.waitForText("Verlauf")
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        compose.onNodeWithText("Profil und Ziele").performClick()
    }

    private fun open(row: String) = compose.onNodeWithText(row).performScrollTo().performClick()

    private fun typeHeight(text: String) = compose.onNode(hasSetTextAction() and hasContentDescription("Größe")).performTextReplacement(text)

    private fun saved() = runBlocking { profileDao.load() }

    @Test
    fun `shows every answer`() {
        listOf("Muskelaufbau", "180 cm, 80 kg", "84 kg", "4 Tage, 60 min", "Fitnessstudio", "8 h").forEach {
            compose.onNodeWithText(it).assertExists()
        }
    }

    @Test
    fun `a changed answer is shown and saved`() {
        open("Über dich")
        typeHeight("205")
        compose.onNodeWithText("Speichern").performClick()

        compose.onNodeWithText("205 cm, 80 kg").assertIsDisplayed()
        compose.waitUntilSaved(SavedProfile(sampleProfile.copy(heightCm = 205), openStep = null))
    }

    @Test
    fun `a wrong value is not saved`() {
        open("Über dich")
        typeHeight("18")
        compose.onNodeWithText("Speichern").performClick()

        compose.onNodeWithText("Gib eine Größe zwischen 120 und 230 cm ein.").assertIsDisplayed()
        assertEquals(sampleProfile, saved()?.profile)
    }

    @Test
    fun `leaving without saving changes nothing`() {
        open("Über dich")
        typeHeight("205")
        compose.onNodeWithContentDescription("Zurück").performClick()

        compose.onNodeWithText("180 cm, 80 kg").assertIsDisplayed()
    }
}
