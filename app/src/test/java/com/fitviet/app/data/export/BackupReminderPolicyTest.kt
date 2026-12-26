package com.fitviet.app.data.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupReminderPolicyTest {
    private val day = BackupReminderPolicy.DAY_MILLIS
    private val now = 1_000 * day

    @Test
    fun noNewSessionsNeverReminds() {
        assertNull(BackupReminderPolicy.evaluate(now, lastBackupAt = now - 400 * day, snoozedUntil = null, sessionsSinceBackup = 0, oldestSessionSinceBackupAt = null))
    }

    @Test
    fun recentBackupDoesNotRemind() {
        assertNull(BackupReminderPolicy.evaluate(now, now - 29 * day, null, 5, now - 20 * day))
    }

    @Test
    fun thirtyDaysAndNewSessionsReminds() {
        assertEquals(BackupReminder(daysSinceBackup = 30, newSessions = 3), BackupReminderPolicy.evaluate(now, now - 30 * day, null, 3, now - 2 * day))
    }

    @Test
    fun neverBackedUpCountsFromOldestUnsavedSession() {
        assertNull(BackupReminderPolicy.evaluate(now, null, null, 4, now - 10 * day))
        assertEquals(BackupReminder(null, 12), BackupReminderPolicy.evaluate(now, null, null, 12, now - 45 * day))
    }

    @Test
    fun snoozeHidesUntilItEnds() {
        assertNull(BackupReminderPolicy.evaluate(now, now - 60 * day, snoozedUntil = now + 1, sessionsSinceBackup = 2, oldestSessionSinceBackupAt = now - day))
        assertEquals(BackupReminder(60, 2), BackupReminderPolicy.evaluate(now, now - 60 * day, snoozedUntil = now, sessionsSinceBackup = 2, oldestSessionSinceBackupAt = now - day))
    }

    @Test
    fun preferencesRecordBackupAndSnooze() {
        val map = HashMap<String, Long>()
        val prefs = DataPreferences(
            object : DataPreferencesStore {
                override fun getLong(key: String): Long? = map[key]?.takeIf { it > 0 }
                override fun putLong(key: String, value: Long) {
                    map[key] = value
                }
            },
        )
        assertNull(prefs.lastBackupAt)
        prefs.snoozeReminder(now)
        assertEquals(now + BackupReminderPolicy.SNOOZE_DAYS * day, prefs.reminderSnoozedUntil)
        prefs.recordBackup(now)
        assertEquals(now, prefs.lastBackupAt)
        assertNull(prefs.reminderSnoozedUntil)
    }

    @Test
    fun setNumberingIsOneBasedAndRestartsPerSessionAndBlock() {
        val n = SetNumbering()
        assertEquals(1 to 1, n.next(sessionId = 7, exerciseOrder = 0, exerciseId = 10))
        assertEquals(1 to 2, n.next(7, 0, 10))
        assertEquals(2 to 1, n.next(7, 3, 11)) // gap in stored order
        assertEquals(3 to 1, n.next(7, 4, 10)) // same exercise again later = new block
        assertEquals(1 to 1, n.next(8, 3, 11)) // new session restarts
    }
}
