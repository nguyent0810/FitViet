package com.fitviet.app.data.preferences

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The user's choice in Settings › Display › Theme. [Dark] is the default (the app's original look). */
enum class ThemeMode(val storageKey: String) {
    System("system"),
    Dark("dark"),
    Light("light"),
    ;

    /** Whether this mode shows the light palette, given whether the system is in dark mode. */
    fun isLight(systemInDarkMode: Boolean): Boolean = when (this) {
        System -> !systemInDarkMode
        Dark -> false
        Light -> true
    }

    companion object {
        val DEFAULT = Dark

        /** Unknown or missing values fall back to [DEFAULT], so a stored value from a future version
         * never crashes an older one. */
        fun fromStorageKey(key: String?): ThemeMode = entries.firstOrNull { it.storageKey == key } ?: DEFAULT
    }
}

/** Where the theme choice is kept. An interface so [ThemePreferences] can be tested without Android. */
interface ThemeModeStore {
    fun read(): String?
    fun write(value: String)
}

/**
 * The theme choice. A display preference, not training data, so it lives in SharedPreferences
 * (`display.xml`) rather than Room: it needs no schema change, it is readable before the database is
 * opened (MainActivity applies it before the first frame, even on the "database is newer" screen), and
 * "Reset app" leaves it alone.
 */
class ThemePreferences(private val store: ThemeModeStore) {
    constructor(context: Context) : this(SharedPreferencesThemeModeStore(context))

    private val _mode = MutableStateFlow(ThemeMode.fromStorageKey(store.read()))
    val mode: StateFlow<ThemeMode> = _mode.asStateFlow()

    fun setMode(mode: ThemeMode) {
        if (_mode.value == mode) return
        store.write(mode.storageKey)
        _mode.value = mode
    }

    companion object {
        /** The saved mode, read straight from [context] without `applicationContext`, which is
         * still null in `Application.attachBaseContext` (where the crash reporter picks its theme). */
        fun readStoredMode(context: Context): ThemeMode =
            ThemeMode.fromStorageKey(
                context.getSharedPreferences(SharedPreferencesThemeModeStore.PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(SharedPreferencesThemeModeStore.KEY_THEME_MODE, null),
            )
    }
}

private class SharedPreferencesThemeModeStore(context: Context) : ThemeModeStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun read(): String? = prefs.getString(KEY_THEME_MODE, null)

    override fun write(value: String) {
        prefs.edit().putString(KEY_THEME_MODE, value).apply()
    }

    companion object {
        const val PREFS_NAME = "display"
        const val KEY_THEME_MODE = "theme_mode"
    }
}
