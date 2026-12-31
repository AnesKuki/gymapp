package io.github.aneskuki.gymapp.exchange

import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.OwnExercise
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.gym.replacements
import io.github.aneskuki.gymapp.domain.gym.with
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.exercises.isGerman
import io.github.aneskuki.gymapp.exercises.toExercise
import io.github.aneskuki.gymapp.nutrition.ScannerException
import io.github.aneskuki.gymapp.plans.body
import io.github.aneskuki.gymapp.plans.dayCount
import io.github.aneskuki.gymapp.plans.facts
import io.github.aneskuki.gymapp.plans.label
import io.github.aneskuki.gymapp.training.Replacements
import io.github.aneskuki.gymapp.training.nameOf
import io.github.aneskuki.gymapp.ui.CheckRow
import io.github.aneskuki.gymapp.ui.ErrorText
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.crossfade
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import io.github.aneskuki.gymapp.ui.theme.Pillar
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Holt einen Plan aus einem QR-Code oder einer Datei. [file] ist eine, die schon in einer anderen App angetippt wurde. */
@Composable
fun PlanImportScreen(
    catalog: ExerciseCatalog,
    /** Was es dort gibt, wo man sonst trainiert, und wie der Ort heißt. */
    devices: Set<Device>,
    placeName: String,
    complaints: Set<Complaint>,
    hasActivePlan: Boolean,
    file: Uri?,
    scan: suspend () -> String?,
    onTake: (Plan, List<OwnExercise>) -> Unit,
    onBack: () -> Unit,
) {
    val files = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    // Als Text, damit der Plan auch dann noch da ist, wenn Android die App zwischendurch beendet.
    var read by rememberSaveable { mutableStateOf<String?>(null) }
    var problem by rememberSaveable { mutableStateOf<Int?>(null) }
    var attempts by rememberSaveable { mutableIntStateOf(0) }
    var working by remember { mutableStateOf<Job?>(null) }
    val shared = remember(read) { read?.let(PlanFormat::read) }

    fun work(load: suspend () -> String?) {
        if (working?.isActive == true) return
        working = scope.launch {
            problem = try {
                load()?.let { read = it }
                null
            } catch (e: PlanFormatException) {
                if (e.problem == PlanProblem.TOO_NEW) R.string.plan_too_new else R.string.plan_unknown
            } catch (_: ScannerException) {
                R.string.plan_scan_failed
            } catch (_: IOException) {
                R.string.backup_open_failed
            } catch (_: SecurityException) {
                R.string.backup_open_failed
            }
            attempts++
        }
    }
    LaunchedEffect(file) { if (file != null && read == null) work { files.readPlan(file) } }
    val opener = rememberLauncherForActivityResult(OpenDocument()) { if (it != null) work { files.readPlan(it) } }

    AnimatedContent(shared, transitionSpec = { crossfade() }) { found ->
        if (found != null) {
            BackHandler { read = null }
            FoundPlan(found, catalog, devices, placeName, complaints, hasActivePlan, onTake, onBack = { read = null })
            return@AnimatedContent
        }
        FormPage(
            title = stringResource(R.string.plan_get),
            onBack = onBack,
            scene = Photo.PICK,
            buttons = {
                ErrorText(problem?.let { stringResource(it) }, attempts.takeIf { problem != null })
                MainButton(stringResource(R.string.qr_scan)) { work { scan()?.let(PlanFormat::unpackQr) } }
                SecondButton(stringResource(R.string.plan_open_file), { opener.launch(arrayOf("*/*")) })
            },
        ) {
            Note(stringResource(R.string.plan_get_note))
        }
    }
}

@Composable
private fun FoundPlan(
    shared: SharedPlan,
    known: ExerciseCatalog,
    devices: Set<Device>,
    placeName: String,
    complaints: Set<Complaint>,
    hasActivePlan: Boolean,
    onTake: (Plan, List<OwnExercise>) -> Unit,
    onBack: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val isGerman = isGerman()
    // Was es hier schon gibt, bleibt, wie es ist.
    val new = remember(shared, known) { shared.own.distinctBy { it.id }.filter { known[it.id] == null } }
    val catalog = remember(new, known) { if (new.isEmpty()) known else ExerciseCatalog(known.find() + new.map { it.toExercise() }, isGerman) }
    val (plan, unknown) = remember(shared, catalog) { shared.plan.onlyKnown(catalog) }
    val replacements = remember(plan, catalog, devices, complaints) { plan.days.associate { it.id to it.replacements(devices, complaints, catalog) } }
    var kept by remember(plan) { mutableStateOf(emptyList<String>()) }
    var isActive by rememberSaveable { mutableStateOf(!hasActivePlan) }
    val days = plan.days.map { day -> day.with(replacements.getValue(day.id).filter { it.plannedId !in kept }) }

    FormPage(
        title = plan.name,
        onBack = onBack,
        scene = Pillar(days.body(catalog), plan.dayCount()),
        coverHeight = 320.dp,
        buttons = {
            MainButton(stringResource(R.string.plan_take)) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onTake(plan.copy(days = days, isActive = isActive), new)
            }
            SecondButton(stringResource(R.string.cancel), onBack)
        },
    ) {
        if (unknown > 0) Note(pluralStringResource(R.plurals.plan_unknown_exercises, unknown, unknown))
        days.forEachIndexed { order, day -> DayOutline(day, catalog, Modifier.riseIn(order)) }
        if (new.isNotEmpty()) Note(stringResource(R.string.plan_own_exercises, new.joinToString { it.name }))
        val all = replacements.values.flatten()
        if (all.isNotEmpty()) {
            Replacements(stringResource(R.string.plan_replace_title), placeName, all, kept, isPicked = false) { id, isReplaced -> kept = if (isReplaced) kept - id else kept + id }
        }
        GroupTitle(stringResource(R.string.plan_start_using))
        CheckRow(stringResource(R.string.plan_use), isActive) { isActive = it }
    }
}

/** Ein Tag mit allen Übungen, zum schnellen Überfliegen. */
@Composable
private fun DayOutline(day: Workout, catalog: ExerciseCatalog, modifier: Modifier) {
    val theme = AppTheme.current
    Column(modifier) {
        GroupTitle(day.name)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(24.dp)) { (listOfNotNull(day.weekday?.label()) + day.facts()).forEach { MarkedLabel(it) } }
        Text(day.exercises.map { catalog.nameOf(it.exerciseId) }.joinToString(), Modifier.padding(top = 10.dp), theme.colors.onBackground, style = theme.type.body)
    }
}

/** Prüft die Datei gleich mit. */
private suspend fun ContentResolver.readPlan(file: Uri): String = withContext(Dispatchers.IO) {
    val text = (openInputStream(file) ?: throw IOException("Keine Quelle")).use { input ->
        val content = ByteArray(PlanFormat.MAX_BYTES + 1)
        var size = 0
        while (size < content.size) {
            val count = input.read(content, size, content.size - size)
            if (count < 0) break
            size += count
        }
        if (size > PlanFormat.MAX_BYTES) throw PlanFormatException(PlanProblem.NOT_A_PLAN)
        String(content, 0, size)
    }
    PlanFormat.read(text)
    text
}
