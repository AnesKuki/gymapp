package io.github.aneskuki.gymapp.reports

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.FinishedOnboarding
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.data.FoodEntry
import io.github.aneskuki.gymapp.data.HealthValue
import io.github.aneskuki.gymapp.data.SavedProfile
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.domain.food.Serving
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.report.Span
import io.github.aneskuki.gymapp.domain.report.of
import io.github.aneskuki.gymapp.domain.training.DoneSet
import io.github.aneskuki.gymapp.domain.training.TrainedExercise
import io.github.aneskuki.gymapp.domain.training.Training
import io.github.aneskuki.gymapp.sampleProfile
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import io.github.aneskuki.gymapp.waitUntilSaved
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class ReportScreenTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<GymApplication>().apply { healthConnect = { null } }
    private val today = LocalDate.now()
    private val lastMonday = Span.WEEK.of(today).previous().first
    private var scenario: ActivityScenario<MainActivity>? = null

    private fun train(day: LocalDate) = runBlocking {
        val at = day.atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant()
        val sets = List(3) { DoneSet(80.0, 12, at.plusSeconds(60L * it)) }
        app.trainings.start(Training("$day", "Drücken", null, null, at, exercises = listOf(TrainedExercise("e$day", "Barbell_Bench_Press_-_Medium_Grip", SetGoal(3, 8, 12), sets = sets))))
        app.trainings.end("$day", at.plusSeconds(3600))
    }

    /** 100 g am Tag, die Hälfte davon Protein. */
    private fun eat(vararg days: LocalDate) = runBlocking {
        days.forEach { app.foods.save(FoodEntry("$it", it, MealTime.LUNCH, Serving("x", "Quark", Nutrients(400.0, 50.0, 5.0, 2.0), 100.0, 100.0, isPortions = false), it.atStartOfDay(ZoneId.systemDefault()).toInstant())) }
    }

    private fun weigh(kg: Double, vararg days: LocalDate) = runBlocking {
        app.database.healthDao().saveValues(days.map { HealthValue(HealthKind.WEIGHT, it, kg, it.atStartOfDay(ZoneId.systemDefault()).toInstant(), isManual = true) })
    }

    private fun openReports() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.waitForText("Protein")
        compose.onNodeWithTag("tab_progress").performClick()
        compose.waitForText("Deine Berichte")
        compose.onNodeWithText("Deine Berichte").performScrollTo().performClick()
        compose.waitForText("Verglichen mit der Woche davor")
    }

    private fun shows(text: String) = compose.waitFor { compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    @After
    fun closeApp() {
        scenario?.close()
    }

    @Test
    fun `the last week shows its tips with their numbers, and older reports stay`() {
        train(lastMonday.minusDays(4))
        train(lastMonday.plusDays(1))
        eat(lastMonday, lastMonday.plusDays(1), lastMonday.plusDays(2), lastMonday.plusDays(3))
        openReports()

        shows("3 Tipps")
        shows("1 von 4")
        shows("Geplant waren 4 Trainings")
        shows("−94 g")
        shows("Dein Schnitt lag bei 50 g, dein Ziel sind 144 g. Grundlage: 4 eingetragene Tage.")
        shows("Bankdrücken: Nimm 82,5 statt 80 kg.")
        shows("0 von 4 Nächten gemessen")

        compose.onNodeWithContentDescription("Bericht davor").performScrollTo().performClick()
        shows("4 von 7 Tagen seit deinem ersten Training")
        compose.onNodeWithText("Monat").performScrollTo().performClick()
        compose.waitForText("Verglichen mit dem Monat davor")
    }

    @Test
    fun `calories change only when confirmed, and the change can be undone`() {
        weigh(80.0, lastMonday.minusDays(7), lastMonday.minusDays(1), lastMonday, lastMonday.plusDays(6))
        openReports()

        shows("+100 kcal")
        compose.onNodeWithText("Übernehmen").performScrollTo().performClick()
        compose.waitUntilSaved(SavedProfile(sampleProfile.withCorrectedKcal(100, today), openStep = null))
        shows("Dein Kalorienziel ist angepasst.")
        compose.onNodeWithText("Übernehmen").assertDoesNotExist()

        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.waitForText("Deine Berichte")
        compose.onNodeWithTag("tab_today").performClick()
        compose.waitForText("Protein")
        compose.onNodeWithContentDescription("Einstellungen").performClick()
        compose.waitForText("Profil und Ziele")
        compose.onNodeWithText("Profil und Ziele").performScrollTo().performClick()
        compose.waitForText("Kalorien")
        compose.onNodeWithText("Kalorien").performScrollTo().performClick()
        shows("Nach dem Gewichtstrend")
        compose.onNodeWithText("Anpassung zurücknehmen").performScrollTo().performClick()
        compose.waitUntilSaved(SavedProfile(sampleProfile, openStep = null))
    }
}
