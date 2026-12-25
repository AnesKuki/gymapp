package io.github.aneskuki.gymapp.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.ui.theme.AppTheme

/** Seite mit Zurück-Pfeil und Titel, zum Beispiel die Einstellungen. */
@Composable
fun SubPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val theme = AppTheme.current
    Column(
        Modifier
            .fillMaxSize()
            .then(theme.pageBackground)
            .statusBarsPadding()
            .bouncyScroll()
            .padding(bottom = 24.dp),
    ) {
        IconAction(R.drawable.ic_back, stringResource(R.string.back), onBack, Modifier.padding(8.dp))
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text(
                text = title,
                style = theme.type.title,
                color = theme.colors.onBackground,
                modifier = Modifier.padding(start = 8.dp).semantics { heading() },
            )
            content()
        }
    }
}

/** Ein Symbol zum Antippen. */
@Composable
fun IconAction(@DrawableRes icon: Int, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.size(48.dp).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), description, tint = AppTheme.current.colors.onBackground)
    }
}

@Composable
fun Note(text: String) {
    val theme = AppTheme.current
    Text(text, style = theme.type.body, color = theme.colors.onBackground, modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp))
}

@Composable
fun Action(label: String, onClick: () -> Unit) {
    val theme = AppTheme.current
    Box(
        modifier = Modifier
            .padding(top = 16.dp)
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .background(theme.colors.panel, theme.shapes.control)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(label, style = theme.type.section, color = theme.colors.onPanel)
    }
}

/** Zeile, die eine andere Seite öffnet, auf Wunsch mit dem jetzigen Wert. */
@Composable
fun LinkRow(label: String, onClick: () -> Unit, value: String? = null, hint: String? = null) {
    val theme = AppTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = theme.type.section, color = theme.colors.onBackground)
            if (hint != null) SmallText(hint)
        }
        if (value != null) {
            Text(value, style = theme.type.body, color = theme.colors.onBackground, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        }
        Icon(painterResource(R.drawable.ic_forward), contentDescription = null, tint = theme.colors.onBackground)
    }
    HorizontalDivider(color = theme.colors.line)
}
