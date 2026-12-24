package com.fitviet.app.ui.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.ReminderEntity
import com.fitviet.app.data.repository.RemindersRepository
import com.fitviet.app.domain.isSnoozedOn
import com.fitviet.app.domain.nextTriggerAt
import java.time.Duration
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** When a reminder will next notify, plus how many calendar days away that is (0 = today,
 * 1 = tomorrow) so the screen can word it without needing its own notion of "now". */
data class NextOccurrence(val at: ZonedDateTime, val daysFromToday: Long)

data class ReminderRow(
    val reminder: ReminderEntity,
    /** Null when the reminder won't fire at all as it stands (disabled, or no day selected). */
    val next: NextOccurrence?,
    /** True only while the snooze applies to today — a snooze left over from an earlier day is
     * stale and the reminder is simply "on" again (see [ReminderEntity.snoozedUntilEpochDay]). */
    val snoozedToday: Boolean,
)

data class RemindersUiState(
    val rows: List<ReminderRow> = emptyList(),
    /** Non-null while the "Đổi giờ" bottom sheet is open for this reminder. */
    val editingReminder: ReminderEntity? = null,
)

/**
 * Backs `RemindersScreen`. Every write goes through [RemindersRepository], which also re-arms the
 * reminder's system alarm, so nothing here talks to the scheduler directly.
 *
 * [now] is injectable for tests; in the app it is the device clock in the device's current zone,
 * re-read on every use so a time-zone change is picked up without restarting the screen.
 */
class RemindersViewModel(
    private val repository: RemindersRepository,
    private val now: () -> ZonedDateTime = { ZonedDateTime.now() },
) : ViewModel() {
    private val editingReminder = MutableStateFlow<ReminderEntity?>(null)

    val uiState: StateFlow<RemindersUiState> = combine(
        repository.observeAll(), editingReminder, minuteTicks(),
    ) { reminders, editing, _ ->
        val current = now()
        RemindersUiState(rows = reminders.map { it.toRow(current) }, editingReminder = editing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RemindersUiState())

    fun addReminder() = viewModelScope.launch { repository.addReminder() }

    fun deleteReminder(reminder: ReminderEntity) = viewModelScope.launch { repository.delete(reminder) }

    /** Disabling/re-enabling is a full reset — it also clears any snooze, otherwise re-enabling
     * a snoozed reminder would silently land back on "Đã hoãn" instead of "Bật". Re-reads the
     * current row at write time (see [RemindersRepository.update]) rather than trusting the
     * [reminder] snapshot from the tapped composable — this card has several independently
     * tappable controls, so a stale snapshot could silently revert a concurrent edit. */
    fun toggleEnabled(reminder: ReminderEntity) = viewModelScope.launch {
        repository.update(reminder.id) { it.copy(enabled = !it.enabled, snoozedUntilEpochDay = null) }
    }

    /** "Hoãn hôm nay" / "Bỏ hoãn": skips (or restores) today's occurrence only. Compared against
     * today rather than null — a snooze left over from an earlier day no longer snoozes anything,
     * so tapping "Hoãn hôm nay" on it must snooze today, not clear the stale value. */
    fun toggleSnooze(reminder: ReminderEntity) = viewModelScope.launch {
        val today = now().toLocalDate().toEpochDay()
        repository.update(reminder.id) {
            it.copy(snoozedUntilEpochDay = if (it.snoozedUntilEpochDay == today) null else today)
        }
    }

    fun toggleDay(reminder: ReminderEntity, isoDayOfWeek: Int) = viewModelScope.launch {
        repository.update(reminder.id) { current ->
            val days = if (isoDayOfWeek in current.daysOfWeek) {
                current.daysOfWeek - isoDayOfWeek
            } else {
                (current.daysOfWeek + isoDayOfWeek).sorted()
            }
            current.copy(daysOfWeek = days)
        }
    }

    fun openTimeSheet(reminder: ReminderEntity) {
        editingReminder.value = reminder
    }

    fun dismissTimeSheet() {
        editingReminder.value = null
    }

    fun saveTimeAndLabel(hour: Int, minute: Int, label: String) {
        val reminder = editingReminder.value ?: return
        val cleanLabel = label.trim().take(MAX_LABEL_LENGTH)
        viewModelScope.launch {
            repository.update(reminder.id) {
                it.copy(hour = hour.coerceIn(0, 23), minute = minute.coerceIn(0, 59), label = cleanLabel)
            }
        }
        editingReminder.value = null
    }

    private fun ReminderEntity.toRow(current: ZonedDateTime): ReminderRow {
        val today = current.toLocalDate()
        val nextAt = nextTriggerAt(this, current)
        return ReminderRow(
            reminder = this,
            next = nextAt?.let { NextOccurrence(at = it, daysFromToday = ChronoUnit.DAYS.between(today, it.toLocalDate())) },
            snoozedToday = isSnoozedOn(this, today),
        )
    }

    /** Emits immediately, then at the top of every minute, so each card's "Lần tới: …" line (and a
     * snooze that expires at midnight) rolls over while the screen stays open. Only runs while the
     * screen is collecting [uiState]. */
    private fun minuteTicks(): Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            val current = now()
            val nextMinute = current.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
            delay(Duration.between(current, nextMinute).toMillis().coerceAtLeast(MIN_TICK_MILLIS))
        }
    }

    class Factory(private val repository: RemindersRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = RemindersViewModel(repository) as T
    }

    companion object {
        /** Long enough for a full "Đẩy 1 · Ngực ưu tiên + vai + tay sau"-style note, short enough
         * to stay readable as a notification body. */
        const val MAX_LABEL_LENGTH = 80

        private const val MIN_TICK_MILLIS = 1_000L
    }
}
