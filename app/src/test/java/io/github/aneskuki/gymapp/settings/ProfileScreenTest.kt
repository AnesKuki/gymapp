package io.github.aneskuki.gymapp.settings

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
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
import java.text.NumberFormat
import java.time.Year
import java.util.Locale
import kotlin.math.roundToInt

private val German = NumberFormat.getNumberInstance(Locale.GERMANY)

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
        listOf("Muskelaufbau", "Weiblich, 1996, 180 cm", "80 kg", "84 kg", "4 Tage, 60 min", "Fitnessstudio", "8 h").forEach {
            compose.onNodeWithText(it).assertExists()
        }
    }

    @Test
    fun `a changed answer is shown and saved`() {
        open("Über dich")
        typeHeight("205")
        compose.onNodeWithText("Speichern").performClick()

        compose.onNodeWithText("Weiblich, 1996, 205 cm").assertIsDisplayed()
        compose.waitUntilSaved(SavedProfile(sampleProfile.copy(heightCm = 205), openStep = null))
    }

    // Der zweite Tipp darf weder die wegschiebende Seite noch die hereinkommende Leiste treffen.
    @Test
    fun `a double tap on save goes back only one page`() {
        open("Über dich")

        compose.onNodeWithText("Speichern").performTouchInput { doubleClick(centerRight - Offset(20f, 0f), delayMillis = 60) }

        compose.onNode(isHeading() and hasText("Profil und Ziele")).assertIsDisplayed()
    }

    @Test
    fun `the targets explain themselves and follow the profile`() {
        val age = Year.now().value - 1996
        val resting = 800 + 1125 - 5 * age - 161
        val kcal = (resting * 1.55 * 1.1).roundToInt()
        compose.onNodeWithText(German.format(kcal)).assertExists()

        open("Kalorien")
        listOf("Deine Tagesziele", German.format(kcal), "144 g", "${German.format(resting)} kcal", "× 1,55", "+ 10 %", "1,8 g pro kg").forEach {
            compose.onNodeWithText(it).assertExists()
        }
        compose.onNodeWithText("Für dein Gewicht von 80 kg").assertExists()
        compose.onNodeWithText("Das sind Schätzwerte und kein medizinischer Rat.").assertExists()
        compose.onNodeWithContentDescription("Zurück").performClick()

        open("Ziel")
        compose.onNodeWithText("Fitness").performClick()
        compose.onNodeWithText("Speichern").performClick()
        compose.onNodeWithText("112 g").assertExists()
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

        compose.onNodeWithText("Weiblich, 1996, 180 cm").assertIsDisplayed()
    }
}
