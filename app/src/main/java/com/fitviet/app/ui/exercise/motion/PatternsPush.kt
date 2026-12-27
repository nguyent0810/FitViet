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

    fun build(req: PatternRequest): MotionSpec = when (req.pattern) {
        MovementPattern.HORIZONTAL_PUSH -> if (req.variant == null && (req.position ?: BodyPosition.SUPINE) == BodyPosition.SUPINE && (req.implement ?: Implement.BARBELL) == Implement.BARBELL) benchPress(req) else unsupported(req)
        MovementPattern.VERTICAL_PUSH -> if (req.variant == null && (req.position ?: BodyPosition.STANDING) == BodyPosition.STANDING && (req.implement ?: Implement.BARBELL) == Implement.BARBELL) overheadPress(req) else unsupported(req)
        MovementPattern.CHEST_FLY -> if (req.variant == null && (req.position ?: BodyPosition.STANDING) == BodyPosition.STANDING && (req.implement ?: Implement.CABLE) == Implement.CABLE) cableFly(req) else unsupported(req)
        else -> unsupported(req)
    }

    fun variantOf(row: MotionRow): String? = null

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

}
