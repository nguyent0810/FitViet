package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ExerciseEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseLibraryTest {

    private fun exercise(
        id: Long,
        nameVi: String,
        group: MuscleGroup,
        equipment: String = "Tạ đòn",
        difficulty: ExerciseDifficulty = ExerciseDifficulty.BEGINNER,
        movement: MovementType = MovementType.COMPOUND,
        primaryMuscle: String = "Ngực",
        nameEn: String = nameVi,
    ) = ExerciseEntity(
        id = id,
        nameVi = nameVi,
        nameEn = nameEn,
        gifAsset = "",
        primaryMuscle = primaryMuscle,
        secondaryMuscles = emptyList(),
        equipment = equipment,
        instructions = emptyList(),
        suggestedSetsMin = 3,
        suggestedSetsMax = 4,
        suggestedRepsMin = 8,
        suggestedRepsMax = 12,
        suggestedRestSeconds = 90,
        muscleGroupCode = group.name,
        movementType = movement.name,
        difficultyCode = difficulty.name,
    )

    private val bench = exercise(1, "Đẩy ngực tạ đòn", MuscleGroup.CHEST, nameEn = "Bench press")
    private val dbBench = exercise(2, "Đẩy ngực tạ đơn", MuscleGroup.CHEST, equipment = "Tạ đơn + ghế", nameEn = "Dumbbell bench press")
    private val fly = exercise(3, "Ép ngực cáp", MuscleGroup.CHEST, equipment = "Máy cáp", movement = MovementType.ISOLATION, difficulty = ExerciseDifficulty.INTERMEDIATE)
    private val pushup = exercise(4, "Hít đất", MuscleGroup.CHEST, equipment = "Không thiết bị", nameEn = "Push-up")
    private val squat = exercise(5, "Squat tạ đòn", MuscleGroup.LEGS, difficulty = ExerciseDifficulty.ADVANCED, primaryMuscle = "Đùi trước")
    private val legPress = exercise(6, "Đạp đùi", MuscleGroup.LEGS, equipment = "Máy đạp đùi", primaryMuscle = "Đùi trước")
    private val all = listOf(squat, fly, pushup, bench, legPress, dbBench)
    private val indexed = ExerciseLibrary.index(all)

    @Test
    fun `classify tells dumbbell from barbell despite identical accent-free text`() {
        assertEquals(EquipmentCategory.DUMBBELL, EquipmentCategory.classify("Tạ đơn + ghế nghiêng"))
        assertEquals(EquipmentCategory.BARBELL, EquipmentCategory.classify("Tạ đòn + giá đỡ"))
        assertEquals(EquipmentCategory.BARBELL, EquipmentCategory.classify("Thanh EZ"))
        assertEquals(EquipmentCategory.BARBELL, EquipmentCategory.classify("Ghế Scott + thanh EZ"))
        assertEquals(EquipmentCategory.CABLE, EquipmentCategory.classify("Máy cáp + dây thừng"))
        assertEquals(EquipmentCategory.MACHINE, EquipmentCategory.classify("Máy tập"))
        assertEquals(EquipmentCategory.BODYWEIGHT, EquipmentCategory.classify("Không thiết bị"))
        assertEquals(EquipmentCategory.BODYWEIGHT, EquipmentCategory.classify("Xà đơn"))
        assertEquals(EquipmentCategory.BAND, EquipmentCategory.classify("Dây kháng lực"))
        assertEquals(EquipmentCategory.DUMBBELL, EquipmentCategory.classify("Tạ ấm"))
        assertEquals(EquipmentCategory.OTHER, EquipmentCategory.classify("Lốp xe tải"))
        assertEquals(EquipmentCategory.OTHER, EquipmentCategory.classify(""))
    }

    @Test
    fun `search is accent-insensitive and matches english names`() {
        val noAccent = ExerciseLibrary.apply(indexed, ExerciseLibraryQuery(text = "day nguc"))
        assertEquals(setOf(bench.id, dbBench.id), noAccent.map { it.id }.toSet())
        val english = ExerciseLibrary.apply(indexed, ExerciseLibraryQuery(text = "push"))
        assertEquals(listOf(pushup.id), english.map { it.id })
    }

    @Test
    fun `search ranks names starting with the query first`() {
        val result = ExerciseLibrary.apply(indexed, ExerciseLibraryQuery(text = "squat"))
        assertEquals(squat.id, result.first().id)
    }

    @Test
    fun `filters combine across groups and are any-of within a group`() {
        val result = ExerciseLibrary.apply(
            indexed,
            ExerciseLibraryQuery(
                muscleGroups = setOf(MuscleGroup.CHEST),
                equipment = setOf(EquipmentCategory.DUMBBELL, EquipmentCategory.BODYWEIGHT),
            ),
        )
        assertEquals(setOf(dbBench.id, pushup.id), result.map { it.id }.toSet())
        val advancedLegs = ExerciseLibrary.apply(
            indexed,
            ExerciseLibraryQuery(muscleGroups = setOf(MuscleGroup.LEGS), difficulties = setOf(ExerciseDifficulty.ADVANCED)),
        )
        assertEquals(listOf(squat.id), advancedLegs.map { it.id })
    }

    @Test
    fun `recommended sort is group order then compound first`() {
        val result = ExerciseLibrary.apply(indexed, ExerciseLibraryQuery())
        // CHEST before LEGS (MuscleGroup order); the isolation fly is last among chest.
        assertEquals(MuscleGroup.CHEST.name, result.first().muscleGroupCode)
        val chest = result.filter { it.muscleGroupCode == MuscleGroup.CHEST.name }
        assertEquals(fly.id, chest.last().id)
        assertEquals(MuscleGroup.LEGS.name, result.last().muscleGroupCode)
    }

    @Test
    fun `difficulty sorts both ways and name sort is alphabetical without accents`() {
        val desc = ExerciseLibrary.apply(indexed, ExerciseLibraryQuery(sort = ExerciseSort.DIFFICULTY_DESC))
        assertEquals(squat.id, desc.first().id)
        val asc = ExerciseLibrary.apply(indexed, ExerciseLibraryQuery(sort = ExerciseSort.DIFFICULTY_ASC))
        assertEquals(squat.id, asc.last().id)
        val byName = ExerciseLibrary.apply(indexed, ExerciseLibraryQuery(sort = ExerciseSort.NAME)).map { it.nameVi }
        assertEquals(listOf("Đạp đùi", "Đẩy ngực tạ đòn", "Đẩy ngực tạ đơn", "Ép ngực cáp", "Hít đất", "Squat tạ đòn"), byName)
    }

    @Test
    fun `query reports active filters`() {
        assertTrue(ExerciseLibraryQuery().isDefault)
        val q = ExerciseLibraryQuery(muscleGroups = setOf(MuscleGroup.BACK), equipment = setOf(EquipmentCategory.CABLE))
        assertEquals(2, q.activeFilterCount)
        assertFalse(q.isDefault)
    }

    @Test
    fun `alternatives stay in the muscle group, exclude self and prefer similar movement`() {
        val result = ExerciseLibrary.alternatives(bench, indexed)
        assertFalse(result.any { it.id == bench.id })
        assertTrue(result.all { it.muscleGroupCode == MuscleGroup.CHEST.name })
        // Compound, different equipment (dumbbell, bodyweight) beat the isolation cable fly.
        assertEquals(fly.id, result.last().id)
        assertEquals(3, result.size)
        assertEquals(2, ExerciseLibrary.alternatives(bench, indexed, limit = 2).size)
    }

    @Test
    fun `alternatives of a lone exercise are empty`() {
        val lone = exercise(99, "Cuốn cổ tay", MuscleGroup.FOREARM)
        assertTrue(ExerciseLibrary.alternatives(lone, indexed).isEmpty())
    }

    @Test
    fun `guide splits marked and negative lines into mistakes`() {
        val guide = ExerciseGuide.from(
            listOf(
                "Nằm trên ghế, hai chân đặt chắc trên sàn.",
                "  ",
                "Không nảy đòn trên ngực, giữ cổ tay thẳng.",
                "Lỗi thường gặp: khuỷu tay mở 90 độ.",
                "Hạ đòn chậm xuống ngực.",
            ),
        )
        assertEquals(listOf("Nằm trên ghế, hai chân đặt chắc trên sàn.", "Hạ đòn chậm xuống ngực."), guide.steps)
        assertEquals(listOf("Không nảy đòn trên ngực, giữ cổ tay thẳng.", "Khuỷu tay mở 90 độ."), guide.mistakes)
    }
}
