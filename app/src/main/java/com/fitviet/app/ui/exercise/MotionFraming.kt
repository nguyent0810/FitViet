package com.fitviet.app.ui.exercise

import com.fitviet.app.ui.exercise.motion.Bounds
import com.fitviet.app.ui.exercise.motion.Camera
import com.fitviet.app.ui.exercise.motion.Ink
import com.fitviet.app.ui.exercise.motion.Scene
import com.fitviet.app.ui.exercise.motion.Skeleton
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * r2-motion-polish — framing and camera choices of the app's exercise visuals, on top of the engine's
 * scenes (no body, template or equipment drawing changes; design doc §11).
 */
internal object MotionFraming {

    /** Thumbnails at most this many dp on their short side are framed by [compactBounds]. */
    const val COMPACT_MAX_DP = 72

    /** How far (fraction of the figure's larger side) equipment may reach past the figure in a compact thumbnail. */
    const val COMPACT_MARGIN = 0.16f

    private val FIGURE_INKS = setOf(Ink.BODY, Ink.BODY_FAR, Ink.HAIR, Ink.SHOE, Ink.MUSCLE_PRIMARY, Ink.MUSCLE_SECONDARY)

    /**
     * Framing for a small still (44–64 dp list thumbnails): the figure plus the part of the equipment
     * near it (what the hands, feet or back touch), so a machine's lever arm, a long landmine bar or a
     * wide plate crops at the card edge instead of shrinking the figure. Scenery the engine already
     * leaves out of framing (towers, uprights, rails) stays out. Falls back to [fallback] for a scene
     * without a figure.
     */
    fun compactBounds(scene: Scene, fallback: Bounds): Bounds {
        var figure: Bounds? = null
        var gear: Bounds? = null
        for (op in scene.ops) {
            if (op.ink == Ink.SHADOW || !op.framed || op.path.ptCount == 0) continue
            val b = boundsOf(op.path.pts, op.path.ptCount)
            if (op.ink in FIGURE_INKS) figure = figure?.union(b) ?: b else gear = gear?.union(b) ?: b
        }
        val body = figure ?: return fallback
        val m = COMPACT_MARGIN * max(body.width, body.height)
        val near = Bounds(body.minX - m, body.minY - m, body.maxX + m, body.maxY + m)
        val kept = gear?.let { intersect(it, near) } ?: return body
        return body.union(kept)
    }

    private fun boundsOf(pts: FloatArray, count: Int): Bounds {
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        var i = 0
        while (i < count) {
            val x = pts[i]; val y = pts[i + 1]
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y
            i += 2
        }
        return Bounds(minX, minY, maxX, maxY)
    }

    private fun intersect(a: Bounds, b: Bounds): Bounds? {
        val r = Bounds(max(a.minX, b.minX), max(a.minY, b.minY), min(a.maxX, b.maxX), min(a.maxY, b.maxY))
        return if (r.minX < r.maxX && r.minY < r.maxY) r else null
    }

    // ------------------------------------------------------------------ hero camera for lying exercises

    /** Body positions whose side-on "front" preset looked up the legs (design doc §11). */
    val LYING_POSITIONS = setOf("SUPINE", "PRONE", "SIDE_LYING")

    /** Elevation of the lying "front" view: high enough to see the head and chest over the knees. */
    const val LYING_FRONT_PITCH = 40f

    /** A trunk within this many degrees of horizontal counts as lying (a superman or cobra top at ~40° and a 30–45° incline bench still do). */
    private const val LYING_MAX_TRUNK_DEG = 46f

    /**
     * The yaw that looks at a lying figure from its feet, or null when [skeleton]'s trunk is not near
     * horizontal. Yaw follows the engine: the viewer sits along (sin yaw, 0, cos yaw).
     */
    fun feetEndYaw(skeleton: Skeleton): Float? {
        val trunk = skeleton.neckBase - skeleton.pelvis
        val len = trunk.length
        if (len < 1f || abs(trunk.y) > len * sin(Math.toRadians(LYING_MAX_TRUNK_DEG.toDouble())).toFloat()) return null
        val dx = skeleton.pelvis.x - skeleton.head.x
        val dz = skeleton.pelvis.z - skeleton.head.z
        if (sqrt(dx * dx + dz * dz) < 1f) return null
        return Math.toDegrees(atan2(dx, dz).toDouble()).toFloat()
    }

    /**
     * The camera the hero draws for [angle]: null keeps the authored camera (the preset nearest to it).
     * For a lying exercise ([lyingFeetYaw] set) the front preset looks from the feet end, raised to
     * [LYING_FRONT_PITCH], so the head and chest read above the legs instead of hiding behind them.
     */
    fun heroCamera(angle: MotionAngle, authored: Camera, lyingFeetYaw: Float?): Camera? = when {
        angle == MotionAngle.FRONT && lyingFeetYaw != null -> authored.copy(yaw = lyingFeetYaw, pitch = max(authored.pitch, LYING_FRONT_PITCH))
        else -> MotionAngle.yawFor(angle, authored.yaw)?.let { authored.copy(yaw = it) }
    }
}
