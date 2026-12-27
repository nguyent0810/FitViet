package com.fitviet.app.ui.exercise.motion

import kotlin.math.cos
import kotlin.math.sin

/**
 * Drawing surface the scene builder hands to [EquipmentGeometry]: groups of the same projected
 * primitives (and the same contour / ghosting / framing rules) the built-in equipment uses.
 */
interface EquipmentPainter {
    /**
     * One depth-sorted group. [outlined] draws a contour; [framed] = false marks scenery the camera
     * framing ignores (rails, towers, walls); [ghostInFront] turns it see-through when it sits in front
     * of the torso (near plates); [depth] pins its draw order (e.g. -9 000 = always behind the body).
     */
    fun part(outlined: Boolean = true, framed: Boolean = true, ghostInFront: Boolean = false, depth: Float? = null, build: EquipmentPart.() -> Unit)
}

interface EquipmentPart {
    fun cylinder(a: Vec3, b: Vec3, r: Float, ink: Ink, shade: Float = 0f, capShade: Float = 0.1f, hub: Float = 0f)
    fun box(c: Vec3, frame: Mat3, hx: Float, hy: Float, hz: Float, ink: Ink, shade: Float = 0f)
    fun sphere(c: Vec3, r: Float, ink: Ink, shade: Float = 0f)
    fun capsule(a: Vec3, ra: Float, b: Vec3, rb: Float, ink: Ink, shade: Float = 0f)
    fun line(a: Vec3, b: Vec3, width: Float, ink: Ink, alpha: Float = 1f)
    val projector: Projector
}

/**
 * Dimensions of fixed equipment that templates need to place the body on it (cm, in the item's
 * frame, relative to its [Mount.Fixed] point; the item's yaw rotates them).
 */
object EquipmentDims {
    /** Stationary bike: crank centre, crank length, top of the saddle, handlebar grip centre. */
    val BIKE_CRANK = Vec3(0f, 30f, 0f)
    const val BIKE_CRANK_R = 17f
    val BIKE_SADDLE = Vec3(-24f, 92f, 0f)
    val BIKE_BAR = Vec3(44f, 104f, 0f)

    /** Rower: top of the sliding seat, heel point of the foot stretcher, the chain's exit at the flywheel. */
    const val ROWER_SEAT_TOP = 30f
    val ROWER_FOOT = Vec3(8f, 14f, 0f)
    val ROWER_CHAIN = Vec3(30f, 38f, 0f)

    /** Kettlebell bell radius (default size) and the grip-to-bell-centre distance. */
    const val KB_R = 8.5f
    const val KB_DROP = 13f
}

/** Geometry of the phase-2 equipment kinds (see [EquipmentKind] for what each one is). */
object EquipmentGeometry {

    private val DOWN = Vec3(0f, -1f, 0f)

    fun draw(eq: EquipmentState, sk: Skeleton, painter: EquipmentPainter) {
        val item = eq.item
        val p = eq.position
        val f = eq.frame
        fun links(): List<Vec3> = item.link?.split(',')?.mapNotNull { id -> sk.equipment(id.trim())?.position }.orEmpty()
        when (item.kind) {
            EquipmentKind.KETTLEBELL -> kettlebell(p, f, item, painter)
            EquipmentKind.EZ_BAR -> ezBar(p, f, item, painter)
            EquipmentKind.TRAP_BAR -> trapBar(p, f, item, painter)
            EquipmentKind.STICK -> {
                val half = (if (item.length > 0f) item.length else 140f) / 2f
                painter.part(outlined = false) { cylinder(p - f.zAxis * half, p + f.zAxis * half, if (item.size > 0f) item.size else 1.2f, Ink.METAL, capShade = 0f) }
            }
            EquipmentKind.SMITH_RACK -> {
                val h = if (item.size > 0f) item.size else 215f
                painter.part(framed = false) {
                    for (s in floatArrayOf(-1f, 1f)) {
                        box(p + f * Vec3(0f, h / 2f, 72f * s), f, 3f, h / 2f, 3f, Ink.FRAME)
                        box(p + f * Vec3(0f, 1.5f, 72f * s), f, 28f, 1.5f, 5f, Ink.FRAME, shade = -0.04f)
                    }
                    box(p + f * Vec3(0f, h, 0f), f, 3f, 3f, 75f, Ink.FRAME, shade = 0.04f)
                }
            }
            EquipmentKind.RACK -> {
                val h = if (item.size > 0f) item.size else 140f
                painter.part(framed = false) {
                    for (s in floatArrayOf(-1f, 1f)) {
                        box(p + f * Vec3(-6f, 110f, 62f * s), f, 3f, 110f, 3f, Ink.FRAME)
                        box(p + f * Vec3(-1f, h - 2f, 62f * s), f, 5f, 2f, 3.2f, Ink.METAL)
                        box(p + f * Vec3(-6f, 1.5f, 62f * s), f, 30f, 1.5f, 5f, Ink.FRAME, shade = -0.04f)
                    }
                }
            }
            EquipmentKind.LANDMINE -> {
                val end = links().firstOrNull() ?: (p + Vec3(120f, 60f, 0f))
                val dir = (end - p).normalized()
                val plateR = if (item.size > 0f) item.size else 22.5f
                painter.part(outlined = false) { cylinder(p, end + dir * 12f, 1.6f, Ink.METAL, capShade = 0f) }
                painter.part(ghostInFront = true) {
                    cylinder(end + dir * 12f, end + dir * 44f, 2.5f, Ink.METAL)
                    cylinder(end + dir * 14f, end + dir * 21f, plateR, Ink.PLATE, hub = 4.5f)
                }
                painter.part(framed = false) { box(p + Vec3(0f, 2f, 0f), Mat3.IDENTITY, 9f, 2f, 9f, Ink.FRAME) }
            }
            EquipmentKind.BAND -> {
                val pts = listOf(p) + links()
                painter.part(outlined = false, framed = false) {
                    for (i in 1 until pts.size) line(pts[i - 1], pts[i], 1.3f, Ink.CABLE)
                    if (item.size > 0f) sphere(p, 1.8f, Ink.METAL)
                }
            }
            EquipmentKind.BOX -> {
                val h = if (item.size > 0f) item.size else 50f
                val d = if (item.length > 0f) item.length / 2f else 23f
                painter.part { box(p + f * Vec3(0f, h / 2f, 0f), f, d, h / 2f, 30f, Ink.PAD, shade = -0.04f) }
            }
            EquipmentKind.DIP_BARS -> {
                val h = if (item.size > 0f) item.size else 118f
                val w = if (item.length > 0f) item.length else 27f
                painter.part { for (s in floatArrayOf(-1f, 1f)) cylinder(p + f * Vec3(-48f, h, w * s), p + f * Vec3(42f, h, w * s), 2.2f, Ink.METAL) }
                painter.part(framed = false) {
                    for (s in floatArrayOf(-1f, 1f)) for (x in floatArrayOf(-40f, 34f)) {
                        box(p + f * Vec3(x, h / 2f, (w + 3f) * s), f, 2.2f, h / 2f, 2.2f, Ink.FRAME)
                    }
                }
            }
            EquipmentKind.RINGS, EquipmentKind.SUSPENSION -> straps(p, links(), sk, item, painter)
            EquipmentKind.MEDICINE_BALL -> painter.part { sphere(p, if (item.size > 0f) item.size else 12f, Ink.PLATE, shade = -0.02f) }
            EquipmentKind.STABILITY_BALL -> painter.part { sphere(p, if (item.size > 0f) item.size else 32f, Ink.PAD, shade = 0.08f) }
            EquipmentKind.PLATE -> {
                val r = if (item.size > 0f) item.size else 20f
                val axis = when { item.length >= 2f -> f.yAxis; item.length >= 1f -> f.xAxis; else -> f.zAxis }
                painter.part { cylinder(p - axis * 1.6f, p + axis * 1.6f, r, Ink.PLATE, hub = 3.5f) }
            }
            EquipmentKind.SLED -> sled(p, f, item, painter)
            EquipmentKind.STATIONARY_BIKE -> bike(p, f, sk, painter)
            EquipmentKind.ROWER -> rower(p, f, sk, painter)
            EquipmentKind.TREADMILL -> treadmill(p, f, item, painter)
            EquipmentKind.FOAM_ROLLER -> {
                val r = if (item.size > 0f) item.size else 7.5f
                val half = (if (item.length > 0f) item.length else 45f) / 2f
                painter.part { cylinder(p - f.zAxis * half, p + f.zAxis * half, r, Ink.PAD, shade = 0.04f) }
            }
            EquipmentKind.AB_WHEEL -> {
                val r = if (item.size > 0f) item.size else 9f
                val z = f.zAxis
                painter.part {
                    cylinder(p - z * 13f, p + z * 13f, 1f, Ink.METAL)
                    cylinder(p - z * 3f, p + z * 3f, r, Ink.PLATE, hub = 2.5f)
                    for (s in floatArrayOf(-1f, 1f)) cylinder(p + z * (4.5f * s), p + z * (13f * s), 1.7f, Ink.PAD)
                }
            }
            EquipmentKind.HYPER_BENCH -> hyperBench(p, f, item, painter)
            EquipmentKind.MACHINE_SEAT -> machineSeat(p, f, item, painter)
            EquipmentKind.BENCH -> inclineBench(p, f, item, painter)
            EquipmentKind.MACHINE_FRAME -> {
                val h = if (item.size > 0f) item.size else 210f
                painter.part(framed = false) {
                    box(p + f * Vec3(0f, h / 2f, 0f), f, 8f, h / 2f, 14f, Ink.FRAME)
                    box(p + f * Vec3(9f, 38f, 0f), f, 2.5f, 26f, 9f, Ink.PLATE, shade = 0.05f)
                    if (item.length > 0f) box(p + f * Vec3(item.length / 2f, h - 3f, 0f), f, item.length / 2f, 3f, 4f, Ink.FRAME, shade = 0.04f)
                }
            }
            EquipmentKind.MACHINE_PAD -> {
                val r = if (item.size > 0f) item.size else 5f
                val half = (if (item.length > 0f) item.length else 30f) / 2f
                val pivot = links().firstOrNull()
                if (pivot != null) painter.part(outlined = false) { capsule(pivot, 2.4f, p, 2.2f, Ink.FRAME) }
                painter.part {
                    if (item.angle >= 45f) {
                        box(p, f, 4f, 13f, 4.5f, Ink.PAD)
                    } else {
                        cylinder(p - f.zAxis * half, p + f.zAxis * half, r, Ink.PAD)
                    }
                }
                if (pivot != null) painter.part(framed = false) { cylinder(pivot - f.zAxis * 3f, pivot + f.zAxis * 3f, 3.5f, Ink.METAL) }
            }
            EquipmentKind.MACHINE_SLED -> {
                val a = item.angle
                val dir = f * Vec3(cos(a.toRad()), sin(a.toRad()), 0f)
                val n = f * Vec3(-sin(a.toRad()), cos(a.toRad()), 0f)
                val frame = Mat3.fromAxes(dir, n, f.zAxis)
                painter.part { box(p + dir * 2.5f, frame, 2.5f, 26f, 26f, Ink.PAD, shade = -0.02f) }
                painter.part(framed = false) {
                    box(p + dir * 12f, frame, 7f, 20f, 22f, Ink.FRAME)
                    for (s in floatArrayOf(-1f, 1f)) line(p + dir * 20f - dir * 120f + f.zAxis * (24f * s), p + dir * 110f + f.zAxis * (24f * s), 2.2f, Ink.FRAME)
                }
            }
            EquipmentKind.ROPE -> {
                val pts = listOf(p) + links()
                val width = if (item.length > 0f) item.length else 1.8f
                val sag = item.size
                painter.part(outlined = false, framed = false) {
                    for (i in 1 until pts.size) {
                        val a = pts[i - 1]; val b = pts[i]
                        if (sag <= 0f) {
                            line(a, b, width, Ink.CABLE)
                        } else {
                            val n = 6
                            var prev = a
                            for (k in 1..n) {
                                val t = k / n.toFloat()
                                val q = lerp(a, b, t) + DOWN * (sag * 4f * t * (1f - t))
                                line(prev, q, width, Ink.CABLE)
                                prev = q
                            }
                        }
                    }
                }
            }
            EquipmentKind.SANDBAG -> painter.part {
                capsule(p - f.zAxis * 20f, 13f, p + f.zAxis * 20f, 13f, Ink.PAD, shade = -0.12f)
            }
            EquipmentKind.WALL -> painter.part(outlined = false, framed = false, depth = -9_500f) {
                box(p + f * Vec3(3f, 120f, 0f), f, 3f, 120f, 50f, Ink.FRAME, shade = 0.16f)
            }
            EquipmentKind.MARKER -> Unit
            // Built-in kinds are drawn by SceneBuilder.
            EquipmentKind.BARBELL, EquipmentKind.DUMBBELL, EquipmentKind.PULLUP_BAR, EquipmentKind.CABLE_STACK,
            EquipmentKind.CABLE_HANDLE, EquipmentKind.MAT -> Unit
        }
    }

    private fun kettlebell(p: Vec3, f: Mat3, item: EquipmentItem, painter: EquipmentPainter) {
        val r = if (item.size > 0f) item.size else EquipmentDims.KB_R
        // length = 1: racked / overhead — the bell rests on the back of the forearm instead of hanging.
        val dir = if (item.length >= 1f) (-f.xAxis + DOWN * 0.25f).normalized() else DOWN
        val bell = p + dir * EquipmentDims.KB_DROP
        val g = f.zAxis
        val top = bell - dir * (r * 0.72f)
        painter.part {
            cylinder(p - g * 4.5f, p + g * 4.5f, 1.4f, Ink.PLATE, capShade = 0f)
            for (s in floatArrayOf(-1f, 1f)) capsule(p + g * (4.5f * s), 1.4f, top + g * (r * 0.55f * s), 1.6f, Ink.PLATE)
            sphere(bell, r, Ink.PLATE)
        }
    }

    private fun ezBar(p: Vec3, f: Mat3, item: EquipmentItem, painter: EquipmentPainter) {
        val z = f.zAxis
        val y = f.yAxis
        val plateR = if (item.size > 0f) item.size else 17f
        val bends = floatArrayOf(0f, 7f, 13f, 19f, 25f)
        val lift = floatArrayOf(0f, 2.2f, -1.6f, 2.2f, 0f)
        for (s in floatArrayOf(1f, -1f)) {
            painter.part(outlined = false) {
                for (i in 1 until bends.size) {
                    cylinder(p + z * (bends[i - 1] * s) + y * lift[i - 1], p + z * (bends[i] * s) + y * lift[i], 1.4f, Ink.METAL, capShade = 0f)
                }
                cylinder(p + z * (25f * s), p + z * (50f * s), 1.4f, Ink.METAL, capShade = 0f)
            }
            painter.part(ghostInFront = true) {
                cylinder(p + z * (50f * s), p + z * (76f * s), 2.4f, Ink.METAL)
                cylinder(p + z * (50f * s), p + z * (52f * s), 3.8f, Ink.METAL, shade = -0.05f)
                cylinder(p + z * (53f * s), p + z * (59f * s), plateR, Ink.PLATE, hub = 3.5f)
            }
        }
    }

    private fun trapBar(p: Vec3, f: Mat3, item: EquipmentItem, painter: EquipmentPainter) {
        val plateR = if (item.size > 0f) item.size else 22.5f
        val hex = listOf(Vec3(0f, 0f, 46f), Vec3(27f, 0f, 30f), Vec3(27f, 0f, -30f), Vec3(0f, 0f, -46f), Vec3(-27f, 0f, -30f), Vec3(-27f, 0f, 30f))
        painter.part(outlined = false) {
            for (i in hex.indices) cylinder(p + f * hex[i], p + f * hex[(i + 1) % hex.size], 1.6f, Ink.METAL, capShade = 0f)
            for (s in floatArrayOf(-1f, 1f)) cylinder(p + f * Vec3(-27f, 0f, 27f * s), p + f * Vec3(27f, 0f, 27f * s), 1.5f, Ink.METAL, capShade = 0f)
        }
        for (s in floatArrayOf(-1f, 1f)) {
            painter.part(ghostInFront = true) {
                cylinder(p + f * Vec3(0f, 0f, 46f * s), p + f * Vec3(0f, 0f, 84f * s), 2.4f, Ink.METAL)
                cylinder(p + f * Vec3(0f, 0f, 50f * s), p + f * Vec3(0f, 0f, 58f * s), plateR, Ink.PLATE, hub = 4.5f)
            }
        }
    }

    /** One ring / suspension handle per linked point (a marker on a hand); straps run from [top] (this item). */
    private fun straps(top: Vec3, hands: List<Vec3>, sk: Skeleton, item: EquipmentItem, painter: EquipmentPainter) {
        val rings = item.kind == EquipmentKind.RINGS
        painter.part(outlined = false, framed = false) {
            for (h in hands) line(top, h + (top - h).normalized() * (if (rings) 15f else 9f), if (rings) 0.9f else 1.2f, if (rings) Ink.PAD else Ink.CABLE)
            line(top + Vec3(0f, 2f, 0f), top + Vec3(0f, 40f, 0f), 1f, Ink.CABLE)
        }
        for (h in hands) {
            val up = (top - h).normalized()
            val grip = sk.limbs.filter { it === sk.limb(Limb.ARM_R) || it === sk.limb(Limb.ARM_L) }
                .minByOrNull { it.end.distanceTo(h) }?.endFrame?.zAxis ?: Vec3.Z
            painter.part {
                if (rings) {
                    val c = h + up * 7.5f
                    val n = 12
                    for (k in 0 until n) {
                        val a0 = k * 2f * Math.PI.toFloat() / n
                        val a1 = (k + 1) * 2f * Math.PI.toFloat() / n
                        val q0 = c + up * (-cos(a0) * 7.5f) + grip * (sin(a0) * 7.5f)
                        val q1 = c + up * (-cos(a1) * 7.5f) + grip * (sin(a1) * 7.5f)
                        capsule(q0, 1.2f, q1, 1.2f, Ink.PLATE)
                    }
                } else {
                    cylinder(h - grip * 6f, h + grip * 6f, 1.8f, Ink.PAD)
                    line(h - grip * 5f, h + up * 9f, 0.7f, Ink.CABLE)
                    line(h + grip * 5f, h + up * 9f, 0.7f, Ink.CABLE)
                }
            }
        }
    }

    private fun sled(p: Vec3, f: Mat3, item: EquipmentItem, painter: EquipmentPainter) {
        val h = if (item.size > 0f) item.size else 105f
        painter.part {
            box(p + f * Vec3(0f, 5f, 0f), f, 42f, 3f, 26f, Ink.FRAME)
            for (s in floatArrayOf(-1f, 1f)) box(p + f * Vec3(0f, 1f, 24f * s), f, 48f, 1f, 3f, Ink.FRAME, shade = -0.06f)
            for (k in 0..2) cylinder(p + f * Vec3(8f, 8f + k * 4.2f, 0f), p + f * Vec3(8f, 11.5f + k * 4.2f, 0f), 21f - k, Ink.PLATE, hub = 3f)
        }
        painter.part {
            for (s in floatArrayOf(-1f, 1f)) cylinder(p + f * Vec3(-32f, 8f, 20f * s), p + f * Vec3(-34f, h, 20f * s), 2.2f, Ink.METAL)
        }
    }

    private fun bike(p: Vec3, f: Mat3, sk: Skeleton, painter: EquipmentPainter) {
        fun at(v: Vec3) = p + f * v
        val crank = at(EquipmentDims.BIKE_CRANK)
        val saddle = at(EquipmentDims.BIKE_SADDLE)
        val bar = at(EquipmentDims.BIKE_BAR)
        val wheel = at(Vec3(38f, 34f, 0f))
        painter.part(framed = false) {
            box(at(Vec3(8f, 3f, 0f)), f, 52f, 3f, 5f, Ink.FRAME)
            for (x in floatArrayOf(-42f, 56f)) box(at(Vec3(x, 3f, 0f)), f, 5f, 3f, 24f, Ink.FRAME, shade = -0.04f)
        }
        painter.part {
            capsule(at(Vec3(-10f, 6f, 0f)), 3f, saddle + f * Vec3(4f, -6f, 0f), 2.4f, Ink.FRAME)
            capsule(crank, 2.6f, wheel, 2.6f, Ink.FRAME)
            capsule(at(Vec3(46f, 6f, 0f)), 3f, wheel, 3f, Ink.FRAME)
            capsule(wheel, 2.6f, bar - f * Vec3(4f, 4f, 0f), 2.4f, Ink.FRAME)
            cylinder(wheel - f.zAxis * 3f, wheel + f.zAxis * 3f, 22f, Ink.PLATE, hub = 4f)
            box(saddle + f * Vec3(0f, -2.5f, 0f), f, 12f, 2.5f, 8f, Ink.PAD)
            cylinder(bar - f.zAxis * 22f, bar + f.zAxis * 22f, 1.7f, Ink.PAD)
            cylinder(crank - f.zAxis * 4f, crank + f.zAxis * 4f, 5f, Ink.METAL, hub = 1.5f)
        }
        // Crank arms towards each foot's pedal (under the ball of the foot).
        painter.part(outlined = false) {
            for (leg in arrayOf(Limb.LEG_R, Limb.LEG_L)) {
                val st = sk.limb(leg)
                val pedal = st.end + st.endFrame * Vec3(7f, -Body.ANKLE_HEIGHT, 0f)
                val d = Vec3(pedal.x - crank.x, pedal.y - crank.y, 0f)
                if (d.length < 1f) continue
                val end = crank + d.normalized() * EquipmentDims.BIKE_CRANK_R + Vec3(0f, 0f, pedal.z - crank.z)
                capsule(crank + Vec3(0f, 0f, pedal.z - crank.z) * 0.6f, 1.4f, end, 1.4f, Ink.METAL)
                box(end, Mat3.IDENTITY, 5f, 1f, 4f, Ink.METAL, shade = -0.05f)
            }
        }
    }

    private fun rower(p: Vec3, f: Mat3, sk: Skeleton, painter: EquipmentPainter) {
        fun at(v: Vec3) = p + f * v
        val chain = at(EquipmentDims.ROWER_CHAIN)
        painter.part(framed = false) {
            box(at(Vec3(-95f, 20f, 0f)), f, 105f, 3f, 5f, Ink.FRAME)
            box(at(Vec3(-196f, 10f, 0f)), f, 3f, 10f, 18f, Ink.FRAME, shade = -0.04f)
            box(at(Vec3(30f, 6f, 0f)), f, 6f, 6f, 26f, Ink.FRAME, shade = -0.04f)
        }
        painter.part {
            cylinder(at(Vec3(34f, 34f, -9f)), at(Vec3(34f, 34f, 9f)), 21f, Ink.FRAME, hub = 5f)
            val foot = at(EquipmentDims.ROWER_FOOT)
            box(foot + f * Vec3(4f, 8f, 0f), f * Mat3.rotZ(-35f), 1.5f, 13f, 16f, Ink.PAD, shade = -0.04f)
            capsule(at(Vec3(34f, 50f, 0f)), 1.6f, at(Vec3(48f, 92f, 0f)), 1.6f, Ink.FRAME)
            box(at(Vec3(50f, 98f, 0f)), f, 2f, 8f, 10f, Ink.FRAME, shade = 0.05f)
            // Sliding seat under the pelvis.
            val seat = Vec3(sk.pelvis.x - 2f, p.y + EquipmentDims.ROWER_SEAT_TOP - 3f, p.z)
            box(seat, f, 13f, 3f, 14f, Ink.PAD)
        }
        val hands = lerp(sk.limb(Limb.ARM_R).end, sk.limb(Limb.ARM_L).end, 0.5f)
        painter.part(outlined = false) {
            line(chain, hands, 0.6f, Ink.CABLE)
            cylinder(hands - f.zAxis * 24f, hands + f.zAxis * 24f, 1.6f, Ink.PAD)
        }
    }

    private fun treadmill(p: Vec3, f: Mat3, item: EquipmentItem, painter: EquipmentPainter) {
        // The belt's top is the floor (y = p.y) so grounded feet stand on it; the deck sits below.
        val incline = item.angle
        val deck = f * Mat3.rotZ(incline)
        painter.part(depth = -8_000f) {
            box(p + deck * Vec3(0f, -9f, 0f), deck, 88f, 9f, 32f, Ink.FRAME)
            box(p + deck * Vec3(0f, -0.4f, 0f), deck, 82f, 0.4f, 25f, Ink.PAD, shade = -0.12f)
        }
        painter.part(framed = false) {
            for (s in floatArrayOf(-1f, 1f)) {
                capsule(p + deck * Vec3(70f, 0f, 33f * s), 2.6f, p + f * Vec3(84f, 118f, 33f * s), 2.4f, Ink.FRAME)
                capsule(p + f * Vec3(82f, 100f, 33f * s), 1.6f, p + f * Vec3(36f, 98f, 33f * s), 1.6f, Ink.METAL)
            }
            box(p + f * Vec3(86f, 122f, 0f), f * Mat3.rotZ(20f), 4f, 10f, 30f, Ink.FRAME, shade = 0.06f)
        }
    }

    private fun hyperBench(p: Vec3, f: Mat3, item: EquipmentItem, painter: EquipmentPainter) {
        val a = if (item.angle != 0f) item.angle else 45f
        val len = if (item.length > 0f) item.length else 92f
        val dir = f * Vec3(cos(a.toRad()), sin(a.toRad()), 0f)
        val n = f * Vec3(sin(a.toRad()), -cos(a.toRad()), 0f)
        val frame = Mat3.fromAxes(dir, -n, f.zAxis)
        val pad = p + dir * len + n * 9f
        painter.part {
            box(pad, frame, 13f, 4.5f, 17f, Ink.PAD)
            box(p + n * 4f - dir * 4f, frame, 1.8f, 12f, 15f, Ink.PAD, shade = -0.05f)
            cylinder(p + dir * 9f - n * 6f - f.zAxis * 13f, p + dir * 9f - n * 6f + f.zAxis * 13f, 3.5f, Ink.PAD)
        }
        painter.part(framed = false) {
            val base = Vec3(pad.x, 0f, pad.z)
            capsule(p + n * 10f, 2.8f, pad + n * 6f, 2.8f, Ink.FRAME)
            capsule(base, 2.8f, pad + n * 6f, 2.8f, Ink.FRAME)
            box(Vec3((p.x + pad.x) / 2f, 2f, p.z), f, (pad.x - p.x) / 2f + 12f, 2f, 18f, Ink.FRAME, shade = -0.05f)
        }
    }

    /** Seat at [EquipmentItem.size] height with a back pad at [EquipmentItem.angle] behind it (towards -x). */
    private fun machineSeat(p: Vec3, f: Mat3, item: EquipmentItem, painter: EquipmentPainter) {
        val h = if (item.size > 0f) item.size else 46f
        val depth = if (item.length > 0f) item.length else 38f
        painter.part {
            box(p + f * Vec3(0f, h - 4f, 0f), f, depth / 2f, 4f, 18f, Ink.PAD)
            if (item.angle > 0f) backPad(p + f * Vec3(-depth / 2f, h, 0f), f, item.angle, 62f)
        }
        painter.part(framed = false) {
            box(p + f * Vec3(0f, (h - 8f) / 2f, 0f), f, 3f, (h - 8f) / 2f, 3f, Ink.FRAME)
            box(p + f * Vec3(0f, 1.5f, 0f), f, 26f, 1.5f, 20f, Ink.FRAME, shade = -0.04f)
            if (item.angle > 0f) {
                val a = item.angle.toRad()
                val top = p + f * Vec3(-depth / 2f - cos(a) * 40f - 6f, h + sin(a) * 40f, 0f)
                capsule(p + f * Vec3(-depth / 2f, 4f, 0f), 2.5f, top, 2.5f, Ink.FRAME)
            }
        }
    }

    private fun EquipmentPart.backPad(hinge: Vec3, f: Mat3, angle: Float, length: Float) {
        val a = angle.toRad()
        val dir = f * Vec3(-cos(a), sin(a), 0f)
        val front = f * Vec3(sin(a), cos(a), 0f)
        val frame = Mat3.fromAxes(dir, front, f.zAxis)
        box(hinge + dir * (length / 2f) - front * 4f, frame, length / 2f, 4f, 15f, Ink.PAD)
    }

    /**
     * Adjustable bench (angle ≠ 0): [Mount.Fixed] point = the floor under the seat / back-pad hinge;
     * the seat runs from the hinge towards +x, the back pad from the hinge towards -x at [EquipmentItem.angle]
     * (negative = decline, head low, with a leg roller past the seat).
     */
    private fun inclineBench(p: Vec3, f: Mat3, item: EquipmentItem, painter: EquipmentPainter) {
        val h = if (item.size > 0f) item.size else 44f
        val back = if (item.length > 0f) item.length else 82f
        val hinge = p + f * Vec3(0f, h, 0f)
        val a = item.angle.toRad()
        val padEnd = hinge + f * Vec3(-cos(a) * back, sin(a) * back, 0f)
        painter.part {
            box(p + f * Vec3(19f, h - 4f, 0f), f, 19f, 4f, 14f, Ink.PAD)
            backPad(hinge, f, item.angle, back)
            if (item.angle < 0f) {
                for (s in floatArrayOf(-1f, 1f)) cylinder(p + f * Vec3(44f, h - 16f, 2f * s), p + f * Vec3(44f, h - 16f, 15f * s), 5f, Ink.PAD)
            }
        }
        painter.part(framed = false) {
            box(p + f * Vec3(4f, (h - 8f) / 2f, 0f), f, 2.5f, (h - 8f) / 2f, 3f, Ink.FRAME)
            box(p + f * Vec3(4f, 1.5f, 0f), f, 4f, 1.5f, 20f, Ink.FRAME)
            val lowEnd = Vec3(padEnd.x, (padEnd.y - 8f).coerceAtLeast(2f), padEnd.z)
            if (lowEnd.y > 6f) capsule(Vec3(padEnd.x + 6f, 1.5f, padEnd.z), 2.4f, lowEnd, 2.4f, Ink.FRAME)
            box(Vec3(padEnd.x + 6f, 1.5f, padEnd.z), f, 4f, 1.5f, 20f, Ink.FRAME)
            box(Vec3((padEnd.x + p.x) / 2f + 4f, 2f, p.z), f, (p.x - padEnd.x) / 2f, 2f, 3f, Ink.FRAME, shade = -0.05f)
        }
    }
}
