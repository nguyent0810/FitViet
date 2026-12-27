package com.fitviet.app.ui.exercise

import com.fitviet.app.domain.CustomExerciseInput
import com.fitviet.app.domain.CustomExerciseRules
import com.fitviet.app.domain.CustomMotion
import com.fitviet.app.domain.CustomMotionRules
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.exercise.motion.JointLimits
import com.fitviet.app.ui.exercise.motion.MotionClip
import com.fitviet.app.ui.exercise.motion.MotionDerivation
import com.fitviet.app.ui.exercise.motion.MotionPatterns
import com.fitviet.app.ui.exercise.motion.MotionRow
import com.fitviet.app.ui.exercise.motion.MotionTestData
import com.fitviet.app.ui.exercise.motion.PoseSolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * r2-motion-polish — every "Kiểu chuyển động" choice of the custom exercise form, with every equipment
 * chip, saves a row that animates through the production path (entity → derivable → row → request →
 * spec) and stays valid on every sampled frame; the choice reads back unchanged from the stored row.
 */
class CustomMotionAnimationTest {

    private fun saved(motion: CustomMotion, equipment: String) = CustomExerciseRules.toEntity(
        CustomExerciseInput(name = "Bài riêng", muscleGroup = MuscleGroup.CHEST, equipment = equipment, motion = motion),
    ).copy(uuid = "11111111-2222-3333-4444-555555555555", updatedAt = 7L)

    @Test
    fun `every motion animates with every equipment chip`() {
        val problems = ArrayList<String>()
        for (motion in CustomMotion.entries) for (equipment in CUSTOM_EXERCISE_EQUIPMENT) {
            val e = saved(motion, equipment)
            val row = MotionRow.of(ExerciseMotion.derivable(e))
            val req = row?.let { MotionDerivation.resolve(it, MotionTestData.library.entries) }
            val spec = req?.let { runCatching { MotionPatterns.build(it) }.getOrNull() }
            if (spec == null) {
                problems += "$motion / $equipment: no animation (${row?.key})"
                continue
            }
            val clip = MotionClip(spec)
            for (i in 0 until 12) {
                val pose = clip.poseAt(clip.cycleSeconds * i / 12)
                val v = JointLimits.violations(pose, PoseSolver.solve(pose, spec.equipment))
                if (v.isNotEmpty()) {
                    problems += "$motion / $equipment: ${v.joinToString()}"
                    break
                }
            }
        }
        assertTrue("${problems.size} problems:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun `the choice reads back from the stored row`() {
        for (motion in CustomMotion.entries) for (equipment in CUSTOM_EXERCISE_EQUIPMENT) {
            val e = saved(motion, equipment)
            assertEquals("$motion / $equipment", motion, CustomExerciseRules.toInput(e).motion)
        }
    }

    @Test
    fun `the look-alike words pick the matching template variant`() {
        val variant = { motion: CustomMotion, equipment: String ->
            val row = MotionRow.of(ExerciseMotion.derivable(saved(motion, equipment)))!!
            MotionDerivation.resolve(row, MotionTestData.library.entries)!!.variant
        }
        assertEquals("pushdown", variant(CustomMotion.TRICEPS_EXTENSION, "Máy cáp"))
        assertEquals("overhead_ext", variant(CustomMotion.TRICEPS_EXTENSION, "Tạ đơn"))
        assertTrue(CustomMotionRules.lookOf("", "", emptyList()) == null)
    }
}
