package io.github.aneskuki.gymapp.exercises

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import io.github.aneskuki.gymapp.FinishedOnboarding
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.waitForText
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class ExercisesTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun openExercises() {
        compose.waitForText("Verlauf")
        compose.onNodeWithTag("tab_training").performClick()
        compose.waitForText("892")
        compose.onNodeWithText("Übungen").performClick()
        compose.waitForText("Gängige")
    }

    private fun field(label: String) = compose.onNode(hasSetTextAction() and hasContentDescription(label))

    private fun assertHeading(text: String) {
        compose.onNode(isHeading() and hasText(text)).assertIsDisplayed()
    }

    private fun back() = compose.onNodeWithContentDescription("Zurück").performClick()

    @Test
    fun `searching works in both languages and can be cleared`() {
        field("Suche").performTextInput("Bankdrücken")
        compose.onNodeWithText("Bankdrücken mit Kurzhanteln").assertIsDisplayed()
        compose.onNodeWithText("Gängige").assertDoesNotExist()

        field("Suche").performTextReplacement("bench press")
        compose.onNodeWithText("Bankdrücken mit Kurzhanteln").assertIsDisplayed()

        compose.onNodeWithContentDescription("Suche leeren").performClick()
        compose.onNodeWithText("Gängige").assertIsDisplayed()
    }

    @Test
    fun `an exercise shows its details, and the search is still there afterwards`() {
        field("Suche").performTextInput("latziehen")
        compose.onNodeWithText("Latzug").performClick()

        assertHeading("Latzug")
        listOf("Latissimus", "Bizeps, Mittlerer Rücken, Schultern", "Kabel", "Wide-Grip Lat Pulldown").forEach {
            compose.onNodeWithText(it).assertIsDisplayed()
        }

        back()
        field("Suche").assertTextContains("latziehen")
        compose.onNodeWithText("Latzug").assertIsDisplayed()
    }

    @Test
    fun `filters by muscle and gear`() {
        compose.onNodeWithText("Alle Muskeln").performClick()
        compose.onNodeWithText("Brust").performClick()
        compose.onNodeWithText("Bankdrücken").assertIsDisplayed()
        compose.onNodeWithText("Rücken").assertDoesNotExist()

        compose.onNodeWithText("Alle Geräte").performClick()
        compose.onNodeWithText("Kurzhanteln").performClick()
        compose.onNodeWithText("Bankdrücken").assertDoesNotExist()
        compose.onNodeWithText("Bankdrücken mit Kurzhanteln").assertIsDisplayed()
    }

    @Test
    fun `the list makes room while the filter opens`() {
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Alle Geräte").performClick()
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            val lastOption = compose.onAllNodesWithText("Sonstiges").fetchSemanticsNodes().firstOrNull() ?: return@repeat
            val list = compose.onNodeWithText("Gängige").fetchSemanticsNode()
            assertTrue("Bild $it", lastOption.boundsInRoot.bottom <= list.boundsInRoot.top)
        }
        compose.onNodeWithText("Sonstiges").assertIsDisplayed()
    }

    @Test
    fun `an own exercise can be added, renamed and deleted`() {
        field("Suche").performTextInput("Zugturm")
        compose.onNodeWithText("Nichts gefunden. Such nach etwas anderem oder leg die Übung selbst an.").assertIsDisplayed()
        compose.onNodeWithText("Eigene Übung anlegen").performClick()
        field("Name").assertTextContains("Zugturm")

        compose.onNodeWithText("Speichern").performClick()
        assertHeading("Eigene Übung")
        listOf("Rücken", "Ziehen", "Maschine").forEach { compose.onNodeWithText(it).performScrollTo().performClick() }
        compose.onNodeWithText("Speichern").performClick()
        compose.waitForText("Rücken, Maschine")

        compose.onNodeWithText("Rücken, Maschine").performClick()
        field("Name").performTextReplacement("Zugturm eng")
        compose.onNodeWithText("Speichern").performClick()
        compose.waitForText("Zugturm eng")

        compose.onNodeWithText("Zugturm eng").performClick()
        compose.onNodeWithText("Löschen").performClick()
        compose.onNodeWithText("Wirklich löschen?").performClick()
        compose.waitForText("Nichts gefunden. Such nach etwas anderem oder leg die Übung selbst an.")
    }

    @Test
    fun `an own exercise needs a name and every choice`() {
        compose.onNodeWithText("Eigene Übung anlegen").performClick()
        compose.onNodeWithText("Speichern").performClick()

        compose.onNodeWithText("Gib einen Namen ein.").assertIsDisplayed()
        assertHeading("Eigene Übung")
    }
}
