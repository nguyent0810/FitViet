package com.fitviet.app.ui.exercise.motion

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * The renderer-independent output of the engine: flat 2D paths in camera-plane centimetres (y up)
 * with abstract colours ([Ink] + a lightness [Op.shade]). The Compose renderer draws it on screen;
 * the unit tests draw the same scene with java.awt to produce contact sheets, so what is reviewed off
 * device is exactly what the app draws.
 */
enum class Ink {
    BODY,
    BODY_FAR,
    HAIR,
    SHOE,
    MUSCLE_PRIMARY,
    MUSCLE_SECONDARY,
    OUTLINE,
    METAL,
    PLATE,
    PAD,
    FRAME,
    CABLE,
    SHADOW,
    HIGHLIGHT,

    /** Light edge just outside the contour, separating the figure from a dark background. */
    RIM,
}

/** Path commands in flat arrays: MOVE x y, LINE x y, CUBIC x1 y1 x2 y2 x y, CLOSE. */
class PathData {
    var cmds = ByteArray(16); private set
    var cmdCount = 0; private set
    var pts = FloatArray(64); private set
    var ptCount = 0; private set

    private fun cmd(c: Byte) {
        if (cmdCount == cmds.size) cmds = cmds.copyOf(cmds.size * 2)
        cmds[cmdCount++] = c
    }

    private fun pt(x: Float, y: Float) {
        if (ptCount + 2 > pts.size) pts = pts.copyOf(pts.size * 2)
        pts[ptCount++] = x
        pts[ptCount++] = y
    }

    fun moveTo(x: Float, y: Float) { cmd(MOVE); pt(x, y) }
    fun lineTo(x: Float, y: Float) { cmd(LINE); pt(x, y) }
    fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) { cmd(CUBIC); pt(x1, y1); pt(x2, y2); pt(x, y) }
    fun close() = cmd(CLOSE)

    val isEmpty: Boolean get() = cmdCount == 0

    /** Appends all of [other]'s commands (as further subpaths). */
    fun append(other: PathData) {
        for (i in 0 until other.cmdCount) cmd(other.cmds[i])
        if (ptCount + other.ptCount > pts.size) pts = pts.copyOf(maxOf(pts.size * 2, ptCount + other.ptCount))
        System.arraycopy(other.pts, 0, pts, ptCount, other.ptCount)
        ptCount += other.ptCount
    }

    companion object {
        const val MOVE: Byte = 0
        const val LINE: Byte = 1
        const val CUBIC: Byte = 2
        const val CLOSE: Byte = 3
    }
}

/**
 * Linear gradient across the shape in scene coordinates: [shade0]/[alpha0] at (x0, y0) to
 * [shade1]/[alpha1] at (x1, y1), clamped beyond the ends. Alphas multiply [Op.alpha].
 */
class Gradient(
    val x0: Float, val y0: Float, val x1: Float, val y1: Float,
    val shade0: Float, val shade1: Float,
    val alpha0: Float = 1f, val alpha1: Float = 1f,
)

/** Radial alpha falloff: full [Op.alpha] at the centre, transparent at radius [r]. */
class Radial(val cx: Float, val cy: Float, val r: Float)

class Op(
    val path: PathData,
    val ink: Ink,
    val shade: Float = 0f,
    val alpha: Float = 1f,
    val gradient: Gradient? = null,
    val radial: Radial? = null,
    /** 0 = fill; otherwise the stroke width in scene centimetres. */
    val stroke: Float = 0f,
    /** Clip the op to this path (e.g. muscle definition kept inside its own outline). */
    val clip: PathData? = null,
    /** False for scenery that may run off the card (rig posts, cable towers, the mat): framing ignores it. */
    val framed: Boolean = true,
)

class Scene(val ops: List<Op>)

/** Orthographic projection for a [Camera]. Screen x/y in cm on the camera plane; depth grows towards the viewer. */
class Projector(camera: Camera) {
    val right: Vec3
    val up: Vec3
    val back: Vec3

    init {
        val yaw = camera.yaw.toRad()
        val pitch = camera.pitch.toRad()
        val b0 = Vec3(sin(yaw), 0f, cos(yaw))
        right = Vec3(cos(yaw), 0f, -sin(yaw))
        back = b0 * cos(pitch) + Vec3.Y * sin(pitch)
        up = Vec3.Y * cos(pitch) - b0 * sin(pitch)
    }

    fun x(p: Vec3) = p dot right
    fun y(p: Vec3) = p dot up
    fun depth(p: Vec3) = p dot back

    companion object {
        /** Screen-space light direction (towards the light): upper left. */
        const val LIGHT_X = -0.5f
        const val LIGHT_Y = 0.866f
    }
}

/** Builders for the projected outlines of 3D primitives. */
object Shapes {
    private const val KAPPA = 0.5522848f
    private const val PI = Math.PI.toFloat()

    fun circle(path: PathData, cx: Float, cy: Float, r: Float) = ellipse(path, cx, cy, r, r, 0f)

    /** Ellipse with semi-axis [a] along [angle] (radians) and [b] across it. */
    fun ellipse(path: PathData, cx: Float, cy: Float, a: Float, b: Float, angle: Float) {
        val ca = cos(angle); val sa = sin(angle)
        val ux = ca * a; val uy = sa * a
        val vx = -sa * b; val vy = ca * b
        val k = KAPPA
        path.moveTo(cx + ux, cy + uy)
        path.cubicTo(cx + ux + k * vx, cy + uy + k * vy, cx + k * ux + vx, cy + k * uy + vy, cx + vx, cy + vy)
        path.cubicTo(cx - k * ux + vx, cy - k * uy + vy, cx - ux + k * vx, cy - uy + k * vy, cx - ux, cy - uy)
        path.cubicTo(cx - ux - k * vx, cy - uy - k * vy, cx - k * ux - vx, cy - k * uy - vy, cx - vx, cy - vy)
        path.cubicTo(cx + k * ux - vx, cy + k * uy - vy, cx + ux - k * vx, cy + uy - k * vy, cx + ux, cy + uy)
        path.close()
    }

    /**
     * Ellipse from its centre and two conjugate semi-diameters (u, v) — any affine image of a circle,
     * e.g. the projection of a planar section of an ellipsoid. Wound counter-clockwise when [ccw]
     * (y up), clockwise otherwise (to subtract it from a counter-clockwise shape under non-zero fill).
     */
    fun conic(path: PathData, cx: Float, cy: Float, ux: Float, uy: Float, vx0: Float, vy0: Float, ccw: Boolean = true) {
        val turn = ux * vy0 - uy * vx0
        val flip = (turn >= 0f) != ccw
        val vx = if (flip) -vx0 else vx0
        val vy = if (flip) -vy0 else vy0
        val k = KAPPA
        path.moveTo(cx + ux, cy + uy)
        path.cubicTo(cx + ux + k * vx, cy + uy + k * vy, cx + k * ux + vx, cy + k * uy + vy, cx + vx, cy + vy)
        path.cubicTo(cx - k * ux + vx, cy - k * uy + vy, cx - ux + k * vx, cy - uy + k * vy, cx - ux, cy - uy)
        path.cubicTo(cx - ux - k * vx, cy - uy - k * vy, cx - k * ux - vx, cy - k * uy - vy, cx - vx, cy - vy)
        path.cubicTo(cx + k * ux - vx, cy + k * uy - vy, cx + ux - k * vx, cy + uy - k * vy, cx + ux, cy + uy)
        path.close()
    }

    /** Circular arc from angle [a0] sweeping [sweep] radians, appended as cubics (no moveTo). */
    private fun arc(path: PathData, cx: Float, cy: Float, r: Float, a0: Float, sweep: Float) {
        val n = max(1, ceil(abs(sweep) / (PI / 2f)).toInt())
        val step = sweep / n
        val k = 4f / 3f * tan(step / 4f)
        var a = a0
        repeat(n) {
            val a1 = a + step
            val x0 = cx + r * cos(a); val y0 = cy + r * sin(a)
            val x3 = cx + r * cos(a1); val y3 = cy + r * sin(a1)
            path.cubicTo(x0 - k * r * sin(a), y0 + k * r * cos(a), x3 + k * r * sin(a1), y3 - k * r * cos(a1), x3, y3)
            a = a1
        }
    }

    /** 2D tapered capsule: the exact outline of a sphere-swept cone under orthographic projection. */
    fun capsule(path: PathData, x1: Float, y1: Float, r1: Float, x2: Float, y2: Float, r2: Float) {
        val dx = x2 - x1; val dy = y2 - y1
        val d = sqrt(dx * dx + dy * dy)
        if (d <= abs(r1 - r2) + 1e-3f) {
            if (r1 >= r2) circle(path, x1, y1, r1) else circle(path, x2, y2, r2)
            return
        }
        val base = atan2(dy, dx)
        val theta = acos(((r1 - r2) / d).coerceIn(-1f, 1f))
        val aPlus = base + theta
        val aMinus = base - theta
        // Counter-clockwise (y up), like every other closed shape here, so shapes can share one path
        // under the non-zero fill rule without cancelling where they overlap.
        path.moveTo(x1 + r1 * cos(aMinus), y1 + r1 * sin(aMinus))
        path.lineTo(x2 + r2 * cos(aMinus), y2 + r2 * sin(aMinus))
        arc(path, x2, y2, r2, aMinus, aPlus - aMinus)
        path.lineTo(x1 + r1 * cos(aPlus), y1 + r1 * sin(aPlus))
        arc(path, x1, y1, r1, aPlus, 2f * PI - (aPlus - aMinus))
        path.close()
    }

    /**
     * Projected outline of an ellipsoid (centre [c], local axes [frame], semi-axes [rx], [ry], [rz]).
     * The orthographic projection of an ellipsoid is an ellipse: with the quadric's matrix in camera
     * coordinates partitioned as [[A, b], [bᵀ, c]], the silhouette is vᵀ(A − b bᵀ / c)v = 1.
     * Returns the screen centre and the long semi-axis (for gradients).
     */
    fun ellipsoid(path: PathData, proj: Projector, c: Vec3, frame: Mat3, rx: Float, ry: Float, rz: Float): Float {
        val e = ellipsoidParams(proj, c, frame, rx, ry, rz)
        ellipse(path, e[0], e[1], e[2], e[3], e[4])
        return e[3]
    }

    /** The projected ellipse of an ellipsoid as [cx, cy, short semi-axis, long semi-axis, angle of the short axis]. */
    fun ellipsoidParams(proj: Projector, c: Vec3, frame: Mat3, rx: Float, ry: Float, rz: Float): FloatArray {
        var mxx = 0f; var mxy = 0f; var myy = 0f; var mxz = 0f; var myz = 0f; var mzz = 0f
        for (i in 0..2) {
            val axis = when (i) { 0 -> frame.xAxis; 1 -> frame.yAxis; else -> frame.zAxis }
            val r = when (i) { 0 -> rx; 1 -> ry; else -> rz }
            val w = 1f / (r * r)
            val ax = axis dot proj.right
            val ay = axis dot proj.up
            val az = axis dot proj.back
            mxx += w * ax * ax; mxy += w * ax * ay; myy += w * ay * ay
            mxz += w * ax * az; myz += w * ay * az; mzz += w * az * az
        }
        val a = mxx - mxz * mxz / mzz
        val b = mxy - mxz * myz / mzz
        val d = myy - myz * myz / mzz
        val tr = (a + d) / 2f
        val disc = sqrt(max(0f, (a - d) * (a - d) / 4f + b * b))
        val lMax = tr + disc
        val lMin = max(1e-6f, tr - disc)
        // The eigenvector at this angle belongs to the larger eigenvalue, i.e. the short semi-axis.
        val angle = 0.5f * atan2(2f * b, a - d)
        val semiShort = 1f / sqrt(lMax)
        val semiLong = 1f / sqrt(lMin)
        return floatArrayOf(proj.x(c), proj.y(c), semiShort, semiLong, angle)
    }

    /**
     * A muscle-belly outline: the ellipse (short semi-axis [a] along [angle], long [b]) narrowed towards
     * one end of its long axis ([taperSign] +1/-1, [taper] 0..1: teardrop) or both ends ([taperSign] 0:
     * spindle). It always lies inside the plain ellipse, so it never spills past the body part.
     */
    fun taperedEllipse(path: PathData, cx: Float, cy: Float, a: Float, b: Float, angle: Float, taperSign: Float, taper: Float) {
        val ux = cos(angle); val uy = sin(angle) // short axis
        val vx = -uy; val vy = ux // long axis
        val n = 28
        for (i in 0 until n) {
            val th = 2f * PI * i / n
            val along = cos(th) // -1..1 along the long axis
            val w = if (taperSign == 0f) 1f - taper * along * along else 1f - taper * (1f + taperSign * along) / 2f
            val x = cx + vx * b * along - ux * a * sin(th) * w
            val y = cy + vy * b * along - uy * a * sin(th) * w
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }

    /** Projected disc of radius [r] at [c] with unit normal [n]: an ellipse. */
    fun disc(path: PathData, proj: Projector, c: Vec3, n: Vec3, r: Float) {
        val nx = n dot proj.right; val ny = n dot proj.up; val nz = n dot proj.back
        val cx = proj.x(c); val cy = proj.y(c)
        if (sqrt(nx * nx + ny * ny) < 1e-4f) { circle(path, cx, cy, r); return }
        // Minor axis along the projected normal (scaled by |n·view|), major axis across it.
        ellipse(path, cx, cy, max(0.05f, r * abs(nz)), r, atan2(ny, nx))
    }

    /** Side band of a cylinder: the quad joining the major-axis tips of its two end discs. */
    fun cylinderBody(path: PathData, proj: Projector, a: Vec3, b: Vec3, r: Float) {
        val ax = proj.x(a); val ay = proj.y(a); val bx = proj.x(b); val by = proj.y(b)
        val dx = bx - ax; val dy = by - ay
        val l = sqrt(dx * dx + dy * dy)
        if (l < 1e-4f) return
        val px = -dy / l * r; val py = dx / l * r
        // Counter-clockwise, like the other shapes (see [capsule]).
        path.moveTo(ax - px, ay - py)
        path.lineTo(bx - px, by - py)
        path.lineTo(bx + px, by + py)
        path.lineTo(ax + px, ay + py)
        path.close()
    }

    fun polygon(path: PathData, xs: FloatArray, ys: FloatArray) {
        path.moveTo(xs[0], ys[0])
        for (i in 1 until xs.size) path.lineTo(xs[i], ys[i])
        path.close()
    }

    fun line(path: PathData, x0: Float, y0: Float, x1: Float, y1: Float) {
        path.moveTo(x0, y0)
        path.lineTo(x1, y1)
    }
}
