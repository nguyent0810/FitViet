package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.domain.MuscleRegion
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** The two looks the engine can draw (see the design doc's style A/B comparison). */
enum class MotionStyle {
    /** Refined solid: two-tone cel shading, dark contour plus a light rim, anatomical highlight shapes. */
    SOLID,

    /** Premium line: monoline contour drawing over a near-background fill, accent-filled muscles. */
    LINE,
}

/**
 * Draws a [Skeleton] as a stylised athletic figure plus its equipment, depth-sorted for the camera.
 *
 * Each body chain (torso with neck, head, each arm, each leg) is one group. Its parts are analytic
 * [Sweep]s: elliptical cross-sections swept along the bones, with the anatomy (deltoid cap, biceps,
 * forearm swell, chest and lat taper, waist, glutes, quads, calves) built into the sections, and
 * semicircular joint caps of matching radius so consecutive parts union into one continuous outline.
 * A group is drawn as one union: rim and contour passes (grown copies, merged into one fill) under
 * the base tone, then a lit copy of every part (shrunk, shifted towards the light) for two-tone cel
 * shading that runs continuously across the joints. Hair, shoes and soles are overlay layers on top
 * of the skin. Target muscles are tapered belly shapes clipped to the chain's own outline.
 */
class SceneBuilder(
    private val camera: Camera,
    private val primary: Set<MuscleRegion>,
    private val secondary: Set<MuscleRegion>,
    private val style: MotionStyle = MotionStyle.SOLID,
) {
    private val proj = Projector(camera)
    private val solid = style == MotionStyle.SOLID

    /** [pulse] 0..1 (from the pose's effort) brightens the target-muscle highlight. */
    fun build(sk: Skeleton, pulse: Float = sk.effort): Scene {
        val groups = ArrayList<Group>(24)
        shadow(sk, groups)
        val torso = torso(sk, groups)
        head(sk, groups)
        for (limb in Limb.entries) {
            if (limb.isArm) arm(sk, limb, torso, groups) else leg(sk, limb, torso, groups)
        }
        for (eq in sk.equipment) equipment(eq, sk, groups)

        // One soft light gradient across the whole body, so groups meet without tonal seams.
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        for (g in groups) if (g.body) {
            minX = min(minX, g.minX); maxX = max(maxX, g.maxX); minY = min(minY, g.minY); maxY = max(maxY, g.maxY)
        }
        val bodyGradient = if (minX < maxX && solid) gradientFor(minX, minY, maxX, maxY, SHADE_LIT, SHADE_DARK) else null

        groups.sortBy { it.depth }
        val ops = ArrayList<Op>(320)
        val primaryAlpha = 0.86f + 0.14f * pulse
        val secondaryAlpha = 0.42f + 0.13f * pulse
        val torsoDepth = torso.depth
        for (g in groups) {
            val overlapsBody = g.minX < maxX && g.maxX > minX && g.minY < maxY && g.maxY > minY
            if (g.ghostInFront && g.depth > torsoDepth - 4f && overlapsBody) {
                ghost(g, ops)
                continue
            }
            emit(g, ops, bodyGradient, primaryAlpha, secondaryAlpha)
        }
        return Scene(coalesce(ops))
    }

    private val baseShade = if (solid) SHADE_SHADOW else 0f
    private val litShade = SHADE_LIT_TONE

    private fun gradientFor(minX: Float, minY: Float, maxX: Float, maxY: Float, lit: Float, dark: Float): Gradient {
        val cx = (minX + maxX) / 2f; val cy = (minY + maxY) / 2f
        val half = max(maxX - minX, maxY - minY) / 2f
        return Gradient(cx + Projector.LIGHT_X * half, cy + Projector.LIGHT_Y * half, cx - Projector.LIGHT_X * half, cy - Projector.LIGHT_Y * half, lit, dark)
    }

    /**
     * Merges runs of consecutive opaque plain fills with the same colour and gradient into one path:
     * painting them one after another or as one non-zero path gives identical pixels, and each draw
     * call costs about the same however small its path (most of the frame time on device).
     */
    private fun coalesce(ops: List<Op>): List<Op> {
        val out = ArrayList<Op>(ops.size)
        var i = 0
        while (i < ops.size) {
            val op = ops[i]
            var j = i + 1
            if (op.isPlainFill()) {
                while (j < ops.size && ops[j].isPlainFill() && ops[j].ink == op.ink && ops[j].shade == op.shade && ops[j].gradient === op.gradient && ops[j].framed == op.framed) j++
            }
            if (j - i == 1) {
                out += op
            } else {
                val merged = PathData()
                for (k in i until j) merged.append(ops[k].path)
                out += Op(merged, op.ink, op.shade, 1f, op.gradient, framed = op.framed)
            }
            i = j
        }
        return out
    }

    private fun Op.isPlainFill() = stroke == 0f && radial == null && clip == null && alpha >= 1f

    // ---------------------------------------------------------------- groups

    private class Prim(
        val path: PathData,
        val depth: Float,
        val ink: Ink,
        val shade: Float = 0f,
        val region: MuscleRegion? = null,
        /** How much the muscle's outer surface faces the camera (-1..1). */
        val facing: Float = 0f,
        val alpha: Float = 1f,
        val strokeOnly: Float = 0f,
        /** Grown by half the contour width: filled in the contour pass (fills are far cheaper than strokes). */
        val outline: PathData? = null,
        /** Grown further: the rim-light pass. */
        val rim: PathData? = null,
        /** Smaller copy shifted towards the light: the lit tone of the two-tone shading. */
        val lit: PathData? = null,
        /** Tapered belly outline used for the highlight. */
        val belly: PathData? = null,
        val bellyGlow: PathData? = null,
        val bellyEdge: PathData? = null,
        /** 0 = skin; 1, 2 = overlay layers drawn over the skin (hair, shoe, sole). */
        val layer: Int = 0,
        /** The body part a muscle belongs to (never redrawn over its own muscle). */
        val host: Prim? = null,
        /** Alpha ramp for the contour when redrawn over a muscle: zero at the part's proximal joint. */
        val redrawFade: Gradient? = null,
        /** Alpha ramp for this part's contour and rim in its group's pass (a limb root over the trunk). */
        var outlineFade: Gradient? = null,
        /** Contributes only its contour and rim to the group's union (a near thigh's root in the trunk group). */
        val outlineOnly: Boolean = false,
        val minX: Float = 0f, val minY: Float = 0f, val maxX: Float = 0f, val maxY: Float = 0f,
    ) {
        /** Muscle prims are highlight shapes only: no fill, no contour. */
        val isMuscle: Boolean get() = region != null
    }



    private class Group(
        val outlined: Boolean,
        val gradient: Boolean = true,
        val depthOverride: Float? = null,
        val body: Boolean = false,
        val framed: Boolean = true,
        /** Equipment that turns into a see-through ghost when it sits in front of the body (near plates). */
        val ghostInFront: Boolean = false,
    ) {
        val prims = ArrayList<Prim>(16)
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        val depth: Float by lazy {
            depthOverride ?: run {
                val parts = prims.filter { !it.isMuscle && !it.outlineOnly }
                if (parts.isEmpty()) 0f else parts.sumOf { it.depth.toDouble() }.toFloat() / parts.size
            }
        }
        fun extend(cx: Float, cy: Float, r: Float) {
            minX = min(minX, cx - r); maxX = max(maxX, cx + r); minY = min(minY, cy - r); maxY = max(maxY, cy + r)
        }
    }

    /** Near-side equipment over the body: a faint fill plus its edges, so the body stays readable behind it. */
    private fun ghost(g: Group, ops: MutableList<Op>) {
        val merged = PathData()
        for (p in g.prims) if (p.strokeOnly == 0f) merged.append(p.path)
        val ink = g.prims.firstOrNull { it.ink == Ink.PLATE }?.ink ?: g.prims.first().ink
        ops += Op(merged, ink, shade = 0.05f, alpha = 0.30f, framed = g.framed)
        ops += Op(merged, ink, shade = 0.30f, alpha = 0.65f, stroke = 0.35f, framed = g.framed)
    }

    private fun emit(g: Group, ops: MutableList<Op>, bodyGradient: Gradient?, primaryAlpha: Float, secondaryAlpha: Float) {
        if (g.prims.isEmpty()) return
        if (!g.framed) {
            val local = ArrayList<Op>()
            emit(Group(g.outlined, g.gradient, g.depth, g.body).also { it.prims += g.prims; it.minX = g.minX; it.maxX = g.maxX; it.minY = g.minY; it.maxY = g.maxY }, local, bodyGradient, primaryAlpha, secondaryAlpha)
            local.mapTo(ops) { Op(it.path, it.ink, it.shade, it.alpha, it.gradient, it.radial, it.stroke, it.clip, framed = false) }
            return
        }
        val sorted = g.prims.sortedBy { it.depth }
        val gradient = when {
            g.body -> bodyGradient
            g.gradient && g.minX < g.maxX && solid -> gradientFor(g.minX, g.minY, g.maxX, g.maxY, SHADE_LIT, SHADE_DARK)
            else -> null
        }
        if (g.outlined) {
            if (g.body && solid) {
                val rim = PathData()
                for (p in sorted) if (!p.isMuscle) p.rim?.let { if (p.outlineFade == null) rim.append(it) else ops += Op(it, Ink.RIM, gradient = p.outlineFade) }
                if (!rim.isEmpty) ops += Op(rim, Ink.RIM)
            }
            // One merged path for the whole group's grown shapes: a single fill draws the contour of the union.
            val merged = PathData()
            for (p in sorted) {
                if (p.strokeOnly != 0f || p.isMuscle) continue
                when {
                    p.outline == null -> ops += Op(p.path, Ink.OUTLINE, stroke = OUTLINE_WIDTH)
                    p.outlineFade != null -> ops += Op(p.outline, Ink.OUTLINE, gradient = p.outlineFade)
                    else -> merged.append(p.outline)
                }
            }
            if (!merged.isEmpty) ops += Op(merged, Ink.OUTLINE)
        }
        // Skin: every part's base tone (the shadow side in SOLID), then every part's lit tone, so the
        // light falls continuously across joints. Then overlay layers (hair, shoe, sole) the same way.
        // Overlay prims are drawn whole (base then lit) one after another, so a nearer one covers a farther one.
        val maxLayer = sorted.maxOf { it.layer }
        for (layer in 0..maxLayer) {
            for (p in sorted) {
                if (p.layer != layer || p.isMuscle || p.outlineOnly) continue
                if (p.strokeOnly > 0f) {
                    ops += Op(p.path, p.ink, shade = p.shade, alpha = p.alpha, stroke = p.strokeOnly)
                    continue
                }
                val shade = if (p.ink.isBodyTone()) p.shade + baseShade else p.shade
                ops += Op(p.path, p.ink, shade = shade, alpha = p.alpha, gradient = if (p.ink.isBodyTone() || g.gradient) gradient else null)
                if (layer > 0 && solid && g.body) p.lit?.let { ops += Op(it, p.ink, shade = p.shade + litShade, gradient = gradient) }
            }
            if (layer == 0 && solid && g.body) for (p in sorted) if (p.layer == 0 && !p.isMuscle && !p.outlineOnly) p.lit?.let { ops += Op(it, p.ink, shade = p.shade + litShade, gradient = gradient) }
        }

        // Muscles: highlights clipped to the chain's skin, in depth order; parts of the same chain well in
        // front of a highlighted belly are drawn again on top of it (the forearm over the biceps in a curl).
        var skin: PathData? = null
        for ((index, p) in sorted.withIndex()) {
            val region = p.region ?: continue
            val belly = p.belly ?: continue
            val highlight = when (region) {
                in primary -> Ink.MUSCLE_PRIMARY to primaryAlpha
                in secondary -> Ink.MUSCLE_SECONDARY to secondaryAlpha
                else -> null
            }
            // Muscles on the far side of their part fade out (their part hides them).
            val visible = ((p.facing + 0.62f) / 0.5f).coerceIn(0f, 1f)
            if (visible <= 0.02f) continue
            if (skin == null) {
                skin = PathData()
                for (q in sorted) if (!q.isMuscle && !q.outlineOnly && q.layer == 0 && q.strokeOnly == 0f) skin.append(q.path)
            }
            if (highlight == null) {
                if (!solid && p.facing > 0.35f) {
                    // Line style: faint anatomical contour lines on muscles that face us.
                    ops += Op(belly, Ink.OUTLINE, alpha = 0.32f * p.facing, stroke = 0.28f, clip = skin)
                }
                continue
            }
            val (ink, alpha0) = highlight
            val alpha = alpha0 * visible
            val hg = if (p.maxX > p.minX) gradientFor(p.minX, p.minY, p.maxX, p.maxY, 0.16f, -0.16f) else null
            if (solid) p.bellyGlow?.let { ops += Op(it, ink, alpha = 0.22f * alpha, clip = skin) }
            // A darker edge just outside the belly defines the muscle on the smooth skin.
            if (solid && ink == Ink.MUSCLE_PRIMARY) p.bellyEdge?.let { ops += Op(it, ink, shade = -0.32f, alpha = 0.7f * alpha, clip = skin) }
            ops += Op(belly, ink, alpha = alpha, gradient = hg, clip = skin)
            if (!solid) ops += Op(belly, Ink.OUTLINE, alpha = 0.55f * visible, stroke = 0.3f, clip = skin)
            for (k in index + 1 until sorted.size) {
                val q = sorted[k]
                if (q.isMuscle || q.outlineOnly || q.strokeOnly > 0f || q === p.host || q.layer != 0 || q.depth < p.depth + REDRAW_DEPTH) continue
                if (q.maxX < p.minX || q.minX > p.maxX || q.maxY < p.minY || q.minY > p.maxY) continue
                q.outline?.let { ops += Op(it, Ink.OUTLINE, gradient = q.redrawFade) }
                val qs = if (q.ink.isBodyTone()) q.shade + baseShade else q.shade
                ops += Op(q.path, q.ink, shade = qs, gradient = gradient)
                if (solid) q.lit?.let { ops += Op(it, q.ink, shade = q.shade + litShade, gradient = gradient) }
            }
        }
    }

    private fun Ink.isBodyTone() = this == Ink.BODY || this == Ink.BODY_FAR || this == Ink.SHOE || this == Ink.HAIR

    // ---------------------------------------------------------------- primitives

    /** Muscle belly shape: how its highlight narrows ([taperSign] towards [distal]; 0 = spindle). */
    private class Belly(val distal: Vec3?, val taper: Float, val spindle: Boolean = false)

    /** Whether a muscle needs a shape at all (highlighted, or the line style's faint definition). */
    private fun wanted(region: MuscleRegion) = !solid || region in primary || region in secondary

    /** A target-muscle highlight: a tapered belly inside the projected ellipsoid, clipped to the chain later. */
    private fun Group.muscle(c: Vec3, frame: Mat3, rx: Float, ry: Float, rz: Float, region: MuscleRegion, outward: Vec3, belly: Belly, host: Prim) {
        if (!wanted(region)) return
        val e = Shapes.ellipsoidParams(proj, c, frame, rx, ry, rz)
        val cx = e[0]; val cy = e[1]; val a = e[2]; val b = e[3]; val ang = e[4]
        val facing = ((outward.normalized() dot proj.back) * 1.3f).coerceIn(-1f, 1f)
        val longX = -sin(ang); val longY = cos(ang)
        var sign = 0f
        if (!belly.spindle && belly.distal != null) {
            val dx = belly.distal dot proj.right; val dy = belly.distal dot proj.up
            val d = dx * longX + dy * longY
            sign = if (d >= 0f) 1f else -1f
            // Foreshortened along the view: no visible taper direction.
            if (abs(d) < 0.25f) sign = 0f
        }
        val taper = if (belly.spindle || sign != 0f) belly.taper else belly.taper * 0.5f
        val bellyPath = PathData().also { Shapes.taperedEllipse(it, cx, cy, a * 0.94f, b * 0.94f, ang, sign, taper) }
        val glow = if (solid) PathData().also { Shapes.taperedEllipse(it, cx, cy, a + 0.6f, b + 0.6f, ang, sign, taper * 0.8f) } else null
        val edge = if (solid) PathData().also { Shapes.taperedEllipse(it, cx, cy, a * 0.94f + 0.32f, b * 0.94f + 0.32f, ang, sign, taper * 0.95f) } else null
        prims += Prim(
            bellyPath, proj.depth(c) + max(0f, facing) * 2f, Ink.BODY, region = region, facing = facing,
            belly = bellyPath, bellyGlow = glow, bellyEdge = edge, host = host, minX = cx - b, minY = cy - b, maxX = cx + b, maxY = cy + b,
        )
    }

    /** A body part from cross-sections, with its contour, rim and lit copies. */
    private fun Group.sweep(
        sections: List<Section>, ink: Ink, shade: Float = 0f, roundA: Boolean = true, roundB: Boolean = true,
        depthBias: Float = 0f, layer: Int = 0, flatCapA: Float = 0.6f,
    ): Prim {
        val s = Sweep.of(proj, sections, roundA, roundB, flatCapA)
        val path = PathData().also { s.emit(it) }
        val grown = if (outlined) PathData().also { s.emit(it, grow = OUTLINE_GROW) } else null
        val rim = if (outlined && body && solid) PathData().also { s.emit(it, grow = OUTLINE_GROW + RIM_WIDTH) } else null
        val lit = if (body && solid) {
            val off = (1f - LIT_SCALE) * s.meanHalfWidth * 0.92f
            PathData().also { s.emit(it, scale = LIT_SCALE, sx = Projector.LIGHT_X * off, sy = Projector.LIGHT_Y * off) }
        } else {
            null
        }
        minX = min(minX, s.minX); maxX = max(maxX, s.maxX); minY = min(minY, s.minY); maxY = max(maxY, s.maxY)
        // A redrawn part keeps no contour at the joint it grows from (the knee is not an edge over the thigh).
        val j0 = sections.first().center; val j1 = sections.last().center
        val jx = proj.x(j0); val jy = proj.y(j0)
        var dx = proj.x(j1) - jx; var dy = proj.y(j1) - jy
        val dl = sqrt(dx * dx + dy * dy)
        if (dl > 1e-3f) { dx /= dl; dy /= dl } else { dx = 0f; dy = 1f }
        val reach = s.meanHalfWidth * 1.8f
        val fade = Gradient(jx, jy, jx + dx * reach, jy + dy * reach, 0f, 0f, alpha0 = 0f, alpha1 = 1f)
        val prim = Prim(path, s.depth + depthBias, ink, shade, outline = grown, rim = rim, lit = lit, layer = layer, redrawFade = fade,
            minX = s.minX, minY = s.minY, maxX = s.maxX, maxY = s.maxY)
        prims += prim
        return prim
    }

    /** A rigid ellipsoid part (head) with contour, rim and lit copies. */
    private fun Group.ellipsoid(c: Vec3, frame: Mat3, rx: Float, ry: Float, rz: Float, ink: Ink, shade: Float = 0f, depthBias: Float = 0f, layer: Int = 0): Prim {
        val e = Shapes.ellipsoidParams(proj, c, frame, rx, ry, rz)
        val cx = e[0]; val cy = e[1]; val a = e[2]; val b = e[3]; val ang = e[4]
        val path = PathData().also { Shapes.ellipse(it, cx, cy, a, b, ang) }
        val grown = if (outlined) PathData().also { Shapes.ellipse(it, cx, cy, a + OUTLINE_GROW, b + OUTLINE_GROW, ang) } else null
        val rim = if (outlined && body && solid) PathData().also { Shapes.ellipse(it, cx, cy, a + OUTLINE_GROW + RIM_WIDTH, b + OUTLINE_GROW + RIM_WIDTH, ang) } else null
        val lit = if (body && solid) litEllipse(cx, cy, a, b, ang) else null
        extend(cx, cy, b)
        val prim = Prim(path, proj.depth(c) + depthBias, ink, shade, outline = grown, rim = rim, lit = lit, layer = layer,
            minX = cx - b, minY = cy - b, maxX = cx + b, maxY = cy + b)
        prims += prim
        return prim
    }

    /** The lit copy: scaled to [LIT_SCALE] and shifted towards the light, staying inside the ellipse. */
    private fun litEllipse(cx: Float, cy: Float, a: Float, b: Float, ang: Float): PathData {
        val ux = cos(ang); val uy = sin(ang)
        val cosPhi = Projector.LIGHT_X * ux + Projector.LIGHT_Y * uy
        val sinPhi = sqrt((1f - cosPhi * cosPhi).coerceAtLeast(0f))
        val extent = sqrt((a * cosPhi) * (a * cosPhi) + (b * sinPhi) * (b * sinPhi))
        val off = (1f - LIT_SCALE) * extent * 0.92f
        return PathData().also { Shapes.ellipse(it, cx + Projector.LIGHT_X * off, cy + Projector.LIGHT_Y * off, a * LIT_SCALE, b * LIT_SCALE, ang) }
    }

    private fun Group.capsule(a: Vec3, ra: Float, b: Vec3, rb: Float, ink: Ink, shade: Float = 0f, depthBias: Float = 0f, layer: Int = 0): Prim {
        val path = PathData()
        val ax = proj.x(a); val ay = proj.y(a); val bx = proj.x(b); val by = proj.y(b)
        Shapes.capsule(path, ax, ay, ra, bx, by, rb)
        val grown = if (outlined) PathData().also { Shapes.capsule(it, ax, ay, ra + OUTLINE_GROW, bx, by, rb + OUTLINE_GROW) } else null
        val rim = if (outlined && body && solid) PathData().also { Shapes.capsule(it, ax, ay, ra + OUTLINE_GROW + RIM_WIDTH, bx, by, rb + OUTLINE_GROW + RIM_WIDTH) } else null
        val lit = if (body && solid) {
            val r = (ra + rb) / 2f
            val off = (1f - LIT_SCALE) * r * 0.92f
            val ox = Projector.LIGHT_X * off; val oy = Projector.LIGHT_Y * off
            PathData().also { Shapes.capsule(it, ax + ox, ay + oy, ra * LIT_SCALE, bx + ox, by + oy, rb * LIT_SCALE) }
        } else {
            null
        }
        extend(ax, ay, ra); extend(bx, by, rb)
        val prim = Prim(
            path, proj.depth(lerp(a, b, 0.5f)) + depthBias, ink, shade, outline = grown, rim = rim, lit = lit, layer = layer,
            minX = min(ax - ra, bx - rb), minY = min(ay - ra, by - rb), maxX = max(ax + ra, bx + rb), maxY = max(ay + ra, by + rb),
        )
        prims += prim
        return prim
    }

    /** Cylinder between [a] and [b]: far cap, side band, near cap (lighter, it faces the viewer). */
    private fun Group.cylinder(a: Vec3, b: Vec3, r: Float, ink: Ink, shade: Float = 0f, capShade: Float = 0.1f, hub: Float = 0f) {
        val axis = (b - a).normalized()
        val near = if (proj.depth(a) > proj.depth(b)) a else b
        val far = if (near === a) b else a
        val d = proj.depth(lerp(a, b, 0.5f))
        val farCap = PathData().also { Shapes.disc(it, proj, far, axis, r) }
        val band = PathData().also { Shapes.cylinderBody(it, proj, a, b, r) }
        val nearCap = PathData().also { Shapes.disc(it, proj, near, axis, r) }
        extend(proj.x(a), proj.y(a), r); extend(proj.x(b), proj.y(b), r)
        val g = OUTLINE_GROW * 0.7f
        prims += Prim(farCap, d - 0.003f, ink, shade - 0.06f, outline = if (outlined) PathData().also { Shapes.disc(it, proj, far, axis, r + g) } else null)
        prims += Prim(band, d - 0.002f, ink, shade - 0.03f, outline = if (outlined) PathData().also { Shapes.cylinderBody(it, proj, a, b, r + g) } else null)
        prims += Prim(nearCap, d - 0.001f, ink, shade + capShade, outline = if (outlined) PathData().also { Shapes.disc(it, proj, near, axis, r + g) } else null)
        if (hub > 0f) {
            prims += Prim(PathData().also { Shapes.disc(it, proj, near, axis, hub) }, d, Ink.METAL, 0.05f)
        }
    }

    /** Box with half-extents along [frame]'s axes; each visible face shaded by its normal. */
    private fun Group.box(c: Vec3, frame: Mat3, hx: Float, hy: Float, hz: Float, ink: Ink, shade: Float = 0f) {
        val ax = arrayOf(frame.xAxis * hx, frame.yAxis * hy, frame.zAxis * hz)
        val d = proj.depth(c)
        for (axis in 0..2) for (sgn in intArrayOf(-1, 1)) {
            val n = ax[axis].normalized() * sgn.toFloat()
            val facing = n dot proj.back
            if (facing <= 1e-3f) continue
            val o = (axis + 1) % 3; val p = (axis + 2) % 3
            val center = c + ax[axis] * sgn.toFloat()
            val corners = arrayOf(
                center + ax[o] + ax[p], center + ax[o] - ax[p], center - ax[o] - ax[p], center - ax[o] + ax[p],
            )
            val xs = FloatArray(4) { proj.x(corners[it]) }
            val ys = FloatArray(4) { proj.y(corners[it]) }
            for (i in 0..3) extend(xs[i], ys[i], 0f)
            val path = PathData().also { Shapes.polygon(it, xs, ys) }
            val lit = (n dot Vec3.Y) * 0.12f + (n dot proj.right) * -0.06f
            prims += Prim(path, d + facing * 0.01f, ink, shade + lit)
        }
    }

    private fun Group.line(a: Vec3, b: Vec3, width: Float, ink: Ink, alpha: Float = 1f) {
        val path = PathData().also { Shapes.line(it, proj.x(a), proj.y(a), proj.x(b), proj.y(b)) }
        extend(proj.x(a), proj.y(a), width); extend(proj.x(b), proj.y(b), width)
        prims += Prim(path, proj.depth(lerp(a, b, 0.5f)), ink, alpha = alpha, strokeOnly = width)
    }

    // ---------------------------------------------------------------- body

    private fun shadow(sk: Skeleton, out: MutableList<Group>) {
        val g = Group(outlined = false, gradient = false, depthOverride = -10_000f)
        val pts = Limb.entries.map { sk.limb(it).end } + listOf(sk.pelvis, sk.neckBase, sk.head)
        val minX = pts.minOf { it.x } - 12f; val maxX = pts.maxOf { it.x } + 12f
        val cx = (minX + maxX) / 2f
        val rx = (maxX - minX) / 2f
        // Soft contact shadow: stacked translucent ellipses approximate a smooth falloff.
        for ((i, scale) in floatArrayOf(1.0f, 0.86f, 0.72f, 0.58f, 0.44f).withIndex()) {
            val path = PathData()
            Shapes.ellipsoid(path, proj, Vec3(cx, 0f, 0f), Mat3.IDENTITY, rx * scale, 0.01f, 28f * scale)
            g.prims += Prim(path, -10_000f + i, Ink.SHADOW, alpha = 0.06f)
        }
        out += g
    }

    private class TorsoParts(val group: Group, val trunk: Prim) {
        val depth: Float get() = group.depth
    }

    /**
     * Trunk and neck as one sweep from the crotch to under the jaw: glutes and hips, a natural waist,
     * the rib cage widening into the lats and chest, the shoulder line and the trapezius slope into
     * the neck. Sections follow the pelvis, lumbar and chest frames, so the spine bends smoothly.
     */
    private fun torso(sk: Skeleton, out: MutableList<Group>): TorsoParts {
        // Sorted by the pelvis: legs compare against the hips they grow from (see [LEG_DEPTH_BIAS]),
        // not against the trunk's mean, which a camera pitched down would bring "nearer" than the thighs.
        val g = Group(outlined = true, body = true, depthOverride = proj.depth(sk.pelvis))
        val base = sk.pelvisFrame
        val lum = sk.lumbarFrame
        val chest = sk.chestFrame
        val hf = sk.headFrame
        val p = sk.pelvis
        val w = sk.waist
        val nb = sk.neckBase
        val ink = Ink.BODY
        val sections = listOf(
            Section.inFrame(p, base, Vec3(0f, -8.5f, 0f), 8.8f, 8.4f, cf = -2.6f),
            Section.inFrame(p, base, Vec3(0f, -2.5f, 0f), 11.4f, 13.4f, cf = -2.3f),
            Section.inFrame(p, base, Vec3(0f, 5f, 0f), 10.4f, 14.4f, cf = -0.7f),
            Section.inFrame(p, lum, Vec3(0f, 14f, 0f), 9.4f, 12.9f, cf = 0.2f),
            Section.inFrame(w, chest, Vec3(0f, 0f, 0f), 10.0f, 14.2f, cf = 0.5f),
            Section.inFrame(w, chest, Vec3(0f, 7f, 0f), 11.4f, 16.8f, cf = 1.2f),
            Section.inFrame(w, chest, Vec3(0f, 14f, 0f), 12.2f, 18.4f, cf = 2.0f),
            Section.inFrame(w, chest, Vec3(0f, 19.5f, 0f), 10.6f, 17.6f, cf = 0.3f),
            Section.inFrame(w, chest, Vec3(-1f, 24f, 0f), 7.8f, 12.6f, cf = -0.6f),
            Section.inFrame(nb, chest, Vec3(-0.5f, 0f, 0f), 6.0f, 7.2f, cf = -0.2f),
            Section.inFrame(nb, hf, Vec3(1f, 5f, 0f), 5.2f, 5.5f),
            Section.inFrame(nb, hf, Vec3(1.8f, 10f, 0f), 5.0f, 5.2f),
        )
        val trunk = g.sweep(sections, ink, roundA = false)
        val backP = -base.xAxis
        val down = -chest.yAxis
        for (s in floatArrayOf(1f, -1f)) {
            g.muscle(p + base * Vec3(-7f, -2.8f, 6.6f * s), base, 7.4f, 9.2f, 7.2f, MuscleRegion.GLUTES, backP + base.zAxis * (0.3f * s), Belly(-base.yAxis, 0.25f), trunk)
        }
        g.muscle(p + lum * Vec3(8.5f, 11f, 0f), lum, 3.4f, 12.5f, 6.4f, MuscleRegion.ABS, lum.xAxis, Belly(-lum.yAxis, 0.3f), trunk)
        for (s in floatArrayOf(1f, -1f)) {
            g.muscle(p + lum * Vec3(2f, 11.5f, 9.6f * s), lum, 7f, 10.5f, 3.4f, MuscleRegion.OBLIQUES, lum.zAxis * s, Belly(-lum.yAxis, 0.45f), trunk)
        }
        g.muscle(p + lum * Vec3(-7.2f, 13f, 0f), lum, 3.4f, 12f, 6.8f, MuscleRegion.LOWER_BACK, -lum.xAxis, Belly(-lum.yAxis, 0.3f), trunk)
        for (s in floatArrayOf(1f, -1f)) {
            val pecFrame = chest * Mat3.rotX(-24f * s)
            // Fan-shaped pec: broad at the sternum, narrowing towards its insertion under the deltoid.
            g.muscle(w + chest * Vec3(10.2f, 17.4f, 8.3f * s), pecFrame, 3.6f, 6.2f, 9.6f, MuscleRegion.CHEST, chest.xAxis + chest.zAxis * (0.25f * s), Belly(chest.zAxis * s + chest.yAxis * 0.6f, 0.55f), trunk)
            val latFrame = chest * Mat3.rotX(12f * s)
            g.muscle(w + chest * Vec3(-4f, 12.5f, 12.8f * s), latFrame, 6.8f, 14f, 5f, MuscleRegion.LATS, chest.zAxis * s - chest.xAxis * 0.6f, Belly(down, 0.6f), trunk)
        }
        g.muscle(w + chest * Vec3(-4.2f, 24.5f, 0f), chest, 5.6f, 7f, 12.8f, MuscleRegion.TRAPS, chest.yAxis * 0.5f - chest.xAxis, Belly(down, 0.35f), trunk)
        g.muscle(w + chest * Vec3(-9.2f, 16f, 0f), chest, 3f, 8.5f, 9.5f, MuscleRegion.MID_BACK, -chest.xAxis, Belly(down, 0.3f), trunk)
        out += g
        return TorsoParts(g, trunk)
    }

    /**
     * Head: cranium, a face with jaw and chin, a minimal nose, and short hair. The hair is the part of a
     * slightly larger ellipsoid behind a hairline plane (forehead top, behind the ears, nape), drawn
     * exactly: the plane's section projects to an ellipse tangent to the hair's silhouette, so the
     * visible hair is either that ellipse (the back of the head faces us) or the silhouette minus it.
     */
    private fun head(sk: Skeleton, out: MutableList<Group>) {
        val g = Group(outlined = true, body = true)
        val f = sk.headFrame
        val h = sk.head
        // One sweep from the chin to the crown: jaw tapering forward into the chin, cheekbones, the
        // widest cranium above the ears, the crown.
        fun hs(y: Float, rf: Float, rs: Float, cf: Float) = Section.inFrame(h, f, Vec3(0f, y, 0f), rf, rs, cf)
        g.sweep(
            listOf(
                hs(-11f, 2.6f, 2.4f, 4.4f),
                hs(-9f, 5.4f, 4.7f, 3.3f),
                hs(-5.5f, 8.4f, 6.6f, 1.0f),
                hs(-1.5f, 9.6f, 7.5f, 0.2f),
                hs(3f, 9.7f, 7.8f, -0.4f),
                hs(7.5f, 8.2f, 6.6f, -0.8f),
                hs(10.2f, 4.2f, 3.6f, -1.0f),
            ),
            Ink.BODY, roundA = false, roundB = false,
        )
        g.ellipsoid(h + f * Vec3(9.9f, -2.2f, 0f), f * Mat3.rotZ(-22f), 1.2f, 2.0f, 1.0f, Ink.BODY, depthBias = 0.02f)
        hair(g, h + f * HAIR_CENTER, f)
        out += g
    }

    private fun hair(g: Group, c: Vec3, f: Mat3) {
        val rx = HAIR_RX; val ry = HAIR_RY; val rz = HAIR_RZ
        // Work on the unit sphere (local x = S u): the hairline plane's normal m, the rim plane's normal r
        // (surface normals perpendicular to the view), and the line where they meet (the tangent points).
        val n = HAIRLINE_NORMAL
        val m = Vec3(n.x * rx, n.y * ry, n.z * rz).normalized()
        val bl = Vec3(f.xAxis dot proj.back, f.yAxis dot proj.back, f.zAxis dot proj.back)
        val r = Vec3(bl.x / rx, bl.y / ry, bl.z / rz).normalized()
        var t = m cross r
        if (t.length < 1e-4f) t = m cross (if (kotlin.math.abs(m.z) < 0.9f) Vec3.Z else Vec3.X)
        t = t.normalized()
        val e2 = m cross t
        fun screen(u: Vec3): Pair<Float, Float> {
            val w = f * Vec3(u.x * rx, u.y * ry, u.z * rz)
            return Pair(w dot proj.right, w dot proj.up)
        }
        var (ax, ay) = screen(t)
        var (bx, by) = screen(e2)
        // The cap (hair) side on screen: against the projected face normal.
        val fn = f * n
        val dx = -(fn dot proj.right); val dy = -(fn dot proj.up)
        if (bx * dx + by * dy < 0f) { bx = -bx; by = -by }
        // Conjugate of A on the silhouette, towards the cap side.
        val e = Shapes.ellipsoidParams(proj, c, f, rx, ry, rz)
        val sa = e[2]; val sb = e[3]; val ang = e[4]
        val sx = cos(ang); val sy = sin(ang) // short axis
        val lx = -sy; val ly = sx // long axis
        val pa = (ax * sx + ay * sy) / sa
        val pb = (ax * lx + ay * ly) / sb
        var qx = -pb * sa * sx + pa * sb * lx
        var qy = -pb * sa * sy + pa * sb * ly
        if (qx * dx + qy * dy < 0f) { qx = -qx; qy = -qy }
        if (ax * qy - ay * qx < 0f) { ax = -ax; ay = -ay }
        // Face towards us: the hair is the crescent between the silhouette and the hairline; otherwise it is
        // the whole cap-side half plus the bulge of the hairline ellipse towards the face.
        val s = if ((fn dot proj.back) > 0f) 1f else -1f
        val cx = proj.x(c); val cy = proj.y(c)
        fun crescent(path: PathData, grow: Float) {
            val la = sqrt(ax * ax + ay * ay).coerceAtLeast(1e-3f); val lq = sqrt(qx * qx + qy * qy).coerceAtLeast(1e-3f)
            val gax = ax * (1f + grow / la); val gay = ay * (1f + grow / la)
            val gqx = qx * (1f + grow / lq); val gqy = qy * (1f + grow / lq)
            val k = 0.5522848f
            path.moveTo(cx + gax, cy + gay)
            path.cubicTo(cx + gax + k * gqx, cy + gay + k * gqy, cx + gqx + k * gax, cy + gqy + k * gay, cx + gqx, cy + gqy)
            path.cubicTo(cx + gqx - k * gax, cy + gqy - k * gay, cx - gax + k * gqx, cy - gay + k * gqy, cx - gax, cy - gay)
            path.lineTo(cx - ax, cy - ay)
            // Seen edge-on the plane would give a ruler-straight hairline: keep a gentle arc towards the face.
            val dl = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-3f)
            val bulge = HAIRLINE_ARC * sqrt(ax * ax + ay * ay)
            val vx = bx * s - dx / dl * bulge; val vy = by * s - dy / dl * bulge
            path.cubicTo(cx - ax + k * vx, cy - ay + k * vy, cx + vx - k * ax, cy + vy - k * ay, cx + vx, cy + vy)
            path.cubicTo(cx + vx + k * ax, cy + vy + k * ay, cx + ax + k * vx, cy + ay + k * vy, cx + ax, cy + ay)
            path.close()
        }
        val path = PathData().also { crescent(it, 0f) }
        val outline = PathData().also { crescent(it, OUTLINE_GROW) }
        g.extend(e[0], e[1], sb)
        g.prims += Prim(path, proj.depth(c), Ink.HAIR, outline = outline, layer = 1, minX = e[0] - sb, minY = e[1] - sb, maxX = e[0] + sb, maxY = e[1] + sb)
    }

    private fun arm(sk: Skeleton, limb: Limb, torso: TorsoParts, out: MutableList<Group>) {
        val st = sk.limb(limb)
        val ink = inkFor(sk, limb)
        val g = Group(outlined = true, body = true)
        val shoulder = st.root
        val elbow = st.mid
        val wrist = st.wrist
        val upperLen = (elbow - shoulder).length
        val upperAlong = (elbow - shoulder).normalized()
        val upper = Mat3.alongFront(upperAlong, -st.bendDir)
        val front = upper.xAxis
        val outward = upper.zAxis * -limb.side.sign
        fun up(t: Float, rf: Float, rs: Float, cf: Float = 0f, cs: Float = 0f) =
            Section(shoulder + upperAlong * (t * upperLen), upperAlong, front, outward, rf, rs, cf, cs)
        // Deltoid cap rounding over the shoulder, a pinch at its insertion, biceps / triceps belly, elbow.
        // The dome over the shoulder is full with the arm down and shrinks as the arm rises (raised overhead,
        // that end of the arm sits in the armpit, not on top of the shoulder).
        val raise = (upperAlong dot sk.chestFrame.yAxis).coerceIn(-1f, 1f)
        val domeCap = lerp(0.95f, 0.4f, ((raise + 0.6f) / 1.4f).coerceIn(0f, 1f))
        val start = lerp(0.0f, 0.1f, ((raise + 0.2f) / 1.0f).coerceIn(0f, 1f))
        val upperArm = g.sweep(
            listOf(
                up(start, 6.3f, 6.9f, cs = 0.5f),
                up(0.08f, 7.2f, 8.3f, cs = 1.3f),
                up(0.23f, 6.4f, 7.2f, cf = 0.2f, cs = 0.9f),
                up(0.41f, 5.3f, 5.3f, cf = 0.1f),
                up(0.61f, 5.9f, 5.1f, cf = 0.6f),
                up(0.83f, 5.1f, 4.6f, cf = 0.35f),
                up(1f, ELBOW_R, ELBOW_R),
            ),
            ink, roundA = false, flatCapA = domeCap,
        )
        val deltC = shoulder + upperAlong * 3.2f + outward * 1.8f
        g.muscle(deltC + front * 2.7f, upper, 3.9f, 7.4f, 4.8f, MuscleRegion.FRONT_DELTS, front, Belly(upperAlong, 0.6f), upperArm)
        g.muscle(deltC + outward * 3f, upper, 4.6f, 7.6f, 3.9f, MuscleRegion.SIDE_DELTS, outward, Belly(upperAlong, 0.6f), upperArm)
        g.muscle(deltC - front * 2.7f, upper, 3.9f, 7.4f, 4.8f, MuscleRegion.REAR_DELTS, -front, Belly(upperAlong, 0.6f), upperArm)
        g.muscle(shoulder + upperAlong * 16.5f + front * 2.4f, upper, 4.2f, 8.6f, 4.5f, MuscleRegion.BICEPS, front, Belly(null, 0.55f, spindle = true), upperArm)
        g.muscle(shoulder + upperAlong * 13f - front * 2.7f, upper, 4f, 10.5f, 4.7f, MuscleRegion.TRICEPS, -front, Belly(upperAlong, 0.5f), upperArm)

        // Forearm: swelling below the elbow (brachioradialis), slim wrist.
        val hand = st.endFrame
        val foreLen = (wrist - elbow).length
        val foreAlong = (wrist - elbow).normalized()
        val fore = Mat3.alongFront(foreAlong, hand.xAxis)
        fun fo(t: Float, rf: Float, rs: Float, cf: Float = 0f) =
            Section(elbow + foreAlong * (t * foreLen), foreAlong, fore.xAxis, fore.zAxis, rf, rs, cf)
        val forearm = g.sweep(
            listOf(
                fo(0f, ELBOW_R, ELBOW_R),
                fo(0.17f, 5.0f, 4.7f, cf = 0.25f),
                fo(0.42f, 4.2f, 4.0f),
                fo(0.72f, 3.2f, 3.4f),
                fo(1f, WRIST_R, WRIST_R),
            ),
            ink,
        )
        g.muscle(elbow + foreAlong * 7f + fore.xAxis * 0.7f, fore, 4.0f, 8.0f, 4.2f, MuscleRegion.FOREARMS, fore.xAxis, Belly(foreAlong, 0.6f), forearm)
        hand(sk, limb, st, g, ink)
        rootBlend(g, torso, upperArm, shoulder, elbow, SHOULDER_FADE)
        out += g
    }

    /**
     * A limb in front of the trunk grows out of it without a seam: the root part's own contour fades in
     * along the bone from the [root] joint, and the root part joins the trunk's contour pass instead, so
     * the union silhouette keeps its edge where the limb stands out past the trunk.
     */
    private fun rootBlend(g: Group, torso: TorsoParts, part: Prim, root: Vec3, next: Vec3, frac: Float) {
        if (g.depth <= torso.depth) return
        val hx = proj.x(root); val hy = proj.y(root)
        var dx = proj.x(next) - hx; var dy = proj.y(next) - hy
        val len = sqrt(dx * dx + dy * dy)
        if (len > 1e-3f) { dx /= len; dy /= len } else { dx = 0f; dy = -1f }
        val fade = max(6f, len * frac)
        part.outlineFade = Gradient(hx + dx * fade * 0.15f, hy + dy * fade * 0.15f, hx + dx * fade, hy + dy * fade, 0f, 0f, alpha0 = 0f, alpha1 = 1f)
        torso.group.prims += Prim(part.path, 0f, part.ink, outline = part.outline, rim = part.rim, outlineOnly = true)
    }

    /** Closed fist around a grip, a flat hand on the floor, or a relaxed open hand. */
    private fun hand(sk: Skeleton, limb: Limb, st: LimbState, g: Group, ink: Ink) {
        val hand = st.endFrame
        val wrist = st.wrist
        val along = hand.yAxis
        val lateral = sk.pelvisFrame.zAxis * limb.side.sign
        val grip = gripFor(sk, st.end)
        when {
            grip != null -> {
                // Fist: back of the hand from the wrist to the knuckles, fingers rolled round the grip axis,
                // the thumb closing over them from the inside.
                val axis = hand.zAxis
                val thumbSide = if ((axis dot lateral) > 0f) -1f else 1f
                fun hs(y: Float, rf: Float, rs: Float, x: Float = 0f) = Section(wrist + hand * Vec3(x, y, 0f), along, hand.xAxis, axis, rf, rs)
                g.sweep(listOf(hs(0f, WRIST_R, WRIST_R), hs(2.8f, 2.6f, 3.5f), hs(5.6f, 2.7f, 3.9f, x = -0.3f)), ink, roundB = false, depthBias = 0.1f)
                val c = st.end - along * 0.4f
                g.capsule(c - axis * (3.4f * thumbSide), 2.3f, c + axis * (2.6f * thumbSide), 2.45f, ink, depthBias = 0.3f)
                val tb = wrist + along * 2.4f + axis * (2.9f * -thumbSide) + hand.xAxis * 1.0f
                val tt = st.end + axis * (2.4f * -thumbSide) + hand.xAxis * 2.2f
                g.capsule(tb, 1.5f, tt, 1.15f, ink, depthBias = 0.4f)
            }
            st.end.y < FLOOR_HAND_HEIGHT -> {
                // Flat on the floor: heel of the palm under the wrist, fingers forward along the floor.
                var dir = Vec3(along.x, 0f, along.z)
                if (abs(along.y) > 0.6f || dir.length < 0.3f) {
                    val head = sk.chestFrame.yAxis
                    dir = Vec3(head.x, 0f, head.z)
                    if (dir.length < 0.4f) dir = Vec3(sk.pelvisFrame.xAxis.x, 0f, sk.pelvisFrame.xAxis.z)
                }
                dir = dir.normalized()
                val side = (dir cross Vec3.Y).normalized()
                val heel = if (wrist.y > PALM_Y + 2.5f) Vec3(wrist.x + dir.x * 1.2f, PALM_Y, wrist.z + dir.z * 1.2f) else wrist + dir * 1.5f
                val wristToHeel = (heel - wrist)
                val wa = wristToHeel.normalized()
                val wf = Mat3.alongFront(wa, dir)
                g.sweep(
                    listOf(
                        Section(wrist, wa, wf.xAxis, wf.zAxis, WRIST_R, WRIST_R),
                        Section(heel, wa, wf.xAxis, wf.zAxis, 2.2f, 2.2f),
                    ),
                    ink,
                )
                fun fs(d: Float, rf: Float, rs: Float) = Section(heel + dir * d, dir, Vec3.Y, side, rf, rs)
                g.sweep(listOf(fs(0f, 2.2f, 2.2f), fs(3.5f, 1.5f, 3.9f), fs(7.5f, 1.25f, 4.0f), fs(11.5f, 1.0f, 3.5f), fs(14.5f, 0.85f, 2.6f)), ink, roundB = false, depthBias = 0.2f)
                val thumbSide = if ((side dot lateral) > 0f) -1f else 1f
                g.capsule(heel + dir * 2.5f + side * (3.2f * thumbSide), 1.3f, heel + dir * 7f + side * (5.6f * thumbSide), 1.0f, ink, depthBias = 0.25f)
            }
            else -> {
                // Relaxed open hand continuing the forearm, fingers gently curled forward.
                val axis = hand.zAxis
                val thumbSide = if ((axis dot lateral) > 0f) -1f else 1f
                fun hs(y: Float, x: Float, rf: Float, rs: Float) = Section(wrist + hand * Vec3(x, y, 0f), along, hand.xAxis, axis, rf, rs)
                g.sweep(listOf(hs(0f, 0f, WRIST_R, WRIST_R), hs(3f, 0.1f, 1.9f, 3.5f), hs(6.5f, 0.4f, 1.7f, 3.7f), hs(10f, 1.0f, 1.25f, 3.1f), hs(12.8f, 1.7f, 0.95f, 2.3f)), ink, roundB = false, depthBias = 0.1f)
                g.capsule(wrist + along * 2.4f + axis * (2.8f * -thumbSide) + hand.xAxis * 0.8f, 1.4f, wrist + along * 6.6f + axis * (3.6f * -thumbSide) + hand.xAxis * 2.0f, 1.0f, ink, depthBias = 0.2f)
            }
        }
    }

    /** The grip axis point near [hand] if the hand holds equipment there (bar, dumbbell, handle). */
    private fun gripFor(sk: Skeleton, hand: Vec3): Vec3? {
        for (eq in sk.equipment) {
            val p = eq.position
            val d = when (eq.item.kind) {
                EquipmentKind.BARBELL -> distanceToLine(hand, p, eq.frame.zAxis)
                EquipmentKind.DUMBBELL, EquipmentKind.CABLE_HANDLE -> hand.distanceTo(p)
                EquipmentKind.PULLUP_BAR -> {
                    val h = if (eq.item.size > 0f) eq.item.size else 228f
                    distanceToLine(hand, p + Vec3(0f, h, 0f), Vec3.Z)
                }
                else -> Float.MAX_VALUE
            }
            if (d < GRIP_DISTANCE) return p
        }
        return null
    }

    private fun distanceToLine(q: Vec3, origin: Vec3, dir: Vec3): Float {
        val v = q - origin
        val u = dir.normalized()
        return (v - u * (v dot u)).length
    }

    private fun leg(sk: Skeleton, limb: Limb, torso: TorsoParts, out: MutableList<Group>) {
        val st = sk.limb(limb)
        val ink = inkFor(sk, limb)
        val g = Group(outlined = true, body = true, depthOverride = proj.depth(st.root) + LEG_DEPTH_BIAS)
        val hip = st.root
        val knee = st.mid
        val ankle = st.end
        val thighLen = (knee - hip).length
        val thighAlong = (knee - hip).normalized()
        val thigh = Mat3.alongFront(thighAlong, st.bendDir)
        val front = thigh.xAxis
        val outward = thigh.zAxis * -limb.side.sign
        fun th(t: Float, rf: Float, rs: Float, cf: Float = 0f, cs: Float = 0f) =
            Section(hip + thighAlong * (t * thighLen), thighAlong, front, outward, rf, rs, cf, cs)
        // Thigh: full at the hip, quads sweeping to a teardrop above the knee.
        val thighPart = g.sweep(
            listOf(
                th(-0.06f, 9.3f, 9.3f),
                th(0.08f, 9.6f, 9.4f, cs = 0.3f),
                th(0.3f, 9.0f, 8.8f, cf = 0.8f, cs = 0.3f),
                th(0.55f, 8.0f, 7.6f, cf = 1.0f),
                th(0.8f, 6.6f, 6.3f, cf = 0.7f, cs = -0.4f),
                th(1f, KNEE_R, KNEE_R),
            ),
            ink, roundA = false,
        )
        g.muscle(hip + thighAlong * 20f + front * 4.3f, thigh * Mat3.rotZ(-4f), 5f, 16f, 6.6f, MuscleRegion.QUADS, front, Belly(thighAlong, 0.5f), thighPart)
        g.muscle(hip + thighAlong * 19f - front * 4f, thigh * Mat3.rotZ(3f), 4.8f, 15f, 6.2f, MuscleRegion.HAMSTRINGS, -front, Belly(thighAlong, 0.5f), thighPart)
        g.muscle(hip + thighAlong * 12f - outward * 3.8f, thigh, 4.6f, 11f, 3.8f, MuscleRegion.ADDUCTORS, -outward, Belly(thighAlong, 0.55f), thighPart)
        // Shin: straight front, calf swelling at the back, slim Achilles into the ankle.
        val shankLen = (ankle - knee).length
        val shankAlong = (ankle - knee).normalized()
        val shank = Mat3.alongFront(shankAlong, st.bendDir)
        fun sh(t: Float, rf: Float, rs: Float, cf: Float = 0f) =
            Section(knee + shankAlong * (t * shankLen), shankAlong, shank.xAxis, shank.zAxis, rf, rs, cf)
        val shin = g.sweep(
            listOf(
                sh(0f, KNEE_R, KNEE_R),
                sh(0.12f, 5.8f, 5.4f, cf = -0.4f),
                sh(0.3f, 6.6f, 5.8f, cf = -1.5f),
                sh(0.55f, 5.1f, 4.6f, cf = -0.8f),
                sh(0.8f, 3.8f, 3.6f, cf = -0.3f),
                sh(1f, ANKLE_R, ANKLE_R),
            ),
            ink,
        )
        g.muscle(knee + shankAlong * 11f - shank.xAxis * 3.4f, shank * Mat3.rotZ(-5f), 4.6f, 10.5f, 5.3f, MuscleRegion.CALVES, -shank.xAxis, Belly(shankAlong, 0.6f), shin)
        // Trainer: heel counter, collar, instep and a toe with a little spring; a darker sole.
        val foot = st.endFrame
        val shoeShade = if (ink == Ink.BODY_FAR) -0.14f else 0f
        fun fs(x: Float, y: Float, rh: Float, rw: Float) = Section(ankle + foot * Vec3(x, y, 0f), foot.xAxis, foot.yAxis, foot.zAxis, rh, rw)
        g.sweep(
            listOf(fs(-5.2f, -4.3f, 3.3f, 3.3f), fs(-1.5f, -3.1f, 4.3f, 3.8f), fs(4.5f, -4.2f, 3.3f, 4.2f), fs(10.5f, -5.4f, 2.1f, 4.5f), fs(15.5f, -5.8f, 1.6f, 4.0f), fs(19f, -5.9f, 1.2f, 2.8f)),
            Ink.SHOE, shade = shoeShade, roundA = false, roundB = false, depthBias = 0.5f, layer = 1,
        )
        g.sweep(
            listOf(fs(-5.5f, -7.0f, 0.75f, 3.4f), fs(3f, -7.25f, 0.7f, 4.0f), fs(11f, -7.3f, 0.7f, 4.6f), fs(19.3f, -6.75f, 0.6f, 3.0f)),
            Ink.SHOE, shade = shoeShade - 0.32f, roundA = false, roundB = false, depthBias = 0.6f, layer = 2,
        )
        rootBlend(g, torso, thighPart, hip, knee, HIP_FADE)
        out += g
    }

    /** Limbs on the side away from the camera are drawn a tone darker for depth. */
    private fun inkFor(sk: Skeleton, limb: Limb): Ink {
        val root = sk.limb(limb).root
        val other = sk.limb(Limb.entries.first { it.isArm == limb.isArm && it.side != limb.side }).root
        return if (proj.depth(root) < proj.depth(other) - 1f) Ink.BODY_FAR else Ink.BODY
    }

    // ---------------------------------------------------------------- equipment

    private fun equipment(eq: EquipmentState, sk: Skeleton, out: MutableList<Group>) {
        val item = eq.item
        val p = eq.position
        val f = eq.frame
        when (item.kind) {
            EquipmentKind.BARBELL -> {
                val axis = f.zAxis
                val plateR = if (item.size > 0f) item.size else 22.5f
                for (s in floatArrayOf(1f, -1f)) {
                    val shaft = Group(outlined = false)
                    shaft.cylinder(p, p + axis * (64f * s), 1.4f, Ink.METAL, capShade = 0f)
                    out += shaft
                    val plates = Group(outlined = true, ghostInFront = true)
                    plates.cylinder(p + axis * (64f * s), p + axis * (108f * s), 2.5f, Ink.METAL)
                    plates.cylinder(p + axis * (64f * s), p + axis * (66f * s), 4.2f, Ink.METAL, shade = -0.05f)
                    plates.cylinder(p + axis * (67f * s), p + axis * (75f * s), plateR, Ink.PLATE, hub = 4.5f)
                    plates.cylinder(p + axis * (75.5f * s), p + axis * (78.5f * s), plateR * 0.72f, Ink.PLATE, shade = 0.06f, hub = 4.2f)
                    out += plates
                }
            }
            EquipmentKind.DUMBBELL -> {
                val axis = f.zAxis
                val r = if (item.size > 0f) item.size else 6.5f
                val g = Group(outlined = true)
                g.cylinder(p - axis * 6f, p + axis * 6f, 1.7f, Ink.METAL)
                g.cylinder(p + axis * 6f, p + axis * 12.5f, r, Ink.PLATE, hub = 1.8f)
                g.cylinder(p - axis * 6f, p - axis * 12.5f, r, Ink.PLATE, hub = 1.8f)
                out += g
            }
            EquipmentKind.BENCH -> if (item.angle != 0f) EquipmentGeometry.draw(eq, sk, EquipmentCanvas(out)) else {
                val h = if (item.size > 0f) item.size else 44f
                val len = if (item.length > 0f) item.length else 120f
                val pad = Group(outlined = true)
                pad.box(p + f * Vec3(0f, h - 4.5f, 0f), f, len / 2f, 4.5f, 14f, Ink.PAD)
                out += pad
                for (sx in floatArrayOf(-1f, 1f)) {
                    val leg = Group(outlined = false)
                    leg.box(p + f * Vec3(sx * (len / 2f - 14f), (h - 9f) / 2f, 0f), f, 2.5f, (h - 9f) / 2f, 3f, Ink.FRAME)
                    leg.box(p + f * Vec3(sx * (len / 2f - 14f), 1.5f, 0f), f, 4f, 1.5f, 20f, Ink.FRAME)
                    out += leg
                }
            }
            EquipmentKind.PULLUP_BAR -> {
                val h = if (item.size > 0f) item.size else 228f
                val half = if (item.length > 0f) item.length / 2f else 62f
                val bar = Group(outlined = true)
                bar.cylinder(p + Vec3(0f, h, -half), p + Vec3(0f, h, half), 1.8f, Ink.METAL)
                out += bar
                for (s in floatArrayOf(-1f, 1f)) {
                    val post = Group(outlined = true, framed = false)
                    post.box(p + Vec3(-4f, (h + 6f) / 2f, s * (half + 3f)), Mat3.IDENTITY, 2.2f, (h + 6f) / 2f, 2.2f, Ink.FRAME)
                    post.box(p + Vec3(-4f, 1.5f, s * (half + 3f)), Mat3.IDENTITY, 30f, 1.5f, 4f, Ink.FRAME)
                    out += post
                }
            }
            EquipmentKind.CABLE_STACK -> {
                val tower = Group(outlined = true, framed = false)
                tower.box(p + f * Vec3(0f, 105f, 0f), f, 7f, 105f, 9f, Ink.FRAME)
                tower.box(p + f * Vec3(2f, 40f, 0f), f, 5.5f, 24f, 6.5f, Ink.PLATE, shade = 0.05f)
                out += tower
                val g = Group(outlined = true, depthOverride = tower.depth + 0.01f, framed = false)
                val pulley = pulleyPoint(eq)
                g.cylinder(pulley - f.zAxis * 1.5f, pulley + f.zAxis * 1.5f, 4.5f, Ink.METAL, hub = 1.5f)
                out += g
            }
            EquipmentKind.CABLE_HANDLE -> {
                val g = Group(outlined = false)
                val axis = f.zAxis
                g.cylinder(p - axis * 5.5f, p + axis * 5.5f, 1.4f, Ink.METAL)
                val stack = item.link?.let { sk.equipment(it) }
                if (stack != null) {
                    val pulley = pulleyPoint(stack)
                    val toPulley = (pulley - p).normalized()
                    val ring = p + toPulley * 7f
                    g.line(p - axis * 5f, ring, 0.7f, Ink.METAL)
                    g.line(p + axis * 5f, ring, 0.7f, Ink.METAL)
                    val cable = Group(outlined = false, framed = false)
                    cable.line(ring, pulley, 0.55f, Ink.CABLE)
                    out += cable
                }
                out += g
            }
            EquipmentKind.MAT -> {
                val g = Group(outlined = false, depthOverride = -9_000f, framed = false)
                val len = if (item.length > 0f) item.length else 180f
                g.box(p + f * Vec3(0f, 0.6f, 0f), f, len / 2f, 0.6f, 30f, Ink.PAD, shade = 0.08f)
                out += g
            }
            // Phase-2 equipment: geometry lives in EquipmentGeometry, drawn with these primitives.
            else -> EquipmentGeometry.draw(eq, sk, EquipmentCanvas(out))
        }
    }

    /** [EquipmentPainter] over this builder's groups and primitives (same style as the built-in equipment). */
    private inner class EquipmentCanvas(private val out: MutableList<Group>) : EquipmentPainter {
        override fun part(outlined: Boolean, framed: Boolean, ghostInFront: Boolean, depth: Float?, build: EquipmentPart.() -> Unit) {
            val g = Group(outlined = outlined, depthOverride = depth, framed = framed, ghostInFront = ghostInFront)
            val part = object : EquipmentPart {
                override fun cylinder(a: Vec3, b: Vec3, r: Float, ink: Ink, shade: Float, capShade: Float, hub: Float) = g.cylinder(a, b, r, ink, shade, capShade, hub)
                override fun box(c: Vec3, frame: Mat3, hx: Float, hy: Float, hz: Float, ink: Ink, shade: Float) = g.box(c, frame, hx, hy, hz, ink, shade)
                override fun sphere(c: Vec3, r: Float, ink: Ink, shade: Float) {
                    g.ellipsoid(c, Mat3.IDENTITY, r, r, r, ink, shade = shade)
                }
                override fun capsule(a: Vec3, ra: Float, b: Vec3, rb: Float, ink: Ink, shade: Float) {
                    g.capsule(a, ra, b, rb, ink, shade)
                }
                override fun line(a: Vec3, b: Vec3, width: Float, ink: Ink, alpha: Float) = g.line(a, b, width, ink, alpha)
                override val projector: Projector get() = proj
            }
            part.build()
            if (g.prims.isNotEmpty()) out += g
        }
    }

    /** The pulley of a cable stack: on the stack's face towards the body (its local -x), at pulley height. */
    private fun pulleyPoint(stack: EquipmentState): Vec3 {
        val h = if (stack.item.size > 0f) stack.item.size else 190f
        return stack.position + stack.frame * Vec3(-8f, h, 0f)
    }

    companion object {
        const val OUTLINE_WIDTH = 0.9f
        const val OUTLINE_GROW = OUTLINE_WIDTH / 2f
        const val SHADE_LIT = 0.06f
        const val SHADE_DARK = -0.08f
        const val SHADE_SHADOW = -0.2f
        const val SHADE_LIT_TONE = 0.04f
        const val LIT_SCALE = 0.8f
        const val RIM_WIDTH = 0.55f

        /** Joint radii shared by the parts meeting there, so their outlines union without a step. */
        const val ELBOW_R = 4.5f
        const val WRIST_R = 2.9f
        const val KNEE_R = 5.8f
        const val ANKLE_R = 3.4f

        /** A free hand lower than this rests flat on the floor (push-up, plank, burpee). */
        const val FLOOR_HAND_HEIGHT = 9f
        const val PALM_Y = 1.9f

        /** A hand this close to a bar / handle closes into a fist around it. */
        const val GRIP_DISTANCE = 4.5f

        /** Hair ellipsoid in the head frame (a little larger than the cranium) and its hairline plane's normal. */
        val HAIR_CENTER = Vec3(-0.4f, 1.6f, 0f)
        const val HAIR_RX = 10.1f
        const val HAIR_RY = 11.2f
        const val HAIR_RZ = 8.2f
        val HAIRLINE_NORMAL = Vec3(0.69f, -0.72f, 0f)
        const val HAIRLINE_ARC = 0.2f

        /** A part this much nearer than a lit muscle of its own chain is redrawn over it. */
        const val REDRAW_DEPTH = 3f

        /** How far down the thigh (fraction of its screen length) a near leg's contour fades in. */
        const val HIP_FADE = 0.5f

        /** The same for an arm in front of the trunk, from the shoulder down the upper arm. */
        const val SHOULDER_FADE = 0.4f

        /** Legs sort by their hip joint plus this, against the trunk's pelvis: in front unless clearly behind it. */
        const val LEG_DEPTH_BIAS = 4.5f
    }
}
