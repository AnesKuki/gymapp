package io.github.aneskuki.gymapp.domain.food

/** Ein Lebensmittel, wie die KI es auf einem Foto geschätzt hat. `null`, wenn die Zahlen nicht sein können. [id] gehört zu keinem gespeicherten Lebensmittel. */
fun estimatedServing(id: String, name: String, grams: Double, per100: Nutrients): Serving? {
    // Der Name kommt von außen, also einzeilig und nicht zu lang.
    val shortName = name.replace(Regex("\\s+"), " ").trim().take(60)
    if (shortName.isEmpty() || grams !in 1.0..MAX_AMOUNT || !per100.isPossibleIn100Grams) return null
    return Serving(id, shortName, per100, portionGrams = grams, grams = grams, isPortions = false)
}
