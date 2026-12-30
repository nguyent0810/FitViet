package com.fitviet.app.data.backup

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.net.Uri
import android.util.Log
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fitviet.app.data.local.FitVietDatabase
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Whole-database backup and restore through the Storage Access Framework — the user picks where
 * the file goes / comes from, so no storage permission is involved. The backup is the Room SQLite
 * file itself (one self-contained `.db`), which keeps it exactly as complete as the app's data
 * model without a second serialization format to keep in sync with every schema change.
 *
 * Restore is two-phase: [restoreFrom] only validates the picked file and stages it; the swap
 * happens in `FitVietDatabase.getInstance` after the process restart that [restoreFrom] itself
 * triggers (see [RestoreStaging] for why the live file is never replaced in place).
 */
class BackupManager(
    private val context: Context,
    private val database: FitVietDatabase,
    /** Must outlive every screen: it runs the restart that applies a restore. */
    private val applicationScope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    /** Writes a consistent copy of the database to the document at [uri]. */
    suspend fun exportTo(uri: Uri): BackupResult = withContext(ioDispatcher) {
        try {
            SafDocument(context, uri).replaceWith(File(context.cacheDir, EXPORT_FILE_NAME)) { copyDatabaseTo(it) }
            BackupResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Backup export failed", e)
            BackupResult.IoError
        }
    }

    private suspend fun copyDatabaseTo(target: File) {
        val db = database.openHelper.writableDatabase
        // In WAL mode recent commits live in `<db>-wal`, not the main file: fold them in first
        // so the single file being copied is complete.
        if (!checkpoint(db)) throw IOException("Database stayed busy, checkpoint incomplete")
        // Holding the write lock (without writing anything) for the duration of the copy keeps
        // every other writer — and therefore any automatic checkpoint — from changing the main
        // file while it is being read. Readers are unaffected.
        db.beginTransactionNonExclusive()
        try {
            context.getDatabasePath(FitVietDatabase.DATABASE_NAME).copyTo(target, overwrite = true)
        } finally {
            db.endTransaction()
        }
    }

    /**
     * Validates the document at [uri] and, only if it is a restorable FitViet database, stages it
     * to replace the current one on the next process start. On [BackupResult.Success] the app
     * restarts by itself after [RESTART_DELAY_MS], even if the user has left the calling screen:
     * anything logged while a staged backup waits would be lost when it is applied.
     * Any other result leaves everything exactly as it was.
     */
    suspend fun restoreFrom(uri: Uri): BackupResult = withContext(ioDispatcher) {
        val candidate = File(context.cacheDir, CANDIDATE_FILE_NAME)
        try {
            RestoreStaging.deleteDatabaseFiles(candidate)
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Provider returned no input stream")
            input.use { source ->
                // Judge the first bytes before copying: the picker allows any file type, and there
                // is no point pulling a multi-gigabyte video into the cache to then reject it.
                val header = BackupValidator.readHeader(source)
                val headerVerdict = BackupValidator.checkHeader(
                    header = header,
                    oldestSupportedVersion = FitVietDatabase.OLDEST_MIGRATABLE_VERSION,
                    currentVersion = FitVietDatabase.SCHEMA_VERSION,
                )
                if (headerVerdict != BackupResult.Success) return@withContext headerVerdict
                candidate.outputStream().use { target ->
                    target.write(header)
                    source.copyTo(target)
                }
            }
            val verdict = inspect(candidate)
            if (verdict != BackupResult.Success) return@withContext verdict
            RestoreStaging.stage(candidate, context.getDatabasePath(FitVietDatabase.DATABASE_NAME))
            applicationScope.launch {
                delay(RESTART_DELAY_MS)
                restartApp()
            }
            BackupResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Backup restore failed", e)
            BackupResult.IoError
        } finally {
            RestoreStaging.deleteDatabaseFiles(candidate)
        }
    }

    /** Opens [candidate] read-only (its bytes are staged afterwards, so it must not be modified)
     * and checks it really is this app's database — see [BackupValidator.checkContents]. */
    private fun inspect(candidate: File): BackupResult {
        val db = try {
            SQLiteDatabase.openDatabase(candidate.path, null, SQLiteDatabase.OPEN_READONLY)
        } catch (e: SQLiteException) {
            return BackupResult.InvalidFile
        }
        return try {
            val tableNames = HashSet<String>()
            db.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { cursor ->
                while (cursor.moveToNext()) tableNames.add(cursor.getString(0))
            }
            val identityHash = if (ROOM_MASTER_TABLE in tableNames) {
                db.rawQuery(IDENTITY_HASH_QUERY, null).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            } else {
                null
            }
            val integrityOk = db.rawQuery("PRAGMA quick_check", null).use { cursor ->
                cursor.moveToFirst() && "ok".equals(cursor.getString(0), ignoreCase = true)
            }
            BackupValidator.checkContents(
                userVersion = db.version,
                oldestSupportedVersion = FitVietDatabase.OLDEST_MIGRATABLE_VERSION,
                currentVersion = FitVietDatabase.SCHEMA_VERSION,
                tableNames = tableNames,
                integrityOk = integrityOk,
                backupIdentityHash = identityHash,
                currentIdentityHash = currentIdentityHash(),
            )
        } catch (e: SQLiteException) {
            BackupResult.InvalidFile
        } finally {
            db.close()
        }
    }

    private fun currentIdentityHash(): String? = try {
        database.openHelper.readableDatabase.query(IDENTITY_HASH_QUERY).use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    } catch (e: SQLiteException) {
        null
    }

    /** `PRAGMA wal_checkpoint(FULL)` reports "busy" in its first column instead of failing when a
     * reader pins older frames; retry briefly. A no-op (never busy) outside WAL mode. */
    private suspend fun checkpoint(db: SupportSQLiteDatabase): Boolean {
        repeat(CHECKPOINT_ATTEMPTS) {
            val busy = db.query("PRAGMA wal_checkpoint(FULL)").use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
            if (busy == 0) return true
            delay(CHECKPOINT_RETRY_DELAY_MS)
        }
        return false
    }

    /**
     * Relaunches the app in a fresh process: the staged backup is only swapped in when the database
     * is opened in a new process, and every repository in `AppContainer` holds DAOs of the old one.
     * If the app is in the background the system may refuse the relaunch; the process still ends, so
     * the backup is applied the next time the app is opened.
     */
    private fun restartApp() {
        try {
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            }
        } finally {
            Runtime.getRuntime().exit(0)
        }
    }

    companion object {
        private const val TAG = "BackupManager"
        private const val CANDIDATE_FILE_NAME = "restore-candidate.db"
        private const val EXPORT_FILE_NAME = "backup-export.db"

        /** Lets the "restored, restarting" message be seen before the process goes away. */
        private const val RESTART_DELAY_MS = 900L
        private const val CHECKPOINT_ATTEMPTS = 5
        private const val CHECKPOINT_RETRY_DELAY_MS = 150L
        private const val ROOM_MASTER_TABLE = "room_master_table"

        // Room's own bookkeeping row (RoomMasterTable: fixed id 42).
        private const val IDENTITY_HASH_QUERY = "SELECT identity_hash FROM room_master_table WHERE id = 42 LIMIT 1"

        /** MIME type to create the backup document with — a raw SQLite file. */
        const val BACKUP_MIME_TYPE = "application/octet-stream"

        /** e.g. `fitviet-backup-20261224.db`. */
        fun suggestedFileName(today: LocalDate = LocalDate.now()): String =
            "fitviet-backup-${today.format(DateTimeFormatter.BASIC_ISO_DATE)}.db"
    }
}
