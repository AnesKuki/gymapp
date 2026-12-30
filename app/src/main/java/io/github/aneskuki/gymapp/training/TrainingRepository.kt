package io.github.aneskuki.gymapp.training

import io.github.aneskuki.gymapp.data.DoneSetRow
import io.github.aneskuki.gymapp.data.HistoryRow
import io.github.aneskuki.gymapp.data.TrainedExerciseRow
import io.github.aneskuki.gymapp.data.TrainedExerciseWithSets
import io.github.aneskuki.gymapp.data.TrainingDao
import io.github.aneskuki.gymapp.data.TrainingRow
import io.github.aneskuki.gymapp.data.TrainingWithExercises
import io.github.aneskuki.gymapp.domain.progress.Session
import io.github.aneskuki.gymapp.domain.training.DoneSet
import io.github.aneskuki.gymapp.domain.training.TrainedExercise
import io.github.aneskuki.gymapp.domain.training.Training
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Das laufende Training und die fertigen. Jede Änderung liegt sofort in der Datenbank, deshalb übersteht ein Training auch das Ende der App. */
class TrainingRepository(private val dao: TrainingDao) {
    /** `null`, wenn gerade keins läuft. */
    val running = dao.running().map { it?.toTraining() }

    /** Das zuletzt beendete. */
    val latest = dao.latest().map { it?.toTraining() }

    private val writing = Mutex()

    fun training(id: String) = dao.training(id).map { it?.toTraining() }

    /** Der ganze Verlauf einer Übung in allen Studios, das neueste Training am Ende. */
    fun history(exerciseId: String): Flow<List<Session>> = dao.history(exerciseId).map { it.toSessions() }

    /** Der Verlauf aller Übungen, die es schon einmal gab. */
    val histories = dao.histories().map { rows -> rows.groupBy { it.exerciseId }.mapValues { (_, sets) -> sets.toSessions() } }

    val finished = dao.finished()

    val trained = dao.trained()

    /** Läuft schon eins, geht das weiter und [new] fällt weg. */
    suspend fun start(new: Training) = writing.withLock { if (dao.running().first() == null) dao.save(new.toRows()) }

    suspend fun change(id: String, change: (Training) -> Training) = writing.withLock {
        dao.training(id).first()?.let { dao.save(change(it.toTraining()).toRows()) }
    }

    suspend fun end(id: String, now: Instant) = change(id) { it.ended(now) }

    /** Setzt ein beendetes Training fort, außer es läuft schon ein anderes. */
    suspend fun resume(id: String) {
        if (running.first() == null) change(id) { it.copy(endedAt = null) }
    }

    suspend fun delete(id: String) = writing.withLock { dao.delete(id) }
}

private fun TrainingWithExercises.toTraining() = Training(
    training.id, training.name, training.workoutId, training.gymId, training.startedAt, training.endedAt,
    exercises.sortedBy { it.exercise.position }.map { it.toExercise() }, training.note, training.restEndsAt,
)

private fun TrainedExerciseWithSets.toExercise() = TrainedExercise(
    exercise.id, exercise.exerciseId, exercise.goal, exercise.plannedId, sets.sortedBy { it.position }.map { it.toSet() }, exercise.isSkipped,
)

private fun List<HistoryRow>.toSessions() = groupBy { it.trainingId }.values.map { it.toSession() }

/** Stand die Übung zweimal im Training, zählen die geplanten Sätze zusammen. */
private fun List<HistoryRow>.toSession() = first().let { first ->
    Session(first.trainingId, first.gymId, first.startedAt, first.goal.copy(sets = distinctBy { it.set.trainedId }.sumOf { it.goal.sets }), map { it.set.toSet() })
}

private fun DoneSetRow.toSet() = DoneSet(weightKg, reps, doneAt)

private fun Training.toRows() = TrainingWithExercises(
    TrainingRow(id, name, workoutId, gymId, startedAt, endedAt, note, restEndsAt),
    exercises.mapIndexed { place, it ->
        TrainedExerciseWithSets(
            TrainedExerciseRow(it.id, id, place, it.exerciseId, it.plannedId, it.goal, it.isSkipped),
            it.sets.mapIndexed { number, set -> DoneSetRow(it.id, number, set.weightKg, set.reps, set.doneAt) },
        )
    },
)
