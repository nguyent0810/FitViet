package com.fitviet.app.ui.exercise.motion

import kotlin.math.max
import kotlin.math.sqrt

/**
 * One smooth body part as an analytic outline: a chain of elliptical cross-sections swept along a
 * 3D axis (torso, upper arm, shin, shoe ...). Under orthographic projection each section's extent
 * across the screen-space axis is exact for an ellipse, so the outline follows the anatomy from any
 * camera angle: the biceps bulges forward, the calf backwards, the chest and glutes in side view,
 * the V-taper in front view.
 *
 * The outline is a closed path: Catmull-Rom curves (as cubics) through the section edges on each
 * side, joined by half-ellipse caps whose tangents continue the sides. A joint end ([Section] with
 * equal radii and no offset, `round` = true) gets a semicircular cap of exactly the section radius,
 * centred on the joint, so two parts meeting at a joint with the same radius union into one
 * continuous outline: a circular arc on the outside of the bend and a natural crease inside. No
 * joint spheres, no seams, and no Path.op per frame (the union is the non-zero fill of the parts).
 */
class Sweep private constructor(n: Int) {
    private val cx = FloatArray(n)
    private val cy = FloatArray(n)
    private val nx = FloatArray(n)
    private val ny = FloatArray(n)
    private val wp = FloatArray(n)
    private val wm = FloatArray(n)
    private val size = n
    private var capA = 0f
    private var capB = 0f
    var depth = 0f; private set
    var minX = Float.MAX_VALUE; private set
    var minY = Float.MAX_VALUE; private set
    var maxX = -Float.MAX_VALUE; private set
    var maxY = -Float.MAX_VALUE; private set

    /** Mean half-width (for the lit copy's shift). */
    val meanHalfWidth: Float
        get() {
            var s = 0f
            for (i in 0 until size) s += wp[i] + wm[i]
            return s / (2f * size)
        }

    /**
     * Appends the outline grown by [grow] (scene cm, for contour / rim passes), with half-widths
     * scaled by [scale] about the axis and the whole shape shifted by ([sx], [sy]) (the lit copy).
     */
    fun emit(path: PathData, grow: Float = 0f, scale: Float = 1f, sx: Float = 0f, sy: Float = 0f) {
        val n = size
        val rx = FloatArray(n); val ry = FloatArray(n); val lx = FloatArray(n); val ly = FloatArray(n)
        for (i in 0 until n) {
            // Scale about the section centre, not the axis, so offsets (glutes, calf) keep their place.
            val mid = (wp[i] - wm[i]) / 2f
            val half = (wp[i] + wm[i]) / 2f * scale + grow
            val ox = cx[i] + nx[i] * mid + sx
            val oy = cy[i] + ny[i] * mid + sy
            rx[i] = ox - nx[i] * half; ry[i] = oy - ny[i] * half
            lx[i] = ox + nx[i] * half; ly[i] = oy + ny[i] * half
        }
        // Axis tangents at the ends (unit), i.e. the normal turned clockwise.
        val tax = ny[0]; val tay = -nx[0]
        val tbx = ny[n - 1]; val tby = -nx[n - 1]
        path.moveTo(rx[0], ry[0])
        spline(path, rx, ry, 0, n - 1, tax, tay, tbx, tby)
        cap(path, rx[n - 1], ry[n - 1], lx[n - 1], ly[n - 1], tbx, tby, capB * scale + grow)
        spline(path, lx, ly, n - 1, 0, -tbx, -tby, -tax, -tay)
        cap(path, lx[0], ly[0], rx[0], ry[0], -tax, -tay, capA * scale + grow)
        path.close()
    }

    /** Cubic Catmull-Rom from index [from] to [to] (either direction); end tangents along the axis. */
    private fun spline(path: PathData, xs: FloatArray, ys: FloatArray, from: Int, to: Int, t0x: Float, t0y: Float, t1x: Float, t1y: Float) {
        val step = if (to >= from) 1 else -1
        var i = from
        while (i != to) {
            val j = i + step
            val (mix, miy) = tangent(xs, ys, i, step, from, to, t0x, t0y, t1x, t1y)
            val (mjx, mjy) = tangent(xs, ys, j, step, from, to, t0x, t0y, t1x, t1y)
            path.cubicTo(xs[i] + mix / 3f, ys[i] + miy / 3f, xs[j] - mjx / 3f, ys[j] - mjy / 3f, xs[j], ys[j])
            i = j
        }
    }

    private fun tangent(xs: FloatArray, ys: FloatArray, i: Int, step: Int, from: Int, to: Int, t0x: Float, t0y: Float, t1x: Float, t1y: Float): Pair<Float, Float> {
        return when (i) {
            from -> {
                val d = dist(xs, ys, i, i + step)
                Pair(t0x * d, t0y * d)
            }
            to -> {
                val d = dist(xs, ys, i - step, i)
                Pair(t1x * d, t1y * d)
            }
            else -> Pair((xs[i + step] - xs[i - step]) / 2f, (ys[i + step] - ys[i - step]) / 2f)
        }
    }

    private fun dist(xs: FloatArray, ys: FloatArray, a: Int, b: Int): Float {
        val dx = xs[b] - xs[a]; val dy = ys[b] - ys[a]
        return sqrt(dx * dx + dy * dy)
    }

    /** Half-ellipse from (ax, ay) to (bx, by) bulging by [len] along the unit (tx, ty). */
    private fun cap(path: PathData, ax: Float, ay: Float, bx: Float, by: Float, tx: Float, ty: Float, len: Float) {
        val mx = (ax + bx) / 2f; val my = (ay + by) / 2f
        val ux = ax - mx; val uy = ay - my
        val vx = tx * len; val vy = ty * len
        val k = KAPPA
        path.cubicTo(ax + k * vx, ay + k * vy, mx + vx + k * ux, my + vy + k * uy, mx + vx, my + vy)
        path.cubicTo(mx + vx - k * ux, my + vy - k * uy, bx + k * vx, by + k * vy, bx, by)
    }

    companion object {
        private const val KAPPA = 0.5522848f

        /**
         * Builds a sweep through [sections] (at least two). [roundA] / [roundB]: the first / last
         * section is a joint end (semicircular cap of the section's own half-width). Other ends get a cap
         * of at least [flatCapA] / [flatCapB] times the half-width.
         */
        fun of(proj: Projector, sections: List<Section>, roundA: Boolean = true, roundB: Boolean = true, flatCapA: Float = 0.6f, flatCapB: Float = 0.6f): Sweep {
            val n = sections.size
            val s = Sweep(n)
            for (i in 0 until n) {
                val c = sections[i].center
                s.cx[i] = proj.x(c); s.cy[i] = proj.y(c)
                s.depth += proj.depth(c) / n
            }
            // Screen tangents (central differences); degenerate ones (axis towards the camera) borrow
            // a neighbour's, or fall back to the projected 3D axis of the section.
            val tx = FloatArray(n); val ty = FloatArray(n)
            for (i in 0 until n) {
                val a = max(0, i - 1); val b = minOf(n - 1, i + 1)
                var dx = s.cx[b] - s.cx[a]; var dy = s.cy[b] - s.cy[a]
                var l = sqrt(dx * dx + dy * dy)
                if (l < 0.35f) {
                    val ax = sections[i].axis
                    dx = proj.x(ax); dy = proj.y(ax)
                    l = sqrt(dx * dx + dy * dy)
                    if (l < 1e-4f) { dx = 0f; dy = 1f; l = 1f }
                }
                tx[i] = dx / l; ty[i] = dy / l
            }
            for (i in 0 until n) {
                val sec = sections[i]
                val nxi = -ty[i]; val nyi = tx[i]
                s.nx[i] = nxi; s.ny[i] = nyi
                val n3 = proj.right * nxi + proj.up * nyi
                val fp = sec.front dot n3
                val sp = sec.side dot n3
                val ext = sqrt((sec.rf * fp) * (sec.rf * fp) + (sec.rs * sp) * (sec.rs * sp))
                val off = sec.cf * fp + sec.cs * sp
                s.wp[i] = max(0.2f, ext + off)
                s.wm[i] = max(0.2f, ext - off)
            }
            s.capA = capLength(proj, sections[0], -tx[0], -ty[0], (s.wp[0] + s.wm[0]) / 2f, roundA, flatCapA)
            s.capB = capLength(proj, sections[n - 1], tx[n - 1], ty[n - 1], (s.wp[n - 1] + s.wm[n - 1]) / 2f, roundB, flatCapB)
            for (i in 0 until n) {
                val r = max(s.wp[i], s.wm[i])
                s.minX = minOf(s.minX, s.cx[i] - r); s.maxX = max(s.maxX, s.cx[i] + r)
                s.minY = minOf(s.minY, s.cy[i] - r); s.maxY = max(s.maxY, s.cy[i] + r)
            }
            for ((i, cap) in listOf(0 to s.capA, n - 1 to s.capB)) {
                s.minX = minOf(s.minX, s.cx[i] - cap); s.maxX = max(s.maxX, s.cx[i] + cap)
                s.minY = minOf(s.minY, s.cy[i] - cap); s.maxY = max(s.maxY, s.cy[i] + cap)
            }
            return s
        }

        private fun capLength(proj: Projector, sec: Section, tx: Float, ty: Float, half: Float, round: Boolean, flat: Float): Float {
            if (round) return half
            val d3 = proj.right * tx + proj.up * ty
            val fp = sec.front dot d3
            val sp = sec.side dot d3
            val ext = sqrt((sec.rf * fp) * (sec.rf * fp) + (sec.rs * sp) * (sec.rs * sp))
            return max(ext, half * flat)
        }
    }
}

/**
 * One elliptical cross-section: centre, the unit [front] and [side] directions of its axes (both
 * across the part's [axis]), semi-axes [rf] (front–back) and [rs] (side), and an offset of the
 * section's middle from the axis ([cf] towards front, [cs] towards side).
 */
class Section(
    val center: Vec3,
    val axis: Vec3,
    val front: Vec3,
    val side: Vec3,
    val rf: Float,
    val rs: Float,
    val cf: Float = 0f,
    val cs: Float = 0f,
) {
    companion object {
        /** A section in [frame] (x = front, y = along, z = side) at [local] from [origin]. */
        fun inFrame(origin: Vec3, frame: Mat3, local: Vec3, rf: Float, rs: Float, cf: Float = 0f, cs: Float = 0f) =
            Section(origin + frame * local, frame.yAxis, frame.xAxis, frame.zAxis, rf, rs, cf, cs)
    }
}
