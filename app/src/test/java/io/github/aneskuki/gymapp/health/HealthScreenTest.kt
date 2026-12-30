package io.github.aneskuki.gymapp.health

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.aneskuki.gymapp.data.HealthSyncRow
import io.github.aneskuki.gymapp.data.HealthValue
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.ui.theme.ProvideAppTheme
import io.github.aneskuki.gymapp.ui.theme.Waermebild
import java.time.Instant
import java.time.LocalDate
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

    private val synced = mutableListOf<Boolean>()

    private fun show(state: SyncState, values: List<HealthValue> = emptyList()) = compose.setContent {
        val syncs = values.associate { it.kind to HealthSyncRow(it.kind, Instant.now(), hadHistory = true) }
        ProvideAppTheme(Waermebild) { HealthScreen(state, values.groupBy { it.kind }, emptyList(), syncs, { emptySet() }, { synced += it }, onBack = {}) }
    }

    private fun access(vararg kinds: HealthKind, isComplete: Boolean = false) = HealthAccess(kinds.toSet(), hasHistory = isComplete, isComplete = isComplete)

    @Test
    fun `asks for access when nothing is allowed`() {
        show(SyncState(isAvailable = true))

        compose.onNodeWithText("Zugriff erlauben").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Noch nie").assertExists()
        assertEquals(HealthKind.entries.size, compose.onAllNodesWithText("Kein Zugriff").fetchSemanticsNodes().size)
    }

    @Test
    fun `shows what arrived, what is missing, and reads everything again`() {
        val steps = HealthValue(HealthKind.STEPS, LocalDate.now(), 12345.0, Instant.now())
        val typed = HealthValue(HealthKind.WEIGHT, LocalDate.now(), 80.0, Instant.now(), isManual = true)
        show(SyncState(isAvailable = true, access = access(*HealthKind.entries.toTypedArray(), isComplete = true)), listOf(steps, typed))

        compose.onNodeWithText("12.345", substring = true).assertExists()
        // Von Hand Eingetragenes kam nicht aus Samsung Health.
        compose.onNodeWithText("80 kg", substring = true).assertDoesNotExist()
        assertEquals(HealthKind.entries.size - 1, compose.onAllNodesWithText("Nichts gefunden").fetchSemanticsNodes().size)
        compose.onNodeWithText("Zugriff erlauben").assertDoesNotExist()
        compose.onNodeWithText("Alles neu lesen").performScrollTo().performClick()
        assertEquals(listOf(true), synced)
    }

    @Test
    fun `explains when Health Connect is missing`() {
        show(SyncState(isAvailable = false))

        compose.onNodeWithText("Health Connect fehlt", substring = true).assertIsDisplayed()
    }
}
