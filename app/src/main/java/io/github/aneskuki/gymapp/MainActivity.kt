package io.github.aneskuki.gymapp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import io.github.aneskuki.gymapp.ui.GymApp
import io.github.aneskuki.gymapp.ui.theme.ProvideAppTheme
import io.github.aneskuki.gymapp.ui.theme.Waermebild

// AppCompatActivity statt ComponentActivity, sonst wirkt die Sprachwahl vor Android 13 nicht.
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent { ProvideAppTheme(Waermebild) { GymApp() } }
    }
}
