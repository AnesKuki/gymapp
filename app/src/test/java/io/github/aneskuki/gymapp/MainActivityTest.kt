package io.github.aneskuki.gymapp

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.core.content.IntentCompat
import androidx.core.os.LocaleListCompat
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class MainActivityTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    /** Die Zeile kommt aus der Datenbank. Erst mit ihr ist die Startseite vollständig. */
    @Before
    fun waitForStart() = compose.waitForText("Noch kein Plan")

    @After
    fun resetLanguage() {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
    }

    private fun assertHeading(text: String) {
        compose.onNode(isHeading() and hasText(text)).assertIsDisplayed()
    }

    @Test
    fun `starts on the today tab`() {
        compose.onNodeWithTag("tab_today").assertIsSelected()
        assertHeading("Heute")
    }

    @Test
    fun `every tab opens its own page`() {
        val pages = mapOf(
            "tab_training" to "Training",
            // Das Tagebuch heißt wie sein Tag.
            "tab_food" to "Heute",
            "tab_progress" to "Verlauf",
            "tab_today" to "Heute",
        )
        pages.forEach { (tab, heading) ->
            compose.onNodeWithTag(tab).performClick()
            compose.onNodeWithTag(tab).assertIsSelected()
            assertHeading(heading)
        }
    }

    @Test
    fun `tapping the open tab again moves nothing`() {
        compose.mainClock.advanceTimeBy(3_000)
        compose.mainClock.autoAdvance = false
        val before = picture()
        repeat(4) {
            compose.onNodeWithTag("tab_today").performClick()
            repeat(3) {
                compose.mainClock.advanceTimeBy(48)
                compose.waitForIdle()
                assertTrue("frame $it", before.contentEquals(picture()))
            }
        }
    }

    // Blenden beide Seiten zugleich, scheint der helle Hintergrund durch.
    @Test
    fun `changing pages never flashes`() {
        fun light() = picture().sumOf { (it shr 16 and 255) + (it shr 8 and 255) + (it and 255).toLong() }.toDouble()
        fun check(name: String, tap: () -> Unit) {
            compose.mainClock.advanceTimeBy(3_000)
            compose.mainClock.autoAdvance = false
            val before = light()
            tap()
            val between = List(8) {
                compose.mainClock.advanceTimeBy(32)
                compose.waitForIdle()
                light()
            }
            compose.mainClock.autoAdvance = true
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(3_000)
            assertTrue("$name: $before $between ${light()}", between.max() < maxOf(before, light()) * 1.02)
        }
        check("training") { compose.onNodeWithTag("tab_training").performClick() }
        check("food") { compose.onNodeWithTag("tab_food").performClick() }
        check("today") { compose.onNodeWithTag("tab_today").performClick() }
        check("settings") { compose.onNodeWithContentDescription("Einstellungen").performClick() }
        check("back to today") { compose.onNodeWithTag("tab_today").performClick() }
    }

    /** Alles über den Tabs, denn die leuchten beim Antippen auf. */
    private fun picture(): IntArray = compose.runOnUiThread {
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val height = view.height - 100
        IntArray(view.width * height).also { bitmap.getPixels(it, 0, view.width, 0, 0, view.width, height) }
    }

    @Test
    fun `tab labels stay in place when a tab is selected`() {
        fun labelLeft() = compose
            .onNode(hasText("Training") and hasAnyAncestor(hasTestTag("tab_training")), useUnmergedTree = true)
            .getUnclippedBoundsInRoot().left

        val before = labelLeft()
        compose.onNodeWithTag("tab_training").performClick()

        assertEquals(before, labelLeft())
    }

    @Test
    fun `settings lead to the health page and back`() {
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        compose.onNodeWithText("Gesundheitsdaten").performClick()
        assertHeading("Gesundheitsdaten")

        compose.onNodeWithContentDescription("Zurück").performClick()
        assertHeading("Einstellungen")
    }

    // Links liegt die alte Seite beim Übergang am längsten unter dem Finger.
    @Test
    fun `a double tap on a row opens its page only once`() {
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        compose.onNodeWithText("Gesundheitsdaten").performTouchInput { doubleClick(centerLeft + Offset(20f, 0f), delayMillis = 60) }
        assertHeading("Gesundheitsdaten")

        compose.onNodeWithContentDescription("Zurück").performClick()

        assertHeading("Einstellungen")
    }

    @Test
    fun `settings lead to the Claude page, which opens the share menu`() {
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        compose.onNodeWithText("Für Claude exportieren").performClick()
        assertHeading("Für Claude exportieren")

        compose.onNodeWithText("Als Text teilen").performClick()

        val menu = shadowOf(compose.activity).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, menu.action)
        val shared = IntentCompat.getParcelableExtra(menu, Intent.EXTRA_INTENT, Intent::class.java)!!
        assertTrue(shared.getStringExtra(Intent.EXTRA_TEXT)!!.contains("Bankdrücken"))
    }

    // Ab Android 13 wechselt das System die Sprache, das bildet Robolectric nicht nach.
    @Test
    @Config(sdk = [28])
    fun `language can be switched to English and back to German`() {
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        assertHeading("Einstellungen")

        // Die Sprachen stehen unten. Nach dem Wechsel bleibt die Seite dort, die Überschrift liegt dann über dem Bildrand.
        compose.onNodeWithTag("language_en").performScrollTo().performClick()
        compose.waitForText("Settings")
        compose.onNodeWithTag("language_en").assertIsSelected().assertIsDisplayed()

        compose.onNodeWithTag("language_de").performScrollTo().performClick()
        compose.waitForText("Einstellungen")
        compose.onNodeWithTag("language_de").assertIsSelected().assertIsDisplayed()
    }
}
