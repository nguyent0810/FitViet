package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.MuscleRegion.BICEPS
import com.fitviet.app.domain.MuscleRegion.FOREARMS
import com.fitviet.app.domain.MuscleRegion.FRONT_DELTS
import com.fitviet.app.domain.MuscleRegion.MID_BACK
import com.fitviet.app.domain.MuscleRegion.REAR_DELTS
import com.fitviet.app.domain.MuscleRegion.SIDE_DELTS
import com.fitviet.app.domain.MuscleRegion.TRAPS
import com.fitviet.app.domain.MuscleRegion.TRICEPS
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Arm and shoulder isolation patterns.
 *
 * Templates for: ARM_CURL, ARM_EXTENSION, SHOULDER_ISOLATION, GRIP. Each `build` turns a [PatternRequest]
 * into a [MotionSpec]; `variantOf` picks the template variant for a catalog row (keyword rules on its
 * catalogKey / familyKey), used by [MotionDerivation] when the row has no explicit spec. Shared geometry
 * helpers: TemplateKit.kt.
 *
 * Isolation moves are single-joint rotations, so the working arm is mostly driven by FK angles
 * (flex / abd / bend / rot / pronation, see [LimbPose.armFk]) on top of a body set-up (standing,
 * bent over, seated, supine or prone on a bench at the row's incline, kneeling, hanging, plank-like
 * lean). Useful identity for FK: an arm hangs vertically when its flex equals the trunk lean, and
 * with flex 90 the abduction angle sweeps the arm horizontally (rear-delt fly, pec deck).
 */
internal object ArmPatterns {

    fun build(req: PatternRequest): MotionSpec {
        val v = req.variant
        val pos = req.position
        return when (req.pattern) {
            MovementPattern.ARM_CURL -> when (v ?: if (pos == null || pos == BodyPosition.STANDING) "curl" else null) {
                "curl", "zottman", "drag_curl", "cross_body_curl", "outward_curl", "waiter_curl", "plate_curl" -> standingCurl(req, v ?: "curl")
                "high_cable_curl" -> highCableCurl(req)
                "bayesian_curl" -> bayesianCurl(req)
                "suspension_curl" -> suspensionCurl(req)
                "preacher", "machine_curl" -> preacher(req, extension = false)
                "concentration" -> concentration(req, standing = false)
                "bent_concentration" -> concentration(req, standing = true)
                "seated_curl" -> seatedCurl(req)
                "incline_curl" -> inclineCurl(req)
                "lying_curl" -> lyingCurl(req)
                "lying_cable_curl" -> lyingCableCurl(req)
                "spider_curl" -> spiderCurl(req)
                else -> unsupported(req)
            }
            MovementPattern.ARM_EXTENSION -> when (v) {
                "pushdown" -> pushdown(req)
                "cross_body_ext" -> crossBodyExtension(req)
                "overhead_ext" -> overheadExtension(req)
                "skull_crusher", "jm_press", "tate_press", "rolling_ext" -> skullCrusher(req, v)
                "kickback" -> kickback(req)
                "kneeling_cable_ext" -> kneelingCableExtension(req)
                "machine_ext" -> preacher(req, extension = true)
                "bw_ext", "body_up" -> plankExtension(req, v)
                else -> unsupported(req)
            }
            MovementPattern.SHOULDER_ISOLATION -> when (v) {
                "lateral_raise" -> lateralRaise(req)
                "machine_lateral" -> machineLateral(req)
                "side_lateral" -> sideLying(req, rotation = false)
                "side_er" -> sideLying(req, rotation = true)
                "front_raise", "front_overhead" -> frontRaise(req, overhead = v == "front_overhead")
                "front_to_lateral" -> frontToLateral(req)
                "lu_raise" -> luRaise(req)
                "rear_delt" -> rearDelt(req)
                "reverse_fly_standing", "pull_apart", "reverse_pec_deck" -> horizontalFly(req, v)
                "y_raise" -> yRaise(req)
                "ytw" -> ytw(req)
                "snow_angel" -> snowAngel(req)
                "scaption" -> scaption(req)
                "shrug" -> shrug(req)
                "upright_row" -> uprightRow(req)
                "external_rotation", "internal_rotation" -> rotation(req, external = v == "external_rotation")
                "cuban_press" -> cubanPress(req)
                "halo" -> halo(req)
                "car_drivers" -> carDrivers(req)
                "crucifix" -> crucifix(req)
                "scap_retraction" -> scapRetraction(req)
                "incline_shoulder_raise" -> inclineShoulderRaise(req)
                else -> unsupported(req)
            }
            MovementPattern.GRIP -> when (v) {
                "wrist_curl" -> wristCurl(req)
                "pron_sup" -> pronationSupination(req)
                "deviation" -> deviation(req)
                "dead_hang" -> deadHang(req)
                "farmer_hold" -> farmerHold(req)
                "plate_pinch" -> platePinch(req)
                "finger_curl" -> fingerCurl(req)
                "wrist_roller" -> wristRoller(req)
                "plate_curl" -> standingCurl(req, "plate_curl")
                else -> unsupported(req)
            }
            else -> unsupported(req)
        }
    }

    fun variantOf(row: MotionRow): String? {
        val pos = row.position
        return when (row.pattern) {
            "ARM_CURL" -> when (pos) {
                "SEATED" -> when {
                    row.named("machine-bicep-curl") -> "machine_curl"
                    row.named("preacher") -> "preacher"
                    row.named("concentration") -> "concentration"
                    else -> "seated_curl"
                }
                "SUPINE" -> when {
                    row.key.contains("incline") -> "incline_curl"
                    row.key.contains("cable") -> "lying_cable_curl"
                    else -> "lying_curl"
                }
                "PRONE" -> "spider_curl"
                "BENT_OVER" -> "bent_concentration"
                "STANDING" -> when {
                    row.key.contains("zottman") -> "zottman"
                    row.key.contains("drag") -> "drag_curl"
                    row.key.contains("cross-body") -> "cross_body_curl"
                    row.key.contains("outward") -> "outward_curl"
                    row.key.contains("high-cable") -> "high_cable_curl"
                    row.key.contains("bayesian") -> "bayesian_curl"
                    row.key.contains("suspension") -> "suspension_curl"
                    row.key.contains("waiter") -> "waiter_curl"
                    else -> "curl"
                }
                else -> null
            }
            "ARM_EXTENSION" -> when (pos) {
                "STANDING" -> when {
                    row.key.contains("pushdown") || row.key == "single-arm-cable-triceps-extension" -> "pushdown"
                    row.key.contains("cross-body") -> "cross_body_ext"
                    row.key.contains("overhead") || row.key == "standing-dumbbell-triceps-extension" -> "overhead_ext"
                    else -> null
                }
                "LUNGE_STANCE" -> "overhead_ext"
                "SUPINE" -> when {
                    row.key.contains("jm-press") -> "jm_press"
                    row.key.contains("tate") -> "tate_press"
                    row.key.contains("rolling") -> "rolling_ext"
                    else -> "skull_crusher"
                }
                "BENT_OVER" -> "kickback"
                "SEATED" -> when {
                    row.key.contains("kickback") -> "kickback"
                    row.key.contains("machine") -> "machine_ext"
                    else -> "overhead_ext"
                }
                "KNEELING" -> "kneeling_cable_ext"
                "PLANK" -> if (row.key.contains("body-up")) "body_up" else "bw_ext"
                else -> null
            }
            "SHOULDER_ISOLATION" -> when (pos) {
                "STANDING" -> when {
                    row.key.contains("shrug") -> "shrug"
                    row.key.contains("upright") -> "upright_row"
                    row.key.contains("external-rotation") -> "external_rotation"
                    row.key.contains("internal-rotation") -> "internal_rotation"
                    row.key.contains("cuban") -> "cuban_press"
                    row.key.contains("halo") -> "halo"
                    row.key.contains("car-drivers") -> "car_drivers"
                    row.key.contains("crucifix") -> "crucifix"
                    row.key.contains("pull-apart") -> "pull_apart"
                    row.key.contains("reverse-fly") || row.key.contains("rear-delt-fly") -> "reverse_fly_standing"
                    row.key.contains("y-raise") -> "y_raise"
                    row.key.contains("scaption") -> "scaption"
                    row.key.contains("lu-raise") -> "lu_raise"
                    row.key.contains("raise-to-overhead") -> "front_overhead"
                    row.key.contains("front-to-lateral") -> "front_to_lateral"
                    row.key.contains("front") -> "front_raise"
                    row.key.contains("lateral-raise") -> "lateral_raise"
                    else -> null
                }
                "SEATED" -> when {
                    row.key.contains("machine-lateral") -> "machine_lateral"
                    row.key.contains("pec-deck") -> "reverse_pec_deck"
                    row.key.contains("rear-delt") -> "rear_delt"
                    row.key.contains("lateral") -> "lateral_raise"
                    else -> null
                }
                "BENT_OVER" -> "rear_delt"
                "PRONE" -> when {
                    row.key.contains("y-t-w") -> "ytw"
                    row.key.contains("snow-angel") -> "snow_angel"
                    row.key.contains("y-raise") -> "y_raise"
                    row.key.contains("scapular-retraction") -> "scap_retraction"
                    row.key.contains("front-raise") -> "front_raise"
                    row.key.contains("rear-delt") || row.key.contains("reverse-fl") -> "rear_delt"
                    else -> null
                }
                "SIDE_LYING" -> if (row.key.contains("rotation")) "side_er" else "side_lateral"
                "SUPINE" -> when {
                    row.key.contains("front-raise") -> "front_raise"
                    row.key.contains("shoulder-raise") -> "incline_shoulder_raise"
                    else -> null
                }
                else -> null
            }
            "GRIP" -> when {
                pos == "HANGING" -> "dead_hang"
                row.key.contains("pronation-supination") -> "pron_sup"
                row.key.contains("deviation") -> "deviation"
                row.key.contains("farmer") -> "farmer_hold"
                row.key.contains("plate-pinch") -> "plate_pinch"
                row.key.contains("finger-curl") -> "finger_curl"
                row.key.contains("reverse-plate-curl") -> "plate_curl"
                row.key.contains("wrist-roller") -> "wrist_roller"
                row.key.contains("wrist") -> "wrist_curl"
                else -> null
            }
            else -> null
        }
    }

    // ================================================================== shared set-ups

    private val SIDE = Camera(yaw = 30f, pitch = 8f)
    private val THREE_Q = Camera(yaw = 46f, pitch = 8f)
    private val FRONT = Camera(yaw = 64f, pitch = 8f)
    private val DEFAULT_TEMPO = Tempo(ecc = 2f, pause = 0.3f, con = 1f, hold = 0.4f)
    private val REST = LimbPose.armFk(flex = 3f, abd = 10f, bend = 10f)
    private const val MK_R = "mk_r"
    private const val MK_L = "mk_l"

    private class Kit(val req: PatternRequest) {
        val p = req.params
        val eq = ArrayList<EquipmentItem>()
        val side = sideOf(p)
        fun add(item: EquipmentItem) { if (eq.none { it.id == item.id }) eq += item }
    }

    /** Standing, feet planted, pelvis height solved for nearly straight knees. */
    private fun stand(p: MotionParams, lean: Float = 1f, stanceDefault: Float = 13f, pelvisX: Float = 1f): Pose {
        val stance = stanceZ(p, stanceDefault)
        val feet = LimbPose.foot(0f, stance, 8f)
        val y = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, pelvisX, 4f)
        return Pose(pelvis = Vec3(pelvisX, y, 0f), lean = lean, legR = feet, legL = feet)
    }

    /** Staggered stance (cable / band moves): left foot forward, right foot back on the ball. */
    private fun staggered(lean: Float): Pose {
        val front = LimbPose.foot(24f, 13f, 6f)
        val back = LimbPose.foot(-26f, 13f, 10f, pitch = 20f)
        val x = -lean * 0.25f
        val y = minOf(hipHeightOver(24f, Body.ANKLE_HEIGHT, 13f, x, 8f), hipHeightOver(-26f, ankleHeightAt(20f), 13f, x, 6f)) - 1f
        return Pose(pelvis = Vec3(x, y, 0f), lean = lean, neck = -lean * 0.3f, legR = back, legL = front)
    }

    /** Bent over at [lean] with soft knees, hips pushed back so the shoulders sit over the feet. */
    private fun bent(p: MotionParams, lean: Float, knee: Float = 24f): Pose {
        val stance = stanceZ(p, 14f)
        val feet = LimbPose.foot(0f, stance, 10f)
        var pose = Pose(pelvis = Vec3(-20f, 80f, 0f), lean = lean, neck = -lean * 0.3f, legR = feet, legL = feet)
        repeat(3) {
            val sk = solve(pose, emptyList())
            val mid = (sk.pelvis.x + midShoulder(sk).x) / 2f
            val x = pose.pelvis.x + (3f - mid)
            pose = pose.copy(pelvis = Vec3(x, hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, x, knee), 0f))
        }
        return pose
    }

    /** Seated across a flat bench (or a machine seat when [machine]), feet on the floor in front. */
    private fun seated(k: Kit, lean: Float = 2f, seatH: Float = 44f, machine: Boolean = false, back: Float = 0f): Pose {
        if (machine) {
            k.add(EquipmentItem("seat", EquipmentKind.MACHINE_SEAT, Mount.Fixed(Vec3(-2f, 0f, 0f)), size = seatH, angle = back))
        } else if (back > 0f) {
            k.add(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-18f, 0f, 0f)), size = seatH, angle = back))
        } else {
            k.add(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-2f, 0f, 0f), yaw = 90f), size = seatH, length = 110f))
        }
        val stance = stanceZ(k.p, 17f).coerceAtLeast(14f)
        val feet = LimbPose.foot(44f, stance, 12f, knee = Vec3(1f, 0.25f, 0.2f))
        return Pose(pelvis = Vec3(0f, seatH + 11.5f, 0f), lean = lean, neck = -lean * 0.3f, legR = feet, legL = feet)
    }

    /**
     * Lying on a bench on the back at [incline] (0 flat, + incline, − decline). Flat: the classic bench
     * press set-up; otherwise an adjustable bench whose back pad rises towards −x from the hinge.
     */
    private fun supine(k: Kit, incline: Float, benchH: Float = 44f): Pose {
        if (incline == 0f) {
            k.add(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-8f, 0f, 0f)), size = benchH, length = 122f))
            val feet = LimbPose.foot(60f, 26f, 25f, knee = Vec3(0.3f, 1f, 0.45f))
            return Pose(pelvis = Vec3(20f, benchH + 11f, 0f), lean = -90f, lumbar = -6f, neck = 8f, legR = feet, legL = feet)
        }
        k.add(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(0f, 0f, 0f)), size = benchH, angle = incline))
        val a = incline.toRad()
        // Pelvis on the seat by the hinge, spine parallel to the back pad, ~12 cm in front of it.
        val pelvis = Vec3(4f + 12f * sin(a), benchH + 11.5f, 0f)
        val legs = if (incline < 0f) {
            LimbPose(target = Vec3(48f, benchH - 10f, 12f), pole = Vec3(0.3f, 1f, 0.2f), endPitch = 20f, endYaw = 10f)
        } else {
            LimbPose.foot(56f, 24f, 20f, knee = Vec3(0.4f, 1f, 0.4f))
        }
        return Pose(pelvis = pelvis, lean = -(90f - incline), neck = 10f, legR = legs, legL = legs)
    }

    /** Chest down on a bench at [incline] (head up the pad towards +x); flat = a high flat bench. */
    private fun prone(k: Kit, incline: Float): Pose {
        if (incline <= 0f) {
            val h = 62f
            k.add(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-30f, 0f, 0f)), size = h, length = 170f))
            val legs = LimbPose(ik = false, flex = 0f, abd = 3f, bend = 4f, endPitch = 120f)
            return Pose(pelvis = Vec3(-30f, h + 11f, 0f), lean = 90f, neck = -10f, legR = legs, legL = legs)
        }
        val h = 50f
        k.add(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(0f, 0f, 0f), yaw = 180f), size = h, angle = incline))
        val a = incline.toRad()
        val dir = Vec3(cos(a), sin(a), 0f)
        val n = Vec3(-sin(a), cos(a), 0f)
        val pelvis = Vec3(0f, h, 0f) + dir * -6f + n * 14f
        val feet = LimbPose.foot(pelvis.x - 64f, 14f, 8f, pitch = 55f, knee = Vec3(1f, 0f, 0.15f))
        return Pose(pelvis = pelvis, lean = 90f - incline, neck = -12f, legR = feet, legL = feet)
    }

    /** Lying face down on the floor, toes tucked. */
    private fun proneFloor(k: Kit): Pose {
        k.add(EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(-40f, 0f, 0f)), length = 210f))
        val pelvis = Vec3(0f, 11f, 0f)
        val feet = LimbPose.foot(pelvis.x - 84f, 11f, 0f, pitch = 72f, knee = Vec3(0f, -1f, 0f))
        return Pose(pelvis = pelvis, lean = 88f, neck = -14f, legR = feet, legL = feet)
    }

    /** Kneeling upright (toes tucked), knees on the floor. */
    private fun kneel(lean: Float): Pose {
        val pitch = 75f
        val ankleY = ankleHeightAt(pitch)
        val kneeY = 5.5f
        val back = sqrt((Body.SHANK * Body.SHANK - (ankleY - kneeY) * (ankleY - kneeY)).coerceAtLeast(1f))
        val feet = LimbPose.foot(-back, 12f, 4f, pitch = pitch, knee = Vec3(1f, -0.3f, 0.1f))
        return Pose(pelvis = Vec3(0f, kneeY + Body.THIGH - 0.6f, 0f), lean = lean, neck = -lean * 0.3f, legR = feet, legL = feet)
    }

    /** Body straight from the heels, leaning back [angle]° (suspension rows / curls). */
    private fun leanBack(angle: Float): Pose {
        val a = angle.toRad()
        val ankle = Vec3(0f, Body.ANKLE_HEIGHT, 12f)
        val reach = legReach(4f)
        val pelvis = Vec3(ankle.x - sin(a) * reach, ankle.y + cos(a) * reach, 0f)
        val feet = LimbPose.foot(0f, 12f, 6f, knee = Vec3(1f, 0f, 0.1f))
        return Pose(pelvis = pelvis, lean = -angle, neck = 8f, legR = feet, legL = feet)
    }

    // ---------------------------------------------------------------- equipment helpers

    private fun Kit.markers() {
        add(EquipmentItem(MK_R, EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_R)))
        add(EquipmentItem(MK_L, EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_L)))
    }

    /** Dumbbells in the working hand(s): both, or the right only for one-arm work. */
    private fun Kit.dumbbells(rightOnly: Boolean = side == SideMode.ONE, size: Float = 0f) {
        add(EquipmentItem("db_r", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_R), size = size))
        if (!rightOnly) add(EquipmentItem("db_l", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_L), size = size))
    }

    /** A two-handed implement between the hands. */
    private fun Kit.bar(kind: EquipmentKind, size: Float = 0f, length: Float = 0f) {
        add(EquipmentItem(BAR, kind, Mount.Anchored(BodyAnchor.HANDS), size = size, length = length))
    }

    /** A cable stack at [at] facing [yaw]; handles: "bar" (stick + one cable), "rope"/"pair" (one per hand), "single" (right hand). */
    private fun Kit.cable(at: Vec3, yaw: Float, pulley: Float, handles: String) {
        add(EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(at, yaw), size = pulley))
        when (handles) {
            "bar" -> {
                add(EquipmentItem("cbar", EquipmentKind.STICK, Mount.Anchored(BodyAnchor.HANDS), length = 46f))
                add(EquipmentItem("h", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HANDS), link = "stack"))
            }
            "single" -> add(EquipmentItem("h_r", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_R), link = "stack"))
            else -> {
                add(EquipmentItem("h_r", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_R), link = "stack"))
                add(EquipmentItem("h_l", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_L), link = "stack"))
            }
        }
    }

    /** Bands from under the feet to the hands (right only when [rightOnly]). */
    private fun Kit.bandFromFeet(rightOnly: Boolean = side == SideMode.ONE) {
        markers()
        add(EquipmentItem("band_r", EquipmentKind.BAND, Mount.Anchored(BodyAnchor.FOOT_R, Vec3(4f, -6f, 0f)), link = MK_R))
        if (!rightOnly) add(EquipmentItem("band_l", EquipmentKind.BAND, Mount.Anchored(BodyAnchor.FOOT_L, Vec3(4f, -6f, 0f)), link = MK_L))
    }

    /** A band from a fixed anchor point to the hand(s). */
    private fun Kit.bandFrom(at: Vec3, rightOnly: Boolean = side == SideMode.ONE) {
        markers()
        add(EquipmentItem("band", EquipmentKind.BAND, Mount.Fixed(at), size = 1f, link = MK_R))
        if (!rightOnly) add(EquipmentItem("band2", EquipmentKind.BAND, Mount.Fixed(at), link = MK_L))
    }

    /**
     * The implement for a standing / seated free-weight move, chosen from the request: dumbbells,
     * a bar (barbell / EZ / smith / trap bar), a kettlebell or plate held in both hands, bands under
     * the feet, or a cable in front ([cableAt]).
     */
    private fun Kit.held(twoHanded: Boolean = false, cableAt: Vec3 = Vec3(70f, 0f, 0f), cableYaw: Float = 0f, pulley: Float = 18f, rope: Boolean = false) {
        when (req.implement) {
            Implement.BARBELL -> bar(EquipmentKind.BARBELL, size = 17.5f)
            Implement.EZ_BAR -> bar(EquipmentKind.EZ_BAR)
            Implement.TRAP_BAR -> bar(EquipmentKind.TRAP_BAR, size = 20f)
            Implement.SMITH_MACHINE -> bar(EquipmentKind.BARBELL, size = 17.5f)
            Implement.KETTLEBELL -> if (twoHanded || side == SideMode.BOTH && p.s("grip", "") == "narrow") {
                bar(EquipmentKind.KETTLEBELL)
            } else {
                add(EquipmentItem("kb_r", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HAND_R)))
                if (side != SideMode.ONE) add(EquipmentItem("kb_l", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HAND_L)))
            }
            Implement.PLATE -> bar(EquipmentKind.PLATE, size = 20f, length = 1f)
            Implement.DUMBBELL -> if (twoHanded) bar(EquipmentKind.DUMBBELL) else dumbbells()
            Implement.BAND -> bandFromFeet()
            Implement.CABLE -> cable(cableAt, cableYaw, pulley, if (side == SideMode.ONE) "single" else if (rope || p.s("gripType", "") == "neutral") "rope" else "bar")
            Implement.WRIST_ROLLER -> bar(EquipmentKind.STICK, length = 50f, size = 1.8f)
            else -> Unit
        }
    }

    // ---------------------------------------------------------------- spec assembly

    /**
     * A one-joint move between [start] and [end] arm drivers on top of [base]: both arms, the right
     * arm only (the left [rest]s), or alternating reps, per the request's `side`.
     */
    private fun Kit.move(
        base: Pose,
        start: LimbPose,
        end: LimbPose,
        camera: Camera,
        primary: Set<MuscleRegion>,
        secondary: Set<MuscleRegion>,
        rest: LimbPose = REST,
        baseEnd: Pose = base,
        tempo: Tempo = DEFAULT_TEMPO,
        mids: List<Pair<LimbPose, Pose?>> = emptyList(),
        sideMode: SideMode = side,
        staticEnd: Boolean = true,
    ): MotionSpec {
        fun at(b: Pose, arm: LimbPose, effort: Float): Pose = when (sideMode) {
            SideMode.BOTH -> b.arms(arm)
            SideMode.ONE -> b.copy(armR = arm, armL = rest)
            SideMode.ALTERNATE -> b.copy(armR = arm, armL = start)
        }.copy(effort = effort)
        val keys = LinkedHashMap<String, Pose>()
        keys["start"] = at(base, start, 0.3f).let { if (sideMode == SideMode.ALTERNATE) it.arms(start) else it }
        val via = mids.mapIndexed { i, (arm, b) ->
            val name = "mid$i"
            keys[name] = at(b ?: lerpPose(base, baseEnd, (i + 1f) / (mids.size + 1f)), arm, lerp(0.3f, 1f, (i + 1f) / (mids.size + 1f)))
            name
        }
        keys["end"] = at(baseEnd, end, 1f)
        val seq = liftFirst("start", "end", Tempo.from(p, tempo), viaUp = via)
        val (k2, s2) = if (sideMode == SideMode.ALTERNATE) alternate(keys, seq, shared = setOf("start")) else keys to seq
        return MotionSpec(req.id, k2, s2, if (staticEnd) "end" else "start", camera, eq.toList(), primary, secondary)
    }

    private fun lerpPose(a: Pose, b: Pose, t: Float) = a.copy(
        pelvis = lerp(a.pelvis, b.pelvis, t), lean = lerp(a.lean, b.lean, t), neck = lerp(a.neck, b.neck, t),
        scapula = lerp(a.scapula, b.scapula, t),
    )

    private fun Kit.spec(keys: Map<String, Pose>, seq: List<Step>, static: String, camera: Camera, primary: Set<MuscleRegion>, secondary: Set<MuscleRegion>) =
        MotionSpec(req.id, keys, seq, static, camera, eq.toList(), primary, secondary)

    private fun Kit.pron(default: String) = pronationOf(p, default)

    private fun abdFor(p: MotionParams, base: Float) = when (p.s("grip", "")) {
        "narrow" -> base - 4f
        "wide" -> base + 9f
        else -> base
    }

    // ================================================================== ARM_CURL

    private fun standingCurl(req: PatternRequest, v: String): MotionSpec {
        val k = Kit(req)
        val two = v == "waiter_curl" || v == "plate_curl" || req.implement in setOf(Implement.BARBELL, Implement.EZ_BAR, Implement.PLATE, Implement.SUSPENSION) ||
            (req.implement == Implement.KETTLEBELL && k.side == SideMode.BOTH)
        val rotating = k.p.s("gripType", "") == "rotating"
        val pron = when {
            v == "plate_curl" -> 180f
            v == "waiter_curl" -> 90f
            else -> k.pron("supinated")
        }
        val abd = if (two) abdFor(k.p, if (v == "waiter_curl" || req.implement == Implement.KETTLEBELL) 1f else 6f) else 9f
        k.held(twoHanded = two, cableAt = Vec3(62f, 0f, 0f), rope = req.implement == Implement.CABLE && pron == 90f)
        val base = stand(k.p)
        val startPron = if (rotating) 90f else pron
        val down = LimbPose.armFk(flex = 2f, abd = abd, bend = 6f, pronation = startPron)
        val up = when (v) {
            "drag_curl" -> LimbPose.armFk(flex = -34f, abd = abd + 4f, bend = 122f, pronation = pron)
            "cross_body_curl" -> LimbPose.armFk(flex = 18f, abd = 4f, bend = 124f, rot = 40f, pronation = 90f)
            "outward_curl" -> LimbPose.armFk(flex = 8f, abd = 32f, bend = 128f, rot = -30f, pronation = 0f)
            "waiter_curl" -> LimbPose.armFk(flex = 18f, abd = abd, bend = 128f, rot = 10f, pronation = 90f)
            else -> LimbPose.armFk(flex = 14f, abd = abd - 2f, bend = 134f, pronation = if (rotating) 0f else pron)
        }
        val primary = if (pron >= 150f) setOf(FOREARMS, BICEPS) else setOf(BICEPS)
        if (v == "zottman") {
            val supUp = LimbPose.armFk(flex = 14f, abd = abd - 2f, bend = 134f, pronation = 0f)
            val proUp = supUp.copy(endYaw = 180f)
            val proDown = down.copy(endYaw = 180f)
            val supDown = down.copy(endYaw = 0f)
            val keys = linkedMapOf(
                "bottom" to base.arms(supDown).copy(effort = 0.3f),
                "top" to base.arms(supUp).copy(effort = 1f),
                "top_turn" to base.arms(proUp).copy(effort = 0.8f),
                "bottom_turn" to base.arms(proDown).copy(effort = 0.5f),
            )
            val seq = listOf(Step("bottom", 0.3f), Step("top", 1f), Step("top_turn", 0.45f), Step("bottom_turn", 2f), Step("bottom", 0.45f))
            return k.spec(keys, seq, "top", THREE_Q, setOf(BICEPS, FOREARMS), setOf(FRONT_DELTS))
        }
        return k.move(base, down, up, if (v == "outward_curl") THREE_Q else SIDE, primary, setOf(FOREARMS, FRONT_DELTS))
    }

    private fun highCableCurl(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        k.add(EquipmentItem("stack_r", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(-4f, 0f, 104f), yaw = -90f), size = 182f))
        k.add(EquipmentItem("h_r", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_R), link = "stack_r"))
        if (k.side != SideMode.ONE) {
            k.add(EquipmentItem("stack_l", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(-4f, 0f, -104f), yaw = 90f), size = 182f))
            k.add(EquipmentItem("h_l", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_L), link = "stack_l"))
        }
        val base = stand(k.p, stanceDefault = 16f)
        val open = LimbPose.armFk(flex = 6f, abd = 84f, bend = 10f, rot = -85f, pronation = 0f)
        val curled = LimbPose.armFk(flex = 6f, abd = 84f, bend = 124f, rot = -85f, pronation = 0f)
        return k.move(base, open, curled, Camera(yaw = 80f, pitch = 6f), setOf(BICEPS), setOf(FOREARMS, SIDE_DELTS))
    }

    private fun bayesianCurl(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        k.cable(Vec3(-80f, 0f, 0f), 180f, 26f, "single")
        val base = staggered(8f)
        val down = LimbPose.armFk(flex = -28f, abd = 10f, bend = 6f, pronation = 0f)
        val up = LimbPose.armFk(flex = -14f, abd = 8f, bend = 132f, pronation = 0f)
        return k.move(base, down, up, SIDE, setOf(BICEPS), setOf(FOREARMS), sideMode = SideMode.ONE)
    }

    private fun suspensionCurl(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        k.markers()
        k.add(EquipmentItem("straps", EquipmentKind.SUSPENSION, Mount.Fixed(Vec3(150f, 235f, 0f)), link = "$MK_R,$MK_L"))
        val low = leanBack(34f)
        val high = leanBack(16f)
        val down = LimbPose.armFk(flex = 120f - 34f, abd = 10f, bend = 6f, pronation = 0f)
        val up = LimbPose.armFk(flex = 112f - 16f, abd = 10f, bend = 128f, pronation = 0f)
        return k.move(low, down, up, SIDE, setOf(BICEPS), setOf(FOREARMS, MID_BACK), baseEnd = high, sideMode = SideMode.BOTH)
    }

    /**
     * Preacher bench: seated, upper arms down the angled pad. Curls ([extension] = false) or the
     * seated triceps-extension machine (same set-up, the move reversed).
     */
    private fun preacher(req: PatternRequest, extension: Boolean): MotionSpec {
        val k = Kit(req)
        val lean = 10f
        val base = seated(k, lean = lean, seatH = 48f, machine = req.implement == Implement.MACHINE)
        val padAngle = 45f
        val upperFlex = padAngle + lean
        // Pad under the upper arm: from just below the armpit down along the arm.
        val sk = solve(base.arms(LimbPose.armFk(flex = upperFlex, abd = 10f, bend = 20f)), k.eq)
        val s = midShoulder(sk)
        val dir = Vec3(cos(padAngle.toRad()), -sin(padAngle.toRad()), 0f)
        val n = Vec3(sin(padAngle.toRad()), cos(padAngle.toRad()), 0f)
        val top = s - n * 12f + dir * 3f
        val hinge = top + dir * 32f
        // Set a little towards the far side so the near arm draws over the pad.
        k.add(EquipmentItem("pad", EquipmentKind.BENCH, Mount.Fixed(Vec3(hinge.x, 0f, -9f)), size = hinge.y, angle = padAngle, length = 34f))
        val pron = k.pron(if (extension) "neutral" else "supinated")
        val rotating = k.p.s("gripType", "") == "rotating"
        val two = req.implement in setOf(Implement.EZ_BAR, Implement.BARBELL, Implement.CABLE, Implement.MACHINE)
        when (req.implement) {
            Implement.CABLE -> k.cable(Vec3(hinge.x + 60f, 0f, 0f), 0f, 30f, "bar")
            Implement.MACHINE -> {
                k.add(EquipmentItem("pivot", EquipmentKind.MARKER, Mount.Fixed(Vec3(s.x + 29f * dir.x, s.y + 29f * dir.y, 0f))))
                k.add(EquipmentItem("lever", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.HANDS), size = 2.2f, length = 40f, link = "pivot"))
                k.add(EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(hinge.x + 75f, 0f, 0f)), size = 150f))
            }
            else -> k.held(twoHanded = two && req.implement != Implement.DUMBBELL)
        }
        val abd = if (two) 4f else 10f
        val straight = LimbPose.armFk(flex = upperFlex, abd = abd, bend = 12f, pronation = if (rotating) 90f else pron)
        val bent = LimbPose.armFk(flex = upperFlex, abd = abd, bend = if (extension) 118f else 128f, pronation = if (rotating) 0f else pron)
        return if (extension) {
            k.move(base, bent, straight, SIDE, setOf(TRICEPS), setOf(FOREARMS))
        } else {
            k.move(base, straight, bent, SIDE, setOf(BICEPS), setOf(FOREARMS))
        }
    }

    private fun concentration(req: PatternRequest, standing: Boolean): MotionSpec {
        val k = Kit(req)
        val lean = if (standing) 58f else 36f
        val base = if (standing) bent(k.p, lean, knee = 30f) else seated(k, lean = lean).let { b ->
            val wide = LimbPose.foot(40f, 30f, 25f, knee = Vec3(1f, 0.2f, 0.6f))
            b.copy(legR = wide, legL = wide)
        }
        val bilateral = k.side == SideMode.BOTH && req.implement == Implement.BARBELL
        if (bilateral) k.bar(EquipmentKind.BARBELL, size = 15f) else k.dumbbells(rightOnly = true)
        // The free hand rests on its knee.
        val knee = solve(base, emptyList()).limb(Limb.LEG_L).mid
        val brace = LimbPose.hand(Vec3(knee.x + 3f, knee.y + 6f, -knee.z), elbow = Vec3(-0.6f, -0.4f, 1f))
        val down = LimbPose.armFk(flex = lean + 2f, abd = if (bilateral) 0f else -6f, bend = 8f, pronation = 0f)
        val up = LimbPose.armFk(flex = lean + 6f, abd = if (bilateral) 0f else -8f, bend = 132f, pronation = 0f)
        return k.move(base, down, up, SIDE, setOf(BICEPS), setOf(FOREARMS), rest = brace, sideMode = if (bilateral) SideMode.BOTH else SideMode.ONE)
    }

    private fun seatedCurl(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = seated(k, lean = 2f)
        k.held()
        val rotating = k.p.s("gripType", "") == "rotating"
        val pron = k.pron("supinated")
        val down = LimbPose.armFk(flex = 0f, abd = 14f, bend = 6f, pronation = if (rotating) 90f else pron)
        val up = LimbPose.armFk(flex = 14f, abd = 10f, bend = 134f, pronation = if (rotating) 0f else pron)
        return k.move(base, down, up, SIDE, setOf(BICEPS), setOf(FOREARMS))
    }

    private fun inclineCurl(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val incline = k.p.f("incline", 45f).takeIf { it > 0f } ?: 45f
        val base = supine(k, incline)
        k.dumbbells()
        val inner = req.id.contains("inner")
        val pron = k.pron("supinated")
        val rotating = k.p.s("gripType", "") == "rotating"
        val hang = -(90f - incline)
        val abd = if (inner) 30f else 12f
        val rot = if (inner) -20f else 0f
        val down = LimbPose.armFk(flex = hang, abd = abd, bend = 6f, rot = rot, pronation = if (rotating) 90f else pron)
        val up = LimbPose.armFk(flex = hang, abd = abd, bend = 132f, rot = rot, pronation = if (rotating) 0f else pron)
        return k.move(base, down, up, Camera(yaw = 26f, pitch = 12f), setOf(BICEPS), setOf(FOREARMS))
    }

    private fun lyingCurl(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        // A high bench so the arms hang free; feet up on the bench's end.
        val feet = LimbPose(target = Vec3(48f, 60f + Body.ANKLE_HEIGHT, 15f), pole = Vec3(0.3f, 1f, 0.3f), endYaw = 10f)
        val base = supine(k, 0f, benchH = 60f).copy(legR = feet, legL = feet)
        k.dumbbells()
        val rotating = k.p.s("gripType", "") == "rotating"
        val down = LimbPose.armFk(flex = -55f, abd = 42f, bend = 6f, pronation = if (rotating) 90f else 0f)
        val up = LimbPose.armFk(flex = -55f, abd = 42f, bend = 128f, pronation = 0f)
        return k.move(base, down, up, Camera(yaw = 30f, pitch = 16f), setOf(BICEPS), setOf(FOREARMS))
    }

    private fun lyingCableCurl(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        return if (req.has(Implement.BENCH)) {
            // Lying on a bench, head towards a high pulley; upper arms point at it, curl to the forehead.
            val base = supine(k, 0f)
            k.cable(Vec3(-110f, 0f, 0f), 180f, 150f, "bar")
            val open = LimbPose.armFk(flex = 140f, abd = 6f, bend = 8f, pronation = 0f)
            val curled = LimbPose.armFk(flex = 140f, abd = 6f, bend = 126f, pronation = 0f)
            k.move(base, open, curled, Camera(yaw = 30f, pitch = 16f), setOf(BICEPS), setOf(FOREARMS))
        } else {
            // On the floor, feet towards a low pulley, upper arms on the floor by the sides.
            k.add(EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(-20f, 0f, 0f)), length = 200f))
            val feet = LimbPose.foot(52f, 14f, 10f, knee = Vec3(0.3f, 1f, 0.2f))
            val base = Pose(pelvis = Vec3(0f, 11f, 0f), lean = -88f, neck = 18f, legR = feet, legL = feet)
            k.cable(Vec3(150f, 0f, 0f), 0f, 16f, "bar")
            val open = LimbPose.armFk(flex = 8f, abd = 8f, bend = 6f, pronation = 0f)
            val curled = LimbPose.armFk(flex = 8f, abd = 8f, bend = 132f, pronation = 0f)
            k.move(base, open, curled, Camera(yaw = 24f, pitch = 18f), setOf(BICEPS), setOf(FOREARMS))
        }
    }

    private fun spiderCurl(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val incline = k.p.f("incline", 45f).takeIf { it > 0f } ?: 45f
        val base = prone(k, incline)
        val two = req.implement != Implement.DUMBBELL
        k.held(twoHanded = two)
        val hang = 90f - incline
        val abd = if (two) 4f else 10f
        val down = LimbPose.armFk(flex = hang, abd = abd, bend = 6f, pronation = 0f)
        val up = LimbPose.armFk(flex = hang, abd = abd, bend = 134f, pronation = 0f)
        return k.move(base, down, up, SIDE, setOf(BICEPS), setOf(FOREARMS))
    }

    // ================================================================== ARM_EXTENSION

    private fun pushdown(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val lean = 12f
        val base = stand(k.p, lean = lean, pelvisX = -2f).copy(neck = -6f)
        val pron = k.pron("pronated")
        val rope = pron == 90f && k.side != SideMode.ONE && req.id.contains("rope")
        if (req.implement == Implement.BAND) {
            k.bandFrom(Vec3(56f, 196f, 0f))
        } else {
            k.cable(Vec3(62f, 0f, 0f), 0f, 200f, if (k.side == SideMode.ONE) "single" else if (rope) "rope" else "bar")
        }
        val abd = if (rope) 6f else 3f
        val top = LimbPose.armFk(flex = lean + 4f, abd = abd, bend = 102f, pronation = pron)
        val bottom = LimbPose.armFk(flex = lean + 2f, abd = if (rope) 14f else abd, bend = 6f, pronation = pron)
        return k.move(base, top, bottom, SIDE, setOf(TRICEPS), setOf(FOREARMS))
    }

    private fun crossBodyExtension(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        k.add(EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(10f, 0f, -96f), yaw = 90f), size = 180f))
        k.add(EquipmentItem("h_r", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_R), link = "stack"))
        val start = LimbPose.armFk(flex = 70f, abd = -6f, bend = 120f, rot = 60f, pronation = 180f)
        val end = LimbPose.armFk(flex = 70f, abd = 30f, bend = 6f, rot = 60f, pronation = 180f)
        return k.move(base, start, end, FRONT, setOf(TRICEPS), setOf(REAR_DELTS), sideMode = SideMode.ONE)
    }

    private fun overheadExtension(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val seatedPos = req.position == BodyPosition.SEATED
        val cableBehind = req.implement == Implement.CABLE
        val lean = when {
            cableBehind -> 26f
            else -> 0f
        }
        val base = when {
            seatedPos -> seated(k, lean = -2f, back = 84f).let { it.copy(pelvis = it.pelvis + Vec3(-4f, 0f, 0f)) }
            cableBehind || req.position == BodyPosition.LUNGE_STANCE || k.p.s("stance", "") == "staggered" -> staggered(lean)
            else -> stand(k.p)
        }
        val two = k.side == SideMode.BOTH && req.implement in setOf(Implement.DUMBBELL, Implement.KETTLEBELL)
        when (req.implement) {
            Implement.CABLE -> k.cable(Vec3(-70f, 0f, 0f), 180f, 60f, if (k.side == SideMode.ONE) "single" else if (k.pron("pronated") == 90f) "rope" else "bar")
            Implement.BAND -> {
                k.markers()
                k.add(EquipmentItem("band", EquipmentKind.BAND, Mount.Anchored(BodyAnchor.FOOT_R, Vec3(2f, -6f, 0f)), link = MK_R))
                if (k.side != SideMode.ONE) k.add(EquipmentItem("band2", EquipmentKind.BAND, Mount.Anchored(BodyAnchor.FOOT_R, Vec3(2f, -6f, 0f)), link = MK_L))
            }
            else -> k.held(twoHanded = two)
        }
        val pron = k.pron("neutral")
        val flex = if (cableBehind) 174f else 166f
        val abd = if (two || req.implement in setOf(Implement.BARBELL, Implement.EZ_BAR)) 4f else 9f
        val bentArm = LimbPose.armFk(flex = flex, abd = abd, bend = 138f, pronation = pron)
        val straight = LimbPose.armFk(flex = flex, abd = abd, bend = 8f, pronation = pron)
        val rest = LimbPose.armFk(flex = 10f, abd = 22f, bend = 80f, rot = 60f)
        return k.move(base, bentArm, straight, SIDE, setOf(TRICEPS), setOf(FOREARMS), rest = rest)
    }

    private fun skullCrusher(req: PatternRequest, v: String): MotionSpec {
        val k = Kit(req)
        val incline = k.p.f("incline", 0f)
        val base = supine(k, incline)
        val dumbbells = req.implement == Implement.DUMBBELL
        when (req.implement) {
            Implement.CABLE -> k.cable(Vec3(-100f, 0f, 0f), 180f, 30f, "bar")
            Implement.BAND -> k.bandFrom(Vec3(-70f, 4f, 0f))
            else -> k.held()
        }
        val up = 90f + incline
        val pron = k.pron(if (dumbbells) "neutral" else "pronated")
        val abd = if (dumbbells) 8f else 3f
        val (start, end) = when (v) {
            "jm_press" -> LimbPose.armFk(flex = up, abd = abd, bend = 6f, pronation = pron) to LimbPose.armFk(flex = up - 34f, abd = abd, bend = 116f, pronation = pron)
            "tate_press" -> LimbPose.armFk(flex = up, abd = 12f, bend = 6f, pronation = 180f) to LimbPose.armFk(flex = up, abd = 12f, bend = 112f, rot = 82f, pronation = 180f)
            "rolling_ext" -> LimbPose.armFk(flex = up, abd = abd, bend = 6f, pronation = pron) to LimbPose.armFk(flex = up + 42f, abd = abd + 4f, bend = 128f, pronation = pron)
            else -> {
                val behind = req.id.contains("behind-the-head")
                LimbPose.armFk(flex = up + 8f, abd = abd, bend = 6f, pronation = pron) to
                    LimbPose.armFk(flex = up + if (behind) 30f else 14f, abd = abd, bend = if (behind) 140f else 120f, pronation = pron)
            }
        }
        // Eccentric first: start extended, lower to the forehead.
        val keys = linkedMapOf<String, Pose>()
        val one = k.side == SideMode.ONE
        keys["top"] = (if (one) base.copy(armR = start, armL = REST_SUPINE) else base.arms(start)).copy(effort = 0.3f)
        keys["bottom"] = (if (one) base.copy(armR = end, armL = REST_SUPINE) else base.arms(end)).copy(effort = 1f)
        return k.spec(keys, lowerFirst("top", "bottom", Tempo.from(k.p, DEFAULT_TEMPO)), "bottom", Camera(yaw = -30f, pitch = 20f), setOf(TRICEPS), setOf(FOREARMS))
    }

    private val REST_SUPINE = LimbPose.armFk(flex = 0f, abd = 18f, bend = 10f)

    private fun kickback(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val seatedPos = req.position == BodyPosition.SEATED
        val supported = req.has(Implement.BENCH) && !seatedPos
        val lean = when {
            seatedPos -> 48f
            supported -> 72f
            else -> 66f
        }
        var base = if (seatedPos) seated(k, lean = lean) else bent(k.p, lean, knee = 26f)
        val rest = if (supported) LimbPose.armFk(flex = lean - 2f, abd = 8f, bend = 6f) else REST
        if (supported) {
            val sk = solve(base.copy(armL = rest), emptyList())
            val hand = sk.limb(Limb.ARM_L).end
            k.add(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(hand.x - 30f, 0f, -12f)), size = (hand.y - 3.5f).coerceIn(30f, 70f), length = 110f))
        }
        when (req.implement) {
            Implement.CABLE -> k.cable(Vec3(80f, 0f, 0f), 0f, 22f, "single")
            Implement.BAND -> k.bandFromFeet(rightOnly = true)
            else -> k.dumbbells()
        }
        val pron = k.pron("neutral")
        val flex = -16f
        val start = LimbPose.armFk(flex = flex, abd = 6f, bend = lean - flex - 4f, pronation = pron)
        val end = LimbPose.armFk(flex = flex, abd = 6f, bend = 4f, pronation = pron)
        base = base.copy(neck = -lean * 0.35f)
        return k.move(base, start, end, SIDE, setOf(TRICEPS), setOf(REAR_DELTS), rest = rest)
    }

    private fun kneelingCableExtension(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val lean = 52f
        val base = kneel(lean)
        k.cable(Vec3(-80f, 0f, 0f), 180f, 40f, "bar")
        val bentArm = LimbPose.armFk(flex = 168f, abd = 4f, bend = 132f, pronation = k.pron("pronated"))
        val straight = LimbPose.armFk(flex = 168f, abd = 4f, bend = 8f, pronation = k.pron("pronated"))
        val sk = solve(base.arms(bentArm), emptyList())
        val elbow = sk.limb(Limb.ARM_R).mid
        k.add(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(elbow.x + 8f, 0f, 0f), yaw = 90f), size = (elbow.y - 6f).coerceIn(30f, 80f), length = 100f))
        return k.move(base, bentArm, straight, SIDE, setOf(TRICEPS), setOf(LATS_OR_TRAPS))
    }

    private val LATS_OR_TRAPS = MuscleRegion.LATS

    /**
     * Inclined body on straight legs (toes down), hands fixed on a bar / straps / the floor; the
     * elbows bend as the body lowers. [v] "body_up" = forearm plank to straight arms on the floor.
     */
    private fun plankExtension(req: PatternRequest, v: String): MotionSpec {
        val k = Kit(req)
        val floor = v == "body_up"
        val hand = if (floor) Vec3(8f, 4.5f, 14f) else Vec3(0f, 96f, 11f)
        val footPitch = 70f
        val ankle = Vec3(if (floor) -122f else -118f, ankleHeightAt(footPitch), 11f)
        when {
            floor -> k.add(EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(-50f, 0f, 0f)), length = 200f))
            req.implement == Implement.SUSPENSION -> {
                k.markers()
                k.add(EquipmentItem("straps", EquipmentKind.SUSPENSION, Mount.Fixed(Vec3(70f, 235f, 0f)), link = "$MK_R,$MK_L"))
            }
            else -> {
                k.add(EquipmentItem("rack", EquipmentKind.RACK, Mount.Fixed(Vec3(6f, 0f, 0f)), size = hand.y - 3f))
                k.add(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Fixed(Vec3(hand.x, hand.y, 0f)), size = 0.1f))
            }
        }
        val arm = LimbPose.hand(Vec3(hand.x, hand.y, hand.z), elbow = if (floor) Vec3(0.6f, -1f, 0.25f) else Vec3(1f, -0.4f, 0.15f))
        val shoulderAlong = Body.LUMBAR + Body.SHOULDER_IN_CHEST.y
        fun bodyAt(theta: Float): Pose {
            val t = theta.toRad()
            val dir = Vec3(cos(t), sin(t), 0f)
            val reach = legReach(2f)
            val pelvis = Vec3(ankle.x, ankle.y, 0f) + dir * reach
            val feet = LimbPose.foot(ankle.x, ankle.z, 0f, pitch = footPitch, knee = Vec3(0f, -1f, 0f))
            return Pose(pelvis = pelvis, lean = 90f - theta, neck = -8f, legR = feet, legL = feet, armR = arm, armL = arm)
        }
        fun dist(theta: Float): Float {
            val sk = solve(bodyAt(theta).copy(armR = REST, armL = REST), emptyList())
            return midShoulder(sk).distanceTo(Vec3(hand.x, hand.y, 0f))
        }
        fun thetaFor(d: Float): Float {
            // Distance grows with the body angle over this range (shoulders rise past the hands).
            var lo = if (floor) 2f else 20f; var hi = if (floor) 40f else 70f
            repeat(26) {
                val mid = (lo + hi) / 2f
                if (dist(mid) < d) lo = mid else hi = mid
            }
            return (lo + hi) / 2f
        }
        val straightD = Body.ARM_REACH - 2f
        val bentD = if (floor) 40f else 31f
        val top = bodyAt(thetaFor(straightD)).copy(effort = 0.4f)
        val bottom = bodyAt(thetaFor(bentD)).copy(effort = 1f)
        val keys = linkedMapOf("top" to top, "bottom" to bottom)
        return k.spec(keys, lowerFirst("top", "bottom", Tempo.from(k.p, DEFAULT_TEMPO)), "bottom", Camera(yaw = 24f, pitch = 10f), setOf(TRICEPS), setOf(MuscleRegion.ABS, FRONT_DELTS))
    }

    // ================================================================== SHOULDER_ISOLATION

    private fun lateralRaise(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val seatedPos = req.position == BodyPosition.SEATED
        val leaning = req.id.contains("leaning")
        var base = if (seatedPos) seated(k, lean = 3f) else stand(k.p)
        if (leaning) base = base.copy(sideBend = -9f)
        when (req.implement) {
            Implement.CABLE -> {
                val behind = req.id.contains("behind")
                k.add(EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(if (behind) -40f else 0f, 0f, -90f), yaw = 90f), size = 16f))
                k.add(EquipmentItem("h_r", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_R), link = "stack"))
            }
            Implement.BAND -> k.bandFromFeet()
            else -> k.dumbbells()
        }
        val one = k.side == SideMode.ONE
        val rest = if (leaning) LimbPose.armFk(flex = 10f, abd = 42f, bend = 6f) else REST
        val down = LimbPose.armFk(flex = if (req.implement == Implement.CABLE) 14f else 6f, abd = if (one && req.implement == Implement.CABLE) -8f else 8f, bend = 14f, pronation = 90f)
        val up = LimbPose.armFk(flex = 12f, abd = 84f, bend = 18f, pronation = 130f)
        return k.move(base, down, up, FRONT, setOf(SIDE_DELTS), setOf(TRAPS, FRONT_DELTS), rest = rest)
    }

    private fun machineLateral(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = seated(k, lean = 0f, seatH = 46f, machine = true, back = 0f)
        k.add(EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(-34f, 0f, 0f)), size = 170f))
        for ((id, a, mk) in listOf(Triple("pad_r", BodyAnchor.HAND_R, "pv_r"), Triple("pad_l", BodyAnchor.HAND_L, "pv_l"))) {
            val zs = if (a == BodyAnchor.HAND_R) 1f else -1f
            k.add(EquipmentItem(mk, EquipmentKind.MARKER, Mount.Fixed(Vec3(-8f, 116f, 6f * zs))))
            k.add(EquipmentItem(id, EquipmentKind.MACHINE_PAD, Mount.Anchored(a, Vec3(0f, -14f, 0f)), angle = 90f, link = mk))
        }
        val down = LimbPose.armFk(flex = 8f, abd = 12f, bend = 90f, rot = 80f, pronation = 90f)
        val up = LimbPose.armFk(flex = 8f, abd = 84f, bend = 90f, rot = 80f, pronation = 90f)
        return k.move(base, down, up, FRONT, setOf(SIDE_DELTS), setOf(TRAPS), sideMode = SideMode.BOTH)
    }

    /**
     * Side-lying on a bench (roll 90: right side up, facing the camera): the top (right) arm works — a lateral
     * raise from the hip to vertical, or an external rotation with the elbow on the hip.
     */
    private fun sideLying(req: PatternRequest, rotation: Boolean): MotionSpec {
        val k = Kit(req)
        val incline = k.p.f("incline", 0f).coerceIn(0f, 45f)
        val h = 44f
        k.add(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-20f, 0f, 0f)), size = h, length = 140f))
        k.add(EquipmentItem("db_r", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_R)))
        // Feet point the way the body faces (+z, towards the camera): endYaw is mirrored per side.
        val legs = LimbPose(ik = false, flex = 18f, abd = 0f, bend = 30f, endPitch = 0f, endYaw = 90f)
        val base = Pose(
            pelvis = Vec3(-30f, h + 17f, 0f), lean = 90f - incline * 0.5f, roll = 90f, neck = -4f,
            legR = legs.copy(abd = -4f), legL = legs.copy(endYaw = -90f), armL = LimbPose.armFk(flex = 150f, abd = 0f, bend = 120f),
        )
        val (start, end) = if (rotation) {
            LimbPose.armFk(flex = 0f, abd = 8f, bend = 90f, rot = 70f, pronation = 90f) to LimbPose.armFk(flex = 0f, abd = 8f, bend = 90f, rot = -40f, pronation = 90f)
        } else {
            LimbPose.armFk(flex = 4f, abd = 6f, bend = 10f, pronation = 90f) to LimbPose.armFk(flex = 4f, abd = 82f, bend = 12f, pronation = 120f)
        }
        val keys = linkedMapOf("start" to base.copy(armR = start, effort = 0.3f), "end" to base.copy(armR = end, effort = 1f))
        return k.spec(keys, liftFirst("start", "end", Tempo.from(k.p, DEFAULT_TEMPO)), "end", Camera(yaw = 14f, pitch = 22f),
            if (rotation) setOf(REAR_DELTS) else setOf(SIDE_DELTS), setOf(TRAPS))
    }

    private fun frontRaise(req: PatternRequest, overhead: Boolean): MotionSpec {
        val k = Kit(req)
        val pos = req.position
        val (base, hang) = when (pos) {
            BodyPosition.PRONE -> prone(k, k.p.f("incline", 45f).takeIf { it > 0f } ?: 45f).let { it to it.lean }
            BodyPosition.SUPINE -> supine(k, k.p.f("incline", 45f).takeIf { it > 0f } ?: 45f).let { it to it.lean }
            else -> stand(k.p) to 1f
        }
        val two = req.implement in setOf(Implement.BARBELL, Implement.EZ_BAR, Implement.PLATE) || req.id.contains("single-dumbbell")
        when (req.implement) {
            Implement.CABLE -> k.cable(Vec3(-60f, 0f, 0f), 180f, 14f, if (k.side == SideMode.ONE) "single" else "rope")
            else -> k.held(twoHanded = two)
        }
        val pron = when {
            req.implement == Implement.PLATE -> 90f
            req.id.contains("single-dumbbell") -> 90f
            else -> k.pron("pronated")
        }
        val abd = if (two) 1f else 7f
        val down = LimbPose.armFk(flex = hang + 3f, abd = abd, bend = 10f, pronation = pron)
        val topFlex = when {
            overhead -> 168f
            pos == BodyPosition.PRONE -> 168f
            pos == BodyPosition.SUPINE -> 110f
            else -> 92f
        }
        val up = LimbPose.armFk(flex = topFlex, abd = abd, bend = 10f, pronation = pron)
        return k.move(base, down, up, if (two) THREE_Q else SIDE, setOf(FRONT_DELTS), setOf(SIDE_DELTS, TRAPS))
    }

    private fun frontToLateral(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        k.dumbbells()
        val down = LimbPose.armFk(flex = 4f, abd = 8f, bend = 10f, pronation = 180f)
        val front = LimbPose.armFk(flex = 90f, abd = 6f, bend = 10f, pronation = 180f)
        val side = LimbPose.armFk(flex = 90f, abd = 88f, bend = 12f, pronation = 180f)
        val sideDown = LimbPose.armFk(flex = 6f, abd = 60f, bend = 12f, pronation = 150f)
        val keys = linkedMapOf(
            "down" to base.arms(down).copy(effort = 0.3f),
            "front" to base.arms(front).copy(effort = 0.9f),
            "side" to base.arms(side).copy(effort = 1f),
            "side_down" to base.arms(sideDown).copy(effort = 0.6f),
        )
        val seq = listOf(Step("down", 0.3f), Step("front", 1f), Step("side", 0.9f), Step("side", 0.3f), Step("side_down", 0.9f), Step("down", 0.9f))
        return k.spec(keys, seq, "side", THREE_Q, setOf(FRONT_DELTS, SIDE_DELTS), setOf(TRAPS))
    }

    private fun luRaise(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        k.dumbbells()
        val down = LimbPose.armFk(flex = 6f, abd = 8f, bend = 10f, pronation = 180f)
        val side = LimbPose.armFk(flex = 10f, abd = 86f, bend = 10f, pronation = 180f)
        val top = LimbPose.armFk(flex = 160f, abd = 28f, bend = 8f, pronation = 160f)
        return k.move(base, down, top, FRONT, setOf(SIDE_DELTS, FRONT_DELTS), setOf(TRAPS), mids = listOf(side to null))
    }

    private fun rearDelt(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = when (req.position) {
            BodyPosition.PRONE -> prone(k, k.p.f("incline", 0f))
            BodyPosition.SEATED -> seated(k, lean = 46f)
            else -> bent(k.p, 66f)
        }
        val hang = base.lean
        when (req.implement) {
            Implement.CABLE -> {
                k.add(EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(0f, 0f, -90f), yaw = 90f), size = 16f))
                k.add(EquipmentItem("h_r", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_R), link = "stack"))
            }
            else -> k.dumbbells()
        }
        val down = LimbPose.armFk(flex = hang, abd = if (req.implement == Implement.CABLE) -10f else 6f, bend = 16f, pronation = 90f)
        val up = LimbPose.armFk(flex = hang, abd = 80f, bend = 18f, pronation = 90f)
        return k.move(base, down, up, Camera(yaw = 56f, pitch = 14f), setOf(REAR_DELTS), setOf(MID_BACK, TRAPS))
    }

    /** Horizontal abduction from the front: cable crossover rear-delt fly, band pull-apart / reverse fly, reverse pec deck, suspension reverse fly. */
    private fun horizontalFly(req: PatternRequest, v: String): MotionSpec {
        val k = Kit(req)
        var base: Pose
        var baseEnd: Pose? = null
        var flex = 90f
        when {
            v == "reverse_pec_deck" -> {
                base = seated(k, lean = -4f, seatH = 46f, machine = true)
                k.add(EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(54f, 0f, 0f)), size = 190f))
                for ((id, a, mk) in listOf(Triple("pad_r", BodyAnchor.HAND_R, "pv_r"), Triple("pad_l", BodyAnchor.HAND_L, "pv_l"))) {
                    val zs = if (a == BodyAnchor.HAND_R) 1f else -1f
                    k.add(EquipmentItem(mk, EquipmentKind.MARKER, Mount.Fixed(Vec3(20f, 170f, 8f * zs))))
                    k.add(EquipmentItem(id, EquipmentKind.MACHINE_PAD, Mount.Anchored(a), angle = 90f, link = mk))
                }
            }
            req.implement == Implement.SUSPENSION -> {
                k.markers()
                k.add(EquipmentItem("straps", EquipmentKind.SUSPENSION, Mount.Fixed(Vec3(150f, 235f, 0f)), link = "$MK_R,$MK_L"))
                base = leanBack(30f)
                baseEnd = leanBack(14f)
                flex = 90f + 22f
            }
            req.implement == Implement.CABLE -> {
                base = stand(k.p, stanceDefault = 15f)
                k.add(EquipmentItem("stack_r", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(40f, 0f, 104f), yaw = -90f), size = 150f))
                k.add(EquipmentItem("stack_l", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(40f, 0f, -104f), yaw = 90f), size = 150f))
                // Crossed: the right hand holds the left stack's cable.
                k.add(EquipmentItem("h_r", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_R), link = "stack_l"))
                k.add(EquipmentItem("h_l", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_L), link = "stack_r"))
            }
            else -> {
                base = stand(k.p)
                k.markers()
                k.add(EquipmentItem("band", EquipmentKind.BAND, Mount.Anchored(BodyAnchor.HAND_R), link = MK_L))
            }
        }
        val pron = if (v == "reverse_pec_deck" || req.implement == Implement.SUSPENSION) 90f else k.pron("pronated")
        val start = LimbPose.armFk(flex = flex, abd = if (req.implement == Implement.CABLE) -12f else 4f, bend = 10f, pronation = pron)
        val end = LimbPose.armFk(flex = flex, abd = 86f, bend = 12f, pronation = pron)
        // The pec deck faces its machine: watch from behind so the tower doesn't hide the body.
        val cam = if (v == "reverse_pec_deck") Camera(yaw = -128f, pitch = 14f) else Camera(yaw = 70f, pitch = 14f)
        return k.move(base, start, end, cam, setOf(REAR_DELTS), setOf(MID_BACK, TRAPS), baseEnd = baseEnd ?: base, sideMode = SideMode.BOTH)
    }

    private fun yRaise(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        var baseEnd: Pose? = null
        val base: Pose
        val hang: Float
        when (req.position) {
            BodyPosition.PRONE -> { base = prone(k, k.p.f("incline", 30f).takeIf { it > 0f } ?: 30f); hang = base.lean; k.dumbbells() }
            else -> when (req.implement) {
                Implement.SUSPENSION -> {
                    k.markers()
                    k.add(EquipmentItem("straps", EquipmentKind.SUSPENSION, Mount.Fixed(Vec3(150f, 235f, 0f)), link = "$MK_R,$MK_L"))
                    base = leanBack(30f); baseEnd = leanBack(14f); hang = 90f + 22f
                }
                else -> {
                    base = stand(k.p, stanceDefault = 15f); hang = 8f
                    k.add(EquipmentItem("stack_r", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(10f, 0f, 100f), yaw = -90f), size = 16f))
                    k.add(EquipmentItem("stack_l", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(10f, 0f, -100f), yaw = 90f), size = 16f))
                    k.add(EquipmentItem("h_r", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_R), link = "stack_l"))
                    k.add(EquipmentItem("h_l", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_L), link = "stack_r"))
                }
            }
        }
        val start = LimbPose.armFk(flex = hang, abd = if (req.implement == Implement.CABLE) -10f else 6f, bend = 10f, pronation = 90f)
        val end = LimbPose.armFk(flex = 150f, abd = 40f, bend = 8f, pronation = 60f)
        return k.move(base, start, end, Camera(yaw = 56f, pitch = 12f), setOf(SIDE_DELTS, TRAPS), setOf(REAR_DELTS, MID_BACK), baseEnd = baseEnd ?: base, sideMode = SideMode.BOTH)
    }

    private fun ytw(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = proneFloor(k)
        val rest = LimbPose.armFk(flex = 150f, abd = 50f, bend = 20f)
        val y = LimbPose.armFk(flex = 160f, abd = 44f, bend = 6f, pronation = 60f)
        val t = LimbPose.armFk(flex = 90f, abd = 96f, bend = 6f, pronation = 90f)
        val w = LimbPose.armFk(flex = 35f, abd = 82f, bend = 92f, rot = -40f, pronation = 90f)
        val keys = linkedMapOf(
            "rest" to base.arms(rest).copy(effort = 0.2f),
            "y" to base.arms(y).copy(effort = 1f, neck = -20f),
            "t" to base.arms(t).copy(effort = 1f, neck = -20f),
            "w" to base.arms(w).copy(effort = 1f, neck = -20f),
        )
        val seq = listOf(Step("rest", 0.4f), Step("y", 0.9f), Step("y", 0.5f), Step("t", 0.9f), Step("t", 0.5f), Step("w", 0.9f), Step("w", 0.5f), Step("rest", 0.9f))
        return k.spec(keys, seq, "t", Camera(yaw = 40f, pitch = 26f), setOf(REAR_DELTS, MID_BACK, TRAPS), setOf(MuscleRegion.LOWER_BACK))
    }

    private fun snowAngel(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = proneFloor(k).copy(neck = -18f)
        val sides = LimbPose.armFk(flex = 0f, abd = 14f, bend = 6f, pronation = 180f)
        val mid = LimbPose.armFk(flex = 90f, abd = 98f, bend = 8f, pronation = 120f)
        val over = LimbPose.armFk(flex = 166f, abd = 30f, bend = 8f, pronation = 60f)
        val keys = linkedMapOf("sides" to base.arms(sides).copy(effort = 0.5f), "mid" to base.arms(mid).copy(effort = 1f), "over" to base.arms(over).copy(effort = 0.8f))
        val seq = listOf(Step("sides", 0.4f), Step("over", 2f, Easing.IN_OUT, listOf("mid")), Step("over", 0.3f), Step("sides", 2f, Easing.IN_OUT, listOf("mid")))
        return k.spec(keys, seq, "mid", Camera(yaw = 40f, pitch = 28f), setOf(REAR_DELTS, MID_BACK, TRAPS), setOf(MuscleRegion.LOWER_BACK))
    }

    private fun scaption(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        k.dumbbells()
        val down = LimbPose.armFk(flex = 8f, abd = 10f, bend = 10f, pronation = 60f)
        val up = LimbPose.armFk(flex = 72f, abd = 60f, bend = 10f, pronation = 40f)
        return k.move(base, down, up, FRONT, setOf(SIDE_DELTS, FRONT_DELTS), setOf(TRAPS))
    }

    private fun shrug(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val overhead = req.id.contains("overhead")
        val behind = req.id.contains("behind")
        val base = stand(k.p)
        when (req.implement) {
            Implement.MACHINE -> {
                k.add(EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(-40f, 0f, 0f)), size = 180f))
                k.add(EquipmentItem("hd_r", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.HAND_R), size = 2f, length = 14f))
                k.add(EquipmentItem("hd_l", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.HAND_L), size = 2f, length = 14f))
            }
            Implement.SMITH_MACHINE -> k.held()
            else -> k.held(cableAt = Vec3(60f, 0f, 0f), pulley = 14f)
        }
        val two = req.implement in setOf(Implement.BARBELL, Implement.SMITH_MACHINE, Implement.TRAP_BAR, Implement.CABLE, Implement.EZ_BAR)
        val pron = if (req.implement == Implement.TRAP_BAR || req.implement == Implement.DUMBBELL || req.implement == Implement.MACHINE) 90f else 180f
        val arm = when {
            overhead -> LimbPose.armFk(flex = 168f, abd = 14f, bend = 4f, pronation = 180f)
            behind -> LimbPose.armFk(flex = -16f, abd = 6f, bend = 4f, pronation = 0f)
            req.implement == Implement.TRAP_BAR -> LimbPose.armFk(flex = 0f, abd = 8f, bend = 3f, pronation = 90f)
            two -> LimbPose.armFk(flex = 6f, abd = abdFor(k.p, 4f), bend = 3f, pronation = pron)
            else -> LimbPose.armFk(flex = 1f, abd = 10f, bend = 3f, pronation = pron)
        }
        if (req.implement == Implement.SMITH_MACHINE) {
            val sk = solve(base.arms(arm), emptyList())
            val hx = (sk.limb(Limb.ARM_R).end.x + sk.limb(Limb.ARM_L).end.x) / 2f
            k.add(EquipmentItem("smith", EquipmentKind.SMITH_RACK, Mount.Fixed(Vec3(hx, 0f, 0f))))
        }
        val low = base.arms(arm).copy(scapula = Vec3(0f, -1f, 0f), effort = 0.3f)
        val high = base.arms(arm).copy(scapula = Vec3(-0.5f, 5.5f, 0f), neck = -2f, effort = 1f)
        val keys = linkedMapOf("low" to low, "high" to high)
        val seq = listOf(Step("low", 0.4f), Step("high", 0.8f), Step("high", 0.7f), Step("low", 1.2f))
        return k.spec(keys, seq, "high", Camera(yaw = 54f, pitch = 4f), setOf(TRAPS), setOf(FOREARMS))
    }

    private fun uprightRow(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        val grip = gripZ(k.p, 12f)
        val one = k.side == SideMode.ONE
        val two = !one && req.implement != Implement.DUMBBELL
        when (req.implement) {
            Implement.SMITH_MACHINE -> k.held()
            else -> k.held(twoHanded = false, cableAt = Vec3(60f, 0f, 0f), pulley = 14f)
        }
        if (req.implement == Implement.SMITH_MACHINE) k.add(EquipmentItem("smith", EquipmentKind.SMITH_RACK, Mount.Fixed(Vec3(14f, 0f, 0f))))
        val gz = if (two) grip else 13f
        val lowArm = LimbPose.hand(Vec3(14f, -35f, gz), TargetSpace.CHEST, elbow = Vec3(-0.3f, 0.2f, 1f))
        val highArm = LimbPose.hand(Vec3(14f, 9f, gz * 0.9f), TargetSpace.CHEST, elbow = Vec3(-0.3f, 0.8f, 1.2f))
        return k.move(base, lowArm, highArm, THREE_Q, setOf(SIDE_DELTS, TRAPS), setOf(FRONT_DELTS, BICEPS))
    }

    private fun rotation(req: PatternRequest, external: Boolean): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        val anchorZ = if (external) -90f else 90f
        if (req.implement == Implement.CABLE) {
            k.add(EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(12f, 0f, anchorZ), yaw = if (external) 90f else -90f), size = 106f))
            k.add(EquipmentItem("h_r", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_R), link = "stack"))
        } else {
            k.markers()
            k.add(EquipmentItem("band", EquipmentKind.BAND, Mount.Fixed(Vec3(22f, 104f, anchorZ)), size = 1f, link = MK_R))
        }
        val inward = LimbPose.armFk(flex = 0f, abd = 8f, bend = 90f, rot = 55f, pronation = 90f)
        val outward = LimbPose.armFk(flex = 0f, abd = 8f, bend = 90f, rot = -45f, pronation = 90f)
        return if (external) {
            k.move(base, inward, outward, FRONT, setOf(REAR_DELTS), setOf(MID_BACK), sideMode = SideMode.ONE)
        } else {
            k.move(base, outward, inward, FRONT, setOf(FRONT_DELTS, MuscleRegion.CHEST), setOf(), sideMode = SideMode.ONE)
        }
    }

    private fun cubanPress(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        k.dumbbells()
        val hang = LimbPose.armFk(flex = 4f, abd = 10f, bend = 8f, pronation = 180f)
        val row = LimbPose.armFk(flex = 0f, abd = 80f, bend = 92f, rot = 75f, pronation = 180f)
        val turned = LimbPose.armFk(flex = 0f, abd = 80f, bend = 92f, rot = -80f, pronation = 180f)
        val press = LimbPose.armFk(flex = 150f, abd = 40f, bend = 10f, rot = -20f, pronation = 180f)
        val keys = linkedMapOf(
            "hang" to base.arms(hang).copy(effort = 0.2f),
            "row" to base.arms(row).copy(effort = 0.7f),
            "turned" to base.arms(turned).copy(effort = 0.9f),
            "press" to base.arms(press).copy(effort = 1f),
        )
        val seq = listOf(Step("hang", 0.3f), Step("row", 0.9f), Step("turned", 0.8f), Step("press", 0.9f), Step("press", 0.3f), Step("turned", 0.9f), Step("row", 0.8f), Step("hang", 0.9f))
        return k.spec(keys, seq, "turned", FRONT, setOf(REAR_DELTS, SIDE_DELTS), setOf(TRAPS, FRONT_DELTS))
    }

    private fun halo(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        k.bar(EquipmentKind.KETTLEBELL)
        /** Both hands around a bell centre [c] (chest frame, world-signed z). */
        fun at(c: Vec3, elbow: Vec3): Pose {
            val r = LimbPose.hand(Vec3(c.x, c.y, c.z + 4f), TargetSpace.CHEST, elbow = elbow)
            val l = LimbPose.hand(Vec3(c.x, c.y, -(c.z - 4f)), TargetSpace.CHEST, elbow = elbow)
            return base.copy(armR = r, armL = l, effort = 0.8f)
        }
        val elbow = Vec3(0.2f, -1f, 0.6f)
        val keys = linkedMapOf(
            "front" to at(Vec3(20f, 34f, 0f), elbow),
            "right" to at(Vec3(2f, 44f, 18f), Vec3(0.6f, -0.6f, 0.6f)),
            "back" to at(Vec3(-15f, 44f, 0f), Vec3(0.8f, -0.4f, 0.6f)),
            "left" to at(Vec3(2f, 44f, -18f), Vec3(0.6f, -0.6f, 0.6f)),
        )
        val seq = listOf(Step("front", 0.3f), Step("right", 0.7f), Step("back", 0.7f), Step("left", 0.7f), Step("front", 0.7f))
        return k.spec(keys, seq, "right", THREE_Q, setOf(FRONT_DELTS, SIDE_DELTS), setOf(TRICEPS, MuscleRegion.ABS))
    }

    private fun carDrivers(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        k.bar(EquipmentKind.PLATE, size = 20f, length = 1f)
        fun arm(f: Float) = LimbPose.armFk(flex = f, abd = 2f, bend = 8f, pronation = 90f)
        val keys = linkedMapOf(
            "level" to base.arms(arm(88f)).copy(effort = 0.7f),
            "right" to base.copy(armR = arm(100f), armL = arm(76f), effort = 1f),
            "left" to base.copy(armR = arm(76f), armL = arm(100f), effort = 1f),
        )
        val seq = listOf(Step("level", 0.3f), Step("right", 0.7f), Step("right", 0.2f), Step("left", 1.3f), Step("left", 0.2f), Step("level", 0.7f))
        return k.spec(keys, seq, "right", Camera(yaw = 56f, pitch = 6f), setOf(FRONT_DELTS), setOf(SIDE_DELTS, TRAPS))
    }

    private fun crucifix(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        k.dumbbells()
        val arm = LimbPose.armFk(flex = 6f, abd = 85f, bend = 6f, pronation = 180f)
        val keys = linkedMapOf("hold" to base.arms(arm).copy(effort = 0.8f), "breath" to base.arms(arm.copy(abd = 83f)).copy(scapula = Vec3(0f, 0.8f, 0f), effort = 1f))
        return k.spec(keys, breathingSequence("hold", "breath"), "hold", FRONT, setOf(SIDE_DELTS), setOf(FRONT_DELTS, TRAPS))
    }

    private fun scapRetraction(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = prone(k, k.p.f("incline", 30f).takeIf { it > 0f } ?: 30f)
        k.dumbbells()
        val arm = LimbPose.armFk(flex = base.lean, abd = 8f, bend = 6f, pronation = 90f)
        val keys = linkedMapOf(
            "open" to base.arms(arm).copy(scapula = Vec3(2.5f, 0f, 0f), effort = 0.3f),
            "squeeze" to base.arms(arm.copy(bend = 14f)).copy(scapula = Vec3(-4f, 0f, 0f), effort = 1f),
        )
        return k.spec(keys, liftFirst("open", "squeeze", Tempo.from(k.p, Tempo(1.4f, 0.3f, 0.9f, 0.8f))), "squeeze", Camera(yaw = 50f, pitch = 16f), setOf(MID_BACK, TRAPS), setOf(REAR_DELTS))
    }

    private fun inclineShoulderRaise(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val incline = k.p.f("incline", 45f).takeIf { it > 0f } ?: 45f
        val base = supine(k, incline)
        k.held(twoHanded = req.implement != Implement.DUMBBELL)
        val arm = LimbPose.armFk(flex = 90f + incline, abd = if (req.implement == Implement.DUMBBELL) 8f else 4f, bend = 4f, pronation = 180f)
        val keys = linkedMapOf(
            "down" to base.arms(arm).copy(scapula = Vec3(-2f, 0f, 0f), effort = 0.3f),
            "up" to base.arms(arm).copy(scapula = Vec3(4.5f, 0f, 0f), effort = 1f),
        )
        return k.spec(keys, liftFirst("down", "up", Tempo.from(k.p, Tempo(1.4f, 0.3f, 0.8f, 0.6f))), "up", Camera(yaw = 26f, pitch = 14f), setOf(FRONT_DELTS), setOf(MuscleRegion.CHEST))
    }

    // ================================================================== GRIP

    /** Wrist curls / extensions: forearms supported (thighs, a bench) or hanging behind the back; the hands rock the load. */
    private fun wristCurl(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val pron = k.pron("supinated")
        val behind = req.id.contains("behind")
        val kneeling = req.position == BodyPosition.KNEELING
        val base: Pose
        val low: LimbPose
        val high: LimbPose
        when {
            behind -> {
                base = stand(k.p)
                k.held()
                low = LimbPose.armFk(flex = -14f, abd = 4f, bend = 2f, pronation = 180f)
                high = LimbPose.armFk(flex = -14f, abd = 4f, bend = 20f, pronation = 180f)
            }
            kneeling -> {
                base = kneel(58f)
                k.held()
                val flex = 58f + 72f
                low = LimbPose.armFk(flex = flex, abd = 4f, bend = 4f, pronation = pron)
                high = LimbPose.armFk(flex = flex, abd = 4f, bend = 20f, pronation = pron)
                val sk = solve(base.arms(low), emptyList())
                val e = sk.limb(Limb.ARM_R)
                val y = minOf(e.mid.y, e.wrist.y) - 5f
                k.add(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3((e.mid.x + e.wrist.x) / 2f - 20f, 0f, 0f), yaw = 0f), size = y.coerceIn(30f, 70f), length = 70f))
            }
            else -> {
                base = seated(k, lean = 34f)
                k.held(cableAt = Vec3(90f, 0f, 0f), pulley = 14f)
                low = forearmOnThigh(68f, pron)
                high = forearmOnThigh(76f, pron)
            }
        }
        return k.move(base, low, high, SIDE, setOf(FOREARMS), setOf(), sideMode = SideMode.BOTH, tempo = Tempo(0.9f, 0.2f, 0.7f, 0.3f))
    }

    /** Seated, leaning forward: the forearm lies along the thigh with the hand just past the knee at height [handY]. */
    private fun forearmOnThigh(handY: Float, pron: Float) =
        LimbPose.hand(Vec3(54f, handY, 14f), elbow = Vec3(-1f, -0.7f, 0.15f)).copy(endYaw = pron)

    private fun pronationSupination(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = seated(k, lean = 34f)
        k.dumbbells(rightOnly = true)
        val sup = forearmOnThigh(70f, 0f)
        val pro = sup.copy(endYaw = 180f)
        val rest = forearmOnThigh(68f, 90f)
        return k.move(base, sup, pro, Camera(yaw = 40f, pitch = 14f), setOf(FOREARMS), setOf(), rest = rest, sideMode = SideMode.ONE, tempo = Tempo(1f, 0.3f, 1f, 0.3f))
    }

    private fun deviation(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        k.dumbbells(rightOnly = true)
        val radial = req.id.contains("radial")
        val a = LimbPose.armFk(flex = 0f, abd = 8f, bend = 4f, pronation = 90f)
        val b = LimbPose.armFk(flex = if (radial) 9f else -9f, abd = 8f, bend = 8f, pronation = 90f)
        return k.move(base, a, b, SIDE, setOf(FOREARMS), setOf(), sideMode = SideMode.ONE, tempo = Tempo(1f, 0.2f, 0.8f, 0.3f))
    }

    private fun deadHang(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val towel = req.has(Implement.STRAP) || req.id.contains("towel")
        val barH = if (towel) 268f else 232f
        val one = k.side == SideMode.ONE
        k.add(EquipmentItem("pullup", EquipmentKind.PULLUP_BAR, Mount.Fixed(Vec3.ZERO), size = barH, length = 124f))
        val handY = if (towel) barH - 34f else barH
        val grip = if (towel) 22f else 30f
        val hand = LimbPose.hand(Vec3(0f, handY, grip), elbow = Vec3(0.25f, -1f, 0.9f))
        if (towel) {
            k.markers()
            k.add(EquipmentItem("towel_r", EquipmentKind.ROPE, Mount.Fixed(Vec3(0f, barH, grip)), length = 3f, link = MK_R))
            k.add(EquipmentItem("towel_l", EquipmentKind.ROPE, Mount.Fixed(Vec3(0f, barH, -grip)), length = 3f, link = MK_L))
        }
        val legs = LimbPose(ik = false, flex = 8f, abd = -1f, bend = 14f, endPitch = 40f)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        fun hang(scapY: Float, effort: Float): Pose {
            val proto = Pose(pelvis = Vec3.ZERO, lean = -3f, scapula = Vec3(0f, scapY, 0f), armR = hand, armL = if (one) LimbPose.armFk(flex = 4f, abd = 14f, bend = 10f) else hand, legR = legs, legL = legs, effort = effort)
            val sk = solve(proto, k.eq)
            // One-arm: the working shoulder straight below its grip; two arms: shoulders centred under the bar.
            return if (one) {
                proto.shift(Vec3(-2f, handY - straightArmDrop(2f, 0f, slack = 1.2f), grip) - sk.shoulders[0])
            } else {
                proto.shift(Vec3(-2f, handY - straightArmDrop(2f, dz, slack = 1.2f), 0f) - midShoulder(sk))
            }
        }
        val keys = linkedMapOf("relaxed" to hang(3f, 0.6f), "active" to hang(-1f, 1f))
        return k.spec(keys, breathingSequence("relaxed", "active", 4f), "relaxed", Camera(yaw = 30f, pitch = 4f), setOf(FOREARMS), setOf(MuscleRegion.LATS))
    }

    private fun farmerHold(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        k.dumbbells(rightOnly = false, size = 7.5f)
        val arm = LimbPose.armFk(flex = 1f, abd = 9f, bend = 3f, pronation = 90f)
        val keys = linkedMapOf("hold" to base.arms(arm).copy(scapula = Vec3(0f, -0.5f, 0f), effort = 0.8f), "breath" to base.arms(arm).copy(scapula = Vec3(-0.3f, 0.6f, 0f), effort = 1f))
        return k.spec(keys, breathingSequence("hold", "breath"), "hold", SIDE, setOf(FOREARMS), setOf(TRAPS))
    }

    private fun platePinch(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        k.add(EquipmentItem("plate", EquipmentKind.PLATE, Mount.Anchored(BodyAnchor.HAND_R, Vec3(0f, 13f, 0f)), size = 15f))
        val arm = LimbPose.armFk(flex = 2f, abd = 16f, bend = 4f, pronation = 90f)
        val keys = linkedMapOf("hold" to base.copy(armR = arm, armL = REST, effort = 0.8f), "breath" to base.copy(armR = arm, armL = REST, scapula = Vec3(0f, 0.6f, 0f), effort = 1f))
        return k.spec(keys, breathingSequence("hold", "breath"), "hold", SIDE, setOf(FOREARMS), setOf())
    }

    private fun fingerCurl(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        k.held()
        val a = LimbPose.armFk(flex = 2f, abd = 4f, bend = 4f, pronation = 0f)
        val b = LimbPose.armFk(flex = 4f, abd = 4f, bend = 14f, pronation = 0f)
        return k.move(base, a, b, SIDE, setOf(FOREARMS), setOf(), sideMode = SideMode.BOTH, tempo = Tempo(0.9f, 0.2f, 0.7f, 0.3f))
    }

    private fun wristRoller(req: PatternRequest): MotionSpec {
        val k = Kit(req)
        val base = stand(k.p)
        k.add(EquipmentItem(BAR, EquipmentKind.STICK, Mount.Anchored(BodyAnchor.HANDS), size = 1.8f, length = 50f))
        k.add(EquipmentItem("rope", EquipmentKind.ROPE, Mount.Anchored(BodyAnchor.HANDS), length = 0.8f, link = "plate"))
        val sk0 = solve(base.arms(LimbPose.armFk(flex = 86f, abd = 2f, bend = 6f)), k.eq)
        val hands = lerp(sk0.limb(Limb.ARM_R).end, sk0.limb(Limb.ARM_L).end, 0.5f)
        k.add(EquipmentItem("plate", EquipmentKind.PLATE, Mount.Keyed(Vec3(hands.x, 20f, 0f)), size = 12f))
        fun arm(bend: Float) = LimbPose.armFk(flex = 86f, abd = 2f, bend = bend, pronation = 180f)
        val keys = linkedMapOf(
            "a" to base.copy(armR = arm(2f), armL = arm(14f), equipment = mapOf("plate" to Vec3(hands.x, 22f, 0f)), effort = 0.8f),
            "b" to base.copy(armR = arm(14f), armL = arm(2f), equipment = mapOf("plate" to Vec3(hands.x, 46f, 0f)), effort = 1f),
            "c" to base.copy(armR = arm(2f), armL = arm(14f), equipment = mapOf("plate" to Vec3(hands.x, 70f, 0f)), effort = 1f),
        )
        val seq = listOf(Step("a", 0.2f), Step("b", 0.9f), Step("c", 0.9f), Step("c", 0.3f), Step("b", 1.1f), Step("a", 1.1f))
        return k.spec(keys, seq, "b", Camera(yaw = 40f, pitch = 8f), setOf(FOREARMS), setOf(FRONT_DELTS))
    }
}
