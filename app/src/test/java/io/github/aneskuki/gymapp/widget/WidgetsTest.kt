package io.github.aneskuki.gymapp.widget

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.compose
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.data.FoodEntry
import io.github.aneskuki.gymapp.data.HealthValue
import io.github.aneskuki.gymapp.data.SavedProfile
import io.github.aneskuki.gymapp.data.SavedServing
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.domain.food.Serving
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.sampleProfile
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Trägt einen halben Tag ein. */
fun GymApplication.fillDay() = runBlocking {
    healthConnect = { null }
    val today = LocalDate.now()
    database.profileDao().save(SavedProfile(sampleProfile, openStep = null))
    val meal = Serving("meal", "Nudeln", Nutrients(155.0, 12.0, 20.0, 4.0), 800.0, 800.0, isPortions = false)
    database.foodDao().save(FoodEntry("e", today, MealTime.LUNCH, SavedServing(meal), Instant.now()))
    database.healthDao().saveValues(listOf(HealthValue(HealthKind.STEPS, today, 8420.0, Instant.now())))
    plans.change(Plan("p", "Plan", isActive = true, days = listOf(Workout("w", "Push A", today.dayOfWeek, listOf(PlannedExercise("1", "Barbell_Squat")))))) { it }
}

/** Das Widget, wie es der Startbildschirm zeigt. */
fun GymApplication.show(widget: DayWidget, size: DpSize): View {
    val views = runBlocking { widget.compose(this@show, size = size) }
    val density = resources.displayMetrics.density
    val (width, height) = (size.width.value * density).toInt() to (size.height.value * density).toInt()
    return views.apply(this, FrameLayout(this)).apply {
        measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
        layout(0, 0, width, height)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-xhdpi")
class WidgetsTest {
    private val app = ApplicationProvider.getApplicationContext<GymApplication>()

    private fun View.texts(): List<String> = when (this) {
        is TextView -> listOf("$text")
        is ViewGroup -> (0 until childCount).flatMap { getChildAt(it).texts() }
        else -> emptyList()
    }

    @Test
    fun `the large one shows the day and the next workout`() {
        app.fillDay()
        val texts = app.show(TodayWidget(), DpSize(330.dp, 150.dp)).texts()
        listOf("Kalorien", "1.240", "Protein", "96 g", "von 144 g", "Schritte", "8.420", "Heute: Push A").forEach { assertTrue("$it fehlt in $texts", it in texts) }
    }

    @Test
    fun `the small and the plain one show less`() {
        app.fillDay()
        val small = app.show(FoodWidget(), DpSize(160.dp, 150.dp)).texts()
        assertEquals(listOf("Kalorien", "1.240", "96 g Protein"), small.filter { "von" !in it })
        assertEquals(listOf("Kalorien", "1.240", "Protein", "96 g", "Schritte", "8.420"), app.show(PlainWidget(), DpSize(330.dp, 60.dp)).texts())
        assertEquals(listOf("1.240 kcal", "96 g Protein"), app.show(LockWidget(), DpSize(110.dp, 40.dp)).texts())
    }

    @Test
    fun `before the onboarding there is a hint and no made up numbers`() {
        app.healthConnect = { null }
        assertEquals(listOf("Öffne die App und leg dein Profil an."), app.show(TodayWidget(), DpSize(330.dp, 150.dp)).texts())
        assertTrue("1.240" !in app.show(PlainWidget(), DpSize(330.dp, 60.dp)).texts())
    }
}
