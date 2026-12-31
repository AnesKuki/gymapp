package io.github.aneskuki.gymapp.backup

import android.content.Context
import android.database.Cursor
import android.database.SQLException
import androidx.room.Room
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.aneskuki.gymapp.data.AppDatabase
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.time.DateTimeException
import java.time.Instant
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Ein gelesenes und geprüftes Backup. */
class Backup internal constructor(internal val tables: Map<String, Table>, val createdAt: Instant, val trainings: Int, val plans: Int, val gyms: Int)

/** Eine Tabelle, wie sie in der Datei steht. Jede Zeile hat so viele Werte, wie es [columns] gibt. */
internal class Table(val columns: List<String>, val rows: List<List<Any?>>)

enum class BackupProblem { NOT_A_BACKUP, DAMAGED, TOO_NEW }

class BackupException(val problem: BackupProblem, cause: Throwable? = null) : Exception(problem.name, cause)

/**
 * Packt die ganze Datenbank in eine Datei und zurück. Neue Tabellen sind ohne weiteres Zutun dabei. Was nicht in ein
 * Backup darf, gehört deshalb nicht in die Datenbank, zum Beispiel ein Schlüssel für KI-Dienste.
 *
 * Die Datei ist JSON mit Versionsnummer, mit gzip gepackt. Dessen Prüfsumme verrät jede Beschädigung.
 */
class BackupService(private val context: Context, private val database: AppDatabase) {
    suspend fun create(): ByteArray = withContext(Dispatchers.IO) {
        val content = database.withTransaction {
            val db = database.openHelper.writableDatabase
            val tables = JSONObject()
            db.columnsByTable().keys.forEach { tables.put(it, db.export(it)) }
            JSONObject().put("app", APP).put("database", db.version).put("createdAt", Instant.now().toEpochMilli()).put("tables", tables)
        }
        val packed = ByteArrayOutputStream()
        GZIPOutputStream(packed).use { it.write(content.toString().toByteArray()) }
        packed.toByteArray()
    }

    /** Prüft alles, ohne am Bestand etwas zu ändern. */
    @Throws(BackupException::class)
    suspend fun read(file: ByteArray): Backup = withContext(Dispatchers.IO) {
        if (file.size < 2 || file[0] != 0x1f.toByte() || file[1] != 0x8b.toByte()) throw BackupException(BackupProblem.NOT_A_BACKUP)
        try {
            val json = JSONObject(unpack(file))
            if (json.optString("app") != APP) throw BackupException(BackupProblem.NOT_A_BACKUP)
            val trial = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
            try {
                // shortcut: Ein älteres Backup passt, solange neue Versionen der Datenbank nur Tabellen und Spalten ergänzen. Ändert sich mehr, muss es hier erst umgebaut werden.
                if (json.getInt("database") > trial.openHelper.readableDatabase.version) throw BackupException(BackupProblem.TOO_NEW)
                val tables = json.getJSONObject("tables").let { all -> all.keys().asSequence().associateWith { all.getJSONObject(it).toTable() } }
                trial.replaceAll(tables)
                trial.describe(tables, Instant.ofEpochMilli(json.getLong("createdAt")))
            } finally {
                trial.close()
            }
        } catch (e: IOException) {
            throw BackupException(BackupProblem.DAMAGED, e)
        } catch (e: JSONException) {
            throw BackupException(BackupProblem.DAMAGED, e)
        } catch (e: SQLException) {
            throw BackupException(BackupProblem.DAMAGED, e)
        } catch (e: IllegalArgumentException) {
            // Zum Beispiel ein Ziel, das es nicht gibt.
            throw BackupException(BackupProblem.DAMAGED, e)
        } catch (e: DateTimeException) {
            throw BackupException(BackupProblem.DAMAGED, e)
        }
    }

    /** Ersetzt den ganzen Bestand, entweder vollständig oder gar nicht. */
    suspend fun restore(backup: Backup) = withContext(Dispatchers.IO) { database.replaceAll(backup.tables) }

    /** Liest alles einmal so, wie es die App später tut. */
    private suspend fun AppDatabase.describe(tables: Map<String, Table>, createdAt: Instant): Backup {
        requireNotNull(profileDao().load()) { "Ohne Profil" }
        ownExerciseDao().all().first()
        planDao().workouts().first()
        trainingDao().running().first()
        trainingDao().latest().first()
        foodDao().all()
        healthDao().values().first()
        healthDao().workouts().first()
        healthDao().syncs().first()
        reminderDao().all().first()
        return Backup(tables, createdAt, trainingDao().finished().first().size, planDao().plans().first().count { !it.plan.isDraft }, gymDao().all().first().size)
    }

    private suspend fun AppDatabase.replaceAll(tables: Map<String, Table>) = withTransaction {
        val db = openHelper.writableDatabase
        val known = db.columnsByTable()
        // Die Namen kommen aus der Datei und landen gleich im SQL. Erlaubt ist nur, was es hier gibt.
        require(tables.all { (name, table) -> known[name]?.containsAll(table.columns) == true && table.rows.all { it.size == table.columns.size } }) { "Unbekannte Tabelle oder Spalte" }
        // Welche Tabelle auf welche verweist, zählt erst am Ende.
        db.execSQL("PRAGMA defer_foreign_keys = ON")
        known.keys.forEach { db.execSQL("DELETE FROM `$it`") }
        tables.forEach { (name, table) ->
            val insert = "INSERT INTO `$name` (${table.columns.joinToString { "`$it`" }}) VALUES (${table.columns.joinToString { "?" }})"
            table.rows.forEach { db.execSQL(insert, it.toTypedArray()) }
        }
    }

    private fun SupportSQLiteDatabase.columnsByTable(): Map<String, Set<String>> {
        val names = query("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite\\_%' ESCAPE '\\' AND name NOT IN ('android_metadata', 'room_master_table')").use { it.map { getString(0) } }
        return names.associateWith { name -> query("SELECT name FROM pragma_table_info('$name')").use { it.map { getString(0) } }.toSet() }
    }

    private fun SupportSQLiteDatabase.export(table: String) = query("SELECT * FROM `$table`").use { rows ->
        val values = rows.map {
            JSONArray(
                List(columnCount) { place ->
                    when (getType(place)) {
                        Cursor.FIELD_TYPE_NULL -> null
                        Cursor.FIELD_TYPE_INTEGER -> getLong(place)
                        Cursor.FIELD_TYPE_FLOAT -> getDouble(place)
                        else -> getString(place)
                    }
                },
            )
        }
        JSONObject().put("columns", JSONArray(rows.columnNames.toList())).put("rows", JSONArray(values))
    }

    private fun JSONObject.toTable(): Table {
        val rows = getJSONArray("rows")
        return Table(getJSONArray("columns").toList().map { it.toString() }, List(rows.length()) { rows.getJSONArray(it).toList() })
    }

    private fun JSONArray.toList(): List<Any?> = List(length()) { place -> if (isNull(place)) null else get(place) }

    private fun <T> Cursor.map(read: Cursor.() -> T): List<T> = buildList { while (moveToNext()) add(read()) }

    private fun unpack(file: ByteArray): String {
        val content = ByteArrayOutputStream()
        GZIPInputStream(file.inputStream()).use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                content.write(buffer, 0, count)
                if (content.size() > MAX_BYTES) throw IOException("Zu groß")
            }
        }
        return content.toString("UTF-8")
    }

    companion object {
        private const val APP = "gym"

        /** Zehn Jahre Training und Essen passen mehrfach hinein. Eine absichtlich riesige Datei füllt so nicht den Speicher. */
        const val MAX_BYTES = 32 * 1024 * 1024
    }
}
