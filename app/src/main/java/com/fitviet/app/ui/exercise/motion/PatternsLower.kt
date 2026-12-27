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
 * Lower-body movement patterns.
 *
 * Templates for: SQUAT, HINGE, LUNGE, CALF, LEG_ISOLATION. Each `build` turns a [PatternRequest] into a [MotionSpec]; `variantOf`
 * picks the template variant for a catalog row (keyword rules on its catalogKey / familyKey), used by
 * [MotionDerivation] when the row has no explicit spec. Shared geometry helpers: TemplateKit.kt.
 */
internal object LowerPatterns {

    fun build(req: PatternRequest): MotionSpec = when (req.pattern) {
        MovementPattern.SQUAT -> if ((req.implement ?: Implement.BARBELL) == Implement.BARBELL && req.variant == null) squat(req) else unsupported(req)
        MovementPattern.HINGE -> when {
            req.variant != null -> unsupported(req)
            (req.position ?: BodyPosition.SUPINE) == BodyPosition.SUPINE && (req.implement ?: Implement.BARBELL) == Implement.BARBELL -> hipThrust(req)
            (req.position ?: BodyPosition.STANDING) == BodyPosition.STANDING && (req.implement ?: Implement.BARBELL) == Implement.BARBELL -> deadlift(req)
            else -> unsupported(req)
        }
        MovementPattern.LUNGE -> if (req.variant == null && (req.position ?: BodyPosition.LUNGE_STANCE) == BodyPosition.LUNGE_STANCE && (req.implement ?: Implement.DUMBBELL) == Implement.DUMBBELL) lunge(req) else unsupported(req)
        else -> unsupported(req)
    }

    fun variantOf(row: MotionRow): String? = null

    // ------------------------------------------------------------------ squat

    private fun squat(req: PatternRequest): MotionSpec {
        val p = req.params
        val implement = req.implement ?: Implement.BARBELL
        val front = p.s("barPosition", "back") == "front"
        val stance = p.f("stanceWidth", 17f)
        val toeOut = p.f("toeOut", 20f)
        val depth = p.f("depth", 41f)
        val lean = p.f("leanBottom", if (implement != Implement.BARBELL) 30f else if (front) 22f else 41f)
        val knee = Vec3(1f, 0f, tan(toeOut.toRad()) + 0.05f)
        val feet = LimbPose.foot(0f, stance, toeOut, knee = knee)
        val midfoot = MIDFOOT * cos(toeOut.toRad())
        val eq = ArrayList<EquipmentItem>()
        val armsTop: LimbPose
        val armsBottom: LimbPose
        when (implement) {
            Implement.BARBELL -> {
                eq += EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(if (front) BodyAnchor.FRONT_RACK else BodyAnchor.UPPER_BACK))
                armsTop = if (front) {
                    LimbPose.hand(Vec3(0f, 0f, p.f("gripWidth", 24f)), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(1f, -0.25f, 0.25f))
                } else {
                    LimbPose.hand(Vec3(0f, 0f, p.f("gripWidth", 40f)), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-0.9f, -1f, 0.25f))
                }
                armsBottom = armsTop
            }
            else -> {
                armsTop = LimbPose.armFk(flex = 8f, abd = 8f, bend = 10f)
                armsBottom = LimbPose.armFk(flex = 82f, abd = 6f, bend = 8f)
            }
        }
        fun balanceX(sk: Skeleton): Float = sk.equipment(BAR)?.position?.x ?: ((sk.pelvis.x + midShoulder(sk).x) / 2f)
        fun place(pose: Pose): Pose {
            var q = pose
            repeat(3) {
                val sk = solve(q, eq)
                q = q.shift(Vec3(midfoot - balanceX(sk), 0f, 0f))
            }
            return q
        }
        var top = Pose(pelvis = Vec3(0f, Body.HIP_HEIGHT - 3f, 0f), lean = 4f, neck = -3f, legR = feet, legL = feet, armR = armsTop, armL = armsTop, effort = 0.15f)
        top = place(top)
        top = top.copy(pelvis = Vec3(top.pelvis.x, hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, top.pelvis.x, 6f), 0f))
        top = place(top)
        val bottom = place(
            Pose(pelvis = Vec3(-15f, depth, 0f), lean = lean, neck = -lean * 0.35f, legR = feet, legL = feet, armR = armsBottom, armL = armsBottom, effort = 1f),
        )
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("top" to top, "bottom" to bottom),
            sequence = lowerFirst("top", "bottom", Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1.1f, hold = 0.6f))),
            staticPose = "bottom",
            camera = Camera(yaw = if (implement == Implement.BARBELL) 28f else 26f, pitch = 8f),
            equipment = eq,
            primary = setOf(QUADS, GLUTES),
            secondary = setOf(ADDUCTORS, HAMSTRINGS, LOWER_BACK),
        )
    }

    // ------------------------------------------------------------------ deadlift (hinge, standing)

    private fun deadlift(req: PatternRequest): MotionSpec {
        val p = req.params
        val stance = p.f("stanceWidth", 13f)
        val toeOut = p.f("toeOut", 8f)
        val grip = p.f("gripWidth", 27f)
        val plateR = p.f("plateRadius", 22.5f)
        val barX = MIDFOOT * cos(toeOut.toRad())
        val feet = LimbPose.foot(0f, stance, toeOut, knee = Vec3(1f, 0f, 0.15f))
        val eq = listOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Keyed(Vec3(barX, plateR, 0f)), size = plateR))
        val hands = LimbPose.hand(Vec3(0f, 0f, grip), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-1f, 0f, 0.3f))
        val dz = grip - Body.SHOULDER_IN_CHEST.z

        /** Hinge position with the bar at [barY], shoulders [ahead] of the bar, trunk at [lean]. */
        fun hingeAt(barY: Float, ahead: Float, lean: Float, effort: Float, neck: Float): Pose {
            val proto = Pose(pelvis = Vec3.ZERO, lean = lean, neck = neck, legR = feet, legL = feet, armR = hands, armL = hands,
                equipment = mapOf(BAR to Vec3(barX, barY, 0f)), effort = effort, reachAssist = true)
            val shoulderTarget = Vec3(barX + ahead, barY + straightArmDrop(ahead, dz, slack = 0.3f), 0f)
            val s = midShoulder(solve(proto.copy(reachAssist = false), eq))
            return proto.shift(shoulderTarget - s)
        }

        /** The trunk angle that puts the knee [kneeAhead] cm in front of the bar (shins against it at the floor). */
        fun hinge(barY: Float, ahead: Float, kneeAhead: Float, effort: Float, neck: Float): Pose {
            var lo = 25f; var hi = 85f
            repeat(28) {
                val mid = (lo + hi) / 2f
                val knee = solve(hingeAt(barY, ahead, mid, effort, neck).copy(reachAssist = false), eq).limb(Limb.LEG_R).mid.x
                // More lean lifts the hips and draws the knees back.
                if (knee - barX > kneeAhead) lo = mid else hi = mid
            }
            return hingeAt(barY, ahead, (lo + hi) / 2f, effort, neck)
        }
        val kneeH = p.f("kneeHeight", 50f)
        val floor = hinge(plateR, p.f("shoulderAhead", 4f), p.f("kneeAhead", 3f), 0.6f, -24f)
        val shin = hinge(lerp(plateR, kneeH, 0.5f), 3f, -2f, 0.9f, -21f)
        val kneePass = hinge(kneeH, 2f, -6f, 1f, -18f)
        val thigh = hinge(lerp(kneeH, 78f, 0.45f), -1.5f, -8f, 0.9f, -10f)
        // Lockout: standing tall, bar resting on the thighs, shoulders a little behind it.
        var lock = Pose(pelvis = Vec3(barX - 10.5f, 0f, 0f), lean = -2f, legR = feet, legL = feet, armR = hands, armL = hands, effort = 0.5f)
        lock = lock.copy(pelvis = Vec3(lock.pelvis.x, hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, lock.pelvis.x, 3f), 0f))
        val s = midShoulder(solve(lock, eq))
        lock = lock.copy(equipment = mapOf(BAR to Vec3(barX, s.y - straightArmDrop(barX - s.x, dz), 0f)), reachAssist = true)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("floor" to floor, "shin" to shin, "knee" to kneePass, "thigh" to thigh, "lockout" to lock),
            sequence = liftFirst("floor", "lockout", Tempo.from(p, Tempo(ecc = 1.6f, pause = 0.6f, con = 1.4f, hold = 0.5f)), viaUp = listOf("shin", "knee", "thigh")),
            staticPose = "knee",
            camera = Camera(yaw = 30f, pitch = 8f),
            equipment = eq,
            primary = setOf(GLUTES, HAMSTRINGS, LOWER_BACK),
            secondary = setOf(QUADS, TRAPS, FOREARMS, LATS),
        )
    }

    // ------------------------------------------------------------------ hip thrust (hinge, supine)

    private fun hipThrust(req: PatternRequest): MotionSpec {
        val p = req.params
        val benchH = p.f("benchHeight", 40f)
        val plateR = p.f("plateRadius", 22.5f)
        val stance = p.f("stanceWidth", 17f)
        val benchX = -10f
        val edge = benchX + 14f
        val implement = req.implement ?: Implement.BARBELL
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(benchX, 0f, 0f), yaw = 90f), size = benchH, length = 110f)
        if (implement == Implement.BARBELL) eq += EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.HIPS, Vec3(4.5f, 0f, 0f)), size = plateR)
        val pin = Pin(BodyAnchor.UPPER_BACK, Vec3(edge - 2f, benchH + 4.5f, 0f))
        val arms = if (implement == Implement.BARBELL) {
            LimbPose.hand(Vec3(0f, 0f, p.f("gripWidth", 34f)), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-0.2f, 0.2f, 1f))
        } else {
            LimbPose.armFk(flex = 0f, abd = 50f, bend = 5f)
        }
        val knee = Vec3(0.25f, 1f, 0.3f)
        var top = Pose(pelvis = Vec3.ZERO, lean = p.f("leanTop", -84f), neck = 28f, pin = pin, armR = arms, armL = arms, effort = 1f)
        val hip = solve(top, eq).pelvis
        val feet = LimbPose.foot(hip.x + p.f("footForward", 41f), stance, 12f, knee = knee)
        top = top.legs(feet)
        // Bottom: drop the hips until the plates touch the floor (or a set trunk angle with no bar).
        fun barY(lean: Float) = solve(top.copy(lean = lean, neck = 40f), eq).equipment(BAR)?.position?.y ?: 1000f
        var lo = -80f; var hi = -20f
        repeat(24) {
            val mid = (lo + hi) / 2f
            if (barY(mid) > plateR + 1.5f) lo = mid else hi = mid
        }
        val bottomLean = if (implement == Implement.BARBELL) lo else -40f
        val bottom = top.copy(lean = bottomLean, neck = 40f, effort = 0.3f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("bottom" to bottom, "top" to top),
            sequence = liftFirst("bottom", "top", Tempo.from(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 1f, hold = 0.7f))),
            staticPose = "top",
            camera = Camera(yaw = 24f, pitch = 10f),
            equipment = eq,
            primary = setOf(GLUTES),
            secondary = setOf(HAMSTRINGS, QUADS, ADDUCTORS),
        )
    }

    // ------------------------------------------------------------------ lunge

    private fun lunge(req: PatternRequest): MotionSpec {
        val p = req.params
        val implement = req.implement ?: Implement.DUMBBELL
        val width = p.f("stanceWidth", 11f)
        val stride = p.f("stride", 64f)
        val eq = ArrayList<EquipmentItem>()
        val arms = LimbPose.armFk(flex = 0f, abd = 7f, bend = 6f, pronation = 90f)
        if (implement == Implement.DUMBBELL) {
            eq += EquipmentItem("db_r", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_R))
            eq += EquipmentItem("db_l", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_L))
        }
        val standFoot = LimbPose.foot(0f, width, 8f)
        val standY = hipHeightOver(0f, Body.ANKLE_HEIGHT, width, -2f, 5f)
        val stand = Pose(pelvis = Vec3(-2f, standY, 0f), lean = 2f, armR = arms, armL = arms, legR = standFoot, legL = standFoot, effort = 0.1f)
        val lift = stand.copy(
            pelvis = Vec3(6f, standY - 2.5f, 0f),
            lean = 4f,
            legR = LimbPose(target = Vec3(26f, 24f, width + 1f), pole = Vec3(1f, 0.4f, 0.12f), endPitch = 8f, endYaw = 8f),
            legL = LimbPose.foot(0f, width, 8f),
            effort = 0.3f,
        )
        val frontFoot = LimbPose.foot(stride - 4f, width + 1f, 8f, knee = Vec3(1f, 0f, 0.1f))
        val backFoot = LimbPose.foot(-30f, width, 4f, pitch = 70f, knee = Vec3(1f, -0.5f, 0.05f))
        val bottom = stand.copy(
            pelvis = Vec3(p.f("pelvisX", 18f), p.f("depth", 52f), 0f),
            lean = 6f,
            legR = frontFoot,
            legL = backFoot,
            effort = 1f,
        )
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("stand" to stand, "lift" to lift, "bottom" to bottom),
            sequence = listOf(
                Step("stand", 0.5f),
                Step("bottom", p.f("ecc", 1.9f), Easing.IN_OUT, listOf("lift")),
                Step("bottom", p.f("pause", 0.3f)),
                Step("stand", p.f("con", 1.2f), Easing.IN_OUT, listOf("lift")),
            ),
            staticPose = "bottom",
            camera = Camera(yaw = 24f, pitch = 8f),
            equipment = eq,
            primary = setOf(QUADS, GLUTES),
            secondary = setOf(HAMSTRINGS, ADDUCTORS, CALVES),
        )
    }

}
