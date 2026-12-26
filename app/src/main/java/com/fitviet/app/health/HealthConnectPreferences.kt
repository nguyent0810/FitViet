package com.fitviet.app.health

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What [HealthConnectSync] persists between runs. Interface so the sync logic is tested without
 * SharedPreferences. */
interface HealthSyncState {
    val enabled: StateFlow<Boolean>

    fun setEnabled(enabled: Boolean)

    /** Highest `updatedAt` of a session already written; only newer rows are (re)written. */
    var sessionWatermark: Long

    /** Same for measurements. */
    var measurementWatermark: Long

    /** Forget everything (switch turned off, or "Reset app data"). */
    fun clear()
}

/**
 * SharedPreferences `health_connect.xml` (not Room: it describes this device's link to Health
 * Connect, which a restored backup from another phone must not claim). Off by default.
 */
class HealthConnectPreferences(context: Context) : HealthSyncState {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val _enabled = MutableStateFlow(prefs.getBoolean(KEY_ENABLED, false))
    override val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    override fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
        _enabled.value = enabled
    }

    override var sessionWatermark: Long
        get() = prefs.getLong(KEY_SESSION_WATERMARK, 0L)
        set(value) = prefs.edit().putLong(KEY_SESSION_WATERMARK, value).apply()

    override var measurementWatermark: Long
        get() = prefs.getLong(KEY_MEASUREMENT_WATERMARK, 0L)
        set(value) = prefs.edit().putLong(KEY_MEASUREMENT_WATERMARK, value).apply()

    override fun clear() {
        prefs.edit().clear().apply()
        _enabled.value = false
    }

    private companion object {
        const val FILE = "health_connect"
        const val KEY_ENABLED = "enabled"
        const val KEY_SESSION_WATERMARK = "session_watermark"
        const val KEY_MEASUREMENT_WATERMARK = "measurement_watermark"
    }
}
