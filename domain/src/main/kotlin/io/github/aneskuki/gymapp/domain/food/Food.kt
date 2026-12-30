package io.github.aneskuki.gymapp.domain.food

/** Kalorien und Nährstoffe, die Nährstoffe in Gramm. */
data class Nutrients(val kcal: Double = 0.0, val protein: Double = 0.0, val carbs: Double = 0.0, val fat: Double = 0.0) {
    operator fun times(factor: Double) = Nutrients(kcal * factor, protein * factor, carbs * factor, fat * factor)

    operator fun plus(other: Nutrients) = Nutrients(kcal + other.kcal, protein + other.protein, carbs + other.carbs, fat + other.fat)
}

/** Ein Lebensmittel, [per100] gilt für 100 g. [portionGrams] ist eine grobe Annahme, [synonyms] sind weitere Suchwörter. */
data class Food(
    val id: String,
    val german: String,
    val english: String,
    val per100: Nutrients,
    val portionGrams: Double,
    val isCommon: Boolean = false,
    val synonyms: String = "",
) {
    fun name(isGerman: Boolean) = if (isGerman) german else english
}

enum class MealTime { BREAKFAST, LUNCH, DINNER, SNACK }

/** Der nächste Wert nach einem Tipp auf Plus oder Minus. Kleine Mengen ändern sich in kleinen Schritten, unter einen Schritt geht es nicht. */
fun stepAmount(amount: Double, isMore: Boolean, isPortions: Boolean): Double {
    val step = when {
        isPortions -> .5
        amount < 10 || (amount == 10.0 && !isMore) -> 1.0
        amount < 50 || (amount == 50.0 && !isMore) -> 5.0
        else -> 10.0
    }
    return (if (isMore) amount + step else amount - step).coerceIn(step, MAX_AMOUNT)
}

const val MAX_AMOUNT = 9999.0
