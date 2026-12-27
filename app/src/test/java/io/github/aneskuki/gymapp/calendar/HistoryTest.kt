package io.github.aneskuki.gymapp.calendar

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.FinishedOnboarding
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.training.DoneSet
import io.github.aneskuki.gymapp.domain.training.TrainedExercise
import io.github.aneskuki.gymapp.domain.training.Training
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class HistoryTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<GymApplication>()
    private val today = LocalDate.now()
    private var scenario: ActivityScenario<MainActivity>? = null

    private fun train(day: LocalDate, kg: Double) = runBlocking {
        val at = day.atStartOfDay(ZoneId.systemDefault()).toInstant()
        val sets = listOf(DoneSet(kg, 8, at), DoneSet(kg, 7, at.plusSeconds(200)))
        app.trainings.start(Training("$day", "Drücken", null, null, at, exercises = listOf(TrainedExercise("$day 1", "Barbell_Bench_Press_-_Medium_Grip", SetGoal(2, 8, 10), sets = sets))))
        app.trainings.end("$day", at.plusSeconds(3600))
    }

    private fun text(day: LocalDate) = DateTimeFormatter.ofPattern(if (day.year == today.year) "d. MMMM" else "d. MMMM yyyy", Locale.GERMAN).format(day)

    private fun shows(text: String) = compose.waitFor { compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    @Before
    fun openHistory() {
        train(today.minusDays(40), 60.0)
        train(today, 80.0)
        scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.waitForText("Verlauf")
        compose.onNodeWithTag("tab_progress").performClick()
    }

    @After
    fun closeApp() {
        scenario?.close()
    }

    @Test
    fun `a tap on a day opens its training, which can be deleted`() {
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        // Der Monat davor ist als Seite des Pagers höchstens für kurze Zeit mit da.
        compose.waitFor { compose.onAllNodes(hasContentDescription("Woche ab ${text(monday)}: 1 von 4 Trainings")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("${text(today)}: Drücken").performClick()
        shows("80 kg × 8, 7")

        compose.onNodeWithText("Training löschen").performScrollTo().performClick()
        compose.onNodeWithText("Wirklich löschen?").performClick()
        compose.waitFor { runBlocking { app.trainings.finished.first() }.map { it.id } == listOf("${today.minusDays(40)}") }
    }

    @Test
    fun `an exercise shows its curve and leads to every training`() {
        compose.waitForText("Übungen")
        compose.onNodeWithText("Übungen").performScrollTo().performClick()
        compose.waitForText("Bankdrücken")
        shows("2 Trainings")
        compose.onNodeWithText("Bankdrücken").performClick()
        compose.waitForText("Volumen")
        // 80 × (1 + 8 / 30) = 101,3
        shows("101,5")
        compose.onNode(hasText("Gewicht") and hasClickAction()).performScrollTo().performClick()
        shows("80")
        val row = hasText(text(today.minusDays(40)))
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(row)
        compose.onNode(row).performClick()
        shows("60 kg × 8, 7")
        assertEquals(2, runBlocking { app.trainings.finished.first() }.size)
    }
}
