package com.fitviet.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** r2-motion-polish — the custom exercise form's movement suggestions and the stored v30 fields. */
class CustomMotionRulesTest {

    private val equipmentChips = listOf("Không thiết bị", "Tạ đơn", "Tạ đòn", "Máy tập", "Máy cáp", "Dây kháng lực", "Tạ ấm")

    @Test
    fun `every muscle group and equipment gets a suggestion that is also the first of its list`() {
        for (group in MuscleGroup.entries) for (eq in equipmentChips) for (type in MovementType.entries) {
            val list = CustomMotionRules.suggestions(group, eq, type)
            assertTrue("$group/$eq/$type", list.isNotEmpty() && list.size <= 3)
            assertEquals(list.distinct(), list)
            assertEquals(list.first(), CustomMotionRules.suggest(group, eq, type))
        }
    }

    @Test
    fun `typical gym setups get the obvious movement`() {
        assertEquals(CustomMotion.BENCH_PRESS, CustomMotionRules.suggest(MuscleGroup.CHEST, "Tạ đòn"))
        assertEquals(CustomMotion.PUSH_UP, CustomMotionRules.suggest(MuscleGroup.CHEST, "Không thiết bị"))
        assertEquals(CustomMotion.CHEST_PRESS, CustomMotionRules.suggest(MuscleGroup.CHEST, "Máy tập"))
        assertEquals(CustomMotion.CHEST_FLY, CustomMotionRules.suggest(MuscleGroup.CHEST, "Máy cáp"))
        assertEquals(CustomMotion.CHEST_FLY, CustomMotionRules.suggest(MuscleGroup.CHEST, "Tạ đơn", MovementType.ISOLATION))
        assertEquals(CustomMotion.PULL_UP, CustomMotionRules.suggest(MuscleGroup.BACK, "Không thiết bị"))
        assertEquals(CustomMotion.PULLDOWN, CustomMotionRules.suggest(MuscleGroup.BACK, "Máy cáp"))
        assertEquals(CustomMotion.ROW, CustomMotionRules.suggest(MuscleGroup.BACK, "Tạ đơn"))
        assertEquals(CustomMotion.SQUAT, CustomMotionRules.suggest(MuscleGroup.LEGS, "Tạ đòn"))
        assertEquals(CustomMotion.LEG_EXTENSION, CustomMotionRules.suggest(MuscleGroup.LEGS, "Máy tập", MovementType.ISOLATION))
        assertEquals(CustomMotion.HIP_THRUST, CustomMotionRules.suggest(MuscleGroup.GLUTEUS, "Tạ đòn"))
        assertEquals(CustomMotion.GLUTE_KICKBACK, CustomMotionRules.suggest(MuscleGroup.GLUTEUS, "Máy cáp"))
        assertEquals(CustomMotion.SHOULDER_PRESS, CustomMotionRules.suggest(MuscleGroup.DELTOIDS, "Tạ đơn"))
        assertEquals(CustomMotion.LATERAL_RAISE, CustomMotionRules.suggest(MuscleGroup.DELTOIDS, "Tạ đơn", MovementType.ISOLATION))
        assertEquals(CustomMotion.BICEPS_CURL, CustomMotionRules.suggest(MuscleGroup.BICEPS, "Máy cáp"))
        assertEquals(CustomMotion.TRICEPS_EXTENSION, CustomMotionRules.suggest(MuscleGroup.TRICEPS, "Máy cáp"))
        assertEquals(CustomMotion.DIP, CustomMotionRules.suggest(MuscleGroup.TRICEPS, "Không thiết bị"))
        assertEquals(CustomMotion.WRIST_CURL, CustomMotionRules.suggest(MuscleGroup.FOREARM, "Tạ đơn"))
        assertEquals(CustomMotion.CRUNCH, CustomMotionRules.suggest(MuscleGroup.ABS, "Không thiết bị"))
        assertEquals(CustomMotion.HINGE, CustomMotionRules.suggest(MuscleGroup.FUNCTIONAL, "Tạ ấm"))
        assertEquals(CustomMotion.CARDIO, CustomMotionRules.suggest(MuscleGroup.CARDIO, "Không thiết bị"))
        assertEquals(CustomMotion.STRETCH, CustomMotionRules.suggest(MuscleGroup.STRETCHING, "Không thiết bị"))
    }

    @Test
    fun `suggestions fit the muscle group`() {
        // Every suggestion's pattern family makes sense for the group it is offered for.
        val pushPull = setOf(PatternFamily.PUSH, PatternFamily.PULL, PatternFamily.ISOLATION)
        for (eq in equipmentChips) {
            assertTrue(CustomMotionRules.suggestions(MuscleGroup.CHEST, eq).all { it.group == CustomMotionGroup.PUSH })
            assertTrue(CustomMotionRules.suggestions(MuscleGroup.ABS, eq).all { it.group == CustomMotionGroup.CORE })
            assertTrue(CustomMotionRules.suggestions(MuscleGroup.LEGS, eq).all { it.group == CustomMotionGroup.LEGS })
            assertTrue(CustomMotionRules.suggestions(MuscleGroup.BACK, eq).all { it.pattern.family in pushPull || it == CustomMotion.HINGE })
        }
    }

    @Test
    fun `equipment chips map to implement codes`() {
        assertEquals(EquipmentType.BODYWEIGHT, CustomMotionRules.equipmentType("Không thiết bị"))
        assertEquals(EquipmentType.DUMBBELL, CustomMotionRules.equipmentType("Tạ đơn"))
        assertEquals(EquipmentType.BARBELL, CustomMotionRules.equipmentType("Tạ đòn"))
        assertEquals(EquipmentType.MACHINE, CustomMotionRules.equipmentType("Máy tập"))
        assertEquals(EquipmentType.CABLE, CustomMotionRules.equipmentType("Máy cáp"))
        assertEquals(EquipmentType.BAND, CustomMotionRules.equipmentType("Dây kháng lực"))
        assertEquals(EquipmentType.KETTLEBELL, CustomMotionRules.equipmentType("Tạ ấm"))
        assertEquals(EquipmentType.BODYWEIGHT, CustomMotionRules.equipmentType("Máy chèo thuyền của tôi"))
    }

    @Test
    fun `the stored fields record pattern, position and supports and read back`() {
        val e = CustomExerciseRules.toEntity(CustomExerciseInput(name = "Đẩy ngực ghế phẳng", muscleGroup = MuscleGroup.CHEST, equipment = "Tạ đòn", motion = CustomMotion.BENCH_PRESS))
        assertEquals("HORIZONTAL_PUSH", e.movementPattern)
        assertEquals("SUPINE", e.bodyPosition)
        assertEquals(listOf("BARBELL", "BENCH"), e.equipmentCodes)
        assertEquals("BILATERAL", e.laterality)
        assertEquals(CustomMotion.BENCH_PRESS, CustomExerciseRules.toInput(e).motion)
    }

    @Test
    fun `no choice stores no pattern and reads back as none`() {
        val e = CustomExerciseRules.toEntity(CustomExerciseInput(name = "Máy lạ", muscleGroup = MuscleGroup.BACK, equipment = "Máy tập"))
        assertEquals("", e.movementPattern)
        assertEquals("", e.bodyPosition)
        assertEquals(listOf("MACHINE"), e.equipmentCodes)
        assertNull(CustomExerciseRules.toInput(e).motion)
    }

    @Test
    fun `within one implement no two motions share a stored pattern and position`() {
        for (implement in equipmentChips.map(CustomMotionRules::equipmentType)) {
            val keys = CustomMotion.entries.map { it.pattern to CustomMotionRules.setup(it, implement).position }
            assertEquals("$implement: ${keys.groupBy { it }.filter { it.value.size > 1 }.keys}", keys.size, keys.toSet().size)
        }
    }

    @Test
    fun `stand-in implements only change the drawing`() {
        val codes = CustomMotionRules.equipmentCodes(CustomMotion.HIP_THRUST, "Tạ ấm")
        assertEquals(listOf("KETTLEBELL"), codes)
        assertEquals(listOf("DUMBBELL"), CustomMotionRules.lookOf("HINGE", "SUPINE", codes)!!.equipmentCodes)
    }
}
