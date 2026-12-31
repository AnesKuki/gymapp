package io.github.aneskuki.gymapp.ai

import android.util.Base64
import io.github.aneskuki.gymapp.net.FakeHttp
import io.github.aneskuki.gymapp.net.HttpAnswer
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Eine Antwort, wie Google sie schickt, mit [text] als Ergebnis. */
fun geminiAnswer(text: String) = HttpAnswer(
    200,
    JSONObject("""{"status":"completed","steps":[{"type":"thought","signature":"x"},{"type":"model_output","content":[{"type":"text"}]}]}""")
        .apply { getJSONArray("steps").getJSONObject(1).getJSONArray("content").getJSONObject(0).put("text", text) }.toString(),
)

fun food(name: String, grams: Double, kcal: Double) = """{"name":"$name","grams":$grams,"kcal_per_100g":$kcal,"protein_per_100g":10,"carbs_per_100g":20,"fat_per_100g":5}"""

@RunWith(RobolectricTestRunner::class)
class GeminiClientTest {
    private val http = FakeHttp()
    private val client = GeminiClient(http)
    private val photo = byteArrayOf(1, 2, 3)

    private fun estimate(answer: HttpAnswer?, hint: String = "") = runBlocking {
        http.next = answer
        client.estimate(TEST_KEY, photo, hint, isGerman = true)
    }

    private fun problem(answer: HttpAnswer?) = assertThrows(AiException::class.java) { estimate(answer) }.problem

    @Test
    fun `a good answer becomes food with amounts`() {
        val foods = estimate(geminiAnswer("""{"foods":[${food("Reis\n gekocht", 180.0, 130.0)},${food("Curry", 250.0, 110.0)}]}"""))
        assertEquals(listOf("Reis gekocht", "Curry"), foods.map { it.name })
        assertEquals(234.0, foods.first().nutrients.kcal, .001)
        assertEquals(180.0, foods.first().grams, 0.0)
        assertEquals(2, foods.map { it.foodId }.toSet().size)
    }

    @Test
    fun `only the photo and the sentence are sent, and Google keeps neither`() {
        estimate(geminiAnswer("""{"foods":[${food("Reis", 1.0, 130.0)}]}"""), hint = " mit viel Öl ")
        val request = http.requests.single()
        assertEquals("https://generativelanguage.googleapis.com/v1beta/interactions", request.url)
        assertEquals(TEST_KEY, request.headers["x-goog-api-key"])
        assertFalse(TEST_KEY in request.url + request.body)

        val body = JSONObject(checkNotNull(request.body))
        assertEquals(setOf("model", "store", "system_instruction", "input", "generation_config", "response_format"), body.keys().asSequence().toSet())
        assertFalse(body.getBoolean("store"))
        val input = body.getJSONArray("input")
        assertEquals("Estimate this meal. Note about it: mit viel Öl", input.getJSONObject(0).getString("text"))
        assertArrayEquals(photo, Base64.decode(input.getJSONObject(1).getString("data"), Base64.DEFAULT))
        assertEquals(2, input.length())
    }

    @Test
    fun `an empty, broken or impossible answer is no estimate`() {
        val unusable = listOf(
            """{"foods":[]}""", "", "Das sieht lecker aus!", """{"foods":[{"name":"Reis"}]}""", """{"foods":[{"name":"Re""",
            """{"foods":[${food("Reis", 180.0, 130.0)},${food("Curry", 250.0, 5000.0)}]}""", """{"foods":[${food("Reis", 0.0, 130.0)}]}""", """{"foods":[${food(" ", 10.0, 130.0)}]}""",
        )
        unusable.forEach { assertEquals(it, AiProblem.UNCLEAR, problem(geminiAnswer(it))) }
        assertEquals(AiProblem.UNCLEAR, problem(HttpAnswer(200, "<html>WLAN-Anmeldung</html>")))
        assertEquals(AiProblem.UNCLEAR, problem(HttpAnswer(200, """{"status":"failed"}""")))
    }

    @Test
    fun `every error has its own problem`() {
        fun words(code: Int, word: String) = HttpAnswer(code, """{"error":{"code":"$word","message":"x"}}""")
        // So antwortete Google am 30.12.2026 auf einen erfundenen Schlüssel.
        val wrongKey = """[{"error":{"code":400,"message":"API key not valid.","status":"INVALID_ARGUMENT","details":[{"@type":"type.googleapis.com/google.rpc.ErrorInfo","reason":"API_KEY_INVALID"}]}}]"""
        assertEquals(AiProblem.WRONG_KEY, problem(HttpAnswer(400, wrongKey)))
        assertEquals(AiProblem.WRONG_KEY, problem(words(401, "authentication")))
        assertEquals(AiProblem.WRONG_KEY, problem(words(403, "permission_denied")))
        assertEquals(AiProblem.BILLING, problem(words(400, "failed_precondition")))
        assertEquals(AiProblem.BILLING, problem(words(402, "payment_required")))
        assertEquals(AiProblem.BILLING, problem(HttpAnswer(403, """{"error":{"code":403,"status":"PERMISSION_DENIED","details":[{"reason":"BILLING_DISABLED"}]}}""")))
        assertEquals(AiProblem.LIMIT, problem(words(429, "quota_exceeded")))
        fun quota(limit: Int) = HttpAnswer(429, """{"error":{"code":429,"status":"RESOURCE_EXHAUSTED","message":"You exceeded your current quota.\\n* Quota exceeded for metric: free_tier_requests, limit: $limit, model: x"}}""")
        assertEquals(AiProblem.NOT_FREE, problem(quota(0)))
        assertEquals(AiProblem.LIMIT, problem(quota(20)))
        assertEquals("Key … is tired", assertThrows(AiException::class.java) { estimate(HttpAnswer(429, """{"error":{"message":"Key $TEST_KEY is tired"}}""")) }.detail)
        assertEquals(AiProblem.OTHER, problem(words(400, "invalid_request")))
        assertEquals(AiProblem.OTHER, problem(words(404, "model_not_found")))
        assertEquals(AiProblem.OTHER, problem(HttpAnswer(503, "")))
        assertEquals(AiProblem.OFFLINE, problem(null))
    }

    @Test
    fun `the check accepts a cut off answer and sends nothing that is no key`() = runBlocking {
        http.next = HttpAnswer(200, """{"status":"incomplete"}""")
        client.check(TEST_KEY)
        assertEquals(1, http.requests.size)
        listOf("", "kurz", "Das ist ein ganzer Satz und kein Schlüssel", "$TEST_KEY\nX-Other: 1").forEach { text ->
            assertEquals(AiProblem.WRONG_KEY, assertThrows(AiException::class.java) { runBlocking { client.check(text) } }.problem)
        }
        assertTrue(http.requests.size == 1)
    }
}
