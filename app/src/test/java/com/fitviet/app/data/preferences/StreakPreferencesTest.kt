package com.fitviet.app.data.preferences

import com.fitviet.app.domain.CelebratedMilestone
import com.fitviet.app.domain.GoalChange
import com.fitviet.app.domain.PauseReason
import com.fitviet.app.domain.StreakPause
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakPreferencesTest {

    private class MemoryStore : StreakStore {
        val values = mutableMapOf<String, String>()
        var writes = 0
        override fun read(key: String): String? = values[key]
        override fun write(values: Map<String, String?>) {
            writes++
            values.forEach { (k, v) -> if (v == null) this.values.remove(k) else this.values[k] = v }
        }
    }

    private val day = LocalDate.of(2026, 1, 5)

    @Test
    fun `settings round-trip through the store`() {
        val store = MemoryStore()
        val prefs = StreakPreferences(store)
        prefs.recordGoals(listOf(GoalChange(LocalDate.of(2000, 1, 3), 3), GoalChange(day, 4)))
        prefs.setPauses(listOf(StreakPause(day, day.plusDays(6), PauseReason.TET)))
        prefs.celebrate(CelebratedMilestone(day, 4))
        prefs.hideInsight("deload", day)

        val reloaded = StreakPreferences(store).settings.value
        assertEquals(prefs.settings.value, reloaded)
        assertEquals(PauseReason.TET, reloaded.pauses.single().reason)
    }

    @Test
    fun `hidden hints last one day and accumulate within it`() {
        val prefs = StreakPreferences(MemoryStore())
        prefs.hideInsight("deload", day)
        prefs.hideInsight("protein", day)
        assertEquals(setOf("deload", "protein"), prefs.settings.value.hiddenInsightKeysOn(day))
        assertTrue(prefs.settings.value.hiddenInsightKeysOn(day.plusDays(1)).isEmpty())
        prefs.hideInsight("week_close", day.plusDays(1))
        assertEquals(setOf("week_close"), prefs.settings.value.hiddenInsightKeysOn(day.plusDays(1)))
    }

    @Test
    fun `an unchanged value is not written again`() {
        val store = MemoryStore()
        val prefs = StreakPreferences(store)
        val goals = listOf(GoalChange(day, 3))
        prefs.recordGoals(goals)
        prefs.recordGoals(goals)
        assertEquals(1, store.writes)
    }

    @Test
    fun `unreadable entries are dropped, the rest survives`() {
        val store = MemoryStore()
        store.values[StreakPrefsCodec.KEY_PAUSES] = "2026-01-05,2026-01-11,SICK;garbage;2026-02-01,x,TET"
        store.values[StreakPrefsCodec.KEY_GOALS] = "2026-01-05,abc"
        val settings = StreakPreferences(store).settings.value
        assertEquals(listOf(StreakPause(day, day.plusDays(6), PauseReason.SICK)), settings.pauses)
        assertTrue(settings.goals.isEmpty())
    }
}
