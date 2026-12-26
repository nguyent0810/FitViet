package com.fitviet.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionTargetsCalculatorTest {

    @Test
    fun `cut kcal target uses the cut multiplier`() {
        assertEquals(1820, NutritionTargetsCalculator.defaultKcalTarget(70.0, NutritionGoal.CUT))
    }

    @Test
    fun `maintain kcal target uses the maintain multiplier`() {
        assertEquals(2100, NutritionTargetsCalculator.defaultKcalTarget(70.0, NutritionGoal.MAINTAIN))
    }

    @Test
    fun `bulk kcal target uses the bulk multiplier`() {
        assertEquals(2380, NutritionTargetsCalculator.defaultKcalTarget(70.0, NutritionGoal.BULK))
    }

    @Test
    fun `protein target is a flat 2g per kg regardless of goal`() {
        assertEquals(140, NutritionTargetsCalculator.defaultProteinTargetG(70.0))
        assertEquals(120, NutritionTargetsCalculator.defaultProteinTargetG(60.0))
    }

    @Test
    fun `stored goal name parses to the matching enum value`() {
        assertEquals(NutritionGoal.BULK, NutritionGoal.fromStored("BULK"))
        assertEquals(NutritionGoal.CUT, NutritionGoal.fromStored("CUT"))
        assertEquals(NutritionGoal.MAINTAIN, NutritionGoal.fromStored("MAINTAIN"))
    }

    @Test
    fun `unrecognized or missing stored value defaults to maintain`() {
        assertEquals(NutritionGoal.MAINTAIN, NutritionGoal.fromStored(null))
        assertEquals(NutritionGoal.MAINTAIN, NutritionGoal.fromStored(""))
        assertEquals(NutritionGoal.MAINTAIN, NutritionGoal.fromStored("STRENGTH"))
    }

    // ---- Mifflin–St Jeor personalised targets (P0-4): five sample profiles, worked by hand ----

    private fun profile(
        sex: BiologicalSex,
        birthYear: Int,
        heightCm: Double,
        weightKg: Double,
        activity: ActivityLevel,
        goal: NutritionGoal,
    ) = BodyProfile(sex, birthYear, heightCm, weightKg, activity, goal)

    @Test
    fun `bmr follows the Mifflin-St Jeor constants for each sex`() {
        assertEquals(1648.75, NutritionTargetsCalculator.bmr(BiologicalSex.MALE, 30, 175.0, 70.0), 1e-9)
        assertEquals(1264.0, NutritionTargetsCalculator.bmr(BiologicalSex.FEMALE, 25, 160.0, 55.0), 1e-9)
    }

    @Test
    fun `profile 1 - man, 30, moderately active, maintaining`() {
        // BMR 1648.75 x 1.55 = 2555.6 kcal; protein 1.6 g/kg; fat 25 % of kcal; carbs the rest.
        val targets = NutritionTargetsCalculator.targetsFor(
            profile(BiologicalSex.MALE, 1996, 175.0, 70.0, ActivityLevel.MODERATE, NutritionGoal.MAINTAIN),
            currentYear = 2026,
        )
        assertEquals(NutritionTargets(kcal = 2556, proteinG = 112, carbG = 367, fatG = 71), targets)
    }

    @Test
    fun `profile 2 - woman, 25, lightly active, cutting`() {
        // BMR 1264 x 1.375 = 1738, minus 20 % = 1390.4; protein 2.2 g/kg.
        val targets = NutritionTargetsCalculator.targetsFor(
            profile(BiologicalSex.FEMALE, 2001, 160.0, 55.0, ActivityLevel.LIGHT, NutritionGoal.CUT),
            currentYear = 2026,
        )
        assertEquals(NutritionTargets(kcal = 1390, proteinG = 121, carbG = 139, fatG = 39), targets)
    }

    @Test
    fun `profile 3 - man, 22, active, bulking`() {
        // BMR 1770 x 1.725 = 3053.25, plus 10 % = 3358.6; protein 2.0 g/kg.
        val targets = NutritionTargetsCalculator.targetsFor(
            profile(BiologicalSex.MALE, 2004, 180.0, 75.0, ActivityLevel.ACTIVE, NutritionGoal.BULK),
            currentYear = 2026,
        )
        assertEquals(NutritionTargets(kcal = 3359, proteinG = 150, carbG = 481, fatG = 93), targets)
    }

    @Test
    fun `profile 4 - woman, 55, sedentary, cutting is floored at the minimum kcal`() {
        // BMR 1212.75 x 1.2 = 1455.3, minus 20 % = 1164 -> raised to the 1200 kcal floor.
        val targets = NutritionTargetsCalculator.targetsFor(
            profile(BiologicalSex.FEMALE, 1971, 155.0, 68.0, ActivityLevel.SEDENTARY, NutritionGoal.CUT),
            currentYear = 2026,
        )
        assertEquals(NutritionTargets(kcal = 1200, proteinG = 150, carbG = 76, fatG = 33), targets)
    }

    @Test
    fun `profile 5 - man, 45, very active, maintaining`() {
        // BMR 1742.5 x 1.9 = 3310.75.
        val targets = NutritionTargetsCalculator.targetsFor(
            profile(BiologicalSex.MALE, 1981, 170.0, 90.0, ActivityLevel.VERY_ACTIVE, NutritionGoal.MAINTAIN),
            currentYear = 2026,
        )
        assertEquals(NutritionTargets(kcal = 3311, proteinG = 144, carbG = 477, fatG = 92), targets)
    }

    @Test
    fun `out-of-range inputs are clamped instead of producing absurd targets`() {
        val future = NutritionTargetsCalculator.targetsFor(
            profile(BiologicalSex.MALE, 2030, 175.0, 70.0, ActivityLevel.MODERATE, NutritionGoal.MAINTAIN),
            currentYear = 2026,
        )
        val minimumAge = NutritionTargetsCalculator.targetsFor(
            profile(BiologicalSex.MALE, 2026 - NutritionTargetsCalculator.MIN_AGE, 175.0, 70.0, ActivityLevel.MODERATE, NutritionGoal.MAINTAIN),
            currentYear = 2026,
        )
        assertEquals(minimumAge, future)
        assertTrue(future.kcal >= NutritionTargetsCalculator.MIN_KCAL)
    }

    @Test
    fun `stored sex and activity names parse, unknown values give null`() {
        assertEquals(BiologicalSex.FEMALE, BiologicalSex.fromStored("FEMALE"))
        assertEquals(null, BiologicalSex.fromStored(null))
        assertEquals(ActivityLevel.ACTIVE, ActivityLevel.fromStored("ACTIVE"))
        assertEquals(null, ActivityLevel.fromStored("ATHLETE"))
    }

    // ---- W1-F "Tăng cân" ----

    @Test
    fun `weight gain swaps the lean bulk surplus for a larger one`() {
        // A thin man: 21, 170 cm, 52 kg, lightly active. BMR 10*52 + 6.25*170 - 5*21 + 5 = 1482.5,
        // TDEE x 1.375 = 2038.4 kcal.
        val thin = profile(BiologicalSex.MALE, 2005, 170.0, 52.0, ActivityLevel.LIGHT, NutritionGoal.BULK)
        val leanBulk = NutritionTargetsCalculator.targetsFor(thin, currentYear = 2026)
        val gain = NutritionTargetsCalculator.targetsFor(thin, currentYear = 2026, weightGain = true)
        assertEquals(2242, leanBulk.kcal) // x 1.10
        assertEquals(2344, gain.kcal) // x 1.15
        assertEquals(leanBulk.proteinG, gain.proteinG)
        assertTrue(gain.carbG > leanBulk.carbG)
    }

    @Test
    fun `weight gain is ignored unless the goal is bulk`() {
        for (goal in listOf(NutritionGoal.CUT, NutritionGoal.MAINTAIN)) {
            val p = profile(BiologicalSex.FEMALE, 2000, 158.0, 45.0, ActivityLevel.MODERATE, goal)
            assertEquals(
                NutritionTargetsCalculator.targetsFor(p, currentYear = 2026),
                NutritionTargetsCalculator.targetsFor(p, currentYear = 2026, weightGain = true),
            )
        }
    }

    @Test
    fun `goal factors are a 20 percent deficit, maintenance, a 10 and a 15 percent surplus`() {
        assertEquals(0.80, NutritionTargetsCalculator.goalFactor(NutritionGoal.CUT), 1e-9)
        assertEquals(1.00, NutritionTargetsCalculator.goalFactor(NutritionGoal.MAINTAIN), 1e-9)
        assertEquals(1.10, NutritionTargetsCalculator.goalFactor(NutritionGoal.BULK), 1e-9)
        assertEquals(1.15, NutritionTargetsCalculator.goalFactor(NutritionGoal.BULK, weightGain = true), 1e-9)
        assertEquals(0.80, NutritionTargetsCalculator.goalFactor(NutritionGoal.CUT, weightGain = true), 1e-9)
    }

    @Test
    fun `weight gain default kcal target without a body profile is higher than bulk`() {
        assertEquals(2590, NutritionTargetsCalculator.defaultKcalTarget(70.0, NutritionGoal.BULK, weightGain = true))
        assertEquals(1820, NutritionTargetsCalculator.defaultKcalTarget(70.0, NutritionGoal.CUT, weightGain = true))
    }
}
