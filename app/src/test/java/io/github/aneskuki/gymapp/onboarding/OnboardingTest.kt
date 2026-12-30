package io.github.aneskuki.gymapp.onboarding

import android.view.ViewGroup
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ActivityScenario
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.data.SavedProfile
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.domain.profile.Equipment
import io.github.aneskuki.gymapp.domain.profile.Experience
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.domain.profile.Goal
import io.github.aneskuki.gymapp.domain.profile.OnboardingStep
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.profile.Sex
import io.github.aneskuki.gymapp.domain.profile.TrainingPlace
import io.github.aneskuki.gymapp.profileDao
import io.github.aneskuki.gymapp.sampleProfile
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import io.github.aneskuki.gymapp.waitUntilSaved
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
@Config(qualifiers = "de-w412dp-h915dp")
class OnboardingTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun waitForFirstStep() = compose.waitForText("Was ist dein Ziel?")

    private fun tap(text: String) = compose.onNodeWithText(text).performClick()

    private fun pick(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun field(label: String) = compose.onNode(hasSetTextAction() and hasContentDescription(label))

    private fun type(label: String, text: String) = field(label).performTextReplacement(text)

    private fun openAboutStep() {
        pick("Muskelaufbau")
        tap("Weiter")
    }

    @Test
    fun `leads through all steps and saves the answers`() {
        compose.onNodeWithText("1 von 6").assertIsDisplayed()
        openAboutStep()
        pick("Weiblich")
        type("Geburtsjahr", "1996")
        type("Größe", "205")
        type("Gewicht", "92,5")
        type("Zielgewicht", "95")
        tap("Weiter")
        pick("Bis 2 Jahre")
        pick("4")
        pick("60 min")
        tap("Weiter")
        pick("Fitnessstudio")
        compose.onNodeWithText("Kabelzug").assertIsOn()
        compose.onNodeWithText("Trap-Bar").assertIsOff()
        pick("Trap-Bar")
        tap("Weiter")
        pick("Rücken")
        pick("Schultern")
        compose.onNodeWithText("Keine").assertIsOn()
        pick("Knie")
        compose.onNodeWithText("Keine").assertIsOff()
        tap("Weiter")
        compose.onNodeWithText("6 von 6").assertIsDisplayed()
        compose.onNodeWithContentDescription("Mehr Schlaf").performClick()
        compose.onNodeWithText("8 h 30 min").assertIsDisplayed()
        tap("Weiter")
        compose.onNodeWithText("Deine Tagesziele").assertIsDisplayed()
        compose.onNodeWithText("167 g").assertIsDisplayed()
        tap("Fertig")

        compose.waitForText("Dein Plan")
        tap("Plan übernehmen")
        compose.waitFor { compose.onAllNodesWithTag("tab_today").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("tab_today").assertIsSelected()
        compose.waitUntilSaved(
            SavedProfile(
                profile = Profile(
                    goal = Goal.BUILD_MUSCLE,
                    sex = Sex.FEMALE,
                    birthYear = 1996,
                    heightCm = 205,
                    weightKg = 92.5,
                    targetWeightKg = 95.0,
                    experience = Experience.UP_TO_TWO_YEARS,
                    trainingDays = 4,
                    sessionMinutes = 60,
                    place = TrainingPlace.GYM,
                    equipment = Equipment.entries.toSet(),
                    focusAreas = setOf(FocusArea.BACK, FocusArea.SHOULDERS),
                    complaints = setOf(Complaint.KNEE),
                    sleepGoalMinutes = 510,
                ),
                openStep = null,
            ),
        )
    }

    @Test
    fun `asks for an answer before going on`() {
        tap("Weiter")

        compose.onNodeWithText("Wähl etwas aus.").assertIsDisplayed()
        compose.onNodeWithText("Was ist dein Ziel?").assertIsDisplayed()

        pick("Abnehmen")
        compose.onNodeWithText("Wähl etwas aus.").assertDoesNotExist()
    }

    @Test
    fun `explains which values are possible`() {
        openAboutStep()
        pick("Männlich")
        type("Geburtsjahr", "1996")
        type("Größe", "18")
        type("Gewicht", "80")
        type("Zielgewicht", "84")
        compose.onNodeWithText("Gib eine Größe zwischen 120 und 230 cm ein.").assertDoesNotExist()
        tap("Weiter")

        compose.onNodeWithText("Gib eine Größe zwischen 120 und 230 cm ein.").assertIsDisplayed()
        compose.onNodeWithText("Über dich").assertExists()

        type("Größe", "180")
        compose.onNodeWithText("Gib eine Größe zwischen 120 und 230 cm ein.").assertDoesNotExist()
        tap("Weiter")
        compose.onNodeWithText("Dein Training").assertIsDisplayed()
    }

    /** So sieht es für die App aus, wenn sie mitten in der Eingabe beendet und neu geöffnet wird. */
    @Test
    fun `keeps half finished answers and the open step`() {
        openAboutStep()
        type("Größe", "205")
        type("Gewicht", "92,5")

        compose.waitUntilSaved(SavedProfile(Profile(goal = Goal.BUILD_MUSCLE, heightCm = 205, weightKg = 92.5), OnboardingStep.ABOUT))
        val afterRestart = ProfileViewModel(profileDao)
        compose.waitFor { afterRestart.state.value != null }

        assertEquals(OnboardingStep.ABOUT, afterRestart.state.value?.openStep)
        assertEquals(205, afterRestart.state.value?.profile?.heightCm)
    }

    @Test
    fun `going back keeps the answers`() {
        openAboutStep()
        type("Größe", "205")

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Muskelaufbau").assertIsSelected()
        tap("Weiter")

        compose.onNodeWithText("205 cm").assertIsDisplayed()
    }

    @Test
    fun `going back from the targets shows the last step again`() {
        runBlocking { profileDao.save(SavedProfile(sampleProfile, OnboardingStep.SLEEP)) }
        compose.activityRule.scenario.close()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.waitForText("6 von 6")
            tap("Weiter")
            compose.onNodeWithText("Deine Tagesziele").assertIsDisplayed()

            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }

            compose.onNodeWithText("6 von 6").assertIsDisplayed()
        }
    }

    @Test
    fun `the Google key is offered at the end, but only to adults`() {
        fun openTargets(birthYear: Int, check: () -> Unit) {
            runBlocking { profileDao.save(SavedProfile(sampleProfile.copy(birthYear = birthYear), OnboardingStep.SLEEP)) }
            ActivityScenario.launch(MainActivity::class.java).use {
                compose.waitForText("6 von 6")
                tap("Weiter")
                compose.onNodeWithText("Deine Tagesziele").assertIsDisplayed()
                check()
            }
        }
        compose.activityRule.scenario.close()
        openTargets(1996) {
            pick("Schlüssel eingeben")
            compose.waitForText("Prüfen und speichern")
            compose.onNodeWithContentDescription("Zurück").performClick()
            compose.waitForText("Schlüssel eingeben")
            compose.onNodeWithText("Fertig").assertIsDisplayed()
        }
        openTargets(Year.now().value - 17) { compose.onNodeWithText("Schlüssel eingeben").assertDoesNotExist() }
    }

    /** Sonst liegt beim Scrollen die Uhrzeit des Handys über dem Text. */
    @Test
    fun `the scrolling part starts below the status bar`() {
        val insets = WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 50, 0, 0)).build()
        compose.runOnUiThread {
            ViewCompat.dispatchApplyWindowInsets(compose.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0), insets)
        }

        val content = compose.onNode(hasScrollAction()).fetchSemanticsNode().boundsInRoot.top
        val back = compose.onNodeWithText("1 von 6").fetchSemanticsNode().boundsInRoot.top
        assertTrue("$back $content", back >= 50f && content >= back)
    }
}
