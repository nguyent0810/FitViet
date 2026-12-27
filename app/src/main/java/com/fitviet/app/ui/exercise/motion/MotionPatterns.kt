package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.MuscleRegion.ABS
import com.fitviet.app.domain.MuscleRegion.ADDUCTORS
import com.fitviet.app.domain.MuscleRegion.BICEPS
import com.fitviet.app.domain.MuscleRegion.CALVES
import com.fitviet.app.domain.MuscleRegion.CHEST
import com.fitviet.app.domain.MuscleRegion.FOREARMS
import com.fitviet.app.domain.MuscleRegion.FRONT_DELTS
import com.fitviet.app.domain.MuscleRegion.GLUTES
import com.fitviet.app.domain.MuscleRegion.HAMSTRINGS
import com.fitviet.app.domain.MuscleRegion.LATS
import com.fitviet.app.domain.MuscleRegion.LOWER_BACK
import com.fitviet.app.domain.MuscleRegion.MID_BACK
import com.fitviet.app.domain.MuscleRegion.OBLIQUES
import com.fitviet.app.domain.MuscleRegion.QUADS
import com.fitviet.app.domain.MuscleRegion.REAR_DELTS
import com.fitviet.app.domain.MuscleRegion.SIDE_DELTS
import com.fitviet.app.domain.MuscleRegion.TRAPS
import com.fitviet.app.domain.MuscleRegion.TRICEPS
import kotlin.math.cos
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Movement-pattern templates. Each turns a handful of parameters into a full [MotionSpec], solving
 * the geometry so the biomechanics hold by construction (bar over midfoot, straight arms where they
 * must be straight, feet planted). Pattern keys are the lower-case names of the library's
 * [com.fitviet.app.domain.MovementPattern] (domain/ExerciseTaxonomy.kt) so catalog rows map to specs
 * automatically; phase 1 implements the subset below (see the design doc,
 * docs/research/2026-12-27-exercise-motion-system.md).
 */
enum class MovementPattern(val key: String) {
    SQUAT("squat"),
    HINGE("hinge"),
    LUNGE("lunge"),
    HORIZONTAL_PUSH("horizontal_push"),
    VERTICAL_PUSH("vertical_push"),
    HORIZONTAL_PULL("horizontal_pull"),
    VERTICAL_PULL("vertical_pull"),
    CORE_ANTI_EXTENSION("core_anti_extension"),
    ARM_CURL("arm_curl"),
    CHEST_FLY("chest_fly"),
    PLYOMETRIC("plyometric"),
    CARDIO("cardio"),
    ;

    companion object {
        fun of(key: String): MovementPattern? = entries.firstOrNull { it.key == key }
    }
}

enum class BodyPosition(val key: String) {
    // Same names as the library's com.fitviet.app.domain.BodyPosition.
    STANDING("standing"), BENT_OVER("bent_over"), SEATED("seated"), SUPINE("supine"), PRONE("prone"), SIDE_LYING("side_lying"),
    KNEELING("kneeling"), HALF_KNEELING("half_kneeling"), QUADRUPED("quadruped"), PLANK("plank"), HANGING("hanging"),
    SUPPORT("support"), INVERTED("inverted"), LUNGE_STANCE("lunge_stance");

    companion object {
        fun of(key: String?): BodyPosition? = entries.firstOrNull { it.key == key }
    }
}

enum class Implement(val key: String) {
    BARBELL("barbell"), DUMBBELL("dumbbell"), CABLE("cable"), BODYWEIGHT("bodyweight"), KETTLEBELL("kettlebell"), MACHINE("machine"), BAND("band");

    companion object {
        fun of(key: String?): Implement? = entries.firstOrNull { it.key == key }
    }
}

/** Template parameters: numbers and words by name, with per-template defaults. */
class MotionParams(private val values: Map<String, Any?> = emptyMap()) {
    fun f(key: String, default: Float): Float = (values[key] as? Number)?.toFloat() ?: default
    fun s(key: String, default: String): String = values[key] as? String ?: default
    operator fun contains(key: String) = key in values
    fun with(other: Map<String, Any?>) = MotionParams(values + other)
    val keys: Set<String> get() = values.keys
}

/** Seconds for each part of a rep. Defaults follow the common 2-0-1 tempo with short turnarounds. */
data class Tempo(val ecc: Float = 2f, val pause: Float = 0.25f, val con: Float = 1f, val hold: Float = 0.5f) {
    companion object {
        fun from(p: MotionParams, d: Tempo) = Tempo(p.f("ecc", d.ecc), p.f("pause", d.pause), p.f("con", d.con), p.f("hold", d.hold))
    }
}

/** What a template needs to know about one exercise. */
data class PatternRequest(
    val id: String,
    val pattern: MovementPattern,
    val position: BodyPosition? = null,
    val implement: Implement? = null,
    val params: MotionParams = MotionParams(),
    val primary: Set<MuscleRegion>? = null,
    val secondary: Set<MuscleRegion>? = null,
    val camera: Camera? = null,
)

object MotionPatterns {

    /** Builds the spec for [req], or throws [IllegalArgumentException] when no template fits. */
    fun build(req: PatternRequest): MotionSpec {
        val base = when (req.pattern) {
            MovementPattern.SQUAT -> squat(req)
            MovementPattern.HINGE -> if (req.position == BodyPosition.SUPINE) hipThrust(req) else deadlift(req)
            MovementPattern.LUNGE -> lunge(req)
            MovementPattern.HORIZONTAL_PUSH -> benchPress(req)
            MovementPattern.VERTICAL_PUSH -> overheadPress(req)
            MovementPattern.HORIZONTAL_PULL -> bentRow(req)
            MovementPattern.VERTICAL_PULL -> pullUp(req)
            MovementPattern.CORE_ANTI_EXTENSION -> plank(req)
            MovementPattern.ARM_CURL -> curl(req)
            MovementPattern.CHEST_FLY -> cableFly(req)
            // Phase 1 has one full-body conditioning template (the burpee); phase 2 adds jacks, jumps, etc.
            MovementPattern.PLYOMETRIC, MovementPattern.CARDIO -> burpee(req)
        }
        return base.copy(
            primary = req.primary ?: base.primary,
            secondary = req.secondary ?: base.secondary,
            camera = req.camera ?: base.camera,
        )
    }

    // ------------------------------------------------------------------ geometry helpers

    private fun solve(p: Pose, eq: List<EquipmentItem>) = PoseSolver.solve(p, eq)

    private fun midShoulder(sk: Skeleton) = lerp(sk.shoulders[0], sk.shoulders[1], 0.5f)

    private fun Pose.shift(d: Vec3) = copy(pelvis = pelvis + d)

    /** Hip-to-ankle distance with the knee bent [bend] degrees. */
    private fun legReach(bend: Float): Float {
        val t = Body.THIGH; val s = Body.SHANK
        return sqrt(t * t + s * s + 2f * t * s * cos(bend.toRad()))
    }

    /** Hip-joint height over an ankle at ([ankleX], [ankleY], lateral [ankleZ]) with the knee bent [bend]°. */
    private fun hipHeightOver(ankleX: Float, ankleY: Float, ankleZ: Float, pelvisX: Float, bend: Float): Float {
        val dx = ankleX - pelvisX
        val dz = ankleZ - Body.HIP_HALF
        val r = legReach(bend)
        return ankleY + sqrt((r * r - dx * dx - dz * dz).coerceAtLeast(1f))
    }

    /** Shoulder-to-grip vertical drop for straight arms (with a hair of slack) at the given offsets. */
    private fun straightArmDrop(dx: Float, dz: Float, slack: Float = 0.25f): Float {
        val d = Body.ARM_REACH - slack
        return sqrt((d * d - dx * dx - dz * dz).coerceAtLeast(1f))
    }

    private fun lowerFirst(top: String, bottom: String, t: Tempo, viaDown: List<String> = emptyList(), viaUp: List<String> = viaDown.reversed()) = listOf(
        Step(top, t.hold),
        Step(bottom, t.ecc, Easing.IN_OUT, viaDown),
        Step(bottom, t.pause),
        Step(top, t.con, Easing.IN_OUT, viaUp),
    )

    private fun liftFirst(start: String, end: String, t: Tempo, viaUp: List<String> = emptyList(), viaDown: List<String> = viaUp.reversed()) = listOf(
        Step(start, t.pause),
        Step(end, t.con, Easing.IN_OUT, viaUp),
        Step(end, t.hold),
        Step(start, t.ecc, Easing.IN_OUT, viaDown),
    )

    private const val BAR = "bar"
    private const val MIDFOOT = 6f

    // ------------------------------------------------------------------ squat

    private fun squat(req: PatternRequest): MotionSpec {
        val p = req.params
        val implement = req.implement ?: Implement.BARBELL
        val front = p.s("barPosition", "back") == "front"
        val stance = p.f("stanceWidth", 17f)
        val toeOut = p.f("toeOut", 20f)
        val depth = p.f("depth", 41f)
        val lean = p.f("leanBottom", if (implement != Implement.BARBELL) 30f else if (front) 22f else 41f)
        val knee = Vec3(1f, 0f, tan(toeOut.toRad()) + 0.05f)
        val feet = LimbPose.foot(0f, stance, toeOut, knee = knee)
        val midfoot = MIDFOOT * cos(toeOut.toRad())
        val eq = ArrayList<EquipmentItem>()
        val armsTop: LimbPose
        val armsBottom: LimbPose
        when (implement) {
            Implement.BARBELL -> {
                eq += EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(if (front) BodyAnchor.FRONT_RACK else BodyAnchor.UPPER_BACK))
                armsTop = if (front) {
                    LimbPose.hand(Vec3(0f, 0f, p.f("gripWidth", 24f)), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(1f, -0.25f, 0.25f))
                } else {
                    LimbPose.hand(Vec3(0f, 0f, p.f("gripWidth", 40f)), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-0.9f, -1f, 0.25f))
                }
                armsBottom = armsTop
            }
            else -> {
                armsTop = LimbPose.armFk(flex = 8f, abd = 8f, bend = 10f)
                armsBottom = LimbPose.armFk(flex = 82f, abd = 6f, bend = 8f)
            }
        }
        fun balanceX(sk: Skeleton): Float = sk.equipment(BAR)?.position?.x ?: ((sk.pelvis.x + midShoulder(sk).x) / 2f)
        fun place(pose: Pose): Pose {
            var q = pose
            repeat(3) {
                val sk = solve(q, eq)
                q = q.shift(Vec3(midfoot - balanceX(sk), 0f, 0f))
            }
            return q
        }
        var top = Pose(pelvis = Vec3(0f, Body.HIP_HEIGHT - 3f, 0f), lean = 4f, neck = -3f, legR = feet, legL = feet, armR = armsTop, armL = armsTop, effort = 0.15f)
        top = place(top)
        top = top.copy(pelvis = Vec3(top.pelvis.x, hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, top.pelvis.x, 6f), 0f))
        top = place(top)
        val bottom = place(
            Pose(pelvis = Vec3(-15f, depth, 0f), lean = lean, neck = -lean * 0.35f, legR = feet, legL = feet, armR = armsBottom, armL = armsBottom, effort = 1f),
        )
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("top" to top, "bottom" to bottom),
            sequence = lowerFirst("top", "bottom", Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1.1f, hold = 0.6f))),
            staticPose = "bottom",
            camera = Camera(yaw = if (implement == Implement.BARBELL) 28f else 26f, pitch = 8f),
            equipment = eq,
            primary = setOf(QUADS, GLUTES),
            secondary = setOf(ADDUCTORS, HAMSTRINGS, LOWER_BACK),
        )
    }

    // ------------------------------------------------------------------ deadlift (hinge, standing)

    private fun deadlift(req: PatternRequest): MotionSpec {
        val p = req.params
        val stance = p.f("stanceWidth", 13f)
        val toeOut = p.f("toeOut", 8f)
        val grip = p.f("gripWidth", 27f)
        val plateR = p.f("plateRadius", 22.5f)
        val barX = MIDFOOT * cos(toeOut.toRad())
        val feet = LimbPose.foot(0f, stance, toeOut, knee = Vec3(1f, 0f, 0.15f))
        val eq = listOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Keyed(Vec3(barX, plateR, 0f)), size = plateR))
        val hands = LimbPose.hand(Vec3(0f, 0f, grip), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-1f, 0f, 0.3f))
        val dz = grip - Body.SHOULDER_IN_CHEST.z

        /** Hinge position with the bar at [barY], shoulders [ahead] of the bar, trunk at [lean]. */
        fun hingeAt(barY: Float, ahead: Float, lean: Float, effort: Float, neck: Float): Pose {
            val proto = Pose(pelvis = Vec3.ZERO, lean = lean, neck = neck, legR = feet, legL = feet, armR = hands, armL = hands,
                equipment = mapOf(BAR to Vec3(barX, barY, 0f)), effort = effort, reachAssist = true)
            val shoulderTarget = Vec3(barX + ahead, barY + straightArmDrop(ahead, dz, slack = 0.3f), 0f)
            val s = midShoulder(solve(proto.copy(reachAssist = false), eq))
            return proto.shift(shoulderTarget - s)
        }

        /** The trunk angle that puts the knee [kneeAhead] cm in front of the bar (shins against it at the floor). */
        fun hinge(barY: Float, ahead: Float, kneeAhead: Float, effort: Float, neck: Float): Pose {
            var lo = 25f; var hi = 85f
            repeat(28) {
                val mid = (lo + hi) / 2f
                val knee = solve(hingeAt(barY, ahead, mid, effort, neck).copy(reachAssist = false), eq).limb(Limb.LEG_R).mid.x
                // More lean lifts the hips and draws the knees back.
                if (knee - barX > kneeAhead) lo = mid else hi = mid
            }
            return hingeAt(barY, ahead, (lo + hi) / 2f, effort, neck)
        }
        val kneeH = p.f("kneeHeight", 50f)
        val floor = hinge(plateR, p.f("shoulderAhead", 4f), p.f("kneeAhead", 3f), 0.6f, -24f)
        val shin = hinge(lerp(plateR, kneeH, 0.5f), 3f, -2f, 0.9f, -21f)
        val kneePass = hinge(kneeH, 2f, -6f, 1f, -18f)
        val thigh = hinge(lerp(kneeH, 78f, 0.45f), -1.5f, -8f, 0.9f, -10f)
        // Lockout: standing tall, bar resting on the thighs, shoulders a little behind it.
        var lock = Pose(pelvis = Vec3(barX - 10.5f, 0f, 0f), lean = -2f, legR = feet, legL = feet, armR = hands, armL = hands, effort = 0.5f)
        lock = lock.copy(pelvis = Vec3(lock.pelvis.x, hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, lock.pelvis.x, 3f), 0f))
        val s = midShoulder(solve(lock, eq))
        lock = lock.copy(equipment = mapOf(BAR to Vec3(barX, s.y - straightArmDrop(barX - s.x, dz), 0f)), reachAssist = true)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("floor" to floor, "shin" to shin, "knee" to kneePass, "thigh" to thigh, "lockout" to lock),
            sequence = liftFirst("floor", "lockout", Tempo.from(p, Tempo(ecc = 1.6f, pause = 0.6f, con = 1.4f, hold = 0.5f)), viaUp = listOf("shin", "knee", "thigh")),
            staticPose = "knee",
            camera = Camera(yaw = 30f, pitch = 8f),
            equipment = eq,
            primary = setOf(GLUTES, HAMSTRINGS, LOWER_BACK),
            secondary = setOf(QUADS, TRAPS, FOREARMS, LATS),
        )
    }

    // ------------------------------------------------------------------ hip thrust (hinge, supine)

    private fun hipThrust(req: PatternRequest): MotionSpec {
        val p = req.params
        val benchH = p.f("benchHeight", 40f)
        val plateR = p.f("plateRadius", 22.5f)
        val stance = p.f("stanceWidth", 17f)
        val benchX = -10f
        val edge = benchX + 14f
        val implement = req.implement ?: Implement.BARBELL
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(benchX, 0f, 0f), yaw = 90f), size = benchH, length = 110f)
        if (implement == Implement.BARBELL) eq += EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.HIPS, Vec3(4.5f, 0f, 0f)), size = plateR)
        val pin = Pin(BodyAnchor.UPPER_BACK, Vec3(edge - 2f, benchH + 4.5f, 0f))
        val arms = if (implement == Implement.BARBELL) {
            LimbPose.hand(Vec3(0f, 0f, p.f("gripWidth", 34f)), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-0.2f, 0.2f, 1f))
        } else {
            LimbPose.armFk(flex = 0f, abd = 50f, bend = 5f)
        }
        val knee = Vec3(0.25f, 1f, 0.3f)
        var top = Pose(pelvis = Vec3.ZERO, lean = p.f("leanTop", -84f), neck = 28f, pin = pin, armR = arms, armL = arms, effort = 1f)
        val hip = solve(top, eq).pelvis
        val feet = LimbPose.foot(hip.x + p.f("footForward", 41f), stance, 12f, knee = knee)
        top = top.legs(feet)
        // Bottom: drop the hips until the plates touch the floor (or a set trunk angle with no bar).
        fun barY(lean: Float) = solve(top.copy(lean = lean, neck = 40f), eq).equipment(BAR)?.position?.y ?: 1000f
        var lo = -80f; var hi = -20f
        repeat(24) {
            val mid = (lo + hi) / 2f
            if (barY(mid) > plateR + 1.5f) lo = mid else hi = mid
        }
        val bottomLean = if (implement == Implement.BARBELL) lo else -40f
        val bottom = top.copy(lean = bottomLean, neck = 40f, effort = 0.3f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("bottom" to bottom, "top" to top),
            sequence = liftFirst("bottom", "top", Tempo.from(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 1f, hold = 0.7f))),
            staticPose = "top",
            camera = Camera(yaw = 24f, pitch = 10f),
            equipment = eq,
            primary = setOf(GLUTES),
            secondary = setOf(HAMSTRINGS, QUADS, ADDUCTORS),
        )
    }

    // ------------------------------------------------------------------ lunge

    private fun lunge(req: PatternRequest): MotionSpec {
        val p = req.params
        val implement = req.implement ?: Implement.DUMBBELL
        val width = p.f("stanceWidth", 11f)
        val stride = p.f("stride", 64f)
        val eq = ArrayList<EquipmentItem>()
        val arms = LimbPose.armFk(flex = 0f, abd = 7f, bend = 6f, pronation = 90f)
        if (implement == Implement.DUMBBELL) {
            eq += EquipmentItem("db_r", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_R))
            eq += EquipmentItem("db_l", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_L))
        }
        val standFoot = LimbPose.foot(0f, width, 8f)
        val standY = hipHeightOver(0f, Body.ANKLE_HEIGHT, width, -2f, 5f)
        val stand = Pose(pelvis = Vec3(-2f, standY, 0f), lean = 2f, armR = arms, armL = arms, legR = standFoot, legL = standFoot, effort = 0.1f)
        val lift = stand.copy(
            pelvis = Vec3(6f, standY - 2.5f, 0f),
            lean = 4f,
            legR = LimbPose(target = Vec3(26f, 24f, width + 1f), pole = Vec3(1f, 0.4f, 0.12f), endPitch = 8f, endYaw = 8f),
            legL = LimbPose.foot(0f, width, 8f),
            effort = 0.3f,
        )
        val frontFoot = LimbPose.foot(stride - 4f, width + 1f, 8f, knee = Vec3(1f, 0f, 0.1f))
        val backFoot = LimbPose.foot(-30f, width, 4f, pitch = 70f, knee = Vec3(1f, -0.5f, 0.05f))
        val bottom = stand.copy(
            pelvis = Vec3(p.f("pelvisX", 18f), p.f("depth", 52f), 0f),
            lean = 6f,
            legR = frontFoot,
            legL = backFoot,
            effort = 1f,
        )
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("stand" to stand, "lift" to lift, "bottom" to bottom),
            sequence = listOf(
                Step("stand", 0.5f),
                Step("bottom", p.f("ecc", 1.9f), Easing.IN_OUT, listOf("lift")),
                Step("bottom", p.f("pause", 0.3f)),
                Step("stand", p.f("con", 1.2f), Easing.IN_OUT, listOf("lift")),
            ),
            staticPose = "bottom",
            camera = Camera(yaw = 24f, pitch = 8f),
            equipment = eq,
            primary = setOf(QUADS, GLUTES),
            secondary = setOf(HAMSTRINGS, ADDUCTORS, CALVES),
        )
    }

    // ------------------------------------------------------------------ bench press (horizontal push, supine)

    private fun benchPress(req: PatternRequest): MotionSpec {
        val p = req.params
        val benchH = p.f("benchHeight", 44f)
        val grip = p.f("gripWidth", 40f)
        val eq = listOf(
            EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-8f, 0f, 0f)), size = benchH, length = 122f),
            EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Keyed(Vec3(-25f, 110f, 0f))),
        )
        val hands = LimbPose.hand(Vec3(0f, 0f, grip), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-1f, -0.45f, 0.9f))
        val feet = LimbPose.foot(p.f("footX", 60f), p.f("stanceWidth", 30f), 25f, knee = Vec3(0.3f, 1f, 0.45f))
        val lying = Pose(
            pelvis = Vec3(20f, benchH + 11f, 0f), lean = -90f, lumbar = -14f, thoracic = -4f, neck = 6f,
            scapula = Vec3(-2f, -1f, 0f), legR = feet, legL = feet, armR = hands, armL = hands,
        )
        val sk = solve(lying, eq)
        val s = midShoulder(sk)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        val top = lying.copy(equipment = mapOf(BAR to Vec3(s.x + 1f, s.y + straightArmDrop(1f, dz), 0f)), effort = 0.3f)
        // Bottom: bar touches the lower chest (sternum), a little towards the feet from the shoulders.
        val touch = sk.waist + sk.chestFrame * Vec3(15.2f, 11.5f, 0f)
        val bottom = lying.copy(equipment = mapOf(BAR to Vec3(touch.x, touch.y + 1.5f, 0f)), effort = 1f)
        val mid = lying.copy(
            equipment = mapOf(BAR to Vec3(lerp(touch.x, s.x, 0.35f), lerp(touch.y, top.equipment.getValue(BAR).y, 0.5f), 0f)),
            effort = 0.8f,
        )
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("top" to top, "mid" to mid, "bottom" to bottom),
            sequence = lowerFirst("top", "bottom", Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1f, hold = 0.6f)), viaDown = listOf("mid")),
            staticPose = "bottom",
            camera = Camera(yaw = -34f, pitch = 22f),
            equipment = eq,
            primary = setOf(CHEST),
            secondary = setOf(FRONT_DELTS, TRICEPS),
        )
    }

    // ------------------------------------------------------------------ overhead press (vertical push, standing)

    private fun overheadPress(req: PatternRequest): MotionSpec {
        val p = req.params
        val grip = p.f("gripWidth", 26f)
        val stance = p.f("stanceWidth", 14f)
        val feet = LimbPose.foot(0f, stance, 8f)
        val eq = listOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Keyed(Vec3(10f, 150f, 0f))))
        fun hands(elbow: Vec3) = LimbPose.hand(Vec3(0f, 0f, grip), TargetSpace.EQUIPMENT, BAR, elbow = elbow)
        val pelvisX = 2f
        val y = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, pelvisX, 3f)
        val base = Pose(pelvis = Vec3(pelvisX, y, 0f), legR = feet, legL = feet)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        val rackPose = base.copy(lean = -3f, neck = 0f, armR = hands(Vec3(1f, -0.7f, 0.2f)), armL = hands(Vec3(1f, -0.7f, 0.2f)))
        val rs = midShoulder(solve(rackPose, eq))
        val rack = rackPose.copy(equipment = mapOf(BAR to Vec3(rs.x + 9.5f, rs.y + 12f, 0f)), effort = 0.4f)
        val midPose = base.copy(lean = -6f, neck = -16f, armR = hands(Vec3(0.5f, -1f, 0.6f)), armL = hands(Vec3(0.5f, -1f, 0.6f)))
        val ms = midShoulder(solve(midPose, eq))
        val mid = midPose.copy(equipment = mapOf(BAR to Vec3(ms.x + 9.5f, ms.y + 33f, 0f)), effort = 1f)
        val topPose = base.copy(lean = -1f, neck = 4f, scapula = Vec3(0f, 2f, 0f), armR = hands(Vec3(0f, -0.3f, 1f)), armL = hands(Vec3(0f, -0.3f, 1f)))
        val ts = midShoulder(solve(topPose, eq))
        val top = topPose.copy(equipment = mapOf(BAR to Vec3(ts.x + 1f, ts.y + straightArmDrop(1f, dz), 0f)), effort = 0.6f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("rack" to rack, "mid" to mid, "top" to top),
            sequence = liftFirst("rack", "top", Tempo.from(p, Tempo(ecc = 1.8f, pause = 0.4f, con = 1.2f, hold = 0.45f)), viaUp = listOf("mid")),
            staticPose = "mid",
            camera = Camera(yaw = 28f, pitch = 6f),
            equipment = eq,
            primary = setOf(FRONT_DELTS, SIDE_DELTS),
            secondary = setOf(TRICEPS, TRAPS),
        )
    }

    // ------------------------------------------------------------------ bent-over row (horizontal pull)

    private fun bentRow(req: PatternRequest): MotionSpec {
        val p = req.params
        val stance = p.f("stanceWidth", 15f)
        val grip = p.f("gripWidth", 28f)
        val lean = p.f("lean", 58f)
        val feet = LimbPose.foot(0f, stance, 10f, knee = Vec3(1f, 0f, 0.15f))
        val eq = listOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Keyed(Vec3(MIDFOOT, 40f, 0f))))
        val hands = LimbPose.hand(Vec3(0f, 0f, grip), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-1f, -0.1f, 0.3f))
        var hold = Pose(pelvis = Vec3(-25f, 80f, 0f), lean = lean, neck = -18f, legR = feet, legL = feet, armR = hands, armL = hands)
        // Shoulders over the bar, bar over midfoot; knees soft.
        repeat(3) {
            val s = midShoulder(solve(hold, eq))
            val x = hold.pelvis.x + (MIDFOOT - s.x)
            hold = hold.copy(pelvis = Vec3(x, hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, x, p.f("kneeBend", 24f)), 0f))
        }
        val sk = solve(hold, eq)
        val s = midShoulder(sk)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        val bottom = hold.copy(equipment = mapOf(BAR to Vec3(MIDFOOT, s.y - straightArmDrop(MIDFOOT - s.x, dz), 0f)), effort = 0.3f)
        // Top: the bar meets the torso where a vertical line over midfoot crosses its front (lower ribs).
        var lo = -6f; var hi = 26f
        fun frontAt(t: Float): Vec3 = if (t >= 0f) sk.waist + sk.chestFrame * Vec3(13.3f, t, 0f) else sk.pelvis + sk.lumbarFrame * Vec3(12.5f, Body.LUMBAR + t, 0f)
        repeat(30) {
            val mid = (lo + hi) / 2f
            if (frontAt(mid).x < MIDFOOT) lo = mid else hi = mid
        }
        val contact = frontAt(lo)
        val top = hold.copy(equipment = mapOf(BAR to Vec3(MIDFOOT, contact.y - 2.2f, 0f)), effort = 1f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("bottom" to bottom, "top" to top),
            sequence = liftFirst("bottom", "top", Tempo.from(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 0.9f, hold = 0.45f))),
            staticPose = "top",
            camera = Camera(yaw = 36f, pitch = 8f),
            equipment = eq,
            primary = setOf(LATS, MID_BACK),
            secondary = setOf(REAR_DELTS, BICEPS, TRAPS, LOWER_BACK),
        )
    }

    // ------------------------------------------------------------------ pull-up (vertical pull, hanging)

    private fun pullUp(req: PatternRequest): MotionSpec {
        val p = req.params
        val barH = p.f("barHeight", 232f)
        val grip = p.f("gripWidth", 36f)
        val eq = listOf(EquipmentItem("pullup", EquipmentKind.PULLUP_BAR, Mount.Fixed(Vec3.ZERO), size = barH, length = 124f))
        val hands = LimbPose.hand(Vec3(0f, barH, grip), elbow = Vec3(0.25f, -1f, 0.9f))
        val legs = LimbPose(ik = false, flex = 14f, abd = -1f, bend = 28f, endPitch = 48f)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        fun hang(lean: Float, neck: Float, scap: Vec3, shoulder: Vec3, effort: Float): Pose {
            val proto = Pose(pelvis = Vec3.ZERO, lean = lean, neck = neck, scapula = scap, armR = hands, armL = hands, legR = legs, legL = legs, effort = effort)
            return proto.shift(shoulder - midShoulder(solve(proto, eq)))
        }
        val bottom = hang(-5f, 0f, Vec3(0f, 3f, 0f), Vec3(-3f, barH - straightArmDrop(3f, dz, slack = 1.2f), 0f), 0.25f)
        val top = hang(-16f, -10f, Vec3(-1.5f, -2f, 0f), Vec3(-10f, barH - 16f, 0f), 1f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("bottom" to bottom, "top" to top),
            sequence = liftFirst("bottom", "top", Tempo.from(p, Tempo(ecc = 1.8f, pause = 0.5f, con = 1.1f, hold = 0.35f))),
            staticPose = "top",
            camera = Camera(yaw = 26f, pitch = 4f),
            equipment = eq,
            primary = setOf(LATS),
            secondary = setOf(BICEPS, MID_BACK, REAR_DELTS, FOREARMS),
        )
    }

    // ------------------------------------------------------------------ plank (core anti-extension, prone hold)

    private fun plank(req: PatternRequest): MotionSpec {
        val p = req.params
        val footPitch = p.f("footPitch", 72f)
        val eq = listOf(EquipmentItem("mat", EquipmentKind.MAT, Mount.Fixed(Vec3(-50f, 0f, 0f)), length = 200f))
        val shoulder = Vec3(0f, 4.5f + Body.UPPER_ARM + 1f, 0f)
        val hands = LimbPose.hand(Vec3(30f, 4f, 8f), elbow = Vec3(1f, -0.9f, 0.15f))
        // Ankle height when standing on the toes at this pitch.
        val ff = Mat3.rotZ(-footPitch)
        val ankleY = -minOf((ff * Body.HEEL).y, (ff * Body.BALL).y, (ff * Body.TOE).y)
        val length = Body.LUMBAR + Body.THORACIC + Body.LEG_REACH
        val slope = Math.toDegrees(kotlin.math.atan2((shoulder.y - ankleY).toDouble(), length.toDouble())).toFloat()
        fun pose(rise: Float, effort: Float): Pose {
            val proto = Pose(pelvis = Vec3.ZERO, lean = 90f - slope - rise * 0.3f, neck = -6f, scapula = Vec3(1.5f, 0f, 0f), armR = hands, armL = hands, effort = effort)
            var q = proto.shift(shoulder - midShoulder(solve(proto, eq)))
            val sk = solve(q, eq)
            val hipY = sk.pelvis.y
            val dz = 10f - Body.HIP_HALF
            val reach = legReach(2f)
            val ankleX = sk.pelvis.x - sqrt((reach * reach - (hipY - ankleY) * (hipY - ankleY) - dz * dz).coerceAtLeast(1f))
            val foot = LimbPose.foot(ankleX, 10f, 0f, pitch = footPitch, knee = Vec3(0f, -1f, 0f))
            q = q.legs(foot)
            return q
        }
        val a = pose(0f, 0.6f)
        val b = pose(1f, 1f).copy(legR = a.legR, legL = a.legL)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("hold" to a, "brace" to b),
            sequence = listOf(Step("hold", 0.6f), Step("brace", 1.4f), Step("brace", 0.6f), Step("hold", 1.4f)),
            staticPose = "hold",
            camera = Camera(yaw = 20f, pitch = 10f),
            equipment = eq,
            primary = setOf(ABS),
            secondary = setOf(OBLIQUES, FRONT_DELTS, GLUTES, QUADS),
        )
    }

    // ------------------------------------------------------------------ curl (isolation, elbow flexion)

    private fun curl(req: PatternRequest): MotionSpec {
        val p = req.params
        val stance = p.f("stanceWidth", 13f)
        val pron = when (p.s("gripType", "supinated")) {
            "neutral" -> 90f
            "pronated" -> 180f
            else -> 0f
        }
        val implement = req.implement ?: Implement.DUMBBELL
        val eq = if (implement == Implement.DUMBBELL) {
            listOf(
                EquipmentItem("db_r", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_R)),
                EquipmentItem("db_l", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_L)),
            )
        } else {
            emptyList()
        }
        val feet = LimbPose.foot(0f, stance, 8f)
        val y = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, 1f, 4f)
        val base = Pose(pelvis = Vec3(1f, y, 0f), lean = 1f, legR = feet, legL = feet)
        val down = LimbPose.armFk(flex = 2f, abd = 9f, bend = 6f, pronation = pron)
        val up = LimbPose.armFk(flex = p.f("elbowForward", 14f), abd = 7f, bend = p.f("topBend", 136f), pronation = pron)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("bottom" to base.arms(down).copy(effort = 0.3f), "top" to base.arms(up).copy(effort = 1f)),
            sequence = liftFirst("bottom", "top", Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1f, hold = 0.4f))),
            staticPose = "top",
            camera = Camera(yaw = 34f, pitch = 6f),
            equipment = eq,
            primary = setOf(BICEPS),
            secondary = setOf(FOREARMS, FRONT_DELTS),
        )
    }

    // ------------------------------------------------------------------ cable fly (chest fly, standing, front view)

    private fun cableFly(req: PatternRequest): MotionSpec {
        val p = req.params
        val pulleyH = p.f("pulleyHeight", 188f)
        val bend = p.f("elbowBend", 24f)
        val eq = listOf(
            EquipmentItem("stack_r", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(-18f, 0f, 100f), yaw = -90f), size = pulleyH),
            EquipmentItem("stack_l", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(-18f, 0f, -100f), yaw = 90f), size = pulleyH),
            EquipmentItem("h_r", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_R), link = "stack_r"),
            EquipmentItem("h_l", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_L), link = "stack_l"),
        )
        val standY = minOf(hipHeightOver(22f, Body.ANKLE_HEIGHT, 13f, 0f, 8f), hipHeightOver(-24f, 11f, 13f, 0f, 8f))
        val base = Pose(
            pelvis = Vec3(0f, standY, 0f), lean = p.f("lean", 14f), neck = -6f,
            legR = LimbPose.foot(22f, 13f, 6f), legL = LimbPose.foot(-24f, 13f, 10f, pitch = 18f),
        )
        val sk = solve(base, eq)
        val sh = sk.shoulders[0]
        // Hands move on a sphere around the shoulder (constant elbow bend), from wide and back to together in front.
        val reach = run {
            val a = Body.UPPER_ARM; val b = Body.FOREARM + Body.GRIP
            sqrt(a * a + b * b + 2f * a * b * cos(bend.toRad()))
        }
        val open = Vec3(-0.12f, 0.22f, 1f).normalized()
        val closed = (Vec3(sh.x + 44f, sh.y - 30f, 6f) - sh).normalized()
        fun slerp(t: Float): Vec3 {
            val dot = (open dot closed).coerceIn(-1f, 1f)
            val om = kotlin.math.acos(dot)
            val so = kotlin.math.sin(om)
            return (open * (kotlin.math.sin((1f - t) * om) / so) + closed * (kotlin.math.sin(t * om) / so)).normalized()
        }
        val elbow = Vec3(-0.55f, 0.35f, 0.8f)
        fun at(t: Float, effort: Float): Pose {
            val h = sh + slerp(t) * reach
            // Lateral z for the authored (mirrored) target.
            val arm = LimbPose.hand(Vec3(h.x, h.y, h.z), elbow = elbow)
            return base.arms(arm).copy(effort = effort)
        }
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("open" to at(0f, 0.3f), "a1" to at(0.34f, 0.6f), "a2" to at(0.67f, 0.9f), "closed" to at(1f, 1f)),
            sequence = liftFirst("open", "closed", Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1.1f, hold = 0.5f)), viaUp = listOf("a1", "a2")),
            staticPose = "a2",
            camera = Camera(yaw = 62f, pitch = 7f),
            equipment = eq,
            primary = setOf(CHEST),
            secondary = setOf(FRONT_DELTS, BICEPS),
        )
    }

    // ------------------------------------------------------------------ burpee (plyometric)

    private fun burpee(req: PatternRequest): MotionSpec {
        val p = req.params
        val width = 12f
        val standFoot = LimbPose.foot(0f, width, 8f)
        val standY = hipHeightOver(0f, Body.ANKLE_HEIGHT, width, -1f, 5f)
        val hang = LimbPose.armFk(flex = 4f, abd = 8f, bend = 10f)
        val stand = Pose(pelvis = Vec3(-1f, standY, 0f), lean = 2f, legR = standFoot, legL = standFoot, armR = hang, armL = hang, effort = 0.2f)
        val handsDown = LimbPose.hand(Vec3(34f, 4.5f, 17f), elbow = Vec3(-1f, 0f, 0.3f))
        val crouchFoot = LimbPose.foot(0f, width + 3f, 15f, pitch = 26f, knee = Vec3(1f, 0f, 0.3f))
        // Shoulders stay over the hands from the crouch through the plank, so the planted hands stay reachable.
        val shoulder = Vec3(34f, 4.5f + straightArmDrop(0f, 17f - Body.SHOULDER_IN_CHEST.z, slack = 1.5f), 0f)
        fun overHands(proto: Pose) = proto.shift(shoulder - midShoulder(solve(proto, emptyList())))
        val crouch = overHands(Pose(pelvis = Vec3.ZERO, lean = 58f, neck = -22f, legR = crouchFoot, legL = crouchFoot, armR = handsDown, armL = handsDown, effort = 0.6f))
        // High plank: body straight, on the toes.
        val pitch = 68f
        val ff = Mat3.rotZ(-pitch)
        val ankleY = -minOf((ff * Body.HEEL).y, (ff * Body.BALL).y, (ff * Body.TOE).y)
        val length = Body.LUMBAR + Body.THORACIC + Body.LEG_REACH
        val slope = Math.toDegrees(kotlin.math.atan2((shoulder.y - ankleY).toDouble(), length.toDouble())).toFloat()
        var plank = overHands(Pose(pelvis = Vec3.ZERO, lean = 90f - slope, neck = -8f, armR = handsDown, armL = handsDown, effort = 1f))
        val psk = solve(plank, emptyList())
        val reach = legReach(3f)
        val ankleX = psk.pelvis.x - sqrt((reach * reach - (psk.pelvis.y - ankleY) * (psk.pelvis.y - ankleY)).coerceAtLeast(1f))
        val plankFoot = LimbPose.foot(ankleX, width, 0f, pitch = pitch, knee = Vec3(0f, -1f, 0f))
        plank = plank.legs(plankFoot)
        // Mid-jump between crouch and plank: hips high, feet off the floor.
        val kickFoot = LimbPose(target = Vec3(lerp(0f, ankleX, 0.62f), 30f, width), pole = Vec3(-0.2f, -1f, 0.1f), endPitch = 58f, endYaw = 6f)
        val kick = overHands(Pose(pelvis = Vec3.ZERO, lean = lerp(58f, 90f - slope, 0.5f) + 4f, neck = -14f, legR = kickFoot, legL = kickFoot, armR = handsDown, armL = handsDown, effort = 0.8f))
        val reachUp = LimbPose.armFk(flex = 95f, abd = 12f, bend = 12f)
        val rise = Pose(pelvis = Vec3(-4f, standY - 18f, 0f), lean = 24f, neck = -8f, legR = standFoot, legL = standFoot, armR = reachUp, armL = reachUp, effort = 0.8f)
        val up = LimbPose.armFk(flex = 168f, abd = 16f, bend = 8f)
        val jumpFoot = LimbPose(target = Vec3(2f, -78f, width), space = TargetSpace.PELVIS, pole = Vec3(1f, 0f, 0.1f), endPitch = 45f, endYaw = 8f)
        val jump = Pose(pelvis = Vec3(1f, standY + 22f, 0f), lean = -2f, neck = -4f, legR = jumpFoot, legL = jumpFoot, armR = up, armL = up, effort = 0.9f)
        val land = stand.copy(pelvis = Vec3(-3f, standY - 8f, 0f), lean = 10f, armR = LimbPose.armFk(flex = 62f, abd = 12f, bend = 30f), armL = LimbPose.armFk(flex = 62f, abd = 12f, bend = 30f), effort = 0.4f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("stand" to stand, "crouch" to crouch, "kick" to kick, "plank" to plank, "rise" to rise, "jump" to jump, "land" to land),
            sequence = listOf(
                Step("stand", 0.35f),
                Step("crouch", 0.55f),
                Step("plank", 0.5f, Easing.IN_OUT, listOf("kick")),
                Step("plank", 0.22f),
                Step("crouch", 0.5f, Easing.IN_OUT, listOf("kick")),
                Step("jump", 0.68f, Easing.IN_OUT, listOf("rise")),
                Step("land", 0.45f, Easing.IN_OUT),
                Step("stand", 0.35f),
            ),
            staticPose = "plank",
            camera = Camera(yaw = 20f, pitch = 8f),
            equipment = emptyList(),
            primary = setOf(QUADS, GLUTES, CHEST),
            secondary = setOf(FRONT_DELTS, TRICEPS, ABS, CALVES),
        )
    }
}
