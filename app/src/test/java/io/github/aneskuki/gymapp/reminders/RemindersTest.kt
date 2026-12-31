package io.github.aneskuki.gymapp.reminders

import android.app.AlarmManager
import android.app.NotificationManager
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import io.github.aneskuki.gymapp.AppLink
import io.github.aneskuki.gymapp.FinishedOnboarding
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.data.FoodEntry
import io.github.aneskuki.gymapp.data.Reminder
import io.github.aneskuki.gymapp.data.SavedServing
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.domain.food.Serving
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.reminder.ReminderKind
import io.github.aneskuki.gymapp.domain.training.NextWorkout
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import io.github.aneskuki.gymapp.widget.DayFacts
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class RemindersTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<GymApplication>().apply { healthConnect = { null } }
    private val alarms get() = shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms
    private val notes get() = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications
    private val push = NextWorkout(Workout("w", "Push", DayOfWeek.MONDAY), isToday = true)
    private val facts = DayFacts(1200, 2400, 60, 150, 5000, null, push, hasTrainedToday = false, hasWeek = true)

    private fun millis(time: LocalDateTime) = time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test
    fun `only what is on rings, each at its next time`() {
        // Ein Donnerstag, 18 Uhr.
        val now = LocalDate.of(2026, 12, 31).atTime(18, 0)
        val all = listOf(Reminder(ReminderKind.TRAINING, isOn = true), Reminder(ReminderKind.FOOD, isOn = true), Reminder(ReminderKind.REPORT, 8 * 60, isOn = true))
        ReminderAlarms(app).set(all, now)
        val expected = listOf(LocalDate.of(2026, 12, 31).atTime(20, 0), LocalDate.of(2027, 1, 1).atTime(17, 0), LocalDate.of(2027, 1, 4).atTime(8, 0))
        assertEquals(expected.map(::millis), alarms.map { it.triggerAtMs }.sorted())

        ReminderAlarms(app).set(all.map { it.copy(isOn = it.kind == ReminderKind.FOOD) }, now)
        assertEquals(listOf(millis(expected.first())), alarms.map { it.triggerAtMs })
    }

    @Test
    fun `it stays quiet when there is nothing to say`() {
        fun title(kind: ReminderKind, facts: DayFacts) = kind.message(facts, app)?.first
        assertEquals("Heute ist Training", title(ReminderKind.TRAINING, facts))
        assertNull(title(ReminderKind.TRAINING, facts.copy(hasTrainedToday = true)))
        assertNull(title(ReminderKind.TRAINING, facts.copy(next = push.copy(isToday = false))))
        // Ohne Wochentage weiß die App nicht, ob heute Training ist.
        assertNull(title(ReminderKind.TRAINING, facts.copy(next = NextWorkout(Workout("w", "Push"), isToday = true))))
        assertNull(title(ReminderKind.TRAINING, facts.copy(next = null)))

        assertEquals("Bisher stehen 1200 von 2400 kcal in deinem Tagebuch.", ReminderKind.FOOD.message(facts, app)?.second)
        assertEquals("Für heute steht noch nichts in deinem Tagebuch.", ReminderKind.FOOD.message(facts.copy(kcal = 0), app)?.second)
        assertNull(title(ReminderKind.FOOD, facts.copy(kcal = 2200)))
        assertNotNull(title(ReminderKind.REPORT, facts))
        assertNull(title(ReminderKind.REPORT, facts.copy(hasWeek = false)))
    }

    @Test
    fun `a ring notifies, opens the right page and sets the next one`() = runBlocking {
        app.database.reminderDao().save(Reminder(ReminderKind.FOOD, isOn = true))
        val serving = Serving("F503100", "Banane", Nutrients(79.0, 1.3, 15.9, .4), 120.0, 200.0, isPortions = false)
        app.database.foodDao().save(FoodEntry("e", LocalDate.now(), MealTime.LUNCH, SavedServing(serving), Instant.now()))
        ring(app, ReminderKind.FOOD)
        assertEquals("Schon alles eingetragen?", notes.single().extras.getString("android.title"))
        assertEquals(AppLink(AppLink.Page.FOOD), AppLink.of(shadowOf(notes.single().contentIntent).savedIntent))
        assertEquals(1, alarms.size)

        // Aus heißt aus, auch wenn noch ein alter Wecker klingelt. Nach einem Neustart meldet sich nichts.
        ring(app, ReminderKind.TRAINING)
        ring(app, null)
        assertEquals(1, notes.size)
    }

    @Test
    fun `everything is off until it is turned on in the settings`() {
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitForText("Verlauf")
            assertEquals(0, alarms.size)
            compose.onNodeWithContentDescription("Einstellungen").performClick()
            compose.waitForText("Erinnerungen")
            compose.onNodeWithText("Erinnerungen").performScrollTo().performClick()
            compose.waitForText("Montags, wenn es für die Woche davor Daten gibt.")
            compose.onNode(isToggleable() and hasText("Training")).performScrollTo().performClick()
            compose.waitForText("17:00")
            compose.onNodeWithContentDescription("Später").performScrollTo().performClick()
            compose.waitForText("17:30")
            compose.waitFor { runBlocking { app.database.reminderDao().all().first() } == listOf(Reminder(ReminderKind.TRAINING, 17 * 60 + 30, isOn = true)) }
            compose.waitFor { alarms.size == 1 }
        }
    }

    @Test
    fun `a link opens its page, also when the app is already open`() {
        ActivityScenario.launch<MainActivity>(AppLink(AppLink.Page.REPORTS).intent(app)).use { scenario ->
            compose.waitForText("Quartal")
            scenario.onActivity { activity -> InstrumentationRegistry.getInstrumentation().callActivityOnNewIntent(activity, AppLink(AppLink.Page.FOOD).intent(app)) }
            compose.waitForText("Mittag")
        }
    }
}
