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
 * Core and carry patterns.
 *
 * Templates for: CORE_ANTI_EXTENSION, CORE_ANTI_ROTATION, CORE_LATERAL, CORE_FLEXION, CORE_ROTATION, CARRY. Each `build` turns a [PatternRequest] into a [MotionSpec]; `variantOf`
 * picks the template variant for a catalog row (keyword rules on its catalogKey / familyKey), used by
 * [MotionDerivation] when the row has no explicit spec. Shared geometry helpers: TemplateKit.kt.
 */
internal object CorePatterns {

    fun build(req: PatternRequest): MotionSpec = when (req.pattern) {
        MovementPattern.CORE_ANTI_EXTENSION -> if (req.variant == null && (req.position ?: BodyPosition.PLANK) == BodyPosition.PLANK && (req.implement ?: Implement.BODYWEIGHT) == Implement.BODYWEIGHT) plank(req) else unsupported(req)
        else -> unsupported(req)
    }

    fun variantOf(row: MotionRow): String? = null

    // ------------------------------------------------------------------ plank (core anti-extension, prone hold)

    private fun plank(req: PatternRequest): MotionSpec {
        val p = req.params
        val footPitch = p.f("footPitch", 72f)
        val eq = listOf(EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(-50f, 0f, 0f)), length = 200f))
        val shoulder = Vec3(0f, 4.5f + Body.UPPER_ARM + 1f, 0f)
        val hands = LimbPose.hand(Vec3(30f, 4f, 8f), elbow = Vec3(1f, -0.9f, 0.15f))
        // Ankle height when standing on the toes at this pitch.
        val ff = Mat3.rotZ(-footPitch)
        val ankleY = -minOf((ff * Body.HEEL).y, (ff * Body.BALL).y, (ff * Body.TOE).y)
        val length = Body.LUMBAR + Body.THORACIC + Body.LEG_REACH
        val slope = Math.toDegrees(kotlin.math.atan2((shoulder.y - ankleY).toDouble(), length.toDouble())).toFloat()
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

}
