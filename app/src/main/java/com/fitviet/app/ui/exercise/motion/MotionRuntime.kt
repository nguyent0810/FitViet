package com.fitviet.app.ui.exercise.motion

import kotlin.math.max
import kotlin.math.min

/** Axis-aligned bounds in scene centimetres (y up). */
data class Bounds(val minX: Float, val minY: Float, val maxX: Float, val maxY: Float) {
    val width: Float get() = maxX - minX
    val height: Float get() = maxY - minY
    fun union(o: Bounds) = Bounds(min(minX, o.minX), min(minY, o.minY), max(maxX, o.maxX), max(maxY, o.maxY))
}

fun Scene.bounds(): Bounds {
    var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
    for (op in ops) {
        if (op.ink == Ink.SHADOW || !op.framed) continue
        val pts = op.path.pts
        var i = 0
        while (i < op.path.ptCount) {
            val x = pts[i]; val y = pts[i + 1]
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y
            i += 2
        }
    }
    return if (minX > maxX) Bounds(0f, 0f, 1f, 1f) else Bounds(minX, minY, maxX, maxY)
}

/**
 * Everything the renderer needs for one exercise: samples the clip, builds scenes, and knows the
 * framing (the union of the figure's bounds over the whole loop, so the camera never jumps).
 */
class MotionRuntime(val spec: MotionSpec, val style: MotionStyle = MotionStyle.SOLID) {
    val clip = MotionClip(spec)
    private val builder = SceneBuilder(spec.camera, spec.primary, spec.secondary, style)

    fun scene(seconds: Float): Scene = builder.build(clip.skeletonAt(seconds))

    fun staticScene(): Scene = builder.build(clip.staticSkeleton(), pulse = 1f)

    /** The still, built once (thumbnails and reduced motion redraw it for free). */
    val still: Scene by lazy { staticScene() }

    /** Framing for the animated loop. */
    val loopBounds: Bounds by lazy {
        var b = staticScene().bounds()
        val n = 40
        for (i in 0 until n) b = b.union(scene(clip.cycleSeconds * i / n).bounds())
        b
    }

    /** Tighter framing for a still (thumbnails). */
    val staticBounds: Bounds by lazy { still.bounds() }
}

/** Maps scene centimetres (y up) into a pixel box: px = x·scale + dx, py = −y·scale + dy. */
class MotionFrame(val scale: Float, val dx: Float, val dy: Float) {
    companion object {
        /** Fits [b] centred in a [w]×[h] box with [padding] (fraction of the box) on every side. */
        fun fit(b: Bounds, w: Float, h: Float, padding: Float): MotionFrame {
            val pw = w * (1f - 2f * padding)
            val ph = h * (1f - 2f * padding)
            val scale = min(pw / b.width.coerceAtLeast(1f), ph / b.height.coerceAtLeast(1f))
            val cx = (b.minX + b.maxX) / 2f
            val cy = (b.minY + b.maxY) / 2f
            return MotionFrame(scale, w / 2f - cx * scale, h / 2f + cy * scale)
        }
    }
}
