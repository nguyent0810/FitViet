package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.data.local.seed.SeedExerciseNames
import java.time.LocalDate

/**
 * P1-8 — a built-in program is a named parameter set for [MonthlyPlanGenerator], not a fixed list
 * of workouts.
 *
 * W2-I — identity: [key] is the stable id of a built-in program. Everything the user sees (title,
 * description, "hợp với ai", "vì sao") comes from string resources named after [key] (see
 * `ui/programs/ProgramCopy.kt`), so display titles can change freely ("Push Pull Legs 6 buổi" is
 * shown as "Đẩy · Kéo · Chân 6 buổi"). [titleVi] is only the *storage* title: what existing
 * `programs` rows carry and what [com.fitviet.app.data.local.seed.DatabaseSeeder] matches them by.
 * It is frozen once shipped; [ProgramPresets.forTitle] maps it (and any [legacyTitles]) back to the
 * preset. Never show [titleVi] for a built-in program.
 *
 * [level], [equipmentLabel] and [tags] are the Vietnamese values stored on [ProgramEntity] (the
 * card's level bars, meta line and filter chips read them).
 */
data class ProgramPreset(
    val key: String,
    val titleVi: String,
    val goal: TrainingGoal,
    /** [ProgramDifficulty] literal: "Mới bắt đầu", "Trung cấp", "Nâng cao" or "Mọi trình độ". */
    val level: String,
    val splitTemplate: SplitTemplate,
    val daysPerWeek: Int,
    val durationWeeks: Int,
    val equipmentLabel: String,
    /** [EquipmentProfiles] key, or null for a full gym. */
    val equipmentProfile: String?,
    val tags: List<String>,
    val sessionMinutes: Int = 60,
    /** Only for [SplitTemplate.CUSTOM]. */
    val customSplitDays: List<CustomSplitDay>? = null,
    /** Joint-friendly programs leave out ADVANCED exercises and the names in [excludedExerciseNames]. */
    val excludeAdvanced: Boolean = false,
    val excludedExerciseNames: Set<String> = emptySet(),
    val imageAsset: String = "$key.jpg",
    /** Storage titles older builds wrote for this preset, if [titleVi] ever has to change. Rows
     * stored under one of these still resolve to this preset. */
    val legacyTitles: Set<String> = emptySet(),
) {
    fun toEntity(): ProgramEntity = ProgramEntity(
        titleVi = titleVi,
        imageAsset = imageAsset,
        durationWeeks = durationWeeks,
        sessionsPerWeek = daysPerWeek,
        level = level,
        equipment = equipmentLabel,
        tags = tags,
        goal = goal.name,
        splitTemplate = splitTemplate.name,
    )
}

/** What [ProgramPresets.paramsFor] resolves a program card into, before it becomes
 * `MonthlyPlanUserChoices` in the view model. */
data class ProgramGenerationParams(
    val goal: TrainingGoal,
    val level: ExerciseDifficulty,
    val splitTemplate: SplitTemplate,
    val daysPerWeek: Int,
    val equipmentProfile: String?,
    val sessionDurationTargetMinutes: Int,
    val customSplitDays: List<CustomSplitDay>?,
    val exclusionExerciseIds: Set<Long>,
)

object ProgramPresets {
    const val TAG_MUSCLE = "Tăng cơ"
    const val TAG_FAT_LOSS = "Giảm mỡ"
    const val TAG_HOME = "Tại nhà"
    const val TAG_GYM = "Phòng gym"
    const val TAG_BEGINNER = "Người mới"

    private const val GYM = "Phòng gym"

    /** High-impact, spinal-loading or technically demanding lifts left out of the joint-friendly program. */
    private val HIGH_IMPACT_OR_HEAVY_SPINAL = setOf(
        SeedExerciseNames.DEADLIFT,
        SeedExerciseNames.SQUAT,
        SeedExerciseNames.LEGS_FRONT_SQUAT,
        SeedExerciseNames.LEGS_SUMO_DEADLIFT,
        SeedExerciseNames.BACK_RACK_PULLS,
        SeedExerciseNames.BACK_GOOD_MORNING,
        SeedExerciseNames.BENT_OVER_ROW,
        SeedExerciseNames.BACK_REVERSE_GRIP_BB_ROW,
        SeedExerciseNames.DELT_SEATED_MILITARY_PRESS,
        SeedExerciseNames.DELT_UPRIGHT_ROW,
        SeedExerciseNames.LEGS_JUMP_SQUAT,
        SeedExerciseNames.CHEST_DIPS,
        SeedExerciseNames.TRICEPS_DIPS,
        SeedExerciseNames.TRICEPS_BENCH_DIPS,
        SeedExerciseNames.TRICEPS_SKULLCRUSHER,
        SeedExerciseNames.ABS_HANGING_LEG_RAISE,
        SeedExerciseNames.ABS_SITUP,
        SeedExerciseNames.BACK_PULLUPS,
        SeedExerciseNames.BACK_CHINUP,
        SeedExerciseNames.BACK_NEUTRAL_PULLUP,
    )

    val all: List<ProgramPreset> = listOf(
        // The first three are the original seed programs (same titles and stored values), so
        // existing installs keep their rows; their generation parameters now come from here.
        ProgramPreset(
            key = "fullbody_8w", titleVi = "Tăng cơ toàn thân 8 tuần", goal = TrainingGoal.HYPERTROPHY, level = "Trung cấp",
            splitTemplate = SplitTemplate.FULL_BODY, daysPerWeek = 4, durationWeeks = 8, equipmentLabel = GYM, equipmentProfile = null,
            tags = listOf(TAG_MUSCLE, TAG_GYM), imageAsset = "fullbody-8-tuan.jpg",
        ),
        ProgramPreset(
            key = "fatloss_home_30d", titleVi = "Giảm mỡ 30 ngày tại nhà", goal = TrainingGoal.GENERAL_FITNESS, level = "Mới bắt đầu",
            // Stored as PPL on older installs; a bodyweight Pull day has almost nothing to pick
            // from, so the program now runs as full-body circuits with a cardio finisher.
            splitTemplate = SplitTemplate.CUSTOM, daysPerWeek = 5, durationWeeks = 4, equipmentLabel = "Không thiết bị",
            equipmentProfile = EquipmentProfiles.NO_EQUIPMENT, tags = listOf(TAG_FAT_LOSS, TAG_HOME), sessionMinutes = 40,
            customSplitDays = listOf(
                CustomSplitDay("Circuit A", setOf(MuscleGroup.LEGS, MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.CARDIO)),
                CustomSplitDay("Circuit B", setOf(MuscleGroup.GLUTEUS, MuscleGroup.DELTOIDS, MuscleGroup.ABS, MuscleGroup.CARDIO)),
                CustomSplitDay("Circuit C", setOf(MuscleGroup.LEGS, MuscleGroup.TRICEPS, MuscleGroup.ABS, MuscleGroup.CARDIO)),
            ),
            imageAsset = "giam-mo-30-ngay.jpg",
        ),
        ProgramPreset(
            key = "strength_5x5", titleVi = "Sức mạnh cơ bản 5×5", goal = TrainingGoal.STRENGTH, level = "Mọi trình độ",
            splitTemplate = SplitTemplate.FULL_BODY, daysPerWeek = 3, durationWeeks = 12, equipmentLabel = "Tạ đòn", equipmentProfile = null,
            tags = listOf(TAG_MUSCLE, TAG_GYM), imageAsset = "suc-manh-5x5.jpg",
        ),
        ProgramPreset(
            key = "beginner_fullbody_3", titleVi = "Toàn thân cho người mới 3 buổi", goal = TrainingGoal.HYPERTROPHY, level = "Mới bắt đầu",
            splitTemplate = SplitTemplate.FULL_BODY, daysPerWeek = 3, durationWeeks = 8, equipmentLabel = GYM, equipmentProfile = null,
            tags = listOf(TAG_MUSCLE, TAG_GYM, TAG_BEGINNER), sessionMinutes = 50,
        ),
        ProgramPreset(
            key = "ppl_6", titleVi = "Push Pull Legs 6 buổi", goal = TrainingGoal.HYPERTROPHY, level = "Nâng cao",
            splitTemplate = SplitTemplate.PPL, daysPerWeek = 6, durationWeeks = 12, equipmentLabel = GYM, equipmentProfile = null,
            tags = listOf(TAG_MUSCLE, TAG_GYM), sessionMinutes = 70,
        ),
        ProgramPreset(
            key = "upper_lower_4", titleVi = "Upper/Lower 4 buổi", goal = TrainingGoal.HYPERTROPHY, level = "Trung cấp",
            splitTemplate = SplitTemplate.UPPER_LOWER, daysPerWeek = 4, durationWeeks = 8, equipmentLabel = GYM, equipmentProfile = null,
            tags = listOf(TAG_MUSCLE, TAG_GYM),
        ),
        ProgramPreset(
            key = "phul_4", titleVi = "PHUL: sức mạnh và cơ bắp", goal = TrainingGoal.HYPERTROPHY, level = "Trung cấp",
            splitTemplate = SplitTemplate.PHUL, daysPerWeek = 4, durationWeeks = 12, equipmentLabel = GYM, equipmentProfile = null,
            tags = listOf(TAG_MUSCLE, TAG_GYM), sessionMinutes = 70,
        ),
        ProgramPreset(
            key = "bro_split_5", titleVi = "Chia nhóm cơ 5 buổi", goal = TrainingGoal.HYPERTROPHY, level = "Trung cấp",
            splitTemplate = SplitTemplate.BRO_SPLIT, daysPerWeek = 5, durationWeeks = 8, equipmentLabel = GYM, equipmentProfile = null,
            tags = listOf(TAG_MUSCLE, TAG_GYM),
        ),
        ProgramPreset(
            key = "strength_upper_lower_4", titleVi = "Sức mạnh Upper/Lower 4 buổi", goal = TrainingGoal.STRENGTH, level = "Nâng cao",
            splitTemplate = SplitTemplate.UPPER_LOWER, daysPerWeek = 4, durationWeeks = 12, equipmentLabel = "Tạ đòn", equipmentProfile = null,
            tags = listOf(TAG_MUSCLE, TAG_GYM), sessionMinutes = 75,
        ),
        ProgramPreset(
            key = "glute_focus_4", titleVi = "Mông đùi săn chắc cho nữ", goal = TrainingGoal.HYPERTROPHY, level = "Mới bắt đầu",
            splitTemplate = SplitTemplate.CUSTOM, daysPerWeek = 4, durationWeeks = 8, equipmentLabel = GYM, equipmentProfile = null,
            tags = listOf(TAG_MUSCLE, TAG_GYM),
            customSplitDays = listOf(
                CustomSplitDay("Glutes & Hamstrings", setOf(MuscleGroup.GLUTEUS, MuscleGroup.LEGS, MuscleGroup.ABS)),
                CustomSplitDay("Upper Body", setOf(MuscleGroup.BACK, MuscleGroup.DELTOIDS, MuscleGroup.CHEST, MuscleGroup.TRICEPS)),
                CustomSplitDay("Glutes & Quads", setOf(MuscleGroup.GLUTEUS, MuscleGroup.LEGS)),
                CustomSplitDay("Glutes & Core", setOf(MuscleGroup.GLUTEUS, MuscleGroup.ABS, MuscleGroup.BACK)),
            ),
        ),
        ProgramPreset(
            key = "fatloss_gym_4", titleVi = "Giảm mỡ tại phòng gym", goal = TrainingGoal.GENERAL_FITNESS, level = "Mới bắt đầu",
            splitTemplate = SplitTemplate.CUSTOM, daysPerWeek = 4, durationWeeks = 8, equipmentLabel = GYM, equipmentProfile = null,
            tags = listOf(TAG_FAT_LOSS, TAG_GYM), sessionMinutes = 50,
            customSplitDays = listOf(
                CustomSplitDay("Full Body A", setOf(MuscleGroup.LEGS, MuscleGroup.BACK, MuscleGroup.CHEST, MuscleGroup.CARDIO)),
                CustomSplitDay("Full Body B", setOf(MuscleGroup.GLUTEUS, MuscleGroup.DELTOIDS, MuscleGroup.ABS, MuscleGroup.CARDIO)),
            ),
        ),
        ProgramPreset(
            key = "dumbbell_home_4", titleVi = "Tạ đơn tại nhà 4 buổi", goal = TrainingGoal.HYPERTROPHY, level = "Mới bắt đầu",
            splitTemplate = SplitTemplate.UPPER_LOWER, daysPerWeek = 4, durationWeeks = 8, equipmentLabel = "Tạ đơn",
            equipmentProfile = EquipmentProfiles.HOME_DUMBBELLS, tags = listOf(TAG_MUSCLE, TAG_HOME), sessionMinutes = 50,
        ),
        ProgramPreset(
            key = "bodyweight_home_3", titleVi = "Toàn thân không dụng cụ 3 buổi", goal = TrainingGoal.GENERAL_FITNESS, level = "Mới bắt đầu",
            splitTemplate = SplitTemplate.FULL_BODY, daysPerWeek = 3, durationWeeks = 4, equipmentLabel = "Không thiết bị",
            equipmentProfile = EquipmentProfiles.NO_EQUIPMENT, tags = listOf(TAG_HOME, TAG_BEGINNER), sessionMinutes = 35,
        ),
        ProgramPreset(
            key = "busy_2day", titleVi = "Bận rộn: 2 buổi mỗi tuần", goal = TrainingGoal.GENERAL_FITNESS, level = "Mới bắt đầu",
            splitTemplate = SplitTemplate.FULL_BODY, daysPerWeek = 2, durationWeeks = 12, equipmentLabel = GYM, equipmentProfile = null,
            tags = listOf(TAG_GYM, TAG_BEGINNER), sessionMinutes = 45,
        ),
        ProgramPreset(
            key = "joint_friendly_3", titleVi = "Nhẹ nhàng cho khớp 3 buổi", goal = TrainingGoal.GENERAL_FITNESS, level = "Mới bắt đầu",
            splitTemplate = SplitTemplate.FULL_BODY, daysPerWeek = 3, durationWeeks = 8, equipmentLabel = GYM, equipmentProfile = null,
            tags = listOf(TAG_GYM, TAG_BEGINNER), sessionMinutes = 40,
            excludeAdvanced = true, excludedExerciseNames = HIGH_IMPACT_OR_HEAVY_SPINAL,
        ),
    )

    private val byKey: Map<String, ProgramPreset> = all.associateBy { it.key }

    private val byStoredTitle: Map<String, ProgramPreset> =
        all.flatMap { preset -> (preset.legacyTitles + preset.titleVi).map { it to preset } }.toMap()

    /** The built-in program stored under [titleVi] (its current or a legacy storage title). */
    fun forTitle(titleVi: String): ProgramPreset? = byStoredTitle[titleVi.trim()]

    fun forKey(key: String?): ProgramPreset? = key?.let(byKey::get)

    /** W2-I — the stable key of a stored program row, or null for an imported program. */
    fun keyOf(program: ProgramEntity): String? = forTitle(program.titleVi)?.key

    /** Maps a program's stored equipment text to an [EquipmentProfiles] key, for programs
     * without a preset (imported files). Anything else counts as a full gym (null). */
    fun profileForEquipmentLabel(label: String): String? = when (label.trim()) {
        "Không thiết bị" -> EquipmentProfiles.NO_EQUIPMENT
        "Tạ đơn" -> EquipmentProfiles.HOME_DUMBBELLS
        else -> null
    }

    /** The stricter of two equipment profiles (see [EquipmentProfiles.stricter]). The user's own
     * answer limits what they own; the program's limits what it is about. */
    fun stricterProfile(a: String?, b: String?): String? = EquipmentProfiles.stricter(a, b)

    /** Ids in [catalog] a program must never pick. */
    fun exclusionIds(preset: ProgramPreset?, catalog: List<ExerciseEntity>): Set<Long> {
        if (preset == null) return emptySet()
        return catalog.filter { exercise ->
            exercise.nameVi in preset.excludedExerciseNames ||
                (preset.excludeAdvanced && exercise.difficultyCode == ExerciseDifficulty.ADVANCED.name)
        }.map { it.id }.toSet()
    }

    /** Resolves a program card into generator parameters. Built-in programs (matched by title)
     * use their preset; imported programs use the values stored on [program], and an imported
     * CUSTOM split (which carries no day definitions) falls back to the default split for its
     * day count instead of failing generation. */
    fun paramsFor(program: ProgramEntity, userEquipmentProfile: String?, catalog: List<ExerciseEntity>): ProgramGenerationParams {
        val preset = forTitle(program.titleVi)
        val days = (preset?.daysPerWeek ?: program.sessionsPerWeek).coerceIn(MIN_DAYS, MAX_DAYS)
        val storedSplit = SplitTemplate.entries.find { it.name == program.splitTemplate } ?: SplitTemplate.FULL_BODY
        var split = preset?.splitTemplate ?: storedSplit
        val customDays = preset?.customSplitDays?.takeIf { split == SplitTemplate.CUSTOM }
        if (split == SplitTemplate.CUSTOM && customDays.isNullOrEmpty()) split = defaultSplitTemplateFor(days)
        val programProfile = if (preset != null) preset.equipmentProfile else profileForEquipmentLabel(program.equipment)
        return ProgramGenerationParams(
            goal = preset?.goal ?: TrainingGoal.entries.find { it.name == program.goal } ?: TrainingGoal.HYPERTROPHY,
            level = ProgramDifficulty.exerciseDifficultyFor(preset?.level ?: program.level),
            splitTemplate = split,
            daysPerWeek = days,
            equipmentProfile = stricterProfile(programProfile, userEquipmentProfile),
            sessionDurationTargetMinutes = preset?.sessionMinutes ?: DEFAULT_SESSION_MINUTES,
            customSplitDays = if (split == SplitTemplate.CUSTOM) customDays else null,
            exclusionExerciseIds = exclusionIds(preset, catalog),
        )
    }

    /** Generator input for [preset] on its own equipment profile — backs the seeded "Xem trước"
     * week of programs without a hand-authored schedule, and the per-program tests. */
    fun generationInput(preset: ProgramPreset, catalog: List<ExerciseEntity>, today: LocalDate): MonthlyPlanGenerationInput {
        val params = paramsFor(preset.toEntity(), userEquipmentProfile = null, catalog = catalog)
        return MonthlyPlanGenerationInput(
            goal = params.goal,
            level = params.level,
            splitTemplate = params.splitTemplate,
            daysPerWeek = params.daysPerWeek,
            totalWeeks = 4,
            customSplitDays = params.customSplitDays,
            equipmentProfile = params.equipmentProfile,
            sessionDurationTargetMinutes = params.sessionDurationTargetMinutes,
            exclusionExerciseIds = params.exclusionExerciseIds,
            catalog = catalog,
            today = today,
        )
    }

    const val MIN_DAYS = 2
    const val MAX_DAYS = 6
    const val DEFAULT_SESSION_MINUTES = 60
}
