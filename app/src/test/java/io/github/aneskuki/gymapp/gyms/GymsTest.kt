package io.github.aneskuki.gymapp.gyms

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import io.github.aneskuki.gymapp.FinishedOnboarding
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class GymsTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun openGyms() {
        compose.waitForText("Verlauf")
        compose.onNodeWithTag("tab_training").performClick()
        compose.onNodeWithText("Studios und Geräte").performClick()
        compose.waitForText("Leg dein Studio an, damit die App weiß, welche Geräte und Gewichte es dort gibt.")
    }

    private fun click(text: String) = compose.onNodeWithText(text).performClick()

    private fun field(label: String) = compose.onNode(hasSetTextAction() and hasContentDescription(label))

    private fun box(label: String) = compose.onNode(isToggleable() and hasContentDescription(label))

    private fun assertHeading(text: String) {
        compose.onNode(isHeading() and hasText(text)).assertIsDisplayed()
    }

    private fun addGym(name: String) {
        click("Studio hinzufügen")
        field("Name").performTextReplacement(name)
    }

    @Test
    fun `a gym comes from the template, and a device can be removed`() {
        addGym("Studio Nord")
        click("Vorlage „Typisches Studio“ laden")
        compose.waitForText("26 Geräte")
        compose.onNodeWithText("Vorlage „Typisches Studio“ laden").assertDoesNotExist()

        box("Beinpresse").assertIsOn().performClick()
        compose.waitForText("25 Geräte")
        compose.onNode(isToggleable() and hasText("Beinpresse")).assertIsOff()
        click("Fertig")

        compose.waitForText("Studio Nord")
        compose.onNodeWithText("25 Geräte").assertIsDisplayed()
        compose.onNodeWithText("Standard").assertIsDisplayed()
    }

    @Test
    fun `the template comes back after an accidental tap and keeps what was set`() {
        addGym("Studio Nord")
        click("Beinpresse")
        compose.waitForText("5 bis 200 kg in 5er-Schritten")
        compose.onNodeWithText("Vorlage „Typisches Studio“ laden").assertDoesNotExist()
        click("Beinpresse")
        field("Größtes Gewicht").performTextReplacement("250")
        click("Speichern")
        compose.waitForText("5 bis 250 kg in 5er-Schritten")

        box("Beinpresse").performClick()
        compose.waitForText("Vorlage „Typisches Studio“ laden")
        click("Vorlage „Typisches Studio“ laden")
        compose.waitForText("26 Geräte")
        compose.onNodeWithText("5 bis 250 kg in 5er-Schritten").assertIsDisplayed()
    }

    @Test
    fun `two gyms keep their own weights and seat settings`() {
        addGym("Studio Nord")
        click("Beinpresse")
        compose.waitForText("5 bis 200 kg in 5er-Schritten")
        click("Beinpresse")
        assertHeading("Beinpresse")
        field("Größtes Gewicht").performTextReplacement("250")
        field("Schritt").performTextReplacement("2,5")
        repeat(4) { compose.onNodeWithContentDescription("Sitzhöhe höher").performScrollTo().performClick() }
        compose.onNodeWithContentDescription("Polster höher").performScrollTo().performClick()
        click("Speichern")
        compose.waitForText("5 bis 250 kg in 2,5er-Schritten")
        click("Fertig")
        compose.waitForText("1 Gerät")

        addGym("Studio West")
        click("Beinpresse")
        compose.waitForText("5 bis 200 kg in 5er-Schritten")
        click("Fertig")
        compose.waitForText("Studio West")

        click("Studio Nord")
        compose.waitForText("5 bis 250 kg in 2,5er-Schritten")
        click("Beinpresse")
        compose.onNodeWithText("4").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("1").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Nicht eingestellt").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `weights have to fit together`() {
        addGym("Studio Nord")
        click("Beinpresse")
        compose.waitForText("5 bis 200 kg in 5er-Schritten")
        click("Beinpresse")
        field("Kleinstes Gewicht").performTextReplacement("50")
        field("Größtes Gewicht").performTextReplacement("40")
        field("Schritt").performTextReplacement("0")
        click("Speichern")

        assertHeading("Beinpresse")
        compose.onNodeWithText("Gib ein Gewicht zwischen 50 und 1000 kg ein.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Gib ein Gewicht zwischen 0,25 und 1000 kg ein.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `an own device can be added, unchecked and deleted`() {
        addGym("Studio Nord")
        click("Eigenes Gerät hinzufügen")
        click("Speichern")
        compose.onNodeWithText("Gib einen Namen ein.").assertIsDisplayed()
        field("Name").performTextReplacement("Zugturm")
        click("Speichern")
        compose.waitForText("Zugturm")
        compose.onNodeWithText("Vorlage „Typisches Studio“ laden").assertIsDisplayed()

        box("Zugturm").performClick()
        compose.waitForText("0 Geräte")
        click("Zugturm")
        click("Löschen")
        click("Wirklich löschen?")
        compose.waitFor { compose.onAllNodesWithText("Zugturm").fetchSemanticsNodes().isEmpty() }
        assertHeading("Studio")
    }

    @Test
    fun `an empty name keeps the old one, and a gym can be deleted`() {
        addGym("Studio Nord")
        click("Fertig")
        compose.waitForText("Studio Nord")

        click("Studio Nord")
        field("Name").performTextReplacement("S")
        field("Name").performTextReplacement("")
        click("Fertig")
        compose.waitForText("Studio Nord")

        click("Studio Nord")
        field("Name").assertTextContains("Studio Nord")
        click("Löschen")
        click("Wirklich löschen?")
        compose.waitForText("Leg dein Studio an, damit die App weiß, welche Geräte und Gewichte es dort gibt.")
        compose.onNodeWithText("Studio Nord").assertDoesNotExist()
    }
}
