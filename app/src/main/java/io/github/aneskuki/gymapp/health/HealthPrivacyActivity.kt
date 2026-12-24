package io.github.aneskuki.gymapp.health

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.ui.SubPage
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.ProvideAppTheme
import io.github.aneskuki.gymapp.ui.theme.Waermebild

/** Öffnet sich über den Datenschutz-Link in Health Connect. Ohne diese Seite vergibt Android keine Rechte. */
class HealthPrivacyActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            ProvideAppTheme(Waermebild) {
                SubPage(stringResource(R.string.health_privacy_title), onBack = ::finish) {
                    Text(
                        text = stringResource(R.string.health_privacy_text),
                        style = AppTheme.current.type.body,
                        color = AppTheme.current.colors.onBackground,
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp),
                    )
                }
            }
        }
    }
}
