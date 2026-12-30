package io.github.aneskuki.gymapp.ai

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.FinishedOnboarding
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.net.FakeHttp
import io.github.aneskuki.gymapp.net.HttpAnswer
import io.github.aneskuki.gymapp.nutrition.PhotoEstimateViewModel
import io.github.aneskuki.gymapp.sampleProfile
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.time.Year
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp-xhdpi")
class PhotoEstimateTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val keyStore = TestKeyStore()

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    private val app = ApplicationProvider.getApplicationContext<GymApplication>()
    private val http = FakeHttp()
    private val eaten get() = runBlocking { app.database.foodDao().all() }

    @Before
    fun useFakes() {
        app.http = http
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performClick()

    private fun type(label: String, text: String) = compose.onNode(hasSetTextAction() and hasContentDescription(label)).performScrollTo().performTextReplacement(text)

    private fun openPhoto() {
        compose.onNodeWithTag("tab_food").performClick()
        compose.waitForText("Mittag")
        tap("Mittag")
        compose.waitForText("Scannen")
        tap("Foto")
    }

    private fun choosePhoto() {
        compose.waitForText("Aufnehmen")
        val jpeg = ByteArrayOutputStream().also { Bitmap.createBitmap(1600, 1200, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
        val viewModel = ViewModelProvider(compose.activity)["estimates true", PhotoEstimateViewModel::class]
        compose.runOnUiThread { viewModel.load(ImageDecoder.createSource(ByteBuffer.wrap(jpeg))) }
        compose.waitForText("Schätzen")
    }

    @Test
    fun `from the key to an estimate in the diary`() {
        openPhoto()
        compose.waitForText("Prüfen und speichern")
        type("Dein Schlüssel", TEST_KEY)
        http.next = HttpAnswer(401, """{"error":{"code":"authentication"}}""")
        tap("Prüfen und speichern")
        compose.waitForText("Google nimmt diesen Schlüssel nicht an.", substring = true)
        assertEquals(null, runBlocking { app.keys.read() })
        http.next = HttpAnswer(200, "{}")
        tap("Prüfen und speichern")

        choosePhoto()
        http.next = geminiAnswer("""{"foods":[${food("Reis", 200.0, 130.0)},${food("Curry", 250.0, 110.0)},${food("Limo", 300.0, 40.0)}]}""")
        type("Ein Satz dazu, wenn du magst", "mit viel Öl")
        tap("Schätzen")
        compose.waitForText("Curry")
        assertTrue("mit viel Öl" in checkNotNull(http.requests.last().body))
        assertEquals(0, eaten.size)

        // Eine Menge ändern, einen Nährwert ändern, eins löschen.
        compose.onNodeWithText("Curry").performScrollTo().performClick()
        compose.waitForText("Nährwerte ändern")
        type("Menge", "300")
        tap("Speichern")
        compose.waitForText("300 g")
        compose.onNodeWithText("Reis").performScrollTo().performClick()
        compose.waitForText("Nährwerte ändern")
        compose.onNodeWithText("Nährwerte ändern").performScrollTo().performClick()
        compose.waitForText("In 100 g")
        type("Kalorien", "150")
        tap("Speichern")
        compose.waitForText("Nährwerte ändern")
        tap("Speichern")
        compose.waitForText("Limo")
        compose.onNodeWithText("Limo").performScrollTo().performClick()
        compose.waitForText("Löschen")
        tap("Löschen")
        compose.waitForText("Wirklich löschen?")
        tap("Wirklich löschen?")
        compose.waitForText("Neu schätzen")

        tap("Eintragen")
        compose.waitFor { eaten.size == 2 }
        assertEquals(mapOf("Reis" to 300.0, "Curry" to 330.0), eaten.associate { it.serving.name to it.serving.nutrients.kcal })
        assertTrue(eaten.all { it.isEstimate })
        compose.waitForText("Schätzung, 300 g")
    }

    @Test
    fun `without internet the way to entering it by hand stays open`() {
        runBlocking { app.keys.save(TEST_KEY) }
        compose.waitForIdle()
        openPhoto()
        choosePhoto()
        tap("Schätzen")
        compose.waitForText("Google ist gerade nicht erreichbar.", substring = true)
        tap("Von Hand eintragen")
        compose.waitForText("Mahlzeiten")
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp-xhdpi")
class UnderEighteenTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding(sampleProfile.copy(birthYear = Year.now().value - 17))

    /** Auch ein Schlüssel von früher hilft dann nicht. */
    @get:Rule(order = 1)
    val keyStore = TestKeyStore(TEST_KEY)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `under 18 neither the photo nor the key is offered`() {
        compose.onNodeWithTag("tab_food").performClick()
        compose.waitForText("Mittag")
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        compose.waitForText("Studios und Geräte")
        compose.onNodeWithText("Google-Schlüssel").assertDoesNotExist()
        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.waitForText("Mittag")
        compose.onNodeWithText("Mittag").performClick()
        compose.waitForText("Scannen")
        compose.onNodeWithText("Foto").assertDoesNotExist()
    }
}
