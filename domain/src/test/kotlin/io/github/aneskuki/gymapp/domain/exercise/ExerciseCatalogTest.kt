package io.github.aneskuki.gymapp.domain.exercise

import io.github.aneskuki.gymapp.domain.exercise.Exercise.Group
import io.github.aneskuki.gymapp.domain.exercise.Muscle
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseCatalogTest {
    private fun exercise(german: String, english: String, area: FocusArea, gear: Gear, group: Group = Group.MORE, synonyms: String = "") =
        Exercise(id = english, german, english, setOf(area), gear, Movement.PUSH, synonyms = synonyms, group = group)

    private val all = listOf(
        exercise("Enges Bankdrücken", "Close-Grip Bench Press", FocusArea.ARMS, Gear.BARBELL),
        exercise("Bankdrücken mit Ketten", "Bench Press with Chains", FocusArea.CHEST, Gear.BARBELL),
        exercise("Bankdrücken", "Bench Press", FocusArea.CHEST, Gear.BARBELL, Group.COMMON),
        exercise("Bankdrücken mit Kurzhanteln", "Dumbbell Bench Press", FocusArea.CHEST, Gear.DUMBBELLS, Group.COMMON),
        exercise("Kniebeuge", "Squat", FocusArea.LEGS, Gear.BARBELL, Group.COMMON),
        exercise("Überzug", "Pullover", FocusArea.BACK, Gear.CABLE),
        exercise("Zugturm", "Zugturm", FocusArea.BACK, Gear.MACHINE, Group.OWN),
        exercise("Sit-up", "Sit-Up", FocusArea.ABS, Gear.NONE),
        exercise("Latzug", "Lat Pulldown", FocusArea.BACK, Gear.CABLE, synonyms = "Latziehen"),
    )

    private val german = ExerciseCatalog(all, isGerman = true)

    private fun find(text: String = "", area: FocusArea? = null, gear: Gear? = null) = german.find(text, area, gear).map { it.german }

    @Test
    fun `both languages find the same exercise`() {
        assertEquals("Bankdrücken", find("Bankdrücken").first())
        assertEquals("Bankdrücken", find("bench press").first())
    }

    @Test
    fun `common exercises come first, and among them names that start with the text`() {
        assertEquals(listOf("Bankdrücken", "Bankdrücken mit Kurzhanteln", "Bankdrücken mit Ketten", "Enges Bankdrücken"), find("bank"))
        assertEquals(listOf("Bankdrücken mit Kurzhanteln", "Bankdrücken mit Ketten"), find("mit bank"))
        assertEquals("Bankdrücken", find("press").first())
    }

    @Test
    fun `alternatives train the same muscle with the same movement`() {
        fun named(id: String, movement: Movement, vararg muscles: Muscle) =
            Exercise(id, id, id, setOf(FocusArea.LEGS), Gear.MACHINE, movement, muscles = muscles.toList())
        val catalog = ExerciseCatalog(
            listOf(
                named("Barbell_Squat", Movement.SQUAT, Muscle.QUADS),
                named("A Lunge", Movement.SQUAT, Muscle.QUADS),
                named("Hack_Squat", Movement.SQUAT, Muscle.QUADS),
                named("Leg Curl", Movement.SQUAT, Muscle.HAMSTRINGS),
            ),
            isGerman = true,
        )
        assertEquals("the one from the same place in the plan comes first", listOf("Hack_Squat", "A Lunge"), catalog.alternatives("Barbell_Squat").map { it.id })
        assertEquals(emptyList<Exercise>(), catalog.alternatives("unknown"))
    }

    @Test
    fun `spelling does not have to match exactly`() {
        listOf("bankdruecken", "BANKDRUCKEN", " bankdrücken ").forEach { assertEquals(it, "Bankdrücken", find(it).first()) }
        listOf("situp", "sit up", "Sit-ups").forEach { assertEquals(it, listOf("Sit-up"), find(it)) }
        assertEquals(listOf("Kniebeuge"), find("Kniebeugen"))
        assertEquals(listOf("Kniebeuge"), find("squats"))
        assertEquals(listOf("Latzug"), find("latziehen"))
    }

    @Test
    fun `every word has to appear, in any order`() {
        assertEquals(listOf("Bankdrücken mit Kurzhanteln"), find("kurzhanteln bank"))
        assertEquals(emptyList<String>(), find("bank kabel"))
    }

    @Test
    fun `filters by muscle and gear together`() {
        assertEquals(listOf("Zugturm", "Latzug", "Überzug"), find(area = FocusArea.BACK))
        assertEquals(listOf("Latzug", "Überzug"), find(area = FocusArea.BACK, gear = Gear.CABLE))
        assertEquals(listOf("Bankdrücken", "Bankdrücken mit Ketten"), find("bank", FocusArea.CHEST, Gear.BARBELL))
    }

    @Test
    fun `without a search own exercises come first, then common ones, each sorted by name`() {
        assertEquals(
            listOf("Zugturm", "Bankdrücken", "Bankdrücken mit Kurzhanteln", "Kniebeuge", "Bankdrücken mit Ketten", "Enges Bankdrücken", "Latzug", "Sit-up", "Überzug"),
            find(),
        )
        assertEquals("Bench Press", ExerciseCatalog(all, isGerman = false).find()[1].english)
    }

    @Test
    fun `an exercise is found by its id`() {
        assertEquals("Kniebeuge", german["Squat"]?.german)
        assertNull(german["gibt es nicht"])
    }
}
