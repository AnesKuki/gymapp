package io.github.aneskuki.gymapp.domain.exercise

import io.github.aneskuki.gymapp.domain.profile.FocusArea

enum class Muscle(val area: FocusArea) {
    CHEST(FocusArea.CHEST),
    LATS(FocusArea.BACK),
    MIDDLE_BACK(FocusArea.BACK),
    LOWER_BACK(FocusArea.BACK),
    TRAPS(FocusArea.BACK),
    NECK(FocusArea.SHOULDERS),
    SHOULDERS(FocusArea.SHOULDERS),
    BICEPS(FocusArea.ARMS),
    TRICEPS(FocusArea.ARMS),
    FOREARMS(FocusArea.ARMS),
    QUADS(FocusArea.LEGS),
    HAMSTRINGS(FocusArea.LEGS),
    CALVES(FocusArea.LEGS),
    ADDUCTORS(FocusArea.LEGS),
    ABDUCTORS(FocusArea.LEGS),
    GLUTES(FocusArea.GLUTES),
    ABS(FocusArea.ABS),
}

/** Womit man eine Übung macht. */
enum class Gear { BARBELL, DUMBBELLS, MACHINE, CABLE, NONE, PULL_UP_BAR, KETTLEBELL, BAND, OTHER }

/** Übungen mit gleicher Bewegung und gleichem Hauptmuskel können sich ersetzen. */
enum class Movement { PUSH, PULL, SQUAT, HINGE, CORE, CARDIO, STRETCH }

data class Exercise(
    val id: String,
    val german: String,
    val english: String,
    val areas: Set<FocusArea>,
    val gear: Gear,
    val movement: Movement,
    /** Bei eigenen Übungen leer, dort ist nur der Bereich bekannt. */
    val muscles: List<Muscle> = emptyList(),
    /** Muskeln, die mithelfen. */
    val helpers: List<Muscle> = emptyList(),
    /** Weitere Wörter, unter denen man die Übung sucht. */
    val synonyms: String = "",
    val group: Group = Group.MORE,
) {
    /** In dieser Reihenfolge stehen die Übungen in der Liste. */
    enum class Group { OWN, COMMON, MORE }

    fun name(isGerman: Boolean) = if (isGerman) german else english
}
