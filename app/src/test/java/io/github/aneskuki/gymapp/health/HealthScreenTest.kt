package io.github.aneskuki.gymapp.health

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.aneskuki.gymapp.ui.theme.ProvideAppTheme
import io.github.aneskuki.gymapp.ui.theme.Waermebild
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class HealthScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var requests = 0

    private fun show(state: HealthState) = compose.setContent {
        ProvideAppTheme(Waermebild) { HealthContent(state, onBack = {}, onRequestAccess = { requests++ }, onReload = {}) }
    }

    @Test
    fun `asks for access when nothing is allowed`() {
        show(HealthState.Loaded(HealthOverview(Reading.NotAllowed, Reading.NotAllowed, Reading.NotAllowed, historyAllowed = false)))

        compose.onNodeWithText("Zugriff erlauben").performClick()

        assertEquals(1, requests)
    }

    @Test
    fun `shows values with their dates in German format`() {
        val night = SleepNight(
            Instant.parse("2024-06-28T22:30:00Z").atZone(ZoneOffset.UTC),
            Instant.parse("2024-06-29T06:15:00Z").atZone(ZoneOffset.UTC),
        )
        show(
            HealthState.Loaded(
                HealthOverview(
                    steps = Reading.Found(StepsDay(LocalDate.of(2024, 6, 30), 12345), StepsDay(LocalDate.of(2024, 4, 2), 3000)),
                    sleep = Reading.Found(night, night),
                    weight = Reading.Empty,
                    historyAllowed = true,
                ),
            ),
        )

        compose.onNodeWithText("12.345 Schritte").assertIsDisplayed()
        compose.onNodeWithText("30.06.2024", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Zugriff erlauben").assertDoesNotExist()
    }

    @Test
    fun `explains why steps cannot be counted`() {
        val day = StepsDay(LocalDate.of(2024, 6, 30), null)
        show(HealthState.Loaded(HealthOverview(Reading.Found(day, day), Reading.Empty, Reading.Empty, historyAllowed = true)))

        compose.onAllNodesWithText("Datenquellen und Priorität", substring = true).assertCountEquals(2)
        compose.onNodeWithText("0 Schritte").assertDoesNotExist()
    }

    @Test
    fun `explains when Health Connect is missing`() {
        show(HealthState.Unavailable)

        compose.onNodeWithText("Health Connect fehlt", substring = true).assertIsDisplayed()
    }
}
