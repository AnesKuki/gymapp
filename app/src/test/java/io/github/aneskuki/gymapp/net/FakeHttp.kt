package io.github.aneskuki.gymapp.net

import java.io.IOException

/** Antwortet mit [next] und merkt sich, was gesendet wurde. Ohne [next] gibt es kein Internet. */
class FakeHttp(var next: HttpAnswer? = null) : Http {
    class Request(val url: String, val headers: Map<String, String>, val body: String?)

    val requests = mutableListOf<Request>()

    override suspend fun send(url: String, headers: Map<String, String>, body: String?): HttpAnswer {
        requests += Request(url, headers, body)
        return next ?: throw IOException("Kein Internet")
    }
}
