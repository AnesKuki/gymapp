package io.github.aneskuki.gymapp.domain.plan

import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.profile.Complaint
import io.github.aneskuki.gymapp.domain.profile.Complaint.KNEE
import io.github.aneskuki.gymapp.domain.profile.Complaint.LOWER_BACK
import io.github.aneskuki.gymapp.domain.profile.Complaint.SHOULDER
import io.github.aneskuki.gymapp.domain.profile.Complaint.WRIST
import io.github.aneskuki.gymapp.domain.profile.FocusArea

/** Wie angenehm eine Übung mit langen Armen und Beinen oft ist. In dieser Reihenfolge werden sie bevorzugt. */
internal enum class LongLimbs { GOOD, NEUTRAL, BAD }

/** Eine mögliche Übung für einen Platz im Plan. Bei [stress] stört sie oft. */
internal class Option(val exerciseId: String, val needs: Set<Device> = emptySet(), val stress: Set<Complaint> = emptySet(), val longLimbs: LongLimbs = LongLimbs.NEUTRAL)

private fun option(id: String, vararg needs: Device, stress: Set<Complaint> = emptySet(), longLimbs: LongLimbs = LongLimbs.NEUTRAL) =
    Option(id, needs.toSet(), stress, longLimbs)

/** Ein Platz im Plan mit seinen Übungen, die beliebteste zuerst. [isMain] sind die schweren über mehrere Gelenke. */
internal enum class Slot(val area: FocusArea, val isMain: Boolean, vararg val options: Option) {
    SQUAT(
        FocusArea.LEGS, true,
        option("Barbell_Squat", Device.BARBELL, stress = setOf(KNEE, LOWER_BACK), longLimbs = LongLimbs.BAD),
        option("Leg_Press", Device.LEG_PRESS),
        option("Hack_Squat", Device.HACK_SQUAT, stress = setOf(KNEE)),
        option("Smith_Machine_Squat", Device.SMITH_MACHINE, stress = setOf(KNEE, LOWER_BACK)),
        option("Goblet_Squat", Device.KETTLEBELLS, stress = setOf(KNEE)),
        option("Dumbbell_Squat", Device.DUMBBELLS, stress = setOf(KNEE)),
        option("Front_Barbell_Squat", Device.BARBELL, stress = setOf(KNEE, LOWER_BACK, WRIST), longLimbs = LongLimbs.BAD),
        option("Bodyweight_Squat", stress = setOf(KNEE)),
    ),
    LUNGE(
        FocusArea.LEGS, true,
        option("Split_Squat_with_Dumbbells", Device.DUMBBELLS, Device.BENCH, stress = setOf(KNEE)),
        option("Dumbbell_Lunges", Device.DUMBBELLS, stress = setOf(KNEE)),
        option("Leg_Press", Device.LEG_PRESS),
        option("Barbell_Lunge", Device.BARBELL, stress = setOf(KNEE, LOWER_BACK)),
        option("Bodyweight_Walking_Lunge", stress = setOf(KNEE)),
    ),
    HINGE(
        FocusArea.LEGS, true,
        option("Barbell_Deadlift", Device.BARBELL, stress = setOf(LOWER_BACK), longLimbs = LongLimbs.BAD),
        option("Trap_Bar_Deadlift", Device.TRAP_BAR, stress = setOf(LOWER_BACK), longLimbs = LongLimbs.GOOD),
        option("Romanian_Deadlift", Device.BARBELL, stress = setOf(LOWER_BACK), longLimbs = LongLimbs.GOOD),
        option("Stiff-Legged_Dumbbell_Deadlift", Device.DUMBBELLS, stress = setOf(LOWER_BACK)),
        option("Pull_Through", Device.CABLE, stress = setOf(LOWER_BACK)),
        option("One-Arm_Kettlebell_Swings", Device.KETTLEBELLS, stress = setOf(LOWER_BACK)),
        option("Hyperextensions_Back_Extensions", Device.BACK_EXTENSION, stress = setOf(LOWER_BACK)),
        option("Single_Leg_Glute_Bridge"),
    ),
    /** Leichteres Kreuzheben, das am selben Tag neben die Kniebeuge passt. */
    HAMSTRINGS(
        FocusArea.LEGS, true,
        option("Romanian_Deadlift", Device.BARBELL, stress = setOf(LOWER_BACK)),
        option("Stiff-Legged_Dumbbell_Deadlift", Device.DUMBBELLS, stress = setOf(LOWER_BACK)),
        option("Pull_Through", Device.CABLE, stress = setOf(LOWER_BACK)),
        option("Hyperextensions_Back_Extensions", Device.BACK_EXTENSION, stress = setOf(LOWER_BACK)),
        option("Single_Leg_Glute_Bridge"),
    ),
    HIP_THRUST(
        FocusArea.GLUTES, false,
        option("Barbell_Hip_Thrust", Device.BARBELL, Device.BENCH),
        option("One-Legged_Cable_Kickback", Device.CABLE),
        option("Butt_Lift_Bridge"),
    ),
    LEG_CURL(
        FocusArea.LEGS, false,
        option("Seated_Leg_Curl", Device.SEATED_LEG_CURL),
        option("Lying_Leg_Curls", Device.LYING_LEG_CURL),
    ),
    LEG_EXTENSION(
        FocusArea.LEGS, false,
        option("Leg_Extensions", Device.LEG_EXTENSION, stress = setOf(KNEE)),
    ),
    CALVES(
        FocusArea.LEGS, false,
        option("Standing_Calf_Raises", Device.STANDING_CALF_RAISE),
        option("Calf_Press_On_The_Leg_Press_Machine", Device.LEG_PRESS),
        option("Seated_Calf_Raise", Device.SEATED_CALF_RAISE),
        option("Standing_Dumbbell_Calf_Raise", Device.DUMBBELLS),
    ),
    CHEST(
        FocusArea.CHEST, true,
        option("Barbell_Bench_Press_-_Medium_Grip", Device.BARBELL, Device.BENCH, stress = setOf(SHOULDER, WRIST), longLimbs = LongLimbs.BAD),
        option("Dumbbell_Bench_Press", Device.DUMBBELLS, Device.BENCH, longLimbs = LongLimbs.GOOD),
        option("Machine_Bench_Press", Device.CHEST_PRESS),
        option("Smith_Machine_Bench_Press", Device.SMITH_MACHINE, Device.BENCH, stress = setOf(SHOULDER, WRIST), longLimbs = LongLimbs.BAD),
        option("Dumbbell_Floor_Press", Device.DUMBBELLS),
        option("Pushups", stress = setOf(WRIST)),
    ),
    CHEST_INCLINE(
        FocusArea.CHEST, true,
        option("Incline_Dumbbell_Press", Device.DUMBBELLS, Device.BENCH, stress = setOf(SHOULDER), longLimbs = LongLimbs.GOOD),
        option("Barbell_Incline_Bench_Press_-_Medium_Grip", Device.BARBELL, Device.BENCH, stress = setOf(SHOULDER, WRIST), longLimbs = LongLimbs.BAD),
        option("Machine_Bench_Press", Device.CHEST_PRESS),
        option("Dumbbell_Floor_Press", Device.DUMBBELLS),
        option("Push-Up_Wide", stress = setOf(SHOULDER, WRIST)),
    ),
    CHEST_FLY(
        FocusArea.CHEST, false,
        option("Butterfly", Device.BUTTERFLY, stress = setOf(SHOULDER)),
        option("Cable_Crossover", Device.CABLE, stress = setOf(SHOULDER)),
        option("Dumbbell_Flyes", Device.DUMBBELLS, Device.BENCH, stress = setOf(SHOULDER)),
    ),
    SHOULDER_PRESS(
        FocusArea.SHOULDERS, true,
        option("Dumbbell_Shoulder_Press", Device.DUMBBELLS, stress = setOf(SHOULDER)),
        option("Standing_Military_Press", Device.BARBELL, stress = setOf(SHOULDER, LOWER_BACK, WRIST)),
        option("Machine_Shoulder_Military_Press", Device.SHOULDER_PRESS, stress = setOf(SHOULDER)),
        option("Shoulder_Press_-_With_Bands", Device.BANDS, stress = setOf(SHOULDER)),
    ),
    LATERAL_RAISE(
        FocusArea.SHOULDERS, false,
        option("Side_Lateral_Raise", Device.DUMBBELLS),
        option("Standing_Low-Pulley_Deltoid_Raise", Device.CABLE),
        option("Lateral_Raise_-_With_Bands", Device.BANDS),
    ),
    REAR_DELT(
        FocusArea.SHOULDERS, false,
        option("Face_Pull", Device.CABLE),
        option("Reverse_Machine_Flyes", Device.BUTTERFLY),
        option("Reverse_Flyes", Device.DUMBBELLS),
        option("Band_Pull_Apart", Device.BANDS),
    ),
    PULLDOWN(
        FocusArea.BACK, true,
        option("Wide-Grip_Lat_Pulldown", Device.LAT_PULLDOWN),
        option("Pullups", Device.PULL_UP_BAR),
        option("Close-Grip_Front_Lat_Pulldown", Device.LAT_PULLDOWN),
        option("Chin-Up", Device.PULL_UP_BAR),
    ),
    ROW(
        FocusArea.BACK, true,
        option("Seated_Cable_Rows", Device.CABLE_ROW),
        option("Bent_Over_Barbell_Row", Device.BARBELL, stress = setOf(LOWER_BACK)),
        option("One-Arm_Dumbbell_Row", Device.DUMBBELLS),
        option("Leverage_High_Row", Device.ROW_MACHINE),
        option("Superman", stress = setOf(LOWER_BACK)),
    ),
    BICEPS(
        FocusArea.ARMS, false,
        option("Dumbbell_Bicep_Curl", Device.DUMBBELLS),
        option("Barbell_Curl", Device.BARBELL, stress = setOf(WRIST)),
        option("Standing_Biceps_Cable_Curl", Device.CABLE),
        option("Hammer_Curls", Device.DUMBBELLS),
        option("Machine_Bicep_Curl", Device.BICEPS_MACHINE),
    ),
    TRICEPS(
        FocusArea.ARMS, false,
        option("Triceps_Pushdown", Device.CABLE),
        option("Cable_Rope_Overhead_Triceps_Extension", Device.CABLE, stress = setOf(SHOULDER)),
        option("Machine_Triceps_Extension", Device.TRICEPS_MACHINE),
        option("Dip_Machine", Device.DIP_MACHINE, stress = setOf(SHOULDER)),
        option("Standing_Dumbbell_Triceps_Extension", Device.DUMBBELLS, stress = setOf(SHOULDER)),
        option("Close-Grip_Barbell_Bench_Press", Device.BARBELL, Device.BENCH, stress = setOf(SHOULDER, WRIST)),
        option("Push-Ups_-_Close_Triceps_Position", stress = setOf(SHOULDER, WRIST)),
    ),
    ABS(
        FocusArea.ABS, false,
        option("Cable_Crunch", Device.CABLE, stress = setOf(LOWER_BACK)),
        option("Hanging_Leg_Raise", Device.PULL_UP_BAR, stress = setOf(SHOULDER)),
        option("Ab_Crunch_Machine", Device.CRUNCH_MACHINE, stress = setOf(LOWER_BACK)),
        option("Crunches", stress = setOf(LOWER_BACK)),
        option("Reverse_Crunch"),
        option("Dead_Bug"),
    ),
}

/** Was ein Tag trainiert. Kommt er mehrmals in der Woche vor, wechseln sich [variants] ab. Wichtiges steht vorne, bei wenig Zeit fällt hinten etwas weg. */
enum class DayKind(internal vararg val variants: List<Slot>) {
    FULL_BODY(
        listOf(Slot.SQUAT, Slot.CHEST, Slot.ROW, Slot.LEG_CURL, Slot.LATERAL_RAISE, Slot.ABS, Slot.BICEPS, Slot.TRICEPS, Slot.CALVES, Slot.HIP_THRUST),
        listOf(Slot.HINGE, Slot.CHEST_INCLINE, Slot.PULLDOWN, Slot.LUNGE, Slot.SHOULDER_PRESS, Slot.ABS, Slot.TRICEPS, Slot.BICEPS, Slot.HIP_THRUST),
        listOf(Slot.SQUAT, Slot.SHOULDER_PRESS, Slot.ROW, Slot.HIP_THRUST, Slot.CHEST, Slot.REAR_DELT, Slot.ABS, Slot.CALVES, Slot.BICEPS, Slot.TRICEPS),
    ),
    UPPER_BODY(
        listOf(Slot.CHEST, Slot.ROW, Slot.SHOULDER_PRESS, Slot.PULLDOWN, Slot.TRICEPS, Slot.BICEPS, Slot.LATERAL_RAISE, Slot.REAR_DELT),
        listOf(Slot.PULLDOWN, Slot.CHEST_INCLINE, Slot.ROW, Slot.SHOULDER_PRESS, Slot.LATERAL_RAISE, Slot.BICEPS, Slot.TRICEPS, Slot.CHEST_FLY),
    ),
    LOWER_BODY(HeavyHinge, HeavySquat),
    PUSH(
        listOf(Slot.CHEST, Slot.SHOULDER_PRESS, Slot.CHEST_INCLINE, Slot.LATERAL_RAISE, Slot.TRICEPS, Slot.CHEST_FLY, Slot.TRICEPS),
        listOf(Slot.SHOULDER_PRESS, Slot.CHEST, Slot.CHEST_INCLINE, Slot.TRICEPS, Slot.LATERAL_RAISE, Slot.CHEST_FLY, Slot.TRICEPS),
    ),
    PULL(
        listOf(Slot.PULLDOWN, Slot.ROW, Slot.REAR_DELT, Slot.BICEPS, Slot.ROW, Slot.BICEPS, Slot.ABS),
        listOf(Slot.ROW, Slot.PULLDOWN, Slot.BICEPS, Slot.REAR_DELT, Slot.PULLDOWN, Slot.BICEPS, Slot.ABS),
    ),
    LEGS(HeavySquat, HeavyHinge),
}

/** Schwere Kniebeuge und schweres Kreuzheben liegen nie am selben Tag. */
private val HeavySquat get() = listOf(Slot.SQUAT, Slot.HAMSTRINGS, Slot.LEG_CURL, Slot.LEG_EXTENSION, Slot.CALVES, Slot.ABS, Slot.HIP_THRUST)
private val HeavyHinge get() = listOf(Slot.HINGE, Slot.LUNGE, Slot.HIP_THRUST, Slot.LEG_CURL, Slot.CALVES, Slot.LEG_EXTENSION, Slot.ABS)

private val OptionsById by lazy { Slot.entries.flatMap { it.options.toList() }.associateBy { it.exerciseId } }

/** Die Geräte, die eine Übung aus den Vorlagen braucht. `null` bei allen anderen. */
internal fun devicesOf(exerciseId: String): Set<Device>? = OptionsById[exerciseId]?.needs

/** Bei welchen Beschwerden eine Übung aus den Vorlagen oft stört. `null` bei allen anderen. */
internal fun stressOf(exerciseId: String): Set<Complaint>? = OptionsById[exerciseId]?.stress

/** Was im Planvorschlag denselben Platz einnehmen kann, in der Reihenfolge der Vorlage. */
internal fun substitutesFor(exerciseId: String): List<String> =
    Slot.entries.map { slot -> slot.options.map { it.exerciseId } }.filter { exerciseId in it }.flatten()
