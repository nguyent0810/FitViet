package com.fitviet.app.data.preferences

import android.content.Context
import androidx.core.content.edit
import com.fitviet.app.domain.PlateCalculator

/** Small workout-player preferences kept outside Room: the bar weight used by the plate calculator
 * and the warm-up ramp (P1-4), plus (W2-G) the user's own bars, the plates their gym has and
 * whether RPE is logged. */
class WorkoutPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var barWeightKg: Double
        get() = prefs.getFloat(KEY_BAR_KG, PlateCalculator.DEFAULT_BAR_KG.toFloat()).toDouble()
            .takeIf { it in PlateCalculator.MIN_BAR_KG..PlateCalculator.MAX_BAR_KG } ?: PlateCalculator.DEFAULT_BAR_KG
        set(value) {
            prefs.edit { putFloat(KEY_BAR_KG, value.toFloat()) }
        }

    /** Bars the user added (a Smith machine, a hex bar…), lightest first. */
    var customBarsKg: List<Double>
        get() = WorkoutPreferenceCodec.decodeWeights(prefs.getString(KEY_CUSTOM_BARS, null))
            .filter { it in PlateCalculator.MIN_BAR_KG..PlateCalculator.MAX_BAR_KG }
        set(value) {
            prefs.edit { putString(KEY_CUSTOM_BARS, WorkoutPreferenceCodec.encodeWeights(value)) }
        }

    /** Plates the user's gym has; every standard plate when never set. */
    var availablePlatesKg: List<Double>
        get() = WorkoutPreferenceCodec.decodeWeights(prefs.getString(KEY_PLATES, null))
            .filter { it in PlateCalculator.SELECTABLE_PLATES_KG }
            .ifEmpty { PlateCalculator.STANDARD_PLATES_KG }
        set(value) {
            prefs.edit { putString(KEY_PLATES, WorkoutPreferenceCodec.encodeWeights(value)) }
        }

    /** W2-G — show the RPE picker on the active set. Off by default. */
    var rpeEnabled: Boolean
        get() = prefs.getBoolean(KEY_RPE, false)
        set(value) {
            prefs.edit { putBoolean(KEY_RPE, value) }
        }

    private companion object {
        const val PREFS_NAME = "workout_player"
        const val KEY_BAR_KG = "bar_weight_kg"
        const val KEY_CUSTOM_BARS = "custom_bars_kg"
        const val KEY_PLATES = "available_plates_kg"
        const val KEY_RPE = "rpe_enabled"
    }
}

/** Plain-text list of weights ("7.5,12"), kept apart from [WorkoutPreferences] so it is unit-tested. */
object WorkoutPreferenceCodec {
    private const val MAX_ITEMS = 12

    fun encodeWeights(weights: List<Double>): String =
        weights.filter { it >= 0.0 }.distinct().sorted().take(MAX_ITEMS).joinToString(",") { it.toString() }

    fun decodeWeights(stored: String?): List<Double> =
        stored.orEmpty().split(',').mapNotNull { it.trim().toDoubleOrNull() }.filter { !it.isNaN() && it >= 0.0 }.distinct().sorted()
}
