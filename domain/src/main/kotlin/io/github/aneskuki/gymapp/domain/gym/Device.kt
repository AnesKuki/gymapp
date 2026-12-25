package io.github.aneskuki.gymapp.domain.gym

/** Einstellbare Gewichte von [minKg] bis [maxKg], immer [stepKg] auseinander. */
// shortcut: ein gleicher Abstand je Gerät. Wechselt er bei einem Gerät, bräuchte es hier eine Liste von Gewichten.
data class WeightSteps(val minKg: Double, val maxKg: Double, val stepKg: Double)

/** Die Zahlen, auf die man sich ein Gerät einstellt. `null` heißt: nicht eingestellt. */
data class SeatSettings(val seat: Int? = null, val back: Int? = null, val pad: Int? = null)

/** Geräte, die die App kennt. Die Gewichte sind übliche Werte zum Anpassen, [isTypical] steht in der Vorlage. */
enum class Device(val group: Group, val weights: WeightSteps? = null, val isTypical: Boolean = true) {
    LEG_PRESS(Group.MACHINES, WeightSteps(5.0, 200.0, 5.0)),
    HACK_SQUAT(Group.MACHINES, WeightSteps(0.0, 200.0, 5.0), isTypical = false),
    LEG_EXTENSION(Group.MACHINES, WeightSteps(5.0, 100.0, 5.0)),
    SEATED_LEG_CURL(Group.MACHINES, WeightSteps(5.0, 100.0, 5.0)),
    LYING_LEG_CURL(Group.MACHINES, WeightSteps(5.0, 100.0, 5.0), isTypical = false),
    ABDUCTOR(Group.MACHINES, WeightSteps(5.0, 100.0, 5.0)),
    ADDUCTOR(Group.MACHINES, WeightSteps(5.0, 100.0, 5.0)),
    STANDING_CALF_RAISE(Group.MACHINES, WeightSteps(5.0, 150.0, 5.0)),
    SEATED_CALF_RAISE(Group.MACHINES, WeightSteps(5.0, 100.0, 5.0), isTypical = false),
    CHEST_PRESS(Group.MACHINES, WeightSteps(5.0, 120.0, 5.0)),
    BUTTERFLY(Group.MACHINES, WeightSteps(5.0, 100.0, 5.0)),
    SHOULDER_PRESS(Group.MACHINES, WeightSteps(5.0, 100.0, 5.0)),
    DIP_MACHINE(Group.MACHINES, WeightSteps(5.0, 100.0, 5.0), isTypical = false),
    LAT_PULLDOWN(Group.MACHINES, WeightSteps(5.0, 100.0, 5.0)),
    CABLE_ROW(Group.MACHINES, WeightSteps(5.0, 100.0, 5.0)),
    ROW_MACHINE(Group.MACHINES, WeightSteps(5.0, 100.0, 5.0)),
    CABLE(Group.MACHINES, WeightSteps(2.5, 80.0, 2.5)),
    SMITH_MACHINE(Group.MACHINES, WeightSteps(10.0, 200.0, 2.5)),
    BICEPS_MACHINE(Group.MACHINES, WeightSteps(5.0, 80.0, 5.0), isTypical = false),
    TRICEPS_MACHINE(Group.MACHINES, WeightSteps(5.0, 80.0, 5.0), isTypical = false),
    CRUNCH_MACHINE(Group.MACHINES, WeightSteps(5.0, 80.0, 5.0), isTypical = false),

    BARBELL(Group.FREE_WEIGHTS, WeightSteps(20.0, 200.0, 2.5)),
    DUMBBELLS(Group.FREE_WEIGHTS, WeightSteps(2.0, 40.0, 2.0)),
    KETTLEBELLS(Group.FREE_WEIGHTS, WeightSteps(4.0, 32.0, 4.0)),
    TRAP_BAR(Group.FREE_WEIGHTS, WeightSteps(20.0, 200.0, 2.5), isTypical = false),

    BENCH(Group.NO_WEIGHTS),
    PULL_UP_BAR(Group.NO_WEIGHTS),
    DIP_BARS(Group.NO_WEIGHTS),
    BACK_EXTENSION(Group.NO_WEIGHTS),
    BANDS(Group.NO_WEIGHTS, isTypical = false),

    TREADMILL(Group.CARDIO),
    BIKE(Group.CARDIO),
    CROSSTRAINER(Group.CARDIO),
    ROWING_ERGOMETER(Group.CARDIO),
    STAIR_CLIMBER(Group.CARDIO),
    ;

    /** In dieser Reihenfolge stehen die Geräte in der Liste. */
    enum class Group { MACHINES, FREE_WEIGHTS, NO_WEIGHTS, CARDIO }

    companion object {
        /** Die Vorlage „Typisches Studio“. */
        val typical = entries.filter { it.isTypical }
    }
}
