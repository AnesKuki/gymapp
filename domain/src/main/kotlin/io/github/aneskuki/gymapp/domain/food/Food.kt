package io.github.aneskuki.gymapp.domain.food

/** Kalorien und Nährstoffe, die Nährstoffe in Gramm. */
data class Nutrients(val kcal: Double = 0.0, val protein: Double = 0.0, val carbs: Double = 0.0, val fat: Double = 0.0) {
    operator fun times(factor: Double) = Nutrients(kcal * factor, protein * factor, carbs * factor, fat * factor)

    operator fun plus(other: Nutrients) = Nutrients(kcal + other.kcal, protein + other.protein, carbs + other.carbs, fat + other.fat)

    /** Ob das in 100 g stecken kann. Reines Fett hat 900 kcal. Ein wenig Luft bleibt, weil auf Packungen gerundet wird. */
    val isPossibleIn100Grams get() = kcal in 0.0..950.0 && listOf(protein, carbs, fat).all { it in 0.0..100.0 } && protein + carbs + fat <= 105
}

/** Woher ein Lebensmittel kommt. [SCANNED] steht für die Werte von Open Food Facts. */
enum class Origin { BUNDLED, OWN, SCANNED, MEAL }

/** Ein Lebensmittel, [per100] gilt für 100 g. [portionGrams] ist eine grobe Annahme, [synonyms] sind weitere Suchwörter. */
data class Food(
    val id: String,
    val german: String,
    val english: String,
    val per100: Nutrients,
    val portionGrams: Double,
    val isCommon: Boolean = false,
    val synonyms: String = "",
    val origin: Origin = Origin.BUNDLED,
) {
    fun name(isGerman: Boolean) = if (isGerman) german else english
}

/** So viel von einem Lebensmittel. Name und Werte stehen mit drin, damit alles bleibt, wie es war, auch wenn sich das Lebensmittel ändert. */
data class Serving(
    val foodId: String,
    val name: String,
    val per100: Nutrients,
    val portionGrams: Double,
    val grams: Double,
    /** In Portionen eingetragen statt in Gramm. */
    val isPortions: Boolean,
) {
    val nutrients get() = per100 * (grams / 100)
}

/** Der Vorschlag für [food]: so viel wie beim letzten Mal, sonst eine Portion. Bei Portionen zählt die Anzahl, falls die Portion inzwischen größer ist. */
fun suggestServing(food: Food, name: String, last: Serving?): Serving {
    val grams = when {
        last == null -> food.portionGrams
        last.isPortions -> last.grams / last.portionGrams * food.portionGrams
        else -> last.grams
    }
    return Serving(food.id, name, food.per100, food.portionGrams, grams, last?.isPortions ?: true)
}

data class Ingredient(val id: String, val serving: Serving)

/** Einmal angelegt, danach eingetragen wie ein einzelnes Lebensmittel. */
data class Meal(val id: String, val name: String, val ingredients: List<Ingredient> = emptyList()) {
    val grams get() = ingredients.sumOf { it.serving.grams }

    val nutrients get() = ingredients.fold(Nutrients()) { sum, it -> sum + it.serving.nutrients }

    /** Eine Portion ist die ganze Mahlzeit. `null`, solange nichts drin ist. */
    fun toFood(): Food? = if (grams > 0) Food(id, name, name, nutrients * (100 / grams), grams, origin = Origin.MEAL) else null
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
