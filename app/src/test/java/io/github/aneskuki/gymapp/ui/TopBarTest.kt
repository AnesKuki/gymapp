package io.github.aneskuki.gymapp.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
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

/** Auf jeder Art von Seite bleibt der Zurückknopf beim Scrollen oben links stehen und reagiert. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class TopBarTest {
    @get:Rule
    val compose = createComposeRule()

    private var backs = 0

    private fun check(page: @Composable () -> Unit) {
        compose.setContent { ProvideAppTheme(Waermebild) { page() } }
        val back = compose.onNodeWithContentDescription("Zurück")
        val before = back.assertIsDisplayed().getBoundsInRoot()
        assertTrue("top left: $before", before.left < 32.dp && before.top < 32.dp)

        repeat(2) { compose.onNode(hasScrollAction()).performTouchInput { swipeUp() } }
        compose.waitForIdle()
        compose.onNodeWithText("Zeile 0").assertIsNotDisplayed()
        assertEquals(before, back.assertIsDisplayed().getBoundsInRoot())
        back.performClick()
        assertEquals(1, backs)
    }

    @Composable
    private fun Rows() = repeat(60) { Text("Zeile $it") }

    @Test
    fun `on a plain page`() = check { FormPage("Titel", { backs++ }, buttons = {}) { Rows() } }

    @Test
    fun `on a page with a picture, which stays visible behind the bar`() {
        lateinit var view: View
        check {
            view = LocalView.current
            SubPage("Titel", { backs++ }, Photo.GYMS) { Rows() }
        }
        val besideTitle = compose.runOnIdle {
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            bitmap.getColor(400, 60)
        }
        assertTrue("$besideTitle", besideTitle.red() > besideTitle.blue() + .2f)
    }

    @Test
    fun `on a poster`() = check { PosterPage("Titel", { backs++ }, facts = listOf("0:01", "Studio Nord"), buttons = {}) { Rows() } }

    @Test
    fun `on a long list`() = check {
        ListPage("Titel", { backs++ }, Photo.GYMS, buttons = {}) { row -> items(60) { Text("Zeile $it", row.then(Modifier)) } }
    }
}
