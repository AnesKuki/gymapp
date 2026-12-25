package io.github.aneskuki.gymapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.aneskuki.gymapp.ui.GymApp
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import io.github.aneskuki.gymapp.ui.theme.ProvideAppTheme
import io.github.aneskuki.gymapp.ui.theme.Waermebild
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class AppThemeTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    /** Ein zweites Theme, das nur Motiv und Timer austauscht. */
    private object OtherTheme : AppTheme by Waermebild {
        @Composable
        override fun Motif(photo: Photo, title: String, modifier: Modifier) {
            Box(modifier.background(colors.accent)) { Text("Anderes Motiv: $title") }
        }

        @Composable
        override fun RestTimer(remainingSeconds: Int, modifier: Modifier) {
            Text("Anderer Timer", modifier)
        }
    }

    @Test
    fun `a different theme changes the motif without touching the page`() {
        var theme: AppTheme by mutableStateOf(Waermebild)
        compose.setContent { ProvideAppTheme(theme) { GymApp() } }
        compose.waitForText("Verlauf")
        compose.onNodeWithText("Anderes Motiv: Heute").assertDoesNotExist()

        theme = OtherTheme

        compose.onNodeWithText("Anderes Motiv: Heute").assertIsDisplayed()
    }

    @Test
    fun `the rest timer is drawn by the theme`() {
        var theme: AppTheme by mutableStateOf(Waermebild)
        compose.setContent { ProvideAppTheme(theme) { AppTheme.current.RestTimer(92, Modifier) } }
        compose.onNodeWithText("1:32").assertIsDisplayed()

        theme = OtherTheme

        compose.onNodeWithText("Anderer Timer").assertIsDisplayed()
    }
}
