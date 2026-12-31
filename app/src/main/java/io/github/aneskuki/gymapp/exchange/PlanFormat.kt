package io.github.aneskuki.gymapp.exchange

import android.util.Base64
import io.github.aneskuki.gymapp.data.OwnExercise
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.plan.newId
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import java.io.ByteArrayOutputStream
import java.time.DateTimeException
import java.time.DayOfWeek
import java.util.zip.DataFormatException
import java.util.zip.Deflater
import java.util.zip.Inflater
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Ein Plan von jemand anderem, mit lauter neuen IDs, und die eigenen Übungen, die er braucht. */
data class SharedPlan(val plan: Plan, val own: List<OwnExercise>)

enum class PlanProblem { NOT_A_PLAN, TOO_NEW }

class PlanFormatException(val problem: PlanProblem) : Exception(problem.name)

/**
 * So gehen Pläne von Handy zu Handy: JSON mit Versionsnummer, im QR-Code gepackt. Was hereinkommt, ist fremd, deshalb zählt
 * nur, was auch in der App selbst einstellbar wäre.
 */
object PlanFormat {
    private const val APP = "gym-plan"
    private const val VERSION = 1
    private const val QR_START = "GYM1:"

    /** Mehr Zeichen machen die Kästchen so klein, dass Kameras sie schlecht lesen. */
    private const val MOST_QR_CHARS = 1300

    /** Weit mehr, als ein echter Plan braucht. */
    const val MAX_BYTES = 100 * 1024
    private const val MOST_DAYS = 14
    private const val MOST_EXERCISES = 40
    private const val LONGEST_NAME = 60

    fun write(plan: Plan, own: List<OwnExercise>): String {
        val used = plan.days.flatMapTo(mutableSetOf()) { day -> day.exercises.map { it.exerciseId } }
        val days = plan.days.map { day ->
            val exercises = day.exercises.map { JSONArray(listOf(it.exerciseId, it.goal.sets, it.goal.minReps, it.goal.maxReps, it.goal.restSeconds)) }
            JSONObject().put("name", day.name).putOpt("weekday", day.weekday?.value).put("exercises", JSONArray(exercises))
        }
        val shared = own.filter { it.id in used }.map { JSONArray(listOf(it.id, it.name, it.area.name, it.movement.name, it.gear.name)) }
        return JSONObject().put("app", APP).put("version", VERSION).put("name", plan.name).put("days", JSONArray(days)).put("own", JSONArray(shared)).toString()
    }

    /** `null`, wenn der Plan zu groß für einen QR-Code ist. */
    fun writeQr(plan: Plan, own: List<OwnExercise>): String? {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        val packed = try {
            val buffer = ByteArray(MAX_BYTES)
            deflater.setInput(write(plan, own).toByteArray())
            deflater.finish()
            buffer.copyOf(deflater.deflate(buffer))
        } finally {
            deflater.end()
        }
        return (QR_START + Base64.encodeToString(packed, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)).takeIf { it.length <= MOST_QR_CHARS }
    }

    /** Der Inhalt eines QR-Codes so, wie er in einer Datei stünde, und schon geprüft. */
    @Throws(PlanFormatException::class)
    fun unpackQr(code: String): String {
        if (!code.startsWith(QR_START)) throw PlanFormatException(PlanProblem.NOT_A_PLAN)
        return try {
            unpack(Base64.decode(code.removePrefix(QR_START), Base64.URL_SAFE)).also(::read)
        } catch (_: IllegalArgumentException) {
            throw PlanFormatException(PlanProblem.NOT_A_PLAN)
        } catch (_: DataFormatException) {
            throw PlanFormatException(PlanProblem.NOT_A_PLAN)
        }
    }

    @Throws(PlanFormatException::class)
    fun read(text: String): SharedPlan = try {
        val json = JSONObject(text)
        if (json.optString("app") != APP) throw PlanFormatException(PlanProblem.NOT_A_PLAN)
        if (json.getInt("version") > VERSION) throw PlanFormatException(PlanProblem.TOO_NEW)
        val days = json.getJSONArray("days").arrays(MOST_DAYS) { getJSONObject(it) }.map { day ->
            val exercises = day.getJSONArray("exercises").arrays(MOST_EXERCISES) { getJSONArray(it) }.map { PlannedExercise(newId(), it.getString(0), goal(it)) }
            Workout(newId(), day.name("name"), if (day.has("weekday")) DayOfWeek.of(day.getInt("weekday")) else null, exercises)
        }
        val own = json.getJSONArray("own").arrays(MOST_DAYS * MOST_EXERCISES) { getJSONArray(it) }.map {
            OwnExercise(it.getString(0), clean(it.getString(1)), FocusArea.valueOf(it.getString(2)), Movement.valueOf(it.getString(3)), Gear.valueOf(it.getString(4)))
        }
        SharedPlan(Plan(newId(), json.name("name"), days = days), own)
    } catch (_: JSONException) {
        throw PlanFormatException(PlanProblem.NOT_A_PLAN)
    } catch (_: DateTimeException) {
        throw PlanFormatException(PlanProblem.NOT_A_PLAN)
    } catch (_: IllegalArgumentException) {
        throw PlanFormatException(PlanProblem.NOT_A_PLAN)
    }

    private fun goal(values: JSONArray): SetGoal {
        val goal = SetGoal(values.getInt(1), values.getInt(2), values.getInt(3), values.getInt(4))
        require(goal.isPossible) { "Unmögliches Ziel" }
        return goal
    }

    private fun <T> JSONArray.arrays(most: Int, read: JSONArray.(Int) -> T): List<T> {
        require(length() <= most) { "Zu viel" }
        return List(length()) { read(it) }
    }

    private fun JSONObject.name(key: String) = clean(getString(key))

    private fun clean(name: String) = name.replace(Regex("\\s+"), " ").trim().take(LONGEST_NAME).also { require(it.isNotEmpty()) { "Ohne Namen" } }

    private fun unpack(packed: ByteArray): String {
        val inflater = Inflater()
        try {
            inflater.setInput(packed)
            val content = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            while (!inflater.finished()) {
                val count = inflater.inflate(buffer)
                // Ein kleiner Code kann sich sonst zu Gigabytes entpacken.
                if (count == 0 || content.size() + count > MAX_BYTES) throw DataFormatException()
                content.write(buffer, 0, count)
            }
            return content.toString("UTF-8")
        } finally {
            inflater.end()
        }
    }
}

/** Der Plan ohne Übungen, die es hier nicht gibt, zum Beispiel weil die andere App neuer ist, und wie viele das sind. */
fun Plan.onlyKnown(catalog: ExerciseCatalog): Pair<Plan, Int> {
    val known = copy(days = days.map { day -> day.copy(exercises = day.exercises.filter { catalog[it.exerciseId] != null }) })
    return known to days.sumOf { it.exercises.size } - known.days.sumOf { it.exercises.size }
}
