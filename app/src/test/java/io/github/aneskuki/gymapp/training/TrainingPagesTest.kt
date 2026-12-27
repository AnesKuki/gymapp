package io.github.aneskuki.gymapp.training

import android.app.AlarmManager
import android.app.NotificationManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.FinishedOnboarding
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.MainActivity
import io.github.aneskuki.gymapp.data.Gym
import io.github.aneskuki.gymapp.data.GymDevice
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.gym.SeatSettings
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.training.DoneSet
import io.github.aneskuki.gymapp.domain.training.TrainedExercise
import io.github.aneskuki.gymapp.domain.training.Training
import io.github.aneskuki.gymapp.waitFor
import io.github.aneskuki.gymapp.waitForText
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "de-w412dp-h915dp")
class TrainingPagesTest {
    @get:Rule(order = 0)
    val finished = FinishedOnboarding()

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<GymApplication>()
    private val goal = SetGoal(sets = 2, minReps = 8, maxReps = 10)
    private val day = Workout("day", "Drücken", exercises = listOf(PlannedExercise("p1", "Barbell_Bench_Press_-_Medium_Grip", goal), PlannedExercise("p2", "Triceps_Pushdown", goal)))
    private val lastWeek = Instant.now().minus(Duration.ofDays(7))
    private val alarms = app.getSystemService(AlarmManager::class.java)
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before
    fun allowAlarms() = ShadowAlarmManager.setCanScheduleExactAlarms(true)

    @Before
    fun savePlan() = runBlocking { app.plans.change(Plan("plan", "Mein Plan", isActive = true, days = listOf(day))) { it } }

    @After
    fun closeApp() {
        scenario?.close()
    }

    private fun save(training: Training) = runBlocking { app.trainings.start(training) }

    private fun saveLastWeek() {
        val sets = listOf(DoneSet(60.0, 8, lastWeek), DoneSet(62.5, 7, lastWeek.plusSeconds(200)))
        save(Training("old", "Drücken", "day", null, lastWeek, exercises = listOf(TrainedExercise("old 1", day.exercises[0].exerciseId, goal, sets = sets))))
        runBlocking { app.trainings.end("old", lastWeek.plusSeconds(400)) }
    }

    private fun openApp() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    private fun startTraining() {
        openApp()
        compose.waitForText("Drücken")
        click("Drücken")
        compose.waitForText("Training starten")
        click("Training starten")
        compose.waitForText("Satz geschafft")
    }

    private fun running() = runBlocking { app.trainings.running.first() }

    private fun sets(exercise: Int) = running()!!.exercises[exercise].sets.map { it.weightKg to it.reps }

    private fun names() = running()!!.exercises.map { it.exerciseId }

    private fun click(text: String) = compose.onNodeWithText(text).performClick()

    private fun waitForRow(text: String) =
        compose.waitFor { compose.onAllNodes(hasContentDescription(text)).fetchSemanticsNodes().isNotEmpty() }

    /** Nur geschaffte Sätze lassen sich antippen. */
    private fun waitForDone(text: String) =
        compose.waitFor { compose.onAllNodes(hasContentDescription(text) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun `a double tap saves only one set`() {
        startTraining()
        compose.waitForText("Zum ersten Mal")
        val button = compose.onNodeWithText("Satz geschafft")
        button.performTouchInput { doubleClick() }
        waitForDone("Satz 1: 20 kg × 10")
        assertEquals(listOf(20.0 to 10), sets(0))
    }

    @Test
    fun `one tap saves a set, and the values are those of last time`() {
        saveLastWeek()
        startTraining()
        compose.waitForText("Zuletzt 62,5 kg")

        waitForRow("Satz 1: 60 kg × 8")
        click("Satz geschafft")
        waitForDone("Satz 1: 60 kg × 8")
        waitForRow("Satz 2: 62,5 kg × 7")
        assertEquals(listOf(60.0 to 8), sets(0))
        compose.onNodeWithContentDescription("Wiederholungen: mehr").performClick()
        click("Satz geschafft")
        compose.waitFor { sets(0) == listOf(60.0 to 8, 62.5 to 8) }

        compose.waitForText("Noch ein Satz")
        compose.onNodeWithText("Weiter: ", substring = true).performClick()
        // Die Pause geht bei der nächsten Übung weiter.
        compose.waitForText("Satz geschafft")
        click("Pause beenden")
        compose.waitForText("Zum ersten Mal")
    }

    @Test
    fun `a set starts the rest, which can be longer or end early`() {
        startTraining()
        assertEquals(null, alarms.nextAlarmClock)
        click("Satz geschafft")
        compose.waitForText("Pause beenden")
        val first = running()!!.restEndsAt!!
        assertEquals(running()!!.exercises[0].sets[0].doneAt.plusSeconds(90), first)
        compose.waitFor { alarms.nextAlarmClock?.triggerTime == first.toEpochMilli() }

        compose.onNodeWithContentDescription("15 Sekunden länger").performClick()
        compose.waitFor { alarms.nextAlarmClock?.triggerTime == first.plusSeconds(15).toEpochMilli() }

        // Auch außerhalb der Seite ist die Pause zu sehen.
        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.waitForText("Pause")
        click("Pause")
        compose.waitForText("Pause beenden")
        click("Pause beenden")
        compose.waitFor { alarms.nextAlarmClock == null }
        compose.waitForText("Zum ersten Mal")
        assertEquals(null, running()!!.restEndsAt)
    }

    @Test
    fun `the rest runs out by itself, and without notifications there is a note`() {
        shadowOf(app.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)
        startTraining()
        runBlocking { app.trainings.change(running()!!.id) { it.copy(restEndsAt = Instant.now().plusMillis(2500)) } }
        compose.waitForText("Pause beenden")
        compose.onNodeWithText("Mitteilungen sind aus.", substring = true).assertExists()
        compose.waitFor { compose.onAllNodes(hasText("Pause beenden")).fetchSemanticsNodes().isEmpty() }
        compose.waitForText("Zum ersten Mal")
    }

    @Test
    fun `a set can be changed and deleted, and a weight can be typed`() {
        startTraining()
        compose.onNode(hasSetTextAction() and hasContentDescription("Gewicht")).performTextReplacement("41,5")
        compose.onNode(hasSetTextAction() and hasContentDescription("Gewicht")).performImeAction()
        click("Satz geschafft")
        waitForDone("Satz 1: 41,5 kg × 10")
        assertEquals(listOf(41.5 to 10), sets(0))

        compose.onNodeWithContentDescription("Satz 1: 41,5 kg × 10").performClick()
        compose.waitForText("Speichern")
        compose.onNodeWithContentDescription("Gewicht: weniger").performClick()
        click("Speichern")
        compose.waitFor { sets(0) == listOf(40.0 to 10) }

        waitForDone("Satz 1: 40 kg × 10")
        compose.onNodeWithContentDescription("Satz 1: 40 kg × 10").performClick()
        compose.waitForText("Satz löschen")
        click("Satz löschen")
        compose.waitFor { sets(0).isEmpty() }
    }

    @Test
    fun `exercises can be swapped, also in the plan, left out and added`() {
        startTraining()
        click("Übung tauschen")
        compose.waitForText("Auch im Plan ändern")
        compose.onNode(isToggleable()).performClick()
        compose.onNodeWithText("Bankdrücken mit Kurzhanteln").performScrollTo().performClick()
        compose.waitFor { names() == listOf("Dumbbell_Bench_Press", "Triceps_Pushdown") }
        compose.waitFor { runBlocking { app.plans.plans.first() }.single().days.single().exercises.first().exerciseId == "Dumbbell_Bench_Press" }

        compose.waitForText("Satz geschafft")
        click("Übung tauschen")
        compose.waitForText("Heute auslassen")
        click("Heute auslassen")
        compose.waitFor { running()!!.exercises.first().isSkipped }

        compose.waitForText("2 von 2")
        click("Alle Übungen")
        compose.waitForText("Ausgelassen")
        click("Übung hinzufügen")
        compose.waitForText("Gängige")
        compose.onNode(hasSetTextAction()).performTextInput("Beinpresse")
        compose.waitFor { compose.onAllNodes(hasText("Beinpresse") and !hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodes(hasText("Beinpresse") and !hasSetTextAction()).onFirst().performClick()
        compose.waitForText("1 Übung hinzufügen")
        click("1 Übung hinzufügen")
        compose.waitFor { names() == listOf("Dumbbell_Bench_Press", "Triceps_Pushdown", "Leg_Press") }
    }

    /** Studio Nord hat alles, in Studio West fehlt die Brustpresse und die Beinpresse ist eine andere. */
    private fun saveGyms() = runBlocking {
        fun devices(gymId: String, vararg kinds: Device) = kinds.map { GymDevice(gymId, it.name, weights = it.weights) }
        app.database.gymDao().save(Gym("north", "Studio Nord", isDefault = true), devices("north", Device.LEG_PRESS, Device.CHEST_PRESS, Device.BARBELL, Device.BENCH))
        app.database.gymDao().save(Gym("west", "Studio West", isDefault = false), devices("west", Device.LEG_PRESS, Device.BARBELL, Device.BENCH).map { if (it.kind == Device.LEG_PRESS) it.copy(seat = SeatSettings(7, 3)) else it })
        val planned = listOf("Leg_Press", "Machine_Bench_Press", "Barbell_Squat").mapIndexed { place, id -> PlannedExercise("g$place", id, goal) }
        app.plans.change(Plan("plan", "Mein Plan")) { it.copy(days = listOf(day.copy(exercises = planned))) }
        val sets = listOf(DoneSet(120.0, 8, lastWeek))
        val done = planned.map { TrainedExercise("old ${it.id}", it.exerciseId, goal, sets = sets) }
        app.trainings.start(Training("old", "Drücken", "day", "north", lastWeek, exercises = done))
        app.trainings.end("old", lastWeek.plusSeconds(400))
    }

    @Test
    fun `the same workout in another gym has other machines, but the same barbell`() {
        saveGyms()
        openApp()
        compose.waitForText("Drücken")
        click("Drücken")
        compose.waitForText("Training starten")
        compose.onNodeWithText("Ersatz für heute").assertDoesNotExist()
        compose.onNodeWithText("Studio West").performScrollTo().performClick()
        compose.waitForText("1 Gerät fehlt hier")
        compose.onNodeWithText("Ersatz für heute").assertIsDisplayed()
        compose.onNodeWithContentDescription("Bankdrücken statt Brustpresse. In Studio West fehlt: Brustpresse.").performScrollTo().assertIsOn()
        click("Training starten")
        compose.waitForText("Satz geschafft")
        assertEquals("west", running()!!.gymId)
        assertEquals(listOf("Leg_Press", "Barbell_Bench_Press_-_Medium_Grip", "Barbell_Squat"), names())
        assertEquals(listOf("g0", "g1", "g2"), running()!!.exercises.map { it.plannedId })

        // Die Beinpresse ist hier eine andere, ihre Einstellung steht da und lässt sich ändern.
        compose.waitForText("Hier zum ersten Mal")
        compose.onNode(hasText("Sitzhöhe") and hasText("7") and hasText("3")).performClick()
        compose.waitForText("Deine Einstellung")
        compose.onNodeWithContentDescription("Sitzhöhe höher").performScrollTo().performClick()
        click("Speichern")
        compose.waitFor { compose.onAllNodes(hasText("Sitzhöhe") and hasText("8")).fetchSemanticsNodes().isNotEmpty() }

        // Die Langhantel wiegt überall gleich.
        click("Alle Übungen")
        compose.waitForText("Kniebeuge")
        click("Kniebeuge")
        compose.waitForText("Zuletzt 120 kg")

        // Beim Tauschen steht nur zur Wahl, was hier geht.
        click("Übung tauschen")
        compose.waitForText("Beinpresse")
        compose.onNodeWithText("Kniebeuge mit Kurzhanteln").assertDoesNotExist()
    }

    @Test
    fun `a replacement can be refused`() {
        saveGyms()
        openApp()
        compose.waitForText("Drücken")
        click("Drücken")
        compose.waitForText("Training starten")
        compose.onNodeWithText("Studio West").performScrollTo().performClick()
        compose.waitForText("Ersatz für heute")
        compose.onNodeWithContentDescription("statt Brustpresse", substring = true).performScrollTo().performClick().assertIsOff()
        click("Training starten")
        compose.waitForText("Satz geschafft")
        assertEquals(listOf("Leg_Press", "Machine_Bench_Press", "Barbell_Squat"), names())
    }

    @Test
    fun `after the app was killed, training goes on where it stopped`() {
        val sets = listOf(DoneSet(50.0, 10, Instant.now()))
        save(Training("now", "Drücken", "day", null, Instant.now().minusSeconds(60), exercises = listOf(TrainedExercise("n1", "Triceps_Pushdown", goal, sets = sets))))
        openApp()

        compose.waitForText("Satz geschafft")
        waitForRow("Satz 1: 50 kg × 10")
        waitForRow("Satz 2: 50 kg × 10")
    }

    @Test
    fun `finishing shows what was moved, and the note is kept`() {
        val now = Instant.now()
        val sets = listOf(DoneSet(50.0, 10, now), DoneSet(50.0, 10, now))
        save(Training("now", "Drücken", "day", null, now.minusSeconds(60), exercises = listOf(TrainedExercise("n1", "Triceps_Pushdown", goal, sets = sets))))
        openApp()

        // Unterwegs zu den Tabs und über das Band zurück.
        compose.waitForText("Training beenden")
        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.waitForText("Training läuft")
        click("Training läuft")
        compose.waitForText("Training beenden")
        click("Training beenden")

        compose.waitForText("Geschafft")
        compose.waitForText("1.000 kg bewegt")
        compose.onNode(hasSetTextAction() and hasContentDescription("Notiz")).performScrollTo().performTextInput("Lief gut")
        compose.waitFor { runBlocking { app.trainings.latest.first() }?.note == "Lief gut" }
        click("Fertig")

        compose.onNodeWithTag("tab_today").assertIsSelected().assertIsDisplayed()
        compose.waitForText("Als Nächstes")
        assertEquals(null, running())
    }

    @Test
    fun `a suggestion changes nothing until it is taken, and a record shows up at the end`() {
        val id = day.exercises[0].exerciseId
        repeat(2) { week ->
            val at = lastWeek.minus(Duration.ofDays(7L * (1 - week)))
            save(Training("w$week", "Drücken", "day", null, at, exercises = listOf(TrainedExercise("w$week 1", id, goal, sets = List(2) { DoneSet(80.0, 10, at) }))))
            runBlocking { app.trainings.end("w$week", at.plusSeconds(400)) }
        }
        startTraining()
        compose.waitForText("82,5 kg nehmen")
        waitForRow("Satz 1: 80 kg × 10")
        click("82,5 kg nehmen")
        compose.waitFor { compose.onAllNodes(hasContentDescription("Satz 1: 82,5 kg", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(emptyList<Pair<Double, Int>>(), sets(0))
        click("Satz geschafft")
        compose.waitFor { sets(0).map { it.first } == listOf(82.5) }

        click("Beenden")
        compose.waitForText("Speichern und beenden")
        click("Speichern und beenden")
        waitForRow("Neuer Rekord: Gewicht. Bankdrücken, 82,5 kg. Vorher 80 kg")
    }

    @Test
    fun `a free workout starts empty and can be thrown away`() {
        openApp()
        compose.waitForText("Drücken")
        click("Drücken")
        compose.waitForText("Anderes Workout wählen")
        click("Anderes Workout wählen")
        compose.waitForText("Freies Training")
        click("Freies Training")
        compose.waitForText("Training starten")
        click("Training starten")
        compose.waitForText("Noch keine Übung. Such dir die erste aus.")

        click("Training abbrechen")
        compose.waitForText("Wirklich abbrechen?")
        click("Wirklich abbrechen?")
        compose.waitFor { running() == null }
        compose.waitForText("Heute dran")
    }

    @Test
    fun `a workout can be stopped from the page itself, with its sets or without`() {
        startTraining()
        compose.waitForText("Zum ersten Mal")
        // Ohne einen Satz gibt es nichts zu speichern.
        click("Beenden")
        compose.waitForText("Training beenden?")
        compose.onNodeWithText("Speichern und beenden").assertDoesNotExist()
        click("Doch weiter trainieren")
        compose.waitForText("Satz geschafft")
        click("Satz geschafft")
        waitForDone("Satz 1: 20 kg × 10")

        // Der erste Tipp fragt nur, „Zurück“ schließt die Frage.
        click("Beenden")
        compose.waitForText("Ohne Speichern abbrechen")
        click("Ohne Speichern abbrechen")
        compose.waitForText("Wirklich abbrechen?")
        assertEquals(1, sets(0).size)
        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.waitForText("Übung tauschen")
        assertEquals(1, sets(0).size)

        click("Beenden")
        compose.waitForText("Speichern und beenden")
        click("Speichern und beenden")
        compose.waitForText("Geschafft")
        compose.waitFor { running() == null }
        assertEquals(1, runBlocking { app.trainings.latest.first() }!!.setCount)
    }

    @Test
    fun `a workout can be thrown away from the page itself`() {
        startTraining()
        click("Satz geschafft")
        waitForDone("Satz 1: 20 kg × 10")
        click("Beenden")
        compose.waitForText("Ohne Speichern abbrechen")
        click("Ohne Speichern abbrechen")
        compose.waitForText("Wirklich abbrechen?")
        click("Wirklich abbrechen?")
        compose.waitFor { running() == null }
        compose.waitForText("Heute dran")
        assertEquals(null, runBlocking { app.trainings.latest.first() })
        compose.waitFor { alarms.nextAlarmClock == null }
    }
}
