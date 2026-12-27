package io.github.aneskuki.gymapp.exercises

import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.data.OwnExercise
import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.gym.devices
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Prüft die mitgelieferte Liste selbst, nicht nur den Code darum herum. */
@RunWith(RobolectricTestRunner::class)
class ExerciseRepositoryTest {
    private val repository = ApplicationProvider.getApplicationContext<GymApplication>().exercises

    private fun load() = runBlocking { repository.exercises.first() }

    @Test
    fun `every included exercise is complete and has its own name`() {
        val all = load()
        assertEquals(892, all.size)
        assertEquals(all.size, all.distinctBy { it.id }.size)
        assertEquals(all.size, all.distinctBy { it.german }.size)
        assertEquals(all.size, all.distinctBy { it.english }.size)
        assertTrue(all.all { it.german.isNotBlank() && it.english.isNotBlank() && it.muscles.isNotEmpty() })
    }

    @Test
    fun `every filter leads to something`() {
        val catalog = ExerciseCatalog(load(), isGerman = true)
        FocusArea.entries.forEach { assertTrue("$it", catalog.find(area = it).isNotEmpty()) }
        Gear.entries.forEach { assertTrue("$it", catalog.find(gear = it).isNotEmpty()) }
    }

    @Test
    fun `usual words lead to the usual exercise first`() {
        val catalog = ExerciseCatalog(load(), isGerman = true)
        mapOf(
            "Bankdrücken" to "Bankdrücken",
            "bench press" to "Bankdrücken",
            "Kniebeugen" to "Kniebeuge",
            "Klimmzüge" to "Klimmzug",
            "deadlift" to "Kreuzheben",
            "Latziehen" to "Latzug",
            "Beinpresse" to "Beinpresse",
            "Unterarmstütz" to "Plank",
            "French Press" to "Skull Crusher",
            "liegestuetze" to "Liegestütze",
            "Kniebeuge Langhantel" to "Kniebeuge",
            "Kabelzug Trizeps" to "Trizepsdrücken am Kabel",
            "Heimtrainer" to "Fahrradergometer",
        ).forEach { (typed, expected) -> assertEquals(typed, expected, catalog.find(typed).firstOrNull()?.german) }
    }

    @Test
    fun `for usual exercises the app knows the device, so it can tell when it is missing`() {
        val unknown = load().filter { it.group == Exercise.Group.COMMON && it.devices == null }.map { it.id }
        assertEquals(setOf("Ab_Roller", "Bicycling", "Rope_Jumping"), unknown.toSet())
    }

    @Test
    fun `an own exercise joins the list, can be changed and removed`() = runBlocking {
        val own = OwnExercise("a", "Zugturm", FocusArea.BACK, Movement.PULL, Gear.MACHINE)
        repository.save(own)
        repository.save(own.copy(name = "Zugturm eng"))

        val saved = load().single { it.id == "a" }
        assertEquals("Zugturm eng", saved.german)
        assertEquals("Zugturm eng", saved.english)
        assertEquals(Exercise.Group.OWN, saved.group)

        repository.delete("a")
        assertNull(load().find { it.id == "a" })
    }
}
