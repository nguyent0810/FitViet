package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.domain.MuscleRegion

/**
 * Movement-pattern templates. Each turns a handful of parameters into a full [MotionSpec], solving
 * the geometry so the biomechanics hold by construction (bar over midfoot, straight arms where they
 * must be straight, feet planted). Pattern keys are the lower-case names of the library's
 * [com.fitviet.app.domain.MovementPattern] (domain/ExerciseTaxonomy.kt) so catalog rows map to specs
 * automatically (all 24, same order). Templates live in one file per pattern family (Patterns*.kt);
 * see the design doc, docs/research/2026-12-27-exercise-motion-system.md.
 */
enum class MovementPattern(val key: String) {
    SQUAT("squat"),
    HINGE("hinge"),
    LUNGE("lunge"),
    HORIZONTAL_PUSH("horizontal_push"),
    VERTICAL_PUSH("vertical_push"),
    HORIZONTAL_PULL("horizontal_pull"),
    VERTICAL_PULL("vertical_pull"),
    CARRY("carry"),
    CORE_ANTI_EXTENSION("core_anti_extension"),
    CORE_ANTI_ROTATION("core_anti_rotation"),
    CORE_LATERAL("core_lateral"),
    CORE_FLEXION("core_flexion"),
    CORE_ROTATION("core_rotation"),
    ARM_CURL("arm_curl"),
    ARM_EXTENSION("arm_extension"),
    GRIP("grip"),
    CHEST_FLY("chest_fly"),
    SHOULDER_ISOLATION("shoulder_isolation"),
    LEG_ISOLATION("leg_isolation"),
    CALF("calf"),
    PLYOMETRIC("plyometric"),
    OLYMPIC("olympic"),
    CARDIO("cardio"),
    MOBILITY("mobility"),
    ;

    companion object {
        fun of(key: String): MovementPattern? = entries.firstOrNull { it.key == key }
    }
}

enum class BodyPosition(val key: String) {
    // Same names as the library's com.fitviet.app.domain.BodyPosition.
    STANDING("standing"), BENT_OVER("bent_over"), SEATED("seated"), SUPINE("supine"), PRONE("prone"), SIDE_LYING("side_lying"),
    KNEELING("kneeling"), HALF_KNEELING("half_kneeling"), QUADRUPED("quadruped"), PLANK("plank"), HANGING("hanging"),
    SUPPORT("support"), INVERTED("inverted"), LUNGE_STANCE("lunge_stance");

    companion object {
        fun of(key: String?): BodyPosition? = entries.firstOrNull { it.key == key }
    }
}

/** The load-carrying implement: the library's [com.fitviet.app.domain.EquipmentType] names, lower case. */
enum class Implement(val key: String) {
    BODYWEIGHT("bodyweight"), BARBELL("barbell"), EZ_BAR("ez_bar"), TRAP_BAR("trap_bar"), DUMBBELL("dumbbell"),
    KETTLEBELL("kettlebell"), PLATE("plate"), CABLE("cable"), MACHINE("machine"), SMITH_MACHINE("smith_machine"),
    BAND("band"), MEDICINE_BALL("medicine_ball"), STABILITY_BALL("stability_ball"), BOSU_BALL("bosu_ball"),
    FOAM_ROLLER("foam_roller"), BENCH("bench"), BOX("box"), RACK("rack"), PULL_UP_BAR("pull_up_bar"),
    DIP_BARS("dip_bars"), RINGS("rings"), SUSPENSION("suspension"), LANDMINE("landmine"), SLED("sled"),
    BATTLE_ROPE("battle_rope"), CLIMBING_ROPE("climbing_rope"), JUMP_ROPE("jump_rope"), AB_WHEEL("ab_wheel"),
    TREADMILL("treadmill"), STATIONARY_BIKE("stationary_bike"), ROWER("rower"), ELLIPTICAL("elliptical"),
    STAIR_CLIMBER("stair_climber"), SANDBAG("sandbag"), STRONGMAN_IMPLEMENT("strongman_implement"), STRAP("strap"),
    STICK("stick"), HYPER_BENCH("hyper_bench"), GHD("ghd"), WRIST_ROLLER("wrist_roller"), WEIGHT_BELT("weight_belt"),
    CHAINS("chains"), LOW_BAR("low_bar"),
    ;

    companion object {
        fun of(key: String?): Implement? = entries.firstOrNull { it.key == key }
    }
}

/** Template parameters: numbers and words by name, with per-template defaults. */
class MotionParams(private val values: Map<String, Any?> = emptyMap()) {
    fun f(key: String, default: Float): Float = (values[key] as? Number)?.toFloat() ?: default
    fun s(key: String, default: String): String = values[key] as? String ?: default
    operator fun contains(key: String) = key in values
    fun with(other: Map<String, Any?>) = MotionParams(values + other)
    fun with(other: MotionParams) = MotionParams(values + other.values)
    val keys: Set<String> get() = values.keys
    val map: Map<String, Any?> get() = values
    override fun toString() = values.toString()
}

/** Seconds for each part of a rep. Defaults follow the common 2-0-1 tempo with short turnarounds. */
data class Tempo(val ecc: Float = 2f, val pause: Float = 0.25f, val con: Float = 1f, val hold: Float = 0.5f) {
    companion object {
        fun from(p: MotionParams, d: Tempo) = Tempo(p.f("ecc", d.ecc), p.f("pause", d.pause), p.f("con", d.con), p.f("hold", d.hold))
    }
}

/**
 * What a template needs to know about one exercise. Besides template-specific numbers, [params] may
 * carry the generic words [MotionDerivation] fills in from the catalog row: `variant` (which move of
 * the pattern, e.g. `lateral_raise`), `grip` (`narrow` / `shoulder` / `wide`), `gripType`
 * (`supinated` / `pronated` / `neutral` / `mixed` / `rotating`), `stance` (`narrow` / `hip` /
 * `shoulder` / `wide` / `split` / `staggered` / `single_leg`), `incline` (degrees) and `side`
 * (`both` / `one` / `alternate`). [equipment] is the row's full equipment list (bench, box, rack…).
 */
data class PatternRequest(
    val id: String,
    val pattern: MovementPattern,
    val position: BodyPosition? = null,
    val implement: Implement? = null,
    val params: MotionParams = MotionParams(),
    val primary: Set<MuscleRegion>? = null,
    val secondary: Set<MuscleRegion>? = null,
    val camera: Camera? = null,
    val equipment: Set<Implement> = emptySet(),
) {
    val variant: String? get() = params.s("variant", "").ifEmpty { null }
    fun has(e: Implement) = implement == e || e in equipment
}

object MotionPatterns {

    /** Builds the spec for [req], or throws [IllegalArgumentException] when no template fits. */
    fun build(req: PatternRequest): MotionSpec {
        val base = when (req.pattern) {
            MovementPattern.SQUAT, MovementPattern.LUNGE, MovementPattern.CALF -> LowerPatterns.build(req)
            MovementPattern.HINGE, MovementPattern.LEG_ISOLATION -> HingePatterns.build(req)
            MovementPattern.HORIZONTAL_PUSH, MovementPattern.VERTICAL_PUSH, MovementPattern.CHEST_FLY -> PushPatterns.build(req)
            MovementPattern.HORIZONTAL_PULL, MovementPattern.VERTICAL_PULL -> PullPatterns.build(req)
            MovementPattern.ARM_CURL, MovementPattern.ARM_EXTENSION,
            MovementPattern.SHOULDER_ISOLATION, MovementPattern.GRIP -> ArmPatterns.build(req)
            MovementPattern.CORE_ANTI_EXTENSION, MovementPattern.CORE_ANTI_ROTATION, MovementPattern.CORE_LATERAL,
            MovementPattern.CORE_FLEXION, MovementPattern.CORE_ROTATION, MovementPattern.CARRY -> CorePatterns.build(req)
            MovementPattern.PLYOMETRIC, MovementPattern.OLYMPIC, MovementPattern.CARDIO -> ConditioningPatterns.build(req)
            MovementPattern.MOBILITY -> MobilityPatterns.build(req)
        }
        return base.copy(
            primary = req.primary ?: base.primary,
            secondary = req.secondary ?: base.secondary,
            camera = req.camera ?: base.camera,
        )
    }

    /** The template variant for a catalog row with no explicit `variant` (keyword rules per family). */
    fun variantOf(row: MotionRow, pattern: MovementPattern): String? = when (pattern) {
        MovementPattern.SQUAT, MovementPattern.LUNGE, MovementPattern.CALF -> LowerPatterns.variantOf(row)
        MovementPattern.HINGE, MovementPattern.LEG_ISOLATION -> HingePatterns.variantOf(row)
        MovementPattern.HORIZONTAL_PUSH, MovementPattern.VERTICAL_PUSH, MovementPattern.CHEST_FLY -> PushPatterns.variantOf(row)
        MovementPattern.HORIZONTAL_PULL, MovementPattern.VERTICAL_PULL -> PullPatterns.variantOf(row)
        MovementPattern.ARM_CURL, MovementPattern.ARM_EXTENSION,
        MovementPattern.SHOULDER_ISOLATION, MovementPattern.GRIP -> ArmPatterns.variantOf(row)
        MovementPattern.CORE_ANTI_EXTENSION, MovementPattern.CORE_ANTI_ROTATION, MovementPattern.CORE_LATERAL,
        MovementPattern.CORE_FLEXION, MovementPattern.CORE_ROTATION, MovementPattern.CARRY -> CorePatterns.variantOf(row)
        MovementPattern.PLYOMETRIC, MovementPattern.OLYMPIC, MovementPattern.CARDIO -> ConditioningPatterns.variantOf(row)
        MovementPattern.MOBILITY -> MobilityPatterns.variantOf(row)
    }
}
