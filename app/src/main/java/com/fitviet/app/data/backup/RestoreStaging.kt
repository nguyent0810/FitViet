package com.fitviet.app.data.backup

import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * File choreography for restoring a backup, in plain `java.io` so it is unit-testable on the JVM.
 *
 * A restore never touches the live database while the app is running (Room, its open connections
 * and every repository's DAOs would keep reading/writing the file being replaced). Instead:
 *
 * 1. [stage] — [BackupManager.restoreFrom] puts the validated backup next to the database as
 *    `<db>.restore`, then the process is restarted.
 * 2. [applyPending] — `FitVietDatabase.getInstance`, before it opens anything in the new process,
 *    moves the current database aside as `<db>.pre-restore` and the staged file into its place.
 * 3. [commit] once Room has opened the restored file successfully, or [rollback] to put the
 *    previous database back if it could not — a bad backup must never brick the app.
 *
 * Every rename targets a path that does not exist, so the steps behave the same on any filesystem,
 * and each step can be repeated after a crash without losing the previous database.
 */
object RestoreStaging {
    private const val STAGED_SUFFIX = ".restore"
    private const val STAGING_TEMP_SUFFIX = ".restore.tmp"
    private const val PREVIOUS_SUFFIX = ".pre-restore"
    private const val WAL_SUFFIX = "-wal"

    /** SQLite's companion files, which belong to one specific main file and must never be left
     * next to a different one. */
    private val SIDECAR_SUFFIXES = listOf(WAL_SUFFIX, "-shm", "-journal")

    fun stagedFile(databaseFile: File): File = File(databaseFile.path + STAGED_SUFFIX)

    fun previousFile(databaseFile: File): File = File(databaseFile.path + PREVIOUS_SUFFIX)

    private fun stagingTempFile(databaseFile: File): File = File(databaseFile.path + STAGING_TEMP_SUFFIX)

    private fun walOf(mainFile: File): File = File(mainFile.path + WAL_SUFFIX)

    /** Deletes [mainFile] and its SQLite sidecars. Missing files are fine. */
    fun deleteDatabaseFiles(mainFile: File) {
        mainFile.delete()
        SIDECAR_SUFFIXES.forEach { File(mainFile.path + it).delete() }
    }

    /**
     * Copies the already-validated [source] to `<db>.restore`. Written under a temporary name and
     * renamed only once complete, so [applyPending] can never pick up a half-written file.
     */
    @Throws(IOException::class)
    fun stage(source: File, databaseFile: File) {
        val temp = stagingTempFile(databaseFile)
        val staged = stagedFile(databaseFile)
        databaseFile.parentFile?.mkdirs()
        try {
            source.inputStream().use { input ->
                FileOutputStream(temp).use { output ->
                    input.copyTo(output)
                    output.fd.sync()
                }
            }
            if (staged.exists() && !staged.delete()) throw IOException("Cannot replace ${staged.name}")
            if (!temp.renameTo(staged)) throw IOException("Cannot stage ${staged.name}")
        } finally {
            temp.delete()
        }
    }

    /**
     * Swaps a staged backup in for [databaseFile], keeping the previous database as a safety copy.
     *
     * @return true when the file now at [databaseFile] is a restored backup that has not been
     * verified yet — the caller must open it and then [commit] or [rollback]. False when there was
     * nothing to restore (or the swap could not be done); the database is then the user's own.
     */
    fun applyPending(databaseFile: File): Boolean {
        stagingTempFile(databaseFile).delete()
        val staged = stagedFile(databaseFile)
        val previous = previousFile(databaseFile)

        if (staged.exists() && !isSqliteFile(staged)) staged.delete()

        if (!staged.exists()) {
            // No new restore. A leftover safety copy means the last swap was never verified (the
            // process died first): verify again, or — if the restored file is gone — undo it.
            if (!previous.exists()) return false
            if (databaseFile.exists()) return true
            rollback(databaseFile)
            return false
        }

        if (previous.exists()) {
            // An earlier restore was applied but never verified; `previous` is still the last
            // known-good database, so it stays the safety copy and the unverified file goes.
            deleteDatabaseFiles(databaseFile)
        } else if (databaseFile.exists()) {
            if (!databaseFile.renameTo(previous)) {
                staged.delete()
                return false
            }
            // Commits not yet checkpointed into the main file live in its WAL: keep them together.
            val wal = walOf(databaseFile)
            val previousWal = walOf(previous)
            previousWal.delete()
            if (wal.exists()) wal.renameTo(previousWal)
        }
        // Whatever sidecars are left belong to the file that was just moved away or deleted.
        SIDECAR_SUFFIXES.forEach { File(databaseFile.path + it).delete() }

        if (!staged.renameTo(databaseFile)) {
            staged.delete()
            rollback(databaseFile)
            return false
        }
        return true
    }

    /** The restored database opened fine: the safety copy is no longer needed. */
    fun commit(databaseFile: File) {
        deleteDatabaseFiles(previousFile(databaseFile))
    }

    /**
     * The restored database is unusable: discard it and put the previous one back.
     *
     * @return true if a previous database was restored; false if there was none (the database is
     * then simply absent and will be created fresh).
     */
    fun rollback(databaseFile: File): Boolean {
        val previous = previousFile(databaseFile)
        deleteDatabaseFiles(databaseFile)
        if (!previous.exists()) return false
        if (!previous.renameTo(databaseFile)) return false
        val previousWal = walOf(previous)
        if (previousWal.exists()) previousWal.renameTo(walOf(databaseFile))
        deleteDatabaseFiles(previous)
        return true
    }

    private fun isSqliteFile(file: File): Boolean = try {
        BackupValidator.hasSqliteMagic(BackupValidator.readHeader(file))
    } catch (e: IOException) {
        false
    }
}
