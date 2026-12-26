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
    val equipment: Set<EquipmentCategory> = emptySet(),
    val difficulties: Set<ExerciseDifficulty> = emptySet(),
    val sort: ExerciseSort = ExerciseSort.RECOMMENDED,
) {
    /** Number of active filter *groups* (not counting text or sort) — the badge on "Bộ lọc". */
    val activeFilterCount: Int
        get() = listOf(muscleGroups, equipment, difficulties).count { it.isNotEmpty() }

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
)

/** Pure filter/sort/search logic for the exercise library (Handbook › Bài tập) and the
 * "Bài thay thế" list on the exercise detail. No Android dependency; unit-tested. */
object ExerciseLibrary {

    fun index(exercises: List<ExerciseEntity>): List<IndexedExercise> = exercises.map { exercise ->
        IndexedExercise(
            exercise = exercise,
            normalizedName = VietnameseText.normalize(exercise.nameVi),
            searchKey = VietnameseText.normalize(
                listOf(exercise.nameVi, exercise.nameEn, exercise.primaryMuscle, exercise.equipment)
                    .plus(exercise.secondaryMuscles)
                    .joinToString(" "),
            ),
            equipmentCategory = EquipmentCategory.classify(exercise.equipment),
            muscleGroup = MuscleGroup.entries.find { it.name == exercise.muscleGroupCode },
            difficulty = ExerciseDifficulty.entries.find { it.name == exercise.difficultyCode },
        )
    }

    fun apply(items: List<IndexedExercise>, query: ExerciseLibraryQuery): List<ExerciseEntity> {
        val normalizedQuery = VietnameseText.normalize(query.text)
        val filtered = items.filter { item ->
            (query.muscleGroups.isEmpty() || item.muscleGroup in query.muscleGroups) &&
                (query.equipment.isEmpty() || item.equipmentCategory in query.equipment) &&
                (query.difficulties.isEmpty() || item.difficulty in query.difficulties) &&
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

/**
 * Splits an exercise's instruction lines into how-to steps and "common mistakes / cues". The
 * schema has no separate field (and v28 must not change), so a line is a mistake when it starts
 * with an explicit marker ("Lỗi thường gặp:", "Lỗi:", "Sai lầm:", "Mistake:", "⚠") — the marker is
 * stripped — or with a negative cue ("Không …", "Tránh …", "Đừng …", "Don't …", "Avoid …").
 * The equipment line "Không thiết bị" never occurs in instructions, so it is not special-cased.
 */
data class ExerciseGuide(val steps: List<String>, val mistakes: List<String>) {
    companion object {
        private val MARKERS = listOf("lỗi thường gặp:", "lỗi:", "sai lầm:", "mistake:", "common mistake:", "⚠")
        private val NEGATIVE_CUES = listOf("không ", "tránh ", "đừng ", "don't ", "do not ", "avoid ")

        fun from(instructions: List<String>): ExerciseGuide {
            val steps = mutableListOf<String>()
            val mistakes = mutableListOf<String>()
            instructions.map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
                val lower = line.lowercase(Locale.ROOT)
                val marker = MARKERS.firstOrNull { lower.startsWith(it) }
                when {
                    marker != null -> line.substring(marker.length).trim().takeIf { it.isNotEmpty() }?.let { body ->
                        mistakes += body.replaceFirstChar { it.uppercase() }
                    }
                    NEGATIVE_CUES.any { lower.startsWith(it) } -> mistakes += line
                    else -> steps += line
                }
            }
            return ExerciseGuide(steps = steps, mistakes = mistakes)
        }
    }
}
