package io.github.aneskuki.gymapp.domain.profile

import java.io.Serializable
import java.time.LocalDate

enum class Goal { BUILD_MUSCLE, LOSE_WEIGHT, STRENGTH, FITNESS }

enum class Sex { MALE, FEMALE, DIVERSE_OR_UNSTATED }

enum class Experience { BEGINNER, UP_TO_TWO_YEARS, LONGER }

enum class TrainingPlace(internal val usualEquipment: Set<Equipment>) {
    GYM(Equipment.entries.toSet() - Equipment.TRAP_BAR),
    HOME(emptySet()),
    BOTH(Equipment.entries.toSet() - Equipment.TRAP_BAR),
}

enum class Equipment { BARBELL_AND_BENCH, DUMBBELLS, CABLE, MACHINES, PULL_UP_BAR, TRAP_BAR }

enum class FocusArea { CHEST, BACK, SHOULDERS, ARMS, LEGS, GLUTES, ABS }

enum class Complaint { SHOULDER, LOWER_BACK, KNEE, WRIST }

/** Eine Angabe, ohne die das Profil nicht vollständig ist. */
enum class Answer { GOAL, SEX, BIRTH_YEAR, HEIGHT, WEIGHT, TARGET_WEIGHT, EXPERIENCE, TRAINING_DAYS, SESSION_MINUTES, PLACE }

/** Die Namen stehen in der Datenbank. Neue dürfen dazukommen, alte müssen bleiben. */
enum class OnboardingStep(val answers: List<Answer> = emptyList()) {
    WELCOME,
    GOAL(listOf(Answer.GOAL)),
    PRIORITIES,
    COMPLAINTS,
    ABOUT(listOf(Answer.SEX, Answer.BIRTH_YEAR, Answer.HEIGHT)),
    WEIGHT(listOf(Answer.WEIGHT, Answer.TARGET_WEIGHT)),
    TRAINING(listOf(Answer.EXPERIENCE, Answer.TRAINING_DAYS, Answer.SESSION_MINUTES)),
    PLACE(listOf(Answer.PLACE)),
    SLEEP,
}

/** Die Angaben aus dem Onboarding. `null` heißt: noch nicht beantwortet. */
data class Profile(
    val goal: Goal? = null,
    val sex: Sex? = null,
    val birthYear: Int? = null,
    val heightCm: Int? = null,
    val weightKg: Double? = null,
    val targetWeightKg: Double? = null,
    val experience: Experience? = null,
    val trainingDays: Int? = null,
    val sessionMinutes: Int? = null,
    val place: TrainingPlace? = null,
    val equipment: Set<Equipment> = emptySet(),
    val focusAreas: Set<FocusArea> = emptySet(),
    val complaints: Set<Complaint> = emptySet(),
    val sleepGoalMinutes: Int = 8 * 60,
    /** Der von der Uhr gemessene Grundumsatz, erst nach Bestätigung. Ohne ihn rechnet die App selbst. */
    val measuredRestingKcal: Int? = null,
    /** So viel kommt nach dem Gewichtstrend auf das Kalorienziel drauf oder geht ab, auch das erst nach Bestätigung. */
    val kcalCorrection: Int? = null,
    val kcalCorrectedOn: LocalDate? = null,
    /** Ein übernommener Vorschlag für das Protein. Ohne ihn richtet es sich nach dem Ziel. */
    val proteinPerKg: Double? = null,
) : Serializable {
    fun invalidAnswers(currentYear: Int): Set<Answer> = Answer.entries.filterNotTo(mutableSetOf()) { answer ->
        when (answer) {
            Answer.GOAL -> goal != null
            Answer.SEX -> sex != null
            Answer.BIRTH_YEAR -> birthYear != null && birthYear in birthYears(currentYear)
            Answer.HEIGHT -> heightCm != null && heightCm in HEIGHT_CM
            Answer.WEIGHT -> weightKg != null && weightKg in WEIGHT_KG
            Answer.TARGET_WEIGHT -> targetWeightKg != null && targetWeightKg in WEIGHT_KG
            Answer.EXPERIENCE -> experience != null
            Answer.TRAINING_DAYS -> trainingDays != null
            Answer.SESSION_MINUTES -> sessionMinutes != null
            Answer.PLACE -> place != null
        }
    }

    /** Bekannt ist nur das Geburtsjahr. Wer dieses Jahr erst 18 wird, kann noch 17 sein und zählt deshalb nicht dazu. */
    fun isAdult(currentYear: Int) = birthYear != null && currentYear - birthYear > 18

    /** Schlägt die üblichen Geräte des Orts vor, solange niemand sie von Hand geändert hat. */
    fun withPlace(newPlace: TrainingPlace): Profile {
        val untouched = equipment == (place?.usualEquipment ?: emptySet<Equipment>())
        return copy(place = newPlace, equipment = if (untouched) newPlace.usualEquipment else equipment)
    }

    fun withCorrectedKcal(change: Int, today: LocalDate) = copy(kcalCorrection = (kcalCorrection ?: 0) + change, kcalCorrectedOn = today)

    fun withMoreSleep() = copy(sleepGoalMinutes = (sleepGoalMinutes + SLEEP_STEP).coerceAtMost(SLEEP_MINUTES.last))

    fun withLessSleep() = copy(sleepGoalMinutes = (sleepGoalMinutes - SLEEP_STEP).coerceAtLeast(SLEEP_MINUTES.first))

    companion object {
        private const val serialVersionUID = 1L
        private const val SLEEP_STEP = 30

        val HEIGHT_CM = 120..230
        val WEIGHT_KG = 30.0..300.0
        val SLEEP_MINUTES = 5 * 60..12 * 60
        val TRAINING_DAYS = 2..6
        val SESSION_MINUTES = listOf(30, 45, 60, 75, 90)

        fun birthYears(currentYear: Int) = currentYear - 100..currentYear - 14
    }
}

/** Liest ein getipptes Gewicht, egal ob mit Komma oder Punkt. */
fun parseKilograms(text: String): Double? = text.replace(',', '.').toDoubleOrNull()
