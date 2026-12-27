package com.fitviet.app.domain

/**
 * R2 library expansion (schema v30) — structured classification of an exercise, next to the older
 * [MuscleGroup] / [MovementType] / [ExerciseDifficulty] codes. Every value is stored by `.name` in a
 * TEXT column of `exercises` (empty string = unknown, e.g. a custom exercise or a row seeded before
 * v30 that the next seed pass has not refreshed yet), so renaming a constant is a data migration.
 *
 * [MovementPattern] is the axis the library filter "Mẫu chuyển động" uses and the one the runtime
 * exercise animation picks its template from, so it describes the joint action, not the target
 * muscle. The other enums record what an animation (or a future equipment-aware generator) needs
 * to know about how the exercise is set up.
 */
enum class MovementPattern(val family: PatternFamily) {
    SQUAT(PatternFamily.LOWER),
    HINGE(PatternFamily.LOWER),
    LUNGE(PatternFamily.LOWER),
    HORIZONTAL_PUSH(PatternFamily.PUSH),
    VERTICAL_PUSH(PatternFamily.PUSH),
    HORIZONTAL_PULL(PatternFamily.PULL),
    VERTICAL_PULL(PatternFamily.PULL),
    CARRY(PatternFamily.FULL_BODY),
    CORE_ANTI_EXTENSION(PatternFamily.CORE),
    CORE_ANTI_ROTATION(PatternFamily.CORE),
    CORE_LATERAL(PatternFamily.CORE),
    CORE_FLEXION(PatternFamily.CORE),
    CORE_ROTATION(PatternFamily.CORE),
    ARM_CURL(PatternFamily.ISOLATION),
    ARM_EXTENSION(PatternFamily.ISOLATION),
    GRIP(PatternFamily.ISOLATION),
    CHEST_FLY(PatternFamily.ISOLATION),
    SHOULDER_ISOLATION(PatternFamily.ISOLATION),
    LEG_ISOLATION(PatternFamily.ISOLATION),
    CALF(PatternFamily.ISOLATION),
    PLYOMETRIC(PatternFamily.FULL_BODY),
    OLYMPIC(PatternFamily.FULL_BODY),
    CARDIO(PatternFamily.CONDITIONING),
    MOBILITY(PatternFamily.CONDITIONING),
    ;

    companion object {
        fun fromCode(code: String?): MovementPattern? = code?.takeIf { it.isNotEmpty() }?.let { c -> entries.firstOrNull { it.name == c } }
    }
}

/** Coarse grouping of [MovementPattern] for the filter sheet's section order. */
enum class PatternFamily { LOWER, PUSH, PULL, CORE, ISOLATION, FULL_BODY, CONDITIONING }

/**
 * Concrete equipment. An exercise stores an ordered list (`equipmentCodes`): the implement that
 * carries the load first, then what it needs around it (bench, rack, box). There is deliberately no
 * "other": [MACHINE] and [STRONGMAN_IMPLEMENT] name the specific item in the Vietnamese display text.
 * [isAccessory] marks supports that are never the main implement of a filterable exercise.
 */
enum class EquipmentType(val isAccessory: Boolean = false) {
    BODYWEIGHT,
    BARBELL,
    EZ_BAR,
    TRAP_BAR,
    DUMBBELL,
    KETTLEBELL,
    PLATE,
    CABLE,
    MACHINE,
    SMITH_MACHINE,
    BAND,
    MEDICINE_BALL,
    STABILITY_BALL,
    BOSU_BALL,
    FOAM_ROLLER,
    BENCH(isAccessory = true),
    BOX,
    RACK(isAccessory = true),
    PULL_UP_BAR,
    DIP_BARS,
    RINGS,
    SUSPENSION,
    LANDMINE,
    SLED,
    BATTLE_ROPE,
    CLIMBING_ROPE,
    JUMP_ROPE,
    AB_WHEEL,
    TREADMILL,
    STATIONARY_BIKE,
    ROWER,
    ELLIPTICAL,
    STAIR_CLIMBER,
    SANDBAG,
    STRONGMAN_IMPLEMENT,
    STRAP,
    STICK,
    HYPER_BENCH,
    GHD,
    WRIST_ROLLER,
    WEIGHT_BELT(isAccessory = true),
    CHAINS(isAccessory = true),
    LOW_BAR,
    ;

    /** The coarse bucket the older filter and "Bài thay thế" scoring used. */
    val category: EquipmentCategory
        get() = when (this) {
            BODYWEIGHT, PULL_UP_BAR, DIP_BARS, RINGS, SUSPENSION, BOX, BENCH, LOW_BAR, HYPER_BENCH, GHD,
            AB_WHEEL, STABILITY_BALL, BOSU_BALL, FOAM_ROLLER, STRAP, STICK, JUMP_ROPE, CLIMBING_ROPE -> EquipmentCategory.BODYWEIGHT
            DUMBBELL, KETTLEBELL -> EquipmentCategory.DUMBBELL
            BARBELL, EZ_BAR, TRAP_BAR, PLATE, LANDMINE, RACK, CHAINS, WEIGHT_BELT -> EquipmentCategory.BARBELL
            MACHINE, SMITH_MACHINE, TREADMILL, STATIONARY_BIKE, ROWER, ELLIPTICAL, STAIR_CLIMBER -> EquipmentCategory.MACHINE
            CABLE -> EquipmentCategory.CABLE
            BAND -> EquipmentCategory.BAND
            MEDICINE_BALL, SLED, BATTLE_ROPE, SANDBAG, STRONGMAN_IMPLEMENT, WRIST_ROLLER -> EquipmentCategory.OTHER
        }

    companion object {
        fun fromCode(code: String?): EquipmentType? = code?.takeIf { it.isNotEmpty() }?.let { c -> entries.firstOrNull { it.name == c } }

        /** The main implement of an exercise: its first non-accessory code, else its first code. */
        fun primaryOf(codes: List<String>): EquipmentType? {
            val types = codes.mapNotNull(::fromCode)
            return types.firstOrNull { !it.isAccessory } ?: types.firstOrNull()
        }
    }
}

enum class Laterality { BILATERAL, UNILATERAL, ALTERNATING }

/** Body position during the working part of the rep. Incline/decline bench work is [SUPINE] with
 * an angle in `inclineDeg`. */
enum class BodyPosition {
    STANDING, BENT_OVER, SEATED, SUPINE, PRONE, SIDE_LYING, KNEELING, HALF_KNEELING, QUADRUPED, PLANK,
    HANGING, SUPPORT, INVERTED, LUNGE_STANCE,
}

enum class GripType { PRONATED, SUPINATED, NEUTRAL, MIXED, ROTATING }

enum class GripWidth { NARROW, SHOULDER, WIDE }

enum class StanceWidth { NARROW, HIP, SHOULDER, WIDE, SPLIT, STAGGERED, SINGLE_LEG }
