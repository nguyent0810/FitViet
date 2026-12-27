package com.fitviet.app.ui.exercise.motion

/**
 * A [MotionSpec] ready to sample: maps a time in the loop to a solved [Skeleton]. Drivers are
 * interpolated between keyframes (positions linearly, angles linearly, both under the step's easing)
 * and then solved, so IK constraints hold on every frame.
 *
 * A limb whose driver changes kind within a step (FK ↔ IK, or a different target space) is blended
 * in world space: both keyframes are solved once, and the grip / ankle and the elbow / knee direction
 * are interpolated as a world-space IK target.
 */
class MotionClip(val spec: MotionSpec) {
    private val starts: FloatArray
    private val solvedKeys = HashMap<String, Skeleton>()

    init {
        starts = FloatArray(spec.sequence.size)
        var acc = 0f
        spec.sequence.forEachIndexed { i, step ->
            starts[i] = acc
            acc += step.seconds
        }
    }

    val cycleSeconds: Float get() = spec.cycleSeconds

    /** The still frame: the spec's static pose. */
    fun staticSkeleton(): Skeleton = keySkeleton(spec.staticPose)

    /** Drivers at [seconds] into the loop (wraps). */
    fun poseAt(seconds: Float): Pose {
        val seq = spec.sequence
        val t = ((seconds % cycleSeconds) + cycleSeconds) % cycleSeconds
        var i = seq.size - 1
        while (i > 0 && starts[i] > t) i--
        val step = seq[i]
        val from = seq[(i - 1 + seq.size) % seq.size].pose
        val local = if (step.seconds <= 0f) 1f else ((t - starts[i]) / step.seconds).coerceIn(0f, 1f)
        val eased = step.easing.apply(local)
        if (step.via.isEmpty()) return blend(from, step.pose, eased)
        // Through the via poses: the eased progress is spread evenly over the chain's segments.
        val chain = listOf(from) + step.via + step.pose
        val u = eased * (chain.size - 1)
        val k = u.toInt().coerceAtMost(chain.size - 2)
        return blend(chain[k], chain[k + 1], u - k)
    }

    fun skeletonAt(seconds: Float): Skeleton = PoseSolver.solve(poseAt(seconds), spec.equipment)

    /** The loop position (0..1) of the static pose's first appearance — useful for tests and previews. */
    fun phaseOf(poseName: String): Float {
        val idx = spec.sequence.indexOfFirst { it.pose == poseName }
        if (idx < 0) return 0f
        return (starts[idx] + spec.sequence[idx].seconds) / cycleSeconds % 1f
    }

    private fun keySkeleton(name: String): Skeleton =
        solvedKeys.getOrPut(name) { PoseSolver.solve(spec.keyframes.getValue(name), spec.equipment) }

    private fun blend(fromName: String, toName: String, t: Float): Pose {
        val a = spec.keyframes.getValue(fromName)
        val b = spec.keyframes.getValue(toName)
        if (fromName == toName || t <= 0f) return a
        if (t >= 1f) return b
        val equipment = if (a.equipment.isEmpty() && b.equipment.isEmpty()) {
            emptyMap()
        } else {
            (a.equipment.keys + b.equipment.keys).associateWith { k ->
                val pa = a.equipment[k] ?: b.equipment.getValue(k)
                val pb = b.equipment[k] ?: pa
                lerp(pa, pb, t)
            }
        }
        val pin = when {
            a.pin != null && b.pin != null && a.pin.anchor == b.pin.anchor -> Pin(a.pin.anchor, lerp(a.pin.at, b.pin.at, t))
            t < 0.5f -> a.pin
            else -> b.pin
        }
        return Pose(
            pelvis = lerp(a.pelvis, b.pelvis, t),
            lean = lerp(a.lean, b.lean, t),
            yaw = lerp(a.yaw, b.yaw, t),
            roll = lerp(a.roll, b.roll, t),
            twist = lerp(a.twist, b.twist, t),
            sideBend = lerp(a.sideBend, b.sideBend, t),
            lumbar = lerp(a.lumbar, b.lumbar, t),
            thoracic = lerp(a.thoracic, b.thoracic, t),
            neck = lerp(a.neck, b.neck, t),
            scapula = lerp(a.scapula, b.scapula, t),
            armR = blendLimb(Limb.ARM_R, fromName, toName, a.armR, b.armR, t),
            armL = blendLimb(Limb.ARM_L, fromName, toName, a.armL, b.armL, t),
            legR = blendLimb(Limb.LEG_R, fromName, toName, a.legR, b.legR, t),
            legL = blendLimb(Limb.LEG_L, fromName, toName, a.legL, b.legL, t),
            equipment = equipment,
            pin = pin,
            effort = lerp(a.effort, b.effort, t),
            reachAssist = a.reachAssist || b.reachAssist,
        )
    }

    private fun blendLimb(limb: Limb, fromName: String, toName: String, a: LimbPose, b: LimbPose, t: Float): LimbPose {
        val sameKind = a.ik == b.ik && (!a.ik || (a.space == b.space && a.equipment == b.equipment && a.grounded == b.grounded))
        if (sameKind) {
            return LimbPose(
                ik = a.ik,
                target = lerp(a.target, b.target, t),
                soft = a.soft || b.soft,
                space = a.space,
                equipment = a.equipment,
                grounded = a.grounded,
                pole = lerp(a.pole, b.pole, t),
                flex = lerp(a.flex, b.flex, t),
                abd = lerp(a.abd, b.abd, t),
                rot = lerp(a.rot, b.rot, t),
                bend = lerp(a.bend, b.bend, t),
                endPitch = lerp(a.endPitch, b.endPitch, t),
                endYaw = lerp(a.endYaw, b.endYaw, t),
            )
        }
        // Different kinds: blend the solved world positions.
        val sa = keySkeleton(fromName).limb(limb)
        val sb = keySkeleton(toName).limb(limb)
        val sign = limb.side.sign
        fun lateral(v: Vec3) = Vec3(v.x, v.y, v.z * sign)
        val target = lerp(sa.end, sb.end, t)
        val pole = lerp(sa.bendDir, sb.bendDir, t)
        return LimbPose(
            ik = true,
            target = lateral(target),
            space = TargetSpace.WORLD,
            pole = lateral(pole),
            poleInWorld = true,
            soft = true,
            endPitch = lerp(a.endPitch, b.endPitch, t),
            endYaw = lerp(a.endYaw, b.endYaw, t),
        )
    }
}
