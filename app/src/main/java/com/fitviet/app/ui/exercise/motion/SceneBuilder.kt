package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.domain.MuscleRegion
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
 * Draws a [Skeleton] as a stylised anatomical mannequin plus its equipment, depth-sorted for the
 * camera. The body is built from projected ellipsoids and tapered capsules grouped per body part;
 * each group is drawn as one union (rim and contour passes under the fills), so a limb reads as one
 * smooth shape with one clean contour. In [MotionStyle.SOLID] every shape also gets a smaller "lit"
 * copy shifted towards the light, which gives two-tone cel shading with no clipping. Target muscles
 * are drawn as tapered belly shapes (teardrop / spindle) inside their ellipsoid, with a soft glow.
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
            if (limb.isArm) arm(sk, limb, groups) else leg(sk, limb, torso, groups)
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
            // A near leg drawn over the pelvis: cover its hip seam so the leg grows out of the body.
            val patch = g.patch
            if (patch != null && g.depth > torsoDepth) {
                val ink = g.prims.first().ink
                ops += Op(patch.path, ink, shade = baseShade, gradient = bodyGradient, clip = patch.clip)
                patch.lit?.let { ops += Op(it, ink, shade = litShade, gradient = bodyGradient, clip = patch.path) }
            }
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
        /** How much the muscle's outer surface faces the camera (0..1). */
        val facing: Float = 0f,
        val alpha: Float = 1f,
        val strokeOnly: Float = 0f,
        /** Grown by half the contour width: filled in the contour pass (fills are far cheaper than strokes). */
        val outline: PathData? = null,
        /** Grown further: the rim-light pass. */
        val rim: PathData? = null,
        /** Smaller copy shifted towards the light: the lit tone of the two-tone shading. */
        val lit: PathData? = null,
        /** Tapered belly outline used for the highlight (inside [path]). */
        val belly: PathData? = null,
        val bellyGlow: PathData? = null,
        /** Joint filler (knee, ankle): never redrawn as an occluder. */
        val joint: Boolean = false,
        val minX: Float = 0f, val minY: Float = 0f, val maxX: Float = 0f, val maxY: Float = 0f,
    )

    private class Patch(val path: PathData, val clip: PathData, val lit: PathData?)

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
        var patch: Patch? = null
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        val depth: Float by lazy { depthOverride ?: if (prims.isEmpty()) 0f else prims.sumOf { it.depth.toDouble() }.toFloat() / prims.size }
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
                for (p in sorted) p.rim?.let { rim.append(it) }
                if (!rim.isEmpty) ops += Op(rim, Ink.RIM)
            }
            // One merged path for the whole group's grown shapes: a single fill draws the contour.
            val merged = PathData()
            for (p in sorted) {
                if (p.strokeOnly != 0f) continue
                if (p.outline != null) merged.append(p.outline) else ops += Op(p.path, Ink.OUTLINE, stroke = OUTLINE_WIDTH)
            }
            if (!merged.isEmpty) ops += Op(merged, Ink.OUTLINE)
        }
        // Base tone (the shadow side in SOLID), then the lit tone: each one merged draw per group.
        for (p in sorted) {
            if (p.strokeOnly > 0f) {
                ops += Op(p.path, p.ink, shade = p.shade, alpha = p.alpha, stroke = p.strokeOnly)
                continue
            }
            val shade = if (p.ink.isBodyTone()) p.shade + baseShade else p.shade
            ops += Op(p.path, p.ink, shade = shade, alpha = p.alpha, gradient = if (p.ink.isBodyTone() || g.gradient) gradient else null)
        }
        if (solid && g.body) for (p in sorted) p.lit?.let { ops += Op(it, p.ink, shade = p.shade + litShade, gradient = gradient) }

        // Muscles: highlights in depth order; parts of the same group in front of a highlighted belly are
        // drawn again on top of it (e.g. the forearm in front of the biceps at the top of a curl).
        for ((index, p) in sorted.withIndex()) {
            val region = p.region ?: continue
            val belly = p.belly ?: continue
            val highlight = when (region) {
                in primary -> Ink.MUSCLE_PRIMARY to primaryAlpha
                in secondary -> Ink.MUSCLE_SECONDARY to secondaryAlpha
                else -> null
            }
            if (highlight == null) {
                if (!solid && p.facing > 0.35f) {
                    // Line style: faint anatomical contour lines on muscles that face us.
                    ops += Op(belly, Ink.OUTLINE, alpha = 0.32f * p.facing, stroke = 0.28f)
                }
                continue
            }
            val (ink, alpha) = highlight
            val hg = if (p.maxX > p.minX) gradientFor(p.minX, p.minY, p.maxX, p.maxY, 0.16f, -0.16f) else null
            if (solid) p.bellyGlow?.let { ops += Op(it, ink, alpha = 0.22f * alpha) }
            ops += Op(belly, ink, alpha = alpha, gradient = hg)
            if (!solid) ops += Op(belly, Ink.OUTLINE, alpha = 0.55f, stroke = 0.3f)
            for (k in index + 1 until sorted.size) {
                val q = sorted[k]
                if (q.region != null || q.strokeOnly > 0f || q.joint || q.depth < p.depth + 0.5f) continue
                if (q.maxX < p.minX || q.minX > p.maxX || q.maxY < p.minY || q.minY > p.maxY) continue
                q.outline?.let { ops += Op(it, Ink.OUTLINE) }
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

    private fun Group.ellipsoid(
        c: Vec3, frame: Mat3, rx: Float, ry: Float, rz: Float, ink: Ink,
        region: MuscleRegion? = null, outward: Vec3? = null, shade: Float = 0f, depthBias: Float = 0f,
        belly: Belly? = null,
    ): Prim {
        val e = Shapes.ellipsoidParams(proj, c, frame, rx, ry, rz)
        val cx = e[0]; val cy = e[1]; val a = e[2]; val b = e[3]; val ang = e[4]
        val path = PathData().also { Shapes.ellipse(it, cx, cy, a, b, ang) }
        val grown = if (outlined) PathData().also { Shapes.ellipse(it, cx, cy, a + OUTLINE_GROW, b + OUTLINE_GROW, ang) } else null
        val rim = if (outlined && body) PathData().also { Shapes.ellipse(it, cx, cy, a + OUTLINE_GROW + RIM_WIDTH, b + OUTLINE_GROW + RIM_WIDTH, ang) } else null
        // Muscle bellies take the lit tone of the part under them, so the torso doesn't read as a patchwork.
        val lit = if (body && solid && region == null) litEllipse(cx, cy, a, b, ang) else null
        extend(cx, cy, b)
        val facing = if (outward != null) ((outward.normalized() dot proj.back) * 1.3f).coerceIn(0f, 1f) else 0f
        // Muscles sit on the surface: nudge them in front of the segment they belong to when facing us.
        val bias = depthBias + if (region != null) facing * 2f else 0f
        var bellyPath: PathData? = null
        var glow: PathData? = null
        if (region != null) {
            val bs = belly ?: Belly(null, 0f)
            val longX = -sin(ang); val longY = cos(ang)
            var sign = 0f
            if (!bs.spindle && bs.distal != null) {
                val dx = bs.distal dot proj.right; val dy = bs.distal dot proj.up
                val d = dx * longX + dy * longY
                sign = if (d >= 0f) 1f else -1f
                // Foreshortened along the view: no visible taper direction.
                if (kotlin.math.abs(d) < 0.25f) sign = 0f
            }
            val taper = if (bs.spindle || sign != 0f) bs.taper else bs.taper * 0.5f
            bellyPath = PathData().also { Shapes.taperedEllipse(it, cx, cy, a * 0.94f, b * 0.94f, ang, sign, taper) }
            glow = PathData().also { Shapes.taperedEllipse(it, cx, cy, a * 1.0f + 0.6f, b * 1.0f + 0.6f, ang, sign, taper * 0.8f) }
        }
        val prim = Prim(
            path, proj.depth(c) + bias, ink, shade, region, facing, outline = grown, rim = rim, lit = lit,
            belly = bellyPath, bellyGlow = glow, minX = cx - b, minY = cy - b, maxX = cx + b, maxY = cy + b,
        )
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

    private fun Group.capsule(a: Vec3, ra: Float, b: Vec3, rb: Float, ink: Ink, shade: Float = 0f, depthBias: Float = 0f): Prim {
        val path = PathData()
        val ax = proj.x(a); val ay = proj.y(a); val bx = proj.x(b); val by = proj.y(b)
        Shapes.capsule(path, ax, ay, ra, bx, by, rb)
        val grown = if (outlined) PathData().also { Shapes.capsule(it, ax, ay, ra + OUTLINE_GROW, bx, by, rb + OUTLINE_GROW) } else null
        val rim = if (outlined && body) PathData().also { Shapes.capsule(it, ax, ay, ra + OUTLINE_GROW + RIM_WIDTH, bx, by, rb + OUTLINE_GROW + RIM_WIDTH) } else null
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
            path, proj.depth(lerp(a, b, 0.5f)) + depthBias, ink, shade, outline = grown, rim = rim, lit = lit,
            minX = min(ax - ra, bx - rb), minY = min(ay - ra, by - rb), maxX = max(ax + ra, bx + rb), maxY = max(ay + ra, by + rb),
        )
        prims += prim
        return prim
    }

    private fun Group.sphere(c: Vec3, r: Float, ink: Ink, shade: Float = 0f, depthBias: Float = 0f) {
        val p = capsule(c, r, c, r, ink, shade, depthBias)
        prims[prims.size - 1] = Prim(p.path, p.depth, p.ink, p.shade, outline = p.outline, rim = p.rim, lit = p.lit, joint = true,
            minX = p.minX, minY = p.minY, maxX = p.maxX, maxY = p.maxY)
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

    private class TorsoParts(val group: Group, val pelvis: Prim) {
        val depth: Float get() = group.depth
    }

    private fun torso(sk: Skeleton, out: MutableList<Group>): TorsoParts {
        val g = Group(outlined = true, body = true)
        val base = sk.pelvisFrame
        val lum = sk.lumbarFrame
        val chest = sk.chestFrame
        val p = sk.pelvis
        val w = sk.waist
        val ink = Ink.BODY
        val backP = -base.xAxis
        val down = -chest.yAxis
        // Pelvis and glutes.
        val pelvis = g.ellipsoid(p + base * Vec3(-1f, 2f, 0f), base, 10.8f, 10.5f, 13.6f, ink)
        for (s in floatArrayOf(1f, -1f)) {
            g.ellipsoid(p + base * Vec3(-7f, -2.8f, 6.6f * s), base, 7.4f, 9.2f, 7.2f, ink, MuscleRegion.GLUTES, backP + base.zAxis * (0.3f * s), belly = Belly(-base.yAxis, 0.25f))
        }
        // Abdomen (tapered waist), abs, obliques, lower back.
        g.ellipsoid(p + lum * Vec3(0.5f, 12f, 0f), lum, 10f, 13f, 12.2f, ink)
        g.ellipsoid(p + lum * Vec3(8f, 11f, 0f), lum, 3.4f, 12.5f, 6.4f, ink, MuscleRegion.ABS, lum.xAxis, belly = Belly(-lum.yAxis, 0.3f))
        for (s in floatArrayOf(1f, -1f)) {
            g.ellipsoid(p + lum * Vec3(2f, 11.5f, 9.6f * s), lum, 7f, 10.5f, 3.4f, ink, MuscleRegion.OBLIQUES, lum.zAxis * s, belly = Belly(-lum.yAxis, 0.45f))
        }
        g.ellipsoid(p + lum * Vec3(-7.2f, 13f, 0f), lum, 3.4f, 12f, 6.8f, ink, MuscleRegion.LOWER_BACK, -lum.xAxis, belly = Belly(-lum.yAxis, 0.3f))
        // Ribcage (broad), pecs, lats (V taper), traps, mid back.
        g.ellipsoid(w + chest * Vec3(0.5f, 13f, 0f), chest, 12.2f, 16.8f, 17.8f, ink)
        for (s in floatArrayOf(1f, -1f)) {
            val pecFrame = chest * Mat3.rotX(-16f * s)
            g.ellipsoid(w + chest * Vec3(9.6f, 18f, 7.8f * s), pecFrame, 3.8f, 6.6f, 9.2f, ink, MuscleRegion.CHEST, chest.xAxis + chest.zAxis * (0.25f * s), belly = Belly(down, 0.25f))
            val latFrame = chest * Mat3.rotX(12f * s)
            g.ellipsoid(w + chest * Vec3(-4f, 12.5f, 12.8f * s), latFrame, 6.8f, 14f, 5f, ink, MuscleRegion.LATS, chest.zAxis * s - chest.xAxis * 0.6f, belly = Belly(down, 0.6f))
        }
        g.ellipsoid(w + chest * Vec3(-4.2f, 24.5f, 0f), chest, 5.6f, 7f, 12.8f, ink, MuscleRegion.TRAPS, chest.yAxis * 0.5f - chest.xAxis, belly = Belly(down, 0.35f))
        g.ellipsoid(w + chest * Vec3(-9.2f, 16f, 0f), chest, 3f, 8.5f, 9.5f, ink, MuscleRegion.MID_BACK, -chest.xAxis, belly = Belly(down, 0.3f))
        // Neck.
        val neckTop = sk.neckBase + sk.headFrame * Vec3(1.8f, 9.5f, 0f)
        g.capsule(sk.neckBase, 7f, neckTop, 5.8f, ink)
        out += g
        return TorsoParts(g, pelvis)
    }

    private fun head(sk: Skeleton, out: MutableList<Group>) {
        val g = Group(outlined = true, body = true)
        val f = sk.headFrame
        val h = sk.head
        g.ellipsoid(h, f * Mat3.rotZ(-8f), 9.8f, 11.2f, 8.3f, Ink.BODY)
        g.ellipsoid(h + f * Vec3(4.2f, -5.6f, 0f), f * Mat3.rotZ(20f), 6.4f, 6.4f, 6.2f, Ink.BODY, depthBias = 0.01f)
        // Nose and ears: small cues that tell which way the head faces.
        g.ellipsoid(h + f * Vec3(9.6f, -1.8f, 0f), f * Mat3.rotZ(-20f), 1.8f, 2.6f, 1.5f, Ink.BODY, depthBias = 0.02f)
        for (s in floatArrayOf(1f, -1f)) {
            g.ellipsoid(h + f * Vec3(-0.8f, -1.2f, 8.1f * s), f, 2.2f, 3.2f, 1.1f, Ink.BODY, shade = -0.06f, depthBias = 0.03f)
        }
        out += g
    }

    private fun arm(sk: Skeleton, limb: Limb, out: MutableList<Group>) {
        val st = sk.limb(limb)
        val ink = inkFor(sk, limb)
        val g = Group(outlined = true, body = true)
        val shoulder = st.root
        val elbow = st.mid
        val wrist = st.wrist
        val upperAlong = (elbow - shoulder).normalized()
        val upper = Mat3.alongFront(upperAlong, -st.bendDir)
        val front = upper.xAxis
        val outward = upper.zAxis * -limb.side.sign
        // Deltoid cap: front / side / rear heads, each tapering to the insertion.
        val deltC = shoulder + upperAlong * 3.2f + outward * 1.8f
        g.ellipsoid(deltC, upper, 7.2f, 8.8f, 7.6f, ink)
        g.ellipsoid(deltC + front * 2.7f, upper, 3.9f, 7.4f, 4.8f, ink, MuscleRegion.FRONT_DELTS, front, belly = Belly(upperAlong, 0.6f))
        g.ellipsoid(deltC + outward * 3f, upper, 4.6f, 7.6f, 3.9f, ink, MuscleRegion.SIDE_DELTS, outward, belly = Belly(upperAlong, 0.6f))
        g.ellipsoid(deltC - front * 2.7f, upper, 3.9f, 7.4f, 4.8f, ink, MuscleRegion.REAR_DELTS, -front, belly = Belly(upperAlong, 0.6f))
        // Upper arm, biceps, triceps.
        g.capsule(shoulder + upperAlong * 4f, 6.2f, elbow, 4.5f, ink)
        g.ellipsoid(shoulder + upperAlong * 15.5f + front * 2.6f, upper, 4.3f, 9f, 4.6f, ink, MuscleRegion.BICEPS, front, belly = Belly(null, 0.55f, spindle = true))
        g.ellipsoid(shoulder + upperAlong * 13f - front * 2.7f, upper, 4f, 10.5f, 4.7f, ink, MuscleRegion.TRICEPS, -front, belly = Belly(upperAlong, 0.5f))
        // Forearm: bulky near the elbow, slim wrist.
        val foreAlong = (wrist - elbow).normalized()
        val fore = Mat3.alongFront(foreAlong, st.endFrame.xAxis)
        g.capsule(elbow, 4.6f, wrist, 2.8f, ink)
        g.ellipsoid(elbow + foreAlong * 7f + fore.xAxis * 0.7f, fore, 4.2f, 8.4f, 4.4f, ink, MuscleRegion.FOREARMS, fore.xAxis, belly = Belly(foreAlong, 0.6f))
        // Closed hand: palm from the wrist, knuckles wrapped across the grip axis.
        val hand = st.endFrame
        val grip = hand.zAxis
        val knuckles = wrist + foreAlong * 5.6f
        g.ellipsoid(wrist + foreAlong * 2.6f, hand, 2.5f, 3.4f, 3.6f, ink)
        g.capsule(knuckles - grip * 2.8f, 2.5f, knuckles + grip * 2.8f, 2.5f, ink, depthBias = 0.3f)
        out += g
    }

    private fun leg(sk: Skeleton, limb: Limb, torso: TorsoParts, out: MutableList<Group>) {
        val st = sk.limb(limb)
        val ink = inkFor(sk, limb)
        val g = Group(outlined = true, body = true)
        val hip = st.root
        val knee = st.mid
        val ankle = st.end
        val thighAlong = (knee - hip).normalized()
        val thigh = Mat3.alongFront(thighAlong, st.bendDir)
        val front = thigh.xAxis
        val outward = thigh.zAxis * -limb.side.sign
        g.capsule(hip, 9.6f, knee, 5.5f, ink)
        g.ellipsoid(hip + thighAlong * 20f + front * 4.3f, thigh * Mat3.rotZ(-4f), 5f, 16f, 6.6f, ink, MuscleRegion.QUADS, front, belly = Belly(thighAlong, 0.5f))
        g.ellipsoid(hip + thighAlong * 19f - front * 4f, thigh * Mat3.rotZ(3f), 4.8f, 15f, 6.2f, ink, MuscleRegion.HAMSTRINGS, -front, belly = Belly(thighAlong, 0.5f))
        g.ellipsoid(hip + thighAlong * 12f - outward * 3.8f, thigh, 4.6f, 11f, 3.8f, ink, MuscleRegion.ADDUCTORS, -outward, belly = Belly(thighAlong, 0.55f))
        g.sphere(knee, 5.3f, ink)
        val shankAlong = (ankle - knee).normalized()
        val shank = Mat3.alongFront(shankAlong, st.bendDir)
        g.capsule(knee, 5.2f, ankle, 3f, ink)
        g.ellipsoid(knee + shankAlong * 11f - shank.xAxis * 3.4f, shank * Mat3.rotZ(-5f), 4.6f, 10.5f, 5.3f, ink, MuscleRegion.CALVES, -shank.xAxis, belly = Belly(shankAlong, 0.6f))
        // Shoe: heel-to-toe body, instep, and a darker sole.
        val foot = st.endFrame
        val shoe = if (ink == Ink.BODY_FAR) -0.14f else 0f
        g.sphere(ankle, 3.6f, ink)
        g.capsule(ankle + foot * Vec3(-3.4f, -4.4f, 0f), 3.6f, ankle + foot * Vec3(16f, -5.3f, 0f), 2.6f, Ink.SHOE, shade = shoe, depthBias = 0.5f)
        g.ellipsoid(ankle + foot * Vec3(5f, -2.8f, 0f), foot * Mat3.rotZ(-10f), 7f, 3.2f, 4.2f, Ink.SHOE, shade = shoe, depthBias = 0.45f)
        g.capsule(ankle + foot * Vec3(-4.2f, -7f, 0f), 1.1f, ankle + foot * Vec3(17.2f, -7.1f, 0f), 1.1f, Ink.SHOE, shade = shoe - 0.32f, depthBias = 0.6f)
        // Seam patch at the hip, kept inside the pelvis outline.
        val patch = PathData()
        Shapes.circle(patch, proj.x(hip), proj.y(hip), 9.6f)
        g.patch = Patch(patch, torso.pelvis.path, torso.pelvis.lit)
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

    }
}
