package io.github.aneskuki.gymapp.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.FinishedRow
import io.github.aneskuki.gymapp.data.WatchWorkout
import io.github.aneskuki.gymapp.domain.calendar.weeks
import io.github.aneskuki.gymapp.health.name
import io.github.aneskuki.gymapp.ui.BarHeight
import io.github.aneskuki.gymapp.ui.MarkedLabel
import io.github.aneskuki.gymapp.ui.MarkerHalf
import io.github.aneskuki.gymapp.ui.Motion
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.Rolling
import io.github.aneskuki.gymapp.ui.SmallText
import io.github.aneskuki.gymapp.ui.Turn
import io.github.aneskuki.gymapp.ui.day
import io.github.aneskuki.gymapp.ui.dayText
import io.github.aneskuki.gymapp.ui.posterSize
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch

private val RowHeight = 54.dp

/** Rechts neben den sieben Tagen, bis an den Rand. */
private val CountWidth = 48.dp

/**
 * Ein Monat als Wärmebild: Je mehr Sätze ein Training hatte, desto höher und heißer steht sein Tag. Rechts zählt jede Woche
 * gegen das Ziel, auch über den Monatswechsel. Geplante Tage sind gestrichelt. Ein Strich unten heißt: Die Uhr hat etwas
 * aufgezeichnet, siehe [moved]. [action] steht oben rechts.
 */
@Composable
fun HeatCalendar(
    trainings: List<FinishedRow>,
    moved: List<WatchWorkout>,
    goal: Int,
    planned: Set<DayOfWeek>,
    onOpen: (FinishedRow) -> Unit,
    onOpenMoved: (LocalDate) -> Unit,
    action: @Composable () -> Unit,
) {
    val theme = AppTheme.current
    val locale = LocalConfiguration.current.locales[0]
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()
    val days = remember(trainings) { trainings.groupBy { it.startedAt.day() } }
    val most = trainings.maxOfOrNull { it.setCount } ?: 0
    val movedDays = remember(moved) { moved.groupBy { it.startedAt.day() } }
    val first = YearMonth.from((days.keys + movedDays.keys).minOrNull() ?: today)
    val count = ChronoUnit.MONTHS.between(first, YearMonth.from(today)).toInt().coerceAtLeast(0) + 1
    val pager = rememberPagerState(count - 1) { count }
    val month = first.plusMonths(pager.currentPage.toLong())

    Column {
        Row(Modifier.fillMaxWidth().height(BarHeight).padding(horizontal = PageMargin), verticalAlignment = Alignment.CenterVertically) {
            val inMonth = trainings.count { YearMonth.from(it.startedAt.day()) == month }
            MarkedLabel(pluralStringResource(R.plurals.trainings, inMonth, inMonth), Modifier.weight(1f))
            action()
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = PageMargin), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            BoxWithConstraints(Modifier.weight(1f)) {
                Rolling(month) { shown ->
                    val name = shown.month.getDisplayName(TextStyle.FULL_STANDALONE, locale) + if (shown.year == today.year) "" else " ${shown.year}"
                    Text(
                        text = name,
                        style = theme.type.title.copy(fontSize = posterSize(name, constraints.maxWidth, largest = 60.dp, wrapped = 24.dp)),
                        color = theme.colors.onBackground,
                        maxLines = 1,
                        modifier = Modifier.semantics { heading() },
                    )
                }
            }
            Turn(R.drawable.ic_back, stringResource(R.string.month_before), isPossible = pager.currentPage > 0) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }
            Turn(R.drawable.ic_forward, stringResource(R.string.month_after), isPossible = pager.currentPage < count - 1) { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }
        }
        Row(Modifier.fillMaxWidth().padding(start = PageMargin, top = 8.dp, bottom = 4.dp).clearAndSetSemantics { }) {
            DayOfWeek.entries.forEach { Small(it.getDisplayName(TextStyle.SHORT_STANDALONE, locale), theme.colors.quiet, Modifier.weight(1f)) }
            Small(stringResource(R.string.week), theme.colors.quiet, Modifier.width(CountWidth))
        }
        val height by animateDpAsState(RowHeight * month.weeks().size, Motion.page())
        HorizontalPager(pager, Modifier.fillMaxWidth().height(height), verticalAlignment = Alignment.Top) { page ->
            // Die Tage wachsen einer nach dem anderen aus ihrer Zeile.
            val grown = remember { Animatable(0f) }
            LaunchedEffect(Unit) { grown.animateTo(1f, tween(900, delayMillis = 100, easing = LinearEasing)) }
            val shown = first.plusMonths(page.toLong())
            Column(Modifier.padding(start = PageMargin)) {
                shown.weeks().forEachIndexed { row, week ->
                    Row {
                        week.forEachIndexed { column, date ->
                            val done = days[date].orEmpty()
                            val delay = (row * 7 + column) / 42f * .6f
                            Day(
                                date = date,
                                done = done,
                                moved = movedDays[date].orEmpty(),
                                heat = if (most == 0) 0f else done.sumOf { it.setCount }.toFloat() / most,
                                isInMonth = YearMonth.from(date) == shown,
                                isToday = date == today,
                                isPlanned = date >= today && date.dayOfWeek in planned,
                                grown = { Motion.EaseOut.transform(((grown.value - delay) / .4f).coerceIn(0f, 1f)) },
                                modifier = Modifier.weight(1f),
                                onOpen = onOpen,
                                onOpenMoved = onOpenMoved,
                            )
                        }
                        WeekCount(week.first(), week.sumOf { days[it].orEmpty().size }, goal, isFuture = week.first() > today)
                    }
                }
            }
        }
        AnimatedVisibility(movedDays.keys.any { YearMonth.from(it) == month }, enter = expandVertically(Motion.page()) + fadeIn(Motion.page()), exit = shrinkVertically(Motion.page()) + fadeOut(Motion.page())) {
            Row(Modifier.padding(start = PageMargin, end = PageMargin, top = 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Box(Modifier.size(20.dp, MovedLine).background(theme.colors.accent))
                SmallText(stringResource(R.string.watch_legend))
            }
        }
    }
}

/** So dick ist der Strich für einen Tag mit Aufzeichnung der Uhr. */
private val MovedLine = 4.dp

@Composable
private fun Small(text: String, color: Color, modifier: Modifier) {
    val style = AppTheme.current.type.label
    BasicText(
        text = text,
        modifier = modifier.padding(horizontal = 2.dp),
        style = style.copy(color = color, textAlign = TextAlign.Center, fontFeatureSettings = "tnum"),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = style.fontSize),
    )
}

@Composable
private fun Day(
    date: LocalDate,
    done: List<FinishedRow>,
    moved: List<WatchWorkout>,
    heat: Float,
    isInMonth: Boolean,
    isToday: Boolean,
    isPlanned: Boolean,
    grown: () -> Float,
    modifier: Modifier,
    onOpen: (FinishedRow) -> Unit,
    onOpenMoved: (LocalDate) -> Unit,
) {
    val colors = AppTheme.current.colors
    val (dark, ember, light) = colors.heat
    val block = when {
        done.isEmpty() -> colors.panel.takeIf { isToday }
        heat > .85f -> dark
        heat > .5f -> ember
        else -> light
    }
    val ink = when {
        block == dark || block == colors.panel -> colors.onPanel
        block != null || isInMonth -> colors.onBackground
        else -> colors.quiet
    }
    val spoken = stringResource(R.string.day_trained, dayText(date), (done.map { it.name } + moved.map { it.name() }).joinToString())
    val open = if (done.isEmpty() && moved.isEmpty()) {
        Modifier.clearAndSetSemantics { }
    } else {
        Modifier.clickable(role = Role.Button) { if (done.isEmpty()) onOpenMoved(date) else onOpen(done.last()) }.semantics(mergeDescendants = true) { contentDescription = spoken }
    }
    Box(
        modifier.height(RowHeight).then(open).drawBehind {
            if (block != null) {
                val height: Dp = 24.dp + (RowHeight - 24.dp) * if (done.isEmpty()) 1f else heat.coerceIn(0f, 1f)
                val top = size.height - height.toPx() * grown()
                drawRect(block, Offset(0f, top), Size(size.width, size.height - top))
            } else if (isPlanned) {
                val gap = 2.dp.toPx()
                drawRect(
                    colors.onBackground, Offset(gap, gap), Size(size.width - 2 * gap, size.height - 2 * gap),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
                )
            }
            if (moved.isNotEmpty()) {
                // Auf einem glühenden Tag wäre ein glühender Strich nicht zu sehen.
                val side = 6.dp.toPx()
                val width = (size.width - 2 * side) * grown()
                drawRect(if (block == null || block == colors.panel) colors.accent else ink, Offset(side, size.height - MovedLine.toPx()), Size(width, MovedLine.toPx()))
            }
        },
    ) {
        if (isToday) Box(Modifier.padding(6.dp).size(MarkerHalf * 2).background(if (done.isEmpty()) colors.accent else ink, AppTheme.current.shapes.marker))
        Small("${date.dayOfMonth}", ink, Modifier.align(Alignment.BottomCenter).padding(bottom = if (moved.isEmpty()) 4.dp else 6.dp).fillMaxWidth())
    }
}

/** Wie viele Trainings die Woche hatte. Ist das Ziel erreicht, glüht eine Marke davor. */
@Composable
private fun WeekCount(monday: LocalDate, count: Int, goal: Int, isFuture: Boolean) {
    val theme = AppTheme.current
    val spoken = pluralStringResource(R.plurals.week_trained, goal, dayText(monday), count, goal)
    Box(Modifier.width(CountWidth).height(RowHeight).semantics(mergeDescendants = true) { if (!isFuture) contentDescription = spoken }, Alignment.BottomCenter) {
        if (isFuture) return@Box
        Column(Modifier.padding(bottom = 4.dp).clearAndSetSemantics { }, Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
            if (count >= goal) Box(Modifier.size(MarkerHalf * 2).background(theme.colors.accent, theme.shapes.marker))
            Small(stringResource(R.string.week_count, count, goal), theme.colors.onBackground, Modifier.fillMaxWidth())
        }
    }
}
