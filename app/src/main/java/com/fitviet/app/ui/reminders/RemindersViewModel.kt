package com.fitviet.app.ui.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.fitviet.app.FitVietApp
import com.fitviet.app.data.local.entity.ReminderEntity
import com.fitviet.app.data.repository.RemindersRepository
import com.fitviet.app.domain.isSnoozedOn
import com.fitviet.app.domain.nextTriggerAt
import com.fitviet.app.reminders.ReminderPreferences
import com.fitviet.app.reminders.ReminderSuggestion
import com.fitviet.app.reminders.ReminderTimeSuggester
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
    /** W3-H: a reminder read from the user's real training times; null without enough history, when
     * a reminder already covers it, or after "Để sau". */
    val suggestion: ReminderSuggestion? = null,
    /** False until the reminders table has been read once, so the empty state never flashes. */
    val loaded: Boolean = false,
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
    /** Local start times of completed sessions, for [ReminderTimeSuggester]. */
    sessionStarts: Flow<List<LocalDateTime>> = flowOf(emptyList()),
    /** Key of the suggestion put aside with "Để sau". */
    dismissedSuggestion: Flow<String?> = flowOf(null),
    private val onDismissSuggestion: (String) -> Unit = {},
) : ViewModel() {
    private val editingReminder = MutableStateFlow<ReminderEntity?>(null)

    val uiState: StateFlow<RemindersUiState> = combine(
        repository.observeAll(), editingReminder, minuteTicks(), sessionStarts, dismissedSuggestion,
    ) { reminders, editing, _, starts, dismissed ->
        val current = now()
        val suggestion = ReminderTimeSuggester.suggest(
            sessionStarts = starts,
            today = current.toLocalDate(),
            existing = reminders.filter { it.enabled }.map { LocalTime.of(it.hour, it.minute) to it.daysOfWeek },
        )?.takeIf { it.key != dismissed }
        RemindersUiState(
            rows = reminders.map { it.toRow(current) },
            suggestion = suggestion,
            loaded = true,
            editingReminder = editing,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RemindersUiState())

    /** Adds the suggested reminder (time and days) as a new, enabled reminder. */
    fun applySuggestion(suggestion: ReminderSuggestion) = viewModelScope.launch {
        val id = repository.addReminder()
        repository.update(id) {
            it.copy(hour = suggestion.time.hour, minute = suggestion.time.minute, daysOfWeek = suggestion.days, enabled = true)
        }
    }

    fun dismissSuggestion(suggestion: ReminderSuggestion) = onDismissSuggestion(suggestion.key)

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

    /**
     * W3-H: the session history and the suggestion preference come from the application's container
     * (read through [CreationExtras]), so the navigation graph keeps constructing this factory with
     * the repository alone.
     */
    class Factory(private val repository: RemindersRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = RemindersViewModel(repository) as T

        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            val app = extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as? FitVietApp
                ?: return create(modelClass)
            val prefs = ReminderPreferences.get(app)
            val zone = ZoneId.systemDefault()
            val starts = app.container.database.workoutSessionDao().observeCompleted().map { sessions ->
                sessions.map { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDateTime() }
            }
            return RemindersViewModel(
                repository = repository,
                sessionStarts = starts,
                dismissedSuggestion = prefs.dismissedSuggestion,
                onDismissSuggestion = prefs::dismissSuggestion,
            ) as T
        }
    }

    companion object {
        /** Long enough for a full "Đẩy 1 · Ngực ưu tiên + vai + tay sau"-style note, short enough
         * to stay readable as a notification body. */
        const val MAX_LABEL_LENGTH = 80

        private const val MIN_TICK_MILLIS = 1_000L
    }
}
