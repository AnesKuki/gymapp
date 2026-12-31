package io.github.aneskuki.gymapp.settings

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.ui.LinkRow
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.Panel
import io.github.aneskuki.gymapp.ui.SubPage
import io.github.aneskuki.gymapp.ui.fullWidth
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo

/** Ein leerer [tag] heißt: Die App folgt der Sprache des Handys. */
private enum class AppLanguage(val tag: String, @param:StringRes val label: Int) {
    SYSTEM("", R.string.language_system),
    GERMAN("de", R.string.language_german),
    ENGLISH("en", R.string.language_english);

    fun apply() = AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))

    companion object {
        fun current(): AppLanguage {
            val chosen = AppCompatDelegate.getApplicationLocales()[0]?.language ?: return SYSTEM
            return entries.find { it.tag == chosen } ?: SYSTEM
        }
    }
}

/** Ohne [onOpenKey] fehlt der Google-Schlüssel. Ist einer da, zeigt [keyEnding] seine letzten vier Zeichen. */
@Composable
fun SettingsScreen(
    keyEnding: String?,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenGyms: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenClaudeExport: () -> Unit,
    onOpenKey: (() -> Unit)?,
    onOpenBackup: () -> Unit,
) {
    SubPage(stringResource(R.string.settings), onBack, Photo.SETTINGS) {
        Panel {
            LinkRow(stringResource(R.string.profile), onOpenProfile)
            LinkRow(stringResource(R.string.gyms_and_devices), onOpenGyms)
            LinkRow(stringResource(R.string.health), onOpenHealth)
            LinkRow(stringResource(R.string.reminders), onOpenReminders)
            LinkRow(stringResource(R.string.claude_export), onOpenClaudeExport)
            if (onOpenKey != null) LinkRow(stringResource(R.string.google_key), onOpenKey, value = keyEnding?.ifEmpty { null }?.let { stringResource(R.string.key_masked, it) })
            LinkRow(stringResource(R.string.backup), onOpenBackup)
        }
        MarkedLabel(stringResource(R.string.language), Modifier.padding(top = 24.dp, bottom = 4.dp))
        LanguageChoice()
    }
}

@Composable
private fun LanguageChoice() {
    val theme = AppTheme.current
    // Ein Wechsel startet die Activity neu, deshalb muss die Auswahl hier nicht beobachtet werden.
    val current = AppLanguage.current()
    Column(Modifier.selectableGroup()) {
        AppLanguage.entries.forEach { language ->
            val selected = language == current
            val warmth = if (selected) Brush.horizontalGradient(theme.colors.heat.drop(1)) else SolidColor(Color.Transparent)
            Box(
                modifier = Modifier
                    .fullWidth()
                    .selectable(selected, role = Role.RadioButton, onClick = language::apply)
                    .testTag("language_${language.tag.ifEmpty { "system" }}")
                    .background(warmth)
                    .heightIn(min = 56.dp)
                    .padding(horizontal = PageMargin, vertical = 6.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(stringResource(language.label), style = theme.type.large, color = theme.colors.onBackground)
            }
        }
    }
}
