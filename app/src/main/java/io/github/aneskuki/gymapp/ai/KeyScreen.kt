package io.github.aneskuki.gymapp.ai

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.ui.Action
import io.github.aneskuki.gymapp.ui.DeleteButton
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.SecretField
import io.github.aneskuki.gymapp.ui.SectionTitle
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.Value
import io.github.aneskuki.gymapp.ui.theme.Photo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** [attempt] zählt mit, damit derselbe Fehler beim nächsten Mal wieder auffällt. */
data class KeyCheck(val isRunning: Boolean = false, val problem: AiProblem? = null, val attempt: Int = 0)

class KeyViewModel(private val keys: KeyStore, private val gemini: GeminiClient) : ViewModel() {
    /** Leer ohne Schlüssel und `null`, solange er noch lädt. */
    val lastFour = keys.lastFour.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val mutableCheck = MutableStateFlow(KeyCheck())
    val check: StateFlow<KeyCheck> = mutableCheck

    /** Gespeichert wird nur ein Schlüssel, mit dem Google auch antwortet. Bis dahin gilt der alte. */
    fun save(key: String, onSaved: () -> Unit) {
        val before = check.value
        if (before.isRunning) return
        mutableCheck.value = before.copy(isRunning = true, problem = null)
        viewModelScope.launch {
            val problem = try {
                gemini.check(key.trim())
                if (keys.save(key.trim())) null else AiProblem.NOT_SAVED
            } catch (e: AiException) {
                e.problem
            }
            mutableCheck.value = KeyCheck(problem = problem, attempt = before.attempt + 1)
            if (problem == null) onSaved()
        }
    }

    fun forgetProblem() {
        if (!check.value.isRunning) mutableCheck.value = check.value.copy(problem = null)
    }

    fun delete() {
        viewModelScope.launch { keys.delete() }
    }
}

/** Den eigenen Google-Schlüssel eingeben, ändern oder löschen. Vorher steht da, was das bedeutet. */
@Composable
fun KeyScreen(viewModel: KeyViewModel, onSaved: () -> Unit, onBack: () -> Unit) {
    val lastFour by viewModel.lastFour.collectAsState()
    val check by viewModel.check.collectAsState()
    // Nicht rememberSaveable, sonst schreibt Android den Schlüssel in den gesicherten Zustand der App.
    var typed by remember { mutableStateOf("") }
    val haptics = LocalHapticFeedback.current
    val browser = LocalUriHandler.current
    var browserFailed by remember { mutableStateOf(false) }

    FormPage(
        title = stringResource(R.string.google_key),
        onBack = onBack,
        scene = Photo.SETTINGS,
        coverHeight = 230.dp,
        buttons = {
            MainButton(stringResource(if (check.isRunning) R.string.key_checking else R.string.key_check)) {
                viewModel.save(typed) {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onSaved()
                }
            }
        },
    ) {
        Note(stringResource(R.string.key_intro))
        if (!lastFour.isNullOrEmpty()) {
            Value(stringResource(R.string.key_saved), stringResource(R.string.key_masked, lastFour.orEmpty()), Modifier.padding(top = 24.dp))
        }
        SecretField(
            label = stringResource(if (lastFour.isNullOrEmpty()) R.string.key_field else R.string.key_new),
            text = typed,
            onChange = {
                typed = it
                viewModel.forgetProblem()
            },
            error = check.problem?.let { stringResource(it.text) },
            scrollKey = check.attempt.takeIf { check.problem != null },
        )
        SmallText(stringResource(R.string.key_safe), Modifier.padding(top = 8.dp))

        SectionTitle(stringResource(R.string.key_how))
        SmallText(stringResource(R.string.key_steps))
        Action(stringResource(R.string.key_page)) {
            browserFailed = try {
                browser.openUri(KEY_PAGE)
                false
            } catch (_: IllegalArgumentException) {
                true
            }
        }
        if (browserFailed) SmallText(KEY_PAGE, Modifier.padding(top = 8.dp))

        SectionTitle(stringResource(R.string.key_know))
        Column {
            listOf(R.string.key_photos, R.string.key_cost, R.string.key_rules).forEach { SmallText(stringResource(it), Modifier.padding(bottom = 10.dp)) }
        }
        if (!lastFour.isNullOrEmpty()) DeleteButton(stringResource(R.string.key_delete), onDelete = viewModel::delete)
    }
}

private const val KEY_PAGE = "https://aistudio.google.com/api-keys"
