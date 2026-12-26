package com.fitviet.app.data.preferences

import android.content.Context

/**
 * W1-F — remembers whether the user chose "Tăng cân" (gain weight) rather than "Tăng cơ" (build
 * muscle). Both store [com.fitviet.app.domain.NutritionGoal.BULK] in settings; this flag picks the
 * larger calorie surplus (see [com.fitviet.app.domain.OnboardingGoal]). Kept outside Room so the
 * schema stays at v28. Readers combine it with the stored goal: it only counts while the goal is
 * BULK.
 */
interface WeightGainStore {
    var weightGain: Boolean

    /** For tests and previews: forgets everything when the process ends. */
    class InMemory(override var weightGain: Boolean = false) : WeightGainStore
}

class GoalPreferences(context: Context) : WeightGainStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override var weightGain: Boolean
        get() = prefs.getBoolean(KEY_WEIGHT_GAIN, false)
        set(value) {
            prefs.edit().putBoolean(KEY_WEIGHT_GAIN, value).apply()
        }

    private companion object {
        const val PREFS_NAME = "goal"
        const val KEY_WEIGHT_GAIN = "weight_gain"
    }
}
