package com.fitviet.app.data.preferences

import android.content.Context
import com.fitviet.app.domain.PlateCalculator

/** Small workout-player preferences kept outside Room (no schema change): the bar weight used by
 * the plate calculator and the warm-up ramp (P1-4). */
class WorkoutPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var barWeightKg: Double
        get() = prefs.getFloat(KEY_BAR_KG, PlateCalculator.DEFAULT_BAR_KG.toFloat()).toDouble()
            .takeIf { it in PlateCalculator.BAR_OPTIONS_KG } ?: PlateCalculator.DEFAULT_BAR_KG
        set(value) {
            prefs.edit().putFloat(KEY_BAR_KG, value.toFloat()).apply()
        }

    private companion object {
        const val PREFS_NAME = "workout_player"
        const val KEY_BAR_KG = "bar_weight_kg"
    }
}
