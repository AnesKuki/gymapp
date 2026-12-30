package io.github.aneskuki.gymapp.nutrition

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.FinishedOnboarding
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.data.FoodEntry
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp-xhdpi")
class DiaryTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val saved get() = runBlocking { ApplicationProvider.getApplicationContext<GymApplication>().database.foodDao().all() }

    private fun search(meal: String, text: String) {
        compose.onNodeWithText(meal).performClick()
        compose.waitForText("Alltägliches")
        compose.onNode(hasSetTextAction()).performTextReplacement(text)
    }

    private fun waitForEntry(condition: (FoodEntry) -> Boolean) = compose.waitFor { saved.singleOrNull()?.let(condition) == true }

    @Test
    fun `food is found, added, changed and deleted`() {
        compose.onNodeWithTag("tab_food").performClick()
        compose.waitForText("Frühstück")
        search("Frühstück", "haferfl")
        compose.waitForText("Haferflocken")
        compose.onNodeWithText("Haferflocken").performClick()

        // Der Vorschlag ist eine Portion: 60 g mit 348 kcal pro 100 g.
        compose.waitForText("Portion (60 g)")
        compose.onNodeWithContentDescription("Menge: mehr").performClick()
        compose.onNodeWithText("Eintragen").performClick()
        waitForEntry { it.serving.grams == 90.0 && it.serving.isPortions && it.meal == MealTime.BREAKFAST && it.day == LocalDate.now() }
        compose.waitForText("1,5 Portionen, 90 g")
        assertEquals("Überschrift und Eintrag", 2, compose.onAllNodesWithText("313 kcal").fetchSemanticsNodes().size)

        compose.onNodeWithText("Haferflocken").performClick()
        compose.waitForText("Gramm")
        compose.onNodeWithText("Gramm").performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement("0")
        compose.onNodeWithText("Speichern").performClick()
        compose.waitForText("Gib eine Menge ein, höchstens 9.999 g.")
        compose.onNode(hasSetTextAction()).performTextReplacement("100")
        compose.onNodeWithText("Abend").performScrollTo().performClick()
        compose.onNodeWithText("Speichern").performClick()
        waitForEntry { it.serving.grams == 100.0 && !it.serving.isPortions && it.meal == MealTime.DINNER }

        compose.waitForText("100 g")
        compose.onNodeWithText("Haferflocken").performClick()
        compose.waitForText("Löschen")
        compose.onNodeWithText("Löschen").performClick()
        compose.onNodeWithText("Wirklich löschen?").performClick()
        compose.waitFor { saved.isEmpty() }
    }

    @Test
    fun `what was eaten yesterday stays there and is suggested with its amount`() {
        compose.onNodeWithTag("tab_food").performClick()
        compose.waitForText("Snacks")
        compose.onNodeWithContentDescription("Tag davor").performClick()
        compose.waitForText("Gestern")
        search("Snacks", "Apfel")
        compose.waitForText("Apfel")
        compose.onAllNodesWithText("Apfel")[1].performClick()
        compose.waitForText("Portion (150 g)")
        compose.onNodeWithContentDescription("Menge: mehr").performClick()
        compose.onNodeWithText("Eintragen").performClick()
        waitForEntry { it.day == LocalDate.now().minusDays(1) && it.serving.grams == 225.0 }

        compose.onNodeWithContentDescription("Tag danach").performClick()
        compose.waitFor { compose.onAllNodes(hasText("Apfel")).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText("Frühstück").performClick()
        compose.waitForText("Zuletzt")
        compose.onNodeWithText("1,5 Portionen, 225 g, 131 kcal").assertIsDisplayed().performClick()
        compose.waitForText("Eintragen")
        compose.onNodeWithText("Eintragen").performClick()
        compose.waitFor { saved.any { it.day == LocalDate.now() && it.meal == MealTime.BREAKFAST && it.serving.grams == 225.0 } }
    }
}
