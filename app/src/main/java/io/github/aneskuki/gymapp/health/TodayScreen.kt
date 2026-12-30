package io.github.aneskuki.gymapp.health

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.HealthValue
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.domain.targets.DailyTargets
import io.github.aneskuki.gymapp.onboarding.hoursText
import io.github.aneskuki.gymapp.onboarding.numberText
import io.github.aneskuki.gymapp.progress.sevenDayAverage
import io.github.aneskuki.gymapp.ui.LinkRow
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.Value
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import java.time.LocalDate
import kotlin.math.roundToInt

/** Der Tag auf einen Blick, für die dunkle Tafel auf „Heute“. Schlaf und Schritte gibt es nur mit Samsung Health. */
@Composable
fun TodayNumbers(
    eaten: Nutrients,
    targets: DailyTargets,
    sleepGoalMinutes: Int,
    /** `null`, solange die Datenbank noch lädt. */
    values: Map<HealthKind, List<HealthValue>>?,
    sync: SyncState,
    /** Schon einmal gelesen. Fehlt der Zugriff jetzt, wurde er entzogen. */
    known: Set<HealthKind>,
    onOpenFood: () -> Unit,
    onOpen: (HealthKind) -> Unit,
    onConnect: () -> Unit,
) {
    val today = LocalDate.now()
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(16.dp)) {
        Tile(stringResource(R.string.calories), numberText(eaten.kcal.roundToInt()), stringResource(R.string.of_goal, numberText(targets.kcal)), (eaten.kcal / targets.kcal).toFloat(), onOpenFood)
        val protein = stringResource(R.string.grams, numberText(eaten.protein.roundToInt()))
        Tile(stringResource(R.string.protein), protein, stringResource(R.string.of_goal, stringResource(R.string.grams, numberText(targets.proteinGrams))), (eaten.protein / targets.proteinGrams).toFloat(), onOpenFood)
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
        @Composable
        fun Measured(kind: HealthKind, goal: Double?, hint: String?) {
            val value = values?.get(kind)?.lastOrNull()?.takeIf { it.day == today }?.value
            val share = if (value == null || goal == null) 0f else (value / goal).toFloat()
            Tile(stringResource(kind.label), value?.let { kind.number(it) } ?: "–", hint ?: stringResource(R.string.not_yet), share) { onOpen(kind) }
        }
        if (HealthKind.SLEEP in sync.access.kinds || HealthKind.SLEEP in values.orEmpty()) {
            Measured(HealthKind.SLEEP, sleepGoalMinutes.toDouble(), stringResource(R.string.of_goal, hoursText(sleepGoalMinutes)))
        }
        if (HealthKind.STEPS in sync.access.kinds || HealthKind.STEPS in values.orEmpty()) {
            // Ein Schrittziel gibt es nicht. Der Balken misst sich am eigenen Schnitt der Woche davor.
            val usual = values?.get(HealthKind.STEPS).orEmpty().filter { it.day < today && it.day >= today.minusDays(7) }.map { it.value }.ifEmpty { null }?.average()
            Measured(HealthKind.STEPS, usual, usual?.let { stringResource(R.string.average_of, numberText(it.roundToInt())) })
        }
        val weights = values?.get(HealthKind.WEIGHT).orEmpty()
        Tile(
            label = stringResource(R.string.weight),
            value = weights.lastOrNull()?.let { HealthKind.WEIGHT.text(it.value) } ?: if (values == null) "–" else stringResource(R.string.weight_add_short),
            hint = when {
                values == null -> ""
                weights.isEmpty() -> stringResource(R.string.not_yet)
                else -> stringResource(R.string.average_of, HealthKind.WEIGHT.text(weights.sevenDayAverage()))
            },
            share = null,
        ) { onOpen(HealthKind.WEIGHT) }
    }
    val isRevoked = known.any { it !in sync.access.kinds }
    // Ob etwas fehlt, weiß die App erst nach dem ersten Abgleich. Die Zeile schiebt sich dann herein, statt zu springen.
    AnimatedVisibility(sync.isAvailable == true && (isRevoked || sync.access.kinds.isEmpty()), enter = expandVertically(Motion.page()) + fadeIn(Motion.page()), exit = shrinkVertically(Motion.page()) + fadeOut(Motion.page())) {
        if (isRevoked) {
            LinkRow(stringResource(R.string.samsung_health), onConnect, value = stringResource(R.string.access_gone))
        } else {
            LinkRow(stringResource(R.string.samsung_connect_reason), onConnect, value = stringResource(R.string.samsung_connect))
        }
    }
}

/** Ein Wert mit seinem Ziel darunter. Der Balken glüht bis dorthin auf, wo der Tag gerade steht. Ohne [share] fehlt er. */
@Composable
private fun RowScope.Tile(label: String, value: String, hint: String, share: Float?, onClick: () -> Unit) {
    var isShown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isShown = true }
    val length by animateFloatAsState(if (isShown) (share ?: 0f).coerceIn(0f, 1f) else 0f, tween(900, easing = Motion.EaseOut))
    Column(Modifier.weight(1f).clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp)) {
        Value(label, value, isOneLine = true)
        if (share != null) AppTheme.current.Progress(0f, length, Modifier.padding(top = 6.dp, bottom = 6.dp).height(6.dp)) else SmallText("", Modifier.height(18.dp))
        SmallText(hint)
    }
}
