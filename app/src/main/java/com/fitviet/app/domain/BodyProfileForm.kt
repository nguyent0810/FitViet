package com.fitviet.app.domain

import com.fitviet.app.domain.NutritionTargetsCalculator.MAX_AGE
import com.fitviet.app.domain.NutritionTargetsCalculator.MAX_HEIGHT_CM
import com.fitviet.app.domain.NutritionTargetsCalculator.MAX_WEIGHT_KG
import com.fitviet.app.domain.NutritionTargetsCalculator.MIN_AGE
import com.fitviet.app.domain.NutritionTargetsCalculator.MIN_HEIGHT_CM
import com.fitviet.app.domain.NutritionTargetsCalculator.MIN_WEIGHT_KG

/**
 * P0-4 — what the body-profile sheet is editing: text fields stay text until saved, so a half-typed
 * number never gets rounded or rejected mid-edit. [toProfile] is the single validation rule (also
 * used to enable the save button and to preview the targets live).
 */
data class BodyProfileForm(
    val sex: BiologicalSex? = null,
    val birthYear: String = "",
    val heightCm: String = "",
    val weightKg: String = "",
    val activityLevel: ActivityLevel? = null,
    val goal: NutritionGoal = NutritionGoal.MAINTAIN,
) {
    /** The profile, or null while anything is missing or outside the accepted ranges (age
     * [MIN_AGE]..[MAX_AGE] in [currentYear], height and weight within the calculator's ranges). */
    fun toProfile(currentYear: Int): BodyProfile? {
        val sex = sex ?: return null
        val activity = activityLevel ?: return null
        val year = birthYear.trim().toIntOrNull() ?: return null
        if (currentYear - year !in MIN_AGE..MAX_AGE) return null
        val height = heightCm.toDecimalOrNull()?.takeIf { it in MIN_HEIGHT_CM..MAX_HEIGHT_CM } ?: return null
        val weight = weightKg.toDecimalOrNull()?.takeIf { it in MIN_WEIGHT_KG..MAX_WEIGHT_KG } ?: return null
        return BodyProfile(sex, year, height, weight, activity, goal)
    }

    companion object {
        /** A form prefilled from what is already stored; [weightKg] is the latest measurement. */
        fun from(
            sex: BiologicalSex?,
            birthYear: Int?,
            heightCm: Double?,
            weightKg: Double?,
            activityLevel: ActivityLevel?,
            goal: NutritionGoal,
        ) = BodyProfileForm(
            sex = sex,
            birthYear = birthYear?.toString().orEmpty(),
            heightCm = heightCm?.let(::formatPlain).orEmpty(),
            weightKg = weightKg?.let(::formatPlain).orEmpty(),
            activityLevel = activityLevel,
            goal = goal,
        )

        // "175" rather than "175.0", "72.5" as is — the user edits this text directly.
        private fun formatPlain(value: Double): String =
            if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
    }
}

/** Accepts both "72.5" and the Vietnamese-typed "72,5". */
private fun String.toDecimalOrNull(): Double? = trim().replace(',', '.').toDoubleOrNull()
