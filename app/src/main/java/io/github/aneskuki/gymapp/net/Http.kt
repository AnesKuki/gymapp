package io.github.aneskuki.gymapp.net

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class HttpAnswer(val code: Int, val body: String)

/** Eine Anfrage ins Internet, mit [body] eine zum Senden. Jede Antwort zählt, auch eine mit Fehlercode. Kommt keine an, gibt es eine [IOException]. */
fun interface Http {
    @Throws(IOException::class)
    suspend fun send(url: String, headers: Map<String, String>, body: String?): HttpAnswer
}

object Internet : Http {
    private const val CONNECT_MILLIS = 10_000

    private const val READ_MILLIS = 60_000

    /** Google denkt über einen Plan manchmal Minuten nach. */
    private const val ANSWER_MILLIS = 240_000
    private const val MAX_BYTES = 1024 * 1024

    override suspend fun send(url: String, headers: Map<String, String>, body: String?) = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = CONNECT_MILLIS
            connection.readTimeout = if (body == null) READ_MILLIS else ANSWER_MILLIS
            // Sonst bekäme ein anderer Server die Kopfzeilen, und darin steht vielleicht ein Schlüssel.
            connection.instanceFollowRedirects = false
            headers.forEach(connection::setRequestProperty)
            if (body != null) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = connection.responseCode
            HttpAnswer(code, (if (code < 400) connection.inputStream else connection.errorStream)?.use(::read).orEmpty())
        } finally {
            connection.disconnect()
        }
    }

    private fun read(input: InputStream): String {
        val content = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) return content.toString("UTF-8")
            content.write(buffer, 0, count)
            if (content.size() > MAX_BYTES) throw IOException("Antwort zu groß")
        }
    }
}
