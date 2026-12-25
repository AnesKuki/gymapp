package io.github.aneskuki.gymapp.health

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.ui.res.stringResource
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.Muscle
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.SubPage
import io.github.aneskuki.gymapp.ui.theme.Body
import io.github.aneskuki.gymapp.ui.theme.ProvideAppTheme
import io.github.aneskuki.gymapp.ui.theme.Waermebild

/** Öffnet sich über den Datenschutz-Link in Health Connect. Ohne diese Seite vergibt Android keine Rechte. */
class HealthPrivacyActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            ProvideAppTheme(Waermebild) {
                SubPage(stringResource(R.string.health_privacy_title), onBack = ::finish, Body(hot = setOf(Muscle.CHEST), warm = Muscle.entries.toSet())) {
                    Note(stringResource(R.string.health_privacy_text))
                }
            }
        }
    }
}
