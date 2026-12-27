package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ExerciseEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseBrowseTest {

    private fun exercise(id: Long, group: MuscleGroup, primaryMuscle: String) = ExerciseEntity(
        id = id,
        nameVi = "Bài $id",
        nameEn = "Exercise $id",
        gifAsset = "",
        primaryMuscle = primaryMuscle,
        secondaryMuscles = emptyList(),
        equipment = "Tạ đơn",
        instructions = emptyList(),
        suggestedSetsMin = 3,
        suggestedSetsMax = 4,
        suggestedRepsMin = 8,
        suggestedRepsMax = 12,
        suggestedRestSeconds = 90,
        muscleGroupCode = group.name,
        movementType = MovementType.COMPOUND.name,
        difficultyCode = ExerciseDifficulty.BEGINNER.name,
    )

    @Test
    fun `order lists every muscle group once`() {
        assertEquals(MuscleGroup.entries.toSet(), ExerciseBrowse.ORDER.toSet())
        assertEquals(MuscleGroup.entries.size, ExerciseBrowse.ORDER.size)
    }

    @Test
    fun `tiles count exercises per group in browse order and skip empty groups`() {
        val list = listOf(
            exercise(1, MuscleGroup.LEGS, "Đùi trước"),
            exercise(2, MuscleGroup.CHEST, "Ngực"),
            exercise(3, MuscleGroup.CHEST, "Ngực"),
            exercise(4, MuscleGroup.BACK, "Xô"),
        )
        val tiles = ExerciseBrowse.tiles(list)
        assertEquals(listOf(MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.LEGS), tiles.map { it.group })
        assertEquals(listOf(2, 1, 1), tiles.map { it.count })
    }

    @Test
    fun `a group with its own muscles lights all of them fully`() {
        val tile = ExerciseBrowse.tiles(listOf(exercise(1, MuscleGroup.BACK, "Xô"))).single()
        assertEquals(MuscleRegion.ofGroup(MuscleGroup.BACK), tile.levels.keys)
        assertTrue(tile.levels.values.all { it == 4 })
    }

    @Test
    fun `a whole-body group lights where its exercises work, scaled to the most worked`() {
        val list = listOf(
            exercise(1, MuscleGroup.CARDIO, "Đùi trước"),
            exercise(2, MuscleGroup.CARDIO, "Đùi trước"),
            exercise(3, MuscleGroup.CARDIO, "Đùi trước"),
            exercise(4, MuscleGroup.CARDIO, "Đùi trước"),
            exercise(5, MuscleGroup.CARDIO, "Đùi sau"),
        )
        val levels = ExerciseBrowse.levels(MuscleGroup.CARDIO, list)
        assertEquals(4, levels[MuscleRegion.QUADS])
        assertEquals(1, levels[MuscleRegion.HAMSTRINGS])
        assertEquals(null, levels[MuscleRegion.CHEST])
        assertTrue(ExerciseBrowse.isWholeBody(MuscleGroup.CARDIO))
    }

    @Test
    fun `a whole-body group without usable labels lights the whole body faintly`() {
        val levels = ExerciseBrowse.levels(MuscleGroup.FUNCTIONAL, listOf(exercise(1, MuscleGroup.FUNCTIONAL, "Toàn thân")))
        assertEquals(MuscleRegion.entries.toSet(), levels.keys)
        assertTrue(levels.values.all { it == 1 })
    }

    @Test
    fun `regions of a group come in body order with counts, only when there is a choice`() {
        val back = listOf(
            exercise(1, MuscleGroup.BACK, "Xô · chính"),
            exercise(2, MuscleGroup.BACK, "Xô"),
            exercise(3, MuscleGroup.BACK, "Lưng dưới"),
        )
        assertEquals(
            listOf(RegionCount(MuscleRegion.LATS, 2), RegionCount(MuscleRegion.LOWER_BACK, 1)),
            ExerciseBrowse.regionsOf(MuscleGroup.BACK, back),
        )
        // One muscle only, or a group with a single region: nothing to choose.
        assertEquals(emptyList<RegionCount>(), ExerciseBrowse.regionsOf(MuscleGroup.BACK, back.take(2)))
        assertEquals(emptyList<RegionCount>(), ExerciseBrowse.regionsOf(MuscleGroup.CHEST, listOf(exercise(4, MuscleGroup.CHEST, "Ngực"))))
    }

    @Test
    fun `filtering by region keeps exercises whose primary muscle is that region`() {
        val lats = exercise(1, MuscleGroup.BACK, "Xô")
        val lower = exercise(2, MuscleGroup.BACK, "Lưng dưới")
        // An unknown label falls back to the whole group, so it shows under every muscle.
        val generic = exercise(3, MuscleGroup.BACK, "Lưng tổng hợp")
        val all = listOf(lats, lower, generic)
        assertEquals(listOf(lats, generic), ExerciseBrowse.filterByRegion(all, MuscleRegion.LATS))
        assertEquals(all, ExerciseBrowse.filterByRegion(all, null))
    }
}
