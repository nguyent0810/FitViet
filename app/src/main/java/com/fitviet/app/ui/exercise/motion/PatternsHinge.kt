package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.MuscleRegion.ABS
import com.fitviet.app.domain.MuscleRegion.ADDUCTORS
import com.fitviet.app.domain.MuscleRegion.CALVES
import com.fitviet.app.domain.MuscleRegion.FOREARMS
import com.fitviet.app.domain.MuscleRegion.FRONT_DELTS
import com.fitviet.app.domain.MuscleRegion.GLUTES
import com.fitviet.app.domain.MuscleRegion.HAMSTRINGS
import com.fitviet.app.domain.MuscleRegion.LATS
import com.fitviet.app.domain.MuscleRegion.LOWER_BACK
import com.fitviet.app.domain.MuscleRegion.OBLIQUES
import com.fitviet.app.domain.MuscleRegion.QUADS
import com.fitviet.app.domain.MuscleRegion.TRAPS
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Hip-hinge and leg-isolation patterns.
 *
 * Templates for: HINGE, LEG_ISOLATION. Each `build` turns a [PatternRequest] into a [MotionSpec]; `variantOf`
 * picks the template variant for a catalog row (keyword rules on its catalogKey / familyKey), used by
 * [MotionDerivation] when the row has no explicit spec. Shared geometry helpers: TemplateKit.kt.
 *
 * HINGE variants (standing unless noted): `deadlift`, `deficit`, `rack_pull`, `sumo`, `suitcase` (floor pulls
 * with any load: barbell, trap bar, dumbbells, kettlebell, axle); `rdl`, `rdl_deficit`, `stiff_leg`, `sl_rdl`,
 * `b_stance` (top-down hinges, also cable / band / smith / landmine); `good_morning`, `good_morning_pins`,
 * `good_morning_seated`; `swing`, `swing_american`, `swing_double`; `pull_through`; `sandbag_load`,
 * `sandbag_shoulder`, `atlas`, `tire_flip`, `devil_press`; supine `hip_thrust`, `bridge`, `bridge_feet_up`,
 * `bridge_ball`, `frog_pump`, `bridge_march`; prone `back_extension`, `back_extension_90`, `ball_extension`,
 * `superman`, `prone_extension`, `reverse_hyper`, `ghr`; seated `machine_back_extension`; kneeling
 * `kneeling_thrust`.
 *
 * LEG_ISOLATION variants: `leg_extension`, `seated_curl`, `lying_curl`, `standing_curl`, `supine_curl`, `nordic`,
 * `reverse_nordic`, `quad_kickback`, `machine_kickback`, `standing_kickback`, `fire_hydrant`, `clamshell`,
 * `side_abduction`, `side_adduction`, `seated_abduction`, `seated_adduction`, `standing_abduction`,
 * `standing_adduction`, `standing_flexion`, `lateral_walk`, `monster_walk`, `tibialis`.
 */
internal object HingePatterns {

    fun build(req: PatternRequest): MotionSpec {
        val v = req.variant
        return when (req.pattern) {
            MovementPattern.HINGE -> when (req.position ?: BodyPosition.STANDING) {
                BodyPosition.STANDING -> when (v ?: "deadlift") {
                    "deadlift", "deficit", "rack_pull", "sumo", "suitcase" -> floorPull(req, v ?: "deadlift")
                    "rdl", "rdl_deficit", "stiff_leg", "sl_rdl", "b_stance" -> rdl(req, v!!)
                    "good_morning", "good_morning_pins" -> goodMorning(req, v!!)
                    "swing", "swing_american", "swing_double" -> swing(req, v!!)
                    "pull_through" -> pullThrough(req)
                    "sandbag_load", "sandbag_shoulder" -> sandbag(req, v!!)
                    "devil_press" -> devilPress(req)
                    else -> unsupported(req)
                }
                BodyPosition.BENT_OVER -> when (v) {
                    "atlas" -> atlas(req)
                    "tire_flip" -> tireFlip(req)
                    "good_morning_pins" -> goodMorning(req, v)
                    else -> unsupported(req)
                }
                BodyPosition.SUPINE -> when (v ?: "hip_thrust") {
                    "hip_thrust", "bridge", "bridge_feet_up", "bridge_ball", "frog_pump", "bridge_march" -> bridge(req, v ?: "hip_thrust")
                    else -> unsupported(req)
                }
                BodyPosition.PRONE -> when (v) {
                    "back_extension", "back_extension_90" -> backExtension(req, v)
                    "ball_extension" -> ballExtension(req)
                    "superman", "prone_extension" -> superman(req, v)
                    "reverse_hyper" -> reverseHyper(req)
                    "ghr" -> gluteHamRaise(req)
                    else -> unsupported(req)
                }
                BodyPosition.SEATED -> when (v) {
                    "machine_back_extension" -> machineBackExtension(req)
                    "good_morning_seated" -> goodMorning(req, v)
                    else -> unsupported(req)
                }
                BodyPosition.KNEELING -> if (v == "kneeling_thrust") kneelingThrust(req) else unsupported(req)
                else -> unsupported(req)
            }
            MovementPattern.LEG_ISOLATION -> when (v) {
                "leg_extension" -> legExtension(req)
                "seated_curl" -> seatedCurl(req)
                "lying_curl" -> lyingCurl(req)
                "standing_curl" -> standingCurl(req)
                "supine_curl" -> supineCurl(req)
                "nordic", "reverse_nordic" -> nordic(req, v == "reverse_nordic")
                "quad_kickback", "fire_hydrant" -> quadrupedLeg(req, v)
                "machine_kickback" -> machineKickback(req)
                "standing_kickback", "standing_abduction", "standing_adduction", "standing_flexion" -> standingLeg(req, v)
                "clamshell", "side_abduction", "side_adduction" -> sideLying(req, v)
                "seated_abduction", "seated_adduction" -> seatedAbduction(req, v == "seated_adduction")
                "lateral_walk", "monster_walk" -> bandWalk(req, v == "monster_walk")
                "tibialis" -> tibialis(req)
                else -> unsupported(req)
            }
            else -> unsupported(req)
        }
    }

    fun variantOf(row: MotionRow): String? = when (row.pattern) {
        "HINGE" -> hingeVariant(row.key, row.position) ?: row.familyKey?.let { hingeVariant(it, row.position) }
        "LEG_ISOLATION" -> legVariant(row.key, row.position) ?: row.familyKey?.let { legVariant(it, row.position) }
        else -> null
    }

    private fun hingeVariant(k: String, position: String): String? = when (position) {
        "SUPINE" -> when {
            "feet-elevated" in k -> "bridge_feet_up"
            "physioball" in k || "stability-ball" in k -> "bridge_ball"
            "frog" in k -> "frog_pump"
            "marching" in k -> "bridge_march"
            "hip-thrust" in k -> "hip_thrust"
            "bridge" in k || "pelvic-tilt" in k -> "bridge"
            else -> null
        }
        "PRONE" -> when {
            "reverse-hyper" in k -> "reverse_hyper"
            "glute-ham" in k -> "ghr"
            "superman" in k -> "superman"
            "prone-back-extension" in k -> "prone_extension"
            "stability-ball" in k -> "ball_extension"
            "90-degree" in k -> "back_extension_90"
            "back-extension" in k || "hyperextension" in k -> "back_extension"
            else -> null
        }
        "SEATED" -> when {
            "good-morning" in k -> "good_morning_seated"
            "back-extension" in k -> "machine_back_extension"
            else -> null
        }
        "KNEELING" -> if ("kneeling-squat" in k) "kneeling_thrust" else null
        "BENT_OVER" -> when {
            "atlas" in k -> "atlas"
            "tire-flip" in k -> "tire_flip"
            "good-morning" in k -> "good_morning_pins"
            else -> null
        }
        else -> when {
            "swing" in k -> when {
                "american" in k -> "swing_american"
                "double" in k -> "swing_double"
                else -> "swing"
            }
            "pull-through" in k -> "pull_through"
            "good-morning" in k -> if ("off-pins" in k) "good_morning_pins" else "good_morning"
            "b-stance" in k -> "b_stance"
            "single-leg" in k -> "sl_rdl"
            "deficit-romanian" in k -> "rdl_deficit"
            "romanian" in k -> "rdl"
            "stiff-leg" in k -> "stiff_leg"
            "rack-pull" in k -> "rack_pull"
            "sumo" in k -> "sumo"
            "suitcase" in k -> "suitcase"
            "deficit-deadlift" in k -> "deficit"
            "deadlift" in k -> "deadlift"
            "devil-press" in k -> "devil_press"
            "sandbag-load" in k -> "sandbag_load"
            "sandbag-to-shoulder" in k -> "sandbag_shoulder"
            else -> null
        }
    }

    private fun legVariant(k: String, position: String): String? = when {
        "leg-extension" in k -> "leg_extension"
        "reverse-nordic" in k -> "reverse_nordic"
        "nordic" in k -> "nordic"
        "leg-curl" in k || "hamstring-curl" in k -> when (position) {
            "SEATED" -> "seated_curl"
            "PRONE" -> "lying_curl"
            "STANDING" -> "standing_curl"
            "SUPINE" -> "supine_curl"
            else -> null
        }
        "fire-hydrant" in k -> "fire_hydrant"
        "clamshell" in k -> "clamshell"
        "kickback" in k || "hip-extension" in k -> when (position) {
            "QUADRUPED" -> "quad_kickback"
            "BENT_OVER" -> "machine_kickback"
            "STANDING" -> "standing_kickback"
            else -> null
        }
        position == "SIDE_LYING" && "abduction" in k -> "side_abduction"
        position == "SIDE_LYING" && "adduction" in k -> "side_adduction"
        position == "SEATED" && "abduct" in k -> "seated_abduction"
        position == "SEATED" && "adduct" in k -> "seated_adduction"
        position == "STANDING" && "abduction" in k -> "standing_abduction"
        position == "STANDING" && "adduction" in k -> "standing_adduction"
        position == "STANDING" && "hip-flexion" in k -> "standing_flexion"
        "lateral-walk" in k -> "lateral_walk"
        "monster-walk" in k -> "monster_walk"
        "tibialis" in k -> "tibialis"
        else -> null
    }

    // ------------------------------------------------------------------ shared bits

    private const val LOAD = "load"
    private val HINGE_PRIMARY = setOf(GLUTES, HAMSTRINGS, LOWER_BACK)
    private val HINGE_SECONDARY = setOf(QUADS, TRAPS, FOREARMS, LATS)

    private fun spec(
        req: PatternRequest, keys: Map<String, Pose>, seq: List<Step>, static: String, cam: Camera,
        eq: List<EquipmentItem>, primary: Set<MuscleRegion>, secondary: Set<MuscleRegion>,
    ) = MotionSpec(req.id, keys, seq, static, cam, eq, primary, secondary)

    private fun tempo(p: MotionParams, d: Tempo) = Tempo.from(p, d)

    /** Standing hip height over flat feet at lateral [stance], pelvis at [x], knees bent [bend]. */
    private fun standY(stance: Float, x: Float, bend: Float) = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, x, bend)

    private fun kneePole(toeOut: Float) = Vec3(1f, 0f, tan(toeOut.toRad()) + 0.05f)

    private fun marker(id: String, mount: Mount) = EquipmentItem(id, EquipmentKind.MARKER, mount)

    /** FK leg kneeling: thigh at world angle [phi] (0 = vertical, + forward) for a pelvis at [lean]; shank on the floor. */
    private fun kneelLeg(lean: Float, phi: Float, bend: Float = 100f) = LimbPose(ik = false, flex = lean - phi, bend = bend, endPitch = 145f)

    /** FK leg with foot square to the shank: thigh world angle [phi] from straight down (+ forward), knee bend [bend]. */
    private fun fkLeg(lean: Float, phi: Float, bend: Float, abd: Float = 0f, rot: Float = 0f, plantar: Float = 8f) =
        LimbPose(ik = false, flex = phi + lean, abd = abd, rot = rot, bend = bend, endPitch = bend - phi + plantar)

    private fun hang(lean: Float, abd: Float = 8f, bend: Float = 8f) = LimbPose.armFk(flex = lean, abd = abd, bend = bend)

    // ------------------------------------------------------------------ loads for standing hinges

    /** What is lifted and how the hands hold it. The load point is a keyed equipment id ([LOAD] or [BAR]). */
    private class Load(
        val eq: List<EquipmentItem>,
        val armR: LimbPose,
        val armL: LimbPose,
        val key: String,
        val x: Float,
        val dz: Float,
        /** Height of the grip when the load rests on the floor. */
        val floorY: Float,
        /** Lateral offset of the load point (single-hand loads). */
        val z: Float = 0f,
        val oneHanded: Boolean = false,
    )

    /**
     * Load for a standing hinge. [front]: the load hangs in front of the shins (barbell, single bell); side loads
     * (trap bar, dumbbells at the sides) sit beside the feet. [hand]: null = both hands, else the one hand holding it.
     */
    private fun loadFor(req: PatternRequest, grip: Float, sideDb: Boolean, toeOut: Float, hand: Side?, plateR: Float = 22.5f): Load {
        val impl = req.implement ?: Implement.BARBELL
        val elbow = Vec3(-1f, 0f, 0.3f)
        val frontX = MIDFOOT * cos(toeOut.toRad())
        fun handsOn(id: String, g: Float): Pair<LimbPose, LimbPose> {
            val h = LimbPose.hand(Vec3(0f, 0f, g), TargetSpace.EQUIPMENT, id, elbow = elbow)
            return when (hand) {
                null -> h to h
                Side.RIGHT -> h to LimbPose.armFk(flex = 0f, abd = 12f, bend = 10f)
                Side.LEFT -> LimbPose.armFk(flex = 0f, abd = 12f, bend = 10f) to h
            }
        }
        val sh = Body.SHOULDER_IN_CHEST.z
        return when (impl) {
            Implement.TRAP_BAR -> {
                val (r, l) = handsOn(LOAD, 27f)
                Load(listOf(EquipmentItem(LOAD, EquipmentKind.TRAP_BAR, Mount.Keyed(Vec3(1f, plateR, 0f)), size = plateR)), r, l, LOAD, 1f, 27f - sh, plateR)
            }
            Implement.DUMBBELL -> {
                val g = if (sideDb) maxOf(grip, 20f) else 13f
                val (r, l) = handsOn(LOAD, g)
                val eq = ArrayList<EquipmentItem>()
                eq += marker(LOAD, Mount.Keyed(Vec3(0f, 40f, 0f)))
                if (hand != Side.LEFT) eq += EquipmentItem("db_r", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_R))
                if (hand != Side.RIGHT) eq += EquipmentItem("db_l", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_L))
                Load(eq, r, l, LOAD, if (sideDb) 1f else frontX, g - sh, 22f, oneHanded = hand != null)
            }
            Implement.KETTLEBELL -> if (hand != null) {
                val (r, l) = handsOn(LOAD, 12f)
                val eq = listOf(
                    marker(LOAD, Mount.Keyed(Vec3(0f, 40f, 0f))),
                    EquipmentItem("kb", EquipmentKind.KETTLEBELL, Mount.Anchored(if (hand == Side.RIGHT) BodyAnchor.HAND_R else BodyAnchor.HAND_L)),
                )
                Load(eq, r, l, LOAD, frontX, 12f - sh, EquipmentDims.KB_DROP + EquipmentDims.KB_R, oneHanded = true)
            } else {
                val (r, l) = handsOn(LOAD, 4.5f)
                Load(listOf(EquipmentItem(LOAD, EquipmentKind.KETTLEBELL, Mount.Keyed(Vec3(frontX, 40f, 0f)))), r, l, LOAD, frontX, 4.5f - sh, EquipmentDims.KB_DROP + EquipmentDims.KB_R + 1.5f)
            }
            Implement.CABLE -> {
                val (r, l) = handsOn(LOAD, 12f)
                val eq = listOf(
                    marker(LOAD, Mount.Keyed(Vec3(frontX, 40f, 0f))),
                    EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(105f, 0f, 0f)), size = 14f),
                    EquipmentItem("h", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HANDS), link = "stack"),
                )
                Load(eq, r, l, LOAD, frontX, 12f - sh, 20f)
            }
            Implement.BAND -> {
                val (r, l) = handsOn(LOAD, 14f)
                val eq = listOf(
                    marker(LOAD, Mount.Keyed(Vec3(frontX, 40f, 0f))),
                    EquipmentItem("band", EquipmentKind.BAND, Mount.Anchored(BodyAnchor.FEET, Vec3(2f, -6.5f, 0f)), link = LOAD),
                )
                Load(eq, r, l, LOAD, frontX, 14f - sh, 20f)
            }
            Implement.LANDMINE -> {
                val (r, l) = handsOn(LOAD, 4f)
                val eq = listOf(
                    marker(LOAD, Mount.Keyed(Vec3(frontX, 40f, 0f))),
                    EquipmentItem("lm", EquipmentKind.LANDMINE, Mount.Fixed(Vec3(-125f, 0f, if (hand == Side.LEFT) -14f else 0f)), link = LOAD),
                )
                Load(eq, r, l, LOAD, frontX, 4f - sh, 30f, oneHanded = hand != null)
            }
            Implement.BODYWEIGHT -> {
                val (r, l) = handsOn(LOAD, 12f)
                Load(listOf(marker(LOAD, Mount.Keyed(Vec3(frontX, 40f, 0f)))), r, l, LOAD, frontX, 12f - sh, 30f)
            }
            Implement.BARBELL, Implement.SMITH_MACHINE, Implement.STRONGMAN_IMPLEMENT, Implement.EZ_BAR -> {
                val (r, l) = handsOn(BAR, grip)
                val eq = ArrayList<EquipmentItem>()
                eq += EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Keyed(Vec3(frontX, plateR, 0f)), size = plateR)
                if (impl == Implement.SMITH_MACHINE) eq += EquipmentItem("smith", EquipmentKind.SMITH_RACK, Mount.Fixed(Vec3(frontX, 0f, 0f)))
                Load(eq, r, l, BAR, frontX, grip - sh, plateR)
            }
            else -> throw IllegalArgumentException("${req.id}: no load for ${impl.key}")
        }
    }

    // ------------------------------------------------------------------ floor pulls (deadlift family)

    private fun floorPull(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val impl = req.implement ?: Implement.BARBELL
        if (impl !in setOf(Implement.BARBELL, Implement.STRONGMAN_IMPLEMENT, Implement.TRAP_BAR, Implement.DUMBBELL, Implement.KETTLEBELL)) unsupported(req)
        val sumo = v == "sumo"
        val suitcase = v == "suitcase"
        val stance = stanceZ(p, if (sumo) 26f else 13f)
        val toeOut = p.f("toeOut", if (sumo || stance > 20f) 32f else 8f)
        val plateR = p.f("plateRadius", if (v == "deficit") 21f else if (impl == Implement.STRONGMAN_IMPLEMENT) 24f else 22.5f)
        val feet = LimbPose.foot(0f, stance, toeOut, knee = kneePole(toeOut))
        val side = impl == Implement.TRAP_BAR || (impl == Implement.DUMBBELL && !sumo)
        val load: Load
        val eq: List<EquipmentItem>
        if (suitcase) {
            // One barbell held in the right hand at the side, its axis along the feet.
            val h = LimbPose.hand(Vec3(0f, 0f, 22f), TargetSpace.EQUIPMENT, LOAD, elbow = Vec3(-1f, 0f, 0.3f))
            eq = listOf(
                marker(LOAD, Mount.Keyed(Vec3(1f, plateR, 0f))),
                EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.HAND_R), size = plateR),
            )
            load = Load(eq, h.copy(endYaw = 90f), LimbPose.armFk(flex = 0f, abd = 14f, bend = 10f), LOAD, 1f, 22f - Body.SHOULDER_IN_CHEST.z, plateR, oneHanded = true)
        } else {
            val grip = gripZ(p, if (sumo) 17f else if (impl == Implement.DUMBBELL) 21f else 27f)
            load = loadFor(req, grip, side, toeOut, null, plateR)
            eq = load.eq
        }
        val x = load.x
        val floorY = if (impl == Implement.BARBELL || impl == Implement.STRONGMAN_IMPLEMENT) plateR else load.floorY
        val kneeAheadFloor = p.f("kneeAhead", if (side || suitcase) 6f else if (sumo || impl == Implement.KETTLEBELL) 1f else 3f)

        fun hingeAt(y: Float, ahead: Float, lean: Float, effort: Float, neck: Float): Pose {
            val proto = Pose(pelvis = Vec3.ZERO, lean = lean, neck = neck, legR = feet, legL = feet, armR = load.armR, armL = load.armL,
                equipment = mapOf(load.key to Vec3(x, y, 0f)), effort = effort, reachAssist = true)
            val s = if (load.oneHanded) solve(proto.copy(reachAssist = false), eq).shoulders[0] else midShoulder(solve(proto.copy(reachAssist = false), eq))
            val target = Vec3(x + ahead, y + straightArmDrop(ahead, load.dz, slack = 0.3f), s.z)
            return proto.shift(target - s)
        }

        fun hinge(y: Float, ahead: Float, kneeAhead: Float, effort: Float, neck: Float): Pose {
            var lo = 15f; var hi = 85f
            repeat(22) {
                val mid = (lo + hi) / 2f
                val knee = solve(hingeAt(y, ahead, mid, effort, neck).copy(reachAssist = false), eq).limb(Limb.LEG_R).mid.x
                if (knee - x > kneeAhead) lo = mid else hi = mid
            }
            return hingeAt(y, ahead, (lo + hi) / 2f, effort, neck)
        }
        val kneeH = 50f
        val shinY = lerp(floorY, kneeH, 0.5f)
        var lock = Pose(pelvis = Vec3(x - if (side || suitcase) 3f else 10.5f, 0f, 0f), lean = -2f, legR = feet, legL = feet, armR = load.armR, armL = load.armL, effort = 0.5f)
        lock = lock.copy(pelvis = Vec3(lock.pelvis.x, standY(stance, lock.pelvis.x, 3f), 0f))
        val ls = if (load.oneHanded) solve(lock, eq).shoulders[0] else midShoulder(solve(lock, eq))
        lock = lock.copy(equipment = mapOf(load.key to Vec3(x, ls.y - straightArmDrop(x - ls.x, load.dz), 0f)), reachAssist = true)
        val tilt = if (side || suitcase) 4f else 0f
        val knee = hinge(kneeH, 2f, -6f + tilt, 1f, -18f)
        val thigh = hinge(lerp(kneeH, 78f, 0.45f), -1.5f, -8f + tilt, 0.9f, -10f)
        val keys = LinkedHashMap<String, Pose>()
        val t = tempo(p, Tempo(ecc = 1.6f, pause = 0.6f, con = 1.4f, hold = 0.5f))
        val seq: List<Step>
        if (v == "rack_pull") {
            val pins = knee.equipment.getValue(load.key).y
            keys["knee"] = knee; keys["thigh"] = thigh; keys["lockout"] = lock
            seq = liftFirst("knee", "lockout", t, viaUp = listOf("thigh"))
            val withRack = eq + EquipmentItem("rack", EquipmentKind.RACK, Mount.Fixed(Vec3(x, 0f, 0f)), size = pins - 1.5f)
            return spec(req, keys, seq, "knee", Camera(yaw = 30f, pitch = 8f), withRack, HINGE_PRIMARY, HINGE_SECONDARY)
        }
        keys["floor"] = hinge(floorY, p.f("shoulderAhead", if (sumo) 2f else 4f), kneeAheadFloor, 0.6f, -24f)
        keys["shin"] = hinge(shinY, 3f, (if (sumo) 0f else -2f) + tilt, 0.9f, -21f)
        keys["knee"] = knee; keys["thigh"] = thigh; keys["lockout"] = lock
        seq = liftFirst("floor", "lockout", t, viaUp = listOf("shin", "knee", "thigh"))
        val cam = if (sumo) Camera(yaw = 40f, pitch = 8f) else Camera(yaw = 30f, pitch = 8f)
        val primary = if (sumo) setOf(GLUTES, HAMSTRINGS, ADDUCTORS, QUADS) else if (suitcase) setOf(GLUTES, OBLIQUES, QUADS) else HINGE_PRIMARY
        return spec(req, keys, seq, "knee", cam, eq, primary, HINGE_SECONDARY)
    }

    // ------------------------------------------------------------------ top-down hinges (RDL family)

    private fun rdl(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val impl = req.implement ?: Implement.BARBELL
        val single = v == "sl_rdl"
        val bStance = v == "b_stance"
        val stiff = v == "stiff_leg"
        val deficit = v == "rdl_deficit"
        val oneSide = single || bStance
        val stance = if (oneSide) 10f else stanceZ(p, if (stiff) 13f else 12f)
        val toeOut = if (stance > 20f) 25f else 8f
        val kneeBend = if (stiff) 6f else if (oneSide) 16f else 20f
        val grip = gripZ(p, 26f)
        // Single-leg: weight in the hand opposite the standing leg (the right leg works), unless it is a two-hand bar.
        val hand = if (oneSide && impl != Implement.BARBELL && impl != Implement.TRAP_BAR && impl != Implement.BODYWEIGHT) Side.LEFT else null
        val load = loadFor(req, grip, impl == Implement.TRAP_BAR, toeOut, hand)
        val eq = ArrayList(load.eq)
        if (deficit) eq += EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(0f, -16f, 0f)), size = 16f, length = 60f)
        val standFoot = LimbPose.foot(0f, stance, toeOut, knee = kneePole(toeOut))
        val legL = when {
            single -> null
            bStance -> LimbPose.foot(-24f, 13f, 10f, pitch = 55f, knee = Vec3(1f, -0.3f, 0.1f))
            else -> standFoot
        }
        val x = load.x
        val bottomLean = when {
            deficit -> 84f
            stiff -> 80f
            single -> 82f
            else -> 70f
        }

        fun freeLeg(lean: Float): LimbPose = if (lean < 10f) {
            LimbPose(ik = false, flex = -12f, abd = 2f, bend = 40f, endPitch = 40f)
        } else {
            LimbPose(ik = false, flex = 0f, abd = 2f, bend = 6f, endPitch = lean * 0.9f + 5f)
        }

        fun shoulderOf(sk: Skeleton) = when (hand) {
            Side.LEFT -> sk.shoulders[1]
            Side.RIGHT -> sk.shoulders[0]
            null -> midShoulder(sk)
        }

        fun at(lean: Float, effort: Float, top: Boolean): Pose {
            var px = if (top) x - (if (impl == Implement.TRAP_BAR) 3f else 10.5f) else x - 25f
            var q = Pose(pelvis = Vec3(px, 90f, 0f), lean = lean, neck = if (top) 0f else -lean * 0.3f, legR = standFoot, legL = legL ?: freeLeg(lean),
                armR = load.armR, armL = load.armL, effort = effort)
            val bend = if (top) 4f else kneeBend
            repeat(if (top) 1 else 5) { iter ->
                q = q.copy(pelvis = Vec3(px, standY(stance, px, bend), 0f))
                if (!top) {
                    val s = shoulderOf(solve(q, eq))
                    px += (x + 2.5f) - s.x
                }
            }
            q = q.copy(pelvis = Vec3(px, standY(stance, px, bend), 0f))
            val s = shoulderOf(solve(q, eq))
            val y = s.y - straightArmDrop(x - s.x, load.dz, slack = 0.4f)
            return q.copy(equipment = mapOf(load.key to Vec3(x, y, 0f)), reachAssist = true)
        }
        val top = at(-2f, 0.3f, true)
        val mid = at(bottomLean * 0.55f, 0.8f, false)
        val bottom = at(bottomLean, 1f, false)
        val keys = mapOf("top" to top, "mid" to mid, "bottom" to bottom)
        val seq = lowerFirst("top", "bottom", tempo(p, Tempo(ecc = 2f, pause = 0.35f, con = 1.2f, hold = 0.5f)), viaDown = listOf("mid"))
        val primary = if (stiff || single) setOf(HAMSTRINGS, GLUTES) else setOf(HAMSTRINGS, GLUTES, LOWER_BACK)
        return spec(req, keys, seq, "bottom", Camera(yaw = 30f, pitch = 8f), eq, primary, setOf(LOWER_BACK, FOREARMS, TRAPS))
    }

    // ------------------------------------------------------------------ good morning

    private fun goodMorning(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val impl = req.implement ?: Implement.BARBELL
        val seated = v == "good_morning_seated"
        val pins = v == "good_morning_pins"
        val stance = stanceZ(p, if (seated) 26f else 13f)
        val toeOut = if (stance > 20f) 28f else 8f
        val eq = ArrayList<EquipmentItem>()
        val hands: LimbPose
        when (impl) {
            Implement.BAND -> {
                eq += marker("neck", Mount.Anchored(BodyAnchor.UPPER_BACK))
                eq += EquipmentItem("band_r", EquipmentKind.BAND, Mount.Anchored(BodyAnchor.FOOT_R, Vec3(2f, -6.5f, 0f)), link = "neck")
                eq += EquipmentItem("band_l", EquipmentKind.BAND, Mount.Anchored(BodyAnchor.FOOT_L, Vec3(2f, -6.5f, 0f)), link = "neck")
                hands = LimbPose.hand(Vec3(0f, 0f, 36f), TargetSpace.EQUIPMENT, "neck", elbow = Vec3(-0.9f, -1f, 0.25f))
            }
            Implement.BARBELL, Implement.SMITH_MACHINE -> {
                eq += EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.UPPER_BACK))
                hands = LimbPose.hand(Vec3(0f, 0f, gripZ(p, 34f)), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-0.9f, -1f, 0.25f))
            }
            else -> unsupported(req)
        }
        val bottomLean = if (seated) 58f else 72f
        val kb = if (seated) 0f else 16f
        val keys: Map<String, Pose>
        if (seated) {
            eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-4f, 0f, 0f), yaw = 90f), size = 44f, length = 110f)
            val feet = LimbPose.foot(42f, stance, toeOut, knee = kneePole(toeOut))
            fun sit(lean: Float, effort: Float) = Pose(pelvis = Vec3(0f, 44f + 11.5f, 0f), lean = lean, neck = -lean * 0.3f, legR = feet, legL = feet, armR = hands, armL = hands, effort = effort)
            keys = mapOf("top" to sit(0f, 0.3f), "mid" to sit(bottomLean * 0.5f, 0.8f), "bottom" to sit(bottomLean, 1f))
        } else {
            val feet = LimbPose.foot(0f, stance, toeOut, knee = kneePole(toeOut))
            fun at(lean: Float, effort: Float, bend: Float): Pose {
                var px = -2f
                var q = Pose(pelvis = Vec3(px, 90f, 0f), lean = lean, neck = -lean * 0.3f, legR = feet, legL = feet, armR = hands, armL = hands, effort = effort)
                repeat(5) {
                    q = q.copy(pelvis = Vec3(px, standY(stance, px, bend), 0f))
                    val sk = solve(q, eq)
                    val back = sk.waist + sk.chestFrame * Body.ANCHOR_UPPER_BACK
                    // Balance: hips and the loaded upper back average over the midfoot.
                    px += 3f - (0.55f * sk.pelvis.x + 0.45f * back.x)
                }
                return q.copy(pelvis = Vec3(px, standY(stance, px, bend), 0f))
            }
            keys = mapOf("top" to at(0f, 0.3f, 4f), "mid" to at(bottomLean * 0.5f, 0.8f, kb), "bottom" to at(bottomLean, 1f, kb))
        }
        val t = tempo(p, Tempo(ecc = 2f, pause = 0.35f, con = 1.2f, hold = 0.5f))
        val seq = if (pins) liftFirst("bottom", "top", t, viaUp = listOf("mid")) else lowerFirst("top", "bottom", t, viaDown = listOf("mid"))
        if (impl == Implement.SMITH_MACHINE || pins) {
            val bot = solve(keys.getValue("bottom"), eq)
            val bar = bot.equipment(BAR)?.position
            if (bar != null) {
                if (impl == Implement.SMITH_MACHINE) eq += EquipmentItem("smith", EquipmentKind.SMITH_RACK, Mount.Fixed(Vec3(bar.x, 0f, 0f)))
                if (pins) eq += EquipmentItem("rack", EquipmentKind.RACK, Mount.Fixed(Vec3(bar.x + 4f, 0f, 0f)), size = bar.y - 2f)
            }
        }
        return spec(req, keys, seq, "bottom", Camera(yaw = 28f, pitch = 8f), eq, setOf(HAMSTRINGS, LOWER_BACK, GLUTES), setOf(TRAPS))
    }

    // ------------------------------------------------------------------ swings

    private fun swing(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val impl = req.implement ?: Implement.KETTLEBELL
        val american = v == "swing_american"
        val double = v == "swing_double"
        val oneArm = sideOf(p) == SideMode.ONE
        val stance = 19f
        val toeOut = 18f
        val feet = LimbPose.foot(0f, stance, toeOut, knee = kneePole(toeOut))
        val eq = ArrayList<EquipmentItem>()
        val handAbd = if (double) 2f else -12f
        when {
            double -> {
                eq += EquipmentItem("kb_r", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HAND_R))
                eq += EquipmentItem("kb_l", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HAND_L))
            }
            impl == Implement.DUMBBELL -> eq += EquipmentItem("db", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HANDS), size = 6f)
            impl == Implement.KETTLEBELL -> eq += EquipmentItem("kb", EquipmentKind.KETTLEBELL, Mount.Anchored(if (oneArm) BodyAnchor.HAND_R else BodyAnchor.HANDS))
            else -> unsupported(req)
        }
        fun arms(flex: Float, bend: Float): Pair<LimbPose, LimbPose> {
            val a = LimbPose.armFk(flex = flex, abd = handAbd, bend = bend, pronation = 90f)
            return if (oneArm) a.copy(abd = -6f) to LimbPose.armFk(flex = flex * 0.5f, abd = 14f, bend = 25f) else a to a
        }
        fun pose(px: Float, bend: Float, lean: Float, armFlex: Float, effort: Float, armBend: Float = 4f): Pose {
            val (r, l) = arms(armFlex, armBend)
            return Pose(pelvis = Vec3(px, standY(stance, px, bend), 0f), lean = lean, neck = -lean * 0.35f, legR = feet, legL = feet, armR = r, armL = l, effort = effort)
        }
        // Hike: hips back, bell behind the knees; float: standing tall, bell at chest height (or overhead).
        val hike = pose(-16f, 30f, 62f, 22f, 0.7f)
        val drive = pose(-6f, 16f, 22f, 30f, 1f)
        val top = pose(1f, 3f, -4f, if (american) 172f else 88f, 0.6f)
        val keys = mapOf("hike" to hike, "drive" to drive, "top" to top)
        val seq = listOf(
            Step("hike", 0.15f),
            Step("top", 0.75f, Easing.IN_OUT, listOf("drive")),
            Step("top", 0.12f),
            Step("hike", 0.7f, Easing.IN_OUT, listOf("drive")),
        )
        val sec = if (american) setOf(FRONT_DELTS, LOWER_BACK, QUADS) else setOf(LOWER_BACK, QUADS, FOREARMS)
        return spec(req, keys, seq, "top", Camera(yaw = 26f, pitch = 8f), eq, setOf(GLUTES, HAMSTRINGS), sec)
    }

    // ------------------------------------------------------------------ pull-through

    private fun pullThrough(req: PatternRequest): MotionSpec {
        val p = req.params
        val impl = req.implement ?: Implement.CABLE
        val stance = stanceZ(p, 22f)
        val toeOut = 20f
        val feet = LimbPose.foot(0f, stance, toeOut, knee = kneePole(toeOut))
        val eq = ArrayList<EquipmentItem>()
        eq += marker("hands", Mount.Anchored(BodyAnchor.HANDS))
        when (impl) {
            Implement.CABLE -> {
                eq += EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(-110f, 0f, 0f), yaw = 180f), size = 14f)
                eq += EquipmentItem("h", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HANDS), link = "stack")
            }
            Implement.BAND -> eq += EquipmentItem("band", EquipmentKind.BAND, Mount.Fixed(Vec3(-110f, 12f, 0f)), size = 1f, link = "hands")
            else -> unsupported(req)
        }
        fun pose(px: Float, bend: Float, lean: Float, effort: Float): Pose {
            val a = LimbPose.armFk(flex = lean - 18f, abd = -14f, bend = 6f, pronation = 90f)
            return Pose(pelvis = Vec3(px, standY(stance, px, bend), 0f), lean = lean, neck = -lean * 0.3f, legR = feet, legL = feet, armR = a, armL = a, effort = effort)
        }
        val bottom = pose(-18f, 22f, 66f, 0.5f)
        val top = pose(2f, 3f, -2f, 1f).copy(armR = LimbPose.armFk(flex = 2f, abd = -14f, bend = 6f, pronation = 90f), armL = LimbPose.armFk(flex = 2f, abd = -14f, bend = 6f, pronation = 90f))
        val keys = mapOf("bottom" to bottom, "top" to top)
        val seq = liftFirst("bottom", "top", tempo(p, Tempo(ecc = 1.8f, pause = 0.3f, con = 1f, hold = 0.5f)))
        return spec(req, keys, seq, "bottom", Camera(yaw = 26f, pitch = 8f), eq, setOf(GLUTES, HAMSTRINGS), setOf(LOWER_BACK))
    }

    // ------------------------------------------------------------------ hip thrust / glute bridge (supine)

    private fun bridge(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val impl = req.implement ?: Implement.BARBELL
        val onBench = v == "hip_thrust"
        val single = sideOf(p) == SideMode.ONE && p.s("stance", "") != "staggered"
        val bStance = p.s("stance", "") == "staggered"
        val stance = if (v == "frog_pump") 5f else stanceZ(p, 17f).coerceIn(12f, 22f)
        val plateR = p.f("plateRadius", 22.5f)
        val eq = ArrayList<EquipmentItem>()
        val benchH = p.f("benchHeight", 40f)
        val pin = if (onBench) {
            val benchX = -10f
            eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(benchX, 0f, 0f), yaw = 90f), size = benchH, length = 110f)
            Pin(BodyAnchor.UPPER_BACK, Vec3(benchX + 12f, benchH + 4.5f, 0f))
        } else {
            eq += EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(-10f, 0f, 0f)), length = 190f)
            Pin(BodyAnchor.UPPER_BACK, Vec3(-30f, 4f, 0f))
        }
        val restArms = if (onBench) LimbPose.armFk(flex = 0f, abd = 50f, bend = 5f) else LimbPose.armFk(flex = 12f, abd = 22f, bend = 4f)
        val arms: LimbPose
        when (impl) {
            Implement.BARBELL, Implement.SMITH_MACHINE -> {
                eq += EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.HIPS, Vec3(4.5f, 0f, 0f)), size = plateR)
                arms = LimbPose.hand(Vec3(0f, 0f, gripZ(p, 34f)), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-0.2f, 0.2f, 1f))
            }
            Implement.DUMBBELL -> {
                eq += EquipmentItem("db", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HIPS, Vec3(6f, 0f, 0f)))
                arms = LimbPose.hand(Vec3(0f, 0f, 9.5f), TargetSpace.EQUIPMENT, "db", elbow = Vec3(-0.2f, 0.2f, 1f))
            }
            Implement.MACHINE -> {
                eq += EquipmentItem("pad", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.HIPS, Vec3(5f, 0f, 0f)), size = 6f, length = 40f)
                eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(-60f, 0f, -40f)), size = 120f)
                arms = restArms
            }
            Implement.BODYWEIGHT, Implement.BAND, Implement.STABILITY_BALL -> arms = restArms
            else -> unsupported(req)
        }
        val knee = if (v == "frog_pump") Vec3(0.1f, 0.5f, 1f) else Vec3(0.25f, 1f, 0.3f)
        val topLean = p.f("leanTop", if (onBench) -84f else if (v == "bridge_feet_up" || v == "bridge_ball") -124f else -116f)
        var top = Pose(pelvis = Vec3.ZERO, lean = topLean, neck = if (onBench) 28f else 30f, pin = pin, armR = arms, armL = arms, effort = 1f)
        val hip = solve(top, eq).pelvis
        val raisedFeetY = when (v) {
            "bridge_ball" -> 60f
            "bridge_feet_up" -> 48f
            else -> 0f
        }
        val footX = if (raisedFeetY > 0f) {
            val r = legReach(if (v == "bridge_ball") 18f else 40f)
            val dy = raisedFeetY - hip.y
            hip.x + sqrt((r * r - dy * dy - 9f).coerceAtLeast(100f))
        } else {
            hip.x + p.f("footForward", if (onBench) 41f else if (v == "frog_pump") 35f else 38f)
        }
        val feetR: LimbPose
        var feetL: LimbPose
        when (v) {
            "bridge_feet_up" -> {
                eq += EquipmentItem("step", EquipmentKind.BENCH, Mount.Fixed(Vec3(footX + 6f, 0f, 0f), yaw = 90f), size = 40f, length = 100f)
                feetR = LimbPose(target = Vec3(footX, 40f + Body.ANKLE_HEIGHT + 0.5f, stance), pole = knee, endPitch = 0f, endYaw = 10f)
                feetL = feetR
            }
            "bridge_ball" -> {
                val r = 28f
                eq += EquipmentItem("ball", EquipmentKind.STABILITY_BALL, Mount.Fixed(Vec3(footX + 6f, r, 0f)), size = r)
                feetR = LimbPose(target = Vec3(footX, 2f * r + 4f, stance - 3f), pole = knee, endPitch = -25f, endYaw = 8f)
                feetL = feetR
            }
            "frog_pump" -> {
                feetR = LimbPose.foot(footX, stance, 55f, knee = knee)
                feetL = feetR
            }
            else -> {
                feetR = LimbPose.foot(footX, stance, 12f, knee = knee)
                feetL = if (bStance) LimbPose.foot(footX + 16f, stance, 12f, pitch = -32f, knee = knee) else feetR
            }
        }
        fun raised(lean: Float) = fkLeg(lean, 170f, 90f)
        fun curl(lean: Float) = if (onBench) 0f else ((-90f - lean) * 0.55f).coerceIn(0f, 32f)
        if (single) feetL = raised(topLean)
        top = top.copy(legR = feetR, legL = feetL, thoracic = curl(topLean))
        // Bottom: hips down until the plates (or the hips) touch the floor; on a bench a set depth without a bar.
        val bottomLean = if (onBench) {
            if (impl == Implement.BARBELL || impl == Implement.SMITH_MACHINE) {
                fun barY(lean: Float) = solve(top.copy(lean = lean, neck = 40f), eq).equipment(BAR)?.position?.y ?: 1000f
                var lo = -80f; var hi = -20f
                repeat(20) {
                    val mid = (lo + hi) / 2f
                    if (barY(mid) > plateR + 1.5f) lo = mid else hi = mid
                }
                lo
            } else {
                -40f
            }
        } else {
            // Floor: lower until the hips nearly touch it.
            var lo = topLean; var hi = -91f
            repeat(18) {
                val mid = (lo + hi) / 2f
                val sk = solve(top.copy(lean = mid, thoracic = curl(mid)), eq)
                val high = sk.pelvis.y > 13f && (sk.equipment(BAR)?.position?.y ?: 1000f) > plateR + 1.5f
                if (high) lo = mid else hi = mid
            }
            lo
        }
        val bottom = top.copy(lean = bottomLean, neck = if (onBench) 40f else 24f, effort = 0.3f, thoracic = curl(bottomLean), lumbar = if (req.id.contains("pelvic-tilt")) 8f else 0f,
            legL = if (single) raised(bottomLean) else top.legL)
        val keys = LinkedHashMap<String, Pose>()
        keys["bottom"] = bottom; keys["top"] = top
        val t = tempo(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 1f, hold = 0.7f))
        var seq = liftFirst("bottom", "top", t)
        if (v == "bridge_march") {
            val march = top.copy(legL = LimbPose(ik = false, flex = 95f, bend = 90f, endPitch = 0f))
            keys["march_l"] = march
            keys["march_r"] = top.copy(legR = LimbPose(ik = false, flex = 95f, bend = 90f, endPitch = 0f))
            seq = listOf(
                Step("bottom", 0.3f), Step("top", 0.9f), Step("march_l", 0.6f), Step("top", 0.6f),
                Step("march_r", 0.6f), Step("top", 0.6f), Step("bottom", 1.2f),
            )
        }
        val cam = Camera(yaw = 24f, pitch = 10f)
        return spec(req, keys, seq, "top", cam, eq, setOf(GLUTES), setOf(HAMSTRINGS, QUADS, ADDUCTORS))
    }

    // ------------------------------------------------------------------ back extensions (prone)

    /** 45° bench (or GHD at 90°): feet locked, hips on the pad, the trunk folds down and rises in line with the legs. */
    private fun backExtension(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val ghd = v == "back_extension_90" || req.implement == Implement.GHD
        val angle = if (ghd) 0f else p.f("incline", 45f).let { if (it == 0f) 45f else it }
        val glute = req.id.contains("glute")
        val ankle = if (ghd) Vec3(-60f, 100f, 0f) else Vec3(-60f, 22f, 0f)
        val a = angle.toRad()
        val dir = Vec3(cos(a), sin(a), 0f)
        val reach = legReach(3f)
        val hip = ankle + dir * reach
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("bench", EquipmentKind.HYPER_BENCH, Mount.Fixed(ankle - dir * 2f), angle = if (ghd) 0.01f else angle, length = reach - 14f)
        val plate = req.has(Implement.PLATE)
        if (plate) eq += EquipmentItem("plate", EquipmentKind.PLATE, Mount.Anchored(BodyAnchor.CHEST, Vec3(3f, -2f, 0f)), size = 16f)
        val foot = LimbPose(target = Vec3(ankle.x, ankle.y, if (glute) 12f else 10f), pole = Vec3(-sin(a), cos(a), 0f) * -1f + Vec3(0f, 0f, 0.1f),
            endPitch = angle + 5f, endYaw = if (glute) 30f else 6f)
        val lineLean = 90f - angle
        val arms = if (plate) LimbPose.armFk(flex = 40f, abd = -10f, bend = 120f) else LimbPose.armFk(flex = 30f, abd = -16f, bend = 135f)
        fun pose(fold: Float, effort: Float): Pose {
            val lean = lineLean + fold
            val proto = Pose(pelvis = Vec3.ZERO, lean = lean, neck = if (fold > 30f) -20f else -6f, thoracic = if (glute) fold * 0.18f else 0f,
                legR = foot, legL = foot, armR = arms, armL = arms, effort = effort)
            val sk = solve(proto.copy(legR = LimbPose.LEG_STAND, legL = LimbPose.LEG_STAND), emptyList())
            return proto.shift(hip - sk.pelvis)
        }
        val bottom = pose(if (ghd) 85f else 95f, 0.4f)
        val top = pose(if (glute) -4f else 0f, 1f)
        val keys = mapOf("bottom" to bottom, "mid" to pose(45f, 0.8f), "top" to top)
        val seq = liftFirst("bottom", "top", tempo(p, Tempo(ecc = 1.8f, pause = 0.3f, con = 1.1f, hold = 0.6f)), viaUp = listOf("mid"))
        val primary = if (glute) setOf(GLUTES, HAMSTRINGS) else if (req.id.contains("hamstring")) setOf(HAMSTRINGS, GLUTES) else setOf(LOWER_BACK, GLUTES, HAMSTRINGS)
        return spec(req, keys, seq, "top", Camera(yaw = 24f, pitch = 8f), eq, primary, setOf(LOWER_BACK))
    }

    private fun ballExtension(req: PatternRequest): MotionSpec {
        val p = req.params
        val r = 30f
        val ball = Vec3(0f, r, 0f)
        val eq = listOf(EquipmentItem("ball", EquipmentKind.STABILITY_BALL, Mount.Fixed(ball), size = r))
        val hip = Vec3(-6f, 2f * r + 6f, 0f)
        val pitch = 70f
        val ankleY = ankleHeightAt(pitch)
        val reach = legReach(4f)
        val dz = 20f - Body.HIP_HALF
        val ankleX = hip.x - sqrt((reach * reach - (hip.y - ankleY) * (hip.y - ankleY) - dz * dz).coerceAtLeast(1f))
        val feet = LimbPose.foot(ankleX, 20f, 10f, pitch = pitch, knee = Vec3(0f, -1f, 0.1f))
        val legAngle = Math.toDegrees(kotlin.math.atan2((hip.y - ankleY).toDouble(), (hip.x - ankleX).toDouble())).toFloat()
        val arms = LimbPose.armFk(flex = 30f, abd = -16f, bend = 135f)
        fun pose(lean: Float, effort: Float): Pose {
            val proto = Pose(pelvis = Vec3.ZERO, lean = lean, neck = -8f, legR = feet, legL = feet, armR = arms, armL = arms, effort = effort)
            return proto.shift(hip - solve(proto, eq).pelvis)
        }
        val line = 90f - legAngle
        val keys = mapOf("bottom" to pose(line + 70f, 0.4f), "top" to pose(line - 2f, 1f))
        val seq = liftFirst("bottom", "top", tempo(p, Tempo(ecc = 1.8f, pause = 0.3f, con = 1.1f, hold = 0.6f)))
        return spec(req, keys, seq, "top", Camera(yaw = 24f, pitch = 8f), eq, setOf(LOWER_BACK, GLUTES), setOf(HAMSTRINGS))
    }

    /** Prone on the floor: chest (and for the superman, arms and legs) lift off the mat. */
    private fun superman(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val full = v == "superman"
        val eq = listOf(EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(-10f, 0f, 0f)), length = 200f))
        fun pose(lift: Float, effort: Float): Pose {
            val legLift = if (full) lift else 0f
            val lean = 90f - lift * 0.35f
            val legs = LimbPose(ik = false, flex = (lean - 90f) - legLift * 0.3f, abd = 4f, bend = 2f, endPitch = 145f - legLift * 0.3f)
            val arms = if (full) LimbPose.armFk(flex = 165f + lift * 0.3f, abd = 12f, bend = 6f) else LimbPose.armFk(flex = 100f, abd = 62f, bend = 140f)
            return Pose(pelvis = Vec3(0f, 12.5f + legLift * 0.05f, 0f), lean = lean, lumbar = -lift * 0.45f, thoracic = -lift * 0.25f, neck = -10f - lift * 0.2f,
                legR = legs, legL = legs, armR = arms, armL = arms, effort = effort)
        }
        val keys = mapOf("down" to pose(0f, 0.3f), "up" to pose(if (full) 40f else 44f, 1f))
        val seq = liftFirst("down", "up", tempo(p, Tempo(ecc = 1.5f, pause = 0.4f, con = 1.1f, hold = 1f)))
        return spec(req, keys, seq, "up", Camera(yaw = 22f, pitch = 12f), eq, setOf(LOWER_BACK, GLUTES), setOf(HAMSTRINGS, TRAPS))
    }

    /** Reverse hyper: trunk on a high pad, legs swing from hanging to level behind. */
    private fun reverseHyper(req: PatternRequest): MotionSpec {
        val p = req.params
        val machine = req.implement == Implement.MACHINE
        val h = if (machine) 104f else 96f
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(30f, 0f, 0f)), size = h, length = 70f)
        if (machine) {
            eq += marker("pivot", Mount.Fixed(Vec3(-8f, h - 30f, 18f)))
            eq += EquipmentItem("pad", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.FEET, Vec3(-3f, 5f, 0f)), link = "pivot")
        }
        val arms = LimbPose.armFk(flex = 120f, abd = 10f, bend = 40f)
        fun pose(phi: Float, effort: Float): Pose {
            val leg = LimbPose(ik = false, flex = phi + 90f, abd = 3f, bend = 4f, endPitch = 90f - phi + 50f)
            return Pose(pelvis = Vec3(-2f, h + 11f, 0f), lean = 90f, neck = -12f, legR = leg, legL = leg, armR = arms, armL = arms, effort = effort)
        }
        // phi = thigh angle from straight down, towards the front (negative = swinging back / up behind).
        val keys = mapOf("hang" to pose(-4f, 0.3f), "up" to pose(-92f, 1f))
        val seq = liftFirst("hang", "up", tempo(p, Tempo(ecc = 1.5f, pause = 0.3f, con = 1f, hold = 0.5f)))
        return spec(req, keys, seq, "up", Camera(yaw = 24f, pitch = 8f), eq, setOf(GLUTES, LOWER_BACK), setOf(HAMSTRINGS))
    }

    /** Glute-ham raise on a GHD: knees on the pad, the body rises from horizontal to upright by curling the knees. */
    private fun gluteHamRaise(req: PatternRequest): MotionSpec {
        val p = req.params
        val padY = 98f
        val knee = Vec3(0f, padY, 0f)
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("ghd", EquipmentKind.HYPER_BENCH, Mount.Fixed(Vec3(-44f, padY + 3f, 0f)), angle = 0.01f, length = 34f)
        val arms = LimbPose.armFk(flex = 30f, abd = -16f, bend = 135f)
        fun pose(a: Float, effort: Float): Pose {
            // a: body line from the knee, 0 = upright, 90 = horizontal forward; the shank stays level behind.
            val pelvis = knee + Vec3(sin(a.toRad()), cos(a.toRad()), 0f) * Body.THIGH
            val leg = LimbPose(ik = false, flex = 0f, bend = 90f - a + 0.01f, endPitch = 90f)
            return Pose(pelvis = pelvis, lean = a, neck = -8f, legR = leg, legL = leg, armR = arms, armL = arms, effort = effort)
        }
        val keys = mapOf("down" to pose(86f, 0.4f), "up" to pose(4f, 1f))
        val seq = liftFirst("down", "up", tempo(p, Tempo(ecc = 2.2f, pause = 0.3f, con = 1.3f, hold = 0.4f)))
        return spec(req, keys, seq, "up", Camera(yaw = 24f, pitch = 8f), eq, setOf(HAMSTRINGS, GLUTES), setOf(LOWER_BACK, CALVES))
    }

    /** Seated back-extension machine: the trunk pushes the back pad from folded to upright. */
    private fun machineBackExtension(req: PatternRequest): MotionSpec {
        val p = req.params
        val seatH = 48f
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("seat", EquipmentKind.MACHINE_SEAT, Mount.Fixed(Vec3(10f, 0f, 0f)), size = seatH)
        eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(-50f, 0f, -30f)), size = 150f)
        eq += marker("pivot", Mount.Fixed(Vec3(-4f, seatH + 8f, 24f)))
        eq += EquipmentItem("pad", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.UPPER_BACK, Vec3(-5f, 0f, 0f)), size = 6f, length = 36f, link = "pivot")
        val feet = LimbPose.foot(44f, 14f, 10f, knee = Vec3(1f, 0.3f, 0.1f))
        val arms = LimbPose.armFk(flex = 45f, abd = -12f, bend = 130f)
        fun pose(lean: Float, effort: Float) = Pose(pelvis = Vec3(0f, seatH + 11.5f, 0f), lean = lean, neck = -lean * 0.3f, legR = feet, legL = feet, armR = arms, armL = arms, effort = effort)
        val keys = mapOf("forward" to pose(46f, 0.4f), "back" to pose(-12f, 1f))
        val seq = liftFirst("forward", "back", tempo(p, Tempo(ecc = 1.8f, pause = 0.3f, con = 1.1f, hold = 0.5f)))
        return spec(req, keys, seq, "back", Camera(yaw = 26f, pitch = 8f), eq, setOf(LOWER_BACK), setOf(GLUTES, HAMSTRINGS))
    }

    // ------------------------------------------------------------------ kneeling hip thrust (barbell kneeling squat)

    private fun kneelingThrust(req: PatternRequest): MotionSpec {
        val p = req.params
        val knee = Vec3(0f, 5f, 0f)
        val eq = listOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.UPPER_BACK)))
        val hands = LimbPose.hand(Vec3(0f, 0f, gripZ(p, 40f)), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-0.9f, -1f, 0.25f))
        fun pose(phi: Float, lean: Float, effort: Float): Pose {
            val pelvis = knee + Vec3(sin(phi.toRad()), cos(phi.toRad()), 0f) * Body.THIGH
            val leg = kneelLeg(lean, phi, 100f - phi)
            return Pose(pelvis = pelvis, lean = lean, neck = -lean * 0.3f, legR = leg, legL = leg, armR = hands, armL = hands, effort = effort)
        }
        val keys = mapOf("down" to pose(-42f, 34f, 0.4f), "up" to pose(0f, 0f, 1f))
        val seq = liftFirst("down", "up", tempo(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 1f, hold = 0.5f)))
        return spec(req, keys, seq, "up", Camera(yaw = 26f, pitch = 8f), eq, setOf(GLUTES), setOf(HAMSTRINGS, QUADS))
    }

    // ------------------------------------------------------------------ strongman

    /** Atlas stone: from the floor between the feet, lapped, then stood up to chest height. */
    private fun atlas(req: PatternRequest): MotionSpec {
        val p = req.params
        val r = 22f
        val eq = listOf(EquipmentItem("stone", EquipmentKind.MEDICINE_BALL, Mount.Keyed(Vec3(14f, r, 0f)), size = r))
        val feet = LimbPose.foot(0f, 24f, 25f, knee = kneePole(25f))
        val hands = LimbPose.hand(Vec3(-2f, -4f, r + 2.5f), TargetSpace.EQUIPMENT, "stone", elbow = Vec3(-0.3f, -0.4f, 1f))
        fun pose(px: Float, bend: Float, lean: Float, stone: Vec3, effort: Float, thoracic: Float = 0f) =
            Pose(pelvis = Vec3(px, standY(24f, px, bend), 0f), lean = lean, thoracic = thoracic, neck = -lean * 0.3f, legR = feet, legL = feet,
                armR = hands, armL = hands, equipment = mapOf("stone" to stone), effort = effort, reachAssist = true)
        val floor = pose(-20f, 100f, 50f, Vec3(16f, r, 0f), 0.7f, 22f)
        val lap = pose(-16f, 82f, 30f, Vec3(10f, 64f, 0f), 0.9f, 15f)
        val top = pose(-4f, 6f, -6f, Vec3(18f, 112f, 0f), 1f)
        val keys = mapOf("floor" to floor, "lap" to lap, "top" to top)
        val seq = listOf(Step("floor", 0.5f), Step("lap", 1f), Step("lap", 0.3f), Step("top", 1f), Step("top", 0.6f), Step("floor", 1.4f, Easing.IN_OUT, listOf("lap")))
        return spec(req, keys, seq, "lap", Camera(yaw = 30f, pitch = 8f), eq, setOf(GLUTES, HAMSTRINGS, LOWER_BACK), setOf(QUADS, TRAPS, FOREARMS))
    }

    /** Tire flip (simplified): low pick under the tire's edge, hip drive forward, hands turn over and push it away. */
    private fun tireFlip(req: PatternRequest): MotionSpec {
        val p = req.params
        val eq = listOf(
            marker("grip", Mount.Keyed(Vec3(40f, 20f, 0f))),
            EquipmentItem("tire", EquipmentKind.PLATE, Mount.Keyed(Vec3(70f, 50f, 0f)), size = 52f, length = 1f),
        )
        val feet = LimbPose.foot(0f, 18f, 15f, knee = kneePole(15f))
        val hands = LimbPose.hand(Vec3(0f, 0f, 22f), TargetSpace.EQUIPMENT, "grip", elbow = Vec3(-1f, -0.2f, 0.6f))
        fun pose(px: Float, bend: Float, lean: Float, grip: Vec3, tire: Vec3, effort: Float) =
            Pose(pelvis = Vec3(px, standY(18f, px, bend), 0f), lean = lean, neck = -lean * 0.35f, legR = feet, legL = feet, armR = hands, armL = hands,
                equipment = mapOf("grip" to grip, "tire" to tire), effort = effort, reachAssist = true)
        val low = pose(-14f, 90f, 58f, Vec3(28f, 22f, 0f), Vec3(80f, 52f, 0f), 0.7f)
        val drive = pose(-2f, 30f, 24f, Vec3(36f, 70f, 0f), Vec3(84f, 70f, 0f), 1f)
        val push = pose(6f, 8f, 10f, Vec3(50f, 110f, 0f), Vec3(96f, 88f, 0f), 0.8f)
        val keys = mapOf("low" to low, "drive" to drive, "push" to push)
        val seq = listOf(Step("low", 0.5f), Step("drive", 0.8f), Step("push", 0.6f), Step("push", 0.3f), Step("low", 1.4f, Easing.IN_OUT, listOf("drive")))
        return spec(req, keys, seq, "drive", Camera(yaw = 30f, pitch = 8f), eq, setOf(GLUTES, HAMSTRINGS, QUADS), setOf(LOWER_BACK, TRAPS, FRONT_DELTS))
    }

    /** Sandbag: picked off the floor, lapped, then loaded onto a platform or a shoulder. */
    private fun sandbag(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val toShoulder = v == "sandbag_shoulder"
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("bag", EquipmentKind.SANDBAG, Mount.Keyed(Vec3(14f, 14f, 0f)))
        if (!toShoulder) eq += EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(52f, 0f, 0f)), size = 92f, length = 40f)
        val feet = LimbPose.foot(0f, 22f, 22f, knee = kneePole(22f))
        val hands = LimbPose.hand(Vec3(-6f, -2f, 15f), TargetSpace.EQUIPMENT, "bag", elbow = Vec3(-0.3f, -0.4f, 1f))
        fun pose(px: Float, bend: Float, lean: Float, bag: Vec3, effort: Float, thoracic: Float = 0f, twist: Float = 0f, h: LimbPose = hands) =
            Pose(pelvis = Vec3(px, standY(22f, px, bend), 0f), lean = lean, thoracic = thoracic, twist = twist, neck = -lean * 0.3f, legR = feet, legL = feet,
                armR = h, armL = h, equipment = mapOf("bag" to bag), effort = effort, reachAssist = true)
        val floor = pose(-18f, 100f, 48f, Vec3(16f, 14f, 0f), 0.7f, 20f)
        val lap = pose(-14f, 80f, 28f, Vec3(10f, 60f, 0f), 0.9f, 12f)
        val top = if (toShoulder) {
            pose(-2f, 8f, -4f, Vec3(2f, 147f, 25f), 1f, h = LimbPose.hand(Vec3(13f, -9f, 6f), TargetSpace.EQUIPMENT, "bag", elbow = Vec3(-0.3f, -1f, 0.6f)))
        } else {
            pose(-2f, 10f, 4f, Vec3(42f, 104f, 0f), 1f)
        }
        val keys = mapOf("floor" to floor, "lap" to lap, "top" to top)
        val seq = listOf(Step("floor", 0.5f), Step("lap", 1f), Step("lap", 0.25f), Step("top", 0.9f), Step("top", 0.6f), Step("floor", 1.4f, Easing.IN_OUT, listOf("lap")))
        return spec(req, keys, seq, "lap", Camera(yaw = 30f, pitch = 8f), eq, setOf(GLUTES, HAMSTRINGS, LOWER_BACK), setOf(QUADS, TRAPS, FOREARMS))
    }

    /** Devil press: dumbbells on the floor, a burpee down onto them, back to a crouch, one swing to overhead. */
    private fun devilPress(req: PatternRequest): MotionSpec {
        val p = req.params
        val width = 15f
        val eq = listOf(
            marker("dbs", Mount.Keyed(Vec3(34f, 6.5f, 0f))),
            EquipmentItem("db_r", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_R)),
            EquipmentItem("db_l", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_L)),
        )
        val onDbs = LimbPose.hand(Vec3(0f, 0f, 17f), TargetSpace.EQUIPMENT, "dbs", elbow = Vec3(-1f, 0f, 0.3f))
        val onDbsN = onDbs.copy(endYaw = 90f)
        val floorDb = Vec3(34f, 6.5f, 0f)
        val shoulder = Vec3(34f, 6.5f + straightArmDrop(0f, 17f - Body.SHOULDER_IN_CHEST.z, slack = 1.5f), 0f)
        fun overHands(proto: Pose) = proto.shift(shoulder - midShoulder(solve(proto, eq)))
        val crouchFoot = LimbPose.foot(0f, width + 3f, 15f, pitch = 24f, knee = Vec3(1f, 0f, 0.3f))
        val crouch = overHands(Pose(pelvis = Vec3.ZERO, lean = 60f, neck = -22f, legR = crouchFoot, legL = crouchFoot, armR = onDbsN, armL = onDbsN, equipment = mapOf("dbs" to floorDb), effort = 0.6f))
        val pitch = 68f
        val ankleY = ankleHeightAt(pitch)
        val length = Body.LUMBAR + Body.THORACIC + Body.LEG_REACH
        val slope = Math.toDegrees(kotlin.math.atan2((shoulder.y - ankleY).toDouble(), length.toDouble())).toFloat()
        var plank = overHands(Pose(pelvis = Vec3.ZERO, lean = 90f - slope, neck = -8f, armR = onDbsN, armL = onDbsN, equipment = mapOf("dbs" to floorDb), effort = 0.8f))
        val psk = solve(plank, eq)
        val reach = legReach(3f)
        val ankleX = psk.pelvis.x - sqrt((reach * reach - (psk.pelvis.y - ankleY) * (psk.pelvis.y - ankleY)).coerceAtLeast(1f))
        plank = plank.legs(LimbPose.foot(ankleX, width, 0f, pitch = pitch, knee = Vec3(0f, -1f, 0f)))
        val kickFoot = LimbPose(target = Vec3(lerp(0f, ankleX, 0.62f), 30f, width), pole = Vec3(-0.2f, -1f, 0.1f), endPitch = 58f, endYaw = 6f)
        val kick = overHands(Pose(pelvis = Vec3.ZERO, lean = lerp(60f, 90f - slope, 0.5f) + 4f, neck = -14f, legR = kickFoot, legL = kickFoot, armR = onDbsN, armL = onDbsN, equipment = mapOf("dbs" to floorDb), effort = 0.7f))
        val stance = 18f
        val swingFoot = LimbPose.foot(0f, stance, 18f, knee = kneePole(18f))
        fun stand(px: Float, bend: Float, lean: Float, armFlex: Float, armBend: Float, effort: Float): Pose {
            val a = LimbPose.armFk(flex = armFlex, abd = 10f, bend = armBend, pronation = 90f)
            return Pose(pelvis = Vec3(px, standY(stance, px, bend), 0f), lean = lean, neck = -lean * 0.3f, legR = swingFoot, legL = swingFoot, armR = a, armL = a, effort = effort)
        }
        val hike = stand(-16f, 32f, 60f, 18f, 4f, 0.8f)
        val drive = stand(-4f, 12f, 16f, 70f, 30f, 1f)
        val top = stand(1f, 3f, -3f, 172f, 6f, 0.7f)
        val keys = mapOf("crouch" to crouch, "kick" to kick, "plank" to plank, "hike" to hike, "drive" to drive, "top" to top)
        val seq = listOf(
            Step("crouch", 0.3f),
            Step("plank", 0.5f, Easing.IN_OUT, listOf("kick")),
            Step("plank", 0.2f),
            Step("crouch", 0.5f, Easing.IN_OUT, listOf("kick")),
            Step("hike", 0.75f),
            Step("top", 0.7f, Easing.IN_OUT, listOf("drive")),
            Step("top", 0.35f),
            Step("crouch", 1.4f, Easing.IN_OUT, listOf("hike")),
        )
        return spec(req, keys, seq, "drive", Camera(yaw = 24f, pitch = 8f), eq, setOf(GLUTES, HAMSTRINGS, FRONT_DELTS), setOf(QUADS, TRAPS, ABS))
    }

    // ================================================================== LEG ISOLATION

    private val CURL_SECONDARY = setOf(CALVES, GLUTES)

    /** Machine seat with the hip joint at x = 0: seat top [h], back pad at [back] degrees. */
    private fun seatEq(h: Float, back: Float, frame: Boolean = true): MutableList<EquipmentItem> {
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("seat", EquipmentKind.MACHINE_SEAT, Mount.Fixed(Vec3(12f, 0f, 0f)), size = h, angle = back)
        if (frame) eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(-34f, 0f, -42f)), size = 160f)
        return eq
    }

    private fun seated(h: Float, lean: Float, legR: LimbPose, legL: LimbPose, arms: LimbPose, effort: Float) =
        Pose(pelvis = Vec3(0f, h + 11.5f, 0f), lean = lean, neck = -4f, legR = legR, legL = legL, armR = arms, armL = arms, effort = effort)

    private val HANDLES = LimbPose.armFk(flex = 18f, abd = 24f, bend = 22f)

    private fun legExtension(req: PatternRequest): MotionSpec {
        val p = req.params
        val h = 50f
        val lean = -12f
        val eq = seatEq(h, 78f)
        eq += marker("pivot", Mount.Fixed(Vec3(44f, h + 11.5f, 22f)))
        val one = sideOf(p) == SideMode.ONE
        eq += EquipmentItem("pad", EquipmentKind.MACHINE_PAD, Mount.Anchored(if (one) BodyAnchor.FOOT_R else BodyAnchor.FEET, Vec3(0f, 0f, 0f)), size = 5f, length = 30f, link = "pivot")
        fun leg(bend: Float) = fkLeg(lean, 90f, bend, plantar = 4f).copy(abd = 2f)
        val down = seated(h, lean, leg(88f), leg(88f), HANDLES, 0.3f)
        val up = seated(h, lean, leg(6f), if (one) leg(88f) else leg(6f), HANDLES, 1f)
        val keys = mapOf("down" to down, "up" to up)
        val seq = liftFirst("down", "up", tempo(p, Tempo(ecc = 1.8f, pause = 0.3f, con = 1f, hold = 0.6f)))
        return spec(req, keys, seq, "up", Camera(yaw = 26f, pitch = 8f), eq, setOf(QUADS), emptySet())
    }

    private fun seatedCurl(req: PatternRequest): MotionSpec {
        val p = req.params
        val h = 52f
        val lean = -14f
        val band = req.implement == Implement.BAND
        val one = sideOf(p) == SideMode.ONE
        val eq: MutableList<EquipmentItem>
        if (band) {
            eq = ArrayList()
            eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(4f, 0f, 0f), yaw = 90f), size = h, length = 110f)
            eq += marker("feet", Mount.Anchored(BodyAnchor.FEET))
            eq += EquipmentItem("band", EquipmentKind.BAND, Mount.Fixed(Vec3(150f, 40f, 0f)), size = 1f, link = "feet")
        } else {
            eq = seatEq(h, 72f)
            eq += marker("pivot", Mount.Fixed(Vec3(44f, h + 11.5f, 22f)))
            eq += EquipmentItem("pad", EquipmentKind.MACHINE_PAD, Mount.Anchored(if (one) BodyAnchor.FOOT_R else BodyAnchor.FEET, Vec3(-7f, 2f, 0f)), size = 5f, length = 30f, link = "pivot")
            eq += EquipmentItem("thigh", EquipmentKind.MACHINE_PAD, Mount.Fixed(Vec3(30f, h + 30f, 0f)), size = 5f, length = 34f)
        }
        val l = if (band) 0f else lean
        fun leg(bend: Float) = fkLeg(l, 90f, bend, plantar = -6f).copy(abd = 2f)
        val arms = if (band) LimbPose.armFk(flex = -20f, abd = 20f, bend = 10f) else HANDLES
        val ext = seated(h, l, leg(8f), leg(8f), arms, 0.3f)
        val curled = seated(h, l, leg(104f), if (one) leg(8f) else leg(104f), arms, 1f)
        val keys = mapOf("ext" to ext, "curled" to curled)
        val seq = liftFirst("ext", "curled", tempo(p, Tempo(ecc = 1.8f, pause = 0.3f, con = 1f, hold = 0.5f)))
        return spec(req, keys, seq, "curled", Camera(yaw = 26f, pitch = 8f), eq, setOf(HAMSTRINGS), CURL_SECONDARY)
    }

    private fun lyingCurl(req: PatternRequest): MotionSpec {
        val p = req.params
        val h = 62f
        val one = sideOf(p) == SideMode.ONE
        val db = req.implement == Implement.DUMBBELL
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(28f, 0f, 0f)), size = h, length = 120f)
        if (db) {
            eq += EquipmentItem("db", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.FEET, Vec3(2f, 2f, 0f)), size = 6f)
        } else {
            eq += marker("pivot", Mount.Fixed(Vec3(-36f, h + 8f, 22f)))
            eq += EquipmentItem("pad", EquipmentKind.MACHINE_PAD, Mount.Anchored(if (one) BodyAnchor.FOOT_R else BodyAnchor.FEET, Vec3(-6f, 3f, 0f)), size = 5f, length = 30f, link = "pivot")
            eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(-70f, 0f, -40f)), size = 120f)
        }
        val lean = 88f
        fun leg(bend: Float) = fkLeg(lean, -90f, bend, plantar = -4f).copy(abd = 2f)
        val arms = LimbPose.armFk(flex = 150f, abd = 30f, bend = 70f)
        fun pose(r: Float, l: Float, effort: Float) = Pose(pelvis = Vec3(-12f, h + 12.5f, 0f), lean = lean, neck = -14f, legR = leg(r), legL = leg(l), armR = arms, armL = arms, effort = effort)
        val keys = mapOf("ext" to pose(4f, 4f, 0.3f), "curled" to pose(108f, if (one) 4f else 108f, 1f))
        val seq = liftFirst("ext", "curled", tempo(p, Tempo(ecc = 1.8f, pause = 0.3f, con = 1f, hold = 0.5f)))
        return spec(req, keys, seq, "curled", Camera(yaw = 24f, pitch = 10f), eq, setOf(HAMSTRINGS), CURL_SECONDARY)
    }

    private fun standingCurl(req: PatternRequest): MotionSpec {
        val p = req.params
        val impl = req.implement ?: Implement.MACHINE
        val eq = ArrayList<EquipmentItem>()
        when (impl) {
            Implement.MACHINE -> {
                eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(30f, 0f, -20f)), size = 140f)
                eq += marker("pivot", Mount.Fixed(Vec3(2f, 50f, 24f)))
                eq += EquipmentItem("pad", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.FOOT_R, Vec3(-7f, 2f, 0f)), size = 5f, length = 22f, link = "pivot")
            }
            Implement.CABLE -> {
                eq += EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(-100f, 0f, 0f), yaw = 180f), size = 14f)
                eq += EquipmentItem("h", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.FOOT_R), link = "stack")
            }
            else -> unsupported(req)
        }
        val stance = 10f
        val stand = LimbPose.foot(0f, stance, 6f)
        val y = standY(stance, -1f, 4f)
        val hold = if (impl == Implement.MACHINE) LimbPose.armFk(flex = 50f, abd = 8f, bend = 40f) else LimbPose.armFk(flex = 60f, abd = 10f, bend = 30f)
        fun pose(bend: Float, effort: Float) = Pose(pelvis = Vec3(-1f, y, 0f), lean = 8f, neck = -4f, legR = fkLeg(8f, 4f, bend, plantar = -22f), legL = stand, armR = hold, armL = hold, effort = effort)
        val keys = mapOf("ext" to pose(38f, 0.3f), "curled" to pose(110f, 1f))
        val seq = liftFirst("ext", "curled", tempo(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 1f, hold = 0.5f)))
        return spec(req, keys, seq, "curled", Camera(yaw = 26f, pitch = 8f), eq, setOf(HAMSTRINGS), CURL_SECONDARY)
    }

    /** Hamstring curl from a bridge: heels on sliders, a ball or straps; knees bend as the hips rise. */
    private fun supineCurl(req: PatternRequest): MotionSpec {
        val p = req.params
        val impl = req.implement ?: Implement.BODYWEIGHT
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(-10f, 0f, 0f)), length = 200f)
        val pin = Pin(BodyAnchor.UPPER_BACK, Vec3(-30f, 4f, 0f))
        val arms = LimbPose.armFk(flex = 12f, abd = 22f, bend = 4f)
        val heelY = when (impl) {
            Implement.STABILITY_BALL -> 52f
            Implement.SUSPENSION -> 36f
            else -> 0f
        }
        val legs: (Float) -> LimbPose
        when (impl) {
            Implement.STABILITY_BALL -> {
                eq += EquipmentItem("ball", EquipmentKind.STABILITY_BALL, Mount.Anchored(BodyAnchor.FEET, Vec3(1f, -30f, 0f)), size = 25f)
                legs = { x -> LimbPose(target = Vec3(x, heelY + 4f, 11f), pole = Vec3(0.2f, 1f, 0.2f), endPitch = -50f, endYaw = 6f) }
            }
            Implement.SUSPENSION -> {
                eq += marker("foot_r", Mount.Anchored(BodyAnchor.FOOT_R))
                eq += marker("foot_l", Mount.Anchored(BodyAnchor.FOOT_L))
                eq += EquipmentItem("straps", EquipmentKind.SUSPENSION, Mount.Fixed(Vec3(70f, 230f, 0f)), link = "foot_r,foot_l")
                legs = { x -> LimbPose(target = Vec3(x, heelY + 4f, 11f), pole = Vec3(0.2f, 1f, 0.2f), endPitch = -50f, endYaw = 6f) }
            }
            Implement.BODYWEIGHT -> legs = { x -> LimbPose.foot(x, 11f, 6f, pitch = if (x > 0f) -45f else 0f, knee = Vec3(0.2f, 1f, 0.2f)) }
            else -> unsupported(req)
        }
        fun pose(lean: Float, footX: Float, effort: Float) = Pose(pelvis = Vec3.ZERO, lean = lean, neck = 28f, thoracic = ((-90f - lean) * 0.55f).coerceIn(0f, 32f), pin = pin, legR = legs(footX), legL = legs(footX), armR = arms, armL = arms, effort = effort)
        // Extended: body nearly straight from the shoulders to the heels. Curled: hips up, knees bent.
        val extLean = -96f - heelY * 0.35f
        val curlLean = -122f - heelY * 0.15f
        val ext0 = pose(extLean, 0f, 0.4f)
        val hip0 = solve(ext0.copy(legR = LimbPose.LEG_STAND, legL = LimbPose.LEG_STAND), emptyList()).pelvis
        val extX = hip0.x + sqrt((legReach(10f) * legReach(10f) - (hip0.y - heelY - 5f).let { it * it }).coerceAtLeast(400f))
        val ext = pose(extLean, extX, 0.4f)
        val curled0 = pose(curlLean, 0f, 1f)
        val hip1 = solve(curled0.copy(legR = LimbPose.LEG_STAND, legL = LimbPose.LEG_STAND), emptyList()).pelvis
        val curled = pose(curlLean, hip1.x + 30f, 1f).let { c -> if (impl == Implement.BODYWEIGHT) c.legs(LimbPose.foot(hip1.x + 30f, 11f, 6f, pitch = -4f, knee = Vec3(0.2f, 1f, 0.2f))) else c }
        val keys = mapOf("ext" to ext, "curled" to curled)
        val seq = liftFirst("ext", "curled", tempo(p, Tempo(ecc = 1.8f, pause = 0.3f, con = 1.1f, hold = 0.4f)))
        return spec(req, keys, seq, "curled", Camera(yaw = 24f, pitch = 10f), eq, setOf(HAMSTRINGS, GLUTES), setOf(CALVES, LOWER_BACK))
    }

    /** Nordic curl (lower forward from the knees) or reverse nordic (lean back from the knees), body in one line. */
    private fun nordic(req: PatternRequest, reverse: Boolean): MotionSpec {
        val p = req.params
        val knee = Vec3(0f, 5f, 0f)
        val eq = listOf(EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(-10f, 0f, 0f)), length = 160f))
        val arms = if (reverse) LimbPose.armFk(flex = 30f, abd = -12f, bend = 130f) else LimbPose.armFk(flex = 50f, abd = 10f, bend = 70f)
        fun pose(a: Float, effort: Float): Pose {
            val pelvis = knee + Vec3(sin(a.toRad()), cos(a.toRad()), 0f) * Body.THIGH
            val leg = kneelLeg(a, a, 100f - a)
            return Pose(pelvis = pelvis, lean = a, neck = -4f, legR = leg, legL = leg, armR = arms, armL = arms, effort = effort)
        }
        val keys = if (reverse) mapOf("up" to pose(0f, 0.3f), "down" to pose(-40f, 1f)) else mapOf("up" to pose(0f, 0.3f), "down" to pose(62f, 1f))
        val seq = lowerFirst("up", "down", tempo(p, Tempo(ecc = 2.6f, pause = 0.2f, con = 1.4f, hold = 0.5f)))
        return if (reverse) {
            spec(req, keys, seq, "down", Camera(yaw = 24f, pitch = 8f), eq, setOf(QUADS), setOf(ABS))
        } else {
            spec(req, keys, seq, "down", Camera(yaw = 24f, pitch = 8f), eq, setOf(HAMSTRINGS), setOf(GLUTES, CALVES))
        }
    }

    /** All fours: knees under the hips, hands under the shoulders. The right leg works. */
    private fun quadrupedBase(eq: List<EquipmentItem>): Pose {
        val pelvisY = Body.THIGH + 5.2f
        val leg = { lean: Float -> kneelLeg(lean, 0f) }
        var lo = 45f; var hi = 89f
        fun proto(lean: Float) = Pose(pelvis = Vec3(0f, pelvisY, 0f), lean = lean, neck = -18f, legR = leg(lean), legL = leg(lean))
        repeat(18) {
            val mid = (lo + hi) / 2f
            val s = midShoulder(solve(proto(mid), eq))
            if (s.y - 4.5f > Body.ARM_REACH - 1.2f) lo = mid else hi = mid
        }
        val base = proto((lo + hi) / 2f)
        val s = midShoulder(solve(base, eq))
        val hand = LimbPose.hand(Vec3(s.x + 1f, 4.5f, 16f), elbow = Vec3(-1f, 0f, 0.3f))
        return base.copy(armR = hand, armL = hand)
    }

    private fun quadrupedLeg(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val impl = req.implement ?: Implement.BODYWEIGHT
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(0f, 0f, 0f)), length = 160f)
        when (impl) {
            Implement.CABLE -> {
                eq += EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(-110f, 0f, 0f), yaw = 180f), size = 12f)
                eq += EquipmentItem("h", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.FOOT_R), link = "stack")
            }
            Implement.SMITH_MACHINE -> {
                eq += EquipmentItem("smith", EquipmentKind.SMITH_RACK, Mount.Fixed(Vec3(-50f, 0f, 0f)))
                eq += EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.FOOT_R, Vec3(8f, -9.5f, -9f)))
            }
            Implement.BODYWEIGHT, Implement.BAND -> Unit
            else -> unsupported(req)
        }
        val base = quadrupedBase(eq)
        val lean = base.lean
        val keys: Map<String, Pose>
        if (v == "fire_hydrant") {
            val open = base.copy(legR = kneelLeg(lean, 0f).copy(abd = 48f, bend = 92f, endPitch = 120f), effort = 1f)
            keys = mapOf("down" to base.copy(effort = 0.3f), "open" to open)
        } else {
            val tuck = base.copy(legR = kneelLeg(lean, -10f, 112f).copy(endPitch = 150f), effort = 0.3f)
            val kick = base.copy(legR = fkLeg(lean, -95f, if (impl == Implement.SMITH_MACHINE) 70f else 88f, plantar = -10f), effort = 1f)
            keys = mapOf("down" to tuck, "open" to kick)
        }
        val seq = liftFirst("down", "open", tempo(p, Tempo(ecc = 1.4f, pause = 0.3f, con = 1f, hold = 0.6f)))
        val cam = if (v == "fire_hydrant") Camera(yaw = 58f, pitch = 14f) else Camera(yaw = 24f, pitch = 10f)
        return spec(req, keys, seq, "open", cam, eq, setOf(GLUTES), setOf(HAMSTRINGS))
    }

    /** Glute-kickback machine: chest on the pad, the right foot drives the platform back. */
    private fun machineKickback(req: PatternRequest): MotionSpec {
        val p = req.params
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(40f, 0f, -36f)), size = 140f)
        eq += EquipmentItem("chest", EquipmentKind.MACHINE_PAD, Mount.Fixed(Vec3(40f, 112f, 0f)), size = 8f, length = 36f)
        eq += marker("pivot", Mount.Fixed(Vec3(-10f, 70f, 22f)))
        eq += EquipmentItem("plate", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.FOOT_R, Vec3(4f, -8f, 0f)), angle = 60f, link = "pivot")
        val stand = LimbPose.foot(0f, 10f, 6f, knee = Vec3(1f, 0f, 0.1f))
        val lean = 52f
        val px = -14f
        val y = standY(10f, px, 14f)
        val arms = LimbPose.armFk(flex = 80f, abd = 14f, bend = 50f)
        fun pose(phi: Float, bend: Float, effort: Float) = Pose(pelvis = Vec3(px, y, 0f), lean = lean, neck = -16f, legR = fkLeg(lean, phi, bend, plantar = 0f), legL = stand, armR = arms, armL = arms, effort = effort)
        val keys = mapOf("in" to pose(30f, 90f, 0.3f), "out" to pose(-28f, 10f, 1f))
        val seq = liftFirst("in", "out", tempo(p, Tempo(ecc = 1.5f, pause = 0.3f, con = 1f, hold = 0.5f)))
        return spec(req, keys, seq, "out", Camera(yaw = 26f, pitch = 8f), eq, setOf(GLUTES), setOf(HAMSTRINGS))
    }

    /** Standing on the left leg, the right leg moves against a cable / band: back (kickback), out, across, or forward. */
    private fun standingLeg(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val impl = req.implement ?: Implement.CABLE
        val eq = ArrayList<EquipmentItem>()
        // Where the cable / band pulls from (opposite the direction of work).
        val anchor = when (v) {
            "standing_kickback" -> Vec3(110f, 12f, 0f)
            "standing_abduction" -> Vec3(0f, 12f, -110f)
            "standing_adduction" -> Vec3(0f, 12f, 110f)
            else -> Vec3(-110f, 12f, 0f)
        }
        when (impl) {
            Implement.CABLE -> {
                val yaw = when (v) {
                    "standing_kickback" -> 0f
                    "standing_abduction" -> -90f
                    "standing_adduction" -> 90f
                    else -> 180f
                }
                eq += EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(anchor.x, 0f, anchor.z), yaw = yaw), size = 12f)
                eq += EquipmentItem("h", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.FOOT_R), link = "stack")
            }
            Implement.BAND -> {
                eq += marker("ankle", Mount.Anchored(BodyAnchor.FOOT_R, Vec3(0f, 2f, 0f)))
                eq += EquipmentItem("band", EquipmentKind.BAND, Mount.Fixed(Vec3(anchor.x * 0.6f, 12f, anchor.z * 0.6f)), size = 1f, link = "ankle")
            }
            else -> unsupported(req)
        }
        val stand = LimbPose.foot(0f, 9f, 6f)
        val lean = if (v == "standing_kickback") 14f else 4f
        val px = if (v == "standing_kickback") -3f else 0f
        val y = standY(9f, px, 5f)
        val hold = when (v) {
            "standing_kickback" -> LimbPose.armFk(flex = 70f, abd = 10f, bend = 30f)
            else -> LimbPose.armFk(flex = 10f, abd = 12f, bend = 70f)
        }
        fun pose(leg: LimbPose, effort: Float) = Pose(pelvis = Vec3(px, y, if (v == "standing_abduction" || v == "standing_adduction") -2f else 0f), lean = lean,
            sideBend = if (v == "standing_abduction") 4f else 0f, legR = leg, legL = stand, armR = hold, armL = hold, effort = effort)
        val (a, b) = when (v) {
            "standing_kickback" -> fkLeg(lean, 10f, 36f, plantar = -22f) to fkLeg(lean, -26f, 18f, plantar = -10f)
            "standing_abduction" -> fkLeg(lean, 3f, 32f, abd = 8f, plantar = -22f) to fkLeg(lean, 3f, 14f, abd = 38f, plantar = -10f)
            "standing_adduction" -> fkLeg(lean, 3f, 14f, abd = 26f, plantar = -10f) to fkLeg(lean, 12f, 34f, abd = -12f, plantar = -22f)
            else -> fkLeg(lean, -6f, 34f, plantar = -22f) to fkLeg(lean, 58f, 30f, plantar = -5f)
        }
        val keys = mapOf("start" to pose(a, 0.3f), "end" to pose(b, 1f))
        val seq = liftFirst("start", "end", tempo(p, Tempo(ecc = 1.5f, pause = 0.3f, con = 1f, hold = 0.5f)))
        val cam = if (v == "standing_kickback" || v == "standing_flexion") Camera(yaw = 26f, pitch = 8f) else Camera(yaw = 70f, pitch = 8f)
        val primary = when (v) {
            "standing_kickback" -> setOf(GLUTES)
            "standing_abduction" -> setOf(GLUTES)
            "standing_adduction" -> setOf(ADDUCTORS)
            else -> setOf(QUADS)
        }
        return spec(req, keys, seq, "end", cam, eq, primary, setOf(HAMSTRINGS, OBLIQUES))
    }

    /** Side-lying on the left side, facing the camera: clamshell, top-leg abduction, bottom-leg adduction. */
    private fun sideLying(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val eq = listOf(EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(-10f, 0f, 0f)), length = 190f))
        val headArm = LimbPose.armFk(flex = 175f, abd = 6f, bend = 60f)
        val topArm = LimbPose.armFk(flex = 30f, abd = 4f, bend = 70f)
        fun pose(legR: LimbPose, legL: LimbPose, effort: Float) =
            Pose(pelvis = Vec3(0f, 18f, 0f), lean = 90f, roll = 90f, neck = 0f, legR = legR.copy(endYaw = 90f), legL = legL.copy(endYaw = -90f), armR = topArm, armL = headArm, effort = effort)
        val keys: Map<String, Pose>
        when (v) {
            "clamshell" -> {
                val bentL = LimbPose(ik = false, flex = 45f, bend = 90f, endPitch = 0f)
                val closed = LimbPose(ik = false, flex = 45f, bend = 90f, endPitch = 14f)
                val open = LimbPose(ik = false, flex = 45f, abd = 36f, rot = 12f, bend = 90f, endPitch = 50f)
                keys = mapOf("closed" to pose(closed, bentL, 0.3f), "open" to pose(open, bentL, 1f))
            }
            "side_adduction" -> {
                val topLeg = LimbPose(ik = false, flex = 70f, abd = -10f, bend = 80f, endPitch = 0f)
                keys = mapOf(
                    "down" to pose(topLeg, LimbPose(ik = false, flex = 4f, abd = 0f, bend = 2f, endPitch = 0f), 0.3f),
                    "up" to pose(topLeg, LimbPose(ik = false, flex = 4f, abd = -22f, bend = 2f, endPitch = 0f), 1f),
                )
            }
            else -> {
                val bottom = LimbPose(ik = false, flex = 20f, bend = 40f, endPitch = 0f)
                keys = mapOf(
                    "down" to pose(LimbPose(ik = false, flex = 2f, abd = 2f, bend = 2f, endPitch = 0f), bottom, 0.3f),
                    "up" to pose(LimbPose(ik = false, flex = 2f, abd = 40f, bend = 2f, endPitch = 0f), bottom, 1f),
                )
            }
        }
        val names = keys.keys.toList()
        val seq = liftFirst(names[0], names[1], tempo(p, Tempo(ecc = 1.4f, pause = 0.3f, con = 1f, hold = 0.5f)))
        val primary = if (v == "side_adduction") setOf(ADDUCTORS) else setOf(GLUTES)
        return spec(req, keys, seq, names[1], if (v == "clamshell") Camera(yaw = 8f, pitch = 62f) else Camera(yaw = 14f, pitch = 16f), eq, primary, setOf(OBLIQUES))
    }

    private fun seatedAbduction(req: PatternRequest, adduction: Boolean): MotionSpec {
        val p = req.params
        val band = req.implement == Implement.BAND
        val leaning = req.id.contains("leaning")
        val h = 48f
        val lean = if (leaning) 32f else -8f
        val eq: MutableList<EquipmentItem> = if (band) {
            mutableListOf(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(4f, 0f, 0f), yaw = 90f), size = h, length = 110f))
        } else {
            seatEq(h, if (leaning) 0f else 80f)
        }
        val arms = if (leaning) LimbPose.armFk(flex = 60f, abd = 20f, bend = 50f) else HANDLES
        fun leg(abd: Float) = if (band) {
            LimbPose.foot(42f, 12f + abd * 0.15f, 10f + abd * 0.4f, knee = Vec3(1f, 0f, tan((abd + 8f).toRad())))
        } else {
            fkLeg(lean, 90f, 88f, abd = abd)
        }
        val inP = seated(h, lean, leg(if (band) 4f else 4f), leg(4f), arms, if (adduction) 1f else 0.3f)
        val outP = seated(h, lean, leg(if (band) 30f else 40f), leg(if (band) 30f else 40f), arms, if (adduction) 0.3f else 1f)
        val keys = if (adduction) mapOf("out" to outP, "in" to inP) else mapOf("in" to inP, "out" to outP)
        val names = keys.keys.toList()
        val seq = liftFirst(names[0], names[1], tempo(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 1f, hold = 0.5f)))
        return spec(req, keys, seq, names[1], Camera(yaw = 70f, pitch = 12f), eq, if (adduction) setOf(ADDUCTORS) else setOf(GLUTES), emptySet())
    }

    /** Band walks done in place: a quarter squat with alternating steps out and back (lateral) or forward-out (monster). */
    private fun bandWalk(req: PatternRequest, monster: Boolean): MotionSpec {
        val p = req.params
        val narrow = 14f
        val wide = 30f
        val bend = 28f
        val arms = LimbPose.armFk(flex = 30f, abd = 10f, bend = 70f)
        fun pose(rx: Float, rz: Float, lx: Float, lz: Float, px: Float, pz: Float, rLift: Boolean, lLift: Boolean, effort: Float): Pose {
            val y = standY(narrow, 0f, bend) - 1f
            fun foot(x: Float, z: Float, lift: Boolean) = if (lift) {
                LimbPose(target = Vec3(x, 12f, z), pole = Vec3(1f, 0.2f, 0.25f), endPitch = 8f, endYaw = 12f)
            } else {
                LimbPose.foot(x, z, 12f, knee = Vec3(1f, 0f, 0.3f))
            }
            return Pose(pelvis = Vec3(px, y, pz), lean = 18f, neck = -6f, legR = foot(rx, rz, rLift), legL = foot(lx, lz, lLift), armR = arms, armL = arms, effort = effort)
        }
        val fx = if (monster) 18f else 0f
        val stand = pose(0f, narrow, 0f, narrow, -2f, 0f, false, false, 0.4f)
        val liftR = pose(fx * 0.5f, (narrow + wide) / 2f, 0f, narrow, -2f, 1f, true, false, 0.8f)
        val outR = pose(fx, wide, 0f, narrow, -2f + fx * 0.3f, 5f, false, false, 1f)
        val keys = linkedMapOf("stand" to stand, "lift" to liftR, "out" to outR)
        val one = listOf(Step("stand", 0.3f), Step("out", 0.6f, Easing.IN_OUT, listOf("lift")), Step("out", 0.2f), Step("stand", 0.6f, Easing.IN_OUT, listOf("lift")))
        val (k, s) = alternate(keys, one, setOf("stand"))
        return spec(req, k, s, "out", Camera(yaw = 60f, pitch = 10f), emptyList(), setOf(GLUTES), setOf(QUADS))
    }

    /** Tibialis raise: back against a wall, heels down, toes pulled up. */
    private fun tibialis(req: PatternRequest): MotionSpec {
        val p = req.params
        val eq = listOf(EquipmentItem("wall", EquipmentKind.WALL, Mount.Fixed(Vec3(-36f, 0f, 0f), yaw = 180f)))
        val y = standY(10f, -20f, 2f)
        val arms = LimbPose.armFk(flex = -8f, abd = 8f, bend = 6f)
        fun pose(pitch: Float, effort: Float): Pose {
            val f = LimbPose.foot(0f, 10f, 6f, pitch = pitch, knee = Vec3(1f, 0f, 0.1f))
            return Pose(pelvis = Vec3(-20f, y, 0f), lean = -10f, neck = 4f, legR = f, legL = f, armR = arms, armL = arms, effort = effort)
        }
        val keys = mapOf("down" to pose(0f, 0.3f), "up" to pose(-28f, 1f))
        val seq = liftFirst("down", "up", tempo(p, Tempo(ecc = 1.2f, pause = 0.2f, con = 0.8f, hold = 0.5f)))
        return spec(req, keys, seq, "up", Camera(yaw = 26f, pitch = 8f), eq, setOf(CALVES), emptySet())
    }

}
