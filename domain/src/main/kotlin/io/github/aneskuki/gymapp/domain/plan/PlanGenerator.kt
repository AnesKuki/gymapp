package io.github.aneskuki.gymapp.domain.plan

import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.profile.Equipment
import io.github.aneskuki.gymapp.domain.profile.Experience
import io.github.aneskuki.gymapp.domain.profile.Goal
import io.github.aneskuki.gymapp.domain.profile.Profile
import java.time.DayOfWeek

/** Wie sich die Muskeln auf die Woche verteilen. */
enum class Split { FULL_BODY, UPPER_LOWER, PUSH_PULL_LEGS }

/** [letter] unterscheidet Tage gleicher Art, zum Beispiel „Oberkörper A“ und „Oberkörper B“, sonst ist er `null`. */
data class SuggestedDay(val kind: DayKind, val letter: Char?, val weekday: DayOfWeek, val exercises: List<PlannedExercise>)

/** [canPull] ist `false`, wenn es nichts zum Ziehen gibt. Dann bekommt der Rücken zu wenig ab. */
data class PlanSuggestion(val split: Split, val days: List<SuggestedDay>, val canPull: Boolean)

/** Ab dieser Größe kommen Übungen zuerst, die mit langen Armen und Beinen oft angenehmer sind. */
const val TALL_CM = 190

/** Begründung der Sätze und Wiederholungen in `docs/adr/0004-planvorschlag.md`. */
fun suggestPlan(profile: Profile, devices: Set<Device> = profile.equipment.flatMapTo(mutableSetOf()) { it.devices }): PlanSuggestion {
    val wantedDays = profile.trainingDays ?: Profile.TRAINING_DAYS.first
    val split = when (wantedDays) {
        in 0..3 -> Split.FULL_BODY
        4 -> Split.UPPER_LOWER
        else -> Split.PUSH_PULL_LEGS
    }
    val canPull = listOf(Slot.PULLDOWN, Slot.ROW).any { slot -> slot.options.any { it.needs.isNotEmpty() && devices.containsAll(it.needs) } }
    val builder = WeekBuilder(profile, devices)
    // Ohne genug Geräte bliebe zum Beispiel ein Tag nur für den Rücken fast leer.
    val days = builder.week(split.kinds(wantedDays)).takeIf { days -> days.all { it.exercises.size >= 3 } }
    return if (days != null) PlanSuggestion(split, days, canPull) else PlanSuggestion(Split.FULL_BODY, builder.week(Split.FULL_BODY.kinds(wantedDays)), canPull)
}

private fun Split.kinds(days: Int): List<DayKind> = when (this) {
    Split.FULL_BODY -> List(days) { DayKind.FULL_BODY }
    Split.UPPER_LOWER -> List(days) { if (it % 2 == 0) DayKind.UPPER_BODY else DayKind.LOWER_BODY }
    Split.PUSH_PULL_LEGS ->
        listOf(DayKind.PUSH, DayKind.PULL, DayKind.LEGS) + if (days == 5) listOf(DayKind.UPPER_BODY, DayKind.LOWER_BODY) else listOf(DayKind.PUSH, DayKind.PULL, DayKind.LEGS)
}

/** Die Geräte, die mit einer Angabe aus dem Onboarding gemeint sind. */
val Equipment.devices: Set<Device>
    get() = when (this) {
        Equipment.BARBELL_AND_BENCH -> setOf(Device.BARBELL, Device.BENCH)
        Equipment.DUMBBELLS -> setOf(Device.DUMBBELLS)
        Equipment.CABLE -> CableDevices
        Equipment.MACHINES -> Device.typical.filterTo(mutableSetOf()) { it.group == Device.Group.MACHINES } - CableDevices
        Equipment.PULL_UP_BAR -> setOf(Device.PULL_UP_BAR)
        Equipment.TRAP_BAR -> setOf(Device.TRAP_BAR)
    }

private val CableDevices = setOf(Device.CABLE, Device.LAT_PULLDOWN, Device.CABLE_ROW)

private class WeekBuilder(private val profile: Profile, private val devices: Set<Device>) {
    private val isTall = (profile.heightCm ?: 0) >= TALL_CM
    private val seconds = (profile.sessionMinutes ?: Profile.SESSION_MINUTES.first()) * 60

    fun week(kinds: List<DayKind>): List<SuggestedDay> {
        val used = mutableSetOf<String>()
        return kinds.mapIndexedNotNull { index, kind ->
            val order = kinds.take(index).count { it == kind }
            val exercises = day(kind.variants[order % kind.variants.size], used)
            val letter = if (kinds.count { it == kind } > 1) 'A' + order else null
            SuggestedDay(kind, letter, Weekdays.getValue(kinds.size)[index], exercises).takeIf { exercises.isNotEmpty() }
        }
    }

    /** Erst die schweren Übungen, dann was zu den Schwerpunkten gehört. Was nicht mehr in die Zeit passt, fällt weg. */
    private fun day(slots: List<Slot>, used: MutableSet<String>): List<PlannedExercise> {
        val chosen = mutableListOf<PlannedExercise>()
        slots.sortedWith(compareBy({ !it.isMain }, { it.area !in profile.focusAreas })).forEach { slot ->
            val option = pick(slot, used, today = chosen.map { it.exerciseId }) ?: return@forEach
            val goal = goal(slot, option)
            if (chosen.sumOf { it.goal.seconds } + goal.seconds <= seconds) {
                chosen += PlannedExercise(newId(), option.exerciseId, goal)
                used += option.exerciseId
            }
        }
        return chosen
    }

    /** Möglichst etwas, das in dieser Woche noch nicht vorkommt. Ganz ohne Gerät nur, wenn sonst nichts geht. */
    private fun pick(slot: Slot, used: Set<String>, today: List<String>): Option? {
        val fitting = slot.options
            .filter { option -> devices.containsAll(option.needs) && option.stress.none { it in profile.complaints } && option.exerciseId !in today }
            .sortedBy { if (isTall) it.longLimbs else LongLimbs.NEUTRAL }
        val pool = fitting.filter { it.needs.isNotEmpty() }.ifEmpty { fitting }
        return pool.find { it.exerciseId !in used } ?: pool.firstOrNull()
    }

    private fun goal(slot: Slot, option: Option): SetGoal {
        val isBeginner = profile.experience == Experience.BEGINNER
        val isForStrength = profile.goal == Goal.STRENGTH && !isBeginner
        val goal = when {
            // Ohne Gewicht geht es nur über mehr Wiederholungen schwerer.
            option.needs.isEmpty() -> SetGoal(3, 10, 20, 60)
            // Sehr schwer nur mit der Stange, alles andere geht mit wenigen Wiederholungen schlecht.
            isForStrength && slot.isMain -> if (option.needs.any { it in Bars }) SetGoal(3, 3, 6, 180) else SetGoal(3, 6, 10, 120)
            isForStrength -> SetGoal(3, 8, 12, 90)
            profile.goal == Goal.STRENGTH || profile.goal == Goal.BUILD_MUSCLE -> if (slot.isMain) SetGoal(3, 8, 12, 120) else SetGoal(3, 10, 15, 75)
            else -> if (slot.isMain) SetGoal(3, 8, 12, 90) else SetGoal(2, 12, 15, 60)
        }
        val sets = when {
            !slot.isMain && isBeginner -> 2
            slot.isMain && profile.experience == Experience.LONGER && seconds > SHORT_SECONDS -> goal.sets + 1
            else -> goal.sets
        }
        return goal.withSets(if (slot.area in profile.focusAreas) sets + 1 else sets)
    }

    private companion object {
        /** Bis hierhin sind mehr Übungen besser als ein vierter Satz. */
        const val SHORT_SECONDS = 45 * 60

        val Bars = setOf(Device.BARBELL, Device.TRAP_BAR)

        /** Mit möglichst viel Pause dazwischen. */
        val Weekdays = mapOf(
            2 to listOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
            3 to listOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            4 to listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY),
            5 to listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY),
            6 to DayOfWeek.entries.dropLast(1),
        )
    }
}
