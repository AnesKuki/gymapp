package io.github.aneskuki.gymapp.settings

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.ui.theme.AppTheme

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

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val theme = AppTheme.current
    Column(
        Modifier
            .fillMaxSize()
            .then(theme.pageBackground)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(bottom = 24.dp),
    ) {
        IconButton(onBack, Modifier.padding(8.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_back),
                contentDescription = stringResource(R.string.back),
                tint = theme.colors.onBackground,
            )
        }
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text(
                text = stringResource(R.string.settings),
                style = theme.type.title,
                color = theme.colors.onBackground,
                modifier = Modifier.padding(start = 8.dp).semantics { heading() },
            )
            Text(
                text = stringResource(R.string.language),
                style = theme.type.section,
                color = theme.colors.onBackground,
                modifier = Modifier.padding(start = 8.dp, top = 32.dp, bottom = 8.dp),
            )
            LanguageChoice()
        }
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
            HorizontalDivider(color = theme.colors.line)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(selected, role = Role.RadioButton, onClick = language::apply)
                    .testTag("language_${language.tag.ifEmpty { "system" }}")
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(language.label), style = theme.type.body, color = theme.colors.onBackground)
                if (selected) Box(Modifier.size(10.dp).background(theme.colors.accent, theme.shapes.marker))
            }
        }
        HorizontalDivider(color = theme.colors.line)
    }
}
