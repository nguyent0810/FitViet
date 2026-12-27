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
 * Arm and shoulder isolation patterns.
 *
 * Templates for: ARM_CURL, ARM_EXTENSION, SHOULDER_ISOLATION, GRIP. Each `build` turns a [PatternRequest] into a [MotionSpec]; `variantOf`
 * picks the template variant for a catalog row (keyword rules on its catalogKey / familyKey), used by
 * [MotionDerivation] when the row has no explicit spec. Shared geometry helpers: TemplateKit.kt.
 */
internal object ArmPatterns {

    fun build(req: PatternRequest): MotionSpec = when (req.pattern) {
        MovementPattern.ARM_CURL -> if (req.variant == null && (req.position ?: BodyPosition.STANDING) == BodyPosition.STANDING && (req.implement ?: Implement.DUMBBELL) == Implement.DUMBBELL) curl(req) else unsupported(req)
        else -> unsupported(req)
    }

    fun variantOf(row: MotionRow): String? = null

    // ------------------------------------------------------------------ curl (isolation, elbow flexion)

    private fun curl(req: PatternRequest): MotionSpec {
        val p = req.params
        val stance = p.f("stanceWidth", 13f)
        val pron = when (p.s("gripType", "supinated")) {
            "neutral" -> 90f
            "pronated" -> 180f
            else -> 0f
        }
        val implement = req.implement ?: Implement.DUMBBELL
        val eq = if (implement == Implement.DUMBBELL) {
            listOf(
                EquipmentItem("db_r", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_R)),
                EquipmentItem("db_l", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_L)),
            )
        } else {
            emptyList()
        }
        val feet = LimbPose.foot(0f, stance, 8f)
        val y = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, 1f, 4f)
        val base = Pose(pelvis = Vec3(1f, y, 0f), lean = 1f, legR = feet, legL = feet)
        val down = LimbPose.armFk(flex = 2f, abd = 9f, bend = 6f, pronation = pron)
        val up = LimbPose.armFk(flex = p.f("elbowForward", 14f), abd = 7f, bend = p.f("topBend", 136f), pronation = pron)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("bottom" to base.arms(down).copy(effort = 0.3f), "top" to base.arms(up).copy(effort = 1f)),
            sequence = liftFirst("bottom", "top", Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1f, hold = 0.4f))),
            staticPose = "top",
            camera = Camera(yaw = 34f, pitch = 6f),
            equipment = eq,
            primary = setOf(BICEPS),
            secondary = setOf(FOREARMS, FRONT_DELTS),
        )
    }

}
