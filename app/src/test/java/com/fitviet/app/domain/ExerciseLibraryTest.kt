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

    // ---- R2: movement pattern / concrete equipment filters and variant families ----

    private fun tagged(
        base: ExerciseEntity,
        pattern: MovementPattern,
        codes: List<String>,
        family: String? = null,
        key: String? = null,
    ) = base.copy(movementPattern = pattern.name, equipmentCodes = codes, familyKey = family, catalogKey = key)

    private val r2Bench = tagged(bench, MovementPattern.HORIZONTAL_PUSH, listOf("BARBELL", "BENCH"), family = "bench", key = "bench")
    private val r2DbBench = tagged(dbBench, MovementPattern.HORIZONTAL_PUSH, listOf("DUMBBELL", "BENCH"), family = "bench", key = "db-bench")
    private val r2Fly = tagged(fly, MovementPattern.CHEST_FLY, listOf("CABLE"))
    private val r2Squat = tagged(squat, MovementPattern.SQUAT, listOf("BARBELL", "RACK"))
    private val r2All = listOf(r2Bench, r2DbBench, r2Fly, r2Squat, pushup)
    private val r2Indexed = ExerciseLibrary.index(r2All)

    @Test
    fun `pattern filter keeps only exercises of the chosen patterns`() {
        val result = ExerciseLibrary.apply(r2Indexed, ExerciseLibraryQuery(patterns = setOf(MovementPattern.HORIZONTAL_PUSH)))
        assertEquals(setOf(1L, 2L), result.map { it.id }.toSet())
        assertEquals(1, ExerciseLibraryQuery(patterns = setOf(MovementPattern.SQUAT)).activeFilterCount)
    }

    @Test
    fun `equipment type filter matches the main implement, never an accessory like the bench`() {
        val barbell = ExerciseLibrary.apply(r2Indexed, ExerciseLibraryQuery(equipmentTypes = setOf(EquipmentType.BARBELL)))
        assertEquals(setOf(1L, 5L), barbell.map { it.id }.toSet())
        val bench = ExerciseLibrary.apply(r2Indexed, ExerciseLibraryQuery(equipmentTypes = setOf(EquipmentType.BENCH)))
        assertTrue(bench.isEmpty())
        // An exercise without codes falls back to its text bucket (push-up: "Không thiết bị").
        val bodyweight = ExerciseLibrary.apply(r2Indexed, ExerciseLibraryQuery(equipmentTypes = setOf(EquipmentType.BODYWEIGHT)))
        assertEquals(listOf(4L), bodyweight.map { it.id })
    }

    @Test
    fun `available patterns and equipment list what the library has`() {
        assertEquals(
            listOf(MovementPattern.SQUAT, MovementPattern.HORIZONTAL_PUSH, MovementPattern.CHEST_FLY),
            ExerciseLibrary.availablePatterns(r2Indexed),
        )
        assertEquals(EquipmentType.BARBELL, ExerciseLibrary.availableEquipment(r2Indexed).first())
        assertFalse(EquipmentType.BENCH in ExerciseLibrary.availableEquipment(r2Indexed))
    }

    @Test
    fun `variantsOf lists the family base first and is empty for standalone exercises`() {
        assertEquals(listOf(1L, 2L), ExerciseLibrary.variantsOf(r2DbBench, r2All).map { it.id })
        assertTrue(ExerciseLibrary.variantsOf(r2Fly, r2All).isEmpty())
        // A family whose other members are gone shows no chips.
        assertTrue(ExerciseLibrary.variantsOf(r2DbBench, listOf(r2DbBench, r2Bench.copy(deletedAt = 1L))).isEmpty())
    }

    @Test
    fun `alternatives leave out members of the same family`() {
        val alternatives = ExerciseLibrary.alternatives(r2Bench, r2Indexed)
        assertFalse(alternatives.any { it.id == 2L })
        assertTrue(alternatives.any { it.id == 3L })
    }

    @Test
    fun `search also finds an exercise by one of its aliases`() {
        val withAlias = ExerciseLibrary.index(listOf(bench.copy(aliases = listOf("Bench Press (Barbell)", "Flat bench"))))
        assertEquals(1, ExerciseLibrary.apply(withAlias, ExerciseLibraryQuery(text = "flat bench")).size)
    }
}
