package com.fitviet.app.data.local.seed

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** P1-13 — start-up seeding runs only when the bundled content or the database changed. */
class SeedGateTest {

    private val stamp = SeedGate.stamp(datasetVersion = 1, appUpdateTime = 1_000L)

    @Test
    fun `first start seeds`() {
        assertTrue(SeedGate.shouldSeed(storedStamp = null, currentStamp = stamp, catalogPresent = false))
        assertTrue(SeedGate.shouldSeed(storedStamp = null, currentStamp = stamp, catalogPresent = true))
    }

    @Test
    fun `unchanged content and a present catalog skip seeding`() {
        assertFalse(SeedGate.shouldSeed(storedStamp = stamp, currentStamp = stamp, catalogPresent = true))
    }

    @Test
    fun `a new food dataset version seeds again`() {
        val newer = SeedGate.stamp(datasetVersion = 2, appUpdateTime = 1_000L)
        assertNotEquals(stamp, newer)
        assertTrue(SeedGate.shouldSeed(storedStamp = stamp, currentStamp = newer, catalogPresent = true))
    }

    @Test
    fun `an app update seeds again`() {
        val updated = SeedGate.stamp(datasetVersion = 1, appUpdateTime = 2_000L)
        assertTrue(SeedGate.shouldSeed(storedStamp = stamp, currentStamp = updated, catalogPresent = true))
    }

    @Test
    fun `an empty database seeds even with a matching stamp`() {
        assertTrue(SeedGate.shouldSeed(storedStamp = stamp, currentStamp = stamp, catalogPresent = false))
    }

    @Test
    fun `an unreadable dataset gets its own stamp, so a later readable one seeds`() {
        val missing = SeedGate.stamp(datasetVersion = null, appUpdateTime = 1_000L)
        assertNotEquals(stamp, missing)
        assertTrue(SeedGate.shouldSeed(storedStamp = missing, currentStamp = stamp, catalogPresent = true))
    }

    @Test
    fun `the stamp carries the seed revision`() {
        assertTrue(stamp.startsWith("r${SeedGate.SEED_REVISION};"))
    }

    @Test
    fun `peek reads the version from the start of the dataset`() {
        assertEquals(7, SeedGate.peekDatasetVersion("""{"version": 7, "source": "x", "foods": ["""))
        assertEquals(12, SeedGate.peekDatasetVersion("""{"source":"y","version":12,"""))
        assertNull(SeedGate.peekDatasetVersion("""{"source": "no version here""""))
        assertNull(SeedGate.peekDatasetVersion(null))
    }

    @Test
    fun `the real asset declares its version within the peeked header`() {
        val json = File("src/main/assets/foods/vn_foods.json").readText()
        val header = json.take(SeedGate.DATASET_HEADER_CHARS)
        val peeked = SeedGate.peekDatasetVersion(header)
        assertEquals(org.json.JSONObject(json).getInt("version"), peeked)
    }
}
