package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.util.VietnameseText
import java.util.Locale

/**
 * Coarse equipment buckets for the exercise library's filter chips. [ExerciseEntity.equipment] is
 * free Vietnamese text ("Tạ đòn + ghế", "Máy cáp", …; see [EquipmentProfiles] for the same caveat),
 * so [classify] maps it by keyword. It matches on the lower-cased text *with* diacritics, because
 * the accent-free forms of "tạ đơn" (dumbbell) and "tạ đòn" (barbell) are the same "ta don".
 * Anything it cannot place is [OTHER] — never dropped — so new seed phrasing still shows up.
 */
enum class EquipmentCategory {
    BODYWEIGHT, DUMBBELL, BARBELL, MACHINE, CABLE, BAND, OTHER;

    companion object {
        private val BODYWEIGHT_KEYS = listOf(
            "không thiết bị", "xà đơn", "xà kép", "ghế", "bục", "dây nhảy", "bóng tập", "bánh xe", "bodyweight",
            "pull-up bar",
        )

        fun classify(equipment: String): EquipmentCategory {
            val s = equipment.trim().lowercase(Locale.ROOT)
            return when {
                s.isEmpty() -> OTHER
                // Cable before machine: "Máy cáp" is a cable station, not a plate-loaded machine.
                "cáp" in s || "cable" in s -> CABLE
                s.startsWith("máy") || "machine" in s || "smith" in s -> MACHINE
                "tạ đơn" in s || "tạ ấm" in s || "tạ cầm tay" in s || "dumbbell" in s || "kettlebell" in s -> DUMBBELL
                "tạ đòn" in s || "thanh ez" in s || "thanh đòn" in s || "đĩa tạ" in s || "barbell" in s ||
                    Regex("\\bez\\b").containsMatchIn(s) -> BARBELL
                "dây kháng lực" in s || "band" in s -> BAND
                BODYWEIGHT_KEYS.any { s.startsWith(it) } -> BODYWEIGHT
                else -> OTHER
            }
        }
    }
}

/** Order of the library list. [RECOMMENDED] = muscle group, then compound before isolation, then
 * easier first, then name — the order a beginner browsing the list would want. With a search text,
 * [RECOMMENDED] puts name matches that *start* with the query first. */
enum class ExerciseSort { RECOMMENDED, NAME, DIFFICULTY_ASC, DIFFICULTY_DESC }

/** Everything the library screen filters by. Empty sets mean "any". */
data class ExerciseLibraryQuery(
    val text: String = "",
    val muscleGroups: Set<MuscleGroup> = emptySet(),
    /** Coarse equipment buckets (the pre-R2 filter; still honoured, the sheet now uses [equipmentTypes]). */
    val equipment: Set<EquipmentCategory> = emptySet(),
    val difficulties: Set<ExerciseDifficulty> = emptySet(),
    val sort: ExerciseSort = ExerciseSort.RECOMMENDED,
    /** R2 — "Mẫu chuyển động". */
    val patterns: Set<MovementPattern> = emptySet(),
    /** R2 — concrete equipment, matched against the exercise's main implement. */
    val equipmentTypes: Set<EquipmentType> = emptySet(),
) {
    /** Number of active filter *groups* (not counting text or sort) — the badge on "Bộ lọc". */
    val activeFilterCount: Int
        get() = listOf(muscleGroups, equipment, difficulties, patterns, equipmentTypes).count { it.isNotEmpty() }

    val isDefault: Boolean
        get() = text.isBlank() && activeFilterCount == 0 && sort == ExerciseSort.RECOMMENDED
}

/**
 * One exercise with its precomputed accent-free search key and equipment bucket, so typing in the
 * search box does not re-normalize ~300 names per keystroke.
 */
data class IndexedExercise(
    val exercise: ExerciseEntity,
    val normalizedName: String,
    val searchKey: String,
    val equipmentCategory: EquipmentCategory,
    val muscleGroup: MuscleGroup?,
    val difficulty: ExerciseDifficulty?,
    /** R2 — null for exercises without a pattern (custom ones). */
    val pattern: MovementPattern? = null,
    /** R2 — main implement; for exercises without codes, derived from [equipmentCategory]. */
    val equipmentType: EquipmentType? = null,
)

/** Pure filter/sort/search logic for the exercise library (Handbook › Bài tập) and the
 * "Bài thay thế" list on the exercise detail. No Android dependency; unit-tested. */
object ExerciseLibrary {

    fun index(exercises: List<ExerciseEntity>): List<IndexedExercise> = exercises.map { exercise ->
        val category = EquipmentCategory.classify(exercise.equipment)
        IndexedExercise(
            exercise = exercise,
            normalizedName = VietnameseText.normalize(exercise.nameVi),
            searchKey = VietnameseText.normalize(
                listOf(exercise.nameVi, exercise.nameEn, exercise.primaryMuscle, exercise.equipment)
                    .plus(exercise.secondaryMuscles)
                    .plus(exercise.aliases)
                    .joinToString(" "),
            ),
            equipmentCategory = category,
            muscleGroup = MuscleGroup.entries.find { it.name == exercise.muscleGroupCode },
            difficulty = ExerciseDifficulty.entries.find { it.name == exercise.difficultyCode },
            pattern = MovementPattern.fromCode(exercise.movementPattern),
            equipmentType = EquipmentType.primaryOf(exercise.equipmentCodes) ?: fallbackType(category),
        )
    }

    /** Equipment type of an exercise without codes (custom, or a row the catalog has not refreshed). */
    private fun fallbackType(category: EquipmentCategory): EquipmentType? = when (category) {
        EquipmentCategory.BODYWEIGHT -> EquipmentType.BODYWEIGHT
        EquipmentCategory.DUMBBELL -> EquipmentType.DUMBBELL
        EquipmentCategory.BARBELL -> EquipmentType.BARBELL
        EquipmentCategory.MACHINE -> EquipmentType.MACHINE
        EquipmentCategory.CABLE -> EquipmentType.CABLE
        EquipmentCategory.BAND -> EquipmentType.BAND
        EquipmentCategory.OTHER -> null
    }

    /** Patterns present in [items], in [MovementPattern] order — the filter sheet's chips. */
    fun availablePatterns(items: List<IndexedExercise>): List<MovementPattern> {
        val present = items.mapNotNullTo(HashSet()) { it.pattern }
        return MovementPattern.entries.filter { it in present }
    }

    /** Main implements present in [items], most exercises first (ties in [EquipmentType] order). */
    fun availableEquipment(items: List<IndexedExercise>): List<EquipmentType> =
        items.mapNotNull { it.equipmentType }.groupingBy { it }.eachCount()
            .entries.sortedWith(compareByDescending<Map.Entry<EquipmentType, Int>> { it.value }.thenBy { it.key.ordinal })
            .map { it.key }

    /**
     * R2 — the members of [target]'s variant family (itself included), base first then by id; empty
     * for a standalone exercise or a family with no other live member.
     */
    fun variantsOf(target: ExerciseEntity, all: List<ExerciseEntity>): List<ExerciseEntity> {
        val family = target.familyKey ?: return emptyList()
        val members = all.filter { it.familyKey == family && it.deletedAt == null }
            .let { list -> if (list.none { it.id == target.id }) list + target else list }
        if (members.size < 2) return emptyList()
        return members.sortedWith(compareBy<ExerciseEntity>({ if (it.catalogKey == family) 0 else 1 }, { it.id }))
    }

    fun apply(items: List<IndexedExercise>, query: ExerciseLibraryQuery): List<ExerciseEntity> {
        val normalizedQuery = VietnameseText.normalize(query.text)
        val filtered = items.filter { item ->
            (query.muscleGroups.isEmpty() || item.muscleGroup in query.muscleGroups) &&
                (query.equipment.isEmpty() || item.equipmentCategory in query.equipment) &&
                (query.difficulties.isEmpty() || item.difficulty in query.difficulties) &&
                (query.patterns.isEmpty() || item.pattern in query.patterns) &&
                (query.equipmentTypes.isEmpty() || item.equipmentType in query.equipmentTypes) &&
                (normalizedQuery.isEmpty() || VietnameseText.matches(item.searchKey, normalizedQuery))
        }
        val byName = compareBy<IndexedExercise>({ it.normalizedName }, { it.exercise.nameVi }, { it.exercise.id })
        val comparator: Comparator<IndexedExercise> = when (query.sort) {
            ExerciseSort.NAME -> byName
            ExerciseSort.DIFFICULTY_ASC -> compareBy<IndexedExercise> { difficultyRank(it.difficulty) }.then(byName)
            ExerciseSort.DIFFICULTY_DESC -> compareByDescending<IndexedExercise> { difficultyRank(it.difficulty) }.then(byName)
            ExerciseSort.RECOMMENDED -> {
                val recommended = compareBy<IndexedExercise>(
                    { it.muscleGroup?.ordinal ?: Int.MAX_VALUE },
                    { if (it.exercise.movementType == MovementType.COMPOUND.name) 0 else 1 },
                    { difficultyRank(it.difficulty) },
                ).then(byName)
                if (normalizedQuery.isEmpty()) {
                    recommended
                } else {
                    compareBy<IndexedExercise> { if (it.normalizedName.startsWith(normalizedQuery)) 0 else 1 }
                        .thenBy { if (it.normalizedName.contains(normalizedQuery)) 0 else 1 }
                        .then(recommended)
                }
            }
        }
        return filtered.sortedWith(comparator).map { it.exercise }
    }

    /**
     * "Bài thay thế" for [target]: other exercises of the same muscle group, best swap first.
     * Score: same primary muscle (+4), same movement type (+2), a *different* equipment bucket (+1,
     * the reason to look for a swap is usually "that machine is taken"), same or adjacent difficulty
     * (+1). Ties break by name so the list is stable.
     */
    fun alternatives(target: ExerciseEntity, all: List<IndexedExercise>, limit: Int = 6): List<ExerciseEntity> {
        val targetEquipment = EquipmentCategory.classify(target.equipment)
        val targetDifficulty = ExerciseDifficulty.entries.find { it.name == target.difficultyCode }
        val targetMuscle = VietnameseText.normalize(target.primaryMuscle)
        return all.asSequence()
            .filter { it.exercise.id != target.id && it.exercise.muscleGroupCode == target.muscleGroupCode }
            // R2 — variants of the same family are offered as chips on the detail, not as swaps.
            .filter { target.familyKey == null || it.exercise.familyKey != target.familyKey }
            .map { item ->
                var score = 0
                if (VietnameseText.normalize(item.exercise.primaryMuscle) == targetMuscle) score += 4
                if (item.exercise.movementType == target.movementType) score += 2
                if (item.equipmentCategory != targetEquipment) score += 1
                if (targetDifficulty != null && item.difficulty != null &&
                    kotlin.math.abs(item.difficulty.ordinal - targetDifficulty.ordinal) <= 1
                ) {
                    score += 1
                }
                item to score
            }
            .sortedWith(compareByDescending<Pair<IndexedExercise, Int>> { it.second }.thenBy { it.first.normalizedName })
            .take(limit)
            .map { it.first.exercise }
            .toList()
    }

    private fun difficultyRank(difficulty: ExerciseDifficulty?): Int = difficulty?.ordinal ?: Int.MAX_VALUE
}
