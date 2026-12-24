package com.fitviet.app.data.backup

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * The restore swap is the one place a bug loses the user's whole history, so every step — and
 * every "the process died between two steps" state — is pinned down here on plain files.
 */
class RestoreStagingTest {
    @get:Rule
    val folder = TemporaryFolder()

    private lateinit var db: File
    private lateinit var wal: File
    private lateinit var shm: File

    @Before
    fun setUp() {
        db = File(folder.newFolder("databases"), "fitviet.db")
        wal = File(db.path + "-wal")
        shm = File(db.path + "-shm")
    }

    /** File content that passes the SQLite-magic check, tagged so tests can tell copies apart. */
    private fun sqliteBytes(tag: String): ByteArray =
        "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII) + tag.toByteArray()

    private fun File.tag(): String = String(readBytes().copyOfRange(16, length().toInt()))

    private fun backupSource(tag: String): File = folder.newFile("picked-$tag.db").apply { writeBytes(sqliteBytes(tag)) }

    private fun staged(): File = RestoreStaging.stagedFile(db)

    private fun previous(): File = RestoreStaging.previousFile(db)

    @Test
    fun nothingStagedLeavesDatabaseUntouched() {
        db.writeBytes(sqliteBytes("live"))
        wal.writeText("live-wal")

        assertFalse(RestoreStaging.applyPending(db))

        assertEquals("live", db.tag())
        assertEquals("live-wal", wal.readText())
        assertFalse(previous().exists())
    }

    @Test
    fun stageCopiesSourceAndLeavesNoTempFile() {
        db.writeBytes(sqliteBytes("live"))
        val source = backupSource("backup")

        RestoreStaging.stage(source, db)

        assertEquals("backup", staged().tag())
        assertTrue("the picked file itself is not consumed", source.exists())
        assertEquals("staging alone must not touch the live database", "live", db.tag())
        assertEquals(listOf("fitviet.db", "fitviet.db.restore"), db.parentFile!!.list()!!.sorted())
    }

    @Test
    fun stagingTwiceKeepsTheLatestBackup() {
        RestoreStaging.stage(backupSource("first"), db)
        RestoreStaging.stage(backupSource("second"), db)

        assertEquals("second", staged().tag())
    }

    @Test
    fun applyPendingSwapsBackupInAndKeepsPreviousDatabaseWithItsWal() {
        db.writeBytes(sqliteBytes("live"))
        wal.writeText("live-wal")
        shm.writeText("live-shm")
        RestoreStaging.stage(backupSource("backup"), db)

        assertTrue(RestoreStaging.applyPending(db))

        assertEquals("backup", db.tag())
        assertFalse("staged file is consumed", staged().exists())
        assertFalse("a WAL of the old database must never sit next to the restored one", wal.exists())
        assertFalse(shm.exists())
        assertEquals("live", previous().tag())
        assertEquals("live-wal", File(previous().path + "-wal").readText())
    }

    @Test
    fun commitRemovesTheSafetyCopy() {
        db.writeBytes(sqliteBytes("live"))
        wal.writeText("live-wal")
        RestoreStaging.stage(backupSource("backup"), db)
        RestoreStaging.applyPending(db)

        RestoreStaging.commit(db)

        assertEquals("backup", db.tag())
        assertEquals(listOf("fitviet.db"), db.parentFile!!.list()!!.sorted())
        assertFalse("nothing left to verify on the next start", RestoreStaging.applyPending(db))
    }

    @Test
    fun rollbackPutsPreviousDatabaseAndWalBack() {
        db.writeBytes(sqliteBytes("live"))
        wal.writeText("live-wal")
        RestoreStaging.stage(backupSource("backup"), db)
        RestoreStaging.applyPending(db)
        // Room opening the restored file would have created fresh sidecars for it.
        wal.writeText("restored-wal")
        shm.writeText("restored-shm")

        assertTrue(RestoreStaging.rollback(db))

        assertEquals("live", db.tag())
        assertEquals("live-wal", wal.readText())
        assertFalse(shm.exists())
        assertEquals(listOf("fitviet.db", "fitviet.db-wal"), db.parentFile!!.list()!!.sorted())
        assertFalse(RestoreStaging.applyPending(db))
    }

    @Test
    fun rollbackWithoutPreviousDatabaseRemovesTheUnusableOne() {
        RestoreStaging.stage(backupSource("backup"), db)
        assertTrue(RestoreStaging.applyPending(db))

        assertFalse(RestoreStaging.rollback(db))

        assertFalse(db.exists())
    }

    @Test
    fun stagedFileThatIsNotSqliteIsDiscardedAndDatabaseKept() {
        db.writeBytes(sqliteBytes("live"))
        staged().writeText("definitely not a database")

        assertFalse(RestoreStaging.applyPending(db))

        assertEquals("live", db.tag())
        assertFalse(staged().exists())
        assertFalse(previous().exists())
    }

    @Test
    fun halfWrittenStagingTempIsIgnoredAndCleanedUp() {
        db.writeBytes(sqliteBytes("live"))
        val temp = File(db.path + ".restore.tmp").apply { writeBytes(sqliteBytes("partial")) }

        assertFalse(RestoreStaging.applyPending(db))

        assertEquals("live", db.tag())
        assertFalse(temp.exists())
    }

    @Test
    fun unverifiedSwapFromACrashedStartIsReportedAgain() {
        db.writeBytes(sqliteBytes("live"))
        RestoreStaging.stage(backupSource("backup"), db)
        assertTrue(RestoreStaging.applyPending(db))

        // Process died before commit/rollback; the next start must verify the restored file again.
        assertTrue(RestoreStaging.applyPending(db))

        assertEquals("backup", db.tag())
        assertEquals("live", previous().tag())
    }

    @Test
    fun crashBetweenTheTwoRenamesStillCompletesTheRestore() {
        // State after "live -> pre-restore" but before "restore -> live".
        previous().writeBytes(sqliteBytes("live"))
        staged().writeBytes(sqliteBytes("backup"))

        assertTrue(RestoreStaging.applyPending(db))

        assertEquals("backup", db.tag())
        assertEquals("the last known-good database is still the safety copy", "live", previous().tag())
    }

    @Test
    fun newRestoreOverAnUnverifiedOneKeepsTheLastKnownGoodDatabase() {
        db.writeBytes(sqliteBytes("live"))
        RestoreStaging.stage(backupSource("first"), db)
        RestoreStaging.applyPending(db)
        // "first" was never verified; the user (somehow) staged another backup.
        RestoreStaging.stage(backupSource("second"), db)

        assertTrue(RestoreStaging.applyPending(db))

        assertEquals("second", db.tag())
        assertEquals("live", previous().tag())
        assertTrue(RestoreStaging.rollback(db))
        assertEquals("live", db.tag())
    }

    @Test
    fun safetyCopyWithoutADatabaseIsRolledBack() {
        // The restored file vanished (e.g. SQLite's corruption handler deleted it) before commit.
        previous().writeBytes(sqliteBytes("live"))

        assertFalse(RestoreStaging.applyPending(db))

        assertEquals("live", db.tag())
        assertFalse(previous().exists())
    }

    @Test
    fun deleteDatabaseFilesRemovesMainFileAndSidecars() {
        db.writeBytes(sqliteBytes("live"))
        wal.writeText("w")
        shm.writeText("s")
        File(db.path + "-journal").writeText("j")

        RestoreStaging.deleteDatabaseFiles(db)

        assertEquals(emptyList<String>(), db.parentFile!!.list()!!.sorted())
    }
}
