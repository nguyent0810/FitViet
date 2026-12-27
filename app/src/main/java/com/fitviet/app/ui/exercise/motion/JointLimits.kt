package com.fitviet.app.ui.exercise.motion

import kotlin.math.asin
import kotlin.math.atan2

/** Joint angles measured from a solved [Skeleton] (degrees). */
data class JointAngles(
    val kneeFlex: FloatArray,
    val elbowFlex: FloatArray,
    val hipFlex: FloatArray,
    /** Out-of-sagittal-plane angle of the thigh (asin of its lateral component). */
    val hipAbd: FloatArray,
    val shoulderFlex: FloatArray,
    val shoulderAbd: FloatArray,
    val ankleDorsi: FloatArray,
    /** Knee protrusion vs toe direction (1 = knee points exactly over the toes). */
    val kneeOverToes: FloatArray,
) {
    companion object {
        fun of(sk: Skeleton): JointAngles {
            val sides = arrayOf(Side.RIGHT, Side.LEFT)
            fun leg(s: Side) = sk.limb(if (s == Side.RIGHT) Limb.LEG_R else Limb.LEG_L)
            fun arm(s: Side) = sk.limb(if (s == Side.RIGHT) Limb.ARM_R else Limb.ARM_L)
            val pelvisT = transpose(sk.pelvisFrame)
            val chestT = transpose(sk.chestFrame)
            return JointAngles(
                kneeFlex = FloatArray(2) { i -> leg(sides[i]).let { angleBetween(it.mid - it.root, it.end - it.mid) } },
                elbowFlex = FloatArray(2) { i -> arm(sides[i]).let { angleBetween(it.mid - it.root, it.end - it.mid) } },
                hipFlex = FloatArray(2) { i ->
                    val t = pelvisT * (leg(sides[i]).mid - leg(sides[i]).root).normalized()
                    atan2(t.x, -t.y).toDeg()
                },
                hipAbd = FloatArray(2) { i ->
                    val t = pelvisT * (leg(sides[i]).mid - leg(sides[i]).root).normalized()
                    asin((t.z * sides[i].sign).coerceIn(-1f, 1f)).toDeg()
                },
                shoulderFlex = FloatArray(2) { i ->
                    val u = chestT * (arm(sides[i]).mid - arm(sides[i]).root).normalized()
                    // Flexion is only defined while the arm is mostly in the sagittal plane; an arm out to
                    // the side (fly, lateral raise) reads as neutral flexion.
                    if (u.x * u.x + u.y * u.y < 0.16f || kotlin.math.abs(u.z) > 0.6f) 0f else atan2(u.x, -u.y).toDeg()
                },
                shoulderAbd = FloatArray(2) { i ->
                    val u = chestT * (arm(sides[i]).mid - arm(sides[i]).root).normalized()
                    asin((u.z * sides[i].sign).coerceIn(-1f, 1f)).toDeg()
                },
                ankleDorsi = FloatArray(2) { i ->
                    val l = leg(sides[i])
                    90f - angleBetween(l.mid - l.end, l.endFrame.xAxis)
                },
                kneeOverToes = FloatArray(2) { i ->
                    val l = leg(sides[i])
                    val toe = l.endFrame.xAxis.let { Vec3(it.x, 0f, it.z) }.normalized()
                    val knee = l.bendDir.let { Vec3(it.x, 0f, it.z) }
                    if (knee.length < 0.3f) 1f else toe dot knee.normalized()
                },
            )
        }

        private fun transpose(m: Mat3) = Mat3(m.m00, m.m10, m.m20, m.m01, m.m11, m.m21, m.m02, m.m12, m.m22)
    }
}

/**
 * Anatomical limits for an adult with good mobility (active range, degrees), used by the spec
 * validator: an authored or interpolated pose outside them is a bug in the spec, not a style choice.
 */
object JointLimits {
    val KNEE_FLEX = -2f..150f
    val ELBOW_FLEX = -2f..150f
    val HIP_FLEX = -30f..140f
    val HIP_ABD = -25f..60f
    val SHOULDER_FLEX = -65f..185f
    val SHOULDER_ABD = -40f..90f
    val ANKLE_DORSI = -60f..45f
    val LUMBAR = -30f..45f
    val THORACIC = -20f..40f
    val NECK = -45f..50f
    val TWIST = -50f..50f
    val SIDE_BEND = -40f..40f

    /** Max IK miss (cm) before a "planted" hand or foot visibly leaves its target. */
    const val MAX_REACH_ERROR = 0.5f

    /** Every violation in [sk] (with its driving [pose]) as human-readable strings; empty = valid. */
    fun violations(pose: Pose, sk: Skeleton): List<String> {
        val out = ArrayList<String>()
        val a = JointAngles.of(sk)
        fun check(name: String, v: Float, r: ClosedFloatingPointRange<Float>) {
            if (v !in r) out += "$name=${"%.1f".format(v)} outside ${r.start}..${r.endInclusive}"
        }
        for (i in 0..1) {
            val s = if (i == 0) "R" else "L"
            check("knee$s", a.kneeFlex[i], KNEE_FLEX)
            check("elbow$s", a.elbowFlex[i], ELBOW_FLEX)
            check("hipFlex$s", a.hipFlex[i], HIP_FLEX)
            check("hipAbd$s", a.hipAbd[i], HIP_ABD)
            check("shoulderFlex$s", a.shoulderFlex[i], SHOULDER_FLEX)
            check("shoulderAbd$s", a.shoulderAbd[i], SHOULDER_ABD)
            check("ankle$s", a.ankleDorsi[i], ANKLE_DORSI)
            // A bent knee must point roughly where the toes point (no valgus collapse, no backward knee).
            val weightBearing = pose.limb(if (i == 0) Limb.LEG_R else Limb.LEG_L).grounded
            if (weightBearing && a.kneeFlex[i] > 25f && a.kneeOverToes[i] < 0.6f) out += "knee$s not over toes (${"%.2f".format(a.kneeOverToes[i])})"
        }
        check("lumbar", pose.lumbar, LUMBAR)
        check("thoracic", pose.thoracic, THORACIC)
        check("neck", pose.neck, NECK)
        check("twist", pose.twist, TWIST)
        check("sideBend", pose.sideBend, SIDE_BEND)
        for (limb in Limb.entries) {
            val e = sk.limb(limb).reachError
            if (e > MAX_REACH_ERROR && !pose.limb(limb).soft) out += "${limb.name} misses its target by ${"%.1f".format(e)} cm"
        }
        // Nothing below the floor.
        for (limb in arrayOf(Limb.LEG_R, Limb.LEG_L)) {
            val l = sk.limb(limb)
            val f = l.endFrame
            val lowest = minOf((l.end + f * Body.HEEL).y, (l.end + f * Body.BALL).y, (l.end + f * Body.TOE).y)
            if (lowest < -0.6f) out += "${limb.name} foot ${"%.1f".format(-lowest)} cm under the floor"
        }
        if (sk.head.y < 9f) out += "head under the floor"
        return out
    }
}
