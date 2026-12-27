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
 * Hip-hinge and leg-isolation patterns.
 *
 * Templates for: HINGE, LEG_ISOLATION. Each `build` turns a [PatternRequest] into a [MotionSpec]; `variantOf`
 * picks the template variant for a catalog row (keyword rules on its catalogKey / familyKey), used by
 * [MotionDerivation] when the row has no explicit spec. Shared geometry helpers: TemplateKit.kt.
 */
internal object HingePatterns {

    fun build(req: PatternRequest): MotionSpec = when (req.pattern) {
        MovementPattern.HINGE -> when {
            req.variant != null -> unsupported(req)
            req.position == BodyPosition.SUPINE && (req.implement ?: Implement.BARBELL) == Implement.BARBELL -> hipThrust(req)
            req.position == BodyPosition.STANDING && (req.implement ?: Implement.BARBELL) == Implement.BARBELL -> deadlift(req)
            else -> unsupported(req)
        }
        else -> unsupported(req)
    }

    fun variantOf(row: MotionRow): String? = null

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

}
