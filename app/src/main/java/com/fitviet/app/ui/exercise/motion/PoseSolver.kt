package com.fitviet.app.ui.exercise.motion

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/** Segment lengths of the mannequin (cm), a ~175 cm adult with athletic proportions. */
object Body {
    const val ANKLE_HEIGHT = 7.5f
    const val HEEL_BACK = 5f
    const val TOE_FRONT = 19f
    const val SHANK = 43f
    const val THIGH = 44f
    const val HIP_HALF = 9f
    const val LUMBAR = 22f
    const val THORACIC = 27f
    val SHOULDER_IN_CHEST = Vec3(-1.5f, 21.5f, 19f)
    const val UPPER_ARM = 29f
    const val FOREARM = 25f

    /** Wrist to the centre of a closed grip. */
    const val GRIP = 7f
    val HEAD_IN_NECK = Vec3(2.5f, 17f, 0f)

    /** Standing hip-joint height with the foot flat. */
    const val HIP_HEIGHT = ANKLE_HEIGHT + SHANK + THIGH
    const val ARM_REACH = UPPER_ARM + FOREARM + GRIP
    const val LEG_REACH = THIGH + SHANK

    val ANCHOR_UPPER_BACK = Vec3(-8f, 20.5f, 0f)
    val ANCHOR_FRONT_RACK = Vec3(10f, 19.5f, 0f)
    val ANCHOR_HIPS = Vec3(9f, -3f, 0f)
    val ANCHOR_CHEST = Vec3(15f, 14f, 0f)
    val ANCHOR_HEAD = Vec3(-9f, 34f, 0f)
    val ANCHOR_SEAT = Vec3(-3f, -11.5f, 0f)

    /** Foot points relative to the ankle in the foot frame (x along the foot). */
    val HEEL = Vec3(-HEEL_BACK, -ANKLE_HEIGHT, 0f)
    val BALL = Vec3(13f, -ANKLE_HEIGHT, 0f)
    val TOE = Vec3(TOE_FRONT, -ANKLE_HEIGHT + 1.5f, 0f)
}

/** One solved limb: root joint (hip / shoulder), middle joint (knee / elbow), end (ankle / grip). */
class LimbState(
    val root: Vec3,
    val mid: Vec3,
    val end: Vec3,
    /** Unit hinge axis of the knee / elbow (bending rotates about it). */
    val hinge: Vec3,
    /** Unit vector the knee / elbow points towards (the pole after projection). */
    val bendDir: Vec3,
    /** Frame of the end segment: foot (x along the foot) or hand (y along the forearm, z = grip axis). */
    val endFrame: Mat3,
    /** How far the end missed its IK target (0 when reachable). */
    val reachError: Float,
) {
    val wrist: Vec3 get() = mid + (end - mid).normalized() * Body.FOREARM
}

class EquipmentState(val item: EquipmentItem, val position: Vec3, val frame: Mat3)

/** All solved joint positions and frames for one instant. */
class Skeleton(
    val pelvis: Vec3,
    val pelvisFrame: Mat3,
    val waist: Vec3,
    val lumbarFrame: Mat3,
    val neckBase: Vec3,
    val chestFrame: Mat3,
    val head: Vec3,
    val headFrame: Mat3,
    val shoulders: Array<Vec3>,
    val limbs: Array<LimbState>,
    val equipment: List<EquipmentState>,
    val effort: Float,
) {
    fun limb(l: Limb): LimbState = limbs[l.ordinal]
    fun equipment(id: String): EquipmentState? = equipment.firstOrNull { it.item.id == id }
}

/**
 * Turns [Pose] drivers into a [Skeleton]: trunk forward kinematics, body anchors, equipment, arm IK
 * (targets may sit on equipment), hand-held equipment, then leg IK.
 */
object PoseSolver {

    fun solve(pose: Pose, equipment: List<EquipmentItem>): Skeleton {
        val first = solveOnce(pose, equipment)
        if (!pose.reachAssist) return first
        // Reach assist: when the hands fall short of what they hold (between keyframes of a bar
        // path), move the trunk towards the grip by the shortfall, as a lifter's body follows the bar.
        var shift = Vec3.ZERO
        var n = 0
        for (limb in arrayOf(Limb.ARM_R, Limb.ARM_L)) {
            val l = first.limb(limb)
            if (l.reachError > 0.05f && !pose.limb(limb).soft) {
                shift += (l.end - l.root).normalized() * l.reachError
                n++
            }
        }
        if (n == 0) return first
        return solveOnce(pose.copy(pelvis = first.pelvis + shift * (1.02f / n), pin = null), equipment)
    }

    private fun solveOnce(pose: Pose, equipment: List<EquipmentItem>): Skeleton {
        // --- Trunk ---
        val base = Mat3.rotY(pose.yaw) * Mat3.rotZ(-pose.lean) * Mat3.rotY(-pose.roll)
        // Twist and side bend are split over the lumbar (40 %) and thoracic (60 %) spine.
        val lumbarFrame = base * Mat3.rotZ(-pose.lumbar) * Mat3.rotX(pose.sideBend * 0.4f) * Mat3.rotY(pose.twist * 0.4f)
        val chestFrame = lumbarFrame * Mat3.rotZ(-pose.thoracic) * Mat3.rotX(pose.sideBend * 0.6f) * Mat3.rotY(pose.twist * 0.6f)
        var pelvis = pose.pelvis
        pose.pin?.let { pin ->
            val anchorNow = trunkAnchor(pin.anchor, pelvis, base, lumbarFrame, chestFrame)
            if (anchorNow != null) pelvis += pin.at - anchorNow
        }
        val waist = pelvis + lumbarFrame * Vec3(0f, Body.LUMBAR, 0f)
        val neckBase = waist + chestFrame * Vec3(0f, Body.THORACIC, 0f)
        val headFrame = chestFrame * Mat3.rotZ(-pose.neck)
        val head = neckBase + headFrame * Body.HEAD_IN_NECK
        val shoulders = Array(2) { i ->
            val s = if (i == 0) 1f else -1f
            val local = Body.SHOULDER_IN_CHEST.let { Vec3(it.x + pose.scapula.x, it.y + pose.scapula.y, it.z * s) }
            waist + chestFrame * local
        }

        val trunk = TrunkFrames(pelvis, base, lumbarFrame, chestFrame, waist)

        // --- Equipment that does not depend on the hands ---
        val placed = ArrayList<EquipmentState>(equipment.size)
        for (item in equipment) {
            val state = when (val m = item.mount) {
                is Mount.Fixed -> EquipmentState(item, m.at, Mat3.rotY(m.yaw))
                is Mount.Keyed -> EquipmentState(item, pose.equipment[item.id] ?: m.default, Mat3.IDENTITY)
                is Mount.Anchored -> {
                    val p = trunkAnchor(m.anchor, pelvis, base, lumbarFrame, chestFrame) ?: continue
                    val frame = when (m.anchor) {
                        BodyAnchor.HIPS -> base
                        BodyAnchor.CHEST, BodyAnchor.HEAD -> chestFrame
                        else -> Mat3.rotY(pose.yaw)
                    }
                    EquipmentState(item, p + frame * m.offset, frame)
                }
            }
            placed += state
        }

        // --- Arms ---
        val limbs = arrayOfNulls<LimbState>(4)
        for (limb in arrayOf(Limb.ARM_R, Limb.ARM_L)) {
            val shoulder = shoulders[if (limb.side == Side.RIGHT) 0 else 1]
            limbs[limb.ordinal] = solveLimb(limb, pose.limb(limb), shoulder, chestFrame, chestFrame, trunk, placed)
        }

        // --- Hand-held equipment ---
        for (item in equipment) {
            val m = item.mount as? Mount.Anchored ?: continue
            if (m.anchor != BodyAnchor.HAND_R && m.anchor != BodyAnchor.HAND_L && m.anchor != BodyAnchor.HANDS) continue
            val r = limbs[Limb.ARM_R.ordinal]!!
            val l = limbs[Limb.ARM_L.ordinal]!!
            val (pos, frame) = when (m.anchor) {
                BodyAnchor.HAND_R -> r.end to r.endFrame
                BodyAnchor.HAND_L -> l.end to l.endFrame
                else -> lerp(r.end, l.end, 0.5f) to Mat3.rotY(pose.yaw)
            }
            placed += EquipmentState(item, pos + frame * m.offset, frame)
        }

        // --- Legs ---
        for (limb in arrayOf(Limb.LEG_R, Limb.LEG_L)) {
            val hip = pelvis + base * Vec3(0f, 0f, Body.HIP_HALF * limb.side.sign)
            // Knee direction is authored in the heading frame (world, turned by yaw only): where the knees
            // point is set by the feet, not by how far the trunk leans.
            limbs[limb.ordinal] = solveLimb(limb, pose.limb(limb), hip, base, Mat3.rotY(pose.yaw), trunk, placed)
        }

        // --- Equipment riding on the feet (leg-extension roller, band round the ankles) ---
        for (item in equipment) {
            val m = item.mount as? Mount.Anchored ?: continue
            if (m.anchor != BodyAnchor.FOOT_R && m.anchor != BodyAnchor.FOOT_L && m.anchor != BodyAnchor.FEET) continue
            val r = limbs[Limb.LEG_R.ordinal]!!
            val l = limbs[Limb.LEG_L.ordinal]!!
            val (pos, frame) = when (m.anchor) {
                BodyAnchor.FOOT_R -> r.end to r.endFrame
                BodyAnchor.FOOT_L -> l.end to l.endFrame
                else -> lerp(r.end, l.end, 0.5f) to Mat3.rotY(pose.yaw)
            }
            placed += EquipmentState(item, pos + frame * m.offset, frame)
        }

        return Skeleton(
            pelvis = pelvis,
            pelvisFrame = base,
            waist = waist,
            lumbarFrame = lumbarFrame,
            neckBase = neckBase,
            chestFrame = chestFrame,
            head = head,
            headFrame = headFrame,
            shoulders = shoulders,
            limbs = Array(4) { limbs[it]!! },
            equipment = placed,
            effort = pose.effort,
        )
    }

    private class TrunkFrames(val pelvis: Vec3, val base: Mat3, val lumbar: Mat3, val chest: Mat3, val waist: Vec3)

    private fun trunkAnchor(anchor: BodyAnchor, pelvis: Vec3, base: Mat3, lumbar: Mat3, chest: Mat3): Vec3? {
        val waist = pelvis + lumbar * Vec3(0f, Body.LUMBAR, 0f)
        return when (anchor) {
            BodyAnchor.UPPER_BACK -> waist + chest * Body.ANCHOR_UPPER_BACK
            BodyAnchor.FRONT_RACK -> waist + chest * Body.ANCHOR_FRONT_RACK
            BodyAnchor.HIPS -> pelvis + base * Body.ANCHOR_HIPS
            BodyAnchor.CHEST -> waist + chest * Body.ANCHOR_CHEST
            BodyAnchor.HEAD -> waist + chest * Body.ANCHOR_HEAD
            BodyAnchor.SEAT -> pelvis + base * Body.ANCHOR_SEAT
            else -> null
        }
    }

    /** Lateral-z mirroring: authored z is "outward", so the left side flips it. */
    private fun Vec3.mirror(side: Side) = Vec3(x, y, z * side.sign)

    private fun solveLimb(
        limb: Limb,
        p: LimbPose,
        root: Vec3,
        rootFrame: Mat3,
        poleFrame: Mat3,
        trunk: TrunkFrames,
        equipment: List<EquipmentState>,
    ): LimbState {
        val s = limb.side.sign
        val l1 = if (limb.isArm) Body.UPPER_ARM else Body.THIGH
        val l2 = if (limb.isArm) Body.FOREARM + Body.GRIP else Body.SHANK
        if (!p.ik) {
            val frame = rootFrame * Mat3.rotZ(p.flex) * Mat3.rotX(-p.abd * s) * Mat3.rotY(p.rot * s)
            val down = Vec3(0f, -1f, 0f)
            val upperDir = frame * down
            val bendSign = if (limb.isArm) 1f else -1f
            val lowerDir = frame * (Mat3.rotZ(p.bend * bendSign) * down)
            val mid = root + upperDir * l1
            val end = mid + lowerDir * l2
            val hinge = frame.zAxis
            // The direction the elbow / knee protrudes: behind the arm, in front of the leg.
            val bendDir = frame.xAxis * -bendSign
            return LimbState(root, mid, end, hinge, bendDir, endFrame(limb, p, mid, end, hinge), 0f)
        }

        // IK target in world space.
        val local = p.target.mirror(limb.side)
        var target = when (p.space) {
            TargetSpace.WORLD -> local
            TargetSpace.PELVIS -> trunk.pelvis + trunk.base * local
            TargetSpace.CHEST -> trunk.waist + trunk.chest * local
            TargetSpace.EQUIPMENT -> {
                val eq = equipment.firstOrNull { it.item.id == p.equipment }
                if (eq != null) eq.position + eq.frame * local else local
            }
        }
        val footFrame = if (limb.isArm) null else footFrame(limb.side, p)
        if (!limb.isArm && !p.grounded && footFrame != null) {
            // Never through the floor: lift a free foot whose lowest point would sink below it.
            val lowest = minOf((footFrame * Body.HEEL).y, (footFrame * Body.BALL).y, (footFrame * Body.TOE).y)
            if (target.y + lowest < 0f) target = Vec3(target.x, -lowest, target.z)
        }
        if (!limb.isArm && p.grounded) {
            // Lift the ankle so the lowest foot point sits exactly on the ground.
            val lowest = minOf((footFrame!! * Body.HEEL).y, (footFrame * Body.BALL).y, (footFrame * Body.TOE).y)
            target = Vec3(target.x, -lowest, target.z)
        }
        val pole = (if (p.poleInWorld) p.pole.mirror(limb.side) else poleFrame * p.pole.mirror(limb.side)).normalized()
        var ik = twoBoneIk(root, target, l1, l2, pole)
        if (!limb.isArm && !p.grounded) {
            // The ankle clamp may re-pitch a free foot; keep it above the floor afterwards too.
            val f = clampedFreeFoot(limb.side, p, ik.mid, ik.end)
            val lowest = minOf((f * Body.HEEL).y, (f * Body.BALL).y, (f * Body.TOE).y)
            if (target.y + lowest < 0f) {
                target = Vec3(target.x, -lowest, target.z)
                ik = twoBoneIk(root, target, l1, l2, pole)
            }
        }
        val upper = (ik.mid - root).normalized()
        val lower = (ik.end - ik.mid).normalized()
        // Hinge axis = the limb frame's lateral (z) axis, same as FK: for arms upper × lower, for legs
        // the opposite (knees bend the other way). A straight limb takes it from the pole instead.
        val cross = upper cross lower
        val hinge = when {
            cross.length > 1e-3f -> if (limb.isArm) cross else -cross
            limb.isArm -> ik.bendDir cross upper
            else -> upper cross ik.bendDir
        }.normalized()
        val end = when {
            limb.isArm -> endFrame(limb, p, ik.mid, ik.end, hinge)
            p.grounded -> footFrame!!
            else -> clampedFreeFoot(limb.side, p, ik.mid, ik.end)
        }
        return LimbState(root, ik.mid, ik.end, hinge, ik.bendDir, end, ik.reachError)
    }

    /**
     * A foot off the ground keeps its authored pitch unless that would over-bend the ankle against
     * the shank (e.g. mid-jump while the leg swings); then the pitch is clamped to the ankle's range.
     */
    private fun clampedFreeFoot(side: Side, p: LimbPose, knee: Vec3, ankle: Vec3): Mat3 {
        var pitch = p.endPitch
        var frame = footFrame(side, p)
        repeat(3) {
            val dorsi = 90f - angleBetween(knee - ankle, frame.xAxis)
            val over = when {
                dorsi > FREE_FOOT_DORSI_MAX -> dorsi - FREE_FOOT_DORSI_MAX
                dorsi < FREE_FOOT_DORSI_MIN -> dorsi - FREE_FOOT_DORSI_MIN
                else -> return frame
            }
            pitch += over
            frame = Mat3.rotY(-p.endYaw * side.sign) * Mat3.rotZ(-pitch)
        }
        return frame
    }

    private const val FREE_FOOT_DORSI_MAX = 42f
    private const val FREE_FOOT_DORSI_MIN = -50f

    private fun footFrame(side: Side, p: LimbPose): Mat3 =
        Mat3.rotY(-p.endYaw * side.sign) * Mat3.rotZ(-p.endPitch)

    private fun endFrame(limb: Limb, p: LimbPose, mid: Vec3, end: Vec3, hinge: Vec3): Mat3 {
        if (!limb.isArm) return footFrame(limb.side, p)
        val along = (end - mid).normalized()
        // Grip axis: the elbow hinge, turned by forearm pronation.
        val grip = (Mat3.axisAngle(along, p.endYaw * limb.side.sign) * hinge).normalized()
        val front = (grip cross along).normalized()
        return Mat3.fromAxes(front, along, grip)
    }

    class IkResult(val mid: Vec3, val end: Vec3, val bendDir: Vec3, val reachError: Float)

    /**
     * Analytic two-bone IK. Places the middle joint in the plane of (root→target, pole), on the pole's
     * side. An unreachable target is clamped (the limb straightens towards it) and reported in
     * [IkResult.reachError], which the spec validator treats as an authoring error.
     */
    fun twoBoneIk(root: Vec3, target: Vec3, l1: Float, l2: Float, pole: Vec3): IkResult {
        val d = target - root
        val rawDist = d.length
        val minD = abs(l1 - l2) + 0.01f
        val maxD = l1 + l2 - 0.001f
        val dist = rawDist.coerceIn(minD, maxD)
        val u = if (rawDist < 1e-5f) Vec3(0f, -1f, 0f) else d * (1f / rawDist)
        val a = (l1 * l1 + dist * dist - l2 * l2) / (2f * dist)
        val h = sqrt(max(0f, l1 * l1 - a * a))
        var perp = pole - u * (pole dot u)
        if (perp.length < 1e-4f) perp = (if (abs(u.y) < 0.9f) Vec3.Y else Vec3.X).let { it - u * (it dot u) }
        perp = perp.normalized()
        val mid = root + u * a + perp * h
        val end = root + u * dist
        return IkResult(mid, end, perp, (rawDist - dist).coerceAtLeast(0f) + (minD - rawDist).coerceAtLeast(0f))
    }
}
