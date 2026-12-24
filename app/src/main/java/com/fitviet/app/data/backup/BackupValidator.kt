package com.fitviet.app.data.backup

import java.io.File
import java.io.InputStream

/** Outcome of [BackupManager.exportTo] / [BackupManager.restoreFrom]. */
sealed interface BackupResult {
    data object Success : BackupResult

    /** Not a FitViet database at all, damaged, or from a schema too old to migrate. */
    data object InvalidFile : BackupResult

    /** A real backup, but written by a newer app version than this one can read. */
    data object NewerVersion : BackupResult

    /** The file could not be read or written (storage/provider problem) — retrying may work. */
    data object IoError : BackupResult
}

/**
 * The pure (no Android, no SQLite) half of backup validation, so the rules that decide whether a
 * user's whole database may be replaced are unit-testable on the JVM. [BackupManager] feeds it the
 * bytes and facts it reads from the picked file.
 */
object BackupValidator {
    /** Size of the fixed SQLite database header. */
    const val HEADER_SIZE = 100

    private const val MAGIC_SIZE = 16
    private const val USER_VERSION_OFFSET = 60

    /** Every SQLite 3 database file starts with exactly these 16 bytes. */
    private val SQLITE_MAGIC: ByteArray = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

    /** Tables that must exist for a file to be this app's database (see the entities' `tableName`). */
    val REQUIRED_TABLES: Set<String> = setOf("settings", "workout_sessions")

    fun hasSqliteMagic(header: ByteArray): Boolean {
        if (header.size < MAGIC_SIZE) return false
        for (index in 0 until MAGIC_SIZE) {
            if (header[index] != SQLITE_MAGIC[index]) return false
        }
        return true
    }

    /** `PRAGMA user_version` — Room's schema version — straight from the header (a 4-byte
     * big-endian integer at offset 60), or null when [header] is too short to contain it. */
    fun readUserVersion(header: ByteArray): Int? {
        if (header.size < USER_VERSION_OFFSET + 4) return null
        return ((header[USER_VERSION_OFFSET].toInt() and 0xFF) shl 24) or
            ((header[USER_VERSION_OFFSET + 1].toInt() and 0xFF) shl 16) or
            ((header[USER_VERSION_OFFSET + 2].toInt() and 0xFF) shl 8) or
            (header[USER_VERSION_OFFSET + 3].toInt() and 0xFF)
    }

    /**
     * First gate, on the file's leading bytes only — cheap enough to run before the picked document
     * is copied anywhere. An empty or truncated file fails here too.
     *
     * @param oldestSupportedVersion the oldest schema version a migration path exists from.
     * @param currentVersion this build's schema version.
     */
    fun checkHeader(header: ByteArray, oldestSupportedVersion: Int, currentVersion: Int): BackupResult {
        if (!hasSqliteMagic(header)) return BackupResult.InvalidFile
        val version = readUserVersion(header) ?: return BackupResult.InvalidFile
        return checkVersion(version, oldestSupportedVersion, currentVersion)
    }

    fun checkVersion(userVersion: Int, oldestSupportedVersion: Int, currentVersion: Int): BackupResult = when {
        userVersion > currentVersion -> BackupResult.NewerVersion
        userVersion < oldestSupportedVersion -> BackupResult.InvalidFile
        else -> BackupResult.Success
    }

    /**
     * Second gate, on facts read by actually opening the candidate as a database.
     *
     * @param tableNames every table in the candidate.
     * @param integrityOk whether SQLite's own `PRAGMA quick_check` passed.
     * @param backupIdentityHash Room's schema hash stored in the candidate, null if it has none
     * (then it was never a Room database).
     * @param currentIdentityHash the live database's schema hash, null if it could not be read
     * (the same-version comparison is skipped then).
     */
    fun checkContents(
        userVersion: Int,
        oldestSupportedVersion: Int,
        currentVersion: Int,
        tableNames: Set<String>,
        integrityOk: Boolean,
        backupIdentityHash: String?,
        currentIdentityHash: String?,
    ): BackupResult {
        val versionVerdict = checkVersion(userVersion, oldestSupportedVersion, currentVersion)
        if (versionVerdict != BackupResult.Success) return versionVerdict
        if (!integrityOk) return BackupResult.InvalidFile
        if (!tableNames.containsAll(REQUIRED_TABLES)) return BackupResult.InvalidFile
        if (backupIdentityHash.isNullOrEmpty()) return BackupResult.InvalidFile
        // Same version but a different schema hash means a different (incompatible) build of that
        // version: Room would refuse to open it. An older version legitimately has another hash —
        // the migration rewrites it.
        if (userVersion == currentVersion && currentIdentityHash != null && backupIdentityHash != currentIdentityHash) {
            return BackupResult.InvalidFile
        }
        return BackupResult.Success
    }

    /** Reads up to [HEADER_SIZE] leading bytes; shorter if the stream ends first. */
    fun readHeader(input: InputStream): ByteArray {
        val buffer = ByteArray(HEADER_SIZE)
        var total = 0
        while (total < buffer.size) {
            val read = input.read(buffer, total, buffer.size - total)
            if (read < 0) break
            total += read
        }
        return buffer.copyOf(total)
    }

    fun readHeader(file: File): ByteArray = file.inputStream().use { readHeader(it) }
}
