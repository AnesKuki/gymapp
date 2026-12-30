package io.github.aneskuki.gymapp.nutrition

import io.github.aneskuki.gymapp.data.OwnFood
import io.github.aneskuki.gymapp.domain.food.Nutrients
import io.github.aneskuki.gymapp.net.FakeHttp
import io.github.aneskuki.gymapp.net.HttpAnswer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Die Antworten sind gekürzte echte. */
@RunWith(RobolectricTestRunner::class)
class OpenFoodFactsClientTest {
    private val http = FakeHttp()

    private fun find(answer: String, code: Int = 200, isGerman: Boolean = true) = runBlocking {
        http.next = HttpAnswer(code, answer)
        OpenFoodFactsClient(http, "Gym/1 (https://github.com/AnesKuki/gymapp)").find("4008400401621", isGerman)
    }

    private fun product(more: String = "", nutrients: String = NUTRIENTS, per: String = "100g") =
        """{"status":"success","product":{"product_name":"Melk Lait","product_name_de":"Alpenvollmilch-\n schokolade","brands":"Fin Carré, Lidl"$more,"nutrition":{"aggregated_set":{"per":"$per","nutrients":{$nutrients}}}}}"""

    private fun byHand(result: ScanResult) = result as ScanResult.ByHand

    @Test
    fun `a complete product has its values and its portion`() {
        val result = find(product(""","serving_quantity":16.7,"serving_quantity_unit":"g""""))
        val expected = OwnFood("ean4008400401621", "Alpenvollmilch- schokolade (Fin Carré)", Nutrients(535.0, 6.9, 57.9, 30.2), 16.7, isScanned = true)
        assertEquals(ScanResult.Found(expected), result)
        assertEquals("Melk Lait (Fin Carré)", (find(product(), isGerman = false) as ScanResult.Found).food.name)
    }

    @Test
    fun `only the barcode, the app and its repo are sent`() {
        find(product())
        val request = http.requests.single()
        assertEquals("https://world.openfoodfacts.org/api/v3.6/product/4008400401621", request.url.substringBefore('?'))
        assertEquals(mapOf("User-Agent" to "Gym/1 (https://github.com/AnesKuki/gymapp)"), request.headers)
        assertNull(request.body)
    }

    @Test
    fun `without calories the kilojoules count, and without a portion it is 100 g`() {
        val food = (find(product(nutrients = NUTRIENTS.replace("energy-kcal", "energy-kj").replace("535", "2234"), per = "100ml")) as ScanResult.Found).food
        assertEquals(533.9, food.per100.kcal, .1)
        assertEquals(100.0, food.portionGrams, 0.0)
    }

    @Test
    fun `an unknown product is entered by hand`() {
        assertEquals(ScanResult.ByHand(ScanProblem.UNKNOWN), find("""{"status":"failure","result":{"id":"product_not_found"}}""", code = 404))
    }

    @Test
    fun `an incomplete product keeps what is known`() {
        val noFat = byHand(find(product(nutrients = NUTRIENTS.substringBefore(",\"fat\""))))
        assertEquals(ScanProblem.INCOMPLETE, noFat.problem)
        assertEquals(FoodFacts("Alpenvollmilch- schokolade (Fin Carré)", 535.0, 6.9, 57.9), noFat.facts)
        // Geschätzt, für eine andere Menge oder unmöglich ist so gut wie nichts.
        assertNull(byHand(find(product(nutrients = NUTRIENTS.replace("\"value\":30.2", "\"value\":30.2,\"source\":\"estimate\"")))).facts.fat)
        assertNull(byHand(find(product(per = "serving"))).facts.kcal)
        assertEquals(ScanProblem.INCOMPLETE, byHand(find(product(nutrients = NUTRIENTS.replace("535", "2234")))).problem)
        assertEquals(ScanProblem.INCOMPLETE, byHand(find("""{"product":{"brands":"X","product_name":null}}""")).problem)
    }

    @Test
    fun `no internet, a busy server and nonsense lead to entering it by hand`() {
        assertEquals(ScanProblem.OFFLINE, byHand(find("Zu viele Anfragen", code = 429)).problem)
        assertEquals(ScanProblem.OFFLINE, byHand(find("", code = 503)).problem)
        assertEquals(ScanProblem.OFFLINE, byHand(find("<html>WLAN-Anmeldung</html>")).problem)
        http.next = null
        assertEquals(ScanProblem.OFFLINE, byHand(runBlocking { OpenFoodFactsClient(http, "").find("1", true) }).problem)
    }

    private companion object {
        const val NUTRIENTS = """"energy-kcal":{"unit":"kcal","value":535},"proteins":{"unit":"g","value":6.9},"carbohydrates":{"unit":"g","value":57.9},"fat":{"unit":"g","value":30.2}"""
    }
}
