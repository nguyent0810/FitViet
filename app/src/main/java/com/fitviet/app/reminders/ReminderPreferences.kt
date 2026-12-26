package com.fitviet.app.reminders

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * W3-H — the little state smart reminders keep outside Room (no schema change): the last day a
 * reminder notification was posted (the 1-per-day cap) and the suggestion the user put aside with
 * "Để sau". SharedPreferences `reminder_smart.xml`; not part of the database backup, and losing it
 * is harmless (at worst one extra reminder, or a suggestion shown again).
 */
class ReminderPreferences private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _dismissedSuggestion = MutableStateFlow(prefs.getString(KEY_DISMISSED_SUGGESTION, null))

    /** [ReminderSuggestion.key] of the suggestion hidden with "Để sau", if any. */
    val dismissedSuggestion: StateFlow<String?> = _dismissedSuggestion.asStateFlow()

    fun notifiedOn(day: LocalDate): Boolean = prefs.getLong(KEY_LAST_NOTIFIED_DAY, Long.MIN_VALUE) == day.toEpochDay()

    fun markNotified(day: LocalDate) {
        prefs.edit { putLong(KEY_LAST_NOTIFIED_DAY, day.toEpochDay()) }
    }

    fun dismissSuggestion(key: String) {
        prefs.edit { putString(KEY_DISMISSED_SUGGESTION, key) }
        _dismissedSuggestion.value = key
    }

    /** "Đặt lại ứng dụng": forget the daily cap and any suggestion put aside. */
    fun reset() {
        prefs.edit { clear() }
        _dismissedSuggestion.value = null
    }

    companion object {
        private const val PREFS_NAME = "reminder_smart"
        private const val KEY_LAST_NOTIFIED_DAY = "last_notified_day"
        private const val KEY_DISMISSED_SUGGESTION = "dismissed_suggestion"

        @Volatile private var instance: ReminderPreferences? = null

        fun get(context: Context): ReminderPreferences =
            instance ?: synchronized(this) { instance ?: ReminderPreferences(context).also { instance = it } }
    }
}
