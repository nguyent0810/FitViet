package com.fitviet.app.crash

import org.acra.ACRA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** P1-15 — the "Gửi báo cáo lỗi" switch and what ACRA is allowed to put in a report. */
class CrashReportPreferencesTest {

    private class FakeStore(var value: Boolean? = null) : CrashReportStore {
        var writes = 0
        override fun readEnabled(): Boolean? = value
        override fun writeEnabled(enabled: Boolean) {
            writes++
            value = enabled
        }
    }

    @Test
    fun `untouched switch asks after each crash`() {
        val prefs = CrashReportPreferences(FakeStore())
        assertEquals(CrashReportMode.AskEachTime, prefs.mode.value)
        assertTrue(prefs.mode.value.catchesCrashes)
    }

    @Test
    fun `turning it off means never, and is stored`() {
        val store = FakeStore()
        val prefs = CrashReportPreferences(store)
        prefs.setEnabled(false)
        assertEquals(CrashReportMode.Never, prefs.mode.value)
        assertFalse(prefs.mode.value.catchesCrashes)
        assertEquals(false, store.value)
    }

    @Test
    fun `stored off survives a restart`() {
        val prefs = CrashReportPreferences(FakeStore(value = false))
        assertEquals(CrashReportMode.Never, prefs.mode.value)
    }

    @Test
    fun `turning it back on asks again`() {
        val store = FakeStore(value = false)
        val prefs = CrashReportPreferences(store)
        prefs.setEnabled(true)
        assertEquals(CrashReportMode.AskEachTime, prefs.mode.value)
        assertEquals(true, store.value)
    }

    @Test
    fun `explicitly confirming the default writes it once, repeats do not`() {
        val store = FakeStore()
        val prefs = CrashReportPreferences(store)
        assertNull(store.value)
        prefs.setEnabled(true)
        prefs.setEnabled(true)
        assertEquals(1, store.writes)
        assertEquals(true, store.value)
    }

    @Test
    fun `the switch is ACRA's own enable key, so ACRA follows it`() {
        assertEquals(ACRA.PREF_ENABLE_ACRA, CrashReportPreferences.KEY_ENABLED)
    }

    @Test
    fun `reports never contain preferences, logs, ids or files`() {
        val leaked = CrashReporting.REPORT_FIELDS.toSet() intersect CrashReporting.FORBIDDEN_FIELDS
        assertTrue("forbidden fields in report: $leaked", leaked.isEmpty())
        assertTrue(org.acra.ReportField.STACK_TRACE in CrashReporting.REPORT_FIELDS)
    }
}
