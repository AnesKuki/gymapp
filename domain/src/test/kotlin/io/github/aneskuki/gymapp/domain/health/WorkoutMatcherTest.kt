package io.github.aneskuki.gymapp.domain.health

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutMatcherTest {
    private data class Span(override val startedAt: Instant, override val endedAt: Instant) : Timed

    private fun span(from: String, to: String) = Span(Instant.parse("2026-03-02T$from:00Z"), Instant.parse("2026-03-02T$to:00Z"))

    private val training = span("17:00", "18:00")

    @Test
    fun `a training tracked with the watch counts once`() {
        listOf(
            span("17:00", "18:00"),
            // Die Uhr startet später oder läuft nach dem Training vergessen weiter.
            span("17:20", "18:10"),
            span("16:55", "20:30"),
            // Ein kurzer Teil mittendrin, zum Beispiel das Laufband.
            span("17:05", "17:15"),
        ).forEach { assertEquals("$it", emptyList<Timed>(), listOf(it).apartFrom(listOf(training))) }
    }

    @Test
    fun `a walk before or after the training stays`() {
        val apart = listOf(span("16:30", "17:00"), span("16:20", "17:10"), span("18:00", "18:25"), span("17:50", "18:30"), span("08:00", "09:00"))

        assertEquals(apart, apart.apartFrom(listOf(training)))
    }

    @Test
    fun `without trainings everything stays`() = assertEquals(listOf(training), listOf(training).apartFrom(emptyList()))
}
