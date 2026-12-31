package io.github.aneskuki.gymapp.ai

import android.content.res.Resources
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.gym.missingFrom
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.plan.newId
import io.github.aneskuki.gymapp.domain.suggest.Proposal
import java.time.DayOfWeek
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Alles, was für einen Vorschlag an Google geht: der Export, der Wunsch und die Übungen, die infrage kommen. */
fun suggestionText(resources: Resources, exported: String, wish: String, exercises: List<Exercise>, isGerman: Boolean): String {
    val list = exercises.joinToString("\n") { "- ${it.id} | ${it.name(isGerman).replace(Regex("[|\\s]+"), " ")}" }
    val wished = if (wish.isBlank()) "" else "\n## ${resources.getString(R.string.suggest_wish)}\n\n${wish.trim()}\n"
    return "$exported$wished\n## ${resources.getString(R.string.suggest_exercises)}\n\n$list\n"
}

/** Eigene und gängige Übungen, für die es hier alles gibt, und was schon im [plan] steht. Alle 900 machen die Anfrage nur teurer. */
fun ExerciseCatalog.choices(plan: Plan?, there: Set<Device>): List<Exercise> {
    val used = plan?.days.orEmpty().flatMapTo(mutableSetOf()) { day -> day.exercises.map { it.exerciseId } }
    return find().filter { it.id in used || (it.group != Exercise.Group.MORE && it.missingFrom(there).isEmpty()) }
}

@Throws(JSONException::class)
fun readProposal(text: String): Proposal {
    val json = JSONObject(text)
    fun number(key: String) = if (json.isNull(key)) null else json.getInt(key)
    val reasons = json.getJSONArray("reasons").let { all -> List(all.length()) { all.getString(it) } }
    return Proposal(
        reasons = reasons.map { clean(it, 400) }.filter { it.isNotEmpty() }.take(6),
        plan = json.optJSONObject("plan")?.let(::plan),
        kcal = number("kcal"),
        proteinGrams = number("protein_grams"),
    )
}

private fun plan(json: JSONObject) = Plan(newId(), name(json), days = json.getJSONArray("days").objects().map { day ->
    val exercises = day.getJSONArray("exercises").objects().map {
        PlannedExercise(newId(), it.getString("id"), SetGoal(it.getInt("sets"), it.getInt("min_reps"), it.getInt("max_reps"), it.getInt("rest_seconds")))
    }
    Workout(newId(), name(day), DayOfWeek.entries.find { it.value == day.optInt("weekday") }, exercises)
}.sortedBy { it.weekday?.value ?: 8 })

private fun name(json: JSONObject) = clean(json.getString("name"), 60).ifEmpty { throw JSONException("Ohne Namen") }

private fun clean(text: String, most: Int) = text.replace(Regex("\\s+"), " ").trim().take(most)

private fun JSONArray.objects() = List(length()) { getJSONObject(it) }
