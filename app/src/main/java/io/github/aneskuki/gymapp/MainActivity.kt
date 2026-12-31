package io.github.aneskuki.gymapp

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.aneskuki.gymapp.ui.GymApp
import io.github.aneskuki.gymapp.ui.theme.ProvideAppTheme
import io.github.aneskuki.gymapp.ui.theme.Waermebild

// AppCompatActivity statt ComponentActivity, sonst wirkt die Sprachwahl vor Android 13 nicht.
class MainActivity : AppCompatActivity() {
    private var link by mutableStateOf<AppLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // Beim Drehen kommt derselbe Aufruf noch einmal, dann ist die Seite schon offen.
        if (savedInstanceState == null) link = AppLink.of(intent)
        setContent { ProvideAppTheme(Waermebild) { GymApp(link, onLinkOpened = { link = null }) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        AppLink.of(intent)?.let { link = it }
    }
}
