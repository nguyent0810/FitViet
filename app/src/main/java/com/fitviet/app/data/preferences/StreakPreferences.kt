package com.fitviet.app.data.preferences

import android.content.Context
import com.fitviet.app.domain.CelebratedMilestone
import com.fitviet.app.domain.GoalChange
import com.fitviet.app.domain.PauseReason
import com.fitviet.app.domain.StreakPause
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Everything the week streak keeps outside Room (plan W1-C: preferences, no schema change). */
data class StreakSettings(
    val goals: List<GoalChange> = emptyList(),
    val pauses: List<StreakPause> = emptyList(),
    val celebrated: CelebratedMilestone? = null,
    /** Coach hints hidden for one day: the day they were hidden on, and their keys. */
    val hiddenInsightsDay: LocalDate? = null,
    val hiddenInsightKeys: Set<String> = emptySet(),
) {
    fun hiddenInsightKeysOn(today: LocalDate): Set<String> = if (hiddenInsightsDay == today) hiddenInsightKeys else emptySet()
}

/** Key/value backing for [StreakPreferences]; an interface so the class is testable without Android. */
interface StreakStore {
    fun read(key: String): String?
    fun write(values: Map<String, String?>)
}

/**
 * The week streak's goal history, "Tạm nghỉ" pauses, last celebrated milestone and hidden coach hints,
 * in SharedPreferences `week_streak.xml`. Exposes them as a [StateFlow] so Home and Progress update
 * the moment a pause starts or ends.
 *
 * Kept out of the manual backup (it only holds the database); restoring on a new phone starts with no
 * pause and re-records the current goal, which is the safe default.
 */
class StreakPreferences(private val store: StreakStore) {
    constructor(context: Context) : this(SharedPreferencesStreakStore(context))

    private val _settings = MutableStateFlow(StreakPrefsCodec.decode(store::read))
    val settings: StateFlow<StreakSettings> = _settings.asStateFlow()

    fun recordGoals(goals: List<GoalChange>) = save { it.copy(goals = goals) }

    fun setPauses(pauses: List<StreakPause>) = save { it.copy(pauses = pauses) }

    fun celebrate(milestone: CelebratedMilestone) = save { it.copy(celebrated = milestone) }

    fun hideInsight(key: String, today: LocalDate) = save {
        val keys = if (it.hiddenInsightsDay == today) it.hiddenInsightKeys + key else setOf(key)
        it.copy(hiddenInsightsDay = today, hiddenInsightKeys = keys)
    }

    /** "Đặt lại ứng dụng": forget goal history, pauses, milestones and hidden hints. */
    fun reset() = save { StreakSettings() }

    private fun save(change: (StreakSettings) -> StreakSettings) {
        _settings.update { current ->
            val next = change(current)
            if (next != current) store.write(StreakPrefsCodec.encode(next))
            next
        }
    }
}

/**
 * Plain-text encoding for [StreakSettings] (no JSON dependency in the app). Dates are ISO
 * `yyyy-MM-dd`; lists use `;` between entries and `,` inside one. Unreadable entries are dropped
 * rather than failing the whole read.
 */
object StreakPrefsCodec {
    const val KEY_GOALS = "goals"
    const val KEY_PAUSES = "pauses"
    const val KEY_CELEBRATED = "celebrated"
    const val KEY_HIDDEN_DAY = "hidden_insights_day"
    const val KEY_HIDDEN_KEYS = "hidden_insight_keys"

    fun encode(settings: StreakSettings): Map<String, String?> = mapOf(
        KEY_GOALS to settings.goals.joinToString(";") { "${it.effectiveFrom},${it.goal}" },
        KEY_PAUSES to settings.pauses.joinToString(";") { "${it.start},${it.end},${it.reason.name}" },
        KEY_CELEBRATED to settings.celebrated?.let { "${it.runStart},${it.weeks}" },
        KEY_HIDDEN_DAY to settings.hiddenInsightsDay?.toString(),
        KEY_HIDDEN_KEYS to settings.hiddenInsightKeys.joinToString(";").ifEmpty { null },
    )

    fun decode(read: (String) -> String?): StreakSettings = StreakSettings(
        goals = entries(read(KEY_GOALS)).mapNotNull { parts ->
            runCatching { GoalChange(LocalDate.parse(parts[0]), parts[1].toInt()) }.getOrNull()
        },
        pauses = entries(read(KEY_PAUSES)).mapNotNull { parts ->
            runCatching { StreakPause(LocalDate.parse(parts[0]), LocalDate.parse(parts[1]), PauseReason.valueOf(parts[2])) }.getOrNull()
        },
        celebrated = entries(read(KEY_CELEBRATED)).firstOrNull()?.let { parts ->
            runCatching { CelebratedMilestone(LocalDate.parse(parts[0]), parts[1].toInt()) }.getOrNull()
        },
        hiddenInsightsDay = read(KEY_HIDDEN_DAY)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        hiddenInsightKeys = read(KEY_HIDDEN_KEYS)?.split(';')?.filter { it.isNotBlank() }?.toSet().orEmpty(),
    )

    private fun entries(raw: String?): List<List<String>> =
        raw?.split(';')?.filter { it.isNotBlank() }?.map { it.split(',') }.orEmpty()
}

private class SharedPreferencesStreakStore(context: Context) : StreakStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun read(key: String): String? = prefs.getString(key, null)

    override fun write(values: Map<String, String?>) {
        val editor = prefs.edit()
        values.forEach { (key, value) -> if (value == null) editor.remove(key) else editor.putString(key, value) }
        editor.apply()
    }

    private companion object {
        const val PREFS_NAME = "week_streak"
    }
}
