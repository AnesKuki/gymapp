package io.github.aneskuki.gymapp.domain.progress

/** Eine Bestleistung und was vorher galt. */
data class Record(val exerciseId: String, val metric: Metric, val value: Double, val before: Double)

/**
 * Ob in [new] mehr geschafft wurde als je zuvor. Höchstens einer je Übung: das Gewicht zählt vor dem geschätzten 1RM, und mit
 * dem eigenen Körper zählen die Wiederholungen. Beim ersten Mal gibt es nichts zu überbieten.
 */
fun recordOf(exerciseId: String, new: Session, earlier: List<Session>): Record? {
    val metrics = if ((earlier + new).all { it.topKg == 0.0 }) listOf(Metric.REPS) else listOf(Metric.WEIGHT, Metric.ONE_REP_MAX)
    return metrics.firstNotNullOfOrNull { metric ->
        val before = earlier.mapNotNull(metric.of).maxOrNull()
        val value = metric.of(new)
        if (before != null && value != null && value > before) Record(exerciseId, metric, value, before) else null
    }
}
