package com.fitviet.app.data.legal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LegalPreferencesTest {
    private class FakeStore(var version: Int = 0) : DisclaimerAckStore {
        override fun readAcknowledgedVersion(): Int = version
        override fun writeAcknowledgedVersion(version: Int) {
            this.version = version
        }
    }

    @Test
    fun `never acknowledged is not acknowledged`() {
        assertFalse(MedicalDisclaimer.isAcknowledged(0))
    }

    @Test
    fun `older acknowledged version must be confirmed again`() {
        assertFalse(MedicalDisclaimer.isAcknowledged(acknowledgedVersion = 1, currentVersion = 2))
    }

    @Test
    fun `current version is acknowledged`() {
        assertTrue(MedicalDisclaimer.isAcknowledged(MedicalDisclaimer.CURRENT_VERSION))
    }

    @Test
    fun `fresh install starts unacknowledged`() {
        assertFalse(LegalPreferences(FakeStore()).disclaimerAcknowledged.value)
    }

    @Test
    fun `acknowledging persists the current version and updates the flow`() {
        val store = FakeStore()
        val prefs = LegalPreferences(store)

        prefs.acknowledgeDisclaimer()

        assertTrue(prefs.disclaimerAcknowledged.value)
        assertEquals(MedicalDisclaimer.CURRENT_VERSION, store.version)
        assertTrue(LegalPreferences(store).disclaimerAcknowledged.value)
    }
}
