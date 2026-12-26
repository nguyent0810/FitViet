package com.fitviet.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class DatabaseCompatibilityTest {
    @Test
    fun `no database file is compatible`() {
        assertEquals(DatabaseCompatibility.Compatible, DatabaseCompatibility.classify(null, supportedVersion = 26))
    }

    @Test
    fun `empty database with version 0 is compatible`() {
        assertEquals(DatabaseCompatibility.Compatible, DatabaseCompatibility.classify(0, supportedVersion = 26))
    }

    @Test
    fun `same version is compatible`() {
        assertEquals(DatabaseCompatibility.Compatible, DatabaseCompatibility.classify(26, supportedVersion = 26))
    }

    @Test
    fun `older version is compatible because it migrates`() {
        assertEquals(DatabaseCompatibility.Compatible, DatabaseCompatibility.classify(23, supportedVersion = 26))
    }

    @Test
    fun `newer version is reported with both versions`() {
        assertEquals(
            DatabaseCompatibility.NewerThanApp(foundVersion = 27, supportedVersion = 26),
            DatabaseCompatibility.classify(27, supportedVersion = 26),
        )
    }

    @Test
    fun `default supported version is the current schema`() {
        val newer = FitVietDatabase.SCHEMA_VERSION + 1
        assertEquals(
            DatabaseCompatibility.NewerThanApp(newer, FitVietDatabase.SCHEMA_VERSION),
            DatabaseCompatibility.classify(newer),
        )
    }
}
