package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.domain.MuscleRegion
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Draws a [Skeleton] as a stylised anatomical mannequin plus its equipment, depth-sorted for the
 * camera. The body is built from projected ellipsoids and tapered capsules grouped per body part;
 * each group is drawn as one union (outline pass under a fill pass), so a limb reads as one smooth
 * shape with a single clean contour. Muscle bellies shape the silhouette and carry the target-muscle
 * highlight; limbs get cylindrical light/core-shadow bands, and the whole body shares one light
 * gradient so groups meet without tonal seams.
 */
class SceneBuilder(
    private val camera: Camera,
    private val primary: Set<MuscleRegion>,
    private val secondary: Set<MuscleRegion>,
) {
    private val proj = Projector(camera)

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

        // One light gradient across the whole body, so torso, limbs and seam patches match in tone.
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        for (g in groups) if (g.body) {
            minX = min(minX, g.minX); maxX = max(maxX, g.maxX); minY = min(minY, g.minY); maxY = max(maxY, g.maxY)
        }
        val bodyGradient = if (minX < maxX) {
            val cx = (minX + maxX) / 2f; val cy = (minY + maxY) / 2f
            val half = max(maxX - minX, maxY - minY) / 2f
            Gradient(cx + Projector.LIGHT_X * half, cy + Projector.LIGHT_Y * half, cx - Projector.LIGHT_X * half, cy - Projector.LIGHT_Y * half, SHADE_LIT, SHADE_DARK)
        } else {
            null
        }

        groups.sortBy { it.depth }
        val ops = ArrayList<Op>(320)
        val primaryAlpha = 0.82f + 0.18f * pulse
        val secondaryAlpha = 0.45f + 0.15f * pulse
        val torsoDepth = torso.depth
        for (g in groups) {
            emit(g, ops, bodyGradient, primaryAlpha, secondaryAlpha)
            // A near leg drawn over the pelvis: cover its hip seam so the leg grows out of the body.
            val patch = g.patch
            if (patch != null && g.depth > torsoDepth) {
                ops += Op(patch.path, g.prims.first().ink, gradient = bodyGradient, clip = patch.clip)
            }
        }
        return Scene(coalesce(ops))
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
                while (j < ops.size && ops[j].isPlainFill() && ops[j].ink == op.ink && ops[j].shade == op.shade && ops[j].gradient === op.gradient) j++
            }
            if (j - i == 1) {
                out += op
            } else {
                val merged = PathData()
                for (k in i until j) merged.append(ops[k].path)
                out += Op(merged, op.ink, op.shade, 1f, op.gradient)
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
        val cx: Float = 0f,
        val cy: Float = 0f,
        val r: Float = 0f,
        val alpha: Float = 1f,
        val strokeOnly: Float = 0f,
        /** Limb capsules: screen axis (x0, y0, x1, y1) and mean radius, for the cylindrical shading band. */
        val band: FloatArray? = null,
        /** The same shape grown by half the outline width: filled in the outline pass (fills are far cheaper than strokes). */
        val outline: PathData? = null,
    )

    private class Patch(val path: PathData, val clip: PathData)

    private class Group(val outlined: Boolean, val gradient: Boolean = true, val depthOverride: Float? = null, val body: Boolean = false) {
        val prims = ArrayList<Prim>(14)
        var patch: Patch? = null
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        val depth: Float by lazy { depthOverride ?: if (prims.isEmpty()) 0f else prims.sumOf { it.depth.toDouble() }.toFloat() / prims.size }
        fun extend(cx: Float, cy: Float, r: Float) {
            minX = min(minX, cx - r); maxX = max(maxX, cx + r); minY = min(minY, cy - r); maxY = max(maxY, cy + r)
        }
    }

    private fun emit(g: Group, ops: MutableList<Op>, bodyGradient: Gradient?, primaryAlpha: Float, secondaryAlpha: Float) {
        if (g.prims.isEmpty()) return
        val sorted = g.prims.sortedBy { it.depth }
        val gradient = when {
            g.body -> bodyGradient
            g.gradient && g.minX < g.maxX -> {
                val cx = (g.minX + g.maxX) / 2f; val cy = (g.minY + g.maxY) / 2f
                val half = max(g.maxX - g.minX, g.maxY - g.minY) / 2f
                Gradient(cx + Projector.LIGHT_X * half, cy + Projector.LIGHT_Y * half, cx - Projector.LIGHT_X * half, cy - Projector.LIGHT_Y * half, SHADE_LIT, SHADE_DARK)
            }
            else -> null
        }
        if (g.outlined) {
            // One merged path for the whole group's grown shapes: a single fill draws the contour.
            val merged = PathData()
            for (p in sorted) {
                if (p.strokeOnly != 0f) continue
                if (p.outline != null) merged.append(p.outline) else ops += Op(p.path, Ink.OUTLINE, stroke = OUTLINE_WIDTH)
            }
            if (!merged.isEmpty) ops += Op(merged, Ink.OUTLINE)
        }
        val formLights = ArrayList<Op>()
        for (p in sorted) {
            if (p.strokeOnly > 0f) {
                ops += Op(p.path, p.ink, shade = p.shade, alpha = p.alpha, stroke = p.strokeOnly)
                continue
            }
            ops += Op(p.path, p.ink, shade = p.shade, alpha = p.alpha, gradient = if (p.ink.isBodyTone() || g.gradient) gradient else null)
            val region = p.region ?: continue
            val highlight = when (region) {
                in primary -> Ink.MUSCLE_PRIMARY to primaryAlpha
                in secondary -> Ink.MUSCLE_SECONDARY to secondaryAlpha
                else -> null
            }
            val lx = p.cx + Projector.LIGHT_X * p.r * 0.32f
            val ly = p.cy + Projector.LIGHT_Y * p.r * 0.32f
            if (highlight != null) {
                val (ink, alpha) = highlight
                // Volumetric belly: deeper base, a soft light spot towards the light, a defined inner edge.
                ops += Op(p.path, ink, shade = -0.08f, alpha = alpha, gradient = gradient)
                ops += Op(p.path, ink, shade = 0.38f, alpha = 0.75f * alpha, radial = Radial(lx, ly, p.r * 0.95f))
                ops += Op(p.path, ink, shade = -0.45f, alpha = 0.55f * alpha, stroke = 0.55f)
            } else if (p.facing > 0.25f) {
                // Resting muscles: a soft form light, so the body reads as rounded anatomy. Deferred to
                // the end of the group so the base fills stay one merged draw (too faint to need exact order).
                formLights += Op(p.path, Ink.HIGHLIGHT, alpha = 0.16f * p.facing, radial = Radial(lx, ly, p.r))
            }
        }
        ops += formLights
    }

    /** Cylindrical shading across a limb: a soft light on the lit flank, a core shadow on the other. */
    private fun band(ops: MutableList<Op>, p: Prim, b: FloatArray) {
        val dx = b[2] - b[0]; val dy = b[3] - b[1]
        val l = sqrt(dx * dx + dy * dy)
        if (l < 1e-3f) return
        var nx = -dy / l; var ny = dx / l
        if (nx * Projector.LIGHT_X + ny * Projector.LIGHT_Y < 0f) { nx = -nx; ny = -ny }
        val mx = (b[0] + b[2]) / 2f; val my = (b[1] + b[3]) / 2f
        val r = b[4]
        ops += Op(p.path, Ink.HIGHLIGHT, gradient = Gradient(mx + nx * r, my + ny * r, mx + nx * r * 0.2f, my + ny * r * 0.2f, 0f, 0f, 0.15f, 0f))
        ops += Op(p.path, Ink.SHADOW, gradient = Gradient(mx - nx * r * 0.3f, my - ny * r * 0.3f, mx - nx * r, my - ny * r, 0f, 0f, 0f, 0.22f))
    }

    private fun Ink.isBodyTone() = this == Ink.BODY || this == Ink.BODY_FAR || this == Ink.SHOE || this == Ink.HAIR

    // ---------------------------------------------------------------- primitives

    private fun Group.ellipsoid(
        c: Vec3, frame: Mat3, rx: Float, ry: Float, rz: Float, ink: Ink,
        region: MuscleRegion? = null, outward: Vec3? = null, shade: Float = 0f, depthBias: Float = 0f,
    ): Prim {
        val path = PathData()
        val r = Shapes.ellipsoid(path, proj, c, frame, rx, ry, rz)
        val grown = if (outlined) PathData().also { Shapes.ellipsoid(it, proj, c, frame, rx + OUTLINE_GROW, ry + OUTLINE_GROW, rz + OUTLINE_GROW) } else null
        val cx = proj.x(c); val cy = proj.y(c)
        extend(cx, cy, r)
        val facing = if (outward != null) ((outward.normalized() dot proj.back) * 1.3f).coerceIn(0f, 1f) else 0f
        // Muscles sit on the surface: nudge them in front of the segment they belong to when facing us.
        val bias = depthBias + if (region != null) facing * 2f else 0f
        val prim = Prim(path, proj.depth(c) + bias, ink, shade, region, facing, cx, cy, min(r, max(rx, max(ry, rz))), outline = grown)
        prims += prim
        return prim
    }

    private fun Group.capsule(a: Vec3, ra: Float, b: Vec3, rb: Float, ink: Ink, shade: Float = 0f, depthBias: Float = 0f, shaded: Boolean = true): Prim {
        val path = PathData()
        val ax = proj.x(a); val ay = proj.y(a); val bx = proj.x(b); val by = proj.y(b)
        Shapes.capsule(path, ax, ay, ra, bx, by, rb)
        val grown = if (outlined) PathData().also { Shapes.capsule(it, ax, ay, ra + OUTLINE_GROW, bx, by, rb + OUTLINE_GROW) } else null
        extend(ax, ay, ra); extend(bx, by, rb)
        val prim = Prim(path, proj.depth(lerp(a, b, 0.5f)) + depthBias, ink, shade, band = if (shaded) floatArrayOf(ax, ay, bx, by, (ra + rb) / 2f) else null, outline = grown)
        prims += prim
        return prim
    }

    private fun Group.sphere(c: Vec3, r: Float, ink: Ink, shade: Float = 0f, depthBias: Float = 0f) {
        val path = PathData()
        Shapes.circle(path, proj.x(c), proj.y(c), r)
        val grown = if (outlined) PathData().also { Shapes.circle(it, proj.x(c), proj.y(c), r + OUTLINE_GROW) } else null
        extend(proj.x(c), proj.y(c), r)
        prims += Prim(path, proj.depth(c) + depthBias, ink, shade, outline = grown)
    }

    /** Cylinder between [a] and [b]: far cap, side band, near cap (lighter, it faces the viewer). */
    private fun Group.cylinder(a: Vec3, b: Vec3, r: Float, ink: Ink, shade: Float = 0f, capShade: Float = 0.1f, hub: Float = 0f) {
        val axis = (b - a).normalized()
        val near = if (proj.depth(a) > proj.depth(b)) a else b
        val far = if (near === a) b else a
        val d = proj.depth(lerp(a, b, 0.5f))
        val farCap = PathData().also { Shapes.disc(it, proj, far, axis, r) }
        val body = PathData().also { Shapes.cylinderBody(it, proj, a, b, r) }
        val nearCap = PathData().also { Shapes.disc(it, proj, near, axis, r) }
        extend(proj.x(a), proj.y(a), r); extend(proj.x(b), proj.y(b), r)
        val g = OUTLINE_GROW
        prims += Prim(farCap, d - 0.003f, ink, shade - 0.06f, outline = if (outlined) PathData().also { Shapes.disc(it, proj, far, axis, r + g) } else null)
        prims += Prim(body, d - 0.002f, ink, shade - 0.03f, outline = if (outlined) PathData().also { Shapes.cylinderBody(it, proj, a, b, r + g) } else null)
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
            g.prims += Prim(path, -10_000f + i, Ink.SHADOW, alpha = 0.055f)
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
        // Pelvis and glutes.
        val pelvis = g.ellipsoid(p + base * Vec3(-1f, 2f, 0f), base, 11f, 10.5f, 14.4f, ink)
        for (s in floatArrayOf(1f, -1f)) {
            g.ellipsoid(p + base * Vec3(-7f, -2.8f, 6.8f * s), base, 7.4f, 9.2f, 7.2f, ink, MuscleRegion.GLUTES, backP + base.zAxis * (0.3f * s))
        }
        // Abdomen, abs, obliques, lower back.
        g.ellipsoid(p + lum * Vec3(0.5f, 12f, 0f), lum, 10.2f, 13f, 13f, ink)
        g.ellipsoid(p + lum * Vec3(8.2f, 11f, 0f), lum, 3.4f, 12.5f, 7f, ink, MuscleRegion.ABS, lum.xAxis)
        for (s in floatArrayOf(1f, -1f)) {
            g.ellipsoid(p + lum * Vec3(2f, 11f, 10.2f * s), lum, 7.2f, 10.5f, 3.6f, ink, MuscleRegion.OBLIQUES, lum.zAxis * s)
        }
        g.ellipsoid(p + lum * Vec3(-7.4f, 13f, 0f), lum, 3.4f, 12f, 7.2f, ink, MuscleRegion.LOWER_BACK, -lum.xAxis)
        // Ribcage, pecs, lats, traps, mid back.
        g.ellipsoid(w + chest * Vec3(0.5f, 12.8f, 0f), chest, 12.2f, 16.6f, 17.2f, ink)
        for (s in floatArrayOf(1f, -1f)) {
            val pecFrame = chest * Mat3.rotX(-16f * s)
            g.ellipsoid(w + chest * Vec3(9.6f, 18f, 7.6f * s), pecFrame, 3.7f, 6.4f, 8.8f, ink, MuscleRegion.CHEST, chest.xAxis + chest.zAxis * (0.25f * s))
            val latFrame = chest * Mat3.rotX(10f * s)
            g.ellipsoid(w + chest * Vec3(-4f, 12f, 12.4f * s), latFrame, 6.8f, 13.5f, 5f, ink, MuscleRegion.LATS, chest.zAxis * s - chest.xAxis * 0.6f)
        }
        g.ellipsoid(w + chest * Vec3(-4.2f, 24.5f, 0f), chest, 5.6f, 7f, 12.4f, ink, MuscleRegion.TRAPS, chest.yAxis * 0.5f - chest.xAxis)
        g.ellipsoid(w + chest * Vec3(-9.2f, 16f, 0f), chest, 3f, 8.5f, 9.5f, ink, MuscleRegion.MID_BACK, -chest.xAxis)
        // Neck.
        val neckTop = sk.neckBase + sk.headFrame * Vec3(1.8f, 9.5f, 0f)
        g.capsule(sk.neckBase, 6.8f, neckTop, 5.8f, ink, shaded = false)
        out += g
        return TorsoParts(g, pelvis)
    }

    private fun head(sk: Skeleton, out: MutableList<Group>) {
        val g = Group(outlined = true, body = true)
        val f = sk.headFrame
        val h = sk.head
        g.ellipsoid(h, f * Mat3.rotZ(-8f), 9.9f, 11.2f, 8.3f, Ink.BODY)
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
        // Deltoid cap: front / side / rear heads.
        val deltC = shoulder + upperAlong * 3.2f + outward * 1.6f
        g.ellipsoid(deltC, upper, 7f, 8.6f, 7.2f, ink)
        g.ellipsoid(deltC + front * 2.6f, upper, 3.8f, 7.2f, 4.6f, ink, MuscleRegion.FRONT_DELTS, front)
        g.ellipsoid(deltC + outward * 2.8f, upper, 4.4f, 7.4f, 3.8f, ink, MuscleRegion.SIDE_DELTS, outward)
        g.ellipsoid(deltC - front * 2.6f, upper, 3.8f, 7.2f, 4.6f, ink, MuscleRegion.REAR_DELTS, -front)
        // Upper arm, biceps, triceps.
        g.capsule(shoulder + upperAlong * 4f, 6f, elbow, 4.4f, ink)
        g.ellipsoid(shoulder + upperAlong * 15.5f + front * 2.5f, upper, 4.1f, 8.8f, 4.4f, ink, MuscleRegion.BICEPS, front)
        g.ellipsoid(shoulder + upperAlong * 13f - front * 2.6f, upper, 3.9f, 10.5f, 4.5f, ink, MuscleRegion.TRICEPS, -front)
        // Forearm.
        val foreAlong = (wrist - elbow).normalized()
        val fore = Mat3.alongFront(foreAlong, st.endFrame.xAxis)
        g.capsule(elbow, 4.4f, wrist, 2.9f, ink)
        g.ellipsoid(elbow + foreAlong * 7.5f + fore.xAxis * 0.6f, fore, 3.9f, 8.2f, 4.1f, ink, MuscleRegion.FOREARMS, fore.xAxis)
        // Fist.
        g.ellipsoid(wrist + foreAlong * 4.2f, st.endFrame, 3.2f, 4.7f, 4.4f, ink)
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
        g.capsule(hip, 9.8f, knee, 5.5f, ink)
        g.ellipsoid(hip + thighAlong * 20f + front * 4.3f, thigh * Mat3.rotZ(-4f), 5f, 16f, 6.6f, ink, MuscleRegion.QUADS, front)
        g.ellipsoid(hip + thighAlong * 19f - front * 4f, thigh * Mat3.rotZ(3f), 4.8f, 15f, 6.2f, ink, MuscleRegion.HAMSTRINGS, -front)
        g.ellipsoid(hip + thighAlong * 12f - outward * 3.8f, thigh, 4.6f, 11f, 3.8f, ink, MuscleRegion.ADDUCTORS, -outward)
        g.sphere(knee, 5.3f, ink)
        val shankAlong = (ankle - knee).normalized()
        val shank = Mat3.alongFront(shankAlong, st.bendDir)
        g.capsule(knee, 5.2f, ankle, 3.2f, ink)
        g.ellipsoid(knee + shankAlong * 11.5f - shank.xAxis * 3.3f, shank * Mat3.rotZ(-5f), 4.4f, 10.5f, 4.9f, ink, MuscleRegion.CALVES, -shank.xAxis)
        // Shoe.
        val foot = st.endFrame
        val shoe = if (ink == Ink.BODY_FAR) -0.12f else 0f
        g.sphere(ankle, 3.7f, ink)
        g.ellipsoid(ankle + foot * Vec3(6.5f, -4.8f, 0f), foot * Mat3.rotZ(-3f), 12.2f, 3.3f, 4.4f, Ink.SHOE, shade = shoe, depthBias = 0.5f)
        g.ellipsoid(ankle + foot * Vec3(-1.6f, -3.9f, 0f), foot, 4.8f, 4.1f, 4.2f, Ink.SHOE, shade = shoe, depthBias = 0.4f)
        // Seam patch at the hip, kept inside the pelvis outline.
        val patch = PathData()
        Shapes.circle(patch, proj.x(hip), proj.y(hip), 9.6f)
        g.patch = Patch(patch, torso.pelvis.path)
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
                    val plates = Group(outlined = true)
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
            EquipmentKind.BENCH -> {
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
                    val post = Group(outlined = true)
                    post.box(p + Vec3(-4f, (h + 6f) / 2f, s * (half + 3f)), Mat3.IDENTITY, 3f, (h + 6f) / 2f, 3f, Ink.FRAME)
                    post.box(p + Vec3(-4f, 1.5f, s * (half + 3f)), Mat3.IDENTITY, 30f, 1.5f, 4f, Ink.FRAME)
                    out += post
                }
            }
            EquipmentKind.CABLE_STACK -> {
                val g = Group(outlined = true)
                val pulleyH = if (item.size > 0f) item.size else 190f
                g.box(p + f * Vec3(0f, 105f, 0f), f, 10f, 105f, 13f, Ink.FRAME)
                g.box(p + f * Vec3(3f, 40f, 0f), f, 8f, 26f, 9f, Ink.PLATE, shade = 0.05f)
                val pulley = pulleyPoint(eq)
                g.cylinder(pulley - f.zAxis * 1.5f, pulley + f.zAxis * 1.5f, 4.5f, Ink.METAL, hub = 1.5f)
                out += g
                @Suppress("UNUSED_VARIABLE") val unused = pulleyH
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
                    val cable = Group(outlined = false)
                    cable.line(ring, pulley, 0.55f, Ink.CABLE)
                    out += cable
                }
                out += g
            }
            EquipmentKind.MAT -> {
                val g = Group(outlined = false, depthOverride = -9_000f)
                val len = if (item.length > 0f) item.length else 180f
                g.box(p + f * Vec3(0f, 0.6f, 0f), f, len / 2f, 0.6f, 30f, Ink.PAD, shade = 0.08f)
                out += g
            }
        }
    }

    /** The pulley of a cable stack: on the stack's face towards the body (its local -x), at pulley height. */
    private fun pulleyPoint(stack: EquipmentState): Vec3 {
        val h = if (stack.item.size > 0f) stack.item.size else 190f
        return stack.position + stack.frame * Vec3(-12f, h, 0f)
    }

    companion object {
        const val OUTLINE_WIDTH = 0.9f
        const val OUTLINE_GROW = OUTLINE_WIDTH / 2f
        const val SHADE_LIT = 0.12f
        const val SHADE_DARK = -0.20f

    }
}
