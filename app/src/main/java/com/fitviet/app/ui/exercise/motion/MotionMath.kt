package com.fitviet.app.ui.exercise.motion

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Small, allocation-light 3D math for the motion engine. World space is in centimetres:
 * x = the direction the body faces at rest, y = up (ground at y = 0), z = the body's right side.
 */
data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    operator fun unaryMinus() = Vec3(-x, -y, -z)
    infix fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
    infix fun cross(o: Vec3) = Vec3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x)
    val length: Float get() = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val l = length
        return if (l < 1e-6f) ZERO else Vec3(x / l, y / l, z / l)
    }
    fun distanceTo(o: Vec3) = (this - o).length

    companion object {
        val ZERO = Vec3(0f, 0f, 0f)
        val X = Vec3(1f, 0f, 0f)
        val Y = Vec3(0f, 1f, 0f)
        val Z = Vec3(0f, 0f, 1f)
    }
}

fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
fun lerp(a: Vec3, b: Vec3, t: Float) = Vec3(lerp(a.x, b.x, t), lerp(a.y, b.y, t), lerp(a.z, b.z, t))

fun Float.toRad() = this * (PI.toFloat() / 180f)
fun Float.toDeg() = this * (180f / PI.toFloat())

/** Angle between two vectors in degrees (0..180). */
fun angleBetween(a: Vec3, b: Vec3): Float {
    val la = a.length
    val lb = b.length
    if (la < 1e-6f || lb < 1e-6f) return 0f
    return acos(((a dot b) / (la * lb)).coerceIn(-1f, 1f)).toDeg()
}

/** Row-major 3x3 rotation matrix; columns are the frame's local x, y, z axes in world space. */
class Mat3(
    val m00: Float, val m01: Float, val m02: Float,
    val m10: Float, val m11: Float, val m12: Float,
    val m20: Float, val m21: Float, val m22: Float,
) {
    operator fun times(v: Vec3) = Vec3(
        m00 * v.x + m01 * v.y + m02 * v.z,
        m10 * v.x + m11 * v.y + m12 * v.z,
        m20 * v.x + m21 * v.y + m22 * v.z,
    )

    operator fun times(o: Mat3) = Mat3(
        m00 * o.m00 + m01 * o.m10 + m02 * o.m20, m00 * o.m01 + m01 * o.m11 + m02 * o.m21, m00 * o.m02 + m01 * o.m12 + m02 * o.m22,
        m10 * o.m00 + m11 * o.m10 + m12 * o.m20, m10 * o.m01 + m11 * o.m11 + m12 * o.m21, m10 * o.m02 + m11 * o.m12 + m12 * o.m22,
        m20 * o.m00 + m21 * o.m10 + m22 * o.m20, m20 * o.m01 + m21 * o.m11 + m22 * o.m21, m20 * o.m02 + m21 * o.m12 + m22 * o.m22,
    )

    val xAxis: Vec3 get() = Vec3(m00, m10, m20)
    val yAxis: Vec3 get() = Vec3(m01, m11, m21)
    val zAxis: Vec3 get() = Vec3(m02, m12, m22)

    companion object {
        val IDENTITY = Mat3(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)

        fun rotX(deg: Float): Mat3 {
            val c = cos(deg.toRad()); val s = sin(deg.toRad())
            return Mat3(1f, 0f, 0f, 0f, c, -s, 0f, s, c)
        }

        fun rotY(deg: Float): Mat3 {
            val c = cos(deg.toRad()); val s = sin(deg.toRad())
            return Mat3(c, 0f, s, 0f, 1f, 0f, -s, 0f, c)
        }

        fun rotZ(deg: Float): Mat3 {
            val c = cos(deg.toRad()); val s = sin(deg.toRad())
            return Mat3(c, -s, 0f, s, c, 0f, 0f, 0f, 1f)
        }

        /** Frame from three orthonormal axes. */
        fun fromAxes(x: Vec3, y: Vec3, z: Vec3) = Mat3(x.x, y.x, z.x, x.y, y.y, z.y, x.z, y.z, z.z)

        /** Rodrigues rotation of [deg] about unit [axis]. */
        fun axisAngle(axis: Vec3, deg: Float): Mat3 {
            val a = axis.normalized()
            val c = cos(deg.toRad()); val s = sin(deg.toRad()); val t = 1f - c
            return Mat3(
                t * a.x * a.x + c, t * a.x * a.y - s * a.z, t * a.x * a.z + s * a.y,
                t * a.x * a.y + s * a.z, t * a.y * a.y + c, t * a.y * a.z - s * a.x,
                t * a.x * a.z - s * a.y, t * a.y * a.z + s * a.x, t * a.z * a.z + c,
            )
        }

        /** A frame whose y axis is [along] and whose x axis is as close to [front] as possible. */
        fun alongFront(along: Vec3, front: Vec3): Mat3 {
            val y = along.normalized()
            var x = front - y * (front dot y)
            if (x.length < 1e-4f) x = (if (abs(y.x) < 0.9f) Vec3.X else Vec3.Z) - y * (if (abs(y.x) < 0.9f) y.x else y.z)
            x = x.normalized()
            val z = x cross y
            return fromAxes(x, y, z)
        }
    }
}

/** Easing curves used between keyframes. All map 0..1 to 0..1 with f(0) = 0 and f(1) = 1. */
enum class Easing {
    LINEAR,

    /** Smooth start and stop: the default for lifting (no jerk at the turnarounds). */
    IN_OUT,

    /** Fast start, slows into the end (e.g. a jump, a drive that coasts to lockout). */
    OUT,

    /** Slow start, fast end (e.g. dropping into a landing). */
    IN,
    ;

    fun apply(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return when (this) {
            LINEAR -> x
            // Quintic smootherstep: zero velocity and acceleration at both ends.
            IN_OUT -> x * x * x * (x * (x * 6f - 15f) + 10f)
            OUT -> 1f - (1f - x) * (1f - x) * (1f - x)
            IN -> x * x * x
        }
    }
}
