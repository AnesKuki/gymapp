package io.github.aneskuki.gymapp.nutrition

import android.content.ActivityNotFoundException
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.ai.AiException
import io.github.aneskuki.gymapp.ai.AiProblem
import io.github.aneskuki.gymapp.ai.GeminiClient
import io.github.aneskuki.gymapp.ai.KeyStore
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.domain.food.Serving
import io.github.aneskuki.gymapp.exchange.smallPhoto
import io.github.aneskuki.gymapp.ui.ErrorText
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.NameField
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.theme.Photo
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Vom Foto bis zur Schätzung. [foods] ist leer, solange es keine gibt. */
data class PhotoEstimate(
    val photo: ImageBitmap? = null,
    val isPhotoBroken: Boolean = false,
    val isRunning: Boolean = false,
    val problem: AiProblem? = null,
    val foods: List<Serving> = emptyList(),
    /** Zählt mit, damit derselbe Fehler beim nächsten Mal wieder auffällt. */
    val attempt: Int = 0,
)

class PhotoEstimateViewModel(private val keys: KeyStore, private val gemini: GeminiClient, private val isGerman: Boolean) : ViewModel() {
    private val mutableState = MutableStateFlow(PhotoEstimate())
    val state: StateFlow<PhotoEstimate> = mutableState

    /** Was an Google geht. Es liegt nur im Arbeitsspeicher. */
    private var jpeg = ByteArray(0)
    private var job: Job? = null

    fun clear() {
        job?.cancel()
        jpeg = ByteArray(0)
        mutableState.value = PhotoEstimate()
    }

    /** [onRead] läuft danach in jedem Fall. */
    fun load(source: ImageDecoder.Source, onRead: () -> Unit = {}) {
        clear()
        job = viewModelScope.launch {
            mutableState.value = try {
                jpeg = smallPhoto(source, MAX_EDGE)
                PhotoEstimate(BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)?.asImageBitmap())
            } catch (_: IOException) {
                PhotoEstimate(isPhotoBroken = true)
            } finally {
                onRead()
            }
        }
    }

    fun estimate(hint: String) {
        if (state.value.isRunning) return
        mutableState.update { it.copy(isRunning = true, problem = null) }
        job = viewModelScope.launch {
            val before = state.value
            mutableState.value = try {
                val key = keys.read() ?: throw AiException(AiProblem.WRONG_KEY)
                before.copy(isRunning = false, foods = gemini.estimate(key, jpeg, hint, isGerman))
            } catch (e: AiException) {
                before.copy(isRunning = false, problem = e.problem, attempt = before.attempt + 1)
            }
        }
    }

    fun change(serving: Serving) = mutableState.update { state -> state.copy(foods = state.foods.map { if (it.foodId == serving.foodId) serving else it }) }

    fun remove(foodId: String) = mutableState.update { state -> state.copy(foods = state.foods.filter { it.foodId != foodId }) }

    /** Zurück zum selben Foto, um es mit einem anderen Satz noch einmal zu versuchen. */
    fun forgetFoods() = mutableState.update { it.copy(foods = emptyList()) }

    private companion object {
        /** Reicht, um Essen zu erkennen, und bleibt weit unter einem Cent. */
        const val MAX_EDGE = 1024
    }
}

/** Ein Foto aufnehmen oder auswählen, schätzen lassen und erst nach dem Prüfen eintragen. Von jedem Fehler aus geht es mit [onByHand] ohne KI weiter. */
@Composable
fun PhotoEstimateScreen(viewModel: PhotoEstimateViewModel, onOpen: (Serving) -> Unit, onAdd: (List<Serving>) -> Unit, onByHand: () -> Unit, onOpenKey: () -> Unit, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    var hint by rememberSaveable { mutableStateOf("") }
    val haptics = LocalHapticFeedback.current

    val context = LocalContext.current
    val cameraFile = File(context.cacheDir, "share/meal.jpg")
    val camera = rememberLauncherForActivityResult(TakePicture()) { isTaken ->
        // Das große Foto mit dem Aufnahmeort bleibt nicht liegen.
        if (isTaken) viewModel.load(ImageDecoder.createSource(cameraFile)) { cameraFile.delete() } else cameraFile.delete()
    }
    val gallery = rememberLauncherForActivityResult(PickVisualMedia()) { photo: Uri? ->
        if (photo != null) viewModel.load(ImageDecoder.createSource(context.contentResolver, photo))
    }
    var failedCameras by rememberSaveable { mutableIntStateOf(0) }

    FormPage(
        title = stringResource(R.string.photo_title),
        onBack = onBack,
        scene = Photo.PLATE,
        coverHeight = 230.dp,
        buttons = {
            if (state.photo == null) {
                Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp)) {
                    Tool(R.drawable.ic_camera, stringResource(R.string.photo_take), Modifier.weight(1f)) {
                        cameraFile.parentFile?.mkdirs()
                        try {
                            camera.launch(FileProvider.getUriForFile(context, "${context.packageName}.share", cameraFile))
                            failedCameras = 0
                        } catch (_: ActivityNotFoundException) {
                            failedCameras++
                        }
                    }
                    Tool(R.drawable.ic_image, stringResource(R.string.photo_choose), Modifier.weight(1f)) { gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
                }
            } else if (state.foods.isEmpty()) {
                MainButton(stringResource(if (state.isRunning) R.string.photo_estimating else R.string.photo_estimate)) { viewModel.estimate(hint) }
                if (state.problem != null) SecondButton(stringResource(R.string.photo_by_hand), onByHand)
            } else {
                MainButton(stringResource(R.string.food_add)) {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onAdd(state.foods)
                }
            }
        },
    ) {
        val photo = state.photo
        if (photo == null) {
            Note(stringResource(R.string.photo_intro))
            SmallText(stringResource(R.string.photo_privacy), Modifier.padding(top = 12.dp))
            val error = if (state.isPhotoBroken) R.string.claude_photo_failed else R.string.camera_failed.takeIf { failedCameras > 0 }
            ErrorText(error?.let { stringResource(it) }, failedCameras)
            return@FormPage
        }
        Column(Modifier.animateContentSize(Motion.page())) {
            if (state.foods.isNotEmpty()) NutrientsHead(state.foods.fold(Nutrients()) { sum, food -> sum + food.nutrients })
            Image(
                bitmap = photo,
                contentDescription = stringResource(R.string.photo_description),
                modifier = Modifier.padding(top = 24.dp).fillMaxWidth().height(if (state.foods.isEmpty()) 280.dp else 150.dp).then(if (state.isRunning) Modifier.heatSweep(strength = .6f) else Modifier),
                contentScale = ContentScale.Crop,
            )
            if (state.foods.isEmpty()) {
                ErrorText(state.problem?.let { stringResource(it.text) }, state.attempt)
                if (state.problem?.isAboutKey == true) SecondButton(stringResource(R.string.photo_key), onOpenKey, Modifier.padding(top = 8.dp))
                NameField(stringResource(R.string.photo_hint), hint, { hint = it }, maxLength = 200)
                SmallText(stringResource(R.string.photo_hint_example), Modifier.padding(top = 6.dp))
                if (!state.isRunning) SecondButton(stringResource(R.string.photo_other), viewModel::clear, Modifier.padding(top = 16.dp))
            } else {
                SmallText(stringResource(R.string.photo_result), Modifier.padding(top = 12.dp, bottom = 8.dp))
                val most = state.foods.maxOf { it.nutrients.kcal }
                state.foods.forEachIndexed { order, food -> key(food.foodId) { ServingRow(food, order, most, isEstimate = false) { onOpen(food) } } }
                SecondButton(stringResource(R.string.photo_again), viewModel::forgetFoods, Modifier.padding(top = 8.dp))
            }
        }
    }
}
