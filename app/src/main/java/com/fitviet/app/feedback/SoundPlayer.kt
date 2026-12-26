package com.fitviet.app.feedback

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.util.Log
import androidx.annotation.RawRes
import com.fitviet.app.R

/** W2-F — the few moments that may make a sound (only when the user turns sounds on). */
enum class SoundEvent(@param:RawRes val rawRes: Int) {
    /** Personal record, streak milestone, badge unlocked. */
    Celebrate(R.raw.fv_sfx_celebrate),

    /** Workout finished. */
    Complete(R.raw.fv_sfx_complete),
}

/** Pure gate, unit-tested: the app switch must be on and the phone must be in normal ringer mode
 * (silent and vibrate-only both mean "no sound from apps"). */
object SoundGate {
    fun shouldPlay(soundsEnabled: Boolean, ringerMode: Int): Boolean =
        soundsEnabled && ringerMode == AudioManager.RINGER_MODE_NORMAL
}

/**
 * W2-F — short UI sounds through [SoundPool] on the sonification stream. Sounds are synthesized for
 * FitViet (see assets/credits), each well under 60 KB. Off by default; the pool is only created the
 * first time a sound is actually allowed to play, so users who never enable sounds pay nothing.
 */
class SoundPlayer private constructor(private val context: Context, private val preferences: FeedbackPreferences) {
    private var pool: SoundPool? = null
    private val loaded = mutableMapOf<SoundEvent, Int>()
    private val ready = mutableSetOf<Int>()
    private var pending: SoundEvent? = null

    fun play(event: SoundEvent) {
        val audio = context.getSystemService(AudioManager::class.java) ?: return
        if (!SoundGate.shouldPlay(preferences.soundsEnabled.value, audio.ringerMode)) return
        runCatching {
            val soundPool = pool ?: createPool().also { pool = it }
            val id = loaded.getOrPut(event) { soundPool.load(context, event.rawRes, 1) }
            if (id in ready) soundPool.play(id, VOLUME, VOLUME, 1, 0, 1f) else pending = event
        }.onFailure { Log.w(TAG, "Could not play $event", it) }
    }

    private fun createPool(): SoundPool {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        return SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attributes).build().apply {
            setOnLoadCompleteListener { soundPool, sampleId, status ->
                if (status != 0) return@setOnLoadCompleteListener
                ready += sampleId
                // The very first play of a sound waits for its load instead of being dropped.
                val waiting = pending
                if (waiting != null && loaded[waiting] == sampleId) {
                    pending = null
                    soundPool.play(sampleId, VOLUME, VOLUME, 1, 0, 1f)
                }
            }
        }
    }

    companion object {
        private const val TAG = "SoundPlayer"
        private const val VOLUME = 0.7f

        // Holds the application context only (see get()), which lives as long as the process.
        @SuppressLint("StaticFieldLeak")
        @Volatile private var instance: SoundPlayer? = null

        fun get(context: Context): SoundPlayer =
            instance ?: synchronized(this) {
                instance ?: SoundPlayer(context.applicationContext, FeedbackPreferences.get(context)).also { instance = it }
            }
    }
}
