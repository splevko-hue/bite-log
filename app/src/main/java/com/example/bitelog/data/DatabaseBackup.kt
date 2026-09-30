package com.example.bitelog.data

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.example.bitelog.data.db.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class DatabaseBackup(
    private val context: Context,
    private val database: () -> AppDatabase
) {
    sealed class ImportCheck {
        data class Ready(internal val candidate: File) : ImportCheck()
        data class Invalid(val reason: String) : ImportCheck()
    }

    private val dbFile: File get() = context.getDatabasePath(AppDatabase.NAME)

    suspend fun export(target: Uri) = withContext(Dispatchers.IO) {
        checkpoint()
        context.contentResolver.openOutputStream(target, "wt")!!.use { out ->
            dbFile.inputStream().use { it.copyTo(out) }
        }
    }

    /** Copies [source] aside and checks it, without touching the live database. */
    suspend fun checkImport(source: Uri): ImportCheck = withContext(Dispatchers.IO) {
        val candidate = File(context.cacheDir, "import-candidate.db")
        context.contentResolver.openInputStream(source)!!.use { input ->
            candidate.outputStream().use { input.copyTo(it) }
        }
        validate(candidate)?.let {
            candidate.delete()
            ImportCheck.Invalid(it)
        } ?: ImportCheck.Ready(candidate)
    }

    /** Replaces the live database with a checked backup. The caller must restart the app afterwards. */
    suspend fun import(ready: ImportCheck.Ready) = withContext(Dispatchers.IO) {
        // Safety net: keep what was on the device before it gets overwritten.
        checkpoint()
        val safetyDir = File(context.filesDir, "backups").apply { mkdirs() }
        dbFile.copyTo(File(safetyDir, "before-import-${System.currentTimeMillis()}.db"), overwrite = true)

        database().close()
        listOf(dbFile, File(dbFile.path + "-wal"), File(dbFile.path + "-shm")).forEach { it.delete() }
        ready.candidate.copyTo(dbFile, overwrite = true)
        ready.candidate.delete()
    }

    fun restartApp() {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        Runtime.getRuntime().exit(0)
    }

    private fun checkpoint() {
        database().openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
    }

    private fun validate(file: File): String? {
        val header = ByteArray(16)
        val read = file.inputStream().use { it.read(header) }
        if (read < 16 || String(header, 0, 15, Charsets.US_ASCII) != "SQLite format 3") {
            return "That file isn't a BiteLog backup."
        }
        return try {
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val tables = db.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { c ->
                    buildSet { while (c.moveToNext()) add(c.getString(0)) }
                }
                when {
                    !tables.containsAll(REQUIRED_TABLES) -> "That file isn't a BiteLog backup."
                    db.version > AppDatabase.VERSION -> "This backup is from a newer version of BiteLog. Update the app first."
                    else -> null
                }
            }
        } catch (e: Exception) {
            "That file couldn't be read as a backup."
        }
    }

    private companion object {
        val REQUIRED_TABLES = setOf("products", "meal_logs", "food_items", "wellbeing_entries", "allergy_episodes")
    }
}
