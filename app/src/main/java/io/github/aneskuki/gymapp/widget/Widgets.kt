package io.github.aneskuki.gymapp.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontFamily
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.aneskuki.gymapp.AppLink
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.training.NextWorkout
import io.github.aneskuki.gymapp.ui.theme.Waermebild
import java.text.NumberFormat
import java.time.format.TextStyle as DayStyle
import java.util.Date
import kotlinx.coroutines.flow.first

/** Ein Widget, das sich beim Essen, Trainieren und Abgleichen selbst auffrischt. */
abstract class DayWidget : GlanceAppWidget() {
    final override suspend fun provideGlance(context: Context, id: GlanceId) {
        val flow = (context.applicationContext as GymApplication).dayFacts()
        val first = flow.first()
        provideContent {
            val facts by flow.collectAsState(first)
            Content(facts)
        }
    }

    @Composable
    abstract fun Content(facts: DayFacts?)
}

/** Kalorien, Protein, Schritte und das nächste Training. */
class TodayWidget : DayWidget() {
    @Composable
    override fun Content(facts: DayFacts?) = Frame(facts) { day, texts ->
        Column(GlanceModifier.fillMaxSize()) {
            Row(GlanceModifier.defaultWeight().fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                val part = GlanceModifier.defaultWeight()
                Figure(texts.getString(R.string.calories), number(day.kcal, texts), texts.getString(R.string.of_goal, number(day.kcalTarget, texts)), 30.sp, Ink, part.opens(AppLink.Page.FOOD))
                Figure(
                    texts.getString(R.string.protein), texts.getString(R.string.grams, number(day.protein, texts)), texts.getString(R.string.of_goal, texts.getString(R.string.grams, number(day.proteinTarget, texts))),
                    30.sp, Ink, part.opens(AppLink.Page.FOOD),
                )
                Figure(texts.getString(R.string.health_steps), day.steps?.let { number(it, texts) } ?: "–", day.stepsTime(texts), 30.sp, Ink, part.opens(AppLink.Page.STEPS))
            }
            Box(GlanceModifier.fillMaxWidth().background(Colors.panel).padding(horizontal = 16.dp, vertical = 11.dp).opens(AppLink.Page.TRAINING), Alignment.CenterStart) {
                Text(day.nextText(texts), style = style(15.sp, Colors.onPanel), maxLines = 1)
            }
        }
    }
}

/** Nur Kalorien und Protein. */
class FoodWidget : DayWidget() {
    @Composable
    override fun Content(facts: DayFacts?) = Frame(facts) { day, texts ->
        Column(GlanceModifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp).opens(AppLink.Page.FOOD), Alignment.CenterVertically) {
            Figure(texts.getString(R.string.calories), number(day.kcal, texts), texts.getString(R.string.of_goal, number(day.kcalTarget, texts)), 36.sp, Ink)
            val protein = texts.getString(R.string.grams, number(day.protein, texts))
            Text("$protein ${texts.getString(R.string.protein)}", GlanceModifier.padding(top = 4.dp), style(14.sp, Ink, isThin = false), maxLines = 1)
        }
    }
}

/** Dünne helle Schrift auf Schwarz, für den Sperrbildschirm und das Always-on-Display. */
class PlainWidget : DayWidget() {
    @Composable
    override fun Content(facts: DayFacts?) {
        val texts = texts()
        // Schwarz statt der dunklen Farbe des Themes: Dort bleiben die Bildpunkte aus.
        Row(GlanceModifier.fillMaxSize().appWidgetBackground().background(Color.Black).padding(horizontal = 12.dp).opens(AppLink.Page.TODAY), verticalAlignment = Alignment.CenterVertically) {
            val part = GlanceModifier.defaultWeight()
            val color = Colors.onPanel
            Figure(texts.getString(R.string.calories), facts?.let { number(it.kcal, texts) } ?: "–", null, 24.sp, color, part)
            Figure(texts.getString(R.string.protein), facts?.let { texts.getString(R.string.grams, number(it.protein, texts)) } ?: "–", null, 24.sp, color, part)
            Figure(texts.getString(R.string.health_steps), facts?.steps?.let { number(it, texts) } ?: "–", null, 24.sp, color, part)
        }
    }
}

/** Zwei Zeilen für die kleinen Plätze unter der Uhr auf dem Sperrbildschirm. Die Farbe gibt dort das Handy vor. */
class LockWidget : DayWidget() {
    @Composable
    override fun Content(facts: DayFacts?) {
        val texts = texts()
        Column(GlanceModifier.fillMaxSize().appWidgetBackground().padding(horizontal = 4.dp).opens(AppLink.Page.TODAY), Alignment.CenterVertically) {
            Text(texts.getString(R.string.kilocalories, facts?.let { number(it.kcal, texts) } ?: "–"), style = style(16.sp, Color.White, isThin = false), maxLines = 1)
            Text(facts?.let { "${texts.getString(R.string.grams, number(it.protein, texts))} ${texts.getString(R.string.protein)}" } ?: "–", style = style(13.sp, Color.White, isThin = false), maxLines = 1)
        }
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = TodayWidget()
}

class FoodWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = FoodWidget()
}

class PlainWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = PlainWidget()
}

class LockWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = LockWidget()
}

/** Frischt alle Widgets auf, die gerade irgendwo liegen. */
suspend fun updateWidgets(context: Context) {
    val manager = AppWidgetManager.getInstance(context)
    val all = listOf(
        TodayWidget() to TodayWidgetReceiver::class.java, FoodWidget() to FoodWidgetReceiver::class.java,
        PlainWidget() to PlainWidgetReceiver::class.java, LockWidget() to LockWidgetReceiver::class.java,
    )
    all.filter { (_, receiver) -> manager.getAppWidgetIds(ComponentName(context, receiver)).isNotEmpty() }.forEach { (widget, _) -> widget.updateAll(context) }
}

private val Colors = Waermebild.colors
private val Ink = Colors.onBackground

/** Von links wandert die Glut herein, je näher der Tag am Kalorienziel ist. Vor dem Onboarding steht nur der Hinweis darauf. */
@Composable
private fun Frame(facts: DayFacts?, content: @Composable (DayFacts, Context) -> Unit) {
    val texts = texts()
    val share = if (facts == null || facts.kcalTarget <= 0) 0f else (facts.kcal.toFloat() / facts.kcalTarget).coerceIn(0f, 1f)
    val glow = remember(share) { glow(share) }
    val corners = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GlanceModifier.cornerRadius(android.R.dimen.system_app_widget_background_radius) else GlanceModifier
    Box(GlanceModifier.fillMaxSize().appWidgetBackground().background(ImageProvider(glow), ContentScale.FillBounds).then(corners)) {
        if (facts == null) {
            Box(GlanceModifier.fillMaxSize().padding(16.dp).opens(AppLink.Page.TODAY), Alignment.CenterStart) { Text(texts.getString(R.string.widget_empty), style = style(16.sp, Ink)) }
        } else {
            content(facts, texts)
        }
    }
}

@Composable
private fun Figure(label: String, value: String, hint: String?, size: TextUnit, color: Color, modifier: GlanceModifier = GlanceModifier) {
    Column(modifier) {
        Text(label, style = style(12.sp, color, isThin = false), maxLines = 1)
        Text(value, style = style(size, color), maxLines = 1)
        if (hint != null) Text(hint, style = style(12.sp, color, isThin = false), maxLines = 1)
    }
}

/** Widgets können nur Schriften des Systems, die dünne kommt der aus der App am nächsten. */
private fun style(size: TextUnit, color: Color, isThin: Boolean = true) =
    TextStyle(color = ColorProvider(color), fontSize = size, fontFamily = FontFamily(if (isThin) "sans-serif-light" else "sans-serif"))

@Composable
private fun GlanceModifier.opens(page: AppLink.Page) = clickable(actionStartActivity(AppLink(page).intent(LocalContext.current)))

/** Bis Android 12 kennt sonst nur die offene App die gewählte Sprache. */
@Composable
private fun texts(): Context = ContextCompat.getContextForLanguage(LocalContext.current)

private fun number(value: Int, texts: Context) = NumberFormat.getIntegerInstance(texts.resources.configuration.locales[0]).format(value)

private fun DayFacts.stepsTime(texts: Context) =
    if (steps == null || stepsReadAt == null) "" else texts.getString(R.string.widget_steps_at, DateFormat.getTimeFormat(texts).format(Date.from(stepsReadAt)))

private fun DayFacts.nextText(texts: Context) = when (val next = next) {
    null -> texts.getString(R.string.plan_none)
    else -> texts.getString(R.string.widget_next, next.dayName(texts), next.workout.name)
}

private fun NextWorkout.dayName(texts: Context) = when {
    isToday -> texts.getString(R.string.tab_today)
    else -> workout.weekday?.getDisplayName(DayStyle.FULL_STANDALONE, texts.resources.configuration.locales[0]) ?: texts.getString(R.string.widget_soon)
}

/** Klein gezeichnet, beim Strecken wird der Verlauf nur weicher. */
private fun glow(share: Float): Bitmap {
    val bitmap = createBitmap(GLOW_WIDTH, GLOW_HEIGHT)
    val canvas = Canvas(bitmap)
    val (width, height) = GLOW_WIDTH.toFloat() to GLOW_HEIGHT.toFloat()
    val (_, ember, peach) = Colors.heat
    val paint = Paint()
    paint.shader = LinearGradient(0f, 0f, 0f, height, Colors.background.toArgb(), peach.toArgb(), Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, width, height, paint)
    if (share > 0) {
        // Am Rand läuft die Glut weich aus, ohne sichtbare Kante.
        val edge = width * (share * 1.3f)
        val colors = listOf(1f, .6f, .2f, .05f, 0f).map { ember.copy(alpha = it).toArgb() }.toIntArray()
        paint.shader = LinearGradient((edge - width * .8f).coerceAtLeast(0f), 0f, edge, 0f, colors, null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, width, height, paint)
    }
    return bitmap
}

private const val GLOW_WIDTH = 360
private const val GLOW_HEIGHT = 180
