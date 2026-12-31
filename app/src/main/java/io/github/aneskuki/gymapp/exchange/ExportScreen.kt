package io.github.aneskuki.gymapp.exchange

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.ui.CheckLinkRow
import io.github.aneskuki.gymapp.ui.FormPage
import io.github.aneskuki.gymapp.ui.GroupTitle
import io.github.aneskuki.gymapp.ui.ListPage
import io.github.aneskuki.gymapp.ui.MainButton
import io.github.aneskuki.gymapp.ui.Note
import io.github.aneskuki.gymapp.ui.OneOf
import io.github.aneskuki.gymapp.ui.SecondButton
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.crossfade
import io.github.aneskuki.gymapp.ui.riseIn
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Stellt eine Textdatei zusammen, mit der Claude Fragen zum eigenen Training beantworten kann. */
@Composable
fun ExportScreen(facts: ExportFacts, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()
    var span by rememberSaveable { mutableStateOf(ExportSpan.QUARTER) }
    var left by rememberSaveable { mutableStateOf(emptyList<ExportPart>()) }
    var isShown by rememberSaveable { mutableStateOf(false) }
    var saved by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val parts = ExportPart.entries.toSet() - left.toSet()
    val exported = rememberExport(facts, parts, span)
    val name = "gym-$today.md"

    val saver = rememberLauncherForActivityResult(CreateDocument("text/markdown")) { target: Uri? ->
        if (target == null || exported == null) return@rememberLauncherForActivityResult
        scope.launch {
            saved = try {
                withContext(Dispatchers.IO) { (context.contentResolver.openOutputStream(target, "wt") ?: throw IOException("Kein Ziel")).use { it.write(exported.toByteArray()) } }
                true
            } catch (_: IOException) {
                false
            } catch (_: SecurityException) {
                false
            }
        }
    }

    AnimatedContent(isShown, transitionSpec = { crossfade() }) { showsText ->
        if (showsText) {
            TextPage(stringResource(R.string.export_text), exported.orEmpty()) { isShown = false }
            return@AnimatedContent
        }
        FormPage(
            title = stringResource(R.string.claude_export),
            onBack = onBack,
            scene = Photo.PROGRESS,
            buttons = {
                MainButton(stringResource(R.string.export_share)) { if (exported != null) context.startActivity(ShareSheet(context).textFile(name, "text/markdown", exported)) }
                SecondButton(stringResource(R.string.export_save), { if (exported != null) saver.launch(name) })
            },
        ) {
            saved?.let { Note(stringResource(if (it) R.string.export_saved else R.string.backup_save_failed)) }
            Note(stringResource(R.string.export_intro_note))
            GroupTitle(stringResource(R.string.export_span))
            OneOf(ExportSpan.entries, span, { stringResource(it.label) }) { span = it }
            GroupTitle(stringResource(R.string.export_parts))
            PartRows(facts, ExportPart.entries, parts, span) { part, isOn -> left = if (isOn) left - part else left + part }
            SecondButton(stringResource(R.string.export_look), { isShown = true }, Modifier.padding(top = 16.dp))
            GroupTitle(stringResource(R.string.health_privacy_title))
            SmallText(stringResource(R.string.export_privacy), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
}

/** Der fertige Text, `null`, solange er noch entsteht. */
@Composable
fun rememberExport(facts: ExportFacts, parts: Set<ExportPart>, span: ExportSpan): String? {
    val resources = LocalResources.current
    val today = LocalDate.now()
    return produceState<String?>(null, facts, parts, span, today) {
        value = null
        value = withContext(Dispatchers.Default) { MarkdownExporter(resources, facts, today).write(parts, span) }
    }.value
}

/** Was mitgeht, mit dem, was davon da ist. */
@Composable
fun PartRows(facts: ExportFacts, options: List<ExportPart>, parts: Set<ExportPart>, span: ExportSpan, onChange: (ExportPart, Boolean) -> Unit) {
    val first = remember(span) { span.first(LocalDate.now()) }
    val data = facts.data
    Column {
        options.forEachIndexed { order, part ->
            val count = when (part) {
                ExportPart.TRAININGS -> data.trainings.count { it >= first }
                ExportPart.FOOD -> data.food.count { it.day >= first }
                ExportPart.BODY -> (data.sleep + data.weight + data.steps).filter { it.day >= first }.distinctBy { it.day }.size
                else -> null
            }
            val hint = when (part) {
                ExportPart.TRAININGS, ExportPart.FOOD, ExportPart.BODY -> stringResource(R.string.export_days_there, numberText(count ?: 0))
                ExportPart.PLAN -> facts.plan?.name ?: stringResource(R.string.plan_none)
                ExportPart.PROFILE, ExportPart.REPORT -> null
            }
            Column(Modifier.riseIn(order)) { CheckLinkRow(stringResource(part.label), hint, bar = null, part in parts, { onChange(part, it) }, onOpen = null) }
        }
    }
}

/** Der ganze Text zum Nachlesen, bevor er das Handy verlässt. */
@Composable
fun TextPage(title: String, text: String, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val theme = AppTheme.current
    val lines = remember(text) { text.lines().filter { it.isNotBlank() && !it.startsWith("| ---") } }
    ListPage(title, onBack, Photo.PROGRESS, buttons = {}) { row ->
        items(lines) { line ->
            val isTitle = line.startsWith("#")
            Text(
                text = line.trimStart('#', ' ').trim('|', ' '),
                modifier = row.padding(top = if (isTitle) 20.dp else 4.dp),
                color = theme.colors.onBackground,
                style = if (isTitle) theme.type.section else theme.type.label,
            )
        }
    }
}
