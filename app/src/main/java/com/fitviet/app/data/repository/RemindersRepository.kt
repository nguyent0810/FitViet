package com.fitviet.app.data.repository

import com.fitviet.app.data.local.dao.ReminderDao
import com.fitviet.app.data.local.entity.ReminderEntity
import com.fitviet.app.reminders.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Backs `ui/reminders/RemindersScreen.kt` (feature #5, Gate 38) and keeps the system alarms in
 * step with the `reminders` table: every mutation here is followed by re-reading the affected row
 * and handing it to [scheduler], so what is armed always reflects what was actually persisted.
 *
 * Each write-then-(re)schedule pair, and [rescheduleAll], runs under one [Mutex]. Without it a
 * "re-arm everything" pass (app start, boot, clock change) that read a row just before an edit
 * could arm its now-outdated time just after the edit's own scheduling and silently win.
 */
class RemindersRepository(
    private val reminderDao: ReminderDao,
    private val scheduler: ReminderScheduler,
) {
    private val alarmMutex = Mutex()

    fun observeAll(): Flow<List<ReminderEntity>> = reminderDao.observeAll()

    suspend fun getById(id: Long): ReminderEntity? = reminderDao.getById(id)

    /** Mon-Fri is a friendlier starting point than [ReminderEntity]'s own no-days-selected default
     * — a freshly-added reminder that already looks inert (no days highlighted) would read as
     * broken on first touch. Returns the new row's id. */
    suspend fun addReminder(): Long = alarmMutex.withLock {
        val id = reminderDao.insert(ReminderEntity(daysOfWeek = DEFAULT_NEW_REMINDER_DAYS))
        syncAlarm(id)
        id
    }

    /** Re-reads the current row by [id] before applying [transform] — a stale [ReminderEntity]
     * snapshot captured by a Compose closure (this card has several independently-tappable
     * controls: day pills, the enabled pill, snooze, time sheet) must never overwrite a sibling
     * field a concurrent tap already changed. No-ops if the row was deleted concurrently. Same
     * re-read-at-write-time shape as [ProfileRepository]'s `updateSettings`/
     * [OnboardingRepository]'s `updateSelectedLevel`. */
    suspend fun update(id: Long, transform: (ReminderEntity) -> ReminderEntity) {
        alarmMutex.withLock {
            val current = reminderDao.getById(id) ?: return
            reminderDao.update(transform(current))
            syncAlarm(id)
        }
    }

    suspend fun delete(reminder: ReminderEntity) {
        alarmMutex.withLock {
            reminderDao.softDelete(reminder.id, System.currentTimeMillis())
            syncAlarm(reminder.id)
        }
    }

    /** Re-arms the alarm for one reminder from its current row (or clears it if the row is gone).
     * Called by `reminders/ReminderReceiver` after an alarm has fired, to queue the next
     * occurrence. */
    suspend fun reschedule(id: Long) {
        alarmMutex.withLock { syncAlarm(id) }
    }

    /** Whether the alarm just delivered for [reminder] should notify; true only once per occurrence. */
    fun claimDelivery(reminder: ReminderEntity): Boolean = scheduler.claimDelivery(reminder)

    /** Re-arms every reminder and drops alarms of reminders that no longer exist. Call after
     * anything that changes the `reminders` table without going through this class (app reset,
     * restore from backup); also run on app start and after boot/app-update/clock changes. */
    suspend fun rescheduleAll() {
        alarmMutex.withLock { scheduler.rescheduleAll() }
    }

    /** Must be called with [alarmMutex] held. Always goes back to the table rather than trusting a
     * value the caller happens to hold, so the alarm can only ever mirror a persisted row. */
    private suspend fun syncAlarm(id: Long) {
        val reminder = reminderDao.getById(id)
        if (reminder == null) scheduler.cancel(id) else scheduler.schedule(reminder)
    }

    private companion object {
        val DEFAULT_NEW_REMINDER_DAYS = listOf(1, 2, 3, 4, 5)
    }
}
