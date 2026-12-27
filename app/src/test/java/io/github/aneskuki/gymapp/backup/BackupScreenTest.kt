package io.github.aneskuki.gymapp.backup

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.data.Gym
import io.github.aneskuki.gymapp.data.SavedProfile
import io.github.aneskuki.gymapp.profileDao
import io.github.aneskuki.gymapp.sampleProfile
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class BackupScreenTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    private val app = ApplicationProvider.getApplicationContext<GymApplication>()
    private val file = File(app.cacheDir, "backup.json.gz")

    private fun click(text: String) = compose.onNodeWithText(text).performClick()

    private fun openApp() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun closeApp() {
        scenario?.close()
    }

    /** Antwortet statt der Dateiauswahl von Android. */
    private fun pickFile(action: String) {
        compose.waitForIdle()
        scenario!!.onActivity {
            val request = shadowOf(it).nextStartedActivity
            assertEquals(action, request.action)
            shadowOf(it).receiveResult(request, Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)))
        }
    }

    private fun waitForBackup() = compose.waitFor { compose.onAllNodes(hasText("Backup vom", substring = true)).fetchSemanticsNodes().isNotEmpty() }

    private fun gyms() = runBlocking { app.database.gymDao().all().first() }.map { it.gym.name }

    /** Wie auf einem neuen Handy: Die App ist leer, und das Backup liegt als Datei bereit. */
    @Test
    fun `a new phone starts with the backup instead of the questions`() {
        runBlocking {
            profileDao.save(SavedProfile(sampleProfile, openStep = null))
            app.database.gymDao().save(Gym("g", "Studio Nord", true), emptyList())
            file.writeBytes(app.backups.create())
            app.database.gymDao().delete(Gym("g", "Studio Nord", true))
            profileDao.save(SavedProfile())
        }
        openApp()
        compose.waitForText("Was ist dein Ziel?")
        click("Backup wiederherstellen")
        compose.waitForText("Backup öffnen")
        click("Backup öffnen")
        pickFile(Intent.ACTION_OPEN_DOCUMENT)
        waitForBackup()
        assertEquals(emptyList<String>(), gyms())
        click("Backup wiederherstellen")

        compose.waitFor { compose.onAllNodes(hasTestTag("tab_today")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("tab_today").assertIsSelected()
        assertEquals(listOf("Studio Nord"), gyms())
        assertEquals(sampleProfile, runBlocking { profileDao.load() }?.profile)
    }

    @Test
    fun `saving warns about health data, and a restore asks first`() {
        runBlocking { profileDao.save(SavedProfile(sampleProfile, openStep = null)) }
        openApp()
        compose.waitForText("Verlauf")

        compose.onNodeWithContentDescription("Einstellungen").performClick()
        compose.waitForText("Backup")
        compose.onNodeWithText("Backup").performScrollTo().performClick()
        compose.waitForText("Enthält Gesundheitsdaten")
        click("Backup speichern")
        pickFile(Intent.ACTION_CREATE_DOCUMENT)
        compose.waitForText("Backup gespeichert.")
        assertTrue(file.length() > 0)

        runBlocking { app.database.gymDao().save(Gym("g", "Studio Süd", true), emptyList()) }
        click("Backup öffnen")
        pickFile(Intent.ACTION_OPEN_DOCUMENT)
        compose.waitForText("Alles ersetzen")
        click("Alles ersetzen")
        assertEquals(listOf("Studio Süd"), gyms())
        compose.waitForText("Wirklich alles ersetzen?")
        click("Wirklich alles ersetzen?")
        compose.waitForText("Alles aus dem Backup ist da.")
        assertEquals(emptyList<String>(), gyms())

        file.writeText("Kein Backup")
        click("Backup öffnen")
        pickFile(Intent.ACTION_OPEN_DOCUMENT)
        compose.waitForText("Das ist kein Backup dieser App. Wähl eine andere Datei.")
    }
}
