package com.fitviet.app.data.skills

import org.junit.Assert.assertEquals
import org.junit.Test

class SkillsPreferencesTest {

    private class FakeStore(var ids: Set<String> = emptySet()) : SkillsStore {
        var writes = 0
        override fun readAcknowledged(): Set<String> = ids
        override fun writeAcknowledged(ids: Set<String>) {
            writes++
            this.ids = ids
        }
    }

    @Test
    fun `acknowledged steps accumulate, persist and survive a restart`() {
        val store = FakeStore()
        val prefs = SkillsPreferences(store)
        prefs.acknowledge(listOf("pull_up_1", "pull_up_2"))
        prefs.acknowledge(listOf("pull_up_2", "dip_1"))
        assertEquals(setOf("pull_up_1", "pull_up_2", "dip_1"), prefs.acknowledged.value)
        assertEquals(setOf("pull_up_1", "pull_up_2", "dip_1"), SkillsPreferences(store).acknowledged.value)
    }

    @Test
    fun `nothing new is not written again`() {
        val store = FakeStore(setOf("a"))
        val prefs = SkillsPreferences(store)
        prefs.acknowledge(listOf("a"))
        assertEquals(0, store.writes)
    }

    @Test
    fun `reset forgets every celebration`() {
        val store = FakeStore(setOf("a", "b"))
        val prefs = SkillsPreferences(store)
        prefs.reset()
        assertEquals(emptySet<String>(), prefs.acknowledged.value)
        assertEquals(emptySet<String>(), store.ids)
    }
}
