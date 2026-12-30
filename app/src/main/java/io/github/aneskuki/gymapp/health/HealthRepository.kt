package io.github.aneskuki.gymapp.health

import androidx.health.connect.client.HealthConnectClient
import io.github.aneskuki.gymapp.data.HealthDao
import io.github.aneskuki.gymapp.data.HealthValue
import io.github.aneskuki.gymapp.domain.health.HealthKind
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

/** Wie es um den Abgleich mit Samsung Health steht. */
data class SyncState(
    /** `null`, solange die App das noch nicht weiß. */
    val isAvailable: Boolean? = null,
    val access: HealthAccess = HealthAccess(emptySet(), hasHistory = false, isComplete = false),
    val isRunning: Boolean = false,
    /** Woran das letzte Lesen gescheitert ist. */
    val failure: String? = null,
)

/** Alle Werte aus Samsung Health und die von Hand. [healthConnect] liefert `null`, wenn Health Connect auf dem Handy fehlt. */
class HealthRepository(
    private val dao: HealthDao,
    private val healthConnect: () -> HealthConnectClient?,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
    private val now: () -> Instant = Instant::now,
) {
    /** Je Tag nur der Wert, der gilt. Der neueste Tag steht am Ende. */
    val values = dao.values().distinctUntilChanged().map { all ->
        all.groupBy { it.kind }.mapValues { (_, values) -> values.associateBy { it.day }.values.toList() }
    }

    val workouts = dao.workouts().distinctUntilChanged()

    val syncs = dao.syncs().map { all -> all.associateBy { it.kind } }

    private val syncState = MutableStateFlow(SyncState())
    val state = syncState.asStateFlow()
    private val running = Mutex()

    /** Leer ohne Health Connect. */
    fun permissions(): Set<String> = healthConnect()?.let { HealthConnectReader(it).permissions() }.orEmpty()

    /** Holt, was seit dem letzten Mal dazukam. Mit [everything] liest es noch einmal alles. Läuft schon ein Abgleich, reicht der. */
    suspend fun sync(everything: Boolean = false) {
        if (!running.tryLock()) return
        try {
            val client = healthConnect()
            if (client == null) {
                syncState.value = SyncState(isAvailable = false)
                return
            }
            syncState.update { it.copy(isRunning = true) }
            val state = try {
                withContext(Dispatchers.IO) { read(HealthConnectReader(client, zone(), now), everything) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                syncState.value.copy(isAvailable = true, failure = e.javaClass.simpleName)
            }
            syncState.value = state
        } finally {
            syncState.update { it.copy(isRunning = false) }
            running.unlock()
        }
    }

    private suspend fun read(reader: HealthConnectReader, everything: Boolean): SyncState {
        val access = reader.access()
        val before = dao.syncs().first().associateBy { it.kind }
        var failure: String? = null
        val readings = access.kinds.mapNotNull { kind ->
            // Ein paar Tage zurück, weil die Uhr oft erst später überträgt. Ist das Verlaufsrecht neu, fehlt noch alles davor.
            val last = before[kind]?.takeUnless { everything || (access.hasHistory && !it.hadHistory) }
            val since = last?.at?.atZone(zone())?.toLocalDate()?.minusDays(OVERLAP_DAYS)
            try {
                reader.read(kind, since, access)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Klappt ein Wert nicht, kommen die anderen trotzdem an.
                failure = e.javaClass.simpleName
                null
            }
        }
        dao.replace(readings)
        return SyncState(isAvailable = true, access = access, failure = failure)
    }

    /** Ein Gewicht von Hand. Es gilt, bis Samsung Health für diesen Tag ein neueres hat. */
    suspend fun saveWeight(day: LocalDate, kilograms: Double) = dao.saveValues(listOf(HealthValue(HealthKind.WEIGHT, day, kilograms, now(), isManual = true)))

    suspend fun deleteWeight(day: LocalDate) = dao.deleteManual(HealthKind.WEIGHT, day)

    private companion object {
        const val OVERLAP_DAYS = 7L
    }
}
