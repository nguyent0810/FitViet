package com.fitviet.app.ui.workout.finish

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.domain.WeekStreakState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** How the session felt (plan W2-D, optional, three levels). Stored by [name]. */
enum class SessionFeel { EASY, GOOD, HARD }

/**
 * The session's feel, kept outside Room (no schema change in this wave): SharedPreferences keyed by
 * the session's stable `uuid`, so it survives backup id changes. [feelFor] is the read side for
 * history and recaps.
 */
class SessionFeelPreferences(context: Context) : SessionFeelStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun feelFor(sessionUuid: String): SessionFeel? =
        prefs.getString(sessionUuid, null)?.let { raw -> SessionFeel.entries.firstOrNull { it.name == raw } }

    override fun setFeel(sessionUuid: String, feel: SessionFeel?) {
        prefs.edit { if (feel == null) remove(sessionUuid) else putString(sessionUuid, feel.name) }
    }

    private companion object {
        const val PREFS_NAME = "session_feel"
    }
}

interface SessionFeelStore {
    fun feelFor(sessionUuid: String): SessionFeel?
    fun setFeel(sessionUuid: String, feel: SessionFeel?)
}

/** What the finish screen adds to [com.fitviet.app.ui.workout.WorkoutUiState]. */
data class FinishExtras(
    val loaded: Boolean = false,
    val week: FinishWeek? = null,
    val isFirstSession: Boolean = false,
    val sessionUuid: String? = null,
    val feel: SessionFeel? = null,
    val notesSaved: Boolean = false,
)

/** Data access the finish screen needs, as plain functions so tests need no database. */
class FinishDataSource(
    val weekStreak: suspend (LocalDate) -> WeekStreakState,
    val completedSessions: suspend () -> List<WorkoutSessionEntity>,
    val sessionById: suspend (Long) -> WorkoutSessionEntity?,
    val updateSession: suspend (WorkoutSessionEntity) -> Unit,
    val feelStore: SessionFeelStore,
)

/**
 * Plan W2-D — read-only companion of the finish screen, so [com.fitviet.app.ui.workout.WorkoutViewModel]
 * stays untouched: reads the week ring and "first session ever" once, and saves the optional note and
 * feel the user adds after finishing.
 */
class FinishViewModel(
    private val source: FinishDataSource,
    private val dayLabel: String,
    private val durationSeconds: Int,
    private val backdatedStartMillis: Long?,
    private val today: LocalDate = LocalDate.now(),
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val notesDebounceMillis: Long = NOTES_DEBOUNCE_MS,
) : ViewModel() {
    private val _extras = MutableStateFlow(FinishExtras())
    val extras: StateFlow<FinishExtras> = _extras.asStateFlow()

    private var sessionId: Long? = null
    private var notesJob: Job? = null
    private var pendingNotes: String? = null

    init {
        viewModelScope.launch {
            val loaded = runCatching {
                val sessions = source.completedSessions()
                val session = findFinishedSession(sessions, dayLabel, durationSeconds)
                sessionId = session?.id
                val countedThisWeek = backdatedStartMillis?.let { isInCurrentWeek(Instant.ofEpochMilli(it).atZone(zone).toLocalDate(), today) } ?: true
                FinishExtras(
                    loaded = true,
                    week = FinishWeek.from(source.weekStreak(today), countedThisWeek),
                    isFirstSession = sessions.size == 1,
                    sessionUuid = session?.uuid,
                    feel = session?.uuid?.let(source.feelStore::feelFor),
                )
            }
            // Without extras the screen still shows everything the session itself knows.
            _extras.value = loaded.getOrNull() ?: FinishExtras(loaded = true)
            loaded.exceptionOrNull()?.let { warn("Finish extras failed to load", it) }
        }
    }

    fun setFeel(feel: SessionFeel?) {
        val uuid = _extras.value.sessionUuid ?: return
        source.feelStore.setFeel(uuid, feel)
        _extras.update { it.copy(feel = feel) }
    }

    /** Saves the note to the session row shortly after typing stops. */
    fun updateNotes(text: String) {
        pendingNotes = text.take(MAX_NOTES_LENGTH)
        _extras.update { it.copy(notesSaved = false) }
        notesJob?.cancel()
        notesJob = viewModelScope.launch {
            delay(notesDebounceMillis)
            flushNotes()
        }
    }

    override fun onCleared() {
        // Leaving the screen within the debounce window still saves what was typed.
        if (pendingNotes != null) {
            CoroutineScope(Dispatchers.IO + NonCancellable).launch { flushNotes() }
        }
    }

    private suspend fun flushNotes() {
        val text = pendingNotes ?: return
        val id = sessionId ?: return
        runCatching {
            val session = source.sessionById(id) ?: return
            source.updateSession(session.copy(notes = text.trim().ifBlank { null }))
            if (pendingNotes == text) pendingNotes = null
            _extras.update { it.copy(notesSaved = true) }
        }.onFailure { warn("Saving the session note failed", it) }
    }

    // android.util.Log is a throwing stub in JVM unit tests; a log line must never break the screen.
    private fun warn(message: String, error: Throwable) {
        runCatching { Log.w(TAG, message, error) }
    }

    class Factory(
        private val source: FinishDataSource,
        private val dayLabel: String,
        private val durationSeconds: Int,
        private val backdatedStartMillis: Long?,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            FinishViewModel(source, dayLabel, durationSeconds, backdatedStartMillis) as T
    }

    companion object {
        const val MAX_NOTES_LENGTH = 1_000
        private const val NOTES_DEBOUNCE_MS = 600L
        private const val TAG = "FinishViewModel"
    }
}
