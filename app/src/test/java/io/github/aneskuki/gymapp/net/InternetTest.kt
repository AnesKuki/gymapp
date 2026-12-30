package io.github.aneskuki.gymapp.net

import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class InternetTest {
    /** Beantwortet genau eine Anfrage mit [answer] und gibt zurück, was ankam. */
    private fun exchange(answer: String, body: String?): Pair<HttpAnswer, String> = ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
        var received = ""
        val serving = thread {
            server.accept().use { socket ->
                val input = socket.getInputStream()
                while (!received.contains("\r\n\r\n") || (body != null && !received.endsWith(body))) received += input.read().toChar()
                socket.getOutputStream().write(answer.replace("\n", "\r\n").toByteArray())
            }
        }
        val result = runBlocking { Internet.send("http://127.0.0.1:${server.localPort}/x", mapOf("User-Agent" to "Gym/1"), body) }
        serving.join()
        result to received
    }

    @Test
    fun `an answer with an error code still has its text`() {
        val (answer, received) = exchange("HTTP/1.1 404 Not Found\nContent-Length: 4\n\nnope", body = null)
        assertEquals(404 to "nope", answer.code to answer.body)
        assertTrue(received, received.startsWith("GET /x ") && "User-Agent: Gym/1" in received)
    }

    @Test
    fun `a body is sent as JSON, and nobody is redirected`() {
        val (answer, received) = exchange("HTTP/1.1 302 Found\nLocation: http://127.0.0.1:1/other\nContent-Length: 0\n\n", body = "{}")
        assertEquals(302, answer.code)
        assertTrue(received, received.startsWith("POST /x ") && "Content-Type: application/json" in received)
    }

    @Test
    fun `without a connection there is an IOException`() {
        val closed = ServerSocket(0).use { it.localPort }
        assertThrows(IOException::class.java) { runBlocking { Internet.send("http://127.0.0.1:$closed/", emptyMap(), null) } }
    }
}
