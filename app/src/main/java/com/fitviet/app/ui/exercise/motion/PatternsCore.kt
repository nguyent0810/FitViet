@file:Suppress("unused")

package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.MuscleRegion.ABS
import com.fitviet.app.domain.MuscleRegion.ADDUCTORS
import com.fitviet.app.domain.MuscleRegion.FOREARMS
import com.fitviet.app.domain.MuscleRegion.FRONT_DELTS
import com.fitviet.app.domain.MuscleRegion.GLUTES
import com.fitviet.app.domain.MuscleRegion.HAMSTRINGS
import com.fitviet.app.domain.MuscleRegion.LATS
import com.fitviet.app.domain.MuscleRegion.LOWER_BACK
import com.fitviet.app.domain.MuscleRegion.OBLIQUES
import com.fitviet.app.domain.MuscleRegion.QUADS
import com.fitviet.app.domain.MuscleRegion.TRAPS
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Core and carry patterns.
 *
 * Templates for: CORE_ANTI_EXTENSION, CORE_ANTI_ROTATION, CORE_LATERAL, CORE_FLEXION, CORE_ROTATION, CARRY.
 * `build` dispatches on the template variant (see [VARIANTS]); `variantOf` picks the variant for a
 * catalog row from its catalogKey (exact table, then keyword fallbacks). Body bases: supine on the
 * floor or a decline bench, prone plank (forearm / straight arm), quadruped, kneeling, half-kneeling,
 * side-lying / side plank (roll 90), seated on the floor, hanging, dip-bar support, standing, walking.
 */
internal object CorePatterns {

    private val PATTERNS = setOf(
        MovementPattern.CORE_ANTI_EXTENSION, MovementPattern.CORE_ANTI_ROTATION, MovementPattern.CORE_LATERAL,
        MovementPattern.CORE_FLEXION, MovementPattern.CORE_ROTATION, MovementPattern.CARRY,
    )

    fun build(req: PatternRequest): MotionSpec {
        if (req.pattern !in PATTERNS) unsupported(req)
        val v = req.variant
            ?: return if (req.pattern == MovementPattern.CORE_ANTI_EXTENSION && (req.position ?: BodyPosition.PLANK) == BodyPosition.PLANK &&
                (req.implement ?: Implement.BODYWEIGHT) == Implement.BODYWEIGHT
            ) plank(req) else unsupported(req)
        return when (v) {
            in SUPINE_VARIANTS -> supine(req, v)
            in HANG_VARIANTS -> hanging(req, v)
            in SUPPORT_VARIANTS -> support(req, v)
            in SEATED_VARIANTS -> seated(req, v)
            in CRUNCH_MACHINE_VARIANTS -> cableCrunch(req, v)
            in PLANK_VARIANTS -> plankFamily(req, v)
            in QUAD_VARIANTS -> quadruped(req, v)
            in ROLLOUT_VARIANTS -> rollout(req, v)
            in SIDE_VARIANTS -> side(req, v)
            in STAND_VARIANTS -> standing(req, v)
            in CARRY_VARIANTS -> carry(req, v)
            else -> unsupported(req)
        }
    }

    fun variantOf(row: MotionRow): String? {
        // The phase-1 explicit forearm plank keeps its own template (variant = none).
        if (row.key == "plank") return null
        VARIANTS[row.key]?.let { return it }
        row.familyKey?.let { f -> VARIANTS[f]?.let { return it } }
        return when {
            row.named("russian-twist") -> "russian_twist"
            row.named("woodchop") -> "chop_high_low"
            row.named("pallof") -> "pallof"
            row.named("side-plank", "side-bridge") -> "side_plank"
            row.named("side-bend") -> "side_bend"
            row.named("windmill") -> "windmill"
            row.named("dead-bug") -> "dead_bug"
            row.named("bird-dog") -> "bird_dog"
            row.named("mountain-climber") -> "mountain_climber"
            row.named("hanging-leg-raise") -> "hang_leg"
            row.named("hanging-knee-raise") -> "hang_knee"
            row.named("leg-raise") -> "leg_raise"
            row.named("reverse-crunch") -> "reverse_crunch"
            row.named("sit-up") -> "sit_up"
            row.named("crunch") -> "crunch"
            row.named("plank") -> "plank_hold"
            row.named("carry", "walk") -> "farmer"
            else -> null
        }
    }

    private val VARIANTS = mapOf(
        // CORE_ANTI_EXTENSION
        "ab-roller" to "rollout", "barbell-ab-rollout" to "rollout", "standing-ab-wheel-rollout" to "standing_rollout",
        "body-saw" to "body_saw", "cross-body-mountain-climber" to "cross_climber", "high-plank" to "high_plank",
        "mountain-climber" to "mountain_climber", "plank-jack" to "plank_jack", "plank-up-down" to "plank_up_down",
        "plank-with-leg-lift" to "plank_leg_lift", "spider-man-plank" to "spiderman_plank", "stir-the-pot" to "stir_pot",
        "suspension-fallout" to "fallout", "weighted-plank" to "weighted_plank", "bear-crawl" to "bear_crawl",
        "bear-plank" to "bear_plank", "stomach-vacuum" to "vacuum", "dead-bug" to "dead_bug", "dragon-flag" to "dragon_flag",
        "hollow-body-hold" to "hollow_hold", "hollow-body-rock" to "hollow_rock",
        // CORE_ANTI_ROTATION
        "kettlebell-figure-8" to "figure8", "half-kneeling-cable-chop" to "hk_chop", "half-kneeling-cable-lift" to "hk_lift",
        "half-kneeling-pallof-press" to "pallof", "plank-shoulder-tap" to "shoulder_tap", "bird-dog" to "bird_dog",
        "band-pallof-press" to "pallof", "cable-pallof-press" to "pallof", "kettlebell-around-the-world" to "around_world",
        // CORE_LATERAL
        "45-degree-side-bend" to "side_bend_45", "copenhagen-plank" to "copenhagen", "kneeling-side-plank" to "kneeling_side_plank",
        "side-bridge" to "side_plank", "side-crunch" to "side_crunch", "side-jackknife" to "side_jackknife",
        "side-plank-hip-dip" to "hip_dip", "star-side-plank" to "star_side_plank", "straight-arm-side-plank" to "straight_side_plank",
        "weighted-stability-ball-side-crunch" to "ball_side_crunch", "barbell-side-bend" to "side_bend", "dumbbell-side-bend" to "side_bend",
        "high-cable-side-bend" to "high_cable_side_bend", "low-cable-side-bend" to "low_cable_side_bend",
        "double-kettlebell-windmill" to "windmill", "kettlebell-windmill" to "windmill", "suitcase-hold" to "suitcase_hold",
        "alternating-heel-touch" to "heel_touch",
        // CORE_FLEXION
        "alternating-hanging-knee-raise" to "hang_knee", "hanging-knee-raise" to "hang_knee", "hanging-leg-raise" to "hang_leg",
        "hanging-oblique-knee-raise" to "hang_oblique", "toes-to-bar" to "toes_to_bar", "cable-crunch" to "cable_crunch",
        "kneeling-cable-crunch-with-twist" to "cable_crunch", "butt-up" to "butt_up", "stability-ball-knee-tuck" to "ball_knee_tuck",
        "suspension-knee-tuck" to "suspension_knee_tuck", "ab-crunch-machine" to "machine_crunch", "seated-cable-crunch" to "seated_cable_crunch",
        "seated-knee-tuck" to "seated_knee_tuck", "v-sit-hold" to "v_sit", "standing-cable-crunch" to "standing_cable_crunch",
        "air-bike" to "air_bike", "arms-overhead-crunch" to "crunch_overhead", "bent-knee-hip-raise" to "hip_raise",
        "butterfly-sit-up" to "butterfly_sit_up", "cable-reverse-crunch" to "reverse_crunch", "cross-body-crunch" to "cross_crunch",
        "crunches" to "crunch", "decline-crunch" to "crunch", "decline-leg-raise" to "leg_raise", "decline-oblique-crunch" to "cross_crunch",
        "decline-reverse-crunch" to "reverse_crunch", "decline-sit-up" to "sit_up", "flutter-kicks" to "flutter",
        "janda-sit-up" to "janda_sit_up", "lying-knee-pull-in" to "knee_pull_in", "lying-leg-raise" to "leg_raise",
        "medicine-ball-sit-up-throw" to "sit_up_throw", "otis-up" to "otis_up", "reverse-crunch" to "reverse_crunch",
        "sit-up" to "sit_up", "stability-ball-crunch" to "ball_crunch", "toe-touch-crunch" to "toe_touch", "tuck-crunch" to "tuck_crunch",
        "tuck-up" to "tuck_up", "v-up" to "v_up", "weighted-crunch" to "weighted_crunch", "captains-chair-knee-raise" to "captains_chair",
        "l-sit" to "l_sit", "tuck-l-sit" to "tuck_l_sit",
        // CORE_ROTATION
        "hanging-windshield-wiper" to "hang_wiper", "medicine-ball-russian-twist" to "russian_twist", "plate-russian-twist" to "russian_twist",
        "russian-twist" to "russian_twist", "side-plank-reach-through" to "reach_through", "cable-horizontal-woodchop" to "chop_horizontal",
        "cable-low-to-high-woodchop" to "chop_low_high", "cable-woodchop" to "chop_high_low", "kettlebell-pirate-ships" to "pirate_ships",
        "landmine-rotation" to "landmine_rotation", "medicine-ball-rotational-throw" to "rotational_throw",
        "pallof-press-with-rotation" to "pallof_rotation", "sledgehammer-tire-slam" to "sledgehammer", "windshield-wiper" to "wiper",
        // CARRY
        "farmers-walk" to "farmer", "goblet-carry" to "goblet_carry", "kettlebell-front-rack-carry" to "rack_carry",
        "prowler-sprint" to "prowler", "rickshaw-carry" to "rickshaw", "sandbag-bear-hug-carry" to "bear_hug",
        "single-arm-overhead-carry" to "overhead_carry", "sled-backward-drag" to "sled_backward", "sled-harness-drag" to "sled_harness",
        "sled-push" to "sled_push", "suitcase-carry" to "suitcase", "trap-bar-carry" to "trap_carry", "yoke-walk" to "yoke",
    )

    private val SUPINE_VARIANTS = setOf(
        "crunch", "crunch_overhead", "cross_crunch", "toe_touch", "tuck_crunch", "weighted_crunch", "ball_crunch", "sit_up", "janda_sit_up",
        "butterfly_sit_up", "sit_up_throw", "otis_up", "v_up", "tuck_up", "reverse_crunch", "leg_raise", "flutter", "air_bike",
        "knee_pull_in", "hip_raise", "dead_bug", "hollow_hold", "hollow_rock", "dragon_flag", "heel_touch", "wiper",
    )
    private val HANG_VARIANTS = setOf("hang_knee", "hang_leg", "hang_oblique", "toes_to_bar", "hang_wiper")
    private val SUPPORT_VARIANTS = setOf("captains_chair", "l_sit", "tuck_l_sit")
    private val SEATED_VARIANTS = setOf("russian_twist", "v_sit", "seated_knee_tuck")
    private val CRUNCH_MACHINE_VARIANTS = setOf("cable_crunch", "seated_cable_crunch", "standing_cable_crunch", "machine_crunch")
    private val PLANK_VARIANTS = setOf(
        "plank_hold", "high_plank", "plank_jack", "plank_up_down", "plank_leg_lift", "spiderman_plank", "mountain_climber", "cross_climber",
        "weighted_plank", "body_saw", "stir_pot", "fallout", "butt_up", "ball_knee_tuck", "suspension_knee_tuck", "shoulder_tap",
    )
    private val QUAD_VARIANTS = setOf("bird_dog", "bear_plank", "bear_crawl")
    private val ROLLOUT_VARIANTS = setOf("rollout", "standing_rollout")
    private val SIDE_VARIANTS = setOf(
        "side_plank", "straight_side_plank", "kneeling_side_plank", "star_side_plank", "hip_dip", "copenhagen", "side_crunch",
        "side_jackknife", "ball_side_crunch", "side_bend_45", "reach_through",
    )
    private val STAND_VARIANTS = setOf(
        "vacuum", "pallof", "pallof_rotation", "hk_chop", "hk_lift", "chop_high_low", "chop_low_high", "chop_horizontal", "around_world",
        "figure8", "side_bend", "high_cable_side_bend", "low_cable_side_bend", "windmill", "suitcase_hold", "landmine_rotation",
        "pirate_ships", "rotational_throw", "sledgehammer",
    )
    private val CARRY_VARIANTS = setOf(
        "farmer", "suitcase", "goblet_carry", "rack_carry", "overhead_carry", "trap_carry", "yoke", "rickshaw", "bear_hug",
        "sled_push", "prowler", "sled_harness", "sled_backward",
    )

    // ------------------------------------------------------------------ shared helpers

    private fun dir2(deg: Float) = Vec3(cos(deg.toRad()), sin(deg.toRad()), 0f)

    private fun mat(x: Float = -55f, len: Float = 210f) = EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(x, 0f, 0f)), length = len)

    private fun tempo(req: PatternRequest, d: Tempo) = Tempo.from(req.params, d)

    private fun spec(
        req: PatternRequest,
        keys: Map<String, Pose>,
        seq: List<Step>,
        still: String,
        cam: Camera,
        eq: List<EquipmentItem>,
        primary: Set<MuscleRegion> = setOf(ABS),
        secondary: Set<MuscleRegion> = setOf(OBLIQUES),
    ) = MotionSpec(req.id, keys, seq, still, cam, eq, primary, secondary)

    /** A one-sided rep, alternated when the row says so (or [always]). */
    private fun sided(
        req: PatternRequest,
        keys: Map<String, Pose>,
        seq: List<Step>,
        still: String,
        cam: Camera,
        eq: List<EquipmentItem>,
        shared: Set<String>,
        always: Boolean = false,
        primary: Set<MuscleRegion> = setOf(ABS),
        secondary: Set<MuscleRegion> = setOf(OBLIQUES),
    ): MotionSpec {
        if (!always && sideOf(req.params) != SideMode.ALTERNATE) return spec(req, keys, seq, still, cam, eq, primary, secondary)
        val (k, s) = alternate(keys, seq, shared)
        return spec(req, k, s, still, cam, eq, primary, secondary)
    }

    /**
     * A free leg as an IK target in the PELVIS frame: hip flexion [flex]°, knee bend [bend]°,
     * abduction [abd]°, ankle plantarflexion [plantar]°. [lean] is the pose's pelvis lean (turns the
     * knee pole and the foot pitch into heading-frame terms).
     */
    private fun legP(lean: Float, flex: Float, bend: Float, abd: Float = 0f, plantar: Float = 25f): LimbPose {
        val th = flex - 90f
        val t = dir2(th)
        val s = dir2(th - bend)
        var knee = t * Body.THIGH
        var ankle = knee + s * Body.SHANK
        var pole = if (bend > 4f) (t - s).normalized() else dir2(th + 90f)
        val ab = Mat3.rotX(-abd)
        knee = ab * knee
        ankle = ab * ankle
        pole = ab * pole
        val wp = Mat3.rotZ(-lean) * pole
        val footLocal = th - bend + 90f - plantar
        return LimbPose(
            target = Vec3(ankle.x, ankle.y, Body.HIP_HALF + ankle.z), space = TargetSpace.PELVIS,
            pole = Vec3(wp.x, wp.y, wp.z + 0.05f), endPitch = -(footLocal - lean),
        )
    }

    /** A limb driven to a world point with a world pole; [toesZ] turns the foot's toes towards +z (side-lying bodies). */
    private fun worldLimb(side: Side, target: Vec3, pole: Vec3, toesZ: Boolean = false, yaw: Float? = null, pitch: Float = 0f) = LimbPose(
        target = Vec3(target.x, target.y, target.z * side.sign), pole = Vec3(pole.x, pole.y, pole.z * side.sign), poleInWorld = true,
        endYaw = yaw ?: if (toesZ) 90f * side.sign else 0f, endPitch = pitch,
    )

    /** Both hands on one handle / ball at world point [c] ([sep] cm apart). */
    private fun twoHands(c: Vec3, sep: Float = 3.5f, elbow: Vec3 = Vec3(-0.5f, -1f, 0.6f)): Pair<LimbPose, LimbPose> =
        LimbPose.hand(Vec3(c.x, c.y, c.z + sep), elbow = elbow) to LimbPose.hand(Vec3(c.x, c.y, -(c.z - sep)), elbow = elbow)

    private fun Pose.hands(h: Pair<LimbPose, LimbPose>) = copy(armR = h.first, armL = h.second)

    /** Hands at the temples, elbows wide (crunch, sit-up). */
    private val HANDS_HEAD = LimbPose.hand(Vec3(3f, 41f, 11f), TargetSpace.CHEST, elbow = Vec3(0.1f, 0.3f, 1f))

    /** Both hands together in front of the chest (holding a ball / plate / bell). */
    private fun chestHands(x: Float = 30f, y: Float = 10f, z: Float = 5f) =
        LimbPose.hand(Vec3(x, y, z), TargetSpace.CHEST, elbow = Vec3(-0.3f, -1f, 0.7f))

    private val ARMS_SIDE_FLOOR = LimbPose.armFk(flex = 4f, abd = 14f, bend = 6f)

    private fun stand(z: Float = 12f, x: Float = 0f, bend: Float = 4f, toe: Float = 8f): Pose {
        val feet = LimbPose.foot(0f, z, toe)
        return Pose(pelvis = Vec3(x, hipHeightOver(0f, Body.ANKLE_HEIGHT, z, x, bend), 0f), lean = 1f, legR = feet, legL = feet)
    }

    /** Lowers a standing pose by [d] cm (knees bend; feet stay). */
    private fun Pose.dip(d: Float, dx: Float = -2f) = copy(pelvis = pelvis + Vec3(dx, -d, 0f))

    private fun handInHand(id: String, kind: EquipmentKind, anchor: BodyAnchor, size: Float = 0f, length: Float = 0f) =
        EquipmentItem(id, kind, Mount.Anchored(anchor), size = size, length = length)

    // ------------------------------------------------------------------ plank (phase 1 explicit entry)

    private fun plank(req: PatternRequest): MotionSpec {
        val p = req.params
        val footPitch = p.f("footPitch", 72f)
        val eq = listOf(EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(-50f, 0f, 0f)), length = 200f))
        val shoulder = Vec3(0f, 4.5f + Body.UPPER_ARM + 1f, 0f)
        val hands = LimbPose.hand(Vec3(30f, 4f, 8f), elbow = Vec3(1f, -0.9f, 0.15f))
        val ankleY = ankleHeightAt(footPitch)
        val length = Body.LUMBAR + Body.THORACIC + Body.LEG_REACH
        val slope = Math.toDegrees(atan2((shoulder.y - ankleY).toDouble(), length.toDouble())).toFloat()
        fun pose(rise: Float, effort: Float): Pose {
            val proto = Pose(pelvis = Vec3.ZERO, lean = 90f - slope - rise * 0.3f, neck = -6f, scapula = Vec3(1.5f, 0f, 0f), armR = hands, armL = hands, effort = effort)
            var q = proto.shift(shoulder - midShoulder(solve(proto, eq)))
            val sk = solve(q, eq)
            val hipY = sk.pelvis.y
            val dz = 10f - Body.HIP_HALF
            val reach = legReach(2f)
            val ankleX = sk.pelvis.x - sqrt((reach * reach - (hipY - ankleY) * (hipY - ankleY) - dz * dz).coerceAtLeast(1f))
            val foot = LimbPose.foot(ankleX, 10f, 0f, pitch = footPitch, knee = Vec3(0f, -1f, 0f))
            q = q.legs(foot)
            return q
        }
        val a = pose(0f, 0.6f)
        val b = pose(1f, 1f).copy(legR = a.legR, legL = a.legL)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("hold" to a, "brace" to b),
            sequence = listOf(Step("hold", 0.6f), Step("brace", 1.4f), Step("brace", 0.6f), Step("hold", 1.4f)),
            staticPose = "hold",
            camera = Camera(yaw = 20f, pitch = 10f),
            equipment = eq,
            primary = setOf(ABS),
            secondary = setOf(OBLIQUES, FRONT_DELTS, GLUTES, QUADS),
        )
    }

    // ------------------------------------------------------------------ supine (floor or decline bench)

    private class SupBase(val pelvis: Vec3, val lean: Float, val feet: LimbPose, val eq: List<EquipmentItem>, val grip: LimbPose?, val bench: Boolean)

    private fun supBase(req: PatternRequest, gripBench: Boolean): SupBase {
        val incline = req.params.f("incline", 0f)
        if (!req.has(Implement.BENCH) || incline == 0f) {
            return SupBase(Vec3(0f, 11f, 0f), -90f, LimbPose.foot(40f, 13f, 0f, knee = Vec3(0.2f, 1f, 0.12f)), listOf(mat()), null, false)
        }
        // Adjustable bench: hips at the seat / back-pad hinge, back on the pad, legs hooked under the roller.
        val h = 50f
        val a = incline
        val dir = Vec3(-cos(a.toRad()), sin(a.toRad()), 0f)
        val n = Vec3(sin(a.toRad()), cos(a.toRad()), 0f)
        val hinge = Vec3(0f, h, 0f)
        val pelvis = hinge + dir * 6f + n * 11.5f
        val eq = listOf(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3.ZERO), size = h, length = 86f, angle = a))
        val feet = if (a < 0f) {
            LimbPose(target = Vec3(48f, h - 23f, 11f), pole = Vec3(0.3f, 1f, 0.1f), endPitch = 0f)
        } else {
            LimbPose(target = Vec3(pelvis.x + 46f, pelvis.y + 10f, 11f), pole = Vec3(0f, 1f, 0.1f), endPitch = -20f)
        }
        val top = hinge + dir * 84f
        val grip = if (gripBench) LimbPose.hand(Vec3(top.x + 3f, top.y + 2f, 15f), elbow = Vec3(0.5f, -0.2f, 1f)) else null
        return SupBase(pelvis, -90f + a, feet, eq, grip, true)
    }

    private fun supine(req: PatternRequest, v: String): MotionSpec {
        if (v == "ball_crunch") return ballCrunch(req)
        if (v == "dragon_flag") return dragonFlag(req)
        val needsGrip = v in setOf("leg_raise", "reverse_crunch")
        val b = supBase(req, needsGrip)
        if (b.bench && v !in setOf("crunch", "cross_crunch", "sit_up", "leg_raise", "reverse_crunch")) unsupported(req)
        val L = b.lean
        val flatArms = b.grip ?: ARMS_SIDE_FLOOR
        val base = Pose(pelvis = b.pelvis, lean = L, neck = 8f, legR = b.feet, legL = b.feet, armR = HANDS_HEAD, armL = HANDS_HEAD)
        val cam = if (b.bench) Camera(yaw = 18f, pitch = 12f) else Camera(yaw = 16f, pitch = 14f)
        val eq = ArrayList(b.eq)
        fun crunchUp(q: Pose) = q.copy(thoracic = 30f, lumbar = 6f, neck = 18f, effort = 1f)
        val t = tempo(req, Tempo(ecc = 1.3f, pause = 0.25f, con = 0.9f, hold = 0.5f))
        return when (v) {
            "crunch", "crunch_overhead", "weighted_crunch", "tuck_crunch", "toe_touch" -> {
                var down = base.copy(effort = 0.3f)
                var arms: Pair<LimbPose, LimbPose>? = null
                when (v) {
                    "crunch_overhead" -> down = down.arms(LimbPose.armFk(flex = 172f, abd = 8f, bend = 4f))
                    "weighted_crunch" -> {
                        eq += handInHand("ball", EquipmentKind.MEDICINE_BALL, BodyAnchor.HANDS, size = 11f)
                        down = down.arms(chestHands(22f, 14f, 6f))
                    }
                    "tuck_crunch" -> down = down.legs(legP(L, 100f, 105f))
                    "toe_touch" -> down = down.legs(legP(L, 88f, 4f)).arms(LimbPose.armFk(flex = 92f, abd = 6f, bend = 6f))
                }
                var up = crunchUp(down)
                if (v == "toe_touch") up = up.copy(thoracic = 34f).arms(LimbPose.armFk(flex = 100f, abd = 4f, bend = 4f))
                if (v == "tuck_crunch") up = up.legs(legP(L, 115f, 110f))
                if (arms != null) up = up.hands(arms)
                spec(req, mapOf("down" to down, "up" to up), liftFirst("down", "up", t), "up", cam, eq)
            }
            "cross_crunch", "heel_touch" -> {
                val heel = v == "heel_touch"
                val feet = if (heel) LimbPose.foot(b.pelvis.x + 36f, 18f, 4f, knee = Vec3(0.2f, 1f, 0.2f)) else b.feet
                val down = base.copy(legR = feet, legL = feet, effort = 0.3f).let { if (heel) it.arms(LimbPose.armFk(flex = 4f, abd = 12f, bend = 4f)).copy(thoracic = 16f, neck = 16f) else it }
                val up = if (heel) {
                    down.copy(sideBend = 20f, effort = 1f, armR = LimbPose.armFk(flex = 2f, abd = 4f, bend = 2f))
                } else {
                    crunchUp(down).copy(twist = -26f)
                }
                sided(req, mapOf("down" to down, "up" to up), liftFirst("down", "up", t), "up", cam, eq, setOf("down"), always = true)
            }
            "sit_up", "janda_sit_up", "butterfly_sit_up", "sit_up_throw", "otis_up" -> {
                var down = base.copy(effort = 0.3f)
                var upArms: LimbPose? = null
                when (v) {
                    "janda_sit_up" -> { down = down.arms(LimbPose.armFk(flex = 40f, abd = 8f, bend = 6f)); upArms = LimbPose.armFk(flex = 70f, abd = 6f, bend = 4f) }
                    "butterfly_sit_up" -> {
                        val f = LimbPose.foot(b.pelvis.x + 30f, 6f, 30f, knee = Vec3(0.2f, 0.5f, 1f))
                        down = down.legs(f).arms(LimbPose.armFk(flex = 170f, abd = 8f, bend = 6f))
                        upArms = LimbPose.armFk(flex = 70f, abd = 8f, bend = 4f)
                    }
                    "sit_up_throw" -> {
                        eq += handInHand("ball", EquipmentKind.MEDICINE_BALL, BodyAnchor.HANDS, size = 11f)
                        down = down.hands(twoHands(Vec3.ZERO).let { LimbPose.armFk(flex = 165f, abd = 9f, bend = 14f) to LimbPose.armFk(flex = 165f, abd = 9f, bend = 14f) })
                        upArms = LimbPose.armFk(flex = 105f, abd = 9f, bend = 10f)
                    }
                    "otis_up" -> {
                        eq += handInHand("plate", EquipmentKind.PLATE, BodyAnchor.HANDS, size = 17f)
                        down = down.arms(chestHands(20f, 15f, 7f))
                        upArms = LimbPose.armFk(flex = 145f, abd = 8f, bend = 8f)
                    }
                }
                val mid = down.copy(lean = L + 30f, thoracic = 26f, lumbar = 14f, neck = 18f, effort = 1f)
                var up = down.copy(lean = L + 72f, thoracic = 10f, lumbar = 10f, neck = 6f, effort = 0.7f)
                if (upArms != null) up = up.arms(upArms)
                spec(req, mapOf("down" to down, "mid" to mid, "up" to up), liftFirst("down", "up", tempo(req, Tempo(ecc = 1.6f, pause = 0.25f, con = 1.1f, hold = 0.35f)), viaUp = listOf("mid")), "mid", cam, eq,
                    secondary = setOf(OBLIQUES, QUADS))
            }
            "v_up", "tuck_up" -> {
                val tuck = v == "tuck_up"
                val down = base.copy(legR = legP(L, 8f, 2f), legL = legP(L, 8f, 2f), armR = LimbPose.armFk(flex = 170f, abd = 8f, bend = 4f),
                    armL = LimbPose.armFk(flex = 170f, abd = 8f, bend = 4f), thoracic = 6f, neck = 10f, effort = 0.4f)
                val upLean = L + if (tuck) 42f else 50f
                val legs = if (tuck) legP(upLean, 118f, 112f) else legP(upLean, 100f, 3f)
                val up = down.copy(lean = upLean, legR = legs, legL = legs, thoracic = 14f, lumbar = 8f, neck = 14f,
                    armR = LimbPose.armFk(flex = if (tuck) 75f else 95f, abd = 8f, bend = 6f), armL = LimbPose.armFk(flex = if (tuck) 75f else 95f, abd = 8f, bend = 6f), effort = 1f)
                spec(req, mapOf("down" to down, "up" to up), liftFirst("down", "up", tempo(req, Tempo(ecc = 1.3f, pause = 0.3f, con = 0.9f, hold = 0.3f))), "up", cam, eq,
                    secondary = setOf(OBLIQUES, QUADS))
            }
            "reverse_crunch", "hip_raise", "knee_pull_in" -> {
                val arms = flatArms
                if (req.implement == Implement.CABLE) {
                    eq += EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(150f, 0f, 0f)), size = 30f)
                    eq += EquipmentItem("strap", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.FEET), link = "stack")
                }
                val (dFlex, dBend, uFlex, uBend, curl) = when (v) {
                    "hip_raise" -> listOf(90f, 88f, 94f, 84f, 30f)
                    "knee_pull_in" -> listOf(18f, 6f, 112f, 116f, 6f)
                    else -> listOf(88f, 96f, 116f, 104f, 24f)
                }
                val down = base.copy(legR = legP(L, dFlex, dBend), legL = legP(L, dFlex, dBend), armR = arms, armL = arms, neck = 10f,
                    thoracic = if (v == "knee_pull_in") 8f else 0f, effort = 0.35f)
                val upLean = L - curl
                val up = down.copy(
                    lean = upLean, lumbar = curl * 0.7f, thoracic = curl * 0.3f + if (v == "knee_pull_in") 12f else 0f,
                    pelvis = down.pelvis + Vec3(-curl * 0.05f, curl * 0.24f, 0f),
                    legR = legP(upLean, uFlex, uBend), legL = legP(upLean, uFlex, uBend), effort = 1f,
                )
                spec(req, mapOf("down" to down, "up" to up), liftFirst("down", "up", t), "up", cam, eq, secondary = setOf(OBLIQUES))
            }
            "leg_raise" -> {
                val arms = flatArms
                val down = base.copy(legR = legP(L, 6f, 2f), legL = legP(L, 6f, 2f), armR = arms, armL = arms, neck = 10f, effort = 0.5f)
                val up = down.copy(legR = legP(L, 90f, 3f), legL = legP(L, 90f, 3f), lumbar = 4f, effort = 1f)
                spec(req, mapOf("down" to down, "up" to up), liftFirst("down", "up", tempo(req, Tempo(ecc = 1.8f, pause = 0.25f, con = 1.1f, hold = 0.4f))), "up", cam, eq,
                    secondary = setOf(OBLIQUES, QUADS))
            }
            "flutter" -> {
                val q = base.copy(thoracic = 10f, neck = 16f, armR = ARMS_SIDE_FLOOR, armL = ARMS_SIDE_FLOOR, effort = 0.8f)
                val a = q.copy(legR = legP(L, 12f, 2f), legL = legP(L, 30f, 2f))
                val c = q.copy(legR = legP(L, 30f, 2f), legL = legP(L, 12f, 2f), effort = 0.9f)
                spec(req, mapOf("a" to a, "b" to c), listOf(Step("a", 0.12f), Step("b", 0.36f), Step("b", 0.12f), Step("a", 0.36f)), "a", cam, eq,
                    secondary = setOf(QUADS, OBLIQUES))
            }
            "air_bike" -> {
                val q = base.copy(thoracic = 26f, neck = 16f, effort = 0.8f)
                val a = q.copy(legR = legP(L, 105f, 105f), legL = legP(L, 28f, 4f), twist = -28f, effort = 1f)
                val (k, s) = alternate(mapOf("a" to a), listOf(Step("a", 0.25f), Step("a", 0.5f)))
                spec(req, k, listOf(Step("a", 0.2f), Step("a_l", 0.55f), Step("a_l", 0.2f), Step("a", 0.55f)), "a", cam, eq)
            }
            "dead_bug" -> {
                val up = LimbPose.armFk(flex = 90f, abd = 6f, bend = 4f)
                val table = legP(L, 90f, 90f)
                val hold = base.copy(armR = up, armL = up, legR = table, legL = table, neck = 6f, effort = 0.5f)
                val ext = hold.copy(armR = LimbPose.armFk(flex = 168f, abd = 6f, bend = 4f), legL = legP(L, 18f, 4f), effort = 1f)
                sided(req, mapOf("hold" to hold, "ext" to ext), liftFirst("hold", "ext", tempo(req, Tempo(ecc = 1.2f, pause = 0.3f, con = 1.2f, hold = 0.4f))), "ext", cam, eq,
                    setOf("hold"), always = true)
            }
            "hollow_hold", "hollow_rock" -> {
                val arms = LimbPose.armFk(flex = 166f, abd = 7f, bend = 4f)
                val q = base.copy(thoracic = 16f, lumbar = 4f, neck = 16f, armR = arms, armL = arms, legR = legP(L, 22f, 0f), legL = legP(L, 22f, 0f), effort = 0.9f)
                if (v == "hollow_hold") {
                    val inhale = q.copy(thoracic = 13f, legR = legP(L, 25f, 0f), legL = legP(L, 25f, 0f), effort = 1f)
                    spec(req, mapOf("hold" to q, "inhale" to inhale), breathingSequence("hold", "inhale"), "hold", cam, eq, secondary = setOf(QUADS, OBLIQUES))
                } else {
                    val a = q.copy(lean = L + 11f, pelvis = q.pelvis + Vec3(5f, -0.5f, 0f), legR = legP(L + 11f, 22f, 0f), legL = legP(L + 11f, 22f, 0f))
                    val c = q.copy(lean = L - 12f, pelvis = q.pelvis + Vec3(-4f, 5f, 0f), legR = legP(L - 12f, 22f, 0f), legL = legP(L - 12f, 22f, 0f))
                    spec(req, mapOf("a" to a, "b" to c), listOf(Step("a", 0.1f), Step("b", 0.55f), Step("b", 0.1f), Step("a", 0.55f)), "a", cam, eq, secondary = setOf(QUADS, OBLIQUES))
                }
            }
            "wiper" -> {
                val arms = LimbPose.armFk(flex = 6f, abd = 82f, bend = 4f)
                val up = legP(L, 90f, 4f)
                val center = base.copy(armR = arms, armL = arms, legR = up, legL = up, pelvis = b.pelvis + Vec3(0f, 1f, 0f), effort = 0.5f)
                val right = center.copy(roll = 42f, twist = 42f, effort = 1f)
                val left = right.mirrored()
                spec(req, mapOf("center" to center, "right" to right, "left" to left),
                    listOf(Step("center", 0.3f), Step("right", 1.1f), Step("right", 0.2f), Step("center", 0.9f), Step("left", 1.1f), Step("left", 0.2f), Step("center", 0.9f)),
                    "right", Camera(yaw = 40f, pitch = 22f), eq)
            }
            else -> unsupported(req)
        }
    }


    /** Arched back over a stability ball, feet on the floor; curls up. */
    private fun ballCrunch(req: PatternRequest): MotionSpec {
        val eq = listOf(EquipmentItem("ball", EquipmentKind.STABILITY_BALL, Mount.Fixed(Vec3(-6f, 32f, 0f)), size = 32f))
        val feet = LimbPose.foot(52f, 15f, 6f, knee = Vec3(0.6f, 1f, 0.15f))
        val pin = Pin(BodyAnchor.UPPER_BACK, Vec3(-14f, 63.5f, 0f))
        val down = Pose(pelvis = Vec3(16f, 54f, 0f), lean = -76f, lumbar = -10f, thoracic = -12f, neck = -4f, legR = feet, legL = feet, armR = HANDS_HEAD, armL = HANDS_HEAD, effort = 0.3f)
        val up = down.copy(lumbar = 4f, thoracic = 24f, neck = 16f, effort = 1f)
        return spec(req, mapOf("down" to down, "up" to up), liftFirst("down", "up", tempo(req, Tempo(ecc = 1.4f, pause = 0.3f, con = 1f, hold = 0.4f))), "up",
            Camera(yaw = 18f, pitch = 10f), eq)
    }

    /** Lying on a flat bench gripping it behind the head; the straight body rises from the shoulders and lowers slowly. */
    private fun dragonFlag(req: PatternRequest): MotionSpec {
        val h = 44f
        val eq = listOf(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-10f, 0f, 0f)), size = h, length = 122f))
        val pin = Pin(BodyAnchor.UPPER_BACK, Vec3(-50f, h + 4.5f, 0f))
        val grip = LimbPose.hand(Vec3(-71f, h + 1.5f, 15f), elbow = Vec3(0.2f, -0.2f, 1f))
        fun at(lean: Float, effort: Float) = Pose(pelvis = Vec3.ZERO, lean = lean, thoracic = 32f, lumbar = 2f, neck = 26f, pin = pin,
            armR = grip, armL = grip, legR = legP(lean, 2f, 1f, plantar = 40f), legL = legP(lean, 2f, 1f, plantar = 40f), effort = effort)
        val top = at(-150f, 0.6f)
        val low = at(-112f, 1f)
        return spec(req, mapOf("top" to top, "low" to low), lowerFirst("top", "low", tempo(req, Tempo(ecc = 2.4f, pause = 0.3f, con = 1.2f, hold = 0.4f))), "low",
            Camera(yaw = 16f, pitch = 10f), eq, secondary = setOf(OBLIQUES, LOWER_BACK, LATS))
    }

    // ------------------------------------------------------------------ hanging from a bar

    private fun hanging(req: PatternRequest, v: String): MotionSpec {
        if (!req.has(Implement.PULL_UP_BAR)) unsupported(req)
        val barH = 232f
        val grip = 30f
        val eq = listOf(EquipmentItem("bar", EquipmentKind.PULLUP_BAR, Mount.Fixed(Vec3.ZERO), size = barH, length = 124f))
        val hands = LimbPose.hand(Vec3(0f, barH, grip), elbow = Vec3(0.25f, -1f, 0.9f))
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        fun hang(lean: Float, legs: LimbPose, effort: Float, lumbar: Float = 0f, yaw: Float = 0f, twist: Float = 0f, legsL: LimbPose = legs): Pose {
            val proto = Pose(pelvis = Vec3.ZERO, lean = lean, lumbar = lumbar, yaw = yaw, twist = twist, neck = -4f, scapula = Vec3(0f, 2f, 0f),
                armR = hands, armL = hands, legR = legs, legL = legsL, effort = effort)
            return proto.shift(Vec3(-2f, barH - straightArmDrop(2f, dz, slack = 1.2f), 0f) - midShoulder(solve(proto, eq)))
        }
        val down = hang(-3f, legP(-3f, 4f, 8f, plantar = 35f), 0.3f)
        val t = tempo(req, Tempo(ecc = 1.6f, pause = 0.3f, con = 1.0f, hold = 0.45f))
        val cam = Camera(yaw = 28f, pitch = 4f)
        return when (v) {
            "hang_knee", "hang_oblique" -> {
                val up = if (v == "hang_oblique") {
                    hang(-8f, legP(-8f, 98f, 102f), 1f, lumbar = 6f, yaw = 26f, twist = -26f)
                } else {
                    hang(-8f, legP(-8f, 100f, 102f), 1f, lumbar = 8f)
                }
                if (sideOf(req.params) == SideMode.ALTERNATE && v == "hang_knee") {
                    val one = hang(-6f, legP(-6f, 100f, 102f), 1f, lumbar = 4f, legsL = legP(-6f, 4f, 8f, plantar = 35f))
                    sided(req, mapOf("down" to down, "up" to one), liftFirst("down", "up", t), "up", cam, eq, setOf("down"))
                } else {
                    sided(req, mapOf("down" to down, "up" to up), liftFirst("down", "up", t), "up", cam, eq, setOf("down"), always = v == "hang_oblique")
                }
            }
            "hang_leg" -> {
                val up = hang(-16f, legP(-16f, 96f, 3f, plantar = 30f), 1f, lumbar = 10f)
                spec(req, mapOf("down" to down, "up" to up), liftFirst("down", "up", t), "up", cam, eq, secondary = setOf(OBLIQUES, QUADS, FOREARMS))
            }
            "toes_to_bar" -> {
                val mid = hang(-16f, legP(-16f, 90f, 6f, plantar = 30f), 0.9f, lumbar = 10f)
                val up = hang(-30f, legP(-30f, 136f, 12f, plantar = 30f), 1f, lumbar = 26f)
                spec(req, mapOf("down" to down, "mid" to mid, "up" to up), liftFirst("down", "up", t, viaUp = listOf("mid")), "up", cam, eq,
                    secondary = setOf(OBLIQUES, LATS, FOREARMS))
            }
            "hang_wiper" -> {
                val legs = legP(-22f, 118f, 6f, plantar = 30f)
                val center = hang(-22f, legs, 0.8f, lumbar = 16f)
                val right = hang(-22f, legs, 1f, lumbar = 16f, yaw = 34f, twist = -34f)
                val left = hang(-22f, legs, 1f, lumbar = 16f, yaw = -34f, twist = 34f)
                spec(req, mapOf("down" to down, "center" to center, "right" to right, "left" to left),
                    listOf(Step("down", 0.4f), Step("center", 0.9f), Step("right", 0.8f), Step("right", 0.15f), Step("left", 1.3f), Step("left", 0.15f), Step("center", 0.7f), Step("down", 0.8f)),
                    "right", Camera(yaw = 40f, pitch = 4f), eq)
            }
            else -> unsupported(req)
        }
    }

    // ------------------------------------------------------------------ support on dip bars (captain's chair, L-sit)

    private fun support(req: PatternRequest, v: String): MotionSpec {
        val h = 118f
        val w = 27f
        val eq = listOf(EquipmentItem("bars", EquipmentKind.DIP_BARS, Mount.Fixed(Vec3.ZERO), size = h, length = w))
        val hands = LimbPose.hand(Vec3(2f, h, w), elbow = Vec3(-1f, 0f, 0.2f))
        val dz = w - Body.SHOULDER_IN_CHEST.z
        fun at(lean: Float, legs: LimbPose, effort: Float, thoracic: Float = 0f): Pose {
            val proto = Pose(pelvis = Vec3.ZERO, lean = lean, thoracic = thoracic, neck = -2f, scapula = Vec3(0f, -1.5f, 0f), armR = hands, armL = hands,
                legR = legs, legL = legs, effort = effort)
            return proto.shift(Vec3(0f, h + straightArmDrop(2f, dz, slack = 0.8f), 0f) - midShoulder(solve(proto, eq)))
        }
        val cam = Camera(yaw = 26f, pitch = 6f)
        return when (v) {
            "captains_chair" -> {
                val down = at(3f, legP(3f, 6f, 10f, plantar = 35f), 0.3f)
                val up = at(-4f, legP(-4f, 102f, 104f), 1f, thoracic = 6f)
                spec(req, mapOf("down" to down, "up" to up), liftFirst("down", "up", tempo(req, Tempo(ecc = 1.5f, pause = 0.3f, con = 1f, hold = 0.45f))), "up", cam, eq,
                    secondary = setOf(OBLIQUES, QUADS))
            }
            else -> {
                val tuck = v == "tuck_l_sit"
                val legs = if (tuck) legP(4f, 108f, 118f) else legP(4f, 92f, 2f, plantar = 40f)
                val hold = at(4f, legs, 0.9f, thoracic = 6f)
                val inhale = at(5f, if (tuck) legP(5f, 106f, 118f) else legP(5f, 90f, 2f, plantar = 40f), 1f, thoracic = 4f)
                spec(req, mapOf("hold" to hold, "inhale" to inhale), breathingSequence("hold", "inhale"), "hold", cam, eq,
                    secondary = setOf(QUADS, OBLIQUES))
            }
        }
    }

    // ------------------------------------------------------------------ seated (floor / bench)

    private fun seated(req: PatternRequest, v: String): MotionSpec {
        val cam = Camera(yaw = 36f, pitch = 10f)
        return when (v) {
            "russian_twist" -> {
                val eq = arrayListOf(mat())
                when (req.implement) {
                    Implement.MEDICINE_BALL -> eq += handInHand("ball", EquipmentKind.MEDICINE_BALL, BodyAnchor.HANDS, size = 11f)
                    Implement.PLATE -> eq += handInHand("plate", EquipmentKind.PLATE, BodyAnchor.HANDS, size = 17f)
                    else -> Unit
                }
                val lean = -42f
                val legs = legP(lean, 96f, 92f)
                val center = Pose(pelvis = Vec3.ZERO, lean = lean, thoracic = 8f, neck = 4f, pin = Pin(BodyAnchor.SEAT, Vec3(0f, 0.6f, 0f)),
                    legR = legs, legL = legs, armR = chestHands(40f, 4f, 6f), armL = chestHands(40f, 4f, 6f), effort = 0.6f)
                val right = center.copy(twist = -40f, effort = 1f)
                val left = center.copy(twist = 40f, effort = 1f)
                spec(req, mapOf("center" to center, "right" to right, "left" to left),
                    listOf(Step("center", 0.1f), Step("right", 0.55f), Step("right", 0.15f), Step("center", 0.45f), Step("left", 0.55f), Step("left", 0.15f), Step("center", 0.45f)),
                    "right", Camera(yaw = 34f, pitch = 30f), eq)
            }
            "v_sit" -> {
                val lean = -46f
                val arms = LimbPose.armFk(flex = 88f, abd = 8f, bend = 4f)
                val hold = Pose(pelvis = Vec3.ZERO, lean = lean, thoracic = 6f, neck = 4f, pin = Pin(BodyAnchor.SEAT, Vec3(0f, 0.6f, 0f)),
                    legR = legP(lean, 98f, 6f, plantar = 35f), legL = legP(lean, 98f, 6f, plantar = 35f), armR = arms, armL = arms, effort = 0.9f)
                val inhale = hold.copy(lean = lean + 2f, legR = legP(lean + 2f, 96f, 6f, plantar = 35f), legL = legP(lean + 2f, 96f, 6f, plantar = 35f), effort = 1f)
                spec(req, mapOf("hold" to hold, "inhale" to inhale), breathingSequence("hold", "inhale"), "hold", cam, listOf(mat()), secondary = setOf(QUADS, OBLIQUES))
            }
            else -> {
                val h = 44f
                val eq = listOf(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-12f, 0f, 0f)), size = h, length = 110f))
                val hands = LimbPose.hand(Vec3(-22f, h + 1f, 20f), elbow = Vec3(-1f, 0f, 0.3f))
                fun at(lean: Float, flexWorld: Float, bend: Float, effort: Float) = Pose(pelvis = Vec3.ZERO, lean = lean, thoracic = 6f, neck = 2f,
                    pin = Pin(BodyAnchor.SEAT, Vec3(2f, h + 0.6f, 0f)), armR = hands, armL = hands,
                    legR = legP(lean, flexWorld + 90f + lean, bend, plantar = 30f), legL = legP(lean, flexWorld + 90f + lean, bend, plantar = 30f), effort = effort)
                val ext = at(-36f, -8f, 8f, 0.5f)
                val tuck = at(-20f, 48f, 118f, 1f)
                spec(req, mapOf("ext" to ext, "tuck" to tuck), liftFirst("ext", "tuck", tempo(req, Tempo(ecc = 1.2f, pause = 0.25f, con = 0.9f, hold = 0.35f))), "tuck", cam, eq,
                    secondary = setOf(QUADS, OBLIQUES))
            }
        }
    }

    // ------------------------------------------------------------------ cable / machine crunches

    private fun kneel(thigh: Float = 90f, kneeX: Float = 0f, kneeY: Float = 5.5f, toePitch: Float = 76f): Pose {
        val knee = Vec3(kneeX, kneeY, 0f)
        val hip = knee + dir2(thigh) * Body.THIGH
        val ah = ankleHeightAt(toePitch)
        val dx = sqrt((Body.SHANK * Body.SHANK - (ah - kneeY) * (ah - kneeY)).coerceAtLeast(1f))
        val feet = LimbPose.foot(kneeX - dx, 11f, 0f, pitch = toePitch, knee = Vec3(0.4f, -1f, 0.05f))
        return Pose(pelvis = Vec3(hip.x, hip.y, 0f), legR = feet, legL = feet)
    }

    private fun cableCrunch(req: PatternRequest, v: String): MotionSpec {
        val t = tempo(req, Tempo(ecc = 1.5f, pause = 0.3f, con = 1f, hold = 0.4f))
        val headHands = LimbPose.hand(Vec3(9f, 38f, 8f), TargetSpace.CHEST, elbow = Vec3(0.8f, -0.4f, 0.6f))
        return when (v) {
            "machine_crunch" -> {
                val eq = listOf(
                    EquipmentItem("seat", EquipmentKind.MACHINE_SEAT, Mount.Fixed(Vec3.ZERO), size = 46f, angle = 80f),
                    EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(-48f, 0f, 0f)), size = 190f, length = 40f),
                    EquipmentItem("pivot", EquipmentKind.MARKER, Mount.Fixed(Vec3(-14f, 150f, 0f))),
                    EquipmentItem("pad_r", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.HAND_R), size = 3f, length = 12f, link = "pivot"),
                    EquipmentItem("pad_l", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.HAND_L), size = 3f, length = 12f, link = "pivot"),
                )
                val feet = LimbPose.foot(42f, 14f, 6f)
                val hands = LimbPose.hand(Vec3(15f, 28f, 18f), TargetSpace.CHEST, elbow = Vec3(0.2f, -1f, 0.4f))
                val up = Pose(pelvis = Vec3.ZERO, lean = -6f, neck = 2f, pin = Pin(BodyAnchor.SEAT, Vec3(2f, 46.6f, 0f)), legR = feet, legL = feet,
                    armR = hands, armL = hands, effort = 0.3f)
                val down = up.copy(lean = 14f, lumbar = 10f, thoracic = 26f, neck = 12f, effort = 1f)
                spec(req, mapOf("up" to up, "down" to down), liftFirst("up", "down", t), "down", Camera(yaw = 26f, pitch = 8f), eq)
            }
            "seated_cable_crunch" -> {
                val h = 44f
                val eq = listOf(
                    EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(4f, 0f, 0f)), size = h, length = 90f),
                    EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(-80f, 0f, 0f), yaw = 180f), size = 195f),
                    EquipmentItem("rope", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HANDS), link = "stack"),
                )
                val feet = LimbPose.foot(44f, 14f, 6f)
                val up = Pose(pelvis = Vec3.ZERO, lean = -4f, neck = 4f, pin = Pin(BodyAnchor.SEAT, Vec3(0f, h + 0.6f, 0f)), legR = feet, legL = feet,
                    armR = headHands, armL = headHands, effort = 0.3f)
                val down = up.copy(lean = 22f, lumbar = 10f, thoracic = 28f, neck = 14f, effort = 1f)
                spec(req, mapOf("up" to up, "down" to down), liftFirst("up", "down", t), "down", Camera(yaw = 24f, pitch = 8f), eq)
            }
            "standing_cable_crunch" -> {
                val eq = listOf(
                    EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(-60f, 0f, 0f), yaw = 180f), size = 205f),
                    EquipmentItem("rope", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HANDS), link = "stack"),
                )
                val up = stand(13f, bend = 10f).copy(armR = headHands, armL = headHands, effort = 0.3f)
                val down = up.dip(4f, -4f).copy(lean = 20f, lumbar = 8f, thoracic = 30f, neck = 14f, effort = 1f)
                spec(req, mapOf("up" to up, "down" to down), liftFirst("up", "down", t), "down", Camera(yaw = 26f, pitch = 6f), eq)
            }
            else -> {
                if (req.implement != Implement.CABLE) unsupported(req)
                val eq = listOf(
                    EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(85f, 0f, 0f)), size = 205f),
                    EquipmentItem("rope", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HANDS), link = "stack"),
                )
                val up = kneel(96f).copy(lean = 22f, neck = 2f, armR = headHands, armL = headHands, effort = 0.3f)
                val k2 = kneel(110f)
                val down = up.copy(pelvis = k2.pelvis, legR = k2.legR, legL = k2.legL, lean = 52f, lumbar = 16f, thoracic = 30f, neck = 16f, effort = 1f)
                sided(req, mapOf("up" to up, "down" to down.copy(twist = if (sideOf(req.params) == SideMode.ALTERNATE) -18f else 0f)),
                    liftFirst("up", "down", t), "down", Camera(yaw = 24f, pitch = 8f), eq, setOf("up"))
            }
        }
    }

    // ------------------------------------------------------------------ placeholders for the remaining bases (filled below)

    // ------------------------------------------------------------------ prone plank family

    private const val FOREARM_SH = 4.5f + Body.UPPER_ARM + 1f
    private val PALM_SH = 4.5f + straightArmDrop(2f, 2f, slack = 1.2f)

    private fun forearmHand(sx: Float) = LimbPose.hand(Vec3(sx + 30f, 4f, 8f), elbow = Vec3(1f, -0.9f, 0.15f))
    private fun palmHand(sx: Float, z: Float = 17f) = LimbPose.hand(Vec3(sx + 2f, 4.5f, z), elbow = Vec3(0f, -1f, 0.3f))

    /**
     * Prone body with the mid-shoulder at [sh], toes on the floor: a straight line to the toes when
     * [ankleX] is null, else the trunk angle that reaches toes planted at [ankleX] ([pike] = hips high).
     */
    private fun plankAt(
        sh: Vec3, armR: LimbPose, armL: LimbPose = armR, ankleX: Float? = null, feetZ: Float = 10f, pitch: Float = 72f,
        bend: Float = 6f, effort: Float = 0.7f, pike: Boolean = false, neck: Float = -6f, eq: List<EquipmentItem> = emptyList(),
    ): Pose {
        val ankleY = ankleHeightAt(pitch)
        val dz = feetZ - Body.HIP_HALF
        fun at(lean: Float): Pose {
            val proto = Pose(pelvis = Vec3.ZERO, lean = lean, neck = neck, scapula = Vec3(1.5f, 0f, 0f), armR = armR, armL = armL, effort = effort)
            return proto.shift(sh - midShoulder(solve(proto, eq)))
        }
        val reach = legReach(if (ankleX == null) bend else bend.coerceAtLeast(6f))
        val q: Pose
        val ax: Float
        if (ankleX == null) {
            val length = Body.LUMBAR + Body.THORACIC + Body.LEG_REACH
            val slope = Math.toDegrees(atan2((sh.y - ankleY).toDouble(), length.toDouble())).toFloat()
            q = at(90f - slope)
            val hip = q.pelvis
            val slackReach = legReach(bend + 5f)
            ax = hip.x - sqrt((slackReach * slackReach - (hip.y - ankleY) * (hip.y - ankleY) - dz * dz).coerceAtLeast(1f))
        } else {
            fun err(lean: Float): Float {
                val hip = at(lean).pelvis
                val d = sqrt((hip.x - ankleX) * (hip.x - ankleX) + (hip.y - ankleY) * (hip.y - ankleY) + dz * dz)
                return abs(d - reach)
            }
            var best = if (pike) 120f else 80f
            var bestErr = Float.MAX_VALUE
            var lean = if (pike) 96f else 40f
            val end = if (pike) 160f else 98f
            while (lean <= end) {
                val e = err(lean)
                if (e < bestErr) { bestErr = e; best = lean }
                lean += 1f
            }
            var l2 = best - 1f
            while (l2 <= best + 1f) {
                val e = err(l2)
                if (e < bestErr) { bestErr = e; best = l2 }
                l2 += 0.05f
            }
            q = at(best)
            ax = ankleX
        }
        val foot = LimbPose.foot(ax, feetZ, 0f, pitch = pitch, knee = Vec3(0f, -1f, 0f))
        return q.legs(foot)
    }

    private fun plankFamily(req: PatternRequest, v: String): MotionSpec {
        val cam = Camera(yaw = 20f, pitch = 10f)
        val eq = arrayListOf(mat())
        val sec = setOf(OBLIQUES, FRONT_DELTS, GLUTES, QUADS)
        fun forearm(sx: Float = 0f, effort: Float = 0.7f, ankleX: Float? = null) =
            plankAt(Vec3(sx, FOREARM_SH, 0f), forearmHand(0f), ankleX = ankleX, effort = effort, eq = eq)
        fun palm(effort: Float = 0.7f, feetZ: Float = 10f, ankleX: Float? = null) =
            plankAt(Vec3(0f, PALM_SH, 0f), palmHand(0f), ankleX = ankleX, feetZ = feetZ, effort = effort, eq = eq)
        val fast = Tempo.from(req.params, Tempo(ecc = 0.3f, pause = 0.05f, con = 0.3f, hold = 0.05f))
        return when (v) {
            "plank_hold" -> plank(req)
            "high_plank", "weighted_plank" -> {
                val weighted = v == "weighted_plank"
                if (weighted) eq += EquipmentItem("plate", EquipmentKind.PLATE, Mount.Anchored(BodyAnchor.UPPER_BACK, Vec3(-12f, 4f, 0f)), size = 20f, length = 2f)
                val hold = if (weighted) forearm() else palm()
                val inhale = hold.copy(thoracic = -2f, scapula = Vec3(2.5f, 0f, 0f), effort = 1f)
                spec(req, mapOf("hold" to hold, "inhale" to inhale), breathingSequence("hold", "inhale"), "hold", cam, eq, secondary = sec)
            }
            "plank_jack" -> {
                val narrow = palm(0.7f, 9f)
                val wide = plankAt(Vec3(0f, PALM_SH, 0f), palmHand(0f), feetZ = 30f, effort = 0.9f, eq = eq)
                spec(req, mapOf("narrow" to narrow, "wide" to wide.copy(pelvis = wide.pelvis + Vec3(0f, 1.5f, 0f))),
                    listOf(Step("narrow", 0.08f), Step("wide", 0.32f), Step("wide", 0.08f), Step("narrow", 0.32f)), "wide", Camera(yaw = 30f, pitch = 14f), eq,
                    secondary = setOf(OBLIQUES, GLUTES, FRONT_DELTS))
            }
            "plank_up_down" -> {
                val f = forearm(effort = 0.6f)
                val mid = plankAt(Vec3(0f, (FOREARM_SH + PALM_SH) / 2f, 0f), palmHand(0f), forearmHand(0f), effort = 1f, eq = eq)
                val high = plankAt(Vec3(0f, PALM_SH, 0f), palmHand(0f), effort = 0.8f, eq = eq)
                val mid2 = plankAt(Vec3(0f, (FOREARM_SH + PALM_SH) / 2f, 0f), forearmHand(0f), palmHand(0f), effort = 1f, eq = eq)
                spec(req, mapOf("forearm" to f, "mid" to mid, "high" to high, "mid2" to mid2),
                    listOf(Step("forearm", 0.2f), Step("mid", 0.55f), Step("high", 0.55f), Step("high", 0.15f), Step("mid2", 0.55f), Step("forearm", 0.55f)),
                    "mid", cam, eq, primary = setOf(ABS, MuscleRegion.TRICEPS), secondary = sec)
            }
            "plank_leg_lift", "spiderman_plank" -> {
                val hold = forearm()
                val leg = if (v == "plank_leg_lift") legP(hold.lean, -16f, 0f, plantar = 30f) else legP(hold.lean, 78f, 104f, abd = 46f)
                val lift = hold.copy(legR = leg, effort = 1f)
                sided(req, mapOf("hold" to hold, "lift" to lift), liftFirst("hold", "lift", tempo(req, Tempo(ecc = 0.9f, pause = 0.3f, con = 0.8f, hold = 0.4f))), "lift",
                    if (v == "spiderman_plank") Camera(yaw = 30f, pitch = 22f) else cam, eq, setOf("hold"), always = true, secondary = sec)
            }
            "mountain_climber", "cross_climber" -> {
                val hold = palm(0.8f)
                val drive = hold.copy(legR = legP(hold.lean, 96f, 112f, abd = if (v == "cross_climber") -18f else 0f), effort = 1f)
                val (k, _) = alternate(mapOf("drive" to drive), emptyList())
                spec(req, k, listOf(Step("drive", 0.08f), Step("drive_l", 0.3f), Step("drive_l", 0.08f), Step("drive", 0.3f)), "drive",
                    if (v == "cross_climber") Camera(yaw = 30f, pitch = 20f) else cam, eq, secondary = setOf(OBLIQUES, QUADS, FRONT_DELTS))
            }
            "body_saw" -> {
                val fwd = plankAt(Vec3(6f, FOREARM_SH, 0f), forearmHand(0f), effort = 0.8f, eq = eq)
                val back = plankAt(Vec3(-12f, FOREARM_SH - 1f, 0f), forearmHand(0f), effort = 1f, eq = eq)
                spec(req, mapOf("fwd" to fwd, "back" to back), lowerFirst("fwd", "back", tempo(req, Tempo(ecc = 1.2f, pause = 0.2f, con = 1.2f, hold = 0.2f))), "back", cam, eq, secondary = sec)
            }
            "stir_pot" -> stirPot(req)
            "fallout" -> fallout(req)
            "butt_up" -> {
                val f = forearm(effort = 0.6f)
                val pike = plankAt(Vec3(-10f, FOREARM_SH - 1f, 0f), forearmHand(0f), ankleX = f.legR.target.x, bend = 4f, pike = true, effort = 1f, eq = eq)
                spec(req, mapOf("plank" to f, "pike" to pike), liftFirst("plank", "pike", tempo(req, Tempo(ecc = 1.1f, pause = 0.3f, con = 1f, hold = 0.4f))), "pike", cam, eq, secondary = sec)
            }
            "ball_knee_tuck", "suspension_knee_tuck" -> kneeTuck(req, v == "suspension_knee_tuck")
            "shoulder_tap" -> {
                val hold = palm(0.7f, 22f)
                val tap = hold.copy(armR = LimbPose.hand(Vec3(7f, 21f, -16f), TargetSpace.CHEST, elbow = Vec3(1f, -0.3f, 0.6f)), roll = -5f, effort = 1f)
                sided(req, mapOf("hold" to hold, "tap" to tap), liftFirst("hold", "tap", tempo(req, Tempo(ecc = 0.45f, pause = 0.15f, con = 0.45f, hold = 0.15f))), "tap",
                    Camera(yaw = 34f, pitch = 16f), eq, setOf("hold"), always = true, secondary = setOf(OBLIQUES, FRONT_DELTS))
            }
            else -> unsupported(req)
        }
    }

    /** Forearms on a stability ball, body straight, the forearms stir small circles. */
    private fun stirPot(req: PatternRequest): MotionSpec {
        val ballX = 34f
        val eq = listOf(EquipmentItem("ball", EquipmentKind.STABILITY_BALL, Mount.Fixed(Vec3(ballX, 32f, 0f)), size = 32f))
        val top = 64f
        var ax = -88f
        fun at(dx: Float, dz: Float): Pose {
            val sh = Vec3(ballX - 6f + dx, top + 3f + Body.UPPER_ARM, dz)
            val hand = LimbPose.hand(Vec3(ballX + 14f + dx, top - 4f, 6f), elbow = Vec3(1f, -0.9f, 0.15f))
            return plankAt(sh, hand.copy(target = Vec3(hand.target.x, hand.target.y, 6f - dz)), hand.copy(target = Vec3(hand.target.x, hand.target.y, 6f + dz)), ankleX = ax + 8f, bend = 16f, eq = eq, effort = 1f)
        }
        val c0 = plankAt(Vec3(ballX - 6f, top + 3f + Body.UPPER_ARM, 0f), LimbPose.hand(Vec3(ballX + 14f, top - 4f, 6f), elbow = Vec3(1f, -0.9f, 0.15f)), eq = eq)
        ax = c0.legR.target.x
        val n = at(5f, 0f); val e = at(0f, 5f); val so = at(-5f, 0f); val w = at(0f, -5f)
        return spec(req, mapOf("n" to n, "e" to e, "s" to so, "w" to w),
            listOf(Step("e", 0.6f, Easing.LINEAR), Step("s", 0.6f, Easing.LINEAR), Step("w", 0.6f, Easing.LINEAR), Step("n", 0.6f, Easing.LINEAR)),
            "n", Camera(yaw = 24f, pitch = 12f), eq, secondary = setOf(OBLIQUES, FRONT_DELTS))
    }

    /** Suspension fallout: straight body pivoting forward over the toes while the arms rise overhead in the straps. */
    private fun fallout(req: PatternRequest): MotionSpec {
        val eq = listOf(
            EquipmentItem("straps", EquipmentKind.SUSPENSION, Mount.Fixed(Vec3(70f, 245f, 0f)), link = "h_r,h_l"),
            EquipmentItem("h_r", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_R)),
            EquipmentItem("h_l", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_L)),
        )
        val feet = LimbPose.foot(0f, 11f, 0f, pitch = 30f, knee = Vec3(1f, 0f, 0.1f))
        val ankle = Vec3(0f, ankleHeightAt(30f), 0f)
        fun at(lean: Float, armFlex: Float, effort: Float): Pose {
            val d = Vec3(sin(lean.toRad()), cos(lean.toRad()), 0f)
            val hip = ankle + d * sqrt(legReach(2f) * legReach(2f) - 4f)
            val arms = LimbPose.armFk(flex = armFlex, abd = 10f, bend = 6f, pronation = 180f)
            return Pose(pelvis = Vec3(hip.x, hip.y, 0f), lean = lean, neck = -4f, legR = feet, legL = feet, armR = arms, armL = arms, effort = effort)
        }
        val start = at(18f, 80f, 0.4f)
        val out = at(48f, 162f, 1f)
        return spec(req, mapOf("start" to start, "out" to out), liftFirst("start", "out", tempo(req, Tempo(ecc = 1.2f, pause = 0.3f, con = 1.8f, hold = 0.4f))), "out",
            Camera(yaw = 22f, pitch = 6f), eq, secondary = setOf(LATS, FRONT_DELTS, OBLIQUES))
    }

    /** High plank with the shins on a stability ball (or the feet in suspension straps); the knees tuck to the chest. */
    private fun kneeTuck(req: PatternRequest, straps: Boolean): MotionSpec {
        val ankleTarget = if (straps) 50f else 71f
        val sh = Vec3(0f, PALM_SH, 0f)
        val hands = palmHand(0f)
        val eqBase = if (straps) emptyList() else listOf(EquipmentItem("ball", EquipmentKind.STABILITY_BALL, Mount.Keyed(Vec3(-90f, 32f, 0f)), size = 32f))
        fun at(lean: Float, flex: Float, bend: Float, effort: Float): Pose {
            val legs = legP(lean, flex, bend, plantar = 40f)
            val proto = Pose(pelvis = Vec3.ZERO, lean = lean, neck = -6f, scapula = Vec3(1.5f, 0f, 0f), armR = hands, armL = hands, legR = legs, legL = legs, effort = effort)
            return proto.shift(sh - midShoulder(solve(proto, eqBase)))
        }
        fun fit(flex: Float, bend: Float, lo: Float, hi: Float, effort: Float): Pose {
            var best = lo; var bestErr = Float.MAX_VALUE
            var l = lo
            while (l <= hi) {
                val q = at(l, flex, bend, effort)
                val e = abs(solve(q, eqBase).limb(Limb.LEG_R).end.y - ankleTarget)
                if (e < bestErr) { bestErr = e; best = l }
                l += 0.5f
            }
            val q = at(best, flex, bend, effort)
            if (straps) return q
            val ankle = solve(q, eqBase).limb(Limb.LEG_R).end
            return q.copy(equipment = mapOf("ball" to Vec3(ankle.x + 3f, 32f, 0f)))
        }
        val ext = fit(0f, 3f, 70f, 115f, 0.6f)
        val tuck = fit(104f, 118f, 80f, 150f, 1f)
        val eq = if (straps) {
            val a = solve(ext, emptyList()).limb(Limb.LEG_R).end
            listOf(
                EquipmentItem("straps", EquipmentKind.SUSPENSION, Mount.Fixed(Vec3(a.x + 30f, 240f, 0f)), link = "f_r,f_l"),
                EquipmentItem("f_r", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.FOOT_R)),
                EquipmentItem("f_l", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.FOOT_L)),
            )
        } else {
            eqBase
        }
        return spec(req, mapOf("ext" to ext, "tuck" to tuck), liftFirst("ext", "tuck", tempo(req, Tempo(ecc = 1f, pause = 0.25f, con = 0.9f, hold = 0.35f))), "tuck",
            Camera(yaw = 20f, pitch = 8f), eq, secondary = setOf(OBLIQUES, QUADS, FRONT_DELTS))
    }

    // ------------------------------------------------------------------ quadruped (bird dog, bear)

    private fun quadAt(kneeY: Float, toePitch: Float, effort: Float, eq: List<EquipmentItem>): Pose {
        val knee = Vec3(0f, kneeY, 0f)
        val pelvis = knee + Vec3(0f, Body.THIGH, 0f)
        val ah = ankleHeightAt(toePitch)
        val dx = sqrt((Body.SHANK * Body.SHANK - (ah - kneeY) * (ah - kneeY)).coerceAtLeast(1f))
        val feet = LimbPose.foot(-dx, 11f, 0f, pitch = toePitch, knee = Vec3(0.4f, -1f, 0.05f))
        val shY = 4.5f + straightArmDrop(2f, 3f, slack = 1.5f)
        fun at(lean: Float): Pose = Pose(pelvis = pelvis, lean = lean, neck = -14f, legR = feet, legL = feet, effort = effort)
        var best = 70f; var bestErr = Float.MAX_VALUE
        var l = 50f
        while (l <= 95f) {
            val e = abs(midShoulder(solve(at(l), eq)).y - shY)
            if (e < bestErr) { bestErr = e; best = l }
            l += 0.25f
        }
        val q = at(best)
        val s = midShoulder(solve(q, eq))
        val hand = LimbPose.hand(Vec3(s.x + 2f, 4.5f, 16f), elbow = Vec3(0f, -1f, 0.3f))
        return q.arms(hand)
    }

    private fun quadruped(req: PatternRequest, v: String): MotionSpec {
        val eq = listOf(mat(-40f, 180f))
        val cam = Camera(yaw = 22f, pitch = 10f)
        return when (v) {
            "bird_dog" -> {
                val hold = quadAt(5.5f, 76f, 0.4f, eq)
                val ext = hold.copy(armR = LimbPose.armFk(flex = 172f, abd = 8f, bend = 4f, pronation = 90f), legL = legP(hold.lean, -10f, 2f, plantar = 30f), effort = 1f)
                sided(req, mapOf("hold" to hold, "ext" to ext), liftFirst("hold", "ext", tempo(req, Tempo(ecc = 1.1f, pause = 0.3f, con = 1.1f, hold = 0.8f))), "ext", cam, eq,
                    setOf("hold"), always = true, primary = setOf(LOWER_BACK, GLUTES, ABS), secondary = setOf(OBLIQUES, MuscleRegion.REAR_DELTS))
            }
            "bear_plank" -> {
                val hold = quadAt(11f, 70f, 0.9f, eq)
                val inhale = hold.copy(thoracic = -2f, effort = 1f)
                spec(req, mapOf("hold" to hold, "inhale" to inhale), breathingSequence("hold", "inhale"), "hold", cam, eq, secondary = setOf(QUADS, FRONT_DELTS, OBLIQUES))
            }
            else -> {
                // Bear crawl on the spot: opposite hand and foot step forward together, then the other pair.
                val base = quadAt(11f, 70f, 0.8f, eq)
                val s = base.armR.target
                val f = base.legR.target
                fun hand(dx: Float, lift: Float) = base.armR.copy(target = Vec3(s.x + dx, s.y + lift, s.z))
                fun foot(dx: Float) = LimbPose.foot(f.x + dx, f.z, 0f, pitch = 70f, knee = Vec3(0.4f, -1f, 0.05f))
                val a = base.copy(armR = hand(12f, 0f), armL = hand(-6f, 0f), legL = foot(10f), legR = foot(-8f), effort = 1f)
                val swing = base.copy(armR = hand(3f, 0f), armL = hand(3f, 9f), effort = 0.9f,
                    legR = LimbPose(target = Vec3(f.x + 1f, 22f, f.z), pole = Vec3(0.4f, -1f, 0.05f), endPitch = 60f), legL = foot(1f))
                val b = a.mirrored()
                val swing2 = swing.mirrored()
                spec(req, mapOf("a" to a, "swing" to swing, "b" to b, "swing2" to swing2),
                    listOf(Step("a", 0.1f), Step("b", 0.55f, Easing.IN_OUT, listOf("swing")), Step("b", 0.1f), Step("a", 0.55f, Easing.IN_OUT, listOf("swing2"))),
                    "a", cam, eq, secondary = setOf(QUADS, FRONT_DELTS, OBLIQUES))
            }
        }
    }

    // ------------------------------------------------------------------ rollouts (ab wheel / barbell)

    private fun rollout(req: PatternRequest, v: String): MotionSpec {
        val barbell = req.implement == Implement.BARBELL
        val r = if (barbell) 22.5f else 9f
        val wheel = if (barbell) {
            EquipmentItem("wheel", EquipmentKind.BARBELL, Mount.Keyed(Vec3(30f, r, 0f)), size = r)
        } else {
            EquipmentItem("wheel", EquipmentKind.AB_WHEEL, Mount.Keyed(Vec3(30f, r, 0f)), size = r)
        }
        val eq = listOf(mat(-40f, 220f), wheel)
        val gz = if (barbell) 22f else 9.5f
        val hands = LimbPose.hand(Vec3(0f, 0f, gz), TargetSpace.EQUIPMENT, "wheel", elbow = Vec3(-1f, 0f, 0.3f))
        fun place(q: Pose, slack: Float): Pose {
            val sk = solve(q.copy(equipment = mapOf("wheel" to Vec3(0f, r, 0f))), eq)
            val s = midShoulder(sk)
            val dy = s.y - r
            val reach = Body.ARM_REACH - slack
            val dzz = gz - Body.SHOULDER_IN_CHEST.z
            val dx = sqrt((reach * reach - dy * dy - dzz * dzz).coerceAtLeast(1f))
            return q.copy(equipment = mapOf("wheel" to Vec3(s.x + dx, r, 0f)))
        }
        if (v == "standing_rollout") {
            val feet = LimbPose.foot(0f, 11f, 0f, pitch = 34f, knee = Vec3(1f, 0f, 0.1f))
            val start = place(Pose(pelvis = Vec3(-10f, 86f, 0f), lean = 92f, neck = -20f, lumbar = 18f, thoracic = 8f, legR = feet, legL = feet, armR = hands, armL = hands, effort = 0.4f), 1.5f)
            val ankle = Vec3(0f, ankleHeightAt(34f), 0f)
            val toes = LimbPose.foot(0f, 11f, 0f, pitch = 62f, knee = Vec3(1f, 0f, 0.1f))
            val ankleT = Vec3(0f, ankleHeightAt(62f), 0f)
            fun line(lean: Float, effort: Float): Pose {
                val d = Vec3(sin(lean.toRad()), cos(lean.toRad()), 0f)
                val hip = ankleT + d * sqrt(legReach(4f) * legReach(4f) - 4f)
                return place(Pose(pelvis = Vec3(hip.x, hip.y, 0f), lean = lean, neck = -8f, legR = toes, legL = toes, armR = hands, armL = hands, effort = effort), 1.5f)
            }
            val mid = line(70f, 0.8f).copy(lean = 76f, lumbar = 4f)
            val out = line(80f, 1f)
            return spec(req, mapOf("start" to start, "mid" to mid, "out" to out), liftFirst("start", "out", tempo(req, Tempo(ecc = 1.2f, pause = 0.3f, con = 2f, hold = 0.3f)), viaUp = listOf("mid")),
                "mid", Camera(yaw = 22f, pitch = 8f), eq, secondary = setOf(LATS, FRONT_DELTS, OBLIQUES))
        }
        fun kneeling(thigh: Float, lean: Float, effort: Float): Pose {
            val k = kneel(thigh)
            return place(k.copy(lean = lean, neck = -10f, armR = hands, armL = hands, effort = effort), 1.2f)
        }
        val start = kneeling(102f, 66f, 0.4f)
        val mid = kneeling(62f, 78f, 0.8f)
        val out = kneeling(30f, 86f, 1f)
        return spec(req, mapOf("start" to start, "mid" to mid, "out" to out), liftFirst("start", "out", tempo(req, Tempo(ecc = 1.1f, pause = 0.3f, con = 1.8f, hold = 0.3f)), viaUp = listOf("mid")),
            "mid", Camera(yaw = 22f, pitch = 8f), eq, secondary = setOf(LATS, FRONT_DELTS, OBLIQUES))
    }
    // ------------------------------------------------------------------ side-lying / side plank (roll 90: left side down, front to the camera)

    private val UP = Vec3(0f, 1f, 0f)
    private val FRONT = Vec3(0f, 0f, 1f)

    /** Side-lying body with its LEFT (bottom) shoulder at [sh]. */
    private fun sideAt(lean: Float, sh: Vec3, eq: List<EquipmentItem>, sideBend: Float = 0f, twist: Float = 0f, armR: LimbPose = LimbPose.ARM_HANG, armL: LimbPose = LimbPose.ARM_HANG): Pose {
        val proto = Pose(pelvis = Vec3.ZERO, lean = lean, roll = 90f, sideBend = sideBend, twist = twist, neck = 2f, armR = armR, armL = armL)
        return proto.shift(sh - solve(proto, eq).shoulders[1])
    }

    private class SideFrame(val bottomHip: Vec3, val topHip: Vec3, val spine: Vec3)

    private fun sideFrame(q: Pose, eq: List<EquipmentItem>): SideFrame {
        val sk = solve(q, eq)
        return SideFrame(sk.limb(Limb.LEG_L).root, sk.limb(Limb.LEG_R).root, sk.pelvisFrame.yAxis)
    }

    /** Scans the trunk lean (side-lying) so that [f](pose) is closest to zero. */
    private fun scanLean(lo: Float, hi: Float, f: (Float) -> Float): Float {
        var best = lo; var bestErr = Float.MAX_VALUE
        var l = lo
        while (l <= hi) {
            val e = abs(f(l))
            if (e < bestErr) { bestErr = e; best = l }
            l += 0.5f
        }
        return best
    }

    private fun sideLeg(side: Side, ankle: Vec3, pole: Vec3 = FRONT, toes: Boolean = true, yaw: Float? = null) = worldLimb(side, ankle, pole, toesZ = toes, yaw = yaw)

    /** Straight, stacked legs from the hips of [q] (top ankle rests [stack] cm above the bottom one); [topRaise]° abducts the top leg. */
    private fun stackedLegs(q: Pose, eq: List<EquipmentItem>, bend: Float = 4f, stack: Float = 11f, topRaise: Float = 0f): Pose {
        val f = sideFrame(q, eq)
        val reach = legReach(bend)
        val ab = f.bottomHip - f.spine * reach
        val topDir = if (topRaise > 0f) (-f.spine * cos(topRaise.toRad()) + UP * sin(topRaise.toRad())).normalized() else (ab + UP * stack - f.topHip).normalized()
        val at = f.topHip + topDir * reach
        return q.copy(legL = sideLeg(Side.LEFT, ab), legR = sideLeg(Side.RIGHT, at))
    }

    private fun side(req: PatternRequest, v: String): MotionSpec {
        val cam = Camera(yaw = 6f, pitch = 14f)
        val eq = arrayListOf(mat(-60f, 220f))
        val onHip = LimbPose.armFk(flex = 6f, abd = 4f, bend = 14f)
        val forearmL = { sh: Vec3 -> worldLimb(Side.LEFT, Vec3(sh.x + 5f, 4f, sh.z + 23f), Vec3(0f, -1f, 0f)) }
        val prim = setOf(OBLIQUES, ABS)
        val sec = setOf(GLUTES, MuscleRegion.SIDE_DELTS)
        val hold = Tempo.from(req.params, Tempo(ecc = 1f, pause = 0.3f, con = 1f, hold = 0.6f))
        fun plankSide(armR: LimbPose, straight: Boolean, bend: Float = 4f, topRaise: Float = 0f, effort: Float = 0.8f, twist: Float = 0f): Pose {
            val sh = Vec3(0f, if (straight) PALM_SH - 2f else FOREARM_SH, 0f)
            val armL = if (straight) worldLimb(Side.LEFT, Vec3(sh.x + 2f, 4.5f, sh.z + 4f), Vec3(-1f, 0f, 0f)) else forearmL(sh)
            val lean = scanLean(60f, 100f) { l ->
                val q = sideAt(l, sh, eq, armR = armR, armL = armL)
                val fr = sideFrame(q, eq)
                (fr.bottomHip - fr.spine * legReach(bend)).y - Body.ANKLE_HEIGHT
            }
            return stackedLegs(sideAt(lean, sh, eq, twist = twist, armR = armR, armL = armL), eq, bend, topRaise = topRaise).copy(effort = effort)
        }
        return when (v) {
            "side_plank", "straight_side_plank" -> {
                val q = plankSide(onHip, v == "straight_side_plank")
                val inhale = q.copy(sideBend = 3f, effort = 1f)
                spec(req, mapOf("hold" to q, "inhale" to inhale), breathingSequence("hold", "inhale"), "hold", cam, eq, prim, sec)
            }
            "star_side_plank" -> {
                val up = LimbPose.armFk(flex = 0f, abd = 86f, bend = 4f)
                val q = plankSide(up, true, topRaise = 32f, effort = 1f)
                val inhale = q.copy(sideBend = 3f)
                spec(req, mapOf("hold" to q, "inhale" to inhale), breathingSequence("hold", "inhale"), "hold", cam, eq, prim, sec + setOf(ADDUCTORS))
            }
            "hip_dip" -> {
                val top = plankSide(onHip, false, bend = 18f)
                val dip = top.copy(lean = top.lean - 12f, sideBend = -10f, effort = 1f)
                val sh = Vec3(0f, FOREARM_SH, 0f)
                val dipPlaced = sideAt(dip.lean, sh, eq, sideBend = -10f, armR = onHip, armL = forearmL(sh)).copy(legR = top.legR, legL = top.legL, effort = 1f)
                spec(req, mapOf("top" to top, "dip" to dipPlaced), lowerFirst("top", "dip", hold), "dip", cam, eq, prim, sec)
            }
            "reach_through" -> {
                val up = LimbPose.armFk(flex = 0f, abd = 84f, bend = 4f)
                val top = plankSide(up, false, bend = 10f, effort = 0.7f)
                val sh = Vec3(0f, FOREARM_SH, 0f)
                val thread = sideAt(top.lean, sh, eq, twist = 34f, armR = LimbPose.armFk(flex = 70f, abd = -30f, bend = 14f), armL = forearmL(sh))
                    .copy(legR = top.legR, legL = top.legL, effort = 1f)
                spec(req, mapOf("top" to top, "thread" to thread), liftFirst("top", "thread", hold), "thread", cam, eq, prim, sec)
            }
            "kneeling_side_plank" -> {
                val sh = Vec3(0f, FOREARM_SH, 0f)
                val lean = scanLean(45f, 100f) { l ->
                    val fr = sideFrame(sideAt(l, sh, eq, armR = onHip, armL = forearmL(sh)), eq)
                    (fr.bottomHip - fr.spine * Body.THIGH).y - 6.5f
                }
                val q = sideAt(lean, sh, eq, armR = onHip, armL = forearmL(sh))
                val fr = sideFrame(q, eq)
                val kb = fr.bottomHip - fr.spine * Body.THIGH
                val ab = kb + Vec3(0f, 1.5f, -sqrt(Body.SHANK * Body.SHANK - 2.25f))
                val at = ab + UP * 11f
                val pole = (-fr.spine + FRONT).normalized()
                val legs = q.copy(legL = sideLeg(Side.LEFT, ab, pole, yaw = 180f), legR = sideLeg(Side.RIGHT, at, pole, yaw = 180f), effort = 0.8f)
                spec(req, mapOf("hold" to legs, "inhale" to legs.copy(sideBend = 3f, effort = 1f)), breathingSequence("hold", "inhale"), "hold", cam, eq, prim, sec)
            }
            "copenhagen" -> {
                val h = 42f
                val sh = Vec3(0f, FOREARM_SH, 0f)
                val reach = legReach(3f)
                val lean = scanLean(70f, 130f) { l ->
                    val fr = sideFrame(sideAt(l, sh, eq, armR = onHip, armL = forearmL(sh)), eq)
                    (fr.topHip - fr.spine * reach).y - (h + 8f)
                }
                val q = sideAt(lean, sh, eq, armR = onHip, armL = forearmL(sh))
                val fr = sideFrame(q, eq)
                val at = fr.topHip - fr.spine * reach
                val kb = fr.bottomHip - fr.spine * 40f
                val ab = Vec3(kb.x + 6f, (kb.y - 34f).coerceAtLeast(13f), kb.z - 18f)
                eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(at.x + 4f, 0f, at.z)), size = h, length = 46f)
                val held = q.copy(legR = sideLeg(Side.RIGHT, at), legL = sideLeg(Side.LEFT, ab, (FRONT - fr.spine).normalized()), effort = 1f)
                spec(req, mapOf("hold" to held, "inhale" to held.copy(sideBend = 2f)), breathingSequence("hold", "inhale"), "hold", cam, eq, setOf(ADDUCTORS, OBLIQUES), setOf(ABS, GLUTES))
            }
            "side_crunch", "side_jackknife" -> {
                val proto = Pose(pelvis = Vec3(0f, 17.5f, 0f), lean = 90f, roll = 90f, neck = 2f, armR = HANDS_HEAD, armL = LimbPose.armFk(flex = 75f, abd = 6f, bend = 30f))
                val down = stackedLegs(proto, eq, bend = 6f, stack = 13f).copy(effort = 0.3f)
                val up = if (v == "side_jackknife") {
                    stackedLegs(proto.copy(sideBend = 26f, neck = 6f), eq, bend = 6f, topRaise = 38f).copy(effort = 1f)
                } else {
                    down.copy(sideBend = 24f, neck = 6f, effort = 1f)
                }
                spec(req, mapOf("down" to down, "up" to up), liftFirst("down", "up", hold), "up", cam, eq, prim, setOf(ABS))
            }
            "ball_side_crunch" -> {
                eq.clear()
                eq += EquipmentItem("ball", EquipmentKind.STABILITY_BALL, Mount.Fixed(Vec3(0f, 32f, 0f)), size = 32f)
                val proto = Pose(pelvis = Vec3(-4f, 76f, 0f), roll = 90f, neck = 0f, armR = HANDS_HEAD, armL = HANDS_HEAD)
                val reach = legReach(6f)
                val lean = scanLean(30f, 80f) { l ->
                    val fr = sideFrame(proto.copy(lean = l), eq)
                    (fr.bottomHip - fr.spine * reach).y - Body.ANKLE_HEIGHT
                }
                val fr = sideFrame(proto.copy(lean = lean), eq)
                val ab = fr.bottomHip - fr.spine * reach
                val at = fr.topHip - fr.spine * reach
                val base = proto.copy(lean = lean, legL = sideLeg(Side.LEFT, ab + Vec3(0f, 0f, -9f)), legR = sideLeg(Side.RIGHT, fr.topHip + (Vec3(at.x, ab.y + 2f, ab.z + 12f) - fr.topHip).normalized() * reach))
                val down = base.copy(sideBend = -20f, neck = -8f, effort = 0.3f)
                val up = base.copy(sideBend = 18f, neck = 8f, effort = 1f)
                spec(req, mapOf("down" to down, "up" to up), liftFirst("down", "up", hold), "up", cam, eq, prim, setOf(ABS))
            }
            "side_bend_45" -> {
                eq.clear()
                val len = 92f
                val a = 45f
                eq += EquipmentItem("hyper", EquipmentKind.HYPER_BENCH, Mount.Fixed(Vec3(-70f, 0f, 0f)), length = len, angle = a)
                val p0 = Vec3(-70f, 0f, 0f)
                val dir = Vec3(cos(a.toRad()), sin(a.toRad()), 0f)
                val n = Vec3(sin(a.toRad()), -cos(a.toRad()), 0f)
                val pelvis = p0 + dir * (len + 4f) - n * 12f
                val base = Pose(pelvis = pelvis, lean = 90f - a, roll = 90f, neck = 0f, armR = HANDS_HEAD, armL = HANDS_HEAD)
                val fr = sideFrame(base, eq)
                val reach = legReach(3f)
                val legs = base.copy(legL = sideLeg(Side.LEFT, fr.bottomHip - fr.spine * reach), legR = sideLeg(Side.RIGHT, fr.topHip - fr.spine * reach))
                val down = legs.copy(sideBend = -30f, neck = -6f, effort = 0.4f)
                val up = legs.copy(sideBend = 12f, neck = 6f, effort = 1f)
                spec(req, mapOf("down" to down, "up" to up), liftFirst("down", "up", hold), "up", cam, eq, prim, setOf(LOWER_BACK))
            }
            else -> unsupported(req)
        }
    }
    // ------------------------------------------------------------------ standing / half-kneeling: anti-rotation, rotation, side bends

    private fun halfKneel(): Pose {
        val k = kneel(90f)
        val front = LimbPose.foot(k.pelvis.x + 44f, 13f, 6f, knee = Vec3(1f, 0f, 0.1f))
        return k.copy(legR = front)
    }

    /** World point at [frac] of arm reach from the solved mid-shoulder of [q], in direction [d]. */
    private fun reachPoint(q: Pose, eq: List<EquipmentItem>, d: Vec3, dist: Float): Vec3 = midShoulder(solve(q, eq)) + d.normalized() * dist

    private fun cableItems(z: Float, h: Float, handle: BodyAnchor = BodyAnchor.HANDS, x: Float = 0f): List<EquipmentItem> = listOf(
        EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(x, 0f, z), yaw = if (z > 0f) -90f else 90f), size = h),
        EquipmentItem("handle", EquipmentKind.CABLE_HANDLE, Mount.Anchored(handle), link = "stack"),
    )

    private val HAND_ON_HIP = LimbPose.hand(Vec3(4f, 6f, 17f), TargetSpace.PELVIS, elbow = Vec3(-0.6f, 0f, 1f))

    private fun standing(req: PatternRequest, v: String): MotionSpec {
        val front = Camera(yaw = 62f, pitch = 8f)
        val quick = tempo(req, Tempo(ecc = 1.1f, pause = 0.3f, con = 0.9f, hold = 0.4f))
        return when (v) {
            "vacuum" -> {
                val q = stand(13f).copy(armR = HAND_ON_HIP, armL = HAND_ON_HIP, effort = 0.4f)
                val pull = q.copy(thoracic = 4f, lean = 3f, neck = 4f, effort = 1f)
                spec(req, mapOf("rest" to q, "pull" to pull), breathingSequence("rest", "pull", 5f), "pull", Camera(yaw = 30f, pitch = 6f), emptyList(), setOf(ABS), setOf(OBLIQUES))
            }
            "suitcase_hold" -> {
                val eq = listOf(handInHand("db", if (req.implement == Implement.KETTLEBELL) EquipmentKind.KETTLEBELL else EquipmentKind.DUMBBELL, BodyAnchor.HAND_R))
                val q = stand(12f).copy(armR = LimbPose.armFk(flex = 2f, abd = 7f, bend = 4f, pronation = 90f), armL = HAND_ON_HIP, effort = 0.8f)
                val brace = q.copy(sideBend = -3f, effort = 1f)
                spec(req, mapOf("hold" to q, "brace" to brace), breathingSequence("hold", "brace"), "hold", Camera(yaw = 70f, pitch = 6f), eq, setOf(OBLIQUES), setOf(ABS, FOREARMS, TRAPS))
            }
            "side_bend" -> {
                if (req.implement == Implement.BARBELL) {
                    val eq = listOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.UPPER_BACK)))
                    val hands = LimbPose.hand(Vec3(0f, 0f, 40f), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-0.9f, -1f, 0.25f))
                    val c = stand(18f).copy(armR = hands, armL = hands, effort = 0.4f)
                    val r = c.copy(sideBend = 22f, effort = 1f)
                    val l = c.copy(sideBend = -22f, effort = 1f)
                    spec(req, mapOf("c" to c, "r" to r, "l" to l),
                        listOf(Step("c", 0.2f), Step("r", 1f), Step("r", 0.25f), Step("c", 0.8f), Step("l", 1f), Step("l", 0.25f), Step("c", 0.8f)), "r", front, eq, setOf(OBLIQUES), setOf(ABS, LOWER_BACK))
                } else {
                    val eq = listOf(handInHand("db", EquipmentKind.DUMBBELL, BodyAnchor.HAND_R))
                    val q = stand(13f).copy(armR = LimbPose.armFk(flex = 2f, abd = 5f, bend = 4f, pronation = 90f), armL = HANDS_HEAD)
                    val down = q.copy(sideBend = 24f, effort = 0.5f)
                    val up = q.copy(sideBend = -12f, effort = 1f)
                    spec(req, mapOf("down" to down, "up" to up), liftFirst("down", "up", quick), "up", front, eq, setOf(OBLIQUES), setOf(ABS, LOWER_BACK))
                }
            }
            "high_cable_side_bend" -> {
                val eq = cableItems(95f, 210f, BodyAnchor.HAND_R)
                val q = stand(14f).copy(armR = LimbPose.hand(Vec3(6f, 44f, 16f), TargetSpace.CHEST, elbow = Vec3(0f, 0.6f, 1f)), armL = HAND_ON_HIP)
                val up = q.copy(sideBend = -8f, effort = 0.4f)
                val down = q.copy(sideBend = 24f, effort = 1f)
                spec(req, mapOf("up" to up, "down" to down), liftFirst("up", "down", quick), "down", front, eq, setOf(OBLIQUES), setOf(ABS))
            }
            "low_cable_side_bend" -> {
                val eq = cableItems(-95f, 28f, BodyAnchor.HAND_L)
                val q = stand(14f).copy(armL = LimbPose.armFk(flex = 2f, abd = 6f, bend = 4f, pronation = 90f), armR = HANDS_HEAD)
                val down = q.copy(sideBend = -16f, effort = 0.5f)
                val up = q.copy(sideBend = 20f, effort = 1f)
                spec(req, mapOf("down" to down, "up" to up), liftFirst("down", "up", quick), "up", front, eq, setOf(OBLIQUES), setOf(ABS))
            }
            "windmill" -> {
                val double = req.params.s("variant", "") == "windmill" && req.id.contains("double")
                val eq = arrayListOf(EquipmentItem("kb", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HAND_R), length = 1f))
                if (double) eq += handInHand("kb2", EquipmentKind.KETTLEBELL, BodyAnchor.HAND_L)
                val fr = LimbPose.foot(0f, 24f, -28f, knee = Vec3(1f, 0f, -0.45f))
                val fl = LimbPose.foot(0f, 24f, 38f, knee = Vec3(1f, 0f, 0.6f))
                fun overhead(q: Pose): Pose {
                    val sh = solve(q, eq).shoulders[0]
                    return q.copy(armR = LimbPose.hand(sh + Vec3(0.22f, 1f, 0.12f).normalized() * (Body.ARM_REACH - 0.4f), elbow = Vec3(0f, 0f, 1f)))
                }
                val y0 = hipHeightOver(0f, Body.ANKLE_HEIGHT, 24f, 0f, 5f)
                val top = overhead(Pose(pelvis = Vec3(0f, y0, 0f), lean = 1f, legR = fr, legL = fl, armL = LimbPose.armFk(flex = 4f, abd = 10f, bend = 6f), effort = 0.4f))
                val bottomProto = Pose(pelvis = Vec3(-9f, y0 - 9f, 8f), lean = 50f, sideBend = -38f, twist = -46f, neck = -10f, legR = fr, legL = fl, effort = 1f)
                val bsk = solve(bottomProto, eq)
                val bl = bsk.limb(Limb.LEG_L).end
                val shL = bsk.shoulders[1]
                val goal = Vec3(bl.x + 10f, if (double) 30f else 22f, bl.z)
                val hit = shL + (goal - shL).normalized() * minOf((goal - shL).length, Body.ARM_REACH - 1.5f)
                val reachL = LimbPose.hand(Vec3(hit.x, hit.y, -hit.z), elbow = Vec3(-1f, 0f, 0.4f))
                // Iterate the overhead hand once more after the left hand is placed (same trunk, so the shoulder doesn't move).
                val bottom = overhead(bottomProto.copy(armL = reachL))
                spec(req, mapOf("top" to top, "bottom" to bottom), lowerFirst("top", "bottom", tempo(req, Tempo(ecc = 2f, pause = 0.4f, con = 1.6f, hold = 0.5f))), "bottom",
                    Camera(yaw = 54f, pitch = 8f), eq, setOf(OBLIQUES, MuscleRegion.SIDE_DELTS), setOf(ABS, GLUTES, HAMSTRINGS))
            }
            "pallof", "pallof_rotation" -> {
                val kneeling = req.position == BodyPosition.HALF_KNEELING
                val base = if (kneeling) halfKneel().copy(lean = 2f) else stand(14f, bend = 8f)
                val h = if (kneeling) 95f else 125f
                val eq = if (req.implement == Implement.BAND) {
                    listOf(EquipmentItem("post", EquipmentKind.BAND, Mount.Fixed(Vec3(20f, h, 110f)), size = 1f, link = "grip"), handInHand("grip", EquipmentKind.MARKER, BodyAnchor.HANDS))
                } else {
                    cableItems(110f, h)
                }
                val inn = LimbPose.hand(Vec3(24f, 10f, 3.5f), TargetSpace.CHEST, elbow = Vec3(-0.3f, -1f, 0.8f))
                val out = LimbPose.hand(Vec3(50f, 12f, 3.5f), TargetSpace.CHEST, elbow = Vec3(-0.3f, -1f, 0.8f))
                val a = base.copy(armR = inn, armL = inn, effort = 0.5f)
                val b = base.copy(armR = out, armL = out, effort = 1f)
                if (v == "pallof") {
                    spec(req, mapOf("in" to a, "out" to b), liftFirst("in", "out", tempo(req, Tempo(ecc = 1f, pause = 0.3f, con = 1f, hold = 1f))), "out", Camera(yaw = 40f, pitch = 8f), eq,
                        setOf(OBLIQUES, ABS), setOf(FRONT_DELTS))
                } else {
                    val rot = b.copy(twist = 32f, effort = 1f)
                    spec(req, mapOf("in" to a, "out" to b, "rot" to rot),
                        listOf(Step("in", 0.3f), Step("out", 0.8f), Step("rot", 0.9f), Step("rot", 0.3f), Step("out", 0.9f), Step("in", 0.8f)), "rot",
                        Camera(yaw = 40f, pitch = 8f), eq, setOf(OBLIQUES, ABS), setOf(FRONT_DELTS))
                }
            }
            "chop_high_low", "chop_low_high", "chop_horizontal", "hk_chop", "hk_lift" -> {
                val kneeling = v.startsWith("hk")
                val high = v == "chop_high_low" || v == "hk_chop"
                val horizontal = v == "chop_horizontal"
                val base = if (kneeling) halfKneel() else stand(22f, bend = 6f)
                val pulley = when { horizontal -> 120f; high -> if (kneeling) 170f else 195f; else -> 25f }
                val eq = cableItems(110f, pulley)
                val startDir = when { horizontal -> Vec3(0.6f, -0.25f, 0.55f); high -> Vec3(0.35f, 0.75f, 0.42f); else -> Vec3(0.45f, -0.8f, 0.32f) }
                val endDir = when { horizontal -> Vec3(0.65f, -0.25f, -0.5f); high -> Vec3(0.5f, -0.8f, -0.32f); else -> Vec3(0.35f, 0.78f, -0.4f) }
                val sProto = base.copy(twist = -44f, lean = 2f, effort = 0.4f)
                val eProto = (if (kneeling) base else base.dip(if (high) 10f else 4f)).copy(twist = 44f, lean = if (high) 14f else 4f, effort = 1f)
                val start = sProto.hands(twoHands(reachPoint(sProto, eq, startDir, 50f)))
                val end = eProto.hands(twoHands(reachPoint(eProto, eq, endDir, 50f)))
                spec(req, mapOf("start" to start, "end" to end), liftFirst("start", "end", tempo(req, Tempo(ecc = 1.3f, pause = 0.25f, con = 0.9f, hold = 0.35f))), "end",
                    Camera(yaw = 48f, pitch = 8f), eq, setOf(OBLIQUES, ABS), setOf(FRONT_DELTS, LATS))
            }
            "landmine_rotation", "pirate_ships" -> {
                val landmine = v == "landmine_rotation"
                val eq = if (landmine) {
                    listOf(EquipmentItem("lm", EquipmentKind.LANDMINE, Mount.Fixed(Vec3(150f, 0f, 0f)), link = "end"), handInHand("end", EquipmentKind.MARKER, BodyAnchor.HANDS))
                } else {
                    listOf(handInHand("kb", EquipmentKind.KETTLEBELL, BodyAnchor.HANDS))
                }
                val base = stand(24f, bend = 8f)
                val c = base.copy(effort = 0.5f).let { it.hands(twoHands(reachPoint(it, eq, Vec3(0.8f, if (landmine) 0.35f else 0.1f, 0f), 50f), sep = 3f)) }
                val rp = base.copy(twist = -32f, lean = 6f, effort = 1f)
                val r = rp.hands(twoHands(reachPoint(rp, eq, Vec3(0.5f, -0.55f, 0.65f), 50f), sep = 3f))
                val l = r.mirrored()
                spec(req, mapOf("c" to c, "r" to r, "l" to l),
                    listOf(Step("c", 0.2f), Step("r", 0.9f), Step("r", 0.2f), Step("c", 0.8f), Step("l", 0.9f), Step("l", 0.2f), Step("c", 0.8f)), "r",
                    Camera(yaw = 40f, pitch = 8f), eq, setOf(OBLIQUES, ABS), setOf(FRONT_DELTS, MuscleRegion.SIDE_DELTS))
            }
            "rotational_throw" -> {
                val eq = listOf(handInHand("ball", EquipmentKind.MEDICINE_BALL, BodyAnchor.HANDS, size = 11f))
                val base = stand(22f, bend = 8f)
                val lp = base.dip(5f).copy(twist = -40f, lean = 6f, effort = 0.6f)
                val load = lp.hands(twoHands(reachPoint(lp, eq, Vec3(0.3f, -0.75f, 0.6f), 40f), sep = 7f))
                val tp = base.copy(twist = 38f, lean = 2f, effort = 1f)
                val throwPose = tp.hands(twoHands(reachPoint(tp, eq, Vec3(0.8f, -0.1f, -0.55f), 50f), sep = 7f))
                spec(req, mapOf("load" to load, "throw" to throwPose),
                    listOf(Step("load", 0.5f), Step("throw", 0.4f, Easing.OUT), Step("throw", 0.35f), Step("load", 1f)), "throw",
                    Camera(yaw = 48f, pitch = 8f), eq, setOf(OBLIQUES, ABS), setOf(FRONT_DELTS, GLUTES))
            }
            "sledgehammer" -> {
                val base = stand(20f, bend = 8f)
                val up = base.copy(lean = -4f, neck = -6f, effort = 0.5f)
                val upHands = reachPoint(up, emptyList(), Vec3(0.32f, 0.95f, 0.12f), 48f)
                val hit = base.dip(14f).copy(lean = 32f, neck = -16f, effort = 1f)
                val hitHands = reachPoint(hit, emptyList(), Vec3(0.6f, -0.75f, 0.05f), 50f)
                val upHead = upHands + Vec3(-0.6f, 0.45f, 0f).normalized() * 72f
                val hitHead = Vec3(hitHands.x + 60f, 9f, hitHands.z)
                val eq = listOf(
                    EquipmentItem("handle", EquipmentKind.ROPE, Mount.Anchored(BodyAnchor.HANDS), length = 2.6f, link = "head"),
                    EquipmentItem("head", EquipmentKind.MEDICINE_BALL, Mount.Keyed(hitHead), size = 7f),
                )
                val a = up.hands(twoHands(upHands, sep = 6f)).copy(equipment = mapOf("head" to upHead))
                val c = hit.hands(twoHands(hitHands, sep = 6f)).copy(equipment = mapOf("head" to hitHead))
                spec(req, mapOf("up" to a, "hit" to c), listOf(Step("up", 0.45f), Step("hit", 0.5f, Easing.IN), Step("hit", 0.3f), Step("up", 1.1f)), "hit",
                    Camera(yaw = 26f, pitch = 6f), eq, setOf(ABS, OBLIQUES, LATS), setOf(FRONT_DELTS, FOREARMS))
            }
            "around_world" -> {
                val eq = listOf(handInHand("kb", EquipmentKind.KETTLEBELL, BodyAnchor.HANDS))
                val base = stand(16f, bend = 6f).copy(effort = 0.8f)
                val py = base.pelvis.y
                fun at(x: Float, z: Float, twist: Float) = base.copy(twist = twist).hands(twoHands(Vec3(x, py + 2f, z), sep = 3f, elbow = Vec3(-0.4f, -1f, 0.6f)))
                val f = at(34f, 0f, 0f)
                val r = at(4f, 28f, -24f)
                val bk = at(-16f, 8f, -10f)
                val l = at(4f, -28f, 24f)
                spec(req, mapOf("f" to f, "r" to r, "b" to bk, "l" to l),
                    listOf(Step("r", 0.55f, Easing.LINEAR), Step("b", 0.55f, Easing.LINEAR), Step("l", 0.55f, Easing.LINEAR), Step("f", 0.55f, Easing.LINEAR)), "r",
                    Camera(yaw = 50f, pitch = 12f), eq, setOf(OBLIQUES, ABS), setOf(FOREARMS, FRONT_DELTS))
            }
            "figure8" -> {
                val eq = listOf(handInHand("kb", EquipmentKind.KETTLEBELL, BodyAnchor.HANDS))
                val base = stand(28f, bend = 10f, toe = 20f).dip(24f, -10f).copy(lean = 52f, neck = -22f, effort = 0.8f)
                fun at(x: Float, z: Float) = base.hands(twoHands(Vec3(x * 0.85f + 3f, 53f, z * 0.65f), sep = 3f, elbow = Vec3(-0.4f, -1f, 0.6f)))
                val keys = mapOf(
                    "c" to at(30f, 0f), "ro" to at(10f, 38f), "rb" to at(-8f, 20f), "m1" to at(6f, 0f),
                    "lo" to at(10f, -38f), "lb" to at(-8f, -20f), "m2" to at(14f, 0f),
                )
                spec(req, keys,
                    listOf(Step("ro", 0.4f, Easing.LINEAR), Step("rb", 0.4f, Easing.LINEAR), Step("m1", 0.4f, Easing.LINEAR), Step("lo", 0.45f, Easing.LINEAR),
                        Step("lb", 0.4f, Easing.LINEAR), Step("m2", 0.4f, Easing.LINEAR), Step("c", 0.35f, Easing.LINEAR)),
                    "ro", Camera(yaw = 40f, pitch = 14f), eq, setOf(OBLIQUES, ABS), setOf(GLUTES, HAMSTRINGS, FOREARMS))
            }
            else -> unsupported(req)
        }
    }

    // ------------------------------------------------------------------ carries (walking on the spot with the load)

    /**
     * Walk cycle on the spot (feet slide back under the body as on a treadmill): heel strike / mid
     * stance / toe off, alternating legs. [upper] fixes the trunk, arms and pelvis x; [center] is the
     * feet's path centre relative to world x; [swing] swings the arms against the legs.
     */
    private fun gait(
        req: PatternRequest, upper: Pose, center: Float, stride: Float, eq: List<EquipmentItem>, step: Float,
        primary: Set<MuscleRegion>, secondary: Set<MuscleRegion>, cam: Camera, backward: Boolean = false, swing: Float = 0f, z: Float = 11f, sink: Float = 0f,
        heelPitch: Float = -10f,
    ): MotionSpec {
        val px = upper.pelvis.x
        val bend = 12f
        val toeOff = 32f
        val yA = minOf(
            hipHeightOver(center + stride, ankleHeightAt(heelPitch.coerceAtLeast(0f)) + 1f, z, px, bend),
            hipHeightOver(center - stride, ankleHeightAt(toeOff), z, px, bend),
        ) - sink
        val yB = hipHeightOver(center, ankleHeightAt((heelPitch * 0.7f).coerceAtLeast(0f)), z, px, bend + 6f) - sink
        val heel = LimbPose.foot(center + stride, z, 6f, pitch = heelPitch, knee = Vec3(1f, 0f, 0.1f))
        val toe = LimbPose.foot(center - stride, z, 6f, pitch = toeOff, knee = Vec3(1f, 0f, 0.1f))
        val flat = LimbPose.foot(center, z, 6f, pitch = (heelPitch * 0.7f).coerceAtLeast(0f), knee = Vec3(1f, 0f, 0.1f))
        val lift = LimbPose(target = Vec3(center + 2f, 21f, z), pole = Vec3(1f, 0.2f, 0.1f), endPitch = 12f, endYaw = 6f)
        fun arm(flex: Float) = LimbPose.armFk(flex = flex, abd = 8f, bend = 18f + abs(flex) * 0.4f)
        val a = upper.copy(pelvis = Vec3(px, yA, 0f), legR = heel, legL = toe).let { if (swing > 0f) it.copy(armR = arm(-swing), armL = arm(swing)) else it }
        val b = upper.copy(pelvis = Vec3(px, yB, 0f), legR = flat, legL = lift, effort = upper.effort * 0.9f).let { if (swing > 0f) it.copy(armR = arm(0f), armL = arm(0f)) else it }
        val c = a.copy(legR = a.legL, legL = a.legR, armR = a.armL, armL = a.armR)
        val d = b.copy(legR = b.legL, legL = b.legR, armR = b.armL, armL = b.armR)
        val order = if (backward) listOf("a", "d", "c", "b") else listOf("a", "b", "c", "d")
        val seq = order.drop(1).map { Step(it, step, Easing.LINEAR) } + Step(order[0], step, Easing.LINEAR)
        return spec(req, mapOf("a" to a, "b" to b, "c" to c, "d" to d), seq, "a", cam, eq, primary, secondary)
    }

    private fun carry(req: PatternRequest, v: String): MotionSpec {
        val cam = Camera(yaw = 26f, pitch = 6f)
        val grip = setOf(FOREARMS, TRAPS, ABS, OBLIQUES)
        val hang = LimbPose.armFk(flex = 2f, abd = 9f, bend = 4f, pronation = 90f)
        val upright = Pose(pelvis = Vec3(0f, 90f, 0f), lean = 2f, neck = 0f, armR = hang, armL = hang, effort = 0.8f)
        val step = 0.34f
        fun walk(upper: Pose, eq: List<EquipmentItem>, primary: Set<MuscleRegion> = setOf(FOREARMS, TRAPS), secondary: Set<MuscleRegion> = setOf(ABS, OBLIQUES, GLUTES, QUADS)) =
            gait(req, upper, 0f, 26f, eq, step, primary, secondary, cam)
        val bell = if (req.implement == Implement.KETTLEBELL) EquipmentKind.KETTLEBELL else EquipmentKind.DUMBBELL
        return when (v) {
            "farmer" -> walk(upright, listOf(handInHand("r", bell, BodyAnchor.HAND_R), handInHand("l", bell, BodyAnchor.HAND_L)))
            "suitcase" -> walk(upright.copy(armL = LimbPose.armFk(flex = 2f, abd = 20f, bend = 10f), sideBend = -3f),
                listOf(handInHand("r", bell, BodyAnchor.HAND_R)), setOf(OBLIQUES, FOREARMS), setOf(ABS, TRAPS, GLUTES))
            "goblet_carry" -> walk(upright.copy(armR = chestHands(24f, 11f, 5f), armL = chestHands(24f, 11f, 5f), lean = -2f),
                listOf(handInHand("kb", EquipmentKind.KETTLEBELL, BodyAnchor.HANDS)), setOf(ABS, FRONT_DELTS), setOf(OBLIQUES, FOREARMS, QUADS))
            "rack_carry" -> {
                val rack = LimbPose.hand(Vec3(15f, 22f, 12f), TargetSpace.CHEST, elbow = Vec3(0f, -1f, 0.2f))
                walk(upright.copy(armR = rack, armL = rack, lean = -2f),
                    listOf(EquipmentItem("r", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HAND_R), length = 1f), EquipmentItem("l", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HAND_L), length = 1f)),
                    setOf(ABS, FRONT_DELTS), setOf(OBLIQUES, FOREARMS))
            }
            "overhead_carry" -> {
                val eq = listOf(EquipmentItem("kb", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HAND_R), length = 1f))
                val up = LimbPose.armFk(flex = 168f, abd = 12f, bend = 3f, pronation = 90f)
                walk(upright.copy(armR = up, armL = LimbPose.armFk(flex = 2f, abd = 22f, bend = 10f)), eq, setOf(FRONT_DELTS, MuscleRegion.SIDE_DELTS, ABS), setOf(OBLIQUES, TRAPS))
            }
            "trap_carry", "rickshaw" -> walk(upright, listOf(EquipmentItem("tb", EquipmentKind.TRAP_BAR, Mount.Anchored(BodyAnchor.HANDS))))
            "yoke" -> {
                val eq = listOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.UPPER_BACK)))
                val hands = LimbPose.hand(Vec3(0f, 0f, 42f), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-0.9f, -1f, 0.25f))
                walk(upright.copy(armR = hands, armL = hands, lean = 4f), eq, setOf(TRAPS, ABS, QUADS), setOf(GLUTES, LOWER_BACK, OBLIQUES))
            }
            "bear_hug" -> {
                val eq = listOf(EquipmentItem("bag", EquipmentKind.SANDBAG, Mount.Anchored(BodyAnchor.CHEST, Vec3(13f, -9f, 0f))))
                val hug = LimbPose.hand(Vec3(30f, 4f, 9f), TargetSpace.CHEST, elbow = Vec3(-0.2f, -1f, 1f))
                walk(upright.copy(armR = hug, armL = hug, lean = -5f), eq, setOf(ABS, MuscleRegion.BICEPS, LOWER_BACK), setOf(TRAPS, GLUTES, QUADS))
            }
            "sled_push", "prowler" -> {
                val lean = if (v == "prowler") 50f else 44f
                val proto = Pose(pelvis = Vec3(0f, 80f, 0f), lean = lean, neck = -24f, effort = 1f)
                val sh = midShoulder(solve(proto, emptyList()))
                val hx = sh.x + 46f
                val hy = sh.y - 18f
                val hands = LimbPose.hand(Vec3(hx, hy, 20f), elbow = Vec3(-1f, -0.6f, 0.4f))
                val eq = listOf(EquipmentItem("sled", EquipmentKind.SLED, Mount.Fixed(Vec3(hx + 33f, 0f, 0f)), size = hy + 4f))
                gait(req, proto.copy(armR = hands, armL = hands), -34f, if (v == "prowler") 34f else 28f, eq, if (v == "prowler") 0.24f else 0.36f,
                    setOf(QUADS, GLUTES), setOf(CALVESR, FRONT_DELTS, ABS), Camera(yaw = 22f, pitch = 6f), sink = 4f, heelPitch = if (v == "prowler") 40f else 28f)
            }
            "sled_harness" -> {
                val eq = listOf(
                    EquipmentItem("sled", EquipmentKind.SLED, Mount.Fixed(Vec3(-150f, 0f, 0f)), size = 60f),
                    EquipmentItem("rope", EquipmentKind.ROPE, Mount.Anchored(BodyAnchor.SEAT, Vec3(-6f, 10f, 0f)), size = 6f, link = "hitch"),
                    EquipmentItem("hitch", EquipmentKind.MARKER, Mount.Fixed(Vec3(-110f, 10f, 0f))),
                )
                gait(req, upright.copy(lean = 24f, neck = -12f, effort = 1f), -16f, 28f, eq, 0.34f, setOf(QUADS, GLUTES), setOf(CALVESR, HAMSTRINGS, ABS), cam, swing = 28f)
            }
            "sled_backward" -> {
                val proto = upright.copy(pelvis = Vec3(0f, 84f, 0f), lean = -10f, neck = 4f, effort = 1f)
                val hp = reachPoint(proto, emptyList(), Vec3(0.85f, -0.5f, 0f), 54f)
                val hands = LimbPose.hand(Vec3(hp.x, hp.y, 16f), elbow = Vec3(-0.6f, -1f, 0.5f))
                val eq = listOf(
                    EquipmentItem("sled", EquipmentKind.SLED, Mount.Fixed(Vec3(190f, 0f, 0f), yaw = 180f), size = 60f),
                    EquipmentItem("rope", EquipmentKind.ROPE, Mount.Anchored(BodyAnchor.HANDS), size = 4f, link = "hitch"),
                    EquipmentItem("hitch", EquipmentKind.MARKER, Mount.Fixed(Vec3(150f, 12f, 0f))),
                )
                gait(req, proto.copy(armR = hands, armL = hands), 6f, 24f, eq, 0.36f, setOf(QUADS), setOf(CALVESR, GLUTES, MuscleRegion.BICEPS), cam, backward = true, sink = 6f)
            }
            else -> unsupported(req)
        }
    }

    private val CALVESR = MuscleRegion.CALVES
}
