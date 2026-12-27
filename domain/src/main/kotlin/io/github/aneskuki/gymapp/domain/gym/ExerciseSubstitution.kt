package io.github.aneskuki.gymapp.domain.gym

import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.plan.devicesOf
import io.github.aneskuki.gymapp.domain.plan.stressOf
import io.github.aneskuki.gymapp.domain.profile.Complaint

/** Die Geräte, ohne die eine Übung nicht geht. Leer, wenn keins nötig ist, und `null`, wenn die App es nicht weiß. */
val Exercise.devices: Set<Device>?
    get() = devicesOf(id) ?: MoreDevices[id]?.let(::setOf) ?: when (gear) {
        Gear.BARBELL -> setOf(Device.BARBELL)
        Gear.DUMBBELLS -> setOf(Device.DUMBBELLS)
        Gear.CABLE -> setOf(Device.CABLE)
        Gear.KETTLEBELL -> setOf(Device.KETTLEBELLS)
        Gear.PULL_UP_BAR -> setOf(Device.PULL_UP_BAR)
        Gear.BAND -> setOf(Device.BANDS)
        Gear.NONE -> emptySet()
        Gear.MACHINE -> if (id.startsWith("Smith_")) setOf(Device.SMITH_MACHINE) else null
        Gear.OTHER -> null
    }

/** Was von [there] fehlt. Weiß die App es nicht, fehlt nichts. */
fun Exercise.missingFrom(there: Set<Device>): Set<Device> = devices.orEmpty() - there

/** Eine Übung aus dem Workout, für die im Studio [missing] fehlt. [new] ist `null`, wenn dort nichts Ähnliches geht. */
data class Replacement(val plannedId: String, val old: Exercise, val missing: Set<Device>, val new: Exercise?)

/**
 * Sucht für alles, was in einem Studio mit den Geräten [there] nicht geht, einen Ersatz mit gleicher Bewegung für dieselben
 * Muskeln. Mit [complaints] kommt nur infrage, wovon die App weiß, dass es dabei nicht stört.
 */
fun Workout.replacements(there: Set<Device>, complaints: Set<Complaint>, catalog: ExerciseCatalog): List<Replacement> {
    val taken = exercises.mapTo(mutableSetOf()) { it.exerciseId }
    return exercises.mapNotNull { planned ->
        val old = catalog[planned.exerciseId] ?: return@mapNotNull null
        val missing = old.missingFrom(there)
        if (missing.isEmpty()) return@mapNotNull null
        val fitting = catalog.alternatives(old.id) { other ->
            other.id !in taken && other.movement == old.movement && other.devices?.let(there::containsAll) == true &&
                (complaints.isEmpty() || stressOf(other.id)?.none { it in complaints } == true)
        }
        // Wie im Planvorschlag: ganz ohne Gerät nur, wenn sonst nichts geht.
        val new = fitting.find { !it.devices.isNullOrEmpty() } ?: fitting.firstOrNull()
        new?.let { taken += it.id }
        Replacement(planned.id, old, missing, new)
    }
}

/** Dasselbe Workout mit den Ersatzübungen, Ziele und Reihenfolge bleiben. */
fun Workout.with(replacements: List<Replacement>): Workout {
    val new = replacements.associate { it.plannedId to it.new }
    return copy(exercises = exercises.map { planned -> new[planned.id]?.let { planned.copy(exerciseId = it.id) } ?: planned })
}

/** Übungen außerhalb der Vorlagen, bei denen das Gerät nicht schon aus [Exercise.gear] folgt. */
private val MoreDevices = mapOf(
    Device.LAT_PULLDOWN to listOf("Full_Range-Of-Motion_Lat_Pulldown", "One_Arm_Lat_Pulldown", "Underhand_Cable_Pulldowns", "V-Bar_Pulldown", "Wide-Grip_Pulldown_Behind_The_Neck"),
    Device.CABLE_ROW to listOf("Elevated_Cable_Rows", "Seated_One-arm_Cable_Pulley_Rows"),
    Device.SMITH_MACHINE to listOf("Decline_Smith_Press", "Lunge_Sprint"),
    Device.LEG_PRESS to listOf("Narrow_Stance_Leg_Press"),
    Device.HACK_SQUAT to listOf("Narrow_Stance_Hack_Squats"),
    Device.LEG_EXTENSION to listOf("Single-Leg_Leg_Extension"),
    Device.ABDUCTOR to listOf("Thigh_Abductor"),
    Device.ADDUCTOR to listOf("Thigh_Adductor"),
    Device.CHEST_PRESS to listOf("Leverage_Chest_Press"),
    Device.SHOULDER_PRESS to listOf("Leverage_Shoulder_Press"),
    Device.ROW_MACHINE to listOf("Leverage_Iso_Row"),
    Device.BICEPS_MACHINE to listOf("Machine_Preacher_Curls"),
    Device.DIP_BARS to listOf("Dips_-_Chest_Version", "Dips_-_Triceps_Version", "Knee_Hip_Raise_On_Parallel_Bars"),
    Device.TREADMILL to listOf("Running_Treadmill", "Jogging_Treadmill", "Walking_Treadmill"),
    Device.BIKE to listOf("Bicycling_Stationary", "Recumbent_Bike"),
    Device.CROSSTRAINER to listOf("Elliptical_Trainer"),
    Device.ROWING_ERGOMETER to listOf("Rowing_Stationary"),
    Device.STAIR_CLIMBER to listOf("Step_Mill", "Stairmaster"),
).flatMap { (device, ids) -> ids.map { it to device } }.toMap()
