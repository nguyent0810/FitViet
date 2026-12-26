package com.fitviet.app.data.preferences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePreferencesTest {
    private class FakeStore(var value: String? = null) : ThemeModeStore {
        var writes = 0
        override fun read(): String? = value
        override fun write(value: String) {
            this.value = value
            writes++
        }
    }

    @Test
    fun defaultsToDarkWhenNothingIsStored() {
        assertEquals(ThemeMode.Dark, ThemePreferences(FakeStore()).mode.value)
    }

    @Test
    fun unknownStoredValueFallsBackToDefault() {
        assertEquals(ThemeMode.Dark, ThemePreferences(FakeStore("sepia")).mode.value)
    }

    @Test
    fun readsAndPersistsTheChoice() {
        val store = FakeStore("light")
        val prefs = ThemePreferences(store)
        assertEquals(ThemeMode.Light, prefs.mode.value)

        prefs.setMode(ThemeMode.System)
        assertEquals(ThemeMode.System, prefs.mode.value)
        assertEquals("system", store.value)
        assertEquals(ThemeMode.System, ThemePreferences(store).mode.value)
    }

    @Test
    fun settingTheSameModeDoesNotWrite() {
        val store = FakeStore("dark")
        ThemePreferences(store).setMode(ThemeMode.Dark)
        assertEquals(0, store.writes)
    }

    @Test
    fun systemModeFollowsTheSystemNightSetting() {
        assertTrue(ThemeMode.System.isLight(systemInDarkMode = false))
        assertFalse(ThemeMode.System.isLight(systemInDarkMode = true))
        assertFalse(ThemeMode.Dark.isLight(systemInDarkMode = false))
        assertTrue(ThemeMode.Light.isLight(systemInDarkMode = true))
    }
}
