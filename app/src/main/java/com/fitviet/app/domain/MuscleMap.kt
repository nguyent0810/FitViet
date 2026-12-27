package com.fitviet.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * The muscles drawn on the body map (W2-H). Finer than [MuscleGroup] (the stable exercise
 * classification): "LEGS" is quads, hamstrings, calves and adductors on the map. Each region belongs
 * to exactly one group, so the map can always fall back to an exercise's group.
 */
enum class MuscleRegion(val group: MuscleGroup) {
    CHEST(MuscleGroup.CHEST),
    FRONT_DELTS(MuscleGroup.DELTOIDS),
    SIDE_DELTS(MuscleGroup.DELTOIDS),
    REAR_DELTS(MuscleGroup.DELTOIDS),
    TRAPS(MuscleGroup.BACK),
    LATS(MuscleGroup.BACK),
    MID_BACK(MuscleGroup.BACK),
    LOWER_BACK(MuscleGroup.BACK),
    BICEPS(MuscleGroup.BICEPS),
    TRICEPS(MuscleGroup.TRICEPS),
    FOREARMS(MuscleGroup.FOREARM),
    ABS(MuscleGroup.ABS),
    OBLIQUES(MuscleGroup.ABS),
    GLUTES(MuscleGroup.GLUTEUS),
    QUADS(MuscleGroup.LEGS),
    HAMSTRINGS(MuscleGroup.LEGS),
    ADDUCTORS(MuscleGroup.LEGS),
    CALVES(MuscleGroup.LEGS),
    ;

    companion object {
        fun ofGroup(group: MuscleGroup): Set<MuscleRegion> = entries.filterTo(LinkedHashSet()) { it.group == group }

        /**
         * Regions for one of the seed's muscle labels ("Đùi trước · chính", "Vai", "Xô"…). Unknown
         * labels give an empty set; callers then fall back to the exercise's [MuscleGroup].
         */
        fun fromLabel(label: String): Set<MuscleRegion> {
            val key = label.substringBefore('·').trim().lowercase()
            return when (key) {
                "ngực" -> setOf(CHEST)
                "vai" -> setOf(FRONT_DELTS, SIDE_DELTS, REAR_DELTS)
                "vai trước" -> setOf(FRONT_DELTS)
                "vai giữa" -> setOf(SIDE_DELTS)
                "vai sau" -> setOf(REAR_DELTS)
                "cầu vai" -> setOf(TRAPS)
                "xô" -> setOf(LATS)
                "lưng giữa", "lưng trên" -> setOf(MID_BACK)
                "lưng dưới" -> setOf(LOWER_BACK)
                "lưng" -> setOf(LATS, MID_BACK, LOWER_BACK)
                "tay trước" -> setOf(BICEPS)
                "tay sau" -> setOf(TRICEPS)
                "cẳng tay" -> setOf(FOREARMS)
                "bụng" -> setOf(ABS, OBLIQUES)
                "bụng chéo", "liên sườn" -> setOf(OBLIQUES)
                "mông", "mông bên" -> setOf(GLUTES)
                // R2: hip flexors (rectus femoris is a quad) and the neck (upper traps) have no region of their own.
                "cơ gập hông" -> setOf(QUADS)
                "cổ" -> setOf(TRAPS)
                // R2 fix: small muscles the map has no shape for go to the nearest drawn region:
                // tibialis anterior to the lower leg, serratus anterior (side of the rib cage, works
                // with the pecs in pushing) to the chest, the rotator cuff (mostly behind the shoulder
                // blade) to the rear delts.
                "cơ chày trước" -> setOf(CALVES)
                "cơ răng cưa trước" -> setOf(CHEST)
                "cơ chóp xoay" -> setOf(REAR_DELTS)
                "đùi trước" -> setOf(QUADS)
                "đùi sau" -> setOf(HAMSTRINGS)
                "bắp chân" -> setOf(CALVES)
                "háng", "đùi trong" -> setOf(ADDUCTORS)
                else -> emptySet()
            }
        }

        /** Primary regions of an exercise: its primary label, else every region of its group. */
        fun primaryOf(primaryLabel: String, groupCode: String): Set<MuscleRegion> {
            val parsed = fromLabel(primaryLabel)
            if (parsed.isNotEmpty()) return parsed
            val group = MuscleGroup.entries.firstOrNull { it.name == groupCode } ?: return emptySet()
            return ofGroup(group)
        }
    }
}

/** One completed working set, as the muscle map needs it. */
data class MuscleMapSet(
    val exerciseId: Long,
    val exerciseName: String,
    val date: LocalDate,
    val primaryRegions: Set<MuscleRegion>,
)

data class RegionExercise(val exerciseId: Long, val name: String, val sets: Int, val lastDate: LocalDate)

data class RegionLoad(
    val region: MuscleRegion,
    val sets: Int,
    val lastTrained: LocalDate?,
    /** Most sets first. */
    val exercises: List<RegionExercise>,
)

/** What the map colours by. */
enum class MuscleMapMode { SETS, RECENCY }

/** How long ago a region was last trained, in the buckets the map shows. */
enum class Recency { TODAY_OR_YESTERDAY, TWO_TO_THREE_DAYS, FOUR_TO_SEVEN_DAYS, OVER_A_WEEK, NOT_IN_RANGE }

data class MuscleMapData(val loads: Map<MuscleRegion, RegionLoad>, val today: LocalDate) {
    val maxSets: Int get() = loads.values.maxOfOrNull { it.sets } ?: 0
    val isEmpty: Boolean get() = maxSets == 0
    fun load(region: MuscleRegion): RegionLoad = loads[region] ?: RegionLoad(region, 0, null, emptyList())

    fun level(region: MuscleRegion, mode: MuscleMapMode): Int = when (mode) {
        MuscleMapMode.SETS -> MuscleMapCalculator.setsLevel(load(region).sets, maxSets)
        MuscleMapMode.RECENCY -> MuscleMapCalculator.recencyLevel(recency(region))
    }

    fun recency(region: MuscleRegion): Recency = MuscleMapCalculator.recency(load(region).lastTrained, today)

    /** Trained regions, most sets first; ties by body order. */
    val ranked: List<RegionLoad> get() = MuscleRegion.entries.map(::load).filter { it.sets > 0 }.sortedByDescending { it.sets }
    val untrained: List<MuscleRegion> get() = MuscleRegion.entries.filter { load(it).sets == 0 }
}

object MuscleMapCalculator {
    const val LEVELS = 4

    fun build(sets: List<MuscleMapSet>, today: LocalDate): MuscleMapData {
        val loads = MuscleRegion.entries.associateWith { region ->
            val mine = sets.filter { region in it.primaryRegions }
            val exercises = mine.groupBy { it.exerciseId }.map { (id, list) ->
                RegionExercise(id, list.first().exerciseName, list.size, list.maxOf { it.date })
            }.sortedWith(compareByDescending<RegionExercise> { it.sets }.thenByDescending { it.lastDate })
            RegionLoad(region, mine.size, mine.maxOfOrNull { it.date }, exercises)
        }
        return MuscleMapData(loads, today)
    }

    /** 0 untrained, else 1..4 by share of the most-trained region (≤25 %, ≤50 %, ≤75 %, more). */
    fun setsLevel(sets: Int, maxSets: Int): Int {
        if (sets <= 0 || maxSets <= 0) return 0
        val share = sets.toDouble() / maxSets
        return when {
            share <= 0.25 -> 1
            share <= 0.5 -> 2
            share <= 0.75 -> 3
            else -> 4
        }
    }

    fun recency(lastTrained: LocalDate?, today: LocalDate): Recency {
        if (lastTrained == null) return Recency.NOT_IN_RANGE
        val days = ChronoUnit.DAYS.between(lastTrained, today).coerceAtLeast(0)
        return when {
            days <= 1 -> Recency.TODAY_OR_YESTERDAY
            days <= 3 -> Recency.TWO_TO_THREE_DAYS
            days <= 7 -> Recency.FOUR_TO_SEVEN_DAYS
            else -> Recency.OVER_A_WEEK
        }
    }

    /** Most recent is the strongest colour. */
    fun recencyLevel(recency: Recency): Int = when (recency) {
        Recency.TODAY_OR_YESTERDAY -> 4
        Recency.TWO_TO_THREE_DAYS -> 3
        Recency.FOUR_TO_SEVEN_DAYS -> 2
        Recency.OVER_A_WEEK -> 1
        Recency.NOT_IN_RANGE -> 0
    }

    /** Regions an exercise works: primary at full strength, secondary labels below it. */
    fun exerciseRegions(primaryLabel: String, secondaryLabels: List<String>, groupCode: String): Pair<Set<MuscleRegion>, Set<MuscleRegion>> {
        val primary = MuscleRegion.primaryOf(primaryLabel, groupCode)
        val secondary = secondaryLabels.flatMapTo(LinkedHashSet()) { MuscleRegion.fromLabel(it) } - primary
        return primary to secondary
    }
}
