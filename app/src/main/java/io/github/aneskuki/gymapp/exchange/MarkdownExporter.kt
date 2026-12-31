package io.github.aneskuki.gymapp.exchange

import android.content.res.Resources
import androidx.annotation.StringRes
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.health.DayValue
import io.github.aneskuki.gymapp.domain.health.byWeek
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.progress.Session
import io.github.aneskuki.gymapp.domain.progress.historyKey
import io.github.aneskuki.gymapp.domain.report.Lift
import io.github.aneskuki.gymapp.domain.report.ReportData
import io.github.aneskuki.gymapp.domain.targets.dailyTargets
import io.github.aneskuki.gymapp.onboarding.formatKilograms
import io.github.aneskuki.gymapp.onboarding.label
import io.github.aneskuki.gymapp.plans.reps
import io.github.aneskuki.gymapp.training.groupedByWeight
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

enum class ExportPart(@param:StringRes val label: Int) {
    PROFILE(R.string.profile),
    PLAN(R.string.export_plan),
    TRAININGS(R.string.export_trainings),
    FOOD(R.string.tab_food),
    BODY(R.string.body_and_sleep),
    REPORT(R.string.export_report),
}

/** [days] zurück, `null` für alles. */
enum class ExportSpan(val days: Long?, @param:StringRes val label: Int) {
    MONTH(30, R.string.export_month),
    QUARTER(91, R.string.export_quarter),
    YEAR(365, R.string.export_year),
    ALL(null, R.string.export_all);

    fun first(today: LocalDate): LocalDate = days?.let { today.minusDays(it - 1) } ?: LocalDate.MIN
}

/** Woraus der Text entsteht. [tips] sind die aus dem letzten Wochenbericht, schon in Worten. */
class ExportFacts(
    val data: ReportData,
    val plan: Plan?,
    val catalog: ExerciseCatalog,
    val tips: List<String>,
    /** Studios, die hier fehlen, bekommen nur eine Nummer. */
    val gymNames: Map<String, String> = emptyMap(),
)

/** Schreibt alles in einen Text, den Menschen und KI lesen können. */
class MarkdownExporter(private val resources: Resources, private val facts: ExportFacts, private val today: LocalDate) {
    private val locale: Locale = resources.configuration.locales[0]
    private val isGerman = locale.language == "de"
    private val data = facts.data
    private val gymIds = data.lifts.flatMap { lift -> lift.sessions.mapNotNull { it.gymId } }.distinct()

    fun write(parts: Set<ExportPart>, span: ExportSpan): String {
        val first = span.first(today)
        val sections = ExportPart.entries.filter { it in parts }.mapNotNull { part ->
            when (part) {
                ExportPart.PROFILE -> profile()
                ExportPart.PLAN -> facts.plan?.let(::plan)
                ExportPart.TRAININGS -> trainings(first)
                // Essen, Körper und Schlaf stehen zusammen in einer Tabelle.
                ExportPart.FOOD -> days(parts, first)
                ExportPart.BODY -> if (ExportPart.FOOD in parts) null else days(parts, first)
                ExportPart.REPORT -> report()
            }
        }
        val intro = if (span.days == null) text(R.string.export_intro_all, "$today") else text(R.string.export_intro, "$first", "$today")
        return (listOf("# Gym", intro) + sections).joinToString("\n\n", postfix = "\n")
    }

    private fun profile(): String {
        val profile = data.profile
        val targets = dailyTargets(profile, today.year)
        fun <T> Collection<T>.names(label: (T) -> Int) = joinToString { text(label(it)) }
        val lines = listOfNotNull(
            profile.goal?.let { R.string.goal to text(it.label) },
            profile.sex?.let { R.string.sex to text(it.label) },
            profile.birthYear?.let { R.string.export_age to "${today.year - it}" },
            profile.heightCm?.let { R.string.height to "$it cm" },
            profile.weightKg?.let { R.string.weight to kilograms(it) },
            profile.targetWeightKg?.let { R.string.target_weight to kilograms(it) },
            profile.experience?.let { R.string.export_experience to text(it.label) },
            profile.trainingDays?.let { R.string.training_days to "$it" },
            profile.sessionMinutes?.let { R.string.session_minutes to "$it min" },
            profile.equipment.ifEmpty { null }?.let { R.string.export_equipment to it.names { one -> one.label } },
            profile.focusAreas.ifEmpty { null }?.let { R.string.focus_areas to it.names { one -> one.label } },
            profile.complaints.ifEmpty { null }?.let { R.string.complaints to it.names { one -> one.label } },
            R.string.sleep_goal to hours(profile.sleepGoalMinutes.toDouble()) + " h",
            R.string.resting_energy to "${targets.restingKcal} kcal",
            R.string.calories_per_day to "${targets.kcal} kcal",
            R.string.protein_per_day to "${targets.proteinGrams} g",
        )
        return heading(R.string.profile) + lines.joinToString("\n") { (label, value) -> "- ${text(label)}: $value" }
    }

    private fun plan(plan: Plan): String = heading(R.string.export_plan) + plan.days.joinToString("\n\n") { day ->
        val title = listOfNotNull(day.weekday?.getDisplayName(TextStyle.FULL_STANDALONE, locale), clean(day.name)).joinToString(": ")
        val rows = day.exercises.map { listOf(name(it.exerciseId), "${it.goal.sets}", it.goal.reps, "${it.goal.restSeconds} s") }
        "### $title\n" + table(listOf(R.string.export_exercise, R.string.sets, R.string.reps, R.string.rest), rows)
    }

    /** Je Übung eine Tabelle, die zuletzt trainierte zuerst. An Maschinen hat jedes Studio seine eigene. */
    private fun trainings(first: LocalDate): String {
        val lifts = data.lifts.map { lift -> Lift(lift.exercise, lift.sessions.filter { it.day() >= first }, lift.steps) }
            .filter { it.sessions.isNotEmpty() }.sortedByDescending { it.sessions.last().startedAt }
        if (lifts.isEmpty()) return heading(R.string.export_trainings) + text(R.string.export_nothing)
        val count = data.trainings.count { it >= first }
        return heading(R.string.export_trainings) + text(R.string.export_training_count, "$count") + "\n\n" + lifts.joinToString("\n\n") { lift ->
            val gym = lift.exercise.historyKey(lift.sessions.last().gymId).takeIf { it.isPerGym }?.gymId
            val rows = lift.sessions.map { listOf("${it.day()}", sets(it), it.oneRepMax?.let(::kilograms) ?: "–") }
            "### ${listOfNotNull(name(lift.exercise.id), gym?.let(::gymName)).joinToString(", ")}\n" + table(listOf(R.string.export_day, R.string.sets, R.string.one_rep_max), rows)
        }
    }

    private fun sets(session: Session) = session.sets.groupedByWeight()
        .joinToString("; ") { (kg, reps) -> (if (kg == 0.0) text(R.string.bodyweight) else kilograms(kg)) + " × " + reps.joinToString() }

    /** Bis gut drei Monate Tag für Tag, darüber Schnitte je Woche, sonst wird die Datei unnötig lang. */
    private fun days(parts: Set<ExportPart>, first: LocalDate): String {
        val columns = buildList {
            if (ExportPart.FOOD in parts) {
                add(Column(R.string.calories, "kcal", data.food.map { DayValue(it.day, it.kcal) }, ::whole))
                add(Column(R.string.protein, "g", data.food.map { DayValue(it.day, it.protein) }, ::whole))
            }
            if (ExportPart.BODY in parts) {
                add(Column(R.string.health_sleep, "h", data.sleep, ::hours))
                add(Column(R.string.weight, "kg", data.weight) { formatKilograms((it * 10).roundToInt() / 10.0, locale) })
                add(Column(R.string.health_steps, "", data.steps, ::whole))
            }
        }.map { it.copy(values = it.values.filter { value -> value.day >= first }) }.filter { it.values.isNotEmpty() }
        val title = heading(R.string.export_days)
        val oldest = columns.minOfOrNull { it.values.first().day } ?: return title + text(R.string.export_nothing)
        val isWeekly = oldest < today.minusDays(100)
        val shown = columns.map { column -> column to (if (isWeekly) column.values.byWeek() else column.values).associate { it.day to it.value } }
        val rows = shown.flatMap { it.second.keys }.distinct().sorted().map { day -> listOf("$day") + shown.map { (column, values) -> values[day]?.let(column.write) ?: "–" } }
        val note = if (isWeekly) text(R.string.export_weekly) + "\n\n" else ""
        return title + note + tableOf(listOf(text(if (isWeekly) R.string.export_week_from else R.string.export_day)) + columns.map { listOf(text(it.label), it.unit).filter(String::isNotEmpty).joinToString(" ") }, rows)
    }

    private data class Column(val label: Int, val unit: String, val values: List<DayValue>, val write: (Double) -> String)

    private fun report() = heading(R.string.export_report) + if (facts.tips.isEmpty()) text(R.string.export_no_tips) else facts.tips.joinToString("\n") { "- $it" }

    private fun heading(@StringRes title: Int) = "## ${text(title)}\n\n"

    private fun table(titles: List<Int>, rows: List<List<String>>) = tableOf(titles.map { text(it) }, rows)

    private fun tableOf(titles: List<String>, rows: List<List<String>>) =
        (listOf(titles, titles.map { "---" }) + rows).joinToString("\n") { row -> row.joinToString(" | ", "| ", " |") }

    private fun Session.day() = startedAt.atZone(data.zone).toLocalDate()

    private fun name(exerciseId: String) = clean(facts.catalog[exerciseId]?.name(isGerman) ?: text(R.string.exercise_deleted))

    private fun gymName(id: String) = facts.gymNames[id]?.let(::clean) ?: text(R.string.export_gym, "${gymIds.indexOf(id) + 1}")

    private fun kilograms(kg: Double) = formatKilograms(kg, locale) + " kg"

    private fun hours(minutes: Double) = String.format(locale, "%.1f", minutes / 60)

    private fun whole(value: Double) = "${value.roundToInt()}"

    private fun text(@StringRes id: Int, vararg values: String) = resources.getString(id, *values)

    /** Selbst vergebene Namen sollen die Tabellen nicht zerlegen. */
    private fun clean(name: String) = name.replace('|', '/').replace(Regex("\\s+"), " ").trim()
}
