package io.github.aneskuki.gymapp.exercises

import android.content.res.AssetManager
import io.github.aneskuki.gymapp.data.OwnExercise
import io.github.aneskuki.gymapp.data.OwnExerciseDao
import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.Exercise.Group
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.exercise.Muscle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/** Mitgelieferte und eigene Übungen zusammen. Die mitgelieferten baut `tools/import-exercises.py`. */
class ExerciseRepository(private val assets: AssetManager, private val dao: OwnExerciseDao) {
    private val included by lazy {
        val list = JSONArray(assets.open("exercises.json").bufferedReader().use { it.readText() })
        List(list.length()) { list.getJSONObject(it).toExercise() }
    }

    val exercises: Flow<List<Exercise>> = dao.all().map { own -> own.map { it.toExercise() } + included }.flowOn(Dispatchers.IO)

    suspend fun save(exercise: OwnExercise) = dao.save(exercise)

    suspend fun delete(id: String) = dao.delete(id)
}

fun OwnExercise.toExercise() = Exercise(id, german = name, english = name, setOf(area), gear, movement, group = Group.OWN)

/** Nur die selbst angelegten. */
fun ExerciseCatalog.own(): List<OwnExercise> = find().filter { it.group == Group.OWN }.map { OwnExercise(it.id, it.german, it.areas.first(), it.movement, it.gear) }

private fun JSONObject.toExercise(): Exercise {
    val muscles = muscles("muscles")
    return Exercise(
        id = getString("id"),
        german = getString("de"),
        english = getString("en"),
        areas = muscles.mapTo(mutableSetOf()) { it.area },
        gear = Gear.valueOf(getString("gear")),
        movement = Movement.valueOf(getString("movement")),
        muscles = muscles,
        helpers = muscles("helpers"),
        synonyms = optString("also"),
        group = if (optBoolean("common")) Group.COMMON else Group.MORE,
    )
}

private fun JSONObject.muscles(key: String): List<Muscle> = getJSONArray(key).let { list -> List(list.length()) { Muscle.valueOf(list.getString(it)) } }
