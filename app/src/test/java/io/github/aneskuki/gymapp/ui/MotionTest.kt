package io.github.aneskuki.gymapp.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.ui.theme.Photo
import io.github.aneskuki.gymapp.ui.theme.ProvideAppTheme
import io.github.aneskuki.gymapp.ui.theme.Waermebild
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class MotionTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a number counts up and later goes on from where it was`() {
        var target by mutableIntStateOf(1000)
        var shown = -1
        compose.mainClock.autoAdvance = false
        compose.setContent { shown = countUp(target) }

        assertEquals(0, shown)
        compose.mainClock.advanceTimeBy(300)
        assertTrue("$shown", shown in 1..999)
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(1000, shown)

        compose.runOnIdle { target = 800 }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(300)
        assertTrue("$shown", shown in 801..999)
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(800, shown)
    }

    @Test
    fun `a page that fits the screen gives way and springs back`() {
        compose.setContent { ProvideAppTheme(Waermebild) { SubPage("Titel", onBack = {}, Photo.GYMS) { Note("Kurz") } } }
        assertGivesWay()
    }

    @Test
    fun `a list gives way and springs back`() {
        compose.setContent {
            ProvideAppTheme(Waermebild) { ListPage("Titel", onBack = {}, Photo.GYMS, buttons = {}) { row -> items(100) { Text(if (it == 0) "Kurz" else "$it", row) } } }
        }
        assertGivesWay()
    }

    private fun assertGivesWay() {
        fun top() = compose.onNodeWithText("Kurz").getUnclippedBoundsInRoot().top
        val atRest = top()
        compose.mainClock.autoAdvance = false

        compose.onNode(hasScrollAction()).performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(0f, 40f)) }
        }
        compose.mainClock.advanceTimeByFrame()
        assertTrue("${top()} statt $atRest", top() > atRest + 20.dp)

        compose.onNode(hasScrollAction()).performTouchInput { up() }
        compose.mainClock.advanceTimeBy(3_000)
        assertEquals(atRest, top())
    }
}

/** Im Handy sind Animationen ausgeschaltet. */
@RunWith(RobolectricTestRunner::class)
class NoMotionTest {
    private object Off : MotionDurationScale {
        override val scaleFactor = 0f
    }

    @get:Rule
    val compose = createComposeRule(effectContext = Off)

    @Test
    fun `without animations the number is there at once`() {
        var shown = -1
        compose.mainClock.autoAdvance = false
        compose.setContent { shown = countUp(1000) }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }

        assertEquals(1000, shown)
    }
}
