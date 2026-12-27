package com.fitviet.app.ui.exercise.motion

import kotlin.math.cos
import kotlin.math.sqrt

/*
 * Shared geometry and sequencing helpers for the movement-pattern templates (Patterns*.kt).
 * Everything here is pure: poses in, poses / steps out.
 */

internal const val BAR = "bar"

/** Bar / bell position over the midfoot, forward of the ankle (cm). */
internal const val MIDFOOT = 6f

internal fun solve(p: Pose, eq: List<EquipmentItem>) = PoseSolver.solve(p, eq)

internal fun midShoulder(sk: Skeleton) = lerp(sk.shoulders[0], sk.shoulders[1], 0.5f)

internal fun Pose.shift(d: Vec3) = copy(pelvis = pelvis + d)

/** Hip-to-ankle distance with the knee bent [bend] degrees. */
internal fun legReach(bend: Float): Float {
    val t = Body.THIGH; val s = Body.SHANK
    return sqrt(t * t + s * s + 2f * t * s * cos(bend.toRad()))
}

/** Hip-joint height over an ankle at ([ankleX], [ankleY], lateral [ankleZ]) with the knee bent [bend]°. */
internal fun hipHeightOver(ankleX: Float, ankleY: Float, ankleZ: Float, pelvisX: Float, bend: Float): Float {
    val dx = ankleX - pelvisX
    val dz = ankleZ - Body.HIP_HALF
    val r = legReach(bend)
    return ankleY + sqrt((r * r - dx * dx - dz * dz).coerceAtLeast(1f))
}

/** Shoulder-to-grip vertical drop for straight arms (with a hair of slack) at the given offsets. */
internal fun straightArmDrop(dx: Float, dz: Float, slack: Float = 0.25f): Float {
    val d = Body.ARM_REACH - slack
    return sqrt((d * d - dx * dx - dz * dz).coerceAtLeast(1f))
}

/** Ankle height when the foot stands on its toes at [pitch] (0 = flat: [Body.ANKLE_HEIGHT]). */
internal fun ankleHeightAt(pitch: Float): Float {
    val ff = Mat3.rotZ(-pitch)
    return -minOf((ff * Body.HEEL).y, (ff * Body.BALL).y, (ff * Body.TOE).y)
}

/** Eccentric-first rep: hold at [top], lower to [bottom], pause, rise. */
internal fun lowerFirst(top: String, bottom: String, t: Tempo, viaDown: List<String> = emptyList(), viaUp: List<String> = viaDown.reversed()) = listOf(
    Step(top, t.hold),
    Step(bottom, t.ecc, Easing.IN_OUT, viaDown),
    Step(bottom, t.pause),
    Step(top, t.con, Easing.IN_OUT, viaUp),
)

/** Concentric-first rep: pause at [start], lift to [end], hold, return. */
internal fun liftFirst(start: String, end: String, t: Tempo, viaUp: List<String> = emptyList(), viaDown: List<String> = viaUp.reversed()) = listOf(
    Step(start, t.pause),
    Step(end, t.con, Easing.IN_OUT, viaUp),
    Step(end, t.hold),
    Step(start, t.ecc, Easing.IN_OUT, viaDown),
)

/** Thrown by a template that has no variant for this request (the coverage test lists these). */
internal fun unsupported(req: PatternRequest): Nothing =
    throw IllegalArgumentException("${req.id}: no template for ${req.pattern.key} / ${req.position?.key} / variant=${req.variant} / ${req.implement?.key}")

// ---------------------------------------------------------------- generic row parameters

/** Lateral grip offset (cm from the midline) for this template's [default], scaled by the `grip` word unless `gripWidth` is given. */
internal fun gripZ(p: MotionParams, default: Float): Float {
    if ("gripWidth" in p) return p.f("gripWidth", default)
    return when (p.s("grip", "")) {
        "narrow" -> default * 0.62f
        "wide" -> default * 1.32f
        else -> default
    }
}

/** Lateral ankle offset (cm from the midline) from the `stance` word unless `stanceWidth` is given. */
internal fun stanceZ(p: MotionParams, default: Float): Float {
    if ("stanceWidth" in p) return p.f("stanceWidth", default)
    return when (p.s("stance", "")) {
        "narrow" -> 8f
        "hip" -> 12f
        "shoulder" -> 16f
        "wide" -> 26f
        else -> default
    }
}

/** Forearm pronation for hand-held implements from `gripType`: supinated 0°, neutral 90°, pronated 180°. */
internal fun pronationOf(p: MotionParams, default: String = "neutral"): Float = when (p.s("gripType", default)) {
    "supinated" -> 0f
    "pronated" -> 180f
    "mixed", "rotating", "neutral" -> 90f
    else -> 90f
}

/** `side` param: both (default), one (unilateral: the right side works) or alternate. */
internal enum class SideMode { BOTH, ONE, ALTERNATE }

internal fun sideOf(p: MotionParams): SideMode = when (p.s("side", "both")) {
    "one" -> SideMode.ONE
    "alternate" -> SideMode.ALTERNATE
    else -> SideMode.BOTH
}

// ---------------------------------------------------------------- mirroring and alternating reps

private fun Vec3.flipZ() = Vec3(x, y, -z)

/**
 * The same pose for the other side of the body: limb drivers swap sides (their lateral z keeps
 * meaning "outwards", so the mirror is exact), world positions flip across the sagittal plane.
 */
internal fun Pose.mirrored(): Pose = copy(
    pelvis = pelvis.flipZ(),
    yaw = -yaw,
    roll = -roll,
    twist = -twist,
    sideBend = -sideBend,
    armR = armL,
    armL = armR,
    legR = legL,
    legL = legR,
    equipment = equipment.mapValues { it.value.flipZ() },
    pin = pin?.let { Pin(it.anchor, it.at.flipZ()) },
)

/**
 * Alternating reps: the [keyframes] and [sequence] describe one rep led by the right side; the result
 * adds mirrored copies (suffix `_l`) and plays right rep then left rep. Poses named in [shared] are
 * symmetric (e.g. the standing start) and are not duplicated.
 */
internal fun alternate(keyframes: Map<String, Pose>, sequence: List<Step>, shared: Set<String> = emptySet()): Pair<Map<String, Pose>, List<Step>> {
    fun l(name: String) = if (name in shared) name else name + "_l"
    val keys = LinkedHashMap(keyframes)
    for ((k, v) in keyframes) if (k !in shared) keys[l(k)] = v.mirrored()
    val seqL = sequence.map { it.copy(pose = l(it.pose), via = it.via.map(::l)) }
    return keys to (sequence + seqL)
}

/**
 * A held position that breathes: [pose] and a variant [inhale] alternate slowly (≈4 s per breath), so
 * stretches, planks and holds are visibly alive without moving the joints far.
 */
internal fun breathingSequence(pose: String, inhale: String, seconds: Float = 4f) = listOf(
    Step(pose, seconds * 0.15f),
    Step(inhale, seconds * 0.35f),
    Step(inhale, seconds * 0.15f),
    Step(pose, seconds * 0.35f),
)
