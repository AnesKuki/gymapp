package io.github.aneskuki.gymapp.nutrition

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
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
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.domain.food.Serving
import io.github.aneskuki.gymapp.net.FakeHttp
import io.github.aneskuki.gymapp.net.HttpAnswer
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp-xhdpi")
class OwnFoodTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val app = ApplicationProvider.getApplicationContext<GymApplication>()
    private val dao get() = app.database.foodDao()
    private val http = FakeHttp()
    private val eaten get() = runBlocking { dao.all() }

    @Before
    fun openFood() {
        app.http = http
        app.scanner = BarcodeScanner { "4008400401621" }
        compose.onNodeWithTag("tab_food").performClick()
        compose.waitForText("Frühstück")
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performClick()

    private fun type(label: String, text: String) = compose.onNode(hasSetTextAction() and hasContentDescription(label)).performScrollTo().performTextReplacement(text)

    private fun openSearch() {
        tap("Frühstück")
        compose.waitForText("Mahlzeiten")
    }

    @Test
    fun `a scanned product is asked for only once`() {
        val nutrients = """"energy-kcal":{"value":539},"proteins":{"value":6.3},"carbohydrates":{"value":57.5},"fat":{"value":30.9}"""
        http.next = HttpAnswer(200, """{"product":{"product_name":"Nougatcreme","serving_quantity":15,"nutrition":{"aggregated_set":{"per":"100g","nutrients":{$nutrients}}}}}""")
        openSearch()
        tap("Scannen")
        compose.waitForText("Portion (15 g)")
        compose.onNodeWithText("Nährwerte von Open Food Facts", substring = true).assertExists()
        tap("Eintragen")
        compose.waitFor { eaten.singleOrNull()?.serving?.name == "Nougatcreme" }

        http.next = null
        compose.waitForText("Nougatcreme")
        openSearch()
        tap("Scannen")
        compose.waitForText("Portion (15 g)")
        assertEquals(1, http.requests.size)
    }

    @Test
    fun `without internet the values come from the package, and the next scan knows them`() {
        openSearch()
        tap("Scannen")
        compose.waitForText("Open Food Facts ist gerade nicht erreichbar", substring = true)
        tap("Speichern")
        compose.waitForText("Gib einen Namen ein.")
        type("Name", "Skyr")
        listOf("Kalorien" to "62", "Protein" to "11", "Kohlenhydrate" to "4", "Fett" to "120", "Menge" to "150").forEach { (label, value) -> type(label, value) }
        tap("Speichern")
        compose.waitForText("Gib eine Zahl von 0 bis 100 ein.")
        type("Fett", "0,2")
        tap("Speichern")
        compose.waitForText("Portion (150 g)")
        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.waitForText("Mahlzeiten")
        tap("Scannen")
        compose.waitForText("Portion (150 g)")
        assertEquals(1, http.requests.size)
    }

    @Test
    fun `a scanner that does not open leads to the search`() {
        app.scanner = BarcodeScanner { throw ScannerException(Exception()) }
        openSearch()
        tap("Scannen")
        compose.waitForText("Der Scanner lässt sich nicht öffnen", substring = true)
    }

    @Test
    fun `what was eaten becomes a meal, and the next day it takes two taps`() {
        val day = LocalDate.now()
        fun eat(id: String, name: String, grams: Double) = runBlocking {
            dao.save(FoodEntry(id, day, MealTime.BREAKFAST, Serving(id, name, Nutrients(200.0, 10.0, 20.0, 5.0), 100.0, grams, isPortions = false), Instant.now()))
        }
        eat("a", "Haferflocken", 60.0)
        eat("b", "Milch", 240.0)
        compose.waitForText("Als Mahlzeit speichern")
        tap("Als Mahlzeit speichern")
        compose.waitForText("Zutaten")
        type("Name", "Overnight Oats")
        tap("Fertig")
        compose.waitFor { runBlocking { dao.meals().first() }.singleOrNull()?.meal?.name == "Overnight Oats" }
        compose.waitForText("Als Mahlzeit speichern")

        compose.onNodeWithContentDescription("Tag davor").performClick()
        compose.waitForText("Gestern")
        openSearch()
        compose.waitForText("1 Portion, 300 g, 600 kcal")
        compose.onNodeWithContentDescription("Overnight Oats gleich eintragen").performClick()
        compose.waitFor { eaten.any { it.day == day.minusDays(1) && it.serving.name == "Overnight Oats" && it.serving.grams == 300.0 } }
        compose.waitForText("1 Portion, 300 g")
    }

    @Test
    fun `a new meal grows by ingredients, and half of it can be eaten`() {
        openSearch()
        tap("Mahlzeiten")
        compose.waitForText("Noch keine Zutaten. Füg die erste hinzu.")
        type("Name", "Shake")
        tap("Zutat hinzufügen")
        compose.waitForText("Zutat")
        compose.onNode(hasSetTextAction()).performTextReplacement("banane")
        compose.waitForText("Banane")
        compose.onNode(hasText("Banane") and hasText("pro 100 g", substring = true)).performClick()
        compose.waitForText("Portion (120 g)")
        tap("Zutat hinzufügen")
        compose.waitForText("Eine Portion hat 120 g")
        compose.waitFor { runBlocking { dao.meals().first() }.singleOrNull()?.let { it.meal.name == "Shake" && it.ingredients.size == 1 } == true }
        tap("Fertig")

        compose.waitForText("Shake")
        tap("Shake")
        compose.waitForText("Portion (120 g)")
        compose.onNodeWithContentDescription("Menge: weniger").performClick()
        compose.onNodeWithText("Favorit").performScrollTo().performClick()
        tap("Eintragen")
        compose.waitFor { eaten.singleOrNull()?.serving?.let { it.name == "Shake" && it.grams == 60.0 } == true }
        assertEquals(1, runBlocking { dao.favorites().first() }.size)
        openSearch()
        compose.waitForText("Favoriten")
    }
}
