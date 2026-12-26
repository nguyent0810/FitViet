package com.fitviet.app.workoutlive

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * W1-B — the last published [WorkoutLiveState], kept in plain preferences so the notification
 * actions and the rest alarm can still act on it after the process was killed (no ViewModel left).
 * Written synchronously with `commit()`: a receiver may be the only thing running and the process
 * can go away right after it returns.
 */
class WorkoutLiveStore(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun save(state: WorkoutLiveState) {
        prefs.edit(commit = true) {
            clear()
            putString(KEY_KIND, if (state is WorkoutLiveState.Resting) KIND_RESTING else KIND_WORKING)
            putString(KEY_TITLE, state.sessionTitle)
            putInt(KEY_DONE, state.doneSets)
            putInt(KEY_TOTAL, state.totalSets)
            putString(KEY_SEGMENTS, state.blockSetCounts.joinToString(","))
            putLong(KEY_START, state.sessionStartElapsedMillis)
            val set = when (state) {
                is WorkoutLiveState.Working -> state.current
                is WorkoutLiveState.Resting -> {
                    putLong(KEY_REST_END, state.restEndsAtElapsedMillis)
                    putInt(KEY_REST_TOTAL, state.restTotalSeconds)
                    putBoolean(KEY_SUPERSET_REST, state.isSupersetRest)
                    state.next
                }
            }
            if (set != null) {
                putString(KEY_SET_NAME_VI, set.exerciseNameVi)
                putString(KEY_SET_NAME_EN, set.exerciseNameEn)
                putInt(KEY_SET_NUMBER, set.setNumber)
                putInt(KEY_SET_COUNT, set.setCount)
                putString(KEY_SET_WEIGHT, set.weightKg.toString())
                putInt(KEY_SET_REPS, set.reps)
                putBoolean(KEY_SET_WARMUP, set.isWarmup)
                putBoolean(KEY_SET_DROP, set.isDrop)
                putBoolean(KEY_SET_ROUND, set.isSupersetRound)
            }
        }
    }

    fun load(): WorkoutLiveState? = runCatching {
        val kind = prefs.getString(KEY_KIND, null) ?: return null
        val title = prefs.getString(KEY_TITLE, null).orEmpty()
        val done = prefs.getInt(KEY_DONE, 0)
        val total = prefs.getInt(KEY_TOTAL, 0)
        val segments = prefs.getString(KEY_SEGMENTS, null).orEmpty().split(',').mapNotNull { it.toIntOrNull() }
        val start = prefs.getLong(KEY_START, 0L)
        val set = prefs.getString(KEY_SET_NAME_VI, null)?.let { nameVi ->
            LiveSetInfo(
                exerciseNameVi = nameVi,
                exerciseNameEn = prefs.getString(KEY_SET_NAME_EN, null).orEmpty(),
                setNumber = prefs.getInt(KEY_SET_NUMBER, 1),
                setCount = prefs.getInt(KEY_SET_COUNT, 1),
                weightKg = prefs.getString(KEY_SET_WEIGHT, null)?.toDoubleOrNull() ?: 0.0,
                reps = prefs.getInt(KEY_SET_REPS, 0),
                isWarmup = prefs.getBoolean(KEY_SET_WARMUP, false),
                isDrop = prefs.getBoolean(KEY_SET_DROP, false),
                isSupersetRound = prefs.getBoolean(KEY_SET_ROUND, false),
            )
        }
        if (kind == KIND_RESTING) {
            WorkoutLiveState.Resting(
                sessionTitle = title,
                doneSets = done,
                totalSets = total,
                blockSetCounts = segments,
                sessionStartElapsedMillis = start,
                restEndsAtElapsedMillis = prefs.getLong(KEY_REST_END, 0L),
                restTotalSeconds = prefs.getInt(KEY_REST_TOTAL, 0),
                next = set,
                isSupersetRest = prefs.getBoolean(KEY_SUPERSET_REST, false),
            )
        } else {
            WorkoutLiveState.Working(title, done, total, segments, start, set)
        }
    }.getOrNull()

    fun clear() {
        prefs.edit(commit = true) { clear() }
    }

    private companion object {
        const val FILE = "workout_live"
        const val KEY_KIND = "kind"
        const val KIND_WORKING = "working"
        const val KIND_RESTING = "resting"
        const val KEY_TITLE = "title"
        const val KEY_DONE = "done"
        const val KEY_TOTAL = "total"
        const val KEY_SEGMENTS = "segments"
        const val KEY_START = "start"
        const val KEY_REST_END = "rest_end"
        const val KEY_REST_TOTAL = "rest_total"
        const val KEY_SUPERSET_REST = "superset_rest"
        const val KEY_SET_NAME_VI = "set_name_vi"
        const val KEY_SET_NAME_EN = "set_name_en"
        const val KEY_SET_NUMBER = "set_number"
        const val KEY_SET_COUNT = "set_count"
        const val KEY_SET_WEIGHT = "set_weight"
        const val KEY_SET_REPS = "set_reps"
        const val KEY_SET_WARMUP = "set_warmup"
        const val KEY_SET_DROP = "set_drop"
        const val KEY_SET_ROUND = "set_round"
    }
}
