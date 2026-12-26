package com.fitviet.app.data.export

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import com.fitviet.app.data.local.FitVietDatabase
import java.io.BufferedOutputStream
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface CsvExportResult {
    data class Success(val summary: ExportSummary) : CsvExportResult

    data object IoError : CsvExportResult
}

/**
 * W1-D — Settings › Dữ liệu › Xuất CSV. Writes the zip from [CsvExporter] to a document the user
 * created with the system picker (ACTION_CREATE_DOCUMENT, so no storage permission), plus the
 * backup-reminder bookkeeping the section shows.
 */
class DataExportManager(
    private val context: Context,
    database: FitVietDatabase,
    val preferences: DataPreferences,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val source = ExportDataSource(database)
    private val status = BackupStatusSource(database)

    /** An empty history still exports: three files with headers only, which is what the user asked for. */
    suspend fun exportCsv(uri: Uri, labels: ExportLabels): CsvExportResult = withContext(ioDispatcher) {
        try {
            val snapshot = source.read(labels.mealSlotLabels)
            val output = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Provider returned no output stream")
            BufferedOutputStream(output).use { CsvExporter(labels).writeZip(snapshot, it) }
            CsvExportResult.Success(
                ExportSummary(
                    sets = snapshot.sets.size,
                    sessions = snapshot.sets.distinctBy { it.sessionStartedAt to it.sessionLabel }.size,
                    measurements = snapshot.measurements.size,
                    meals = snapshot.meals.size,
                ),
            )
        } catch (e: CancellationException) {
            discardDocument(uri)
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "CSV export failed", e)
            discardDocument(uri)
            CsvExportResult.IoError
        }
    }

    /** Null when no reminder is due (see [BackupReminderPolicy]). */
    suspend fun backupReminder(): BackupReminder? = withContext(ioDispatcher) {
        try {
            val last = preferences.lastBackupAt
            val (count, oldest) = status.sessionsSince(last ?: 0L)
            BackupReminderPolicy.evaluate(clock(), last, preferences.reminderSnoozedUntil, count, oldest)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not evaluate the backup reminder", e)
            null
        }
    }

    fun recordBackup() = preferences.recordBackup(clock())

    fun snoozeReminder() = preferences.snoozeReminder(clock())

    private fun discardDocument(uri: Uri) {
        try {
            DocumentsContract.deleteDocument(context.contentResolver, uri)
        } catch (e: Exception) {
            Log.w(TAG, "Could not remove the incomplete export", e)
        }
    }

    private companion object {
        const val TAG = "DataExportManager"
    }
}
