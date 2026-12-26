package com.fitviet.app.data.local

import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.util.Log
import java.io.File

/**
 * Whether this build of the app can open the database file already on the device.
 *
 * Room has no destructive downgrade fallback (see [FitVietDatabase]): a database written by a newer
 * app version is never wiped. Opening it with this older build would throw instead, so the app
 * checks first and shows an "update FitViet" screen without touching the file (see `MainActivity`).
 */
sealed interface DatabaseCompatibility {
    /** No database yet, or one this build can open (possibly after migrating it). */
    data object Compatible : DatabaseCompatibility

    /** The file was written by a newer app: [foundVersion] is above [supportedVersion]. */
    data class NewerThanApp(val foundVersion: Int, val supportedVersion: Int) : DatabaseCompatibility

    companion object {
        private const val TAG = "DatabaseCompatibility"

        /** Pure decision, unit-tested. A null or 0 version means no database or an empty file. */
        fun classify(onDiskVersion: Int?, supportedVersion: Int = FitVietDatabase.SCHEMA_VERSION): DatabaseCompatibility =
            if (onDiskVersion != null && onDiskVersion > supportedVersion) {
                NewerThanApp(foundVersion = onDiskVersion, supportedVersion = supportedVersion)
            } else {
                Compatible
            }

        /**
         * Reads the schema version (SQLite `user_version`) of [databaseFile] read-only, without
         * Room. Returns null when the file does not exist or cannot be read; the normal open path
         * then reports any real problem.
         */
        fun readVersion(databaseFile: File): Int? {
            if (!databaseFile.exists()) return null
            return try {
                SQLiteDatabase.openDatabase(databaseFile.path, null, SQLiteDatabase.OPEN_READONLY).use { it.version }
            } catch (e: SQLiteException) {
                Log.w(TAG, "Could not read the database version", e)
                null
            }
        }

        fun check(databaseFile: File): DatabaseCompatibility = classify(readVersion(databaseFile))
    }
}
