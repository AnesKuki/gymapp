package io.github.aneskuki.gymapp.plans

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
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
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import io.github.aneskuki.gymapp.FinishedOnboarding
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Ein einzelnes Workout. Ein Trainingstag benutzt dieselbe Seite. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class WorkoutEditTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun openNewWorkout() {
        compose.waitForText("Verlauf")
        compose.onNodeWithTag("tab_training").performClick()
        compose.waitForText("892")
        click("Pläne und Workouts")
        compose.waitForText("Noch kein Plan")
        click("Neues Workout")
        waitForHeading("Workout 1")
    }

    private fun click(text: String) = compose.onNodeWithText(text).performClick()

    private fun waitForHeading(text: String) = compose.waitFor { compose.onAllNodes(isHeading() and hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    private fun search(text: String) = compose.onNode(hasSetTextAction() and hasContentDescription("Suche")).performTextReplacement(text)

    /** Sucht jede Übung und hakt sie an. */
    private fun add(vararg exercises: String) {
        compose.onNodeWithText("Übung hinzufügen").performScrollTo().performClick()
        waitForHeading("Übungen")
        exercises.forEach {
            search(it)
            compose.onNode(hasText(it) and !hasSetTextAction()).performClick()
        }
        click(if (exercises.size == 1) "1 Übung hinzufügen" else "${exercises.size} Übungen hinzufügen")
        exercises.forEach(compose::waitForText)
    }

    private fun top(exercise: String) = compose.onNodeWithText(exercise).fetchSemanticsNode().boundsInRoot.top

    @Test
    fun `sets, reps and rest of an exercise can be set`() {
        add("Bankdrücken")
        compose.onNodeWithText("3 × 8–12, Pause 1:30").assertIsDisplayed()
        click("Bankdrücken")
        waitForHeading("Bankdrücken")
        fun tap(label: String, times: Int) = repeat(times) { compose.onNodeWithContentDescription(label).performScrollTo().performClick() }
        tap("Sätze: mehr", 1)
        tap("Wiederholungen von: weniger", 2)
        tap("Wiederholungen bis: weniger", 4)
        tap("Pause: mehr", 4)
        compose.waitForText("4 × 6–8")
        compose.waitForText("2:30")
        click("Fertig")
        compose.waitForText("4 × 6–8, Pause 2:30")

        click("Fertig")
        compose.waitForText("Eigene Workouts")
        compose.onNodeWithText("Workout 1").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("1 Übung").assertIsDisplayed()
        compose.onNodeWithText("15 min").assertIsDisplayed()
    }

    @Test
    fun `exercises can be swapped and removed`() {
        add("Bankdrücken", "Latzug")
        click("Bankdrücken")
        waitForHeading("Bankdrücken")
        compose.onNodeWithText("Durch andere Übung ersetzen").performScrollTo().performClick()
        waitForHeading("Übung tauschen")
        search("Beinpresse")
        compose.onNode(hasText("Beinpresse") and !hasSetTextAction()).performClick()
        waitForHeading("Beinpresse")

        compose.onNodeWithText("Aus dem Workout entfernen").performScrollTo().performClick()
        compose.onNodeWithText("Wirklich entfernen?").performScrollTo().performClick()
        waitForHeading("Workout 1")
        compose.waitFor { compose.onAllNodesWithText("Beinpresse").fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText("Latzug").assertIsDisplayed()
        compose.onNodeWithText("Bankdrücken").assertDoesNotExist()
    }

    @Test
    fun `exercises can be dragged by the grip or moved without dragging`() {
        add("Bankdrücken", "Latzug", "Beinpresse")
        compose.onNodeWithText("Bankdrücken").performScrollTo()
        val row = compose.onNodeWithText("Bankdrücken").fetchSemanticsNode().size
        compose.onNodeWithText("Bankdrücken").performTouchInput {
            down(centerRight - Offset(24f, 0f))
            repeat(12) { moveBy(Offset(0f, row.height / 10f)) }
            up()
        }
        compose.waitFor { top("Latzug") < top("Bankdrücken") }
        assertTrue(top("Bankdrücken") < top("Beinpresse"))

        val actions = compose.onNodeWithText("Beinpresse").fetchSemanticsNode().config.getOrNull(SemanticsActions.CustomActions).orEmpty()
        compose.runOnUiThread { actions.single { it.label == "Nach oben" }.action() }
        compose.waitFor { top("Beinpresse") < top("Bankdrücken") }

        // Gespeichert ist es auch.
        click("Fertig")
        compose.waitForText("Eigene Workouts")
        compose.onNodeWithText("Workout 1").performScrollTo().performClick()
        compose.waitForText("Latzug")
        compose.waitFor { top("Latzug") < top("Beinpresse") && top("Beinpresse") < top("Bankdrücken") }
    }
}
