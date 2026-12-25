package io.github.aneskuki.gymapp.plans

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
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
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class PlansTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun openPlans() {
        compose.waitForText("Verlauf")
        compose.onNodeWithTag("tab_training").performClick()
        compose.waitForText("892")
        click("Pläne und Workouts")
        compose.waitForText("Noch kein Plan")
    }

    private fun click(text: String) = compose.onNodeWithText(text).performClick()

    private fun scrollAndClick(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun rename(name: String) =
        compose.onNode(hasSetTextAction() and hasContentDescription("Name")).performScrollTo().performTextReplacement(name)

    private fun back() = compose.onNodeWithContentDescription("Zurück").performScrollTo().performClick()

    private fun waitForHeading(text: String) = compose.waitFor { compose.onAllNodes(isHeading() and hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    private fun count(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().size

    /** Der aktive Plan nennt den heutigen Tag nicht beim Namen. */
    private fun mark(day: DayOfWeek, name: String) = if (LocalDate.now().dayOfWeek == day) "Heute" else name

    private fun addDay(name: String) {
        scrollAndClick("Trainingstag hinzufügen")
        compose.waitForText("Wochentag")
        rename(name)
        click("Fertig")
        compose.waitForText(name)
    }

    @Test
    fun `a plan with three days can be copied, and the original stays as it was`() {
        click("Neuer Plan")
        waitForHeading("Mein Plan")
        rename("Kraftplan")
        listOf("Push", "Pull", "Beine").forEach(::addDay)
        compose.waitForText("3 Tage")
        listOf(mark(DayOfWeek.MONDAY, "Montag"), mark(DayOfWeek.WEDNESDAY, "Mittwoch"), mark(DayOfWeek.FRIDAY, "Freitag")).forEach {
            compose.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }

        scrollAndClick("Kopie anlegen")
        compose.waitForText("Kraftplan Kopie")
        scrollAndClick("Kraftplan Kopie")
        waitForHeading("Kraftplan Kopie")
        compose.onNode(isToggleable() and hasText("Aktiver Plan")).performScrollTo().assertIsOff()
        scrollAndClick("Push")
        compose.waitForText("Wochentag")
        rename("Oberkörper")
        click("Fertig")
        compose.waitForText("Oberkörper")
        compose.waitFor { count("Push") == 0 }
        back()

        compose.waitForText("Kraftplan")
        scrollAndClick("Kraftplan")
        compose.waitForText("Push")
        compose.onNodeWithText("Oberkörper").assertDoesNotExist()
        compose.onNode(isToggleable() and hasText("Aktiver Plan")).performScrollTo().assertIsOn()
    }

    @Test
    fun `only one plan is active, and the training tab leads to it`() {
        click("Neuer Plan")
        waitForHeading("Mein Plan")
        rename("Kraftplan")
        click("Fertig")
        compose.waitForText("Kraftplan")
        click("Neuer Plan")
        waitForHeading("Plan 2")
        compose.onNode(isToggleable() and hasText("Aktiver Plan")).performScrollTo().assertIsOff().performClick()
        compose.waitFor { count("Aktiv") == 1 }
        click("Fertig")
        compose.waitForText("Kraftplan")
        compose.waitFor { count("Aktiv") == 1 }
        back()

        compose.waitForText("Mein Plan")
        compose.onNodeWithText("Plan 2").assertIsDisplayed()
        click("Mein Plan")
        waitForHeading("Plan 2")

        scrollAndClick("Löschen")
        scrollAndClick("Wirklich löschen?")
        compose.waitFor { count("Plan 2") == 0 }
    }

    @Test
    fun `leaving a new plan untouched creates nothing`() {
        click("Neuer Plan")
        waitForHeading("Mein Plan")
        back()
        compose.waitForText("Noch kein Plan")
        click("Neues Workout")
        waitForHeading("Workout 1")
        back()
        compose.waitForText("Noch kein Plan")
        compose.onNodeWithText("Eigene Workouts").assertDoesNotExist()
    }

    @Test
    fun `exercises added to a saved day are there and on the card`() {
        click("Neuer Plan")
        waitForHeading("Mein Plan")
        addDay("Push")
        scrollAndClick("Push")
        compose.waitForText("Wochentag")
        scrollAndClick("Übung hinzufügen")
        waitForHeading("Übungen")
        listOf("Bankdrücken", "Butterfly").forEach {
            compose.onNode(hasSetTextAction() and hasContentDescription("Suche")).performTextReplacement(it)
            compose.onNode(hasText(it) and isToggleable()).performClick().assertIsOn()
        }
        click("2 Übungen hinzufügen")
        compose.waitForText("Bankdrücken")
        compose.waitForText("Butterfly")
        click("Fertig")
        compose.waitForText("2 Übungen")
    }

    @Test
    fun `a day can be moved to another weekday and deleted`() {
        click("Neuer Plan")
        waitForHeading("Mein Plan")
        addDay("Push")
        scrollAndClick("Push")
        compose.waitForText("Wochentag")
        scrollAndClick("So")
        click("Fertig")
        compose.waitForText(mark(DayOfWeek.SUNDAY, "Sonntag"))

        scrollAndClick("Push")
        compose.waitForText("Wochentag")
        scrollAndClick("Löschen")
        scrollAndClick("Wirklich löschen?")
        compose.waitForText("Noch keine Trainingstage. Füg den ersten hinzu.")
    }
}
