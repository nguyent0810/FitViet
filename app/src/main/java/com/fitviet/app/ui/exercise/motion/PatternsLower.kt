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
 * Lower-body movement patterns: squats, lunges / single-leg work, calf raises.
 *
 * Templates for: SQUAT, LUNGE, CALF. Each `build` turns a [PatternRequest] into a [MotionSpec]; `variantOf`
 * picks the template variant for a catalog row (keyword rules on its catalogKey / familyKey), used by
 * [MotionDerivation] when the row has no explicit spec. Shared geometry helpers: TemplateKit.kt.
 */
internal object LowerPatterns {

    fun build(req: PatternRequest): MotionSpec = when (req.pattern) {
        MovementPattern.SQUAT -> if ((req.implement ?: Implement.BARBELL) == Implement.BARBELL && req.variant == null) squat(req) else unsupported(req)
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
