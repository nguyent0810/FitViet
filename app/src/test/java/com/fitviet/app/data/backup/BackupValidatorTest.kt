package com.fitviet.app.data.backup

import java.io.ByteArrayInputStream
import java.time.LocalDate
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupValidatorTest {
    private val oldest = 23
    private val current = 24
    private val requiredTables = setOf("settings", "workout_sessions", "room_master_table", "meals")

    /** A minimal but well-formed 100-byte SQLite header carrying [userVersion]. */
    private fun sqliteHeader(userVersion: Int): ByteArray {
        val header = ByteArray(BackupValidator.HEADER_SIZE)
        "SQLite format 3".toByteArray(Charsets.US_ASCII).copyInto(header)
        // header[15] stays 0 — the magic's terminating NUL.
        header[60] = (userVersion ushr 24).toByte()
        header[61] = (userVersion ushr 16).toByte()
        header[62] = (userVersion ushr 8).toByte()
        header[63] = userVersion.toByte()
        return header
    }

    private fun checkContents(
        userVersion: Int = current,
        tableNames: Set<String> = requiredTables,
        integrityOk: Boolean = true,
        backupIdentityHash: String? = "hash-a",
        currentIdentityHash: String? = "hash-a",
    ): BackupResult = BackupValidator.checkContents(
        userVersion = userVersion,
        oldestSupportedVersion = oldest,
        currentVersion = current,
        tableNames = tableNames,
        integrityOk = integrityOk,
        backupIdentityHash = backupIdentityHash,
        currentIdentityHash = currentIdentityHash,
    )

    @Test
    fun magicIsRecognisedOnlyWhenAllSixteenBytesMatch() {
        assertTrue(BackupValidator.hasSqliteMagic(sqliteHeader(current)))
        assertFalse(BackupValidator.hasSqliteMagic(ByteArray(0)))
        assertFalse(BackupValidator.hasSqliteMagic("SQLite format 3".toByteArray(Charsets.US_ASCII)))
        assertFalse(BackupValidator.hasSqliteMagic("SQLite format 4\u0000 and more".toByteArray(Charsets.US_ASCII)))
        // The 16th byte must be NUL, not just any byte after the text.
        assertFalse(BackupValidator.hasSqliteMagic("SQLite format 3 trailing".toByteArray(Charsets.US_ASCII)))
        assertFalse(BackupValidator.hasSqliteMagic("{\"version\":1,\"title\":\"a JSON program export\"}".toByteArray()))
    }

    @Test
    fun userVersionIsReadBigEndianFromOffsetSixty() {
        assertEquals(24, BackupValidator.readUserVersion(sqliteHeader(24)))
        assertEquals(0, BackupValidator.readUserVersion(sqliteHeader(0)))
        assertEquals(0x01020304, BackupValidator.readUserVersion(sqliteHeader(0x01020304)))
        // Bytes >= 0x80 must not be sign-extended into the higher bytes.
        assertEquals(200, BackupValidator.readUserVersion(sqliteHeader(200)))
        assertEquals(0x0000FFFF, BackupValidator.readUserVersion(sqliteHeader(0x0000FFFF)))
    }

    @Test
    fun userVersionIsNullWhenHeaderIsTruncated() {
        assertNull(BackupValidator.readUserVersion(sqliteHeader(24).copyOf(63)))
        assertNull(BackupValidator.readUserVersion(ByteArray(0)))
    }

    @Test
    fun headerOfCurrentAndOldestSupportedVersionIsAccepted() {
        assertEquals(BackupResult.Success, BackupValidator.checkHeader(sqliteHeader(current), oldest, current))
        assertEquals(BackupResult.Success, BackupValidator.checkHeader(sqliteHeader(oldest), oldest, current))
    }

    @Test
    fun headerFromNewerSchemaIsReportedAsNewerVersion() {
        assertEquals(BackupResult.NewerVersion, BackupValidator.checkHeader(sqliteHeader(current + 1), oldest, current))
    }

    @Test
    fun headerFromSchemaWithoutMigrationPathIsInvalid() {
        assertEquals(BackupResult.InvalidFile, BackupValidator.checkHeader(sqliteHeader(oldest - 1), oldest, current))
        // A brand-new, never-versioned SQLite file.
        assertEquals(BackupResult.InvalidFile, BackupValidator.checkHeader(sqliteHeader(0), oldest, current))
    }

    @Test
    fun emptyTruncatedOrForeignFilesAreInvalid() {
        assertEquals(BackupResult.InvalidFile, BackupValidator.checkHeader(ByteArray(0), oldest, current))
        // Right magic, but cut off before the version field.
        assertEquals(BackupResult.InvalidFile, BackupValidator.checkHeader(sqliteHeader(current).copyOf(40), oldest, current))
        val notSqlite = ByteArray(BackupValidator.HEADER_SIZE) { 0x7F }
        assertEquals(BackupResult.InvalidFile, BackupValidator.checkHeader(notSqlite, oldest, current))
    }

    @Test
    fun contentsOfMatchingDatabaseAreAccepted() {
        assertEquals(BackupResult.Success, checkContents())
    }

    @Test
    fun contentsMissingARequiredTableAreInvalid() {
        assertEquals(BackupResult.InvalidFile, checkContents(tableNames = setOf("settings", "room_master_table")))
        assertEquals(BackupResult.InvalidFile, checkContents(tableNames = setOf("workout_sessions", "room_master_table")))
        assertEquals(BackupResult.InvalidFile, checkContents(tableNames = emptySet()))
    }

    @Test
    fun contentsFailingIntegrityCheckAreInvalid() {
        assertEquals(BackupResult.InvalidFile, checkContents(integrityOk = false))
    }

    @Test
    fun contentsWithoutRoomIdentityAreInvalid() {
        assertEquals(BackupResult.InvalidFile, checkContents(backupIdentityHash = null))
        assertEquals(BackupResult.InvalidFile, checkContents(backupIdentityHash = ""))
    }

    @Test
    fun sameVersionWithDifferentSchemaHashIsInvalid() {
        assertEquals(BackupResult.InvalidFile, checkContents(backupIdentityHash = "hash-b", currentIdentityHash = "hash-a"))
    }

    @Test
    fun olderMigratableVersionMayHaveADifferentSchemaHash() {
        assertEquals(
            BackupResult.Success,
            checkContents(userVersion = oldest, backupIdentityHash = "hash-of-v23", currentIdentityHash = "hash-a"),
        )
    }

    @Test
    fun hashComparisonIsSkippedWhenLiveHashIsUnknown() {
        assertEquals(BackupResult.Success, checkContents(backupIdentityHash = "hash-b", currentIdentityHash = null))
    }

    @Test
    fun contentsVersionRulesMatchHeaderRules() {
        assertEquals(BackupResult.NewerVersion, checkContents(userVersion = current + 1))
        assertEquals(BackupResult.InvalidFile, checkContents(userVersion = oldest - 1))
        // "Newer" wins over every other defect: the user's fix is to update, not to distrust the file.
        assertEquals(BackupResult.NewerVersion, checkContents(userVersion = current + 1, tableNames = emptySet()))
    }

    @Test
    fun readHeaderReturnsAtMostHeaderSizeBytes() {
        val long = ByteArray(500) { it.toByte() }
        assertArrayEquals(long.copyOf(BackupValidator.HEADER_SIZE), BackupValidator.readHeader(ByteArrayInputStream(long)))
        val short = byteArrayOf(1, 2, 3)
        assertArrayEquals(short, BackupValidator.readHeader(ByteArrayInputStream(short)))
        assertEquals(0, BackupValidator.readHeader(ByteArrayInputStream(ByteArray(0))).size)
    }

    @Test
    fun suggestedFileNameCarriesTheDate() {
        assertEquals("fitviet-backup-20261224.db", BackupManager.suggestedFileName(LocalDate.of(2026, 12, 24)))
        assertEquals("fitviet-backup-20270105.db", BackupManager.suggestedFileName(LocalDate.of(2027, 1, 5)))
    }
}
