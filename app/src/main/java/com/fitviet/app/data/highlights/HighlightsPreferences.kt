package com.fitviet.app.data.highlights

import android.content.Context
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** What badges and recaps keep outside Room (plan W2-B/W2-C: preferences, no schema change). */
data class HighlightsSettings(
    /** Badge id → the day it was first unlocked. Kept stable once recorded. */
    val unlocked: Map<String, LocalDate> = emptyMap(),
    /** Badge ids the user has already seen on the badge screen. */
    val seen: Set<String> = emptySet(),
    /** [com.fitviet.app.domain.recap.RecapPeriod.key]s of recaps already opened. */
    val openedRecaps: Set<String> = emptySet(),
)

/** Key/value backing for [HighlightsPreferences]; an interface so the class is testable without Android. */
interface HighlightsStore {
    fun read(key: String): String?
    fun write(values: Map<String, String?>)
}

/**
 * Badge unlock days, "seen" badges and opened recaps, in SharedPreferences `highlights.xml`.
 *
 * Like the week-streak preferences, this is left out of the database backup: unlock days are a
 * cache of what history proves. After a restore the badges come back with their days recomputed
 * from the restored history.
 */
class HighlightsPreferences(private val store: HighlightsStore) {
    constructor(context: Context) : this(SharedPreferencesHighlightsStore(context))

    private val _settings = MutableStateFlow(HighlightsCodec.decode(store::read))
    val settings: StateFlow<HighlightsSettings> = _settings.asStateFlow()

    /** Records unlock days for badges not recorded yet; days already recorded are never moved. */
    fun recordUnlocks(unlocks: Map<String, LocalDate>) = save { current ->
        val fresh = unlocks.filterKeys { it !in current.unlocked }
        if (fresh.isEmpty()) current else current.copy(unlocked = current.unlocked + fresh)
    }

    fun markSeen(ids: Collection<String>) = save { it.copy(seen = it.seen + ids) }

    fun markRecapOpened(key: String) = save { it.copy(openedRecaps = it.openedRecaps + key) }

    /** "Đặt lại ứng dụng": forget every badge and recap mark. */
    fun reset() = save { HighlightsSettings() }

    private fun save(change: (HighlightsSettings) -> HighlightsSettings) {
        _settings.update { current ->
            val next = change(current)
            if (next != current) store.write(HighlightsCodec.encode(next))
            next
        }
    }
}

/** Plain-text encoding (no JSON dependency): `id,yyyy-MM-dd` entries joined by `;`. */
object HighlightsCodec {
    const val KEY_UNLOCKED = "unlocked"
    const val KEY_SEEN = "seen"
    const val KEY_OPENED = "opened_recaps"

    fun encode(settings: HighlightsSettings): Map<String, String?> = mapOf(
        KEY_UNLOCKED to settings.unlocked.entries.sortedBy { it.key }.joinToString(";") { "${it.key},${it.value}" }.ifEmpty { null },
        KEY_SEEN to settings.seen.sorted().joinToString(";").ifEmpty { null },
        KEY_OPENED to settings.openedRecaps.sorted().joinToString(";").ifEmpty { null },
    )

    fun decode(read: (String) -> String?): HighlightsSettings = HighlightsSettings(
        unlocked = list(read(KEY_UNLOCKED)).mapNotNull { entry ->
            val parts = entry.split(',')
            if (parts.size != 2 || parts[0].isBlank()) return@mapNotNull null
            runCatching { parts[0] to LocalDate.parse(parts[1]) }.getOrNull()
        }.toMap(),
        seen = list(read(KEY_SEEN)).toSet(),
        openedRecaps = list(read(KEY_OPENED)).toSet(),
    )

    private fun list(raw: String?): List<String> = raw?.split(';')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
}

private class SharedPreferencesHighlightsStore(context: Context) : HighlightsStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun read(key: String): String? = prefs.getString(key, null)

    override fun write(values: Map<String, String?>) {
        val editor = prefs.edit()
        values.forEach { (key, value) -> if (value == null) editor.remove(key) else editor.putString(key, value) }
        editor.apply()
    }

    private companion object {
        const val PREFS_NAME = "highlights"
    }
}
