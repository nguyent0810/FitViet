package com.fitviet.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BodyProfileFormTest {

    private val complete = BodyProfileForm(
        sex = BiologicalSex.FEMALE,
        birthYear = "1995",
        heightCm = "162",
        weightKg = "54,5",
        activityLevel = ActivityLevel.LIGHT,
        goal = NutritionGoal.CUT,
    )

    @Test
    fun `a complete form becomes a profile, accepting a comma decimal`() {
        assertEquals(
            BodyProfile(BiologicalSex.FEMALE, 1995, 162.0, 54.5, ActivityLevel.LIGHT, NutritionGoal.CUT),
            complete.toProfile(currentYear = 2026),
        )
    }

    @Test
    fun `missing choices or numbers give no profile`() {
        assertNull(complete.copy(sex = null).toProfile(2026))
        assertNull(complete.copy(activityLevel = null).toProfile(2026))
        assertNull(complete.copy(birthYear = "").toProfile(2026))
        assertNull(complete.copy(heightCm = "abc").toProfile(2026))
    }

    @Test
    fun `values outside the accepted ranges give no profile`() {
        assertNull(complete.copy(birthYear = "2020").toProfile(2026)) // 6 years old
        assertNull(complete.copy(birthYear = "1900").toProfile(2026))
        assertNull(complete.copy(heightCm = "90").toProfile(2026))
        assertNull(complete.copy(weightKg = "400").toProfile(2026))
    }

    @Test
    fun `prefill writes whole numbers without a decimal part`() {
        val form = BodyProfileForm.from(BiologicalSex.MALE, 1990, 175.0, 72.5, ActivityLevel.MODERATE, NutritionGoal.BULK)
        assertEquals("175", form.heightCm)
        assertEquals("72.5", form.weightKg)
        assertEquals("1990", form.birthYear)
    }

    @Test
    fun `preview uses the weight-gain surplus only with BULK, like saving does`() {
        val bulk = complete.copy(goal = NutritionGoal.BULK)
        val profile = bulk.toProfile(2026)!!
        assertEquals(
            NutritionTargetsCalculator.targetsFor(profile, 2026, weightGain = true),
            bulk.copy(weightGain = true).previewTargets(2026),
        )
        assertEquals(NutritionTargetsCalculator.targetsFor(profile, 2026), bulk.previewTargets(2026))
        // The flag is ignored for any other goal (saving another goal clears it).
        val cut = complete.copy(weightGain = true)
        assertEquals(NutritionTargetsCalculator.targetsFor(cut.toProfile(2026)!!, 2026), cut.previewTargets(2026))
        assertNull(complete.copy(sex = null).previewTargets(2026))
    }

    @Test
    fun `weight-gain preview is the 15 percent surplus, not the 10 percent one`() {
        val bulk = complete.copy(goal = NutritionGoal.BULK)
        val lean = bulk.previewTargets(2026)!!.kcal
        val gain = bulk.copy(weightGain = true).previewTargets(2026)!!.kcal
        assertEquals(1.15 / 1.10, gain.toDouble() / lean, 0.002)
    }
}
