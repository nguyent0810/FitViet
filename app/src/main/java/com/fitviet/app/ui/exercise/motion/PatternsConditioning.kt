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
 * Conditioning and power patterns: plyometrics, olympic lifts, cardio.
 *
 * Templates for: PLYOMETRIC, OLYMPIC, CARDIO. Each `build` turns a [PatternRequest] into a [MotionSpec]; `variantOf`
 * picks the template variant for a catalog row (keyword rules on its catalogKey / familyKey), used by
 * [MotionDerivation] when the row has no explicit spec. Shared geometry helpers: TemplateKit.kt.
 */
internal object ConditioningPatterns {

    fun build(req: PatternRequest): MotionSpec = when (req.pattern) {
        MovementPattern.PLYOMETRIC, MovementPattern.CARDIO -> if (req.variant == "burpee") burpee(req) else unsupported(req)
        else -> unsupported(req)
    }

    fun variantOf(row: MotionRow): String? = when {
        row.key == "burpee" -> "burpee"
        else -> null
    }

    // ------------------------------------------------------------------ burpee (plyometric)

    private fun burpee(req: PatternRequest): MotionSpec {
        val p = req.params
        val width = 12f
        val standFoot = LimbPose.foot(0f, width, 8f)
        val standY = hipHeightOver(0f, Body.ANKLE_HEIGHT, width, -1f, 5f)
        val hang = LimbPose.armFk(flex = 4f, abd = 8f, bend = 10f)
        val stand = Pose(pelvis = Vec3(-1f, standY, 0f), lean = 2f, legR = standFoot, legL = standFoot, armR = hang, armL = hang, effort = 0.2f)
        val handsDown = LimbPose.hand(Vec3(34f, 4.5f, 17f), elbow = Vec3(-1f, 0f, 0.3f))
        val crouchFoot = LimbPose.foot(0f, width + 3f, 15f, pitch = 26f, knee = Vec3(1f, 0f, 0.3f))
        // Shoulders stay over the hands from the crouch through the plank, so the planted hands stay reachable.
        val shoulder = Vec3(34f, 4.5f + straightArmDrop(0f, 17f - Body.SHOULDER_IN_CHEST.z, slack = 1.5f), 0f)
        fun overHands(proto: Pose) = proto.shift(shoulder - midShoulder(solve(proto, emptyList())))
        val crouch = overHands(Pose(pelvis = Vec3.ZERO, lean = 58f, neck = -22f, legR = crouchFoot, legL = crouchFoot, armR = handsDown, armL = handsDown, effort = 0.6f))
        // High plank: body straight, on the toes.
        val pitch = 68f
        val ff = Mat3.rotZ(-pitch)
        val ankleY = -minOf((ff * Body.HEEL).y, (ff * Body.BALL).y, (ff * Body.TOE).y)
        val length = Body.LUMBAR + Body.THORACIC + Body.LEG_REACH
        val slope = Math.toDegrees(kotlin.math.atan2((shoulder.y - ankleY).toDouble(), length.toDouble())).toFloat()
        var plank = overHands(Pose(pelvis = Vec3.ZERO, lean = 90f - slope, neck = -8f, armR = handsDown, armL = handsDown, effort = 1f))
        val psk = solve(plank, emptyList())
        val reach = legReach(3f)
        val ankleX = psk.pelvis.x - sqrt((reach * reach - (psk.pelvis.y - ankleY) * (psk.pelvis.y - ankleY)).coerceAtLeast(1f))
        val plankFoot = LimbPose.foot(ankleX, width, 0f, pitch = pitch, knee = Vec3(0f, -1f, 0f))
        plank = plank.legs(plankFoot)
        // Mid-jump between crouch and plank: hips high, feet off the floor.
        val kickFoot = LimbPose(target = Vec3(lerp(0f, ankleX, 0.62f), 30f, width), pole = Vec3(-0.2f, -1f, 0.1f), endPitch = 58f, endYaw = 6f)
        val kick = overHands(Pose(pelvis = Vec3.ZERO, lean = lerp(58f, 90f - slope, 0.5f) + 4f, neck = -14f, legR = kickFoot, legL = kickFoot, armR = handsDown, armL = handsDown, effort = 0.8f))
        val reachUp = LimbPose.armFk(flex = 95f, abd = 12f, bend = 12f)
        val rise = Pose(pelvis = Vec3(-4f, standY - 18f, 0f), lean = 24f, neck = -8f, legR = standFoot, legL = standFoot, armR = reachUp, armL = reachUp, effort = 0.8f)
        val up = LimbPose.armFk(flex = 168f, abd = 16f, bend = 8f)
        val jumpFoot = LimbPose(target = Vec3(2f, -78f, width), space = TargetSpace.PELVIS, pole = Vec3(1f, 0f, 0.1f), endPitch = 45f, endYaw = 8f)
        val jump = Pose(pelvis = Vec3(1f, standY + 22f, 0f), lean = -2f, neck = -4f, legR = jumpFoot, legL = jumpFoot, armR = up, armL = up, effort = 0.9f)
        val land = stand.copy(pelvis = Vec3(-3f, standY - 8f, 0f), lean = 10f, armR = LimbPose.armFk(flex = 62f, abd = 12f, bend = 30f), armL = LimbPose.armFk(flex = 62f, abd = 12f, bend = 30f), effort = 0.4f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("stand" to stand, "crouch" to crouch, "kick" to kick, "plank" to plank, "rise" to rise, "jump" to jump, "land" to land),
            sequence = listOf(
                Step("stand", 0.35f),
                Step("crouch", 0.55f),
                Step("plank", 0.5f, Easing.IN_OUT, listOf("kick")),
                Step("plank", 0.22f),
                Step("crouch", 0.5f, Easing.IN_OUT, listOf("kick")),
                Step("jump", 0.68f, Easing.IN_OUT, listOf("rise")),
                Step("land", 0.45f, Easing.IN_OUT),
                Step("stand", 0.35f),
            ),
            staticPose = "plank",
            camera = Camera(yaw = 20f, pitch = 8f),
            equipment = emptyList(),
            primary = setOf(QUADS, GLUTES, CHEST),
            secondary = setOf(FRONT_DELTS, TRICEPS, ABS, CALVES),
        )
    }
}
