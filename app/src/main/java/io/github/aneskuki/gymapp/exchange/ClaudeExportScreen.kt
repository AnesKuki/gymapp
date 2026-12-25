package io.github.aneskuki.gymapp.exchange

import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.ui.Action
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.SubPage
import io.github.aneskuki.gymapp.ui.theme.Photo
import kotlinx.coroutines.launch
import java.io.IOException

/** Teilt vorerst nur erfundene Zahlen und klärt so, was die Claude-App annimmt. Der echte Export folgt in Aufgabe 25. */
@Composable
fun ClaudeExportScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val sheet = remember(context) { ShareSheet(context) }
    val sample = remember(resources) { resources.openRawResource(R.raw.claude_sample).reader().use { it.readText() } }
    val question = stringResource(R.string.claude_photo_question)
    var withQuestion by rememberSaveable { mutableStateOf(false) }
    var photoFailed by rememberSaveable { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(PickVisualMedia()) { photo: Uri? ->
        if (photo != null) {
            scope.launch {
                try {
                    val source = ImageDecoder.createSource(context.contentResolver, photo)
                    context.startActivity(sheet.photo(source, question.takeIf { withQuestion }))
                } catch (_: IOException) {
                    photoFailed = true
                }
            }
        }
    }
    fun sharePhoto(question: Boolean) {
        withQuestion = question
        photoFailed = false
        photoPicker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
    }

    SubPage(stringResource(R.string.claude_export), onBack, Photo.PROGRESS) {
        Note(stringResource(R.string.claude_intro))
        Action(stringResource(R.string.claude_share_text)) { context.startActivity(sheet.text(sample)) }
        Action(stringResource(R.string.claude_share_markdown)) {
            context.startActivity(sheet.textFile("gym-test.md", "text/markdown", sample))
        }
        Action(stringResource(R.string.claude_share_text_file)) {
            context.startActivity(sheet.textFile("gym-test.txt", "text/plain", sample))
        }
        Note(stringResource(R.string.claude_check))

        Note(stringResource(R.string.claude_photo_intro))
        Action(stringResource(R.string.claude_share_photo)) { sharePhoto(question = false) }
        Action(stringResource(R.string.claude_share_photo_question)) { sharePhoto(question = true) }
        if (photoFailed) Note(stringResource(R.string.claude_photo_failed))
    }
}
