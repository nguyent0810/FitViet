@file:Suppress("unused")

package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.domain.MuscleRegion.ABS
import com.fitviet.app.domain.MuscleRegion.ADDUCTORS
import com.fitviet.app.domain.MuscleRegion.BICEPS
import com.fitviet.app.domain.MuscleRegion.CALVES
import com.fitviet.app.domain.MuscleRegion.CHEST
import com.fitviet.app.domain.MuscleRegion.FOREARMS
import com.fitviet.app.domain.MuscleRegion.FRONT_DELTS
import com.fitviet.app.domain.MuscleRegion.GLUTES
import com.fitviet.app.domain.MuscleRegion.HAMSTRINGS
import com.fitviet.app.domain.MuscleRegion.LATS
import com.fitviet.app.domain.MuscleRegion.LOWER_BACK
import com.fitviet.app.domain.MuscleRegion.MID_BACK
import com.fitviet.app.domain.MuscleRegion.OBLIQUES
import com.fitviet.app.domain.MuscleRegion.QUADS
import com.fitviet.app.domain.MuscleRegion.REAR_DELTS
import com.fitviet.app.domain.MuscleRegion.SIDE_DELTS
import com.fitviet.app.domain.MuscleRegion.TRAPS
import com.fitviet.app.domain.MuscleRegion.TRICEPS
import kotlin.math.cos
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Pushing movement patterns.
 *
 * Templates for: HORIZONTAL_PUSH, VERTICAL_PUSH, CHEST_FLY. Each `build` turns a [PatternRequest] into a [MotionSpec]; `variantOf`
 * picks the template variant for a catalog row (keyword rules on its catalogKey / familyKey), used by
 * [MotionDerivation] when the row has no explicit spec. Shared geometry helpers: TemplateKit.kt.
 */
internal object PushPatterns {

    fun build(req: PatternRequest): MotionSpec {
        val v = req.variant
        if (v == null) {
            // Explicit phase-1 entries (no variant): the original templates.
            return when (req.pattern) {
                MovementPattern.HORIZONTAL_PUSH -> if ((req.position ?: BodyPosition.SUPINE) == BodyPosition.SUPINE && (req.implement ?: Implement.BARBELL) == Implement.BARBELL) benchPress(req) else unsupported(req)
                MovementPattern.VERTICAL_PUSH -> if ((req.position ?: BodyPosition.STANDING) == BodyPosition.STANDING && (req.implement ?: Implement.BARBELL) == Implement.BARBELL) overheadPress(req) else unsupported(req)
                MovementPattern.CHEST_FLY -> if ((req.position ?: BodyPosition.STANDING) == BodyPosition.STANDING && (req.implement ?: Implement.CABLE) == Implement.CABLE) cableFly(req) else unsupported(req)
                else -> unsupported(req)
            }
        }
        val kind = v.substringBefore(':')
        val style = v.substringAfter(':', "")
        return when (kind) {
            "bench" -> supinePress(req, style)
            "db_fly" -> supineFly(req, style)
            "ohp" -> overhead(req, style, seated = false)
            "dip" -> dip(req, style)
            "bench_dip" -> benchDip(req, style)
            "handstand" -> handstand(req, style)
            "pike" -> pike(req, style)
            "machine_press" -> machineChestPress(req, style)
            "dip_machine" -> dipMachine(req)
            "pec_deck" -> pecDeck(req)
            "standing_press" -> standingPress(req)
            "svend" -> svend(req)
            "landmine" -> landmine(req, style, chest = false)
            "landmine_chest" -> landmine(req, style, chest = true)
            "log" -> logPress(req)
            "cable_fly" -> if (style.isEmpty() && req.implement == Implement.CABLE) cableFly(req) else standingFly(req, style)
            "squeeze" -> chestSqueeze(req)
            "ring_fly" -> ringFly(req)
            "seated_press" -> overhead(req, style, seated = true)
            "z_press" -> overhead(req, "z", seated = false)
            "pushup" -> when (style) {
                "wall" -> wallPushUp(req)
                "suspension" -> suspensionPress(req)
                else -> pushUp(req, style)
            }
            else -> unsupported(req)
        }
    }

    /** Keyword rules: which push template (and style) animates a catalog row. */
    /** Keyword test on the row's own key only (a family key would leak the base's words, e.g. 'chest'). */
    private fun MotionRow.k(vararg words: String) = words.any { key.contains(it) }

    fun variantOf(row: MotionRow): String? {
        val pos = row.position
        return when (row.pattern) {
            "HORIZONTAL_PUSH" -> when (pos) {
                "SUPINE" -> when {
                    row.k("pin-press") -> "bench:pin"
                    row.k("squeeze-press") -> "bench:squeeze"
                    else -> "bench"
                }
                "KNEELING" -> "pushup:knee"
                "LUNGE_STANCE" -> "standing_press"
                "PLANK" -> "pushup" + when {
                    row.k("archer") -> ":archer"
                    row.k("band-push") -> ":band"
                    row.k("incline-push") -> ":incline"
                    row.k("decline", "feet-elevated") -> ":decline"
                    row.k("deficit") -> ":deficit"
                    row.k("diamond") -> ":diamond"
                    row.k("dive-bomber") -> ":dive"
                    row.k("hand-release") -> ":release"
                    row.k("one-arm") -> ":one_arm"
                    row.k("pseudo-planche") -> ":planche"
                    row.k("side-plank") -> ":side_plank"
                    row.k("stability-ball") -> ":ball"
                    row.k("ring") -> ":ring"
                    row.k("scapular") -> ":scapular"
                    row.k("spiderman") -> ":spiderman"
                    row.k("staggered") -> ":staggered"
                    row.k("suspension") -> ":suspension"
                    row.k("weighted") -> ":weighted"
                    else -> ""
                }
                "SEATED" -> when {
                    row.k("seated-cable") -> "machine_press:cable"
                    row.k("incline") -> "machine_press:incline"
                    row.k("decline") -> "machine_press:decline"
                    else -> "machine_press"
                }
                "STANDING" -> when {
                    row.k("landmine") -> "landmine_chest"
                    row.k("svend") -> "svend"
                    row.k("wall-push") -> "pushup:wall"
                    else -> "standing_press"
                }
                else -> null
            }
            "VERTICAL_PUSH" -> when (pos) {
                "HALF_KNEELING" -> if (row.k("landmine")) "landmine:half_kneeling" else "ohp:half_kneeling"
                "INVERTED" -> when {
                    row.k("push-up") -> "handstand:pushup"
                    row.k("freestanding") -> "handstand:free"
                    else -> "handstand"
                }
                "PLANK" -> if (row.k("feet-elevated")) "pike:elevated" else "pike"
                "SEATED" -> when {
                    row.k("z-press") -> "z_press"
                    row.k("dip-machine") -> "dip_machine"
                    row.k("arnold") -> "seated_press:arnold"
                    row.k("machine", "plate-loaded") && !row.k("smith") -> "seated_press:machine"
                    else -> "seated_press"
                }
                "STANDING" -> when {
                    row.k("jammer") -> "landmine:jammer"
                    row.k("landmine") -> "landmine"
                    row.k("log") -> "log"
                    row.k("push-press") -> "ohp:push"
                    row.k("arnold") -> "ohp:arnold"
                    else -> "ohp"
                }
                "SUPPORT" -> when {
                    row.k("bent-knee") -> "bench_dip:bent"
                    row.k("feet-elevated-bench") -> "bench_dip:elevated"
                    row.k("weighted-bench") -> "bench_dip:weighted"
                    row.k("bench-dip") -> "bench_dip"
                    row.k("chest-dip") && row.k("weighted") -> "dip:chest_weighted"
                    row.k("chest") -> "dip:chest"
                    row.k("negative") -> "dip:negative"
                    row.k("ring") -> "dip:ring"
                    row.k("straight-bar") -> "dip:straight_bar"
                    row.k("assisted") -> "dip:assisted"
                    row.k("support-hold") -> "dip:hold"
                    else -> "dip"
                }
                else -> null
            }
            "CHEST_FLY" -> when (pos) {
                "PLANK" -> "ring_fly"
                "SEATED" -> "pec_deck"
                "STANDING" -> when {
                    row.k("isometric") -> "squeeze"
                    row.k("high-to-low") -> "cable_fly:high"
                    row.k("low-to-high") -> "cable_fly:low"
                    row.k("press-around") -> "cable_fly:around"
                    row.k("single-arm") -> "cable_fly:single"
                    row.k("band") -> "cable_fly:band"
                    else -> "cable_fly"
                }
                "SUPINE" -> if (row.k("around-the-world")) "db_fly:around" else "db_fly"
                else -> null
            }
            else -> null
        }
    }

    // ------------------------------------------------------------------ bench press (horizontal push, supine)

    private fun benchPress(req: PatternRequest): MotionSpec {
        val p = req.params
        val benchH = p.f("benchHeight", 44f)
        val grip = p.f("gripWidth", 40f)
        val eq = listOf(
            EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-8f, 0f, 0f)), size = benchH, length = 122f),
            EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Keyed(Vec3(-25f, 110f, 0f))),
        )
        val hands = LimbPose.hand(Vec3(0f, 0f, grip), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-1f, -0.45f, 0.9f))
        val feet = LimbPose.foot(p.f("footX", 60f), p.f("stanceWidth", 30f), 25f, knee = Vec3(0.3f, 1f, 0.45f))
        val lying = Pose(
            pelvis = Vec3(20f, benchH + 11f, 0f), lean = -90f, lumbar = -14f, thoracic = -4f, neck = 6f,
            scapula = Vec3(-2f, -1f, 0f), legR = feet, legL = feet, armR = hands, armL = hands,
        )
        val sk = solve(lying, eq)
        val s = midShoulder(sk)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        val top = lying.copy(equipment = mapOf(BAR to Vec3(s.x + 1f, s.y + straightArmDrop(1f, dz), 0f)), effort = 0.3f)
        // Bottom: bar touches the lower chest (sternum), a little towards the feet from the shoulders.
        val touch = sk.waist + sk.chestFrame * Vec3(15.2f, 11.5f, 0f)
        val bottom = lying.copy(equipment = mapOf(BAR to Vec3(touch.x, touch.y + 1.5f, 0f)), effort = 1f)
        val mid = lying.copy(
            equipment = mapOf(BAR to Vec3(lerp(touch.x, s.x, 0.35f), lerp(touch.y, top.equipment.getValue(BAR).y, 0.5f), 0f)),
            effort = 0.8f,
        )
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("top" to top, "mid" to mid, "bottom" to bottom),
            sequence = lowerFirst("top", "bottom", Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1f, hold = 0.6f)), viaDown = listOf("mid")),
            staticPose = "bottom",
            camera = Camera(yaw = -34f, pitch = 22f),
            equipment = eq,
            primary = setOf(CHEST),
            secondary = setOf(FRONT_DELTS, TRICEPS),
        )
    }

    // ------------------------------------------------------------------ overhead press (vertical push, standing)

    private fun overheadPress(req: PatternRequest): MotionSpec {
        val p = req.params
        val grip = p.f("gripWidth", 26f)
        val stance = p.f("stanceWidth", 14f)
        val feet = LimbPose.foot(0f, stance, 8f)
        val eq = listOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Keyed(Vec3(10f, 150f, 0f))))
        fun hands(elbow: Vec3) = LimbPose.hand(Vec3(0f, 0f, grip), TargetSpace.EQUIPMENT, BAR, elbow = elbow)
        val pelvisX = 2f
        val y = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, pelvisX, 3f)
        val base = Pose(pelvis = Vec3(pelvisX, y, 0f), legR = feet, legL = feet)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        val rackPose = base.copy(lean = -3f, neck = 0f, armR = hands(Vec3(1f, -0.7f, 0.2f)), armL = hands(Vec3(1f, -0.7f, 0.2f)))
        val rs = midShoulder(solve(rackPose, eq))
        val rack = rackPose.copy(equipment = mapOf(BAR to Vec3(rs.x + 9.5f, rs.y + 12f, 0f)), effort = 0.4f)
        val midPose = base.copy(lean = -6f, neck = -16f, armR = hands(Vec3(0.5f, -1f, 0.6f)), armL = hands(Vec3(0.5f, -1f, 0.6f)))
        val ms = midShoulder(solve(midPose, eq))
        val mid = midPose.copy(equipment = mapOf(BAR to Vec3(ms.x + 9.5f, ms.y + 33f, 0f)), effort = 1f)
        val topPose = base.copy(lean = -1f, neck = 4f, scapula = Vec3(0f, 2f, 0f), armR = hands(Vec3(0f, -0.3f, 1f)), armL = hands(Vec3(0f, -0.3f, 1f)))
        val ts = midShoulder(solve(topPose, eq))
        val top = topPose.copy(equipment = mapOf(BAR to Vec3(ts.x + 1f, ts.y + straightArmDrop(1f, dz), 0f)), effort = 0.6f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("rack" to rack, "mid" to mid, "top" to top),
            sequence = liftFirst("rack", "top", Tempo.from(p, Tempo(ecc = 1.8f, pause = 0.4f, con = 1.2f, hold = 0.45f)), viaUp = listOf("mid")),
            staticPose = "mid",
            camera = Camera(yaw = 28f, pitch = 6f),
            equipment = eq,
            primary = setOf(FRONT_DELTS, SIDE_DELTS),
            secondary = setOf(TRICEPS, TRAPS),
        )
    }

    // ------------------------------------------------------------------ cable fly (chest fly, standing, front view)

    private fun cableFly(req: PatternRequest): MotionSpec {
        val p = req.params
        val pulleyH = p.f("pulleyHeight", 188f)
        val bend = p.f("elbowBend", 24f)
        val eq = listOf(
            EquipmentItem("stack_r", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(-18f, 0f, 100f), yaw = -90f), size = pulleyH),
            EquipmentItem("stack_l", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(-18f, 0f, -100f), yaw = 90f), size = pulleyH),
            EquipmentItem("h_r", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_R), link = "stack_r"),
            EquipmentItem("h_l", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_L), link = "stack_l"),
        )
        val standY = minOf(hipHeightOver(22f, Body.ANKLE_HEIGHT, 13f, 0f, 8f), hipHeightOver(-24f, 11f, 13f, 0f, 8f))
        val base = Pose(
            pelvis = Vec3(0f, standY, 0f), lean = p.f("lean", 14f), neck = -6f,
            legR = LimbPose.foot(22f, 13f, 6f), legL = LimbPose.foot(-24f, 13f, 10f, pitch = 18f),
        )
        val sk = solve(base, eq)
        val sh = sk.shoulders[0]
        // Hands move on a sphere around the shoulder (constant elbow bend), from wide and back to together in front.
        val reach = run {
            val a = Body.UPPER_ARM; val b = Body.FOREARM + Body.GRIP
            sqrt(a * a + b * b + 2f * a * b * cos(bend.toRad()))
        }
        val open = Vec3(-0.12f, 0.22f, 1f).normalized()
        val closed = (Vec3(sh.x + 44f, sh.y - 30f, 6f) - sh).normalized()
        fun slerp(t: Float): Vec3 {
            val dot = (open dot closed).coerceIn(-1f, 1f)
            val om = kotlin.math.acos(dot)
            val so = kotlin.math.sin(om)
            return (open * (kotlin.math.sin((1f - t) * om) / so) + closed * (kotlin.math.sin(t * om) / so)).normalized()
        }
        val elbow = Vec3(-0.55f, 0.35f, 0.8f)
        fun at(t: Float, effort: Float): Pose {
            val h = sh + slerp(t) * reach
            // Lateral z for the authored (mirrored) target.
            val arm = LimbPose.hand(Vec3(h.x, h.y, h.z), elbow = elbow)
            return base.arms(arm).copy(effort = effort)
        }
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("open" to at(0f, 0.3f), "a1" to at(0.34f, 0.6f), "a2" to at(0.67f, 0.9f), "closed" to at(1f, 1f)),
            sequence = liftFirst("open", "closed", Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1.1f, hold = 0.5f)), viaUp = listOf("a1", "a2")),
            staticPose = "a2",
            camera = Camera(yaw = 62f, pitch = 7f),
            equipment = eq,
            primary = setOf(CHEST),
            secondary = setOf(FRONT_DELTS, BICEPS),
        )
    }


    // ================================================================== shared push helpers

    private const val SHOULDER_Z = 19f
    private const val HR = "h_r"
    private const val HL = "h_l"

    private fun Pose.armsLR(r: LimbPose, l: LimbPose) = copy(armR = r, armL = l)

    /** Lateral (outward-positive) world target for the right side from a world point. */
    private fun lat(v: Vec3) = Vec3(v.x, v.y, kotlin.math.abs(v.z))

    /** Hand-held implements for both hands (or the right only), by implement. */
    private fun handHeld(req: PatternRequest, rightOnly: Boolean, racked: Boolean = true): List<EquipmentItem> {
        val out = ArrayList<EquipmentItem>()
        val sides = if (rightOnly) listOf(BodyAnchor.HAND_R to HR) else listOf(BodyAnchor.HAND_R to HR, BodyAnchor.HAND_L to HL)
        for ((anchor, id) in sides) {
            when (req.implement) {
                Implement.DUMBBELL -> out += EquipmentItem(id, EquipmentKind.DUMBBELL, Mount.Anchored(anchor))
                Implement.KETTLEBELL -> out += EquipmentItem(id, EquipmentKind.KETTLEBELL, Mount.Anchored(anchor), length = if (racked) 1f else 0f)
                else -> Unit
            }
        }
        return out
    }

    /** Cable handles linked to two stacks at [stackAt] (lateral z mirrored), or bands anchored there. */
    private fun cablesOrBands(req: PatternRequest, stackAt: Vec3, pulleyH: Float, rightOnly: Boolean): List<EquipmentItem> {
        val out = ArrayList<EquipmentItem>()
        val band = req.implement == Implement.BAND
        val sides = if (rightOnly) listOf(1f) else listOf(1f, -1f)
        for (s in sides) {
            val id = if (s > 0) HR else HL
            val anchor = if (s > 0) BodyAnchor.HAND_R else BodyAnchor.HAND_L
            val at = Vec3(stackAt.x, if (band) stackAt.y else 0f, stackAt.z * s)
            if (band) {
                out += EquipmentItem("band_$id", EquipmentKind.BAND, Mount.Fixed(at), size = 1f, link = id)
                out += EquipmentItem(id, EquipmentKind.MARKER, Mount.Anchored(anchor))
            } else {
                out += EquipmentItem("stack_$id", EquipmentKind.CABLE_STACK, Mount.Fixed(at, yaw = if (s > 0) -90f else 90f), size = pulleyH)
                out += EquipmentItem(id, EquipmentKind.CABLE_HANDLE, Mount.Anchored(anchor), link = "stack_$id")
            }
        }
        return out
    }

    /** Sequence for alternating / one-sided reps built from a two-pose rep. */
    private fun sided(req: PatternRequest, keys: Map<String, Pose>, seq: List<Step>, shared: Set<String>): Pair<Map<String, Pose>, List<Step>> =
        if (sideOf(req.params) == SideMode.ALTERNATE) alternate(keys, seq, shared) else keys to seq

    // ================================================================== lying (supine) base: bench flat / incline / decline, floor, ball

    private class Lying(val pose: Pose, val eq: List<EquipmentItem>, val angle: Float, val floor: Boolean, val ball: Boolean)

    private fun lying(req: PatternRequest, arch: Float): Lying {
        val p = req.params
        val ball = req.has(Implement.STABILITY_BALL)
        val onBench = !ball && (req.has(Implement.BENCH) || req.implement == Implement.SMITH_MACHINE)
        val floor = !ball && !onBench
        val angle = if (onBench) p.f("incline", 0f).coerceIn(-30f, 90f) else 0f
        val eq = ArrayList<EquipmentItem>()
        when {
            ball -> {
                val bx = -14f
                eq += EquipmentItem("ball", EquipmentKind.STABILITY_BALL, Mount.Fixed(Vec3(bx, 32f, 0f)), size = 32f)
                var pose = Pose(pelvis = Vec3.ZERO, lean = -82f, lumbar = -4f, neck = 16f, pin = Pin(BodyAnchor.UPPER_BACK, Vec3(bx + 4f, 66f, 0f)))
                val hip = solve(pose, eq).pelvis
                val feet = LimbPose.foot(hip.x + 40f, 17f, 14f, knee = Vec3(0.25f, 1f, 0.3f))
                pose = pose.legs(feet)
                return Lying(pose, eq, 0f, false, true)
            }
            floor -> {
                eq += EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(-20f, 0f, 0f)), length = 190f)
                val feet = LimbPose.foot(58f, 16f, 10f, knee = Vec3(0.2f, 1f, 0.25f))
                return Lying(Pose(pelvis = Vec3(20f, 12.5f, 0f), lean = -90f, lumbar = -2f, neck = 10f, legR = feet, legL = feet), eq, 0f, true, false)
            }
            angle == 0f -> {
                eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-8f, 0f, 0f)), size = 44f, length = 122f)
                val feet = LimbPose.foot(60f, 30f, 25f, knee = Vec3(0.3f, 1f, 0.45f))
                return Lying(Pose(pelvis = Vec3(20f, 55f, 0f), lean = -90f, lumbar = arch, thoracic = -4f, neck = 6f, scapula = Vec3(-2f, -1f, 0f), legR = feet, legL = feet), eq, 0f, false, false)
            }
            else -> {
                val h = if (angle < 0f) 52f else 44f
                val hx = 10f
                eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(hx, 0f, 0f)), size = h, angle = angle, length = 84f)
                val a = angle.toRad()
                val dir = Vec3(-cos(a), kotlin.math.sin(a), 0f)
                val n = Vec3(kotlin.math.sin(a), cos(a), 0f)
                val t = if (angle > 0f) 11f * (1f - cos(a)) / kotlin.math.sin(a) + 1f else 5f
                val pelvis = Vec3(hx, h, 0f) + n * 11f + dir * t
                val legs = if (angle > 0f) {
                    LimbPose.foot(pelvis.x + 44f, 24f, 20f, knee = Vec3(1f, 0.5f, 0.4f))
                } else {
                    LimbPose(target = Vec3(hx + 41f, h - 21f, 12f), pole = Vec3(0.3f, 1f, 0.2f), endPitch = 25f, endYaw = 8f)
                }
                val pose = Pose(pelvis = pelvis, lean = angle - 90f, lumbar = arch * 0.5f, neck = if (angle > 45f) -2f else 6f, legR = legs, legL = legs)
                return Lying(pose, eq, angle, false, false)
            }
        }
    }

    private fun lyingCamera(l: Lying) = when {
        l.angle > 50f -> Camera(yaw = 26f, pitch = 8f)
        l.angle > 0f -> Camera(yaw = -30f, pitch = 14f)
        l.floor -> Camera(yaw = -30f, pitch = 24f)
        else -> Camera(yaw = -34f, pitch = 20f)
    }

    // ================================================================== supine press: bench / floor / ball, any implement

    private fun supinePress(req: PatternRequest, style: String): MotionSpec {
        val p = req.params
        val impl = req.implement ?: Implement.BARBELL
        val bar = impl == Implement.BARBELL || impl == Implement.EZ_BAR || impl == Implement.SMITH_MACHINE
        val side = sideOf(p)
        if (bar && req.has(Implement.BENCH) && p.f("incline", 0f) == 0f && impl == Implement.BARBELL && style.isEmpty()) {
            // The phase-1 flat barbell bench, with the row's grip width.
            return benchPress(req.copy(params = p.with(mapOf("gripWidth" to gripZ(p, 33f)))))
        }
        val L = lying(req, if (bar) -12f else -8f)
        val base = L.pose
        val eq = ArrayList(L.eq)
        val sk = solve(base, eq)
        val front = sk.chestFrame.xAxis
        val touchY = when {
            L.angle > 20f -> 16.5f
            L.angle < 0f -> 9f
            else -> 11.5f
        }
        val touch = sk.waist + sk.chestFrame * Vec3(15.2f, touchY, 0f)
        val bottomLift = when {
            style == "pin" -> 6f
            L.floor -> 11f
            else -> 1.5f
        }
        val keys = LinkedHashMap<String, Pose>()
        val seqT = Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1f, hold = 0.5f))
        if (bar) {
            val grip = gripZ(p, 33f)
            val kind = if (impl == Implement.EZ_BAR) EquipmentKind.EZ_BAR else EquipmentKind.BARBELL
            eq += EquipmentItem(BAR, kind, Mount.Keyed(Vec3(0f, 100f, 0f)))
            val bottomBar = touch + front * bottomLift
            val s = midShoulder(sk)
            val topX = if (impl == Implement.SMITH_MACHINE) bottomBar.x else s.x + 1f
            val topBar = Vec3(topX, s.y + straightArmDrop(topX - s.x, grip - SHOULDER_Z, slack = 0.6f), 0f)
            if (impl == Implement.SMITH_MACHINE) eq += EquipmentItem("smith", EquipmentKind.SMITH_RACK, Mount.Fixed(Vec3(bottomBar.x, 0f, 0f)))
            if (style == "pin" || (L.floor && req.has(Implement.RACK))) {
                if (style == "pin") eq += EquipmentItem("rack", EquipmentKind.RACK, Mount.Fixed(Vec3(bottomBar.x + 6f, 0f, 0f)), size = bottomBar.y - 3f)
            }
            val hands = LimbPose.hand(Vec3(0f, 0f, grip), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-1f, -0.45f, 0.9f))
            val b = base.arms(hands).copy(reachAssist = true)
            keys["top"] = b.copy(equipment = mapOf(BAR to topBar), effort = 0.3f)
            keys["mid"] = b.copy(equipment = mapOf(BAR to Vec3(lerp(bottomBar.x, topBar.x, 0.35f), lerp(bottomBar.y, topBar.y, 0.5f), 0f)), effort = 0.8f)
            keys["bottom"] = b.copy(equipment = mapOf(BAR to bottomBar), effort = 1f)
            return spec(req, keys, lowerFirst("top", "bottom", seqT, viaDown = listOf("mid")), "bottom", eq, lyingCamera(L))
        }
        // Dumbbells, kettlebells, cables, bands: each hand on its own path.
        val oneSide = side == SideMode.ONE
        val squeeze = style == "squeeze"
        val topZ = if (squeeze) 7f else gripZ(p, 18f)
        val botZ = if (squeeze) 8f else gripZ(p, 18f) + 9f
        val pron = when (p.s("gripType", "pronated")) {
            "neutral" -> 0f
            "supinated" -> 170f
            else -> 90f
        }
        when (impl) {
            Implement.CABLE -> eq += cablesOrBands(req, Vec3(midShoulder(sk).x, 0f, 95f), 36f, oneSide)
            Implement.BAND -> eq += cablesOrBands(req, Vec3(midShoulder(sk).x + 4f, 2f, 20f), 0f, oneSide)
            else -> eq += handHeld(req, oneSide)
        }
        val sh = sk.shoulders[0]
        val topHand = Vec3(sh.x + 1f, sh.y + straightArmDrop(1f, topZ - SHOULDER_Z, slack = 0.8f), topZ)
        val botHand = (touch + front * (bottomLift + 3f)).let { Vec3(it.x + 1f, it.y, botZ) }
        val elbow = if (squeeze) Vec3(-1f, -0.2f, 0.5f) else Vec3(-1f, -0.45f, 0.9f)
        fun hand(at: Vec3) = LimbPose.hand(at, elbow = elbow).copy(endYaw = pron)
        val rest = LimbPose.armFk(flex = 4f, abd = 22f, bend = 10f)
        val top = base.armsLR(hand(topHand), if (oneSide) rest else hand(topHand)).copy(effort = 0.3f)
        val bottom = base.armsLR(hand(botHand), if (oneSide) rest else if (side == SideMode.ALTERNATE) hand(topHand) else hand(botHand)).copy(effort = 1f)
        keys["top"] = top
        keys["bottom"] = bottom
        val (k, s) = sided(req, keys, lowerFirst("top", "bottom", seqT), setOf("top"))
        return spec(req, k, s, "bottom", eq, lyingCamera(L))
    }

    private fun spec(req: PatternRequest, keys: Map<String, Pose>, seq: List<Step>, still: String, eq: List<EquipmentItem>, camera: Camera,
                     primary: Set<com.fitviet.app.domain.MuscleRegion> = setOf(CHEST), secondary: Set<com.fitviet.app.domain.MuscleRegion> = setOf(FRONT_DELTS, TRICEPS)) =
        MotionSpec(id = req.id, keyframes = keys, sequence = seq, staticPose = still, camera = camera, equipment = eq, primary = primary, secondary = secondary)

    // ================================================================== supine fly: dumbbells / cables on a bench or the floor

    private fun supineFly(req: PatternRequest, style: String): MotionSpec {
        val p = req.params
        val L = lying(req, -6f)
        val eq = ArrayList(L.eq)
        val oneSide = sideOf(p) == SideMode.ONE
        val base = L.pose
        val sk = solve(base, eq)
        if (req.implement == Implement.CABLE) eq += cablesOrBands(req, Vec3(midShoulder(sk).x, 0f, 100f), (if (L.floor) 14f else 44f), oneSide) else eq += handHeld(req, oneSide, racked = false)
        val rest = LimbPose.armFk(flex = 4f, abd = 22f, bend = 10f)
        val t = Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1.1f, hold = 0.5f))
        if (style == "around") {
            fun arms(abd: Float, flex: Float, effort: Float) = base.arms(LimbPose.armFk(flex = flex, abd = abd, bend = 16f, pronation = 0f)).copy(effort = effort)
            val keys = mapOf("low" to arms(18f, 22f, 0.3f), "side" to arms(88f, 20f, 0.8f), "over" to arms(140f, 32f, 1f))
            val seq = listOf(Step("low", 0.4f), Step("over", 2f, Easing.IN_OUT, listOf("side")), Step("over", 0.3f), Step("low", 2f, Easing.IN_OUT, listOf("side")))
            return spec(req, keys, seq, "side", eq, lyingCamera(L))
        }
        val bend = 22f
        val reach = run {
            val a = Body.UPPER_ARM; val b = Body.FOREARM + Body.GRIP
            sqrt(a * a + b * b + 2f * a * b * cos(bend.toRad())) - 0.6f
        }
        val sh = sk.shoulders[0]
        val cf = sk.chestFrame
        val open = (cf * Vec3(if (L.floor) -0.02f else -0.12f, 0.08f, 1f)).normalized()
        val closed = (cf * Vec3(1f, 0.04f, -0.24f)).normalized()
        fun slerp(t: Float): Vec3 {
            val dot = (open dot closed).coerceIn(-1f, 1f)
            val om = kotlin.math.acos(dot)
            val so = kotlin.math.sin(om)
            return (open * (kotlin.math.sin((1f - t) * om) / so) + closed * (kotlin.math.sin(t * om) / so)).normalized()
        }
        val elbow = Vec3(-0.7f, 0.25f, 0.7f)
        fun at(f: Float, effort: Float): Pose {
            val h = sh + slerp(f) * reach
            val arm = LimbPose.hand(lat(h), elbow = elbow).copy(endYaw = 0f)
            return base.armsLR(arm, if (oneSide) rest else arm).copy(effort = effort)
        }
        val keys = mapOf("closed" to at(1f, 0.4f), "a2" to at(0.66f, 0.7f), "a1" to at(0.33f, 0.9f), "open" to at(0f, 1f))
        val seq = lowerFirst("closed", "open", t, viaDown = listOf("a2", "a1"))
        return spec(req, keys, seq, "a1", eq, lyingCamera(L))
    }

    // ================================================================== plank-body solver (push-ups, pike, inclined bodies)

    /** Point on the circle (xy) around [a] with radius [r] at height [y] (the far, +x side unless [back]). */
    private fun onCircleY(a: Vec3, r: Float, y: Float, back: Boolean = false): Vec3 {
        val dy = y - a.y
        val dx = sqrt((r * r - dy * dy).coerceAtLeast(1f))
        return Vec3(a.x + if (back) -dx else dx, y, 0f)
    }

    /**
     * The straight-ish body whose shoulder point (mid, or the right shoulder) sits on [s] and whose right
     * hip is [len] from [pivot] (right ankle or knee, lateral z): bisects the trunk lean in [lo]..[hi].
     */
    private fun plankBody(proto: Pose, s: Vec3, pivot: Vec3, len: Float, eq: List<EquipmentItem>, lo: Float, hi: Float, rightShoulder: Boolean = false): Pose {
        fun place(lean: Float): Pose {
            val q = proto.copy(lean = lean, pelvis = Vec3.ZERO, pin = null)
            val sk = solve(q, eq)
            val at = if (rightShoulder) sk.shoulders[0] else midShoulder(sk)
            return q.shift(s - at)
        }
        fun err(lean: Float): Float {
            val q = place(lean)
            val sk = solve(q, eq)
            val hip = sk.pelvis + sk.pelvisFrame * Vec3(0f, 0f, Body.HIP_HALF)
            return hip.distanceTo(pivot) - len
        }
        val n = 24
        var bestA = lo; var bestB = lo; var found = false
        var prev = err(lo)
        var bestAbs = kotlin.math.abs(prev); var bestLean = lo
        for (i in 1..n) {
            val l = lo + (hi - lo) * i / n
            val e = err(l)
            if (kotlin.math.abs(e) < bestAbs) { bestAbs = kotlin.math.abs(e); bestLean = l }
            if (!found && (prev <= 0f) != (e <= 0f)) { bestA = lo + (hi - lo) * (i - 1) / n; bestB = l; found = true }
            prev = e
        }
        if (!found) return place(bestLean)
        var a = bestA; var b = bestB
        val ea = err(a) <= 0f
        repeat(18) {
            val m = (a + b) / 2f
            if ((err(m) <= 0f) == ea) a = m else b = m
        }
        return place((a + b) / 2f)
    }

    private const val HAND_Y = 4.5f

    // ================================================================== push-up family (plank, knees, wall, rings, straps)

    private fun pushUp(req: PatternRequest, style: String): MotionSpec {
        val p = req.params
        val eq = ArrayList<EquipmentItem>()
        val keys = LinkedHashMap<String, Pose>()
        val t = Tempo.from(p, Tempo(ecc = 1.6f, pause = 0.2f, con = 1f, hold = 0.4f))
        val pitch = 70f
        val handZ = when (style) {
            "diamond" -> 4f
            "archer" -> 36f
            "one_arm" -> 7f
            "ring" -> 22f
            else -> gripZ(p, 22f)
        }
        val stance = if (style == "one_arm") 30f else if (style == "dive") 20f else 10f
        val elbow = when {
            style == "diamond" || handZ < 14f -> Vec3(0.2f, -0.6f, 1f)
            handZ > 28f -> Vec3(0f, -0.4f, 1f)
            else -> Vec3(0f, -1f, 0.55f)
        }
        var handY = HAND_Y
        var handX = 30f
        var footY = ankleHeightAt(pitch)
        var footGrounded = true
        var footPitch = pitch
        var bottomDrop = 20f
        var cam = if (style == "archer" || style == "one_arm" || style == "spiderman") Camera(yaw = 40f, pitch = 14f) else Camera(yaw = 22f, pitch = 10f)
        when (style) {
            "incline" -> {
                handY = 47f
                eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(handX + 56f, 0f, 0f)), size = 44f, length = 122f)
            }
            "deficit" -> {
                handY = 6.5f
                bottomDrop = 14f
                for (s in floatArrayOf(1f, -1f)) eq += EquipmentItem("db$s", EquipmentKind.DUMBBELL, Mount.Fixed(Vec3(handX, 6.5f, handZ * s), yaw = 90f))
            }
            "ring" -> handY = 18f
            "release" -> bottomDrop = 14f
        }
        val hand = Vec3(handX, handY, handZ)
        val sTop0 = Vec3(handX + 2f, handY + straightArmDrop(2f, handZ - SHOULDER_Z, slack = 0.7f), 0f)
        // Feet: on the toes on the floor, or on a bench / ball for the decline variants.
        val probe = Pose(pelvis = Vec3.ZERO, lean = 75f)
        val probeSk = solve(probe, eq)
        val trunk = midShoulder(probeSk).distanceTo(probeSk.pelvis)
        val bodyLen = trunk + sqrt(legReach(3f) * legReach(3f) - (stance - Body.HIP_HALF) * (stance - Body.HIP_HALF))
        when (style) {
            "decline" -> { footPitch = 40f; footY = 44f + ankleHeightAt(footPitch); footGrounded = false }
            "ball" -> { footPitch = 35f; footY = 58f + ankleHeightAt(footPitch); footGrounded = false }
        }
        val sBody = if (style == "planche") Vec3(handX + 13f, handY + straightArmDrop(13f, handZ - SHOULDER_Z, slack = 0.7f), 0f) else sTop0
        val ankleX = run {
            val dy = sBody.y - footY
            sBody.x - sqrt((bodyLen * bodyLen - dy * dy).coerceAtLeast(1f))
        }
        val knee = style == "knee"
        val pivot: Vec3
        val len: Float
        val legs: LimbPose
        if (knee) {
            val kr = trunk + Body.THIGH - 2f
            val k = Vec3(sTop0.x - sqrt(kr * kr - (sTop0.y - 5.5f) * (sTop0.y - 5.5f)), 5.5f, 11f)
            pivot = k
            len = Body.THIGH
            val ank = k + Vec3(-Body.SHANK * cos(30f.toRad()), Body.SHANK * kotlin.math.sin(30f.toRad()), -1f)
            legs = LimbPose(target = ank, pole = Vec3(0.1f, -1f, 0f), endPitch = 20f, endYaw = 0f)
            eq += EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(k.x + 30f, 0f, 0f)), length = 120f)
        } else {
            pivot = Vec3(ankleX, footY, stance)
            len = legReach(3f)
            legs = if (footGrounded) {
                LimbPose.foot(ankleX, stance, 0f, pitch = footPitch, knee = Vec3(0f, -1f, 0f))
            } else {
                LimbPose(target = Vec3(ankleX, footY, stance), pole = Vec3(0f, -1f, 0f), endPitch = footPitch, endYaw = 0f)
            }
            if (style == "decline") eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(ankleX + 16f - 61f, 0f, 0f)), size = 44f, length = 122f)
            if (style == "ball") eq += EquipmentItem("ball", EquipmentKind.STABILITY_BALL, Mount.Fixed(Vec3(ankleX - 2f, 30f, 0f)), size = 30f)
        }
        val armL = LimbPose.hand(hand, elbow = elbow)
        var armR = armL
        val handL = if (style == "staggered") Vec3(handX - 10f, handY, handZ) else hand
        val handR = if (style == "staggered") Vec3(handX + 12f, handY, handZ) else hand
        val pr = LimbPose.hand(handR, elbow = elbow)
        val pl = LimbPose.hand(handL, elbow = elbow)
        val backArm = LimbPose.armFk(flex = -25f, abd = 20f, bend = 95f, rot = 40f)
        val proto = Pose(pelvis = Vec3.ZERO, neck = -8f, scapula = Vec3(1f, 0f, 0f), legR = legs, legL = legs, armR = pr, armL = if (style == "one_arm") backArm else pl)
        when (style) {
            "ring" -> {
                for ((s, id) in listOf(1f to HR, -1f to HL)) {
                    eq += EquipmentItem("ring_$id", EquipmentKind.RINGS, Mount.Fixed(Vec3(handX, 245f, (handZ + 2f) * s)), link = id)
                    eq += EquipmentItem(id, EquipmentKind.MARKER, Mount.Anchored(if (s > 0) BodyAnchor.HAND_R else BodyAnchor.HAND_L))
                }
            }
            "weighted" -> eq += EquipmentItem("load", EquipmentKind.SANDBAG, Mount.Anchored(BodyAnchor.UPPER_BACK, Vec3(0f, 8f, 0f)))
            "band" -> {
                eq += EquipmentItem("band", EquipmentKind.BAND, Mount.Anchored(BodyAnchor.HAND_R), link = "bk,$HL")
                eq += EquipmentItem("bk", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.UPPER_BACK, Vec3(0f, 6f, 0f)))
                eq += EquipmentItem(HL, EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_L))
            }
        }
        val lo = if (knee) 40f else 45f
        val hi = if (knee) 100f else if (style == "decline" || style == "ball") 125f else 108f
        val top = plankBody(proto, sTop0, pivot, len, eq, lo, hi).copy(effort = 0.35f)
        val rigid = Vec3(sTop0.x, sTop0.y, 0f).distanceTo(Vec3(pivot.x, pivot.y, 0f))
        fun sAt(drop: Float, dz: Float = 0f): Vec3 = onCircleY(Vec3(pivot.x, pivot.y, 0f), rigid, handY + drop).let { Vec3(it.x, it.y, dz) }
        val bottomS = sAt(bottomDrop)
        var still = "bottom"
        when (style) {
            "scapular" -> {
                keys["top"] = top.copy(scapula = Vec3(3f, 0.5f, 0f))
                keys["bottom"] = plankBody(proto.copy(scapula = Vec3(-3f, -0.5f, 0f)), sTop0, pivot, len, eq, lo, hi).copy(effort = 1f)
                return spec(req, keys, liftFirst("bottom", "top", Tempo(ecc = 1.2f, pause = 0.3f, con = 1f, hold = 0.5f)), "top", eq, cam,
                    primary = setOf(com.fitviet.app.domain.MuscleRegion.CHEST), secondary = setOf(FRONT_DELTS))
            }
            "archer" -> {
                keys["top"] = top
                val sb = bottomS.let { Vec3(it.x, it.y + 3f, 5f) }
                val b = plankBody(proto, sb, pivot, legReach(12f), eq, lo, hi)
                keys["bottom"] = b.copy(effort = 1f, armL = LimbPose.hand(hand, elbow = Vec3(0f, -0.3f, 1f)), armR = LimbPose.hand(hand, elbow = Vec3(0f, -0.5f, 1f)))
                val (k, s) = alternate(keys, lowerFirst("top", "bottom", t), setOf("top"))
                return spec(req, k, s, "bottom", eq, cam)
            }
            "spiderman" -> {
                keys["top"] = top
                val b = plankBody(proto, bottomS, pivot, len, eq, lo, hi)
                val bsk = solve(b, eq)
                val hipPt = bsk.limb(Limb.LEG_R).root
                val knee2 = LimbPose(target = Vec3(hipPt.x - 22f, 12f, 19f), pole = Vec3(0.3f, -0.4f, 0.6f), endPitch = 30f, endYaw = 40f)
                keys["bottom"] = b.copy(legR = knee2, effort = 1f)
                val (k, s) = alternate(keys, lowerFirst("top", "bottom", t), setOf("top"))
                return spec(req, k, s, "bottom", eq, cam)
            }
            "release" -> {
                keys["top"] = top
                val b = plankBody(proto, bottomS, pivot, len, eq, lo, hi).copy(effort = 0.8f)
                keys["bottom"] = b
                keys["lift"] = b.arms(LimbPose.armFk(flex = 30f, abd = 80f, bend = 12f)).copy(effort = 0.6f)
                val seq = listOf(Step("top", 0.3f), Step("bottom", 1.2f), Step("lift", 0.5f), Step("lift", 0.3f), Step("bottom", 0.5f), Step("top", 0.9f))
                return spec(req, keys, seq, "lift", eq, cam)
            }
            "dive" -> return diveBomber(req, proto, hand, pivot, eq, cam)
            "side_plank" -> {
                keys["top"] = top
                keys["bottom"] = plankBody(proto, bottomS, pivot, len, eq, lo, hi).copy(effort = 1f)
                val sideS = Vec3(handX + 1f, handY + straightArmDrop(1f, 0f, slack = 0.8f), handZ)
                val sp = proto.copy(roll = 45f, armL = LimbPose.armFk(flex = 0f, abd = 85f, bend = 6f))
                keys["side"] = plankBody(sp, sideS, pivot, legReach(28f), eq, 40f, 110f, rightShoulder = true).copy(effort = 0.7f)
                val tiltS = lerp(Vec3(sTop0.x + 0f, sTop0.y, 0f), sideS, 0.5f)
                keys["tilt"] = plankBody(sp.copy(roll = 22f, armL = LimbPose.armFk(flex = 20f, abd = 45f, bend = 10f)), tiltS, pivot, legReach(24f), eq, 40f, 110f, rightShoulder = true).copy(effort = 0.6f)
                val seq = listOf(Step("top", 0.3f), Step("bottom", 1.3f), Step("bottom", 0.2f), Step("top", 0.9f), Step("side", 1f, Easing.IN_OUT, listOf("tilt")), Step("side", 0.5f), Step("top", 0.9f, Easing.IN_OUT, listOf("tilt")))
                return spec(req, keys, seq, "side", eq, cam)
            }
            "planche" -> {
                val sp = Vec3(handX + 13f, handY + straightArmDrop(13f, handZ - SHOULDER_Z, slack = 0.7f), 0f)
                val pp = proto.copy(armR = LimbPose.hand(hand, elbow = Vec3(-0.4f, -1f, 0.3f)), armL = LimbPose.hand(hand, elbow = Vec3(-0.4f, -1f, 0.3f)))
                keys["top"] = plankBody(pp, sp, pivot, len, eq, lo, hi).copy(effort = 0.5f)
                val sb = onCircleY(Vec3(pivot.x, pivot.y, 0f), Vec3(sp.x, sp.y, 0f).distanceTo(Vec3(pivot.x, pivot.y, 0f)), handY + 16f)
                keys["bottom"] = plankBody(pp, sb, pivot, len, eq, lo, hi).copy(effort = 1f)
                return spec(req, keys, lowerFirst("top", "bottom", t), "bottom", eq, cam)
            }
        }
        if (style == "one_arm") {
            keys["top"] = top
            keys["bottom"] = plankBody(proto.copy(roll = 6f), Vec3(bottomS.x, bottomS.y + 4f, 0f), pivot, len, eq, lo, hi).copy(effort = 1f)
        } else {
            keys["top"] = top
            keys["bottom"] = plankBody(proto, bottomS, pivot, len, eq, lo, hi).copy(effort = 1f)
        }
        return spec(req, keys, lowerFirst("top", "bottom", t), still, eq, cam)
    }

    private fun diveBomber(req: PatternRequest, proto: Pose, hand: Vec3, pivot: Vec3, eq: List<EquipmentItem>, cam: Camera): MotionSpec {
        val len = legReach(14f)
        val r = Body.ARM_REACH - 1f
        val pikeS = hand + Vec3(-0.5f * r, 0.85f * r, -hand.z)
        val dipS = Vec3(hand.x - 6f, hand.y + 20f, 0f)
        val upS = Vec3(hand.x + 4f, hand.y + straightArmDrop(4f, hand.z - SHOULDER_Z, slack = 0.7f), 0f)
        // Shoulder path pike -> dip -> up, solved at small steps so the hips stay on their arc round the feet.
        val stops = listOf(0f, 0.33f, 0.66f, 1f, 1.33f, 1.66f, 2f)
        val keys = LinkedHashMap<String, Pose>()
        for ((i, u) in stops.withIndex()) {
            val sAt = if (u <= 1f) lerp(pikeS, dipS, u) else lerp(dipS, upS, u - 1f)
            val k = if (u <= 1f) u else u - 1f
            val q = if (u <= 1f) {
                proto.copy(neck = lerp(10f, -14f, k), lumbar = lerp(0f, -6f, k))
            } else {
                proto.copy(neck = lerp(-14f, -26f, k), lumbar = lerp(-6f, -16f, k), thoracic = lerp(0f, -6f, k))
            }
            val lo = if (u <= 1f) lerp(95f, 55f, k) else 0f
            val hi = if (u <= 1f) lerp(170f, 165f, k) else 150f
            keys["s$i"] = plankBody(q, Vec3(sAt.x, sAt.y, 0f), pivot, if (u <= 1f) len else legReach(lerp(14f, 40f, k)), eq, lo, hi).copy(effort = if (i == 3) 1f else 0.6f)
        }
        val names = keys.keys.toList()
        val seq = listOf(
            Step(names.first(), 0.4f),
            Step(names.last(), 1.9f, Easing.IN_OUT, names.subList(1, names.size - 1)),
            Step(names.last(), 0.4f),
            Step(names.first(), 1.5f, Easing.IN_OUT, names.subList(1, names.size - 1).reversed()),
        )
        return spec(req, keys, seq, "s3", eq, cam)
    }

    /** Standing push-up against a wall: hands on the wall, body leaning from the planted feet. */
    private fun wallPushUp(req: PatternRequest): MotionSpec {
        val eq = ArrayList<EquipmentItem>()
        val wallX = 84f
        eq += EquipmentItem("wall", EquipmentKind.WALL, Mount.Fixed(Vec3(wallX, 0f, 0f)))
        val hz = gripZ(req.params, 24f)
        val hand = Vec3(wallX - 2f, 132f, hz)
        val feet = LimbPose.foot(0f, 12f, 6f, knee = Vec3(1f, 0f, 0.1f))
        val pivot = Vec3(0f, Body.ANKLE_HEIGHT, 12f)
        val len = legReach(3f)
        val probeSk = solve(Pose(pelvis = Vec3.ZERO, lean = 20f), eq)
        val trunk = midShoulder(probeSk).distanceTo(probeSk.pelvis)
        val rigid = trunk + len - 3f
        val elbow = Vec3(0f, -1f, 0.6f)
        val proto = Pose(pelvis = Vec3.ZERO, neck = -4f, legR = feet, legL = feet, armR = LimbPose.hand(hand, elbow = elbow), armL = LimbPose.hand(hand, elbow = elbow))
        // Top: straight arms; bottom: chest near the wall.
        val r = Body.ARM_REACH - 1.5f
        val dz = hz - SHOULDER_Z
        val reachXY = sqrt(r * r - dz * dz)
        var topS = Vec3(0f, 0f, 0f)
        run {
            // Intersection of the body circle (around the ankle) and the arm circle (around the hand).
            val a = Vec3(pivot.x, pivot.y, 0f); val b = Vec3(hand.x, hand.y, 0f)
            val d = a.distanceTo(b)
            val x = (d * d - reachXY * reachXY + rigid * rigid) / (2f * d)
            val h = sqrt((rigid * rigid - x * x).coerceAtLeast(0f))
            val u = (b - a) * (1f / d)
            val perp = Vec3(-u.y, u.x, 0f)
            topS = a + u * x + perp * h
        }
        val botS = onCircleY(Vec3(pivot.x, pivot.y, 0f), rigid, topS.y - 1f).let { s -> Vec3(minOf(s.x, wallX - 24f), s.y, 0f) }.let { s ->
            Vec3(s.x, pivot.y + sqrt((rigid * rigid - (s.x - pivot.x) * (s.x - pivot.x)).coerceAtLeast(1f)), 0f)
        }
        val top = plankBody(proto, topS, pivot, len, eq, -5f, 50f).copy(effort = 0.3f)
        val bottom = plankBody(proto, botS, pivot, len, eq, -5f, 55f).copy(effort = 1f)
        val t = Tempo.from(req.params, Tempo(ecc = 1.6f, pause = 0.2f, con = 1f, hold = 0.4f))
        return spec(req, mapOf("top" to top, "bottom" to bottom), lowerFirst("top", "bottom", t), "bottom", eq, Camera(yaw = 24f, pitch = 6f))
    }

    /** Suspension-strap chest press: leaning body, hands on handles hanging from an overhead anchor in front. */
    private fun suspensionPress(req: PatternRequest): MotionSpec {
        val eq = ArrayList<EquipmentItem>()
        val hz = gripZ(req.params, 20f)
        val hand = Vec3(48f, 100f, hz)
        eq += EquipmentItem("strap", EquipmentKind.SUSPENSION, Mount.Fixed(Vec3(150f, 235f, 0f)), link = "$HR,$HL")
        eq += EquipmentItem(HR, EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_R))
        eq += EquipmentItem(HL, EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_L))
        val pitch = 30f
        val pivot = Vec3(-30f, ankleHeightAt(pitch), 12f)
        val feet = LimbPose.foot(pivot.x, 12f, 4f, pitch = pitch, knee = Vec3(1f, 0f, 0.1f))
        val len = legReach(3f)
        val probeSk = solve(Pose(pelvis = Vec3.ZERO, lean = 40f), eq)
        val trunk = midShoulder(probeSk).distanceTo(probeSk.pelvis)
        val rigid = trunk + len - 3f
        val elbow = Vec3(0f, -1f, 0.6f)
        val proto = Pose(pelvis = Vec3.ZERO, neck = -6f, legR = feet, legL = feet, armR = LimbPose.hand(hand, elbow = elbow), armL = LimbPose.hand(hand, elbow = elbow))
        val r = Body.ARM_REACH - 2f
        val reachXY = sqrt(r * r - (hz - SHOULDER_Z) * (hz - SHOULDER_Z))
        val a = Vec3(pivot.x, pivot.y, 0f); val b = Vec3(hand.x, hand.y, 0f)
        val d = a.distanceTo(b)
        val x = (d * d - reachXY * reachXY + rigid * rigid) / (2f * d)
        val h = sqrt((rigid * rigid - x * x).coerceAtLeast(0f))
        val u = (b - a) * (1f / d)
        val topS = a + u * x + Vec3(-u.y, u.x, 0f) * h
        val botS = Vec3(hand.x - 4f, pivot.y + sqrt((rigid * rigid - (hand.x - 4f - pivot.x) * (hand.x - 4f - pivot.x)).coerceAtLeast(1f)), 0f)
        val top = plankBody(proto, topS, pivot, len, eq, 5f, 70f).copy(effort = 0.3f)
        val bottom = plankBody(proto, botS, pivot, len, eq, 5f, 80f).copy(effort = 1f)
        val t = Tempo.from(req.params, Tempo(ecc = 1.8f, pause = 0.2f, con = 1f, hold = 0.4f))
        return spec(req, mapOf("top" to top, "bottom" to bottom), lowerFirst("top", "bottom", t), "bottom", eq, Camera(yaw = 26f, pitch = 6f))
    }

    // ================================================================== upright bodies: standing, seated, half-kneeling, floor-seated

    /** Standing with feet planted, pelvis height solved for soft knees. */
    private fun standing(stance: Float, pelvisX: Float = 1f, bend: Float = 4f, footX: Float = 0f): Pose {
        val feet = LimbPose.foot(footX, stance, 8f)
        return Pose(pelvis = Vec3(pelvisX, hipHeightOver(footX, Body.ANKLE_HEIGHT, stance, pelvisX, bend), 0f), legR = feet, legL = feet)
    }

    /** Split stance: left foot forward (the right side works in one-arm moves), back heel up. */
    private fun staggered(): Pose {
        val front = LimbPose.foot(24f, 12f, 6f)
        val back = LimbPose.foot(-26f, 12f, 10f, pitch = 22f)
        val y = minOf(hipHeightOver(24f, Body.ANKLE_HEIGHT, 12f, 0f, 9f), hipHeightOver(-26f, ankleHeightAt(22f), 12f, 0f, 9f))
        return Pose(pelvis = Vec3(0f, y, 0f), lean = 6f, legR = back, legL = front)
    }

    /** Half-kneeling: right knee down under the hip, left foot forward. */
    private fun halfKneeling(): Pose {
        val kneeY = 5.5f
        val pelvisY = kneeY + Body.THIGH - 1f
        val back = LimbPose(target = Vec3(-41f, 9f, 11f), pole = Vec3(0.3f, -1f, 0f), endPitch = 80f, endYaw = 0f)
        val front = LimbPose.foot(44f, 13f, 6f, knee = Vec3(1f, 0.2f, 0.1f))
        return Pose(pelvis = Vec3(0f, pelvisY, 0f), legR = back, legL = front)
    }

    /** Seated on the floor, legs straight out in front (Z-press). */
    private fun floorSeated(): Pose {
        val legs = LimbPose(target = Vec3(84f, 8f, 13f), pole = Vec3(0f, 1f, 0f), endPitch = -70f, endYaw = 10f)
        return Pose(pelvis = Vec3(0f, 12f, 0f), lean = -4f, legR = legs, legL = legs)
    }

    /**
     * Seated against a back pad at [angle] (90 = upright): a bench (BENCH at that angle) or a machine
     * seat. Returns the pose and the seat equipment.
     */
    private fun seatedOn(machine: Boolean, angle: Float, seatH: Float = 46f): Pair<Pose, List<EquipmentItem>> {
        val hx = 0f
        val eq = ArrayList<EquipmentItem>()
        if (machine) {
            eq += EquipmentItem("seat", EquipmentKind.MACHINE_SEAT, Mount.Fixed(Vec3(hx + 19f, 0f, 0f)), size = seatH, angle = angle, length = 38f)
        } else {
            eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(hx, 0f, 0f)), size = seatH, angle = angle, length = 84f)
        }
        val a = angle.toRad()
        val dir = Vec3(-cos(a), kotlin.math.sin(a), 0f)
        val n = Vec3(kotlin.math.sin(a), cos(a), 0f)
        val t = 11f * (1f - cos(a)) / kotlin.math.sin(a) + 1f
        val pelvis = Vec3(hx, seatH, 0f) + n * 11f + dir * t
        val feet = LimbPose.foot(pelvis.x + 42f, 20f, 14f, knee = Vec3(1f, 0.4f, 0.3f))
        return Pose(pelvis = pelvis, lean = angle - 90f, neck = 0f, legR = feet, legL = feet) to eq
    }

    // ================================================================== overhead press (standing / seated / kneeling / floor)

    private fun overhead(req: PatternRequest, style: String, seated: Boolean): MotionSpec {
        val p = req.params
        val impl = req.implement ?: Implement.BARBELL
        val side = sideOf(p)
        val oneSide = side == SideMode.ONE
        val eq = ArrayList<EquipmentItem>()
        val machine = style == "machine" || impl == Implement.MACHINE
        val base: Pose = when {
            style == "z" -> floorSeated()
            style == "half_kneeling" -> halfKneeling()
            seated -> seatedOn(machine, if (machine) 82f else 86f).let { (pose, e) -> eq += e; pose }
            else -> standing(stanceZ(p, 14f), bend = 4f)
        }
        if (impl == Implement.SMITH_MACHINE) Unit
        val sk = solve(base, eq)
        val s = midShoulder(sk)
        val sh = sk.shoulders[0]
        val keys = LinkedHashMap<String, Pose>()
        val t = Tempo.from(p, Tempo(ecc = 1.8f, pause = 0.35f, con = 1.1f, hold = 0.45f))
        val bar = impl == Implement.BARBELL || impl == Implement.SMITH_MACHINE || impl == Implement.EZ_BAR
        if (bar) {
            val grip = gripZ(p, 26f)
            eq += EquipmentItem(BAR, if (impl == Implement.EZ_BAR) EquipmentKind.EZ_BAR else EquipmentKind.BARBELL, Mount.Keyed(Vec3(10f, 150f, 0f)))
            val rackBar = Vec3(s.x + 10f, s.y + 11f, 0f)
            val topX = if (impl == Implement.SMITH_MACHINE) rackBar.x else s.x + 1f
            val topBar = Vec3(topX, s.y + straightArmDrop(topX - s.x, grip - SHOULDER_Z, slack = 0.6f), 0f)
            if (impl == Implement.SMITH_MACHINE) eq += EquipmentItem("smith", EquipmentKind.SMITH_RACK, Mount.Fixed(Vec3(rackBar.x, 0f, 0f)))
            fun hands(elbow: Vec3) = LimbPose.hand(Vec3(0f, 0f, grip), TargetSpace.EQUIPMENT, BAR, elbow = elbow)
            val rack = base.copy(lean = base.lean - 2f).arms(hands(Vec3(1f, -0.7f, 0.2f))).copy(equipment = mapOf(BAR to rackBar), effort = 0.4f, reachAssist = true)
            val mid = base.copy(lean = base.lean - 4f, neck = -14f).arms(hands(Vec3(0.5f, -1f, 0.6f))).copy(equipment = mapOf(BAR to Vec3(lerp(rackBar.x, topBar.x, 0.4f), s.y + 32f, 0f)), effort = 1f, reachAssist = true)
            val top = base.copy(scapula = Vec3(0f, 2f, 0f)).arms(hands(Vec3(0f, -0.3f, 1f))).copy(equipment = mapOf(BAR to topBar), effort = 0.6f, reachAssist = true)
            keys["rack"] = rack; keys["mid"] = mid; keys["top"] = top
            if (style == "push") {
                val dip = rack.shift(Vec3(-1f, -9f, 0f)).copy(equipment = mapOf(BAR to rackBar + Vec3(-1f, -9f, 0f)), effort = 0.7f)
                keys["dip"] = dip
                val seq = listOf(Step("rack", 0.4f), Step("dip", 0.45f), Step("top", 0.55f, Easing.OUT, listOf("mid")), Step("top", 0.4f), Step("rack", 1.2f, Easing.IN_OUT, listOf("mid")))
                return spec(req, keys, seq, "mid", eq, Camera(yaw = 28f, pitch = 6f), primary = setOf(FRONT_DELTS, SIDE_DELTS), secondary = setOf(TRICEPS, TRAPS, QUADS))
            }
            return spec(req, keys, liftFirst("rack", "top", t, viaUp = listOf("mid")), "mid", eq, Camera(yaw = 28f, pitch = 6f), primary = setOf(FRONT_DELTS, SIDE_DELTS), secondary = setOf(TRICEPS, TRAPS))
        }
        // Dumbbells / kettlebells / bands / cables / machine handles: each hand on its own path.
        val arnold = style == "arnold"
        val rackZ = if (arnold) 11f else 40f
        val topZ = gripZ(p, 15f)
        val pron = if (p.s("gripType", "pronated") == "neutral") 0f else 90f
        when (impl) {
            Implement.CABLE -> eq += cablesOrBands(req, Vec3(s.x - 4f, 0f, 62f), 20f, oneSide)
            Implement.BAND -> eq += cablesOrBands(req, Vec3(s.x - 1f, 1f, 14f), 0f, oneSide)
            Implement.MACHINE -> {
                eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(s.x - 34f, 0f, 0f)), size = 200f)
                for ((sg, id) in listOf(1f to HR, -1f to HL)) {
                    eq += EquipmentItem("piv_$id", EquipmentKind.MARKER, Mount.Fixed(Vec3(s.x - 40f, s.y + 40f, 30f * sg)))
                    eq += EquipmentItem(id, EquipmentKind.MACHINE_PAD, Mount.Anchored(if (sg > 0) BodyAnchor.HAND_R else BodyAnchor.HAND_L), size = 1.8f, length = 13f, link = "piv_$id")
                }
            }
            else -> eq += handHeld(req, oneSide)
        }
        val rackHand = if (arnold) Vec3(sh.x + 16f, sh.y + 12f, rackZ) else Vec3(sh.x + 6f, sh.y + 21f, 40f)
        val topHand = Vec3(sh.x + 1f, sh.y + straightArmDrop(1f, topZ - SHOULDER_Z, slack = 0.8f), topZ)
        val midHand = Vec3(lerp(rackHand.x, topHand.x, 0.5f), sh.y + 40f, if (arnold) 24f else 30f)
        val rackElbow = if (arnold) Vec3(1f, -1f, 0.15f) else Vec3(0f, -1f, 0.5f)
        fun h(at: Vec3, elbow: Vec3, pr: Float) = LimbPose.hand(at, elbow = elbow).copy(endYaw = pr)
        val rest = LimbPose.armFk(flex = 6f, abd = 10f, bend = 12f)
        val rackPr = if (arnold) 180f else pron
        val r0 = h(rackHand, rackElbow, rackPr)
        val r1 = h(midHand, Vec3(0.3f, -1f, 0.7f), if (arnold) 90f else pron)
        val r2 = h(topHand, Vec3(0f, -0.3f, 1f), pron)
        fun pose(r: LimbPose, l: LimbPose, eff: Float) = base.armsLR(r, if (oneSide) rest else l).copy(effort = eff)
        if (side == SideMode.ALTERNATE) {
            keys["rack"] = pose(r0, r0, 0.4f)
            keys["mid"] = pose(r1, r0, 0.9f)
            keys["top"] = pose(r2, r0, 0.7f)
        } else {
            keys["rack"] = pose(r0, r0, 0.4f)
            keys["mid"] = pose(r1, r1, 1f)
            keys["top"] = pose(r2, r2, 0.7f)
        }
        var seq = liftFirst("rack", "top", t, viaUp = listOf("mid"))
        if (style == "push") {
            keys["dip"] = keys.getValue("rack").let { it.copy(pelvis = it.pelvis + Vec3(-1f, -9f, 0f)) }
            seq = listOf(Step("rack", 0.4f), Step("dip", 0.45f), Step("top", 0.55f, Easing.OUT, listOf("mid")), Step("top", 0.4f), Step("rack", 1.2f, Easing.IN_OUT, listOf("mid")))
        }
        val (k, sq) = sided(req, keys, seq, setOf("rack"))
        val cam = if (style == "half_kneeling" || style == "z") Camera(yaw = 30f, pitch = 8f) else Camera(yaw = 30f, pitch = 6f)
        return spec(req, k, sq, "mid", eq, cam, primary = setOf(FRONT_DELTS, SIDE_DELTS), secondary = setOf(TRICEPS, TRAPS))
    }

    // ================================================================== dips (bars, rings, straight bar, assisted) and bench dips

    private fun dip(req: PatternRequest, style: String): MotionSpec {
        val p = req.params
        val eq = ArrayList<EquipmentItem>()
        val barH = 118f
        val chest = style.startsWith("chest")
        val straightBar = style == "straight_bar"
        val hz = if (straightBar) 24f else 26f
        val hx = 0f
        val hand = Vec3(hx, barH + if (style == "ring") 0f else 2.2f, hz)
        when (style) {
            "ring" -> for ((sg, id) in listOf(1f to HR, -1f to HL)) {
                eq += EquipmentItem("ring_$id", EquipmentKind.RINGS, Mount.Fixed(Vec3(hx, 250f, (hz + 3f) * sg)), link = id)
                eq += EquipmentItem(id, EquipmentKind.MARKER, Mount.Anchored(if (sg > 0) BodyAnchor.HAND_R else BodyAnchor.HAND_L))
            }
            "straight_bar" -> eq += EquipmentItem("bar", EquipmentKind.PULLUP_BAR, Mount.Fixed(Vec3(hx, 0f, 0f)), size = barH, length = 110f)
            else -> eq += EquipmentItem("bars", EquipmentKind.DIP_BARS, Mount.Fixed(Vec3(hx, 0f, 0f)), size = barH, length = hz)
        }
        if (style == "chest_weighted" || req.has(Implement.WEIGHT_BELT)) eq += EquipmentItem("load", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HIPS, Vec3(-4f, -16f, 0f)))
        val assisted = style == "assisted"
        val legs = if (assisted) LimbPose(ik = false, flex = 8f, abd = 2f, bend = 95f, endPitch = 50f) else LimbPose(ik = false, flex = 12f, abd = 1f, bend = 70f, endPitch = 62f)
        val elbow = if (chest) Vec3(-1f, -0.2f, 0.45f) else Vec3(-1f, -0.15f, 0.15f)
        val arm = LimbPose.hand(hand, elbow = elbow).copy(endYaw = if (straightBar) 90f else 0f)
        val proto = Pose(pelvis = Vec3.ZERO, neck = if (chest) -10f else -2f, armR = arm, armL = arm, legR = legs, legL = legs)
        fun at(lean: Float, s: Vec3, scap: Vec3, effort: Float): Pose {
            val q = proto.copy(lean = lean, scapula = scap)
            return q.shift(s - midShoulder(solve(q, eq))).copy(effort = effort)
        }
        val dz = hz - SHOULDER_Z
        val topDx = if (straightBar) -9f else -1f
        val top = at(if (chest) 12f else -2f, Vec3(hx + topDx, hand.y + straightArmDrop(topDx, dz, slack = 0.8f), 0f), Vec3(0f, -1.5f, 0f), 0.3f)
        val bottom = at(if (chest) 26f else 8f, Vec3(hx + if (chest) 2f else -9f, hand.y + 30f, 0f), Vec3(1f, 2f, 0f), 1f)
        val keys = LinkedHashMap<String, Pose>()
        keys["top"] = top
        keys["bottom"] = bottom
        if (assisted) {
            eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(hx - 38f, 0f, 0f)), size = 200f)
            eq += EquipmentItem("pad", EquipmentKind.MACHINE_PAD, Mount.Keyed(Vec3.ZERO), size = 5f, length = 36f)
            for ((k, v) in keys.toList()) {
                val knee = solve(v, eq).limb(Limb.LEG_R).mid
                keys[k] = v.copy(equipment = mapOf("pad" to Vec3(knee.x, knee.y - 9f, 0f)))
            }
        }
        val t = when (style) {
            "negative" -> Tempo(ecc = 4f, pause = 0.4f, con = 1.2f, hold = 0.6f)
            else -> Tempo.from(p, Tempo(ecc = 1.8f, pause = 0.3f, con = 1f, hold = 0.4f))
        }
        val prim = if (chest) setOf(CHEST, TRICEPS) else setOf(TRICEPS)
        val sec = if (chest) setOf(FRONT_DELTS) else setOf(CHEST, FRONT_DELTS)
        if (style == "hold") {
            keys["breath"] = at(-2f, Vec3(hx + topDx, hand.y + straightArmDrop(topDx, dz, slack = 0.8f) + 1.2f, 0f), Vec3(0f, -2.5f, 0f), 0.6f)
            return spec(req, mapOf("top" to keys.getValue("top"), "breath" to keys.getValue("breath")), breathingSequence("top", "breath"), "top", eq,
                Camera(yaw = 26f, pitch = 4f), primary = prim, secondary = sec)
        }
        return spec(req, keys, lowerFirst("top", "bottom", t), "bottom", eq, Camera(yaw = 26f, pitch = 4f), primary = prim, secondary = sec)
    }

    private fun benchDip(req: PatternRequest, style: String): MotionSpec {
        val eq = ArrayList<EquipmentItem>()
        val benchX = -14f
        eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(benchX, 0f, 0f), yaw = 90f), size = 44f, length = 110f)
        val hand = Vec3(benchX + 11f, 48.5f, 21f)
        val arm = LimbPose.hand(hand, elbow = Vec3(-1f, 0f, 0.12f)).copy(endYaw = 90f)
        val bent = style == "bent"
        val elevated = style == "elevated"
        if (style == "weighted" || req.has(Implement.PLATE)) eq += EquipmentItem("plate", EquipmentKind.PLATE, Mount.Anchored(BodyAnchor.HIPS, Vec3(14f, 9f, 0f)), size = 17f)
        val proto0 = Pose(pelvis = Vec3.ZERO, lean = 4f, neck = -4f, armR = arm, armL = arm)
        val dz = hand.z - SHOULDER_Z
        val topS = Vec3(hand.x + 4f, hand.y + straightArmDrop(4f, dz, slack = 0.8f), 0f)
        val probe = proto0.shift(topS - midShoulder(solve(proto0, eq)))
        val hip = solve(probe, eq).pelvis
        val legs: LimbPose
        if (elevated) {
            val boxX = hip.x + 80f
            eq += EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(boxX, 0f, 0f)), size = 38f)
            legs = LimbPose(target = Vec3(boxX - 6f, 38f + 7f, 12f), pole = Vec3(0f, 1f, 0.1f), endPitch = -35f, endYaw = 6f)
        } else if (bent) {
            legs = LimbPose.foot(hip.x + 46f, 13f, 8f, knee = Vec3(1f, 0.3f, 0.1f))
        } else {
            val dy = hip.y - Body.ANKLE_HEIGHT
            val dx = sqrt((legReach(10f) * legReach(10f) - dy * dy).coerceAtLeast(1f))
            legs = LimbPose(target = Vec3(hip.x + dx, Body.ANKLE_HEIGHT + 2f, 12f), pole = Vec3(0f, 1f, 0.1f), endPitch = -45f, endYaw = 6f)
        }
        val proto = proto0.legs(legs)
        val top = proto.shift(topS - midShoulder(solve(proto, eq))).copy(effort = 0.3f)
        val botS = Vec3(hand.x + 1f, hand.y + 30f, 0f)
        val bq = proto.copy(lean = 8f)
        val bottom = bq.shift(botS - midShoulder(solve(bq, eq))).copy(effort = 1f)
        val t = Tempo.from(req.params, Tempo(ecc = 1.6f, pause = 0.3f, con = 1f, hold = 0.4f))
        return spec(req, mapOf("top" to top, "bottom" to bottom), lowerFirst("top", "bottom", t), "bottom", eq, Camera(yaw = 30f, pitch = 8f),
            primary = setOf(TRICEPS), secondary = setOf(CHEST, FRONT_DELTS))
    }

    // ================================================================== handstands and pike push-ups

    private fun handstand(req: PatternRequest, style: String): MotionSpec {
        val eq = ArrayList<EquipmentItem>()
        val hz = 22f
        val hand = Vec3(0f, HAND_Y, hz)
        val legs = LimbPose(ik = false, flex = 0f, abd = 3f, bend = 2f, endPitch = -30f)
        val elbow = Vec3(0.3f, 0f, 1f)
        val arm = LimbPose.hand(hand, elbow = elbow)
        val proto = Pose(pelvis = Vec3.ZERO, lean = 180f, neck = -24f, armR = arm, armL = arm, legR = legs, legL = legs, scapula = Vec3(0f, 2f, 0f))
        fun at(s: Vec3, lean: Float, effort: Float): Pose {
            val q = proto.copy(lean = lean)
            return q.shift(s - midShoulder(solve(q, eq))).copy(effort = effort)
        }
        val dz = hz - SHOULDER_Z
        val topS = Vec3(0f, HAND_Y + straightArmDrop(0f, dz, slack = 0.8f), 0f)
        val top = at(topS, 178.5f, 0.6f)
        val wall = style != "free"
        if (wall) {
            val sk = solve(top, eq)
            val back = maxOf(sk.limb(Limb.LEG_R).end.x + 7f, sk.pelvis.x + 14f, sk.neckBase.x + 13f)
            eq += EquipmentItem("wall", EquipmentKind.WALL, Mount.Fixed(Vec3(back, 0f, 0f)))
        }
        val prim = setOf(FRONT_DELTS, SIDE_DELTS)
        val sec = setOf(TRICEPS, TRAPS, ABS)
        val cam = Camera(yaw = 26f, pitch = 6f)
        return when (style) {
            "pushup" -> {
                val bottom = at(Vec3(-3f, HAND_Y + 25f, 0f), 182f, 1f)
                spec(req, mapOf("top" to top, "bottom" to bottom), lowerFirst("top", "bottom", Tempo(ecc = 1.8f, pause = 0.3f, con = 1.2f, hold = 0.5f)), "bottom", eq, cam, prim, sec)
            }
            "free" -> {
                val a = at(topS, 175.5f, 0.7f)
                val b = at(topS, 179.5f, 0.8f)
                spec(req, mapOf("a" to a, "b" to b), listOf(Step("a", 0.4f), Step("b", 1.6f), Step("b", 0.4f), Step("a", 1.6f)), "a", eq, cam, prim, sec)
            }
            else -> {
                val b = at(topS + Vec3(0f, 0.8f, 0f), 178.5f, 0.8f).copy(scapula = Vec3(0f, 3f, 0f))
                spec(req, mapOf("top" to top, "breath" to b), breathingSequence("top", "breath"), "top", eq, cam, prim, sec)
            }
        }
    }

    private fun pike(req: PatternRequest, style: String): MotionSpec {
        val eq = ArrayList<EquipmentItem>()
        val hz = 22f
        val hand = Vec3(30f, HAND_Y, hz)
        val elevated = style == "elevated"
        val pitch = 55f
        val r = Body.ARM_REACH - 1f
        val pivot: Vec3
        val legs: LimbPose
        if (elevated) {
            val boxX = hand.x - 70f
            eq += EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(boxX, 0f, 0f)), size = 60f)
            pivot = Vec3(boxX - 6f, 60f + ankleHeightAt(40f), 11f)
            legs = LimbPose(target = pivot, pole = Vec3(0f, -1f, 0f), endPitch = 40f, endYaw = 0f)
        } else {
            pivot = Vec3(hand.x - 105f, ankleHeightAt(pitch), 13f)
            legs = LimbPose.foot(pivot.x, 13f, 0f, pitch = pitch, knee = Vec3(0f, -1f, 0f))
        }
        val elbow = Vec3(0.3f, -0.6f, 1f)
        val arm = LimbPose.hand(hand, elbow = elbow)
        val proto = Pose(pelvis = Vec3.ZERO, neck = 14f, armR = arm, armL = arm, legR = legs, legL = legs)
        val len = legReach(if (elevated) 20f else 4f)
        val topS = hand + Vec3(if (elevated) 0.1f * r else -0.48f * r, if (elevated) 0.99f * r else 0.86f * r, -hand.z)
        val top = plankBody(proto, topS, pivot, len, eq, 95f, 178f).copy(effort = 0.4f)
        val botS = Vec3(hand.x - 3f, HAND_Y + if (elevated) 33f else 27f, 0f)
        val bottom = plankBody(proto.copy(neck = -4f), botS, pivot, len, eq, 95f, 178f).copy(effort = 1f)
        val t = Tempo.from(req.params, Tempo(ecc = 1.7f, pause = 0.3f, con = 1.1f, hold = 0.4f))
        return spec(req, mapOf("top" to top, "bottom" to bottom), lowerFirst("top", "bottom", t), "bottom", eq, Camera(yaw = 22f, pitch = 8f),
            primary = setOf(FRONT_DELTS, SIDE_DELTS), secondary = setOf(TRICEPS, CHEST))
    }

    // ================================================================== seated machine presses (chest press, dip machine), pec deck

    private fun machineChestPress(req: PatternRequest, style: String): MotionSpec {
        val p = req.params
        val cable = style == "cable"
        val (base, seatEq) = seatedOn(machine = !cable, angle = if (cable) 86f else 78f)
        val eq = ArrayList(seatEq)
        val sk = solve(base, eq)
        val sh = sk.shoulders[0]
        val s = midShoulder(sk)
        val hz = gripZ(p, 22f)
        val tilt = when (style) {
            "incline" -> 28f
            "decline" -> -22f
            else -> 0f
        }
        if (cable) {
            eq += cablesOrBands(req.copy(implement = Implement.CABLE), Vec3(s.x - 55f, 0f, 70f), sh.y, false)
        } else {
            eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(s.x - 40f, 0f, 0f)), size = 205f)
            for ((sg, id) in listOf(1f to HR, -1f to HL)) {
                eq += EquipmentItem("piv_$id", EquipmentKind.MARKER, Mount.Fixed(Vec3(s.x - 22f, s.y + 55f, 34f * sg)))
                eq += EquipmentItem(id, EquipmentKind.MACHINE_PAD, Mount.Anchored(if (sg > 0) BodyAnchor.HAND_R else BodyAnchor.HAND_L), size = 1.8f, length = 13f, link = "piv_$id")
            }
        }
        val reach = Body.ARM_REACH - 3f
        val dirOut = Vec3(cos(tilt.toRad()), kotlin.math.sin(tilt.toRad()), 0f)
        val outHand = Vec3(sh.x, sh.y - 6f, hz) + dirOut * sqrt(reach * reach - (hz - SHOULDER_Z) * (hz - SHOULDER_Z))
        val inHand = Vec3(sh.x + 20f, sh.y - 7f + tilt * 0.15f, hz + 12f)
        val elbow = Vec3(-0.6f, -0.6f, 0.9f)
        val pr = if (p.s("gripType", "pronated") == "neutral") 0f else 90f
        fun h(at: Vec3) = LimbPose.hand(at, elbow = elbow).copy(endYaw = pr)
        val keys = mapOf("in" to base.arms(h(inHand)).copy(effort = 0.5f), "out" to base.arms(h(outHand)).copy(effort = 1f))
        val t = Tempo.from(p, Tempo(ecc = 1.8f, pause = 0.3f, con = 1f, hold = 0.4f))
        return spec(req, keys, liftFirst("in", "out", t), "out", eq, Camera(yaw = 30f, pitch = 8f))
    }

    private fun dipMachine(req: PatternRequest): MotionSpec {
        val (base, seatEq) = seatedOn(machine = true, angle = 84f)
        val eq = ArrayList(seatEq)
        val sk = solve(base, eq)
        val sh = sk.shoulders[0]
        eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(sh.x - 40f, 0f, 0f)), size = 200f)
        for ((sg, id) in listOf(1f to HR, -1f to HL)) {
            eq += EquipmentItem("piv_$id", EquipmentKind.MARKER, Mount.Fixed(Vec3(sh.x - 36f, sh.y - 8f, 30f * sg)))
            eq += EquipmentItem(id, EquipmentKind.MACHINE_PAD, Mount.Anchored(if (sg > 0) BodyAnchor.HAND_R else BodyAnchor.HAND_L), size = 1.8f, length = 13f, link = "piv_$id")
        }
        val up = Vec3(sh.x + 10f, sh.y - 20f, 27f)
        val down = Vec3(sh.x + 2f, sh.y - straightArmDrop(2f, 6f, slack = 2f), 25f)
        val elbow = Vec3(-1f, -0.3f, 0.35f)
        val keys = mapOf("up" to base.arms(LimbPose.hand(up, elbow = elbow)).copy(effort = 0.5f), "down" to base.arms(LimbPose.hand(down, elbow = elbow)).copy(effort = 1f))
        return spec(req, keys, liftFirst("up", "down", Tempo.from(req.params, Tempo(ecc = 1.7f, pause = 0.3f, con = 1f, hold = 0.4f))), "down", eq,
            Camera(yaw = 30f, pitch = 8f), primary = setOf(TRICEPS), secondary = setOf(CHEST, FRONT_DELTS))
    }

    private fun pecDeck(req: PatternRequest): MotionSpec {
        val (base, seatEq) = seatedOn(machine = true, angle = 84f)
        val eq = ArrayList(seatEq)
        val sk = solve(base, eq)
        eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(sk.pelvis.x - 36f, 0f, 0f)), size = 205f, length = 30f)
        for ((sg, id) in listOf(1f to HR, -1f to HL)) {
            eq += EquipmentItem("piv_$id", EquipmentKind.MARKER, Mount.Fixed(Vec3(sk.shoulders[0].x - 6f, sk.shoulders[0].y + 30f, 10f * sg)))
            eq += EquipmentItem(id, EquipmentKind.MACHINE_PAD, Mount.Anchored(if (sg > 0) BodyAnchor.HAND_R else BodyAnchor.HAND_L), size = 1.8f, length = 14f, link = "piv_$id")
        }
        fun arms(flex: Float, abd: Float, eff: Float) = base.arms(LimbPose.armFk(flex = flex, abd = abd, bend = 24f, rot = -10f, pronation = 90f)).copy(effort = eff)
        val keys = mapOf("open" to arms(8f, 82f, 0.4f), "mid" to arms(48f, 52f, 0.8f), "closed" to arms(76f, 12f, 1f))
        return spec(req, keys, liftFirst("open", "closed", Tempo.from(req.params, Tempo(ecc = 1.8f, pause = 0.3f, con = 1.1f, hold = 0.5f)), viaUp = listOf("mid")), "mid", eq,
            Camera(yaw = 58f, pitch = 10f))
    }

    // ================================================================== standing presses: cable / band / landmine / svend

    private fun standingPress(req: PatternRequest): MotionSpec {
        val p = req.params
        val oneSide = sideOf(p) == SideMode.ONE
        val base = staggered()
        val eq = ArrayList<EquipmentItem>()
        val sk = solve(base, eq)
        val sh = sk.shoulders[0]
        if (req.implement == Implement.BAND) {
            eq += cablesOrBands(req, Vec3(sh.x - 70f, sh.y - 6f, 40f), 0f, oneSide)
        } else {
            eq += cablesOrBands(req.copy(implement = Implement.CABLE), Vec3(sh.x - 60f, 0f, 62f), sh.y - 4f, oneSide)
        }
        val hz = gripZ(p, 18f)
        val reach = Body.ARM_REACH - 3f
        val outHand = Vec3(sh.x + sqrt(reach * reach - (hz - SHOULDER_Z) * (hz - SHOULDER_Z) - 36f), sh.y - 6f, hz)
        val inHand = Vec3(sh.x + 20f, sh.y - 7f, hz + 12f)
        val elbow = Vec3(-0.6f, -0.6f, 0.9f)
        val rest = LimbPose.armFk(flex = 8f, abd = 10f, bend = 14f)
        fun h(at: Vec3) = LimbPose.hand(at, elbow = elbow).copy(endYaw = 90f)
        val keys = mapOf(
            "in" to base.armsLR(h(inHand), if (oneSide) rest else h(inHand)).copy(effort = 0.5f),
            "out" to base.armsLR(h(outHand), if (oneSide) rest else h(outHand)).copy(effort = 1f, twist = if (oneSide) 8f else 0f),
        )
        return spec(req, keys, liftFirst("in", "out", Tempo.from(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 1f, hold = 0.4f))), "out", eq, Camera(yaw = 28f, pitch = 6f))
    }

    /** Svend press: a plate squeezed between the palms, pressed out from the chest. */
    private fun svend(req: PatternRequest): MotionSpec {
        val base = standing(14f)
        val eq = arrayListOf(EquipmentItem("plate", EquipmentKind.PLATE, Mount.Anchored(BodyAnchor.HANDS), size = 16f))
        val sk = solve(base, eq)
        val sh = sk.shoulders[0]
        val inHand = Vec3(sh.x + 16f, sh.y - 10f, 4f)
        val outHand = Vec3(sh.x + sqrt((Body.ARM_REACH - 2f).let { it * it } - 15f * 15f - 100f), sh.y - 8f, 4f)
        val elbow = Vec3(-0.3f, -1f, 0.8f)
        fun h(at: Vec3) = LimbPose.hand(at, elbow = elbow).copy(endYaw = 90f)
        val keys = mapOf("in" to base.arms(h(inHand)).copy(effort = 0.6f), "out" to base.arms(h(outHand)).copy(effort = 1f))
        return spec(req, keys, liftFirst("in", "out", Tempo(ecc = 1.4f, pause = 0.3f, con = 1.2f, hold = 0.6f)), "out", eq, Camera(yaw = 32f, pitch = 6f),
            primary = setOf(CHEST), secondary = setOf(FRONT_DELTS, TRICEPS))
    }

    /**
     * Landmine presses: the bar runs from a floor pivot to the hands. The LANDMINE item draws the bar from
     * its pivot to a marker; the marker is kept 45 cm before the hands (towards the pivot) so the loaded
     * sleeve ends at the hands.
     */
    private fun landmine(req: PatternRequest, style: String, chest: Boolean): MotionSpec {
        val p = req.params
        val jammer = style == "jammer"
        val kneel = style == "half_kneeling"
        val oneSide = sideOf(p) == SideMode.ONE || (!jammer && !chest)
        val base0 = when {
            kneel -> halfKneeling()
            jammer -> standing(stanceZ(p, 16f), bend = 5f)
            else -> staggered()
        }
        val pivot = Vec3(base0.pelvis.x + 170f, 0f, 0f)
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("lm", EquipmentKind.LANDMINE, Mount.Fixed(pivot), link = "lm_end")
        eq += EquipmentItem("lm_end", EquipmentKind.MARKER, Mount.Keyed(Vec3.ZERO))
        val bottomPose = if (jammer) base0.shift(Vec3(-2f, -12f, 0f)).copy(lean = 18f) else base0
        val shIn = solve(bottomPose, eq).shoulders[0]
        val sh = solve(base0, eq).shoulders[0]
        val hz = if (oneSide) 10f else 12f
        val handIn = Vec3(shIn.x + 21f, shIn.y - 6f, hz)
        // Pressing along the bar's arc: the hands move on the circle round the pivot, up and towards it.
        val radius = Vec3(handIn.x, handIn.y, 0f).distanceTo(pivot)
        val th0 = asinOf((handIn.y - pivot.y) / radius)
        val outFrom = Vec3(sh.x, sh.y, hz)
        fun onArc(th: Float) = pivot + Vec3(-cos(th.toRad()), kotlin.math.sin(th.toRad()), 0f) * radius + Vec3(0f, 0f, hz)
        var lo = th0; var hi = th0 + 40f
        val r = Body.ARM_REACH - 2.5f
        repeat(24) {
            val m = (lo + hi) / 2f
            if (onArc(m).distanceTo(outFrom) <= r) lo = m else hi = m
        }
        val handOut = onArc(lo)
        val elbow = Vec3(-0.4f, -1f, 0.6f)
        val rest = LimbPose.armFk(flex = 10f, abd = 12f, bend = 20f)
        fun h(at: Vec3) = LimbPose.hand(at, elbow = elbow).copy(endYaw = 0f)
        fun marker(hand: Vec3) = mapOf("lm_end" to Vec3(hand.x, hand.y, 0f) - (Vec3(hand.x, hand.y, 0f) - pivot).normalized() * 45f)
        val inPose = bottomPose.armsLR(h(handIn), if (oneSide) rest else h(handIn)).copy(equipment = marker(handIn), effort = 0.5f)
        val outPose = base0.copy(lean = base0.lean + 6f).armsLR(h(handOut), if (oneSide) rest else h(handOut)).copy(equipment = marker(handOut), effort = 1f)
        val keys = mapOf("in" to inPose, "out" to outPose)
        val prim = if (chest) setOf(CHEST) else setOf(FRONT_DELTS)
        val sec = if (chest) setOf(FRONT_DELTS, TRICEPS) else setOf(TRICEPS, CHEST)
        return spec(req, keys, liftFirst("in", "out", Tempo.from(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 1f, hold = 0.4f))), "out", eq, Camera(yaw = 34f, pitch = 8f), prim, sec)
    }

    private fun asinOf(y: Float) = Math.toDegrees(kotlin.math.asin(y.coerceIn(-1f, 1f).toDouble())).toFloat()

    /** Log clean and press: log from the floor to the chest, then overhead. */
    private fun logPress(req: PatternRequest): MotionSpec {
        val eq = arrayListOf(EquipmentItem("log", EquipmentKind.SANDBAG, Mount.Keyed(Vec3(8f, 15f, 0f))))
        val feet = LimbPose.foot(0f, 16f, 12f, knee = Vec3(1f, 0f, 0.25f))
        val hands = LimbPose.hand(Vec3(0f, -2f, 14f), TargetSpace.EQUIPMENT, "log", elbow = Vec3(-0.6f, -1f, 0.4f)).copy(endYaw = 0f)
        val stand = standing(16f).copy(legR = feet, legL = feet)
        val ssk = solve(stand, eq)
        val s = midShoulder(ssk)
        // Floor: hips back, log at the shins.
        var floor = Pose(pelvis = Vec3(-22f, 62f, 0f), lean = 48f, neck = -20f, legR = feet, legL = feet).arms(hands)
        val fs = midShoulder(solve(floor, eq))
        floor = floor.copy(equipment = mapOf("log" to Vec3(fs.x + 4f, fs.y - straightArmDrop(4f, 0f, slack = 2f) + 2f, 0f)), effort = 0.7f, reachAssist = true)
        val rack = stand.arms(LimbPose.hand(Vec3(0f, -2f, 14f), TargetSpace.EQUIPMENT, "log", elbow = Vec3(1f, -0.8f, 0.3f))).copy(equipment = mapOf("log" to Vec3(s.x + 18f, s.y + 1f, 0f)), effort = 0.6f, reachAssist = true)
        val top = stand.arms(LimbPose.hand(Vec3(0f, -2f, 14f), TargetSpace.EQUIPMENT, "log", elbow = Vec3(0f, -0.3f, 1f))).copy(equipment = mapOf("log" to Vec3(s.x + 3f, s.y + straightArmDrop(3f, 0f, slack = 1f) + 2f, 0f)), effort = 1f, reachAssist = true)
        val keys = mapOf("floor" to floor, "rack" to rack, "top" to top)
        val seq = listOf(Step("floor", 0.5f), Step("rack", 1.1f), Step("rack", 0.4f), Step("top", 1f), Step("top", 0.5f), Step("rack", 1f), Step("floor", 1.2f))
        return spec(req, keys, seq, "rack", eq, Camera(yaw = 30f, pitch = 6f), primary = setOf(FRONT_DELTS, SIDE_DELTS), secondary = setOf(TRICEPS, QUADS, GLUTES))
    }

    // ================================================================== standing chest flies, isometric squeeze, ring / strap flies

    private fun standingFly(req: PatternRequest, style: String): MotionSpec {
        val p = req.params
        val single = style == "single" || style == "around" || sideOf(p) == SideMode.ONE
        val pulleyH = when (style) {
            "high" -> 200f
            "low" -> 22f
            else -> 150f
        }
        val band = req.implement == Implement.BAND || style == "band"
        val base = Pose(pelvis = Vec3(0f, minOf(hipHeightOver(22f, Body.ANKLE_HEIGHT, 13f, 0f, 8f), hipHeightOver(-24f, 11f, 13f, 0f, 8f)), 0f),
            lean = if (style == "low") 6f else 14f, neck = -6f, legR = LimbPose.foot(22f, 13f, 6f), legL = LimbPose.foot(-24f, 13f, 10f, pitch = 18f))
        val eq = ArrayList<EquipmentItem>()
        val sk = solve(base, eq)
        val sh = sk.shoulders[0]
        if (band) {
            eq += cablesOrBands(req.copy(implement = Implement.BAND), Vec3(-30f, sh.y - 4f, 95f), 0f, single)
        } else {
            eq += cablesOrBands(req.copy(implement = Implement.CABLE), Vec3(-18f, 0f, 100f), pulleyH, single)
        }
        val bend = if (style == "around") 40f else 24f
        val reach = run {
            val a = Body.UPPER_ARM; val b = Body.FOREARM + Body.GRIP
            sqrt(a * a + b * b + 2f * a * b * cos(bend.toRad())) - 0.5f
        }
        val openY = when (style) {
            "high" -> 0.45f
            "low" -> -0.6f
            else -> 0.05f
        }
        val closeTo = when (style) {
            "high" -> Vec3(sh.x + 40f, sh.y - 42f, if (single) -8f else 6f)
            "low" -> Vec3(sh.x + 44f, sh.y + 6f, if (single) -6f else 6f)
            "around" -> Vec3(sh.x + 46f, sh.y - 12f, -14f)
            "single" -> Vec3(sh.x + 38f, sh.y - 26f, -8f)
            else -> Vec3(sh.x + 46f, sh.y - 16f, 6f)
        }
        val open = Vec3(-0.15f, openY, 1f).normalized()
        val closed = (closeTo - sh).normalized()
        fun slerp(t: Float): Vec3 {
            val dot = (open dot closed).coerceIn(-1f, 1f)
            val om = kotlin.math.acos(dot)
            val so = kotlin.math.sin(om)
            return (open * (kotlin.math.sin((1f - t) * om) / so) + closed * (kotlin.math.sin(t * om) / so)).normalized()
        }
        val elbow = Vec3(-0.55f, 0.35f, 0.8f)
        val rest = LimbPose.armFk(flex = 6f, abd = 12f, bend = 18f)
        fun at(t: Float, effort: Float): Pose {
            val h = sh + slerp(t) * reach
            val arm = LimbPose.hand(Vec3(h.x, h.y, h.z), elbow = elbow)
            return base.armsLR(arm, if (single) rest else arm).copy(effort = effort, twist = if (single) -8f * t else 0f)
        }
        val keys = mapOf("open" to at(0f, 0.3f), "a1" to at(0.34f, 0.6f), "a2" to at(0.67f, 0.9f), "closed" to at(1f, 1f))
        return spec(req, keys, liftFirst("open", "closed", Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1.1f, hold = 0.5f)), viaUp = listOf("a1", "a2")), "a2", eq,
            Camera(yaw = 60f, pitch = 7f), primary = setOf(CHEST), secondary = setOf(FRONT_DELTS))
    }

    private fun chestSqueeze(req: PatternRequest): MotionSpec {
        val base = standing(14f)
        val sk = solve(base, emptyList())
        val sh = sk.shoulders[0]
        val hand = Vec3(sh.x + 24f, sh.y - 14f, 1.5f)
        val arm = LimbPose.hand(hand, elbow = Vec3(-0.2f, -0.5f, 1f)).copy(endYaw = 90f)
        val a = base.arms(arm).copy(effort = 0.5f)
        val b = base.arms(LimbPose.hand(hand + Vec3(1.5f, 0f, -1f), elbow = Vec3(-0.2f, -0.4f, 1f)).copy(endYaw = 90f)).copy(effort = 1f, scapula = Vec3(1.5f, 0f, 0f))
        return spec(req, mapOf("a" to a, "b" to b), breathingSequence("a", "b", 3f), "b", emptyList(), Camera(yaw = 48f, pitch = 6f),
            primary = setOf(CHEST), secondary = setOf(FRONT_DELTS))
    }

    private fun ringFly(req: PatternRequest): MotionSpec {
        val eq = ArrayList<EquipmentItem>()
        val rings = req.implement == Implement.RINGS
        val anchorX = 70f
        if (rings) {
            for ((sg, id) in listOf(1f to HR, -1f to HL)) {
                eq += EquipmentItem("ring_$id", EquipmentKind.RINGS, Mount.Fixed(Vec3(anchorX, 250f, 30f * sg)), link = id)
                eq += EquipmentItem(id, EquipmentKind.MARKER, Mount.Anchored(if (sg > 0) BodyAnchor.HAND_R else BodyAnchor.HAND_L))
            }
        } else {
            eq += EquipmentItem("strap", EquipmentKind.SUSPENSION, Mount.Fixed(Vec3(anchorX + 80f, 235f, 0f)), link = "$HR,$HL")
            eq += EquipmentItem(HR, EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_R))
            eq += EquipmentItem(HL, EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_L))
        }
        val pitch = 30f
        val pivot = Vec3(-30f, ankleHeightAt(pitch), 12f)
        val feet = LimbPose.foot(pivot.x, 12f, 4f, pitch = pitch, knee = Vec3(1f, 0f, 0.1f))
        val len = legReach(3f)
        val proto = Pose(pelvis = Vec3.ZERO, neck = -6f, legR = feet, legL = feet)
        val probeSk = solve(proto.copy(lean = 40f), eq)
        val trunk = midShoulder(probeSk).distanceTo(probeSk.pelvis)
        val rigid = trunk + len - 3f
        val a = Vec3(pivot.x, pivot.y, 0f)
        val topS = onCircleY(a, rigid, 128f)
        val botS = onCircleY(a, rigid, 104f)
        val bend = 20f
        val reach = run {
            val u = Body.UPPER_ARM; val f = Body.FOREARM + Body.GRIP
            sqrt(u * u + f * f + 2f * u * f * cos(bend.toRad())) - 0.8f
        }
        fun withHands(s: Vec3, dir: Vec3, lo: Float, hi: Float, effort: Float): Pose {
            // Hands follow the shoulders (they hang in the straps): solve the body first, then reach out.
            val body = plankBody(proto, s, Vec3(pivot.x, pivot.y, pivot.z), len, eq, lo, hi)
            val sk = solve(body, eq)
            val sh = sk.shoulders[0]
            val h = sh + (sk.chestFrame * dir).normalized() * reach
            val arm = LimbPose.hand(Vec3(h.x, h.y, kotlin.math.abs(h.z)), elbow = Vec3(-0.5f, 0.2f, 0.8f))
            return body.arms(arm).copy(effort = effort)
        }
        val top = withHands(topS, Vec3(1f, -0.05f, -0.28f), 5f, 75f, 0.4f)
        val bottom = withHands(botS, Vec3(0.25f, 0.05f, 1f), 5f, 85f, 1f)
        return spec(req, mapOf("top" to top, "bottom" to bottom), lowerFirst("top", "bottom", Tempo.from(req.params, Tempo(ecc = 2f, pause = 0.3f, con = 1.2f, hold = 0.4f))), "bottom", eq,
            Camera(yaw = 40f, pitch = 8f), primary = setOf(CHEST), secondary = setOf(FRONT_DELTS, ABS))
    }
}
