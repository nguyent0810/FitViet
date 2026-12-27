package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ExerciseEntity
import java.text.Normalizer

/**
 * P1-7 — what the user fills in to create or edit their own exercise. Only [name] and
 * [muscleGroup] are required; everything else has a sensible default so a quick "add the machine
 * my gym has" takes one field.
 */
data class CustomExerciseInput(
    val name: String,
    val muscleGroup: MuscleGroup,
    val movementType: MovementType = MovementType.COMPOUND,
    val difficulty: ExerciseDifficulty = ExerciseDifficulty.BEGINNER,
    val equipment: String = "",
    /** Free text, one step per line; blank lines are dropped. */
    val notes: String = "",
    val secondaryMuscleGroups: List<MuscleGroup> = emptyList(),
    val setsMin: Int = 3,
    val setsMax: Int = 4,
    val repsMin: Int = 8,
    val repsMax: Int = 12,
    val restSeconds: Int = 90,
    /** r2-motion-polish — how the exercise moves ("Kiểu chuyển động"), optional: drives its animation. */
    val motion: CustomMotion? = null,
)

enum class CustomExerciseError { NAME_BLANK, NAME_TOO_LONG, NAME_TAKEN, SETS_INVALID, REPS_INVALID, REST_INVALID }

object CustomExerciseRules {
    const val MAX_NAME_LENGTH = 60
    const val DEFAULT_EQUIPMENT = "Không thiết bị"

    /** Vietnamese display text for the free-text muscle fields ([ExerciseEntity.primaryMuscle] and
     * [ExerciseEntity.secondaryMuscles]), same vocabulary as the seed catalog. */
    fun muscleLabel(group: MuscleGroup): String = when (group) {
        MuscleGroup.CHEST -> "Ngực"
        MuscleGroup.BACK -> "Lưng"
        MuscleGroup.LEGS -> "Đùi"
        MuscleGroup.GLUTEUS -> "Mông"
        MuscleGroup.DELTOIDS -> "Vai"
        MuscleGroup.BICEPS -> "Tay trước"
        MuscleGroup.TRICEPS -> "Tay sau"
        MuscleGroup.FOREARM -> "Cẳng tay"
        MuscleGroup.ABS -> "Bụng"
        MuscleGroup.FUNCTIONAL -> "Toàn thân"
        MuscleGroup.CARDIO -> "Tim mạch"
        MuscleGroup.STRETCHING -> "Giãn cơ"
    }

    /** Every problem with [input], empty when it can be saved. [existing] is the visible catalog
     * (seed + custom); [editingId] is the exercise being edited, which may keep its own name.
     * Names are compared ignoring case and extra spaces but NOT accents: "tạ đơn" (dumbbell) and
     * "tạ đòn" (barbell) are different exercises. */
    fun validate(input: CustomExerciseInput, existing: List<ExerciseEntity>, editingId: Long? = null): Set<CustomExerciseError> {
        val errors = mutableSetOf<CustomExerciseError>()
        val name = input.name.trim()
        when {
            name.isEmpty() -> errors += CustomExerciseError.NAME_BLANK
            name.length > MAX_NAME_LENGTH -> errors += CustomExerciseError.NAME_TOO_LONG
            else -> {
                val key = nameKey(name)
                val taken = existing.any {
                    it.id != editingId && it.deletedAt == null && (nameKey(it.nameVi) == key || nameKey(it.nameEn) == key)
                }
                if (taken) errors += CustomExerciseError.NAME_TAKEN
            }
        }
        if (input.setsMin !in 1..20 || input.setsMax !in input.setsMin..20) errors += CustomExerciseError.SETS_INVALID
        if (input.repsMin !in 1..200 || input.repsMax !in input.repsMin..200) errors += CustomExerciseError.REPS_INVALID
        if (input.restSeconds !in 0..900) errors += CustomExerciseError.REST_INVALID
        return errors
    }

    /** Case- and whitespace-insensitive, accent-sensitive comparison key (NFC so composed and
     * decomposed input compare equal). */
    fun nameKey(name: String): String =
        Normalizer.normalize(name, Normalizer.Form.NFC).trim().lowercase().replace(WHITESPACE, " ")

    private val WHITESPACE = Regex("\\s+")

    /** Builds the row to insert (id 0) or, given [base], the edited copy keeping id/uuid. */
    fun toEntity(input: CustomExerciseInput, base: ExerciseEntity? = null): ExerciseEntity {
        val name = input.name.trim()
        val secondary = input.secondaryMuscleGroups.filter { it != input.muscleGroup }.distinct()
        val fields = ExerciseEntity(
            nameVi = name,
            // The user writes one name; it is shown in both languages.
            nameEn = name,
            gifAsset = "",
            primaryMuscle = muscleLabel(input.muscleGroup) + " · chính",
            secondaryMuscles = secondary.map(::muscleLabel),
            // No editorial split for a user's own exercise: an empty list hides the involvement card.
            involvementPercents = emptyList(),
            equipment = input.equipment.trim().ifEmpty { DEFAULT_EQUIPMENT },
            instructions = input.notes.lines().map { it.trim() }.filter { it.isNotEmpty() },
            suggestedSetsMin = input.setsMin,
            suggestedSetsMax = input.setsMax,
            suggestedRepsMin = input.repsMin,
            suggestedRepsMax = input.repsMax,
            suggestedRestSeconds = input.restSeconds,
            muscleGroupCode = input.muscleGroup.name,
            movementType = input.movementType.name,
            difficultyCode = input.difficulty.name,
            isCustom = true,
            // r2-motion-polish: the animation is derived from these, like a catalog row's.
            movementPattern = input.motion?.pattern?.name.orEmpty(),
            bodyPosition = input.motion?.let { CustomMotionRules.setup(it, CustomMotionRules.equipmentType(input.equipment)).position.name }.orEmpty(),
            laterality = if (input.motion != null) Laterality.BILATERAL.name else "",
            equipmentCodes = CustomMotionRules.equipmentCodes(input.motion, input.equipment),
        )
        return if (base == null) fields else fields.copy(id = base.id, uuid = base.uuid, updatedAt = System.currentTimeMillis())
    }

    /** Reverse of [toEntity], for prefilling the edit form. */
    fun toInput(entity: ExerciseEntity): CustomExerciseInput = CustomExerciseInput(
        name = entity.nameVi,
        muscleGroup = MuscleGroup.entries.find { it.name == entity.muscleGroupCode } ?: MuscleGroup.CHEST,
        movementType = MovementType.entries.find { it.name == entity.movementType } ?: MovementType.COMPOUND,
        difficulty = ExerciseDifficulty.entries.find { it.name == entity.difficultyCode } ?: ExerciseDifficulty.BEGINNER,
        equipment = entity.equipment,
        notes = entity.instructions.joinToString("\n"),
        secondaryMuscleGroups = entity.secondaryMuscles.mapNotNull { label -> MuscleGroup.entries.find { muscleLabel(it) == label } },
        setsMin = entity.suggestedSetsMin,
        setsMax = entity.suggestedSetsMax,
        repsMin = entity.suggestedRepsMin,
        repsMax = entity.suggestedRepsMax,
        restSeconds = entity.suggestedRestSeconds,
        motion = CustomMotionRules.motionOf(entity.movementPattern, entity.bodyPosition, entity.equipmentCodes),
    )
}
