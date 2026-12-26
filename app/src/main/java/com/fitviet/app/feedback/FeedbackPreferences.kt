package com.fitviet.app.feedback

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * W2-F — Settings › Phản hồi. Kept in SharedPreferences (no schema change, R2 plan §4.1).
 * Haptics are on by default (system "touch feedback" still has the last word); sounds are off by
 * default (owner decision: "less is more", R2 plan Q15).
 *
 * One instance per process ([get]) so every screen sees a switch flip immediately.
 */
class FeedbackPreferences private constructor(private val prefs: SharedPreferences) {
    private val _hapticsEnabled = MutableStateFlow(prefs.getBoolean(KEY_HAPTICS, DEFAULT_HAPTICS))
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _soundsEnabled = MutableStateFlow(prefs.getBoolean(KEY_SOUNDS, DEFAULT_SOUNDS))
    val soundsEnabled: StateFlow<Boolean> = _soundsEnabled.asStateFlow()

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_HAPTICS, enabled) }
        _hapticsEnabled.value = enabled
    }

    fun setSoundsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SOUNDS, enabled) }
        _soundsEnabled.value = enabled
    }

    companion object {
        const val PREFS_NAME = "feedback"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_SOUNDS = "sounds_enabled"
        const val DEFAULT_HAPTICS = true
        const val DEFAULT_SOUNDS = false

        @Volatile private var instance: FeedbackPreferences? = null

        fun get(context: Context): FeedbackPreferences =
            instance ?: synchronized(this) {
                instance ?: FeedbackPreferences(
                    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
                ).also { instance = it }
            }
    }
}
