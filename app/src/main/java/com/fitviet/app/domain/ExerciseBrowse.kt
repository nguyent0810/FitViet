package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ExerciseEntity

/** One muscle-group tile of the exercise library landing. [levels] colours the tile's body map. */
data class MuscleGroupTile(
    val group: MuscleGroup,
    val count: Int,
    /** 0..4 per region (see `HeatRamp`); regions not in the map are 0. */
    val levels: Map<MuscleRegion, Int>,
)

/** A muscle inside a group with how many of the group's exercises work it first. */
data class RegionCount(val region: MuscleRegion, val count: Int)

/**
 * Pure logic for browsing the exercise library by muscle group (Thư viện bài tập landing and the
 * per-group screen). No Android dependency; unit-tested in `ExerciseBrowseTest`.
 */
object ExerciseBrowse {

    /**
     * Browse order: upper body front to back, arms, core, lower body, then the whole-body groups.
     * Every [MuscleGroup] appears exactly once.
     */
    val ORDER: List<MuscleGroup> = listOf(
        MuscleGroup.CHEST,
        MuscleGroup.BACK,
        MuscleGroup.DELTOIDS,
        MuscleGroup.BICEPS,
        MuscleGroup.TRICEPS,
        MuscleGroup.FOREARM,
        MuscleGroup.ABS,
        MuscleGroup.GLUTEUS,
        MuscleGroup.LEGS,
        MuscleGroup.FUNCTIONAL,
        MuscleGroup.CARDIO,
        MuscleGroup.STRETCHING,
    )

    /** Groups that have no muscles of their own on the body map. */
    fun isWholeBody(group: MuscleGroup): Boolean = MuscleRegion.ofGroup(group).isEmpty()

    /**
     * Non-empty groups in [ORDER] with their counts and map colours. A group with its own muscles
     * lights them fully (level 4). A whole-body group (functional, cardio, stretching) shows where
     * its exercises actually work, from their primary-muscle labels, scaled to the most-worked
     * region; with no usable labels it lights the whole body faintly (level 1).
     */
    fun tiles(exercises: List<ExerciseEntity>): List<MuscleGroupTile> {
        val byGroup = exercises.groupBy { it.muscleGroupCode }
        return ORDER.mapNotNull { group ->
            val members = byGroup[group.name].orEmpty()
            if (members.isEmpty()) null else MuscleGroupTile(group, members.size, levels(group, members))
        }
    }

    fun levels(group: MuscleGroup, members: List<ExerciseEntity>): Map<MuscleRegion, Int> {
        val own = MuscleRegion.ofGroup(group)
        if (own.isNotEmpty()) return own.associateWith { MAX_LEVEL }
        val hits = HashMap<MuscleRegion, Int>()
        members.forEach { exercise ->
            MuscleRegion.fromLabel(exercise.primaryMuscle).forEach { hits[it] = (hits[it] ?: 0) + 1 }
        }
        val max = hits.values.maxOrNull() ?: 0
        if (max == 0) return MuscleRegion.entries.associateWith { 1 }
        return hits.mapValues { (_, n) -> MuscleMapCalculator.setsLevel(n, max) }
    }

    /**
     * The muscles of [group] its exercises work first, for the group screen's sub-filter chips —
     * in body order, only muscles with at least one exercise. Empty unless at least two muscles
     * qualify (one chip would filter nothing).
     */
    fun regionsOf(group: MuscleGroup, members: List<ExerciseEntity>): List<RegionCount> {
        val own = MuscleRegion.ofGroup(group)
        if (own.size < 2) return emptyList()
        val counts = own.map { region -> RegionCount(region, members.count { region in primaryRegions(it) }) }
            .filter { it.count > 0 }
        return if (counts.size >= 2) counts else emptyList()
    }

    /** [members] whose primary muscle is [region] (all of them when [region] is null). */
    fun filterByRegion(members: List<ExerciseEntity>, region: MuscleRegion?): List<ExerciseEntity> =
        if (region == null) members else members.filter { region in primaryRegions(it) }

    private fun primaryRegions(exercise: ExerciseEntity): Set<MuscleRegion> =
        MuscleRegion.primaryOf(exercise.primaryMuscle, exercise.muscleGroupCode)

    private const val MAX_LEVEL = 4
}
