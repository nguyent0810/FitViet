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
 * Pulling movement patterns.
 *
 * Templates for: HORIZONTAL_PULL, VERTICAL_PULL. Each `build` turns a [PatternRequest] into a [MotionSpec]; `variantOf`
 * picks the template variant for a catalog row (keyword rules on its catalogKey / familyKey), used by
 * [MotionDerivation] when the row has no explicit spec. Shared geometry helpers: TemplateKit.kt.
 */
internal object PullPatterns {

    fun build(req: PatternRequest): MotionSpec = when (req.pattern) {
        MovementPattern.HORIZONTAL_PULL -> if (req.variant == null && (req.position ?: BodyPosition.BENT_OVER) == BodyPosition.BENT_OVER && (req.implement ?: Implement.BARBELL) == Implement.BARBELL) bentRow(req) else unsupported(req)
        MovementPattern.VERTICAL_PULL -> if (req.variant == null && (req.position ?: BodyPosition.HANGING) == BodyPosition.HANGING && (req.implement ?: Implement.PULL_UP_BAR) == Implement.PULL_UP_BAR) pullUp(req) else unsupported(req)
        else -> unsupported(req)
    }

    fun variantOf(row: MotionRow): String? = null

    // ------------------------------------------------------------------ bent-over row (horizontal pull)

    private fun bentRow(req: PatternRequest): MotionSpec {
        val p = req.params
        val stance = p.f("stanceWidth", 15f)
        val grip = p.f("gripWidth", 28f)
        val lean = p.f("lean", 58f)
        val feet = LimbPose.foot(0f, stance, 10f, knee = Vec3(1f, 0f, 0.15f))
        val eq = listOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Keyed(Vec3(MIDFOOT, 40f, 0f))))
        val hands = LimbPose.hand(Vec3(0f, 0f, grip), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-1f, -0.1f, 0.3f))
        var hold = Pose(pelvis = Vec3(-25f, 80f, 0f), lean = lean, neck = -18f, legR = feet, legL = feet, armR = hands, armL = hands)
        // Shoulders over the bar, bar over midfoot; knees soft.
        repeat(3) {
            val s = midShoulder(solve(hold, eq))
            val x = hold.pelvis.x + (MIDFOOT - s.x)
            hold = hold.copy(pelvis = Vec3(x, hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, x, p.f("kneeBend", 24f)), 0f))
        }
        val sk = solve(hold, eq)
        val s = midShoulder(sk)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        val bottom = hold.copy(equipment = mapOf(BAR to Vec3(MIDFOOT, s.y - straightArmDrop(MIDFOOT - s.x, dz), 0f)), effort = 0.3f)
        // Top: the bar meets the torso where a vertical line over midfoot crosses its front (lower ribs).
        var lo = -6f; var hi = 26f
        fun frontAt(t: Float): Vec3 = if (t >= 0f) sk.waist + sk.chestFrame * Vec3(13.3f, t, 0f) else sk.pelvis + sk.lumbarFrame * Vec3(12.5f, Body.LUMBAR + t, 0f)
        repeat(30) {
            val mid = (lo + hi) / 2f
            if (frontAt(mid).x < MIDFOOT) lo = mid else hi = mid
        }
        val contact = frontAt(lo)
        val top = hold.copy(equipment = mapOf(BAR to Vec3(MIDFOOT, contact.y - 2.2f, 0f)), effort = 1f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("bottom" to bottom, "top" to top),
            sequence = liftFirst("bottom", "top", Tempo.from(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 0.9f, hold = 0.45f))),
            staticPose = "top",
            camera = Camera(yaw = 36f, pitch = 8f),
            equipment = eq,
            primary = setOf(LATS, MID_BACK),
            secondary = setOf(REAR_DELTS, BICEPS, TRAPS, LOWER_BACK),
        )
    }

    // ------------------------------------------------------------------ pull-up (vertical pull, hanging)

    private fun pullUp(req: PatternRequest): MotionSpec {
        val p = req.params
        val barH = p.f("barHeight", 232f)
        val grip = p.f("gripWidth", 36f)
        val eq = listOf(EquipmentItem("pullup", EquipmentKind.PULLUP_BAR, Mount.Fixed(Vec3.ZERO), size = barH, length = 124f))
        val hands = LimbPose.hand(Vec3(0f, barH, grip), elbow = Vec3(0.25f, -1f, 0.9f))
        val legs = LimbPose(ik = false, flex = 14f, abd = -1f, bend = 28f, endPitch = 48f)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        fun hang(lean: Float, neck: Float, scap: Vec3, shoulder: Vec3, effort: Float): Pose {
            val proto = Pose(pelvis = Vec3.ZERO, lean = lean, neck = neck, scapula = scap, armR = hands, armL = hands, legR = legs, legL = legs, effort = effort)
            return proto.shift(shoulder - midShoulder(solve(proto, eq)))
        }
        val bottom = hang(-5f, 0f, Vec3(0f, 3f, 0f), Vec3(-3f, barH - straightArmDrop(3f, dz, slack = 1.2f), 0f), 0.25f)
        val top = hang(-16f, -10f, Vec3(-1.5f, -2f, 0f), Vec3(-10f, barH - 16f, 0f), 1f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("bottom" to bottom, "top" to top),
            sequence = liftFirst("bottom", "top", Tempo.from(p, Tempo(ecc = 1.8f, pause = 0.5f, con = 1.1f, hold = 0.35f))),
            staticPose = "top",
            camera = Camera(yaw = 26f, pitch = 4f),
            equipment = eq,
            primary = setOf(LATS),
            secondary = setOf(BICEPS, MID_BACK, REAR_DELTS, FOREARMS),
        )
    }

}
