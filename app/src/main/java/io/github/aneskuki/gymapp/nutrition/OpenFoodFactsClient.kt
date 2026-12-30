package io.github.aneskuki.gymapp.nutrition

import androidx.annotation.StringRes
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.OwnFood
import io.github.aneskuki.gymapp.data.barcodeId
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.net.Http
import java.io.IOException
import org.json.JSONException
import org.json.JSONObject

/** Was über ein Lebensmittel bekannt ist, die Nährwerte für 100 g. Was fehlt, ist leer. */
data class FoodFacts(
    val name: String = "",
    val kcal: Double? = null,
    val protein: Double? = null,
    val carbs: Double? = null,
    val fat: Double? = null,
    val portionGrams: Double? = null,
) {
    /** `null`, wenn etwas fehlt oder nicht sein kann. */
    val per100 get() = if (kcal == null || protein == null || carbs == null || fat == null) null else Nutrients(kcal, protein, carbs, fat).takeIf { it.isPossibleIn100Grams }
}

enum class ScanProblem(@param:StringRes val note: Int) { UNKNOWN(R.string.scan_unknown), INCOMPLETE(R.string.scan_incomplete), OFFLINE(R.string.scan_offline) }

sealed interface ScanResult {
    data class Found(val food: OwnFood) : ScanResult

    /** Weiter geht es von Hand, mit allem, was in [facts] schon steht. */
    data class ByHand(val problem: ScanProblem, val facts: FoodFacts = FoodFacts()) : ScanResult
}

/** Fragt [Open Food Facts](https://openfoodfacts.github.io/openfoodfacts-server/api/) nach einem Barcode. Hin geht nur der Barcode. [userAgent] nennt App und Repo, wie es dort gewünscht ist. */
class OpenFoodFactsClient(private val http: Http, private val userAgent: String) {
    suspend fun find(barcode: String, isGerman: Boolean): ScanResult {
        val json = try {
            val answer = http.send("$ADDRESS/$barcode?fields=$FIELDS", mapOf("User-Agent" to userAgent), body = null)
            // 404 heißt nur „kenne ich nicht“. Alles andere ist eine Störung oder zu viele Anfragen.
            if (answer.code != 200 && answer.code != 404) return ScanResult.ByHand(ScanProblem.OFFLINE)
            JSONObject(answer.body)
        } catch (_: IOException) {
            return ScanResult.ByHand(ScanProblem.OFFLINE)
        } catch (_: JSONException) {
            // Zum Beispiel die Anmeldeseite eines WLANs.
            return ScanResult.ByHand(ScanProblem.OFFLINE)
        }
        val facts = json.optJSONObject("product")?.let { facts(it, isGerman) } ?: return ScanResult.ByHand(ScanProblem.UNKNOWN)
        val per100 = facts.per100
        if (facts.name.isEmpty() || per100 == null) return ScanResult.ByHand(ScanProblem.INCOMPLETE, facts)
        return ScanResult.Found(OwnFood(barcodeId(barcode), facts.name, per100, facts.portionGrams ?: 100.0, isScanned = true))
    }

    private fun facts(product: JSONObject, isGerman: Boolean): FoodFacts {
        val names = listOf("product_name_de", "product_name", "product_name_en").let { if (isGerman) it else it.reversed() }
        val name = names.firstNotNullOfOrNull { product.text(it) }.orEmpty()
        val brand = product.text("brands")?.substringBefore(',')?.trim().orEmpty()

        val values = product.optJSONObject("nutrition")?.optJSONObject("aggregated_set")
        val nutrients = values?.optJSONObject("nutrients")?.takeIf { values.optString("per") in listOf("100g", "100ml") }
        // Manches rechnet die Datenbank nur aus der Zutatenliste hoch, das ist zu ungenau.
        fun value(key: String) = nutrients?.optJSONObject(key)?.takeIf { it.optString("source") != "estimate" }?.optDouble("value")?.takeIf { it.isFinite() && it >= 0 }
        return FoodFacts(
            name = if (name.isEmpty() || brand.isEmpty() || name.contains(brand, ignoreCase = true)) name else "$name ($brand)",
            kcal = value("energy-kcal") ?: value("energy-kj")?.div(KILOJOULES),
            protein = value("proteins"),
            carbs = value("carbohydrates"),
            fat = value("fat"),
            // shortcut: 1 ml zählt als 1 g. Bei Öl sind das 8 % zu viel, genauer ginge es nur mit der Dichte.
            portionGrams = product.optDouble("serving_quantity").takeIf { it.isFinite() && it in 1.0..MAX_PORTION && product.text("serving_quantity_unit") in listOf(null, "g", "ml") },
        )
    }

    /** Einzeilig und nicht zu lang, denn dort kann jeder alles eintragen. */
    private fun JSONObject.text(key: String) = if (isNull(key)) null else optString(key).replace(Regex("\\s+"), " ").trim().take(MAX_NAME).ifEmpty { null }

    private companion object {
        /** Die Version steht fest dabei, sonst ändert sich eines Tages die Form der Antwort. */
        const val ADDRESS = "https://world.openfoodfacts.org/api/v3.6/product"
        const val FIELDS = "product_name,product_name_de,product_name_en,brands,serving_quantity,serving_quantity_unit,nutrition"
        const val KILOJOULES = 4.184
        const val MAX_PORTION = 2000.0
        const val MAX_NAME = 60
    }
}
