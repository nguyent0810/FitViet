package com.fitviet.app.domain

/**
 * r2-motion-polish — the "Kiểu chuyển động" choices of the custom exercise form. Each one is a
 * movement a gym-goer recognises ("Đẩy ngực nằm ghế", "Kéo xô") rather than a raw [MovementPattern],
 * and knows how it is usually set up with each piece of equipment the form offers: the body
 * position, the supports it needs (bench, rack, bars) and the catalog exercise it looks like.
 *
 * Only [MovementPattern], [BodyPosition] and the equipment codes are stored (v30 columns of
 * `exercises`, no schema change). [CustomMotionRules.motionOf] reads the choice back from them, so
 * within one implement no two motions share a (pattern, position) pair (checked by a unit test).
 */
enum class CustomMotion(val group: CustomMotionGroup, val pattern: MovementPattern) {
    // Legs & glutes
    SQUAT(CustomMotionGroup.LEGS, MovementPattern.SQUAT),
    LUNGE(CustomMotionGroup.LEGS, MovementPattern.LUNGE),
    HINGE(CustomMotionGroup.LEGS, MovementPattern.HINGE),
    HIP_THRUST(CustomMotionGroup.LEGS, MovementPattern.HINGE),
    LEG_EXTENSION(CustomMotionGroup.LEGS, MovementPattern.LEG_ISOLATION),
    LEG_CURL(CustomMotionGroup.LEGS, MovementPattern.LEG_ISOLATION),
    GLUTE_KICKBACK(CustomMotionGroup.LEGS, MovementPattern.LEG_ISOLATION),
    CALF_RAISE(CustomMotionGroup.LEGS, MovementPattern.CALF),

    // Push
    BENCH_PRESS(CustomMotionGroup.PUSH, MovementPattern.HORIZONTAL_PUSH),
    CHEST_PRESS(CustomMotionGroup.PUSH, MovementPattern.HORIZONTAL_PUSH),
    PUSH_UP(CustomMotionGroup.PUSH, MovementPattern.HORIZONTAL_PUSH),
    CHEST_FLY(CustomMotionGroup.PUSH, MovementPattern.CHEST_FLY),
    SHOULDER_PRESS(CustomMotionGroup.PUSH, MovementPattern.VERTICAL_PUSH),
    DIP(CustomMotionGroup.PUSH, MovementPattern.VERTICAL_PUSH),

    // Pull
    ROW(CustomMotionGroup.PULL, MovementPattern.HORIZONTAL_PULL),
    PULLDOWN(CustomMotionGroup.PULL, MovementPattern.VERTICAL_PULL),
    PULL_UP(CustomMotionGroup.PULL, MovementPattern.VERTICAL_PULL),

    // Arms & shoulders
    BICEPS_CURL(CustomMotionGroup.ARMS, MovementPattern.ARM_CURL),
    TRICEPS_EXTENSION(CustomMotionGroup.ARMS, MovementPattern.ARM_EXTENSION),
    TRICEPS_KICKBACK(CustomMotionGroup.ARMS, MovementPattern.ARM_EXTENSION),
    LATERAL_RAISE(CustomMotionGroup.ARMS, MovementPattern.SHOULDER_ISOLATION),
    REAR_DELT_FLY(CustomMotionGroup.ARMS, MovementPattern.SHOULDER_ISOLATION),
    WRIST_CURL(CustomMotionGroup.ARMS, MovementPattern.GRIP),

    // Core
    CRUNCH(CustomMotionGroup.CORE, MovementPattern.CORE_FLEXION),
    LEG_RAISE(CustomMotionGroup.CORE, MovementPattern.CORE_FLEXION),
    PLANK(CustomMotionGroup.CORE, MovementPattern.CORE_ANTI_EXTENSION),
    SIDE_BEND(CustomMotionGroup.CORE, MovementPattern.CORE_LATERAL),
    TWIST(CustomMotionGroup.CORE, MovementPattern.CORE_ROTATION),
    ANTI_ROTATION(CustomMotionGroup.CORE, MovementPattern.CORE_ANTI_ROTATION),

    // Full body & conditioning
    CARRY(CustomMotionGroup.FULL_BODY, MovementPattern.CARRY),
    JUMP(CustomMotionGroup.FULL_BODY, MovementPattern.PLYOMETRIC),
    CARDIO(CustomMotionGroup.FULL_BODY, MovementPattern.CARDIO),
    STRETCH(CustomMotionGroup.FULL_BODY, MovementPattern.MOBILITY),
}

/** Section headers of the picker, in display order. */
enum class CustomMotionGroup { LEGS, PUSH, PULL, ARMS, CORE, FULL_BODY }

/**
 * How [motion] is set up with one implement: the body position to store, the supports to add after
 * the implement in `equipmentCodes`, and [lookalike], words from the catalog exercise it resembles.
 * The animation's per-family keyword rules read those words (the stored row has no catalog key), so
 * a custom "Duỗi tay sau" with a cable animates as a pushdown and with a dumbbell as an overhead
 * extension. [animateWith] draws a stand-in implement when the animation has no version of the move
 * with the chosen one (a kettlebell glute bridge is drawn with a dumbbell); it only affects the
 * drawing, never the stored equipment.
 */
data class CustomMotionSetup(
    val position: BodyPosition,
    val supports: List<EquipmentType> = emptyList(),
    val lookalike: String? = null,
    val animateWith: EquipmentType? = null,
)

/** What the animation of a stored custom row is derived from: look-alike words and the equipment to draw. */
data class CustomMotionLook(val lookalike: String?, val equipmentCodes: List<String>)

object CustomMotionRules {

    /** The equipment chips' stored values (Vietnamese literals) → the implement code. */
    fun equipmentType(literal: String): EquipmentType = when (literal.trim()) {
        "Tạ đơn" -> EquipmentType.DUMBBELL
        "Tạ đòn" -> EquipmentType.BARBELL
        "Máy tập" -> EquipmentType.MACHINE
        "Máy cáp" -> EquipmentType.CABLE
        "Dây kháng lực" -> EquipmentType.BAND
        "Tạ ấm" -> EquipmentType.KETTLEBELL
        else -> EquipmentType.BODYWEIGHT
    }

    private val FREE_WEIGHTS = setOf(EquipmentType.DUMBBELL, EquipmentType.BARBELL, EquipmentType.KETTLEBELL)
    private val PULLEYS = setOf(EquipmentType.CABLE, EquipmentType.BAND)

    /** How [motion] is set up with [implement] (see [CustomMotionSetup]). */
    fun setup(motion: CustomMotion, implement: EquipmentType): CustomMotionSetup {
        val free = implement in FREE_WEIGHTS
        val pulley = implement in PULLEYS
        return when (motion) {
            CustomMotion.SQUAT -> when (implement) {
                EquipmentType.BARBELL -> CustomMotionSetup(BodyPosition.STANDING, listOf(EquipmentType.RACK), "barbell-squat")
                EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "machine-hack-squat")
                EquipmentType.KETTLEBELL -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "goblet-squat")
                EquipmentType.DUMBBELL -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "dumbbell-squat")
                else -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "bodyweight-squat")
            }
            CustomMotion.LUNGE -> CustomMotionSetup(
                BodyPosition.LUNGE_STANCE,
                if (implement == EquipmentType.BARBELL) listOf(EquipmentType.RACK) else emptyList(),
                "reverse-lunge",
            )
            CustomMotion.HINGE -> when (implement) {
                EquipmentType.KETTLEBELL -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "kettlebell-swing")
                EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "smith-machine-romanian-deadlift", animateWith = EquipmentType.SMITH_MACHINE)
                else -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "romanian-deadlift")
            }
            CustomMotion.HIP_THRUST -> when (implement) {
                EquipmentType.BARBELL, EquipmentType.DUMBBELL -> CustomMotionSetup(BodyPosition.SUPINE, listOf(EquipmentType.BENCH), "hip-thrust")
                EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.SUPINE, lookalike = "hip-thrust-machine")
                EquipmentType.CABLE -> CustomMotionSetup(BodyPosition.SUPINE, lookalike = "banded-glute-bridge", animateWith = EquipmentType.BAND)
                EquipmentType.KETTLEBELL -> CustomMotionSetup(BodyPosition.SUPINE, lookalike = "dumbbell-glute-bridge", animateWith = EquipmentType.DUMBBELL)
                else -> CustomMotionSetup(BodyPosition.SUPINE, lookalike = "glute-bridge")
            }
            CustomMotion.LEG_EXTENSION -> CustomMotionSetup(BodyPosition.SEATED, lookalike = "leg-extensions")
            CustomMotion.LEG_CURL -> when (implement) {
                EquipmentType.DUMBBELL -> CustomMotionSetup(BodyPosition.PRONE, listOf(EquipmentType.BENCH), "dumbbell-lying-leg-curl")
                else -> CustomMotionSetup(BodyPosition.PRONE, lookalike = "lying-leg-curls")
            }
            CustomMotion.GLUTE_KICKBACK -> when (implement) {
                EquipmentType.CABLE -> CustomMotionSetup(BodyPosition.QUADRUPED, lookalike = "kneeling-cable-glute-kickback")
                EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.BENT_OVER, lookalike = "machine-glute-kickback")
                EquipmentType.BODYWEIGHT, EquipmentType.BAND -> CustomMotionSetup(BodyPosition.QUADRUPED, lookalike = "glute-kickback")
                // A weight behind the knee: drawn as the bodyweight kickback.
                else -> CustomMotionSetup(BodyPosition.QUADRUPED, lookalike = "glute-kickback", animateWith = EquipmentType.BODYWEIGHT)
            }
            CustomMotion.CALF_RAISE -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "calf-raise")
            CustomMotion.BENCH_PRESS -> CustomMotionSetup(BodyPosition.SUPINE, listOf(EquipmentType.BENCH), "bench-press")
            CustomMotion.CHEST_PRESS -> CustomMotionSetup(
                BodyPosition.SEATED,
                if (implement == EquipmentType.MACHINE) emptyList() else listOf(EquipmentType.BENCH),
                if (implement == EquipmentType.MACHINE) "machine-bench-press" else "seated-cable-chest-press",
            )
            CustomMotion.PUSH_UP -> CustomMotionSetup(BodyPosition.PLANK, lookalike = "pushups")
            CustomMotion.CHEST_FLY -> when {
                // Flyes are a dumbbell move: a barbell or kettlebell choice is drawn with dumbbells.
                free -> CustomMotionSetup(
                    BodyPosition.SUPINE,
                    listOf(EquipmentType.BENCH),
                    "dumbbell-flyes",
                    animateWith = if (implement == EquipmentType.DUMBBELL) null else EquipmentType.DUMBBELL,
                )
                implement == EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.SEATED, lookalike = "butterfly")
                else -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "cable-fly")
            }
            CustomMotion.SHOULDER_PRESS -> when (implement) {
                EquipmentType.DUMBBELL, EquipmentType.BARBELL, EquipmentType.CABLE ->
                    CustomMotionSetup(BodyPosition.SEATED, listOf(EquipmentType.BENCH), "shoulder-press")
                EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.SEATED, lookalike = "machine-shoulder-press")
                else -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "standing-dumbbell-shoulder-press")
            }
            CustomMotion.DIP -> CustomMotionSetup(BodyPosition.SUPPORT, listOf(EquipmentType.DIP_BARS), "dips-chest-version")
            CustomMotion.ROW -> when {
                implement == EquipmentType.BODYWEIGHT -> CustomMotionSetup(BodyPosition.SUPINE, listOf(EquipmentType.LOW_BAR), "inverted-row")
                free -> CustomMotionSetup(BodyPosition.BENT_OVER, lookalike = "bent-over-barbell-row")
                implement == EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.SEATED, lookalike = "seated-machine-row")
                else -> CustomMotionSetup(BodyPosition.SEATED, lookalike = "seated-cable-rows")
            }
            CustomMotion.PULLDOWN -> when (implement) {
                EquipmentType.BAND -> CustomMotionSetup(BodyPosition.KNEELING, lookalike = "resistance-band-lat-pulldown")
                EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.SEATED, lookalike = "wide-grip-lat-pulldown", animateWith = EquipmentType.CABLE)
                else -> CustomMotionSetup(BodyPosition.SEATED, lookalike = "wide-grip-lat-pulldown")
            }
            CustomMotion.PULL_UP -> CustomMotionSetup(BodyPosition.HANGING, listOf(EquipmentType.PULL_UP_BAR), "pull-up")
            CustomMotion.BICEPS_CURL -> when (implement) {
                EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.SEATED, lookalike = "machine-bicep-curl")
                else -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "curl")
            }
            CustomMotion.TRICEPS_EXTENSION -> when {
                pulley -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "triceps-pushdown")
                implement == EquipmentType.BARBELL -> CustomMotionSetup(BodyPosition.SUPINE, listOf(EquipmentType.BENCH), "lying-barbell-triceps-extension")
                implement == EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.SEATED, lookalike = "machine-triceps-extension")
                implement == EquipmentType.BODYWEIGHT -> CustomMotionSetup(BodyPosition.PLANK, lookalike = "diamond-push-up")
                else -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "overhead-triceps-extension")
            }
            CustomMotion.TRICEPS_KICKBACK -> CustomMotionSetup(BodyPosition.BENT_OVER, lookalike = "triceps-kickback")
            CustomMotion.LATERAL_RAISE -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "lateral-raise")
            CustomMotion.REAR_DELT_FLY -> when (implement) {
                EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.SEATED, lookalike = "reverse-pec-deck")
                EquipmentType.CABLE -> CustomMotionSetup(BodyPosition.BENT_OVER, lookalike = "bent-over-single-arm-cable-rear-delt-raise")
                else -> CustomMotionSetup(BodyPosition.BENT_OVER, lookalike = "bent-over-dumbbell-reverse-fly")
            }
            CustomMotion.WRIST_CURL -> when (implement) {
                EquipmentType.BARBELL -> CustomMotionSetup(BodyPosition.KNEELING, listOf(EquipmentType.BENCH), "palms-up-barbell-wrist-curl-over-a-bench")
                EquipmentType.BAND, EquipmentType.BODYWEIGHT -> CustomMotionSetup(BodyPosition.SEATED, lookalike = "band-wrist-curl")
                else -> CustomMotionSetup(BodyPosition.SEATED, listOf(EquipmentType.BENCH), "wrist-curl")
            }
            CustomMotion.CRUNCH -> when {
                pulley -> CustomMotionSetup(BodyPosition.KNEELING, lookalike = "cable-crunch")
                implement == EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.SEATED, lookalike = "ab-crunch-machine")
                free -> CustomMotionSetup(BodyPosition.SUPINE, lookalike = "weighted-crunch")
                else -> CustomMotionSetup(BodyPosition.SUPINE, lookalike = "crunches")
            }
            CustomMotion.LEG_RAISE -> CustomMotionSetup(BodyPosition.HANGING, listOf(EquipmentType.PULL_UP_BAR), "hanging-leg-raise")
            CustomMotion.PLANK -> CustomMotionSetup(BodyPosition.PLANK, lookalike = "plank")
            CustomMotion.SIDE_BEND -> when (implement) {
                EquipmentType.BODYWEIGHT, EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.SIDE_LYING, lookalike = "straight-arm-side-plank")
                EquipmentType.CABLE, EquipmentType.BAND -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "low-cable-side-bend")
                else -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "dumbbell-side-bend")
            }
            CustomMotion.TWIST -> when {
                pulley || implement == EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "cable-woodchop")
                else -> CustomMotionSetup(BodyPosition.SEATED, lookalike = "russian-twist")
            }
            CustomMotion.ANTI_ROTATION -> when {
                pulley || implement == EquipmentType.MACHINE -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "pallof-press")
                else -> CustomMotionSetup(BodyPosition.PLANK, lookalike = "plank-shoulder-tap")
            }
            CustomMotion.CARRY -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "farmers-walk")
            CustomMotion.JUMP -> CustomMotionSetup(
                BodyPosition.STANDING,
                if (implement == EquipmentType.BARBELL) listOf(EquipmentType.RACK) else emptyList(),
                "jump-squat",
            )
            CustomMotion.CARDIO -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "jumping-jack")
            CustomMotion.STRETCH -> CustomMotionSetup(BodyPosition.STANDING, lookalike = "standing-hamstring-stretch")
        }
    }

    /** The v30 fields to store for [motion] done with the equipment chip [equipmentLiteral]. */
    fun equipmentCodes(motion: CustomMotion?, equipmentLiteral: String): List<String> {
        val implement = equipmentType(equipmentLiteral)
        val supports = motion?.let { setup(it, implement).supports }.orEmpty()
        return (listOf(implement) + supports).distinct().map { it.name }
    }

    /** The choice a stored row was saved with, or null (not set, or not one of the form's choices). */
    fun motionOf(pattern: String, position: String, equipmentCodes: List<String>): CustomMotion? {
        val p = MovementPattern.fromCode(pattern) ?: return null
        val implement = EquipmentType.primaryOf(equipmentCodes) ?: EquipmentType.BODYWEIGHT
        return CustomMotion.entries.firstOrNull { it.pattern == p && setup(it, implement).position.name == position }
    }

    /**
     * The animation inputs of a stored custom row: its look-alike words and the equipment to draw (the
     * stored codes, with the main implement swapped for [CustomMotionSetup.animateWith] when set). Null
     * when the row carries no form choice.
     */
    fun lookOf(pattern: String, position: String, equipmentCodes: List<String>): CustomMotionLook? {
        val motion = motionOf(pattern, position, equipmentCodes) ?: return null
        val implement = EquipmentType.primaryOf(equipmentCodes) ?: EquipmentType.BODYWEIGHT
        val setup = setup(motion, implement)
        val codes = setup.animateWith?.let { stand -> equipmentCodes.map { if (it == implement.name) stand.name else it } } ?: equipmentCodes
        return CustomMotionLook(setup.lookalike, codes)
    }

    /**
     * Likely movements for a muscle group and equipment, best first (at most [limit]). The first one
     * pre-fills the form. [movementType] ranks single-joint moves first for "Đơn khớp".
     */
    fun suggestions(group: MuscleGroup, equipmentLiteral: String, movementType: MovementType = MovementType.COMPOUND, limit: Int = 3): List<CustomMotion> {
        val implement = equipmentType(equipmentLiteral)
        val isolation = movementType == MovementType.ISOLATION
        val machine = implement == EquipmentType.MACHINE
        val pulley = implement in PULLEYS
        val bodyweight = implement == EquipmentType.BODYWEIGHT
        val list = when (group) {
            MuscleGroup.CHEST -> when {
                isolation -> listOf(CustomMotion.CHEST_FLY, CustomMotion.BENCH_PRESS, CustomMotion.PUSH_UP)
                bodyweight -> listOf(CustomMotion.PUSH_UP, CustomMotion.DIP, CustomMotion.CHEST_FLY)
                machine -> listOf(CustomMotion.CHEST_PRESS, CustomMotion.CHEST_FLY, CustomMotion.BENCH_PRESS)
                pulley -> listOf(CustomMotion.CHEST_FLY, CustomMotion.CHEST_PRESS, CustomMotion.BENCH_PRESS)
                else -> listOf(CustomMotion.BENCH_PRESS, CustomMotion.CHEST_FLY, CustomMotion.PUSH_UP)
            }
            MuscleGroup.BACK -> when {
                bodyweight -> listOf(CustomMotion.PULL_UP, CustomMotion.ROW, CustomMotion.HINGE)
                machine || pulley -> if (isolation) listOf(CustomMotion.PULLDOWN, CustomMotion.ROW, CustomMotion.REAR_DELT_FLY)
                    else listOf(CustomMotion.PULLDOWN, CustomMotion.ROW, CustomMotion.PULL_UP)
                else -> listOf(CustomMotion.ROW, CustomMotion.HINGE, CustomMotion.PULL_UP)
            }
            MuscleGroup.LEGS -> when {
                isolation && machine -> listOf(CustomMotion.LEG_EXTENSION, CustomMotion.LEG_CURL, CustomMotion.CALF_RAISE)
                isolation -> listOf(CustomMotion.LEG_CURL, CustomMotion.LEG_EXTENSION, CustomMotion.CALF_RAISE)
                machine -> listOf(CustomMotion.SQUAT, CustomMotion.LEG_EXTENSION, CustomMotion.LEG_CURL)
                else -> listOf(CustomMotion.SQUAT, CustomMotion.LUNGE, CustomMotion.HINGE)
            }
            MuscleGroup.GLUTEUS -> when {
                pulley || isolation -> listOf(CustomMotion.GLUTE_KICKBACK, CustomMotion.HIP_THRUST, CustomMotion.HINGE)
                implement == EquipmentType.KETTLEBELL -> listOf(CustomMotion.HINGE, CustomMotion.HIP_THRUST, CustomMotion.LUNGE)
                else -> listOf(CustomMotion.HIP_THRUST, CustomMotion.HINGE, CustomMotion.LUNGE)
            }
            MuscleGroup.DELTOIDS ->
                if (isolation) listOf(CustomMotion.LATERAL_RAISE, CustomMotion.REAR_DELT_FLY, CustomMotion.SHOULDER_PRESS)
                else listOf(CustomMotion.SHOULDER_PRESS, CustomMotion.LATERAL_RAISE, CustomMotion.REAR_DELT_FLY)
            MuscleGroup.BICEPS -> listOf(CustomMotion.BICEPS_CURL, CustomMotion.ROW, CustomMotion.PULL_UP)
            MuscleGroup.TRICEPS -> when {
                bodyweight -> listOf(CustomMotion.DIP, CustomMotion.TRICEPS_EXTENSION, CustomMotion.PUSH_UP)
                implement == EquipmentType.DUMBBELL -> listOf(CustomMotion.TRICEPS_EXTENSION, CustomMotion.TRICEPS_KICKBACK, CustomMotion.DIP)
                else -> listOf(CustomMotion.TRICEPS_EXTENSION, CustomMotion.TRICEPS_KICKBACK, CustomMotion.BENCH_PRESS)
            }
            MuscleGroup.FOREARM -> listOf(CustomMotion.WRIST_CURL, CustomMotion.CARRY, CustomMotion.BICEPS_CURL)
            MuscleGroup.ABS -> when {
                pulley -> listOf(CustomMotion.CRUNCH, CustomMotion.TWIST, CustomMotion.ANTI_ROTATION)
                machine -> listOf(CustomMotion.CRUNCH, CustomMotion.TWIST, CustomMotion.LEG_RAISE)
                bodyweight -> listOf(CustomMotion.CRUNCH, CustomMotion.PLANK, CustomMotion.LEG_RAISE)
                else -> listOf(CustomMotion.CRUNCH, CustomMotion.TWIST, CustomMotion.SIDE_BEND)
            }
            MuscleGroup.FUNCTIONAL -> when (implement) {
                EquipmentType.KETTLEBELL -> listOf(CustomMotion.HINGE, CustomMotion.CARRY, CustomMotion.SQUAT)
                EquipmentType.DUMBBELL -> listOf(CustomMotion.CARRY, CustomMotion.SQUAT, CustomMotion.LUNGE)
                EquipmentType.BARBELL -> listOf(CustomMotion.HINGE, CustomMotion.SQUAT, CustomMotion.JUMP)
                EquipmentType.CABLE, EquipmentType.BAND -> listOf(CustomMotion.TWIST, CustomMotion.ROW, CustomMotion.SQUAT)
                else -> listOf(CustomMotion.JUMP, CustomMotion.CARDIO, CustomMotion.SQUAT)
            }
            MuscleGroup.CARDIO -> listOf(CustomMotion.CARDIO, CustomMotion.JUMP, CustomMotion.CARRY)
            MuscleGroup.STRETCHING -> listOf(CustomMotion.STRETCH, CustomMotion.PLANK, CustomMotion.LUNGE)
        }
        return list.distinct().take(limit)
    }

    /** The movement to pre-fill, or null when nothing fits. */
    fun suggest(group: MuscleGroup, equipmentLiteral: String, movementType: MovementType = MovementType.COMPOUND): CustomMotion? =
        suggestions(group, equipmentLiteral, movementType, limit = 1).firstOrNull()
}
