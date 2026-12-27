package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.MuscleRegion.ABS
import com.fitviet.app.domain.MuscleRegion.CALVES
import com.fitviet.app.domain.MuscleRegion.CHEST
import com.fitviet.app.domain.MuscleRegion.FRONT_DELTS
import com.fitviet.app.domain.MuscleRegion.GLUTES
import com.fitviet.app.domain.MuscleRegion.HAMSTRINGS
import com.fitviet.app.domain.MuscleRegion.LATS
import com.fitviet.app.domain.MuscleRegion.QUADS
import com.fitviet.app.domain.MuscleRegion.SIDE_DELTS
import com.fitviet.app.domain.MuscleRegion.TRICEPS
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Conditioning and power patterns: plyometrics, olympic lifts (OlympicLifts, PatternsOlympic.kt), cardio.
 *
 * Templates for: PLYOMETRIC, OLYMPIC, CARDIO. Each `build` turns a [PatternRequest] into a [MotionSpec]; `variantOf`
 * picks the template variant for a catalog row (keyword rules on its catalogKey / familyKey), used by
 * [MotionDerivation] when the row has no explicit spec. Shared geometry helpers: TemplateKit.kt.
 *
 * Rhythmic moves (gaits, jacks, rope work, pedalling, rowing, swimming) are written as a continuous
 * function of the cycle phase and sampled into evenly spaced keyframes ([cyclic]); feet are free IK
 * targets with an explicit height, so a foot can be on the floor, on a belt or in the air without a
 * change of driver kind. Jumps and throws are short keyframe sequences.
 */
internal object ConditioningPatterns {

    fun build(req: PatternRequest): MotionSpec {
        val v = req.variant ?: unsupported(req)
        return when (req.pattern) {
            MovementPattern.OLYMPIC -> OlympicLifts.build(req)
            MovementPattern.CARDIO -> cardio(req, v)
            MovementPattern.PLYOMETRIC -> plyo(req, v)
            else -> unsupported(req)
        }
    }

    fun variantOf(row: MotionRow): String? = when (row.pattern) {
        "OLYMPIC" -> OlympicLifts.variantOf(row)
        "CARDIO" -> cardioVariant(row)
        "PLYOMETRIC" -> plyoVariant(row)
        else -> null
    }

    /** Rules on the row's own key first, then on its family base's key. */
    private fun byKey(row: MotionRow, rules: (String) -> String?): String? = rules(row.key) ?: row.familyKey?.takeIf { it != row.key }?.let(rules)

    private fun cardioVariant(row: MotionRow): String? = byKey(row) { k -> cardioRule(k) }

    private fun plyoVariant(row: MotionRow): String? = byKey(row) { k -> plyoRule(k) }

    private fun cardioRule(key: String): String? {
        fun named(vararg w: String) = w.any { key.contains(it) }
        return when {
            key == "burpee" -> "burpee"
            named("swimming-freestyle") -> "swim_freestyle"
            named("swimming-breaststroke") -> "swim_breaststroke"
            named("swimming-butterfly") -> "swim_butterfly"
            named("swimming-backstroke") -> "swim_backstroke"
            named("fan-air-bike") -> "air_bike"
            named("bicycling", "cycling", "recumbent-bike") -> "bike"
            named("rowing") -> "row"
            named("battle-rope-double-wave") -> "rope_double"
            named("battle-rope-slam") -> "rope_slam"
            named("battle-rope") -> "rope_waves"
            named("butt-kicks") -> "butt_kicks"
            named("high-knees") -> "high_knees"
            named("carioca") -> "carioca"
            named("double-under") -> "jump_rope_double"
            named("boxer-skip") -> "jump_rope_boxer"
            named("rope-jumping") -> "jump_rope"
            named("elliptical") -> "elliptical"
            named("fast-feet") -> "fast_feet"
            named("hill-sprints") -> "hill_sprint"
            named("shuttle-run") -> "shuttle_run"
            named("sprints") -> "sprint"
            named("stair-running") -> "stair_run"
            named("stairmaster", "step-mill") -> "stepper"
            named("jumping-jack") -> "jumping_jack"
            named("lateral-shuffle") -> "lateral_shuffle"
            named("shadow-boxing") -> "shadow_boxing"
            named("ski-erg") -> "ski_erg"
            named("sprawl") -> "sprawl"
            named("squat-thrust") -> "squat_thrust"
            named("rucking") -> "ruck"
            named("trail-running") -> "run"
            named("walk") -> "walk"
            named("run") -> "run"
            else -> null
        }
    }

    private fun plyoRule(key: String): String? {
        fun named(vararg w: String) = w.any { key.contains(it) }
        return when {
            named("rotational-slam") -> "mb_rotational_slam"
            named("medicine-ball-slam", "ball-slam") -> "mb_slam"
            named("backward-overhead-throw") -> "mb_backward_throw"
            named("overhead-throw") -> "mb_overhead_throw"
            named("chest-pass", "chest-throw") -> "mb_chest_pass"
            named("jumping-lunge", "split-jump") -> "jump_lunge"
            named("depth-push-up") -> "depth_pushup"
            named("clock-push-up") -> "clock_pushup"
            named("plyo-push-up", "plyometric-push-up") -> "plyo_pushup"
            named("seated-box-jump") -> "seated_box_jump"
            named("lateral-box-jump") -> "lateral_box_jump"
            named("depth-jump") -> "depth_jump"
            named("box-jump") -> "box_jump"
            named("box-push-off") -> "box_push_off"
            named("lateral-box-shuffle") -> "lateral_box_shuffle"
            named("jump-squat") -> "jump_squat"
            named("bench-jump-over") -> "bench_jump_over"
            named("lateral-broad-jump") -> "lateral_bound"
            named("broad-jump") -> "broad_jump"
            named("fast-skips") -> "skips"
            named("frog-jump") -> "frog_jump"
            named("hurdle-hops") -> "hurdle_hop"
            named("cone-hops", "lateral-hop") -> "lateral_hop"
            named("pogo") -> "pogo"
            named("skater-jump") -> "skater"
            named("star-jump") -> "star_jump"
            named("tuck-jump") -> "tuck_jump"
            else -> null
        }
    }

    // ================================================================== shared helpers

    private val KNEE_FWD = Vec3(1f, 0f, 0.12f)
    private val HANG = LimbPose.armFk(flex = 4f, abd = 8f, bend = 10f)
    private const val TAU = (2.0 * PI).toFloat()
    private val LEGS = listOf(GLUTES, QUADS)

    private fun sm(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    /** Free foot whose lowest point is [y] above the floor at sole [pitch]; x / lateral z in world space. */
    private fun ft(x: Float, z: Float, y: Float = 0f, pitch: Float = 0f, yaw: Float = 8f, knee: Vec3 = KNEE_FWD) =
        LimbPose(target = Vec3(x, y + ankleHeightAt(pitch), z), pole = knee, endPitch = pitch, endYaw = yaw)

    private fun standY(stance: Float, px: Float = 0f, bend: Float = 4f, ankleX: Float = 0f) = hipHeightOver(ankleX, Body.ANKLE_HEIGHT, stance, px, bend)

    private fun Pose.withLimb(limb: Limb, lp: LimbPose): Pose = when (limb) {
        Limb.ARM_R -> copy(armR = lp)
        Limb.ARM_L -> copy(armL = lp)
        Limb.LEG_R -> copy(legR = lp)
        Limb.LEG_L -> copy(legL = lp)
    }

    /** Pulls world-space IK targets that are out of reach back onto the reachable sphere (no reach errors). */
    private fun fit(p: Pose, eq: List<EquipmentItem>): Pose {
        val sk = solve(p, eq)
        var q = p
        for (limb in Limb.entries) {
            val lp = p.limb(limb)
            val st = sk.limb(limb)
            if (!lp.ik || lp.space != TargetSpace.WORLD || lp.grounded || st.reachError < 0.15f) continue
            val max = (if (limb.isArm) Body.ARM_REACH else Body.LEG_REACH) - 0.8f
            val w = st.root + (st.end - st.root).normalized() * max
            q = q.withLimb(limb, lp.copy(target = Vec3(w.x, w.y, w.z * limb.side.sign)))
        }
        return q
    }

    /**
     * Samples [f] (phase 0..1 → pose) into [n] evenly spaced keyframes played linearly in a loop of
     * [cycle] seconds. [still] = the phase of the thumbnail frame.
     */
    private fun cyclic(
        req: PatternRequest, n: Int, cycle: Float, eq: List<EquipmentItem>, camera: Camera, still: Float,
        primary: Set<MuscleRegion>, secondary: Set<MuscleRegion> = emptySet(), f: (Float) -> Pose,
    ): MotionSpec {
        val keys = LinkedHashMap<String, Pose>()
        for (i in 0 until n) keys["k$i"] = fit(f(i / n.toFloat()), eq)
        val dt = cycle / n
        val seq = (1..n).map { Step("k${it % n}", dt, Easing.LINEAR) }
        val st = "k${(still * n).roundToInt() % n}"
        return MotionSpec(req.id, keys, seq, st, camera, eq, primary, secondary)
    }

    /** Keyframe sequence builder for jumps and throws: poses in order, each step's seconds and easing. */
    private class Seq(val eq: List<EquipmentItem>) {
        val keys = LinkedHashMap<String, Pose>()
        val steps = ArrayList<Step>()
        fun key(name: String, p: Pose): String { keys[name] = p; return name }
        fun go(name: String, seconds: Float, easing: Easing = Easing.IN_OUT, via: List<String> = emptyList()) {
            // Ballistic OUT / IN easings peak at 3x the mean speed: too fast for the 60 fps gate on short jump steps.
            val e = if (easing == Easing.LINEAR) Easing.LINEAR else Easing.IN_OUT
            val t = if (easing == Easing.OUT || easing == Easing.IN) seconds * 1.25f else seconds
            steps += Step(name, t, e, via)
        }
        fun spec(req: PatternRequest, still: String, camera: Camera, primary: Set<MuscleRegion>, secondary: Set<MuscleRegion> = emptySet()): MotionSpec {
            val fitted = keys.mapValues { fit(it.value, eq) }
            return MotionSpec(req.id, fitted, steps, still, camera, eq, primary, secondary)
        }
    }

    private fun standing(stance: Float = 11f, x: Float = 0f, z: Float = 0f, bend: Float = 4f, lean: Float = 2f, arms: LimbPose = HANG, pitch: Float = 0f, effort: Float = 0.2f): Pose {
        val y = standY(stance, 0f, bend) + (ankleHeightAt(pitch) - Body.ANKLE_HEIGHT)
        return Pose(pelvis = Vec3(x - 1f, y, z), lean = lean, legR = ft(x, stance + z, pitch = pitch), legL = ft(x, stance - z, pitch = pitch), armR = arms, armL = arms, effort = effort)
    }

    /** Quarter-to-half squat on flat feet at ([x], lateral offset [z]): [drop] cm below standing. */
    private fun crouched(stance: Float, drop: Float, lean: Float, x: Float = 0f, z: Float = 0f, arms: LimbPose = HANG, toeOut: Float = 12f, effort: Float = 0.5f): Pose {
        val knee = Vec3(1f, 0f, tan(toeOut.toRad()) + 0.05f)
        val y = standY(stance, 0f, 4f) - drop
        return Pose(pelvis = Vec3(x - 4f - drop * 0.35f, y, z), lean = lean, neck = -lean * 0.3f,
            legR = ft(x, stance + z, yaw = toeOut, knee = knee), legL = ft(x, stance - z, yaw = toeOut, knee = knee), armR = arms, armL = arms, effort = effort)
    }

    /** In the air: pelvis [rise] above standing, legs hanging with pointed feet (or [legs] override). */
    private fun airborne(stance: Float, rise: Float, x: Float = 0f, z: Float = 0f, arms: LimbPose = LimbPose.armFk(150f, 14f, 10f), lean: Float = -2f, effort: Float = 0.9f): Pose {
        val y = standY(stance, 0f, 4f) + rise
        return Pose(pelvis = Vec3(x, y, z), lean = lean, legR = ft(x + 2f, stance + z, rise, pitch = 40f), legL = ft(x + 2f, stance - z, rise, pitch = 40f), armR = arms, armL = arms, effort = effort)
    }

    // ================================================================== cardio

    private fun cardio(req: PatternRequest, v: String): MotionSpec = when (v) {
        "burpee" -> burpee(req, "burpee")
        "squat_thrust" -> burpee(req, "squat_thrust")
        "sprawl" -> burpee(req, "sprawl")
        "walk", "ruck" -> gait(req, if (req.has(Implement.TREADMILL)) WALK.copy(slope = if (req.id.contains("incline")) 8f else 0f) else WALK, v == "ruck")
        "run" -> gait(req, RUN)
        "sprint" -> gait(req, SPRINT)
        "hill_sprint" -> gait(req, SPRINT.copy(lean = 20f, cycle = 0.62f))
        "stair_run" -> gait(req, RUN.copy(stride = 12f, knee = 30f, lean = 16f, lift = 18f, kick = 4f, cycle = 0.6f))
        "high_knees" -> gait(req, HIGH_KNEES)
        "butt_kicks" -> gait(req, BUTT_KICKS)
        "fast_feet" -> gait(req, FAST_FEET, double = true)
        "stepper" -> gait(req, STEPPER)
        "shuttle_run" -> shuttle(req)
        "elliptical" -> elliptical(req)
        "bike" -> bike(req, false)
        "air_bike" -> bike(req, true)
        "row" -> row(req)
        "ski_erg" -> skiErg(req)
        "jumping_jack" -> jumpingJack(req, star = false)
        "carioca" -> carioca(req)
        "lateral_shuffle" -> lateralShuffle(req)
        "jump_rope" -> jumpRope(req, 1)
        "jump_rope_double" -> jumpRope(req, 2)
        "jump_rope_boxer" -> jumpRope(req, 0)
        "rope_waves" -> battleRope(req, 0)
        "rope_double" -> battleRope(req, 1)
        "rope_slam" -> battleRope(req, 2)
        "shadow_boxing" -> shadowBoxing(req)
        "swim_freestyle" -> swim(req, 0)
        "swim_breaststroke" -> swim(req, 1)
        "swim_butterfly" -> swim(req, 2)
        "swim_backstroke" -> swim(req, 3)
        else -> unsupported(req)
    }

    // ---------------------------------------------------------------- gaits

    /**
     * One gait, two strides per cycle. [stride] = half the fore-aft foot travel, [duty] = stance fraction
     * of a stride, [lift] / [knee] / [kick] = swing height, knee drive (foot forward and up), heel kick
     * (foot back and up); [midBend] = stance knee bend at midstance; [flight] = pelvis rise between
     * stances; [crouch] lowers the whole gait. In place: the feet move under a still pelvis (treadmill).
     */
    private data class Gait(
        val stride: Float, val duty: Float, val lift: Float, val knee: Float = 0f, val kick: Float = 0f,
        val midBend: Float = 8f, val flight: Float = 0f, val lean: Float = 3f, val arm: Float = 20f, val armBend: Float = 15f,
        val width: Float = 9f, val slope: Float = 0f, val crouch: Float = 0f, val toePitch: Float = 25f, val swingPitch: Float = 10f,
        val cycle: Float = 1.1f, val handsOnRails: Boolean = false,
    )

    private val WALK = Gait(stride = 24f, duty = 0.6f, lift = 7f, midBend = 6f, arm = 20f, armBend = 18f, cycle = 1.15f)
    private val RUN = Gait(stride = 30f, duty = 0.38f, lift = 16f, knee = 8f, kick = 16f, midBend = 32f, flight = 5f, lean = 7f, arm = 38f, armBend = 88f, toePitch = 30f, swingPitch = 25f, cycle = 0.72f)
    private val SPRINT = Gait(stride = 36f, duty = 0.3f, lift = 14f, knee = 20f, kick = 16f, midBend = 30f, flight = 7f, lean = 12f, arm = 55f, armBend = 88f, toePitch = 35f, swingPitch = 30f, cycle = 0.6f)
    private val HIGH_KNEES = Gait(stride = 3f, duty = 0.36f, lift = 8f, knee = 42f, midBend = 12f, flight = 4f, lean = 2f, arm = 42f, armBend = 88f, toePitch = 30f, swingPitch = 30f, cycle = 0.62f)
    private val BUTT_KICKS = Gait(stride = 3f, duty = 0.36f, lift = 4f, kick = 50f, midBend = 12f, flight = 4f, lean = 4f, arm = 30f, armBend = 88f, toePitch = 30f, swingPitch = 50f, cycle = 0.62f)
    private val FAST_FEET = Gait(stride = 3f, duty = 0.5f, lift = 6f, midBend = 30f, crouch = 10f, lean = 20f, arm = 12f, armBend = 80f, width = 15f, toePitch = 22f, cycle = 0.36f)
    private val STEPPER = Gait(stride = 6f, duty = 0.55f, lift = 22f, knee = 8f, midBend = 10f, lean = 12f, toePitch = 10f, cycle = 1.4f, handsOnRails = true)

    private fun legAt(g: Gait, u: Float): Triple<Float, Float, Float> {
        val a = g.stride
        return if (u < g.duty) {
            val s = u / g.duty
            Triple(a * (1f - 2f * s), 0f, g.toePitch * sm((s - 0.62f) / 0.38f))
        } else {
            val s = (u - g.duty) / (1f - g.duty)
            val b = sin(PI.toFloat() * s)
            val x = -a + 2f * a * sm(s) + g.knee * 0.5f * b - g.kick * 0.35f * b
            val y = g.lift * b + g.knee * b * b + g.kick * b
            Triple(x, y, lerp(g.toePitch, 0f, sm(s)) + g.swingPitch * b)
        }
    }

    private fun gaitPose(g: Gait, phase: Float): Pose {
        val hMid = standY(g.width, 0f, g.midBend) - g.crouch
        val hExt = standY(g.width, 0f, 6f, ankleX = g.stride) - g.crouch
        val m = (1f + cos(TAU * (2f * phase - g.duty / 2f))) / 2f
        val extra = if (g.flight > 0f) g.flight else hExt - hMid
        val y = hMid + extra * (1f - m)
        val slope = tan(g.slope.toRad())
        fun leg(u: Float, side: Float): LimbPose {
            val (x, fy, pitch) = legAt(g, ((u % 1f) + 1f) % 1f)
            return ft(x, g.width, fy + x * slope, pitch, yaw = 6f)
        }
        val armR: LimbPose
        val armL: LimbPose
        if (g.handsOnRails) {
            armR = LimbPose.hand(Vec3(40f, 99f, 30f), elbow = Vec3(-1f, -0.4f, 0.5f))
            armL = armR
        } else {
            val c = cos(TAU * phase)
            armR = LimbPose.armFk(flex = -g.arm * c + g.arm * 0.25f, abd = 9f, bend = g.armBend)
            armL = LimbPose.armFk(flex = g.arm * c + g.arm * 0.25f, abd = 9f, bend = g.armBend)
        }
        return Pose(
            pelvis = Vec3(-2f - g.lean * 0.3f, y + g.slope * 0.4f, 0f), lean = g.lean + g.slope * 0.6f, neck = -g.lean * 0.5f,
            legR = leg(phase, 1f), legL = leg(phase + 0.5f, -1f), armR = armR, armL = armL,
            effort = 0.5f + 0.4f * m,
        )
    }

    private fun gait(req: PatternRequest, g: Gait, ruck: Boolean = false, double: Boolean = false): MotionSpec {
        val eq = ArrayList<EquipmentItem>()
        if (req.has(Implement.TREADMILL)) eq += EquipmentItem("treadmill", EquipmentKind.TREADMILL, Mount.Fixed(Vec3(4f, 0f, 0f)), angle = g.slope)
        if (g.handsOnRails) eq += EquipmentItem("frame", EquipmentKind.TREADMILL, Mount.Fixed(Vec3(4f, 0f, 0f)))
        if (ruck) eq += EquipmentItem("pack", EquipmentKind.SANDBAG, Mount.Anchored(BodyAnchor.UPPER_BACK, Vec3(-6f, -14f, 0f)))
        val k = if (double) 2f else 1f
        val spec = cyclic(req, if (double) 24 else 16, g.cycle * k, eq, Camera(yaw = 18f, pitch = 6f), still = (g.duty * 0.5f + 0.5f) / k, primary = setOf(QUADS, HAMSTRINGS, GLUTES, CALVES)) { gaitPose(g, (it * k) % 1f) }
        return spec
    }

    private fun shuttle(req: PatternRequest): MotionSpec {
        val g = SPRINT
        val s = Seq(emptyList())
        val n = 12
        for (i in 0 until n) s.key("k$i", gaitPose(g, i / n.toFloat()))
        val plantArm = LimbPose.hand(Vec3(48f, 4f, 16f), elbow = Vec3(-1f, 0f, 0.3f))
        val plant = crouched(16f, 38f, 52f, arms = HANG).copy(legR = ft(40f, 14f, knee = KNEE_FWD), legL = ft(-34f, 12f, pitch = 50f), armR = plantArm, effort = 1f)
        s.key("plant", plant)
        val dt = g.cycle / n
        for (rep in 0 until 2) for (i in 1..n) s.go("k${i % n}", dt, Easing.LINEAR)
        s.go("plant", 0.42f, Easing.IN_OUT)
        s.go("plant", 0.12f)
        s.go("k0", 0.42f, Easing.IN_OUT)
        return s.spec(req, "plant", Camera(yaw = 18f, pitch = 6f), setOf(QUADS, HAMSTRINGS, GLUTES, CALVES))
    }

    private fun elliptical(req: PatternRequest): MotionSpec {
        val eq = listOf(EquipmentItem("frame", EquipmentKind.TREADMILL, Mount.Fixed(Vec3(4f, 0f, 0f))))
        val y0 = standY(11f, 0f, 14f) + 6f
        return cyclic(req, 16, 1.3f, eq, Camera(yaw = 18f, pitch = 6f), 0.25f, setOf(QUADS, GLUTES), setOf(HAMSTRINGS, CALVES)) { ph ->
            fun foot(u: Float): LimbPose {
                val a = TAU * u
                return ft(20f * cos(a), 11f, 8f + 6f * sin(a), pitch = 10f * sin(a), yaw = 4f)
            }
            fun hand(u: Float) = LimbPose.hand(Vec3(30f - 16f * cos(TAU * u), 112f, 26f), elbow = Vec3(-1f, -0.6f, 0.5f))
            Pose(pelvis = Vec3(-2f, y0 + 1.5f * sin(2f * TAU * ph), 0f), lean = 6f, neck = -3f, legR = foot(ph), legL = foot(ph + 0.5f),
                armR = hand(ph + 0.5f), armL = hand(ph), effort = 0.6f)
        }
    }

    // ---------------------------------------------------------------- machines

    private fun bike(req: PatternRequest, air: Boolean): MotionSpec {
        val bikeAt = Vec3(10f, 0f, 0f)
        val eq = listOf(EquipmentItem("bike", EquipmentKind.STATIONARY_BIKE, Mount.Fixed(bikeAt)))
        val crank = bikeAt + EquipmentDims.BIKE_CRANK
        val saddle = bikeAt + EquipmentDims.BIKE_SADDLE
        val bar = bikeAt + EquipmentDims.BIKE_BAR
        val pelvis = Vec3(saddle.x + 3f, saddle.y - Body.ANCHOR_SEAT.y - 1f, 0f)
        val lean = if (air) 24f else 34f
        return cyclic(req, 16, if (air) 0.9f else 1f, eq, Camera(yaw = 20f, pitch = 6f), 0.15f, setOf(QUADS, GLUTES), setOf(HAMSTRINGS, CALVES)) { ph ->
            fun foot(u: Float, z: Float): LimbPose {
                val a = TAU * u
                val pitch = 8f + 14f * sin(a + 0.6f)
                val pedal = crank + Vec3(EquipmentDims.BIKE_CRANK_R * cos(a), EquipmentDims.BIKE_CRANK_R * sin(a), 0f)
                // Ankle above-behind the pedal (pedal under the ball of the foot).
                val ff = Mat3.rotZ(-pitch)
                val off = ff * Vec3(7f, -Body.ANKLE_HEIGHT, 0f)
                return LimbPose(target = Vec3(pedal.x - off.x, pedal.y - off.y, z), pole = Vec3(1f, 0.2f, 0.08f), endPitch = pitch, endYaw = 2f)
            }
            val arms = if (air) {
                val c = cos(TAU * ph)
                LimbPose.hand(Vec3(bar.x - 6f + 12f * c, bar.y + 2f, 24f), elbow = Vec3(-1f, -0.4f, 0.5f)) to
                    LimbPose.hand(Vec3(bar.x - 6f - 12f * c, bar.y + 2f, 24f), elbow = Vec3(-1f, -0.4f, 0.5f))
            } else {
                val h = LimbPose.hand(Vec3(bar.x - 2f, bar.y + 1f, 20f), elbow = Vec3(-1f, -0.5f, 0.6f))
                h to h
            }
            Pose(pelvis = pelvis, lean = lean, neck = -14f, legR = foot(ph, 13f), legL = foot(ph + 0.5f, 13f), armR = arms.first, armL = arms.second, effort = 0.7f)
        }
    }

    private fun row(req: PatternRequest): MotionSpec {
        val rowerAt = Vec3(40f, 0f, 0f)
        val eq = listOf(EquipmentItem("rower", EquipmentKind.ROWER, Mount.Fixed(rowerAt)))
        val seatY = EquipmentDims.ROWER_SEAT_TOP - Body.ANCHOR_SEAT.y
        val ankle = rowerAt + EquipmentDims.ROWER_FOOT + Vec3(2f, 8f, 0f)
        val chain = rowerAt + EquipmentDims.ROWER_CHAIN
        val foot = LimbPose(target = Vec3(ankle.x, ankle.y, 13f), pole = Vec3(0.3f, 1f, 0.15f), endPitch = -28f, endYaw = 4f)
        fun pose(px: Float, lean: Float, reach: Float, effort: Float): Pose {
            val proto = Pose(pelvis = Vec3(px, seatY, 0f), lean = lean, neck = -lean * 0.3f, legR = foot, legL = foot, effort = effort)
            val sh = midShoulder(solve(proto, eq))
            val dir = (chain + Vec3(0f, 8f, 0f) - sh).normalized()
            val h = sh + dir * reach
            val arm = LimbPose.hand(Vec3(h.x, h.y, 19f), elbow = Vec3(-1f, -0.2f, 0.9f))
            return proto.arms(arm)
        }
        val catchX = ankle.x - 54f
        val finX = ankle.x - 84f
        val s = Seq(eq)
        s.key("catch", pose(catchX, 18f, 57f, 0.6f))
        s.key("legs", pose(lerp(catchX, finX, 0.75f), 14f, 57f, 1f))
        s.key("back", pose(finX, -18f, 56f, 1f))
        s.key("finish", pose(finX, -22f, 26f, 0.9f))
        s.key("away", pose(finX, -18f, 57f, 0.4f))
        s.key("over", pose(finX + 4f, 18f, 57f, 0.3f))
        s.go("legs", 0.35f, Easing.IN)
        s.go("back", 0.3f, Easing.LINEAR)
        s.go("finish", 0.3f, Easing.OUT)
        s.go("away", 0.35f)
        s.go("over", 0.4f)
        s.go("catch", 0.7f)
        return s.spec(req, "back", Camera(yaw = 22f, pitch = 8f), setOf(LATS, QUADS), setOf(GLUTES, HAMSTRINGS, MuscleRegion.MID_BACK, MuscleRegion.BICEPS))
    }

    private fun skiErg(req: PatternRequest): MotionSpec {
        val eq = listOf(
            EquipmentItem("erg", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(58f, 0f, 0f)), size = 205f),
            EquipmentItem("h_r", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_R), link = "erg"),
            EquipmentItem("h_l", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_L), link = "erg"),
        )
        val top = standing(14f, pitch = 18f, arms = LimbPose.hand(Vec3(30f, 196f, 16f), elbow = Vec3(-0.5f, -1f, 0.6f)), lean = -2f, effort = 0.3f)
        val mid = crouched(14f, 10f, 30f, arms = LimbPose.hand(Vec3(34f, 112f, 16f), elbow = Vec3(-1f, -0.4f, 0.6f)), effort = 1f)
        val bottom = crouched(14f, 16f, 48f, arms = LimbPose.hand(Vec3(10f, 62f, 18f), elbow = Vec3(-1f, 0f, 0.4f)), effort = 0.8f)
        val s = Seq(eq)
        s.key("top", top); s.key("mid", mid); s.key("bottom", bottom)
        s.go("top", 0.25f)
        s.go("bottom", 0.55f, Easing.IN_OUT, listOf("mid"))
        s.go("bottom", 0.1f)
        s.go("top", 0.8f, Easing.IN_OUT, listOf("mid"))
        return s.spec(req, "mid", Camera(yaw = 24f, pitch = 6f), setOf(LATS, TRICEPS), setOf(ABS, GLUTES, QUADS))
    }

    // ---------------------------------------------------------------- front-view rhythmic moves

    private fun jumpingJack(req: PatternRequest, star: Boolean): MotionSpec {
        val y0 = standY(9f)
        return cyclic(req, 16, 0.95f, emptyList(), Camera(yaw = 78f, pitch = 6f), 0.5f, setOf(CALVES, SIDE_DELTS), setOf(GLUTES, QUADS, MuscleRegion.ADDUCTORS)) { ph ->
            val open = (1f - cos(TAU * ph)) / 2f
            val hop = 5f * abs(sin(TAU * ph))
            val z = lerp(9f, 30f, open)
            val pitch = 22f * abs(sin(TAU * ph))
            val arm = LimbPose.armFk(flex = 4f - 16f * open, abd = lerp(12f, 160f, open), bend = lerp(10f, 6f, open))
            Pose(pelvis = Vec3(-1f, y0 - 4f * open + hop, 0f), lean = 1f, legR = ft(0f, z, hop, pitch, yaw = 10f + 8f * open), legL = ft(0f, z, hop, pitch, yaw = 10f + 8f * open),
                armR = arm, armL = arm, effort = 0.4f + 0.5f * open)
        }
    }

    private fun carioca(req: PatternRequest): MotionSpec {
        val y0 = standY(14f, 0f, 12f)
        return cyclic(req, 16, 1.2f, emptyList(), Camera(yaw = 60f, pitch = 6f), 0.25f, setOf(GLUTES, MuscleRegion.ADDUCTORS), setOf(OBLIQUESx, QUADS, CALVES)) { ph ->
            // Left foot crosses in front (first half) and behind (second half) of the right foot.
            val a = TAU * ph
            val across = abs(sin(a))
            val front = if (ph < 0.5f) 1f else -1f
            val lz = lerp(-14f, 15f, across)
            val lx = 12f * front * across
            val lift = 9f * abs(sin(2f * a))
            val twist = 22f * front * across
            Pose(pelvis = Vec3(-1f, y0, 2f * across), lean = 6f, twist = twist * 0.6f, yaw = -twist * 0.5f,
                legR = ft(0f, 14f, yaw = 10f), legL = ft(lx, -lz, lift, pitch = 10f * across), armR = LimbPose.armFk(10f, 40f, 30f), armL = LimbPose.armFk(10f, 40f, 30f), effort = 0.6f)
        }
    }

    private val OBLIQUESx = MuscleRegion.OBLIQUES

    private fun lateralShuffle(req: PatternRequest): MotionSpec {
        val y0 = standY(17f, 0f, 4f) - 18f
        val arms = LimbPose.armFk(35f, 18f, 70f)
        return cyclic(req, 24, 2f, emptyList(), Camera(yaw = 74f, pitch = 6f), 0.12f, setOf(GLUTES, QUADS), setOf(MuscleRegion.ADDUCTORS, CALVES)) { ph ->
            val pz = 26f * sin(TAU * ph)
            val dir = cos(TAU * ph)
            val step = sin(4f * TAU * ph)
            val gap = 34f + 9f * step
            val lead = if (dir > 0) 1f else -1f
            val hop = 3f * max(0f, step)
            // World z of each foot; lateral z of the left foot is the negated world z.
            val zr = pz + gap / 2f + lead * 2f
            val zl = pz - gap / 2f + lead * 2f
            Pose(pelvis = Vec3(-8f, y0 + hop, pz), lean = 22f, neck = -10f,
                legR = ft(0f, zr, hop * 0.6f, yaw = 14f, knee = Vec3(1f, 0f, 0.3f)), legL = ft(0f, -zl, hop * 0.6f, yaw = 14f, knee = Vec3(1f, 0f, 0.3f)),
                armR = arms, armL = arms, effort = 0.7f)
        }
    }

    // ---------------------------------------------------------------- rope work

    private fun jumpRope(req: PatternRequest, turns: Int): MotionSpec {
        val eq = listOf(
            EquipmentItem("rope", EquipmentKind.ROPE, Mount.Anchored(BodyAnchor.HAND_R), length = 0.7f, link = "rope_mid,rope_l"),
            EquipmentItem("rope_mid", EquipmentKind.MARKER, Mount.Keyed(Vec3(0f, 190f, 0f))),
            EquipmentItem("rope_l", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_L)),
        )
        val y0 = standY(8f, 0f, 6f)
        val boxer = turns == 0
        val hopH = when (turns) { 2 -> 13f; 0 -> 4f; else -> 6f }
        val ropeTurns = if (turns == 2) 2 else if (boxer) 2 else 1
        return cyclic(req, if (turns == 1) 16 else 24, if (turns == 1) 0.55f else 1f, eq, Camera(yaw = 26f, pitch = 6f), 0.5f, setOf(CALVES), setOf(QUADS, FRONT_DELTS, MuscleRegion.FOREARMS)) { ph ->
            val th = TAU * ph * ropeTurns
            val mid = Vec3(-2f + 84f * sin(th), 96f + 94f * cos(th), 0f)
            fun hop(u: Float) = hopH * max(0f, sin(TAU * u - PI.toFloat() / 2f)).let { it * it }
            val hr: Float
            val hl: Float
            if (boxer) {
                // Skip: one foot at a time takes the hop, the other hovers.
                hr = hop(ph * 2f) * (if (ph < 0.5f) 1f else 0.2f)
                hl = hop(ph * 2f) * (if (ph >= 0.5f) 1f else 0.2f)
            } else {
                hr = hop(ph * (if (turns == 2) 1f else 1f)); hl = hr
            }
            val lifted = if (boxer) 3f else 0f
            val bodyHop = if (boxer) hopH * 0.6f * abs(sin(2f * TAU * ph)) else hr
            val circle = sin(th) * 6f
            val arm = LimbPose.armFk(flex = 12f + circle, abd = 26f, bend = 62f, pronation = 90f)
            Pose(pelvis = Vec3(-1f, y0 + bodyHop, 0f), lean = 3f, neck = -3f,
                legR = ft(1f, 8f, hr + (if (boxer && ph >= 0.5f) lifted else 0f), pitch = 30f), legL = ft(1f, 8f, hl + (if (boxer && ph < 0.5f) lifted else 0f), pitch = 30f),
                armR = arm, armL = arm, equipment = mapOf("rope_mid" to mid), effort = 0.6f)
        }
    }

    private fun battleRope(req: PatternRequest, mode: Int): MotionSpec {
        val eq = ArrayList<EquipmentItem>()
        for (s in listOf("r" to BodyAnchor.HAND_R, "l" to BodyAnchor.HAND_L)) {
            val z = if (s.first == "r") 18f else -18f
            eq += EquipmentItem("rope_${s.first}", EquipmentKind.ROPE, Mount.Anchored(s.second), length = 2.2f, link = "w1_${s.first},w2_${s.first},w3_${s.first},end_${s.first}")
            for (w in 1..3) eq += EquipmentItem("w${w}_${s.first}", EquipmentKind.MARKER, Mount.Keyed(Vec3(40f + w * 70f, 30f, z)))
            eq += EquipmentItem("end_${s.first}", EquipmentKind.MARKER, Mount.Fixed(Vec3(330f, 8f, z * 0.6f)))
        }
        val base = crouched(17f, 20f, 24f, effort = 0.8f)
        val cycle = if (mode == 2) 1.3f else 0.7f
        return cyclic(req, 16, cycle, eq, Camera(yaw = 24f, pitch = 8f), 0.25f, setOf(FRONT_DELTS, MuscleRegion.FOREARMS), setOf(ABS, LATS, GLUTES)) { ph ->
            val a = TAU * ph
            val pr = when (mode) { 0 -> sin(a); else -> sin(a) }
            val pl = when (mode) { 0 -> sin(a + PI.toFloat()); else -> sin(a) }
            val amp = if (mode == 2) 1f else 0.45f
            fun handY(p: Float) = if (mode == 2) 105f + 55f * p else 92f + 22f * p
            val drop = if (mode == 2) 10f * (1f - sin(a)) else 0f
            val markers = HashMap<String, Vec3>()
            for ((side, p) in listOf("r" to pr, "l" to pl)) {
                val z = if (side == "r") 18f else -18f
                for (w in 1..3) {
                    val wave = sin(a - w * 1.6f) * 26f * amp * (1.1f - w * 0.25f)
                    markers["w${w}_$side"] = Vec3(36f + w * 72f, max(4f, 32f + wave - w * 6f), z * (1f - w * 0.12f))
                }
            }
            base.copy(
                pelvis = base.pelvis + Vec3(0f, -drop, 0f), lean = base.lean + drop * 1.5f,
                armR = LimbPose.hand(Vec3(if (mode == 2) 40f else 32f, handY(pr) - drop, 18f), elbow = if (mode == 2) Vec3(0.2f, -0.3f, 1f) else Vec3(-1f, -0.6f, 0.5f)),
                armL = LimbPose.hand(Vec3(if (mode == 2) 40f else 32f, handY(pl) - drop, 18f), elbow = if (mode == 2) Vec3(0.2f, -0.3f, 1f) else Vec3(-1f, -0.6f, 0.5f)),
                equipment = markers,
            )
        }
    }

    private fun shadowBoxing(req: PatternRequest): MotionSpec {
        val y0 = standY(13f, 0f, 14f)
        val guard = LimbPose.armFk(flex = 52f, abd = 14f, bend = 128f, pronation = 90f)
        val punch = LimbPose.armFk(flex = 86f, abd = 6f, bend = 8f, pronation = 170f)
        fun mix(p: Float) = LimbPose.armFk(lerp(guard.flex, punch.flex, p), lerp(guard.abd, punch.abd, p), lerp(guard.bend, punch.bend, p), pronation = lerp(guard.endYaw, punch.endYaw, p))
        return cyclic(req, 24, 1.6f, emptyList(), Camera(yaw = 36f, pitch = 6f), 0.62f, setOf(FRONT_DELTS, MuscleRegion.OBLIQUES), setOf(TRICEPS, CALVES)) { ph ->
            // Jab (left, 0..0.3), cross (right, 0.45..0.8), bounce on the balls of the feet.
            val jab = sin(PI.toFloat() * ((ph - 0.02f) / 0.26f).coerceIn(0f, 1f))
            val cross = sin(PI.toFloat() * ((ph - 0.48f) / 0.3f).coerceIn(0f, 1f))
            val bounce = 2f * abs(sin(2f * TAU * ph))
            Pose(pelvis = Vec3(0f, y0 + bounce, 0f), lean = 6f, yaw = 18f, twist = 22f * cross - 12f * jab, neck = -4f,
                legL = ft(18f, 13f, pitch = 14f, yaw = 18f), legR = ft(-20f, 13f, pitch = 14f + 22f * cross, yaw = 30f),
                armL = mix(jab), armR = mix(cross), effort = 0.4f + 0.6f * max(jab, cross))
        }
    }

    // ---------------------------------------------------------------- swimming (no water drawn)

    /** Sets each FK leg's foot pitch so the ankle sits at [dorsi] degrees (negative = toes pointed) for its solved shank. */
    private fun fixFeet(p: Pose, dorsi: Float): Pose {
        val sk = solve(p, emptyList())
        var q = p
        for (leg in arrayOf(Limb.LEG_R, Limb.LEG_L)) {
            val lp = p.limb(leg)
            if (lp.ik) continue
            val st = sk.limb(leg)
            val shin = (st.mid - st.end).normalized()
            var front = st.bendDir - shin * (st.bendDir dot shin)
            if (front.length < 1e-3f) front = Vec3.Y
            front = front.normalized()
            val a = (90f - dorsi).toRad()
            val fx = shin * cos(a) + front * sin(a)
            q = q.withLimb(leg, lp.copy(endPitch = atan2(-fx.y, fx.x).toDeg(), endYaw = 0f))
        }
        return q
    }

    private fun swim(req: PatternRequest, stroke: Int): MotionSpec {
        val back = stroke == 3
        val y = 42f
        val cycle = when (stroke) { 1 -> 1.6f; 2 -> 1.3f; else -> 1.4f }
        return cyclic(req, 24, cycle, emptyList(), Camera(yaw = 26f, pitch = 16f), 0.3f, setOf(LATS, FRONT_DELTS), setOf(TRICEPS, GLUTES, ABS)) { ph ->
            val a = TAU * ph
            fun crawlArm(u: Float): LimbPose {
                // Pull (0..0.55): reach ahead → hip under the body; recovery: elbow-high sweep forward, out to the side.
                val w = ((u % 1f) + 1f) % 1f
                return if (w < 0.55f) {
                    val s = w / 0.55f
                    LimbPose.armFk(flex = lerp(172f, -8f, s), abd = 8f + 10f * sin(PI.toFloat() * s), bend = 10f + 70f * sin(PI.toFloat() * s), pronation = 180f)
                } else {
                    val s = (w - 0.55f) / 0.45f
                    LimbPose.armFk(flex = lerp(-8f, 172f, s), abd = 8f + (if (back) 14f else 72f) * sin(PI.toFloat() * s), bend = if (back) 8f else 20f + 80f * sin(PI.toFloat() * s), pronation = 180f)
                }
            }
            fun kickLeg(u: Float, amp: Float) = LimbPose(ik = false, flex = amp * sin(TAU * u), abd = 2f, bend = 8f + 10f * max(0f, sin(TAU * u + 1f)), endPitch = 50f)
            val pose = when (stroke) {
                0, 3 -> Pose(
                    pelvis = Vec3(0f, y, 0f), lean = if (back) -90f else 90f, roll = 22f * sin(a), neck = if (back) 6f else -18f,
                    armR = crawlArm(ph), armL = crawlArm(ph + 0.5f),
                    legR = kickLeg(ph * 3f, 16f), legL = kickLeg(ph * 3f + 0.5f, 16f), effort = 0.7f,
                )
                1 -> {
                    // Breaststroke: out-sweep and in-sweep in front of the chest, then glide; frog kick.
                    val pull = sin(PI.toFloat() * (ph / 0.45f).coerceIn(0f, 1f))
                    val kick = sin(PI.toFloat() * ((ph - 0.4f) / 0.4f).coerceIn(0f, 1f))
                    val arm = LimbPose.armFk(flex = lerp(172f, 120f, pull), abd = 50f * pull, bend = 95f * pull, pronation = 180f)
                    val leg = LimbPose(ik = false, flex = 55f * kick, abd = 28f * kick, bend = 110f * kick, endPitch = lerp(50f, -10f, kick))
                    Pose(pelvis = Vec3(0f, y, 0f), lean = 90f - 12f * pull, lumbar = -6f * pull, neck = -18f - 14f * pull, armR = arm, armL = arm, legR = leg, legL = leg, effort = 0.5f + 0.4f * pull)
                }
                else -> {
                    // Butterfly: both arms together, dolphin kick, undulating trunk.
                    val arm = crawlArm(ph)
                    val leg = LimbPose(ik = false, flex = 18f * sin(2f * a), abd = 2f, bend = 14f + 14f * max(0f, sin(2f * a + 1f)), endPitch = 50f)
                    Pose(pelvis = Vec3(0f, y + 3f * sin(2f * a), 0f), lean = 90f + 6f * sin(2f * a), lumbar = -8f * sin(2f * a + 0.8f), neck = -16f,
                        armR = arm, armL = arm, legR = leg, legL = leg, effort = 0.7f)
                }
            }
            val kick = if (stroke == 1) sin(PI.toFloat() * ((ph - 0.4f) / 0.4f).coerceIn(0f, 1f)) else 0f
            fixFeet(pose, lerp(-48f, 4f, kick))
        }
    }

    // ---------------------------------------------------------------- burpee family

    private fun burpee(req: PatternRequest, mode: String): MotionSpec {
        val width = 12f
        val standFoot = LimbPose.foot(0f, width, 8f)
        val standY = hipHeightOver(0f, Body.ANKLE_HEIGHT, width, -1f, 5f)
        val stand = Pose(pelvis = Vec3(-1f, standY, 0f), lean = 2f, legR = standFoot, legL = standFoot, armR = HANG, armL = HANG, effort = 0.2f)
        val handsDown = LimbPose.hand(Vec3(34f, 4.5f, 17f), elbow = Vec3(-1f, 0f, 0.3f))
        val crouchFoot = LimbPose.foot(0f, width + 3f, 15f, pitch = 26f, knee = Vec3(1f, 0f, 0.3f))
        val shoulder = Vec3(34f, 4.5f + straightArmDrop(0f, 17f - Body.SHOULDER_IN_CHEST.z, slack = 1.5f), 0f)
        fun overHands(proto: Pose) = proto.shift(shoulder - midShoulder(solve(proto, emptyList())))
        val crouch = overHands(Pose(pelvis = Vec3.ZERO, lean = 58f, neck = -22f, legR = crouchFoot, legL = crouchFoot, armR = handsDown, armL = handsDown, effort = 0.6f))
        val pitch = 68f
        val ankleY = ankleHeightAt(pitch)
        val length = Body.LUMBAR + Body.THORACIC + Body.LEG_REACH
        val slope = Math.toDegrees(atan2((shoulder.y - ankleY).toDouble(), length.toDouble())).toFloat()
        var plank = overHands(Pose(pelvis = Vec3.ZERO, lean = 90f - slope, neck = -8f, armR = handsDown, armL = handsDown, effort = 1f))
        val psk = solve(plank, emptyList())
        val reach = legReach(3f)
        val ankleX = psk.pelvis.x - sqrt((reach * reach - (psk.pelvis.y - ankleY) * (psk.pelvis.y - ankleY)).coerceAtLeast(1f))
        val plankFoot = LimbPose.foot(ankleX, width, 0f, pitch = pitch, knee = Vec3(0f, -1f, 0f))
        plank = plank.legs(plankFoot)
        val kickFoot = LimbPose(target = Vec3(lerp(0f, ankleX, 0.62f), 30f, width), pole = Vec3(-0.2f, -1f, 0.1f), endPitch = 58f, endYaw = 6f)
        val kick = overHands(Pose(pelvis = Vec3.ZERO, lean = lerp(58f, 90f - slope, 0.5f) + 4f, neck = -14f, legR = kickFoot, legL = kickFoot, armR = handsDown, armL = handsDown, effort = 0.8f))
        val reachUp = LimbPose.armFk(flex = 95f, abd = 12f, bend = 12f)
        val rise = Pose(pelvis = Vec3(-4f, standY - 18f, 0f), lean = 24f, neck = -8f, legR = standFoot, legL = standFoot, armR = reachUp, armL = reachUp, effort = 0.8f)
        val up = LimbPose.armFk(flex = 168f, abd = 16f, bend = 8f)
        val jumpFoot = LimbPose(target = Vec3(2f, -78f, width), space = TargetSpace.PELVIS, pole = Vec3(1f, 0f, 0.1f), endPitch = 45f, endYaw = 8f)
        val jump = Pose(pelvis = Vec3(1f, standY + 22f, 0f), lean = -2f, neck = -4f, legR = jumpFoot, legL = jumpFoot, armR = up, armL = up, effort = 0.9f)
        val land = stand.copy(pelvis = Vec3(-3f, standY - 8f, 0f), lean = 10f, armR = LimbPose.armFk(flex = 62f, abd = 12f, bend = 30f), armL = LimbPose.armFk(flex = 62f, abd = 12f, bend = 30f), effort = 0.4f)
        // Sprawl: hips dropped towards the floor, chest up, legs long and wide.
        val sprawl = overHands(Pose(pelvis = Vec3.ZERO, lean = 90f - slope + 4f, lumbar = -16f, neck = -16f, armR = handsDown, armL = handsDown, effort = 1f)).let { q ->
            val low = q.copy(pelvis = q.pelvis + Vec3(-4f, -14f, 0f), lean = q.lean + 6f, lumbar = -24f, thoracic = -6f)
            val hip = solve(low, emptyList()).pelvis
            val sw = width + 8f
            val dz = sw - Body.HIP_HALF
            val dy = hip.y - ankleHeightAt(60f)
            val r2 = legReach(8f)
            val ax = hip.x - sqrt((r2 * r2 - dy * dy - dz * dz).coerceAtLeast(1f))
            val f = LimbPose.foot(ax, sw, 14f, pitch = 60f, knee = Vec3(0f, -1f, 0f))
            low.copy(legR = f, legL = f)
        }
        val keys = mapOf("stand" to stand, "crouch" to crouch, "kick" to kick, "plank" to plank, "rise" to rise, "jump" to jump, "land" to land, "sprawl" to sprawl)
        val seq = when (mode) {
            "squat_thrust" -> listOf(
                Step("stand", 0.3f), Step("crouch", 0.45f), Step("plank", 0.42f, Easing.IN_OUT, listOf("kick")), Step("plank", 0.15f),
                Step("crouch", 0.42f, Easing.IN_OUT, listOf("kick")), Step("stand", 0.5f, Easing.IN_OUT, listOf("rise")),
            )
            "sprawl" -> listOf(
                Step("stand", 0.3f), Step("crouch", 0.3f), Step("sprawl", 0.32f, Easing.IN_OUT, listOf("kick")), Step("sprawl", 0.2f),
                Step("crouch", 0.36f, Easing.IN_OUT, listOf("kick")), Step("stand", 0.45f, Easing.IN_OUT, listOf("rise")),
            )
            else -> listOf(
                Step("stand", 0.35f), Step("crouch", 0.55f), Step("plank", 0.5f, Easing.IN_OUT, listOf("kick")), Step("plank", 0.22f),
                Step("crouch", 0.5f, Easing.IN_OUT, listOf("kick")), Step("jump", 0.68f, Easing.IN_OUT, listOf("rise")), Step("land", 0.45f, Easing.IN_OUT), Step("stand", 0.35f),
            )
        }
        val used = seq.flatMap { listOf(it.pose) + it.via }.toSet()
        return MotionSpec(
            id = req.id,
            keyframes = keys.filterKeys { it in used },
            sequence = seq,
            staticPose = if (mode == "sprawl") "sprawl" else "plank",
            camera = Camera(yaw = 20f, pitch = 8f),
            equipment = emptyList(),
            primary = setOf(QUADS, GLUTES, CHEST),
            secondary = setOf(FRONT_DELTS, TRICEPS, ABS, CALVES),
        )
    }

    // ================================================================== plyometrics

    private fun plyo(req: PatternRequest, v: String): MotionSpec = when (v) {
        "jump_squat" -> jump(req, JumpKind.SQUAT)
        "tuck_jump" -> jump(req, JumpKind.TUCK)
        "star_jump" -> jump(req, JumpKind.STAR)
        "frog_jump" -> jump(req, JumpKind.FROG)
        "pogo" -> pogo(req)
        "skips" -> skips(req)
        "broad_jump" -> broadJump(req)
        "hurdle_hop" -> hurdleHop(req, sideOf(req.params) == SideMode.ONE)
        "lateral_hop" -> lateralHop(req, sideOf(req.params) == SideMode.ONE)
        "lateral_bound" -> lateralBound(req, skater = false)
        "skater" -> lateralBound(req, skater = true)
        "bench_jump_over" -> benchJumpOver(req)
        "box_jump" -> boxJump(req)
        "depth_jump" -> depthJump(req)
        "seated_box_jump" -> seatedBoxJump(req)
        "lateral_box_jump" -> lateralBoxJump(req)
        "box_push_off" -> boxPushOff(req, sideOf(req.params) != SideMode.ONE)
        "lateral_box_shuffle" -> lateralBoxShuffle(req)
        "jump_lunge" -> jumpLunge(req, sideOf(req.params) != SideMode.ONE)
        "plyo_pushup" -> plyoPushUp(req, 0)
        "clock_pushup" -> plyoPushUp(req, 1)
        "depth_pushup" -> plyoPushUp(req, 2)
        "mb_chest_pass" -> chestPass(req)
        "mb_overhead_throw" -> overheadThrow(req)
        "mb_backward_throw" -> backwardThrow(req)
        "mb_slam" -> slam(req, rotational = false)
        "mb_rotational_slam" -> slam(req, rotational = true)
        else -> unsupported(req)
    }

    private enum class JumpKind { SQUAT, TUCK, STAR, FROG }

    private fun jump(req: PatternRequest, kind: JumpKind): MotionSpec {
        val barbell = req.implement == Implement.BARBELL
        val eq = if (barbell) listOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.UPPER_BACK))) else emptyList()
        val barHands = LimbPose.hand(Vec3(0f, 0f, 40f), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-0.9f, -1f, 0.25f))
        val stance = when (kind) { JumpKind.FROG -> 24f; JumpKind.STAR -> 10f; else -> 14f }
        fun arms(a: LimbPose) = if (barbell) barHands else a
        val stand = standing(stance, arms = arms(HANG))
        val dipDrop = when (kind) { JumpKind.FROG -> 46f; JumpKind.SQUAT -> 30f; else -> 24f }
        val dipArms = if (kind == JumpKind.FROG) LimbPose.hand(Vec3(22f, 4f, 12f), elbow = Vec3(-1f, 0f, 0.4f)) else LimbPose.armFk(-28f, 10f, 14f)
        val dip = crouched(stance, dipDrop, if (kind == JumpKind.FROG) 46f else 36f, arms = arms(dipArms), toeOut = if (kind == JumpKind.FROG) 28f else 14f, effort = 0.8f)
        val push = standing(stance, pitch = 42f, lean = 0f, arms = arms(LimbPose.armFk(80f, 12f, 14f)), effort = 1f).let { it.copy(pelvis = it.pelvis + Vec3(1f, 3f, 0f)) }
        val rise = if (kind == JumpKind.STAR || kind == JumpKind.TUCK) 30f else 26f
        val air = when (kind) {
            JumpKind.TUCK -> airborne(stance, rise, arms = LimbPose.armFk(62f, 12f, 70f), lean = 8f).let { a ->
                val tuck = ft(a.pelvis.x + 22f, stance, rise + 34f, pitch = 30f, knee = Vec3(1f, 0.8f, 0.1f))
                a.copy(legR = tuck, legL = tuck, lumbar = 10f)
            }
            JumpKind.STAR -> airborne(stance, rise, arms = LimbPose.armFk(10f, 140f, 6f)).let { a ->
                val spread = ft(a.pelvis.x + 1f, 40f, rise - 2f, pitch = 40f, yaw = 20f)
                a.copy(legR = spread, legL = spread)
            }
            else -> airborne(stance, rise, arms = arms(LimbPose.armFk(150f, 14f, 10f)))
        }
        val land = crouched(stance, 18f, 22f, arms = arms(LimbPose.armFk(50f, 12f, 30f)), effort = 0.5f)
        val s = Seq(eq)
        s.key("stand", stand); s.key("dip", dip); s.key("push", push); s.key("air", air); s.key("land", land)
        s.go("stand", 0.35f)
        s.go("dip", 0.5f)
        s.go("push", 0.28f, Easing.IN)
        s.go("air", 0.26f, Easing.OUT)
        s.go("push", 0.24f, Easing.IN)
        s.go("land", 0.24f, Easing.OUT)
        s.go("stand", 0.45f)
        val cam = if (kind == JumpKind.STAR) Camera(yaw = 76f, pitch = 6f) else Camera(yaw = 24f, pitch = 6f)
        return s.spec(req, if (kind == JumpKind.FROG) "dip" else "air", cam, setOf(QUADS, GLUTES), setOf(CALVES, HAMSTRINGS))
    }

    private fun pogo(req: PatternRequest): MotionSpec {
        val y0 = standY(11f, 0f, 3f)
        return cyclic(req, 24, 0.92f, emptyList(), Camera(yaw = 24f, pitch = 6f), 0.25f, setOf(CALVES), setOf(QUADS)) { p2 ->
            val ph = (p2 * 2f) % 1f
            val up = max(0f, sin(TAU * ph))
            val h = 12f * up
            val pitch = 18f + 26f * abs(sin(TAU * ph))
            val arm = LimbPose.armFk(18f + 10f * up, 14f, 70f)
            Pose(pelvis = Vec3(-1f, y0 + h + (ankleHeightAt(pitch) - Body.ANKLE_HEIGHT), 0f), lean = 2f,
                legR = ft(0f, 11f, h, pitch), legL = ft(0f, 11f, h, pitch), armR = arm, armL = arm, effort = 0.5f + 0.5f * up)
        }
    }

    private fun skips(req: PatternRequest): MotionSpec {
        val g = Gait(stride = 6f, duty = 0.42f, lift = 10f, knee = 38f, midBend = 14f, flight = 9f, lean = 3f, arm = 60f, armBend = 80f, toePitch = 35f, swingPitch = 30f, cycle = 0.9f)
        return cyclic(req, 16, g.cycle, emptyList(), Camera(yaw = 20f, pitch = 6f), 0.62f, setOf(CALVES, QUADS), setOf(GLUTES, HAMSTRINGS)) { gaitPose(g, it) }
    }

    /** Two-footed take-off from ([x0], [z0]) and landing at ([x1], [z1]) with [rise] at the peak. Adds keys with [prefix]. */
    private fun Seq.hop(prefix: String, from: Pose, x1: Float, z1: Float, stance: Float, rise: Float, lean: Float = 14f, landY: Float = 0f, tuck: Float = 0f, oneLeg: Boolean = false, armsAir: LimbPose = LimbPose.armFk(75f, 12f, 30f)) {
        val x0 = from.legR.target.x
        val y0 = standY(stance) - 22f + landY
        val midX = (max(x0 - 30f, from.pelvis.x + 10f) + x1) / 2f
        val midZ = (from.pelvis.z + z1) / 2f
        val peakY = standY(stance) + rise + max(0f, landY - 10f)
        val air = Pose(pelvis = Vec3(midX - 3f, peakY, midZ), lean = lean * 0.5f + tuck * 0.3f, lumbar = tuck * 0.3f, armR = armsAir, armL = armsAir, effort = 0.9f,
            legR = ft(midX + 6f + tuck * 0.5f, stance + midZ, peakY - standY(stance) + tuck, pitch = 30f, knee = Vec3(1f, 0.5f + tuck / 40f, 0.1f)),
            legL = if (oneLeg) ft(midX - 10f, stance - midZ, peakY - standY(stance) + 22f, pitch = 40f, knee = Vec3(1f, 0f, 0.1f)) else ft(midX + 6f + tuck * 0.5f, stance - midZ, peakY - standY(stance) + tuck, pitch = 30f, knee = Vec3(1f, 0.5f + tuck / 40f, 0.1f)))
        val landArms = LimbPose.armFk(55f, 12f, 30f)
        val land = Pose(pelvis = Vec3(x1 - 9f, y0, z1), lean = 26f, neck = -8f, armR = landArms, armL = landArms, effort = 0.6f,
            legR = ft(x1, stance + z1, landY, knee = Vec3(1f, 0f, 0.15f)),
            legL = if (oneLeg) ft(x1 - 14f, stance - z1, landY + 18f, pitch = 30f) else ft(x1, stance - z1, landY, knee = Vec3(1f, 0f, 0.15f)))
        key("${prefix}_air", air); key("${prefix}_land", land)
        go("${prefix}_air", 0.42f, Easing.OUT)
        go("${prefix}_land", 0.38f, Easing.IN)
    }

    private fun loaded(stance: Float, x: Float, z: Float = 0f, oneLeg: Boolean = false, landY: Float = 0f): Pose {
        val p = crouched(stance, 22f, 30f, x = x, z = z, arms = LimbPose.armFk(-24f, 10f, 16f), effort = 0.8f)
        val q = p.copy(pelvis = p.pelvis + Vec3(0f, landY, 0f), legR = ft(x, stance + z, landY, yaw = 12f, knee = Vec3(1f, 0f, 0.2f)), legL = ft(x, stance - z, landY, yaw = 12f, knee = Vec3(1f, 0f, 0.2f)))
        return if (oneLeg) q.copy(legL = ft(x - 14f, stance - z, landY + 18f, pitch = 30f)) else q
    }

    private fun broadJump(req: PatternRequest): MotionSpec {
        val s = Seq(emptyList())
        val st = 13f
        s.key("start", standing(st, x = -45f))
        s.key("load", loaded(st, -45f).copy(lean = 46f, armR = LimbPose.armFk(-32f, 10f, 14f), armL = LimbPose.armFk(-32f, 10f, 14f)))
        s.go("start", 0.3f)
        s.go("load", 0.45f)
        s.hop("j", s.keys.getValue("load"), 45f, 0f, st, 22f, lean = 30f, tuck = 18f)
        s.key("up", standing(st, x = 45f))
        s.go("up", 0.4f)
        // Walk back to the start line.
        s.key("back1", standing(st, x = 15f).copy(legR = ft(15f, st, 6f, 10f), legL = ft(30f, st, pitch = 20f)))
        s.key("back2", standing(st, x = -20f).copy(legL = ft(-20f, st, 6f, 10f), legR = ft(-5f, st, pitch = 20f)))
        s.go("back1", 0.45f)
        s.go("back2", 0.45f)
        s.go("start", 0.4f)
        return s.spec(req, "j_air", Camera(yaw = 20f, pitch = 6f), setOf(QUADS, GLUTES), setOf(HAMSTRINGS, CALVES))
    }

    private fun hurdleHop(req: PatternRequest, oneLeg: Boolean): MotionSpec {
        val eq = listOf(EquipmentItem("hurdle", EquipmentKind.BOX, Mount.Fixed(Vec3(0f, 0f, 0f)), size = if (oneLeg) 20f else 32f, length = 3f))
        val s = Seq(eq)
        val st = if (oneLeg) 10f else 12f
        val rise = if (oneLeg) 16f else 24f
        s.key("a", loaded(st, -36f, oneLeg = oneLeg))
        s.go("a", 0.2f)
        s.hop("f", s.keys.getValue("a"), 36f, 0f, st, rise, tuck = 24f, oneLeg = oneLeg)
        s.hop("b", s.keys.getValue("f_land").copy(legR = ft(36f, st)), -36f, 0f, st, rise, lean = 6f, tuck = 24f, oneLeg = oneLeg)
        s.steps.removeAt(s.steps.size - 1)
        s.go("a", 0.36f, Easing.IN)
        return s.spec(req, "f_air", Camera(yaw = 22f, pitch = 6f), setOf(CALVES, QUADS), setOf(GLUTES, HAMSTRINGS))
    }

    private fun lateralHop(req: PatternRequest, oneLeg: Boolean): MotionSpec {
        val eq = listOf(EquipmentItem("cone", EquipmentKind.BOX, Mount.Fixed(Vec3(0f, 0f, 0f), yaw = 90f), size = if (oneLeg) 14f else 22f, length = 10f))
        val s = Seq(eq)
        val st = if (oneLeg) 8f else 11f
        val side = 26f
        fun base(z: Float) = loaded(st, 0f, z = z, oneLeg = oneLeg).copy(lean = 22f)
        s.key("r", base(side)); s.key("l", base(-side))
        fun air(z: Float) = airborne(st, if (oneLeg) 14f else 20f, z = z, arms = LimbPose.armFk(40f, 20f, 60f), lean = 14f).let { a ->
            val tuck = ft(4f, st + z, if (oneLeg) 18f else 24f, pitch = 30f, knee = Vec3(1f, 0.6f, 0.1f))
            val tuckL = ft(4f, st - z, if (oneLeg) 36f else 24f, pitch = 30f, knee = Vec3(1f, 0.6f, 0.1f))
            a.copy(legR = tuck, legL = tuckL)
        }
        s.key("air1", air(0f))
        s.go("r", 0.25f)
        s.go("air1", 0.22f, Easing.OUT)
        s.go("l", 0.22f, Easing.IN)
        s.go("l", 0.15f)
        s.go("air1", 0.22f, Easing.OUT)
        s.go("r", 0.22f, Easing.IN)
        return s.spec(req, "air1", Camera(yaw = 76f, pitch = 8f), setOf(CALVES, QUADS), setOf(GLUTES, MuscleRegion.ADDUCTORS))
    }

    private fun lateralBound(req: PatternRequest, skater: Boolean): MotionSpec {
        val s = Seq(emptyList())
        val st = if (skater) 9f else 12f
        val side = if (skater) 42f else 46f
        fun land(z: Float, right: Boolean): Pose {
            val y = standY(st) - 24f
            val arms = LimbPose.armFk(40f, 20f, 40f)
            val armSwing = if (skater) LimbPose.armFk(if (right) 50f else -20f, 20f, 30f) to LimbPose.armFk(if (right) -20f else 50f, 20f, 30f) else arms to arms
            return if (skater) {
                // Lands on the outside leg; the other leg crosses behind it.
                val stance = ft(0f, if (right) st + z else st - z, knee = Vec3(1f, 0f, 0.15f))
                val trail = ft(-22f, if (right) -(z - 16f) else (z + 16f), 6f, pitch = 40f)
                Pose(pelvis = Vec3(-8f, y, z * 0.9f), lean = 34f, armR = armSwing.first, armL = armSwing.second, effort = 0.9f,
                    legR = if (right) stance else trail, legL = if (right) trail else stance)
            } else {
                Pose(pelvis = Vec3(-8f, y, z), lean = 28f, armR = arms, armL = arms, effort = 0.8f,
                    legR = ft(0f, st + z, knee = Vec3(1f, 0f, 0.2f)), legL = ft(0f, st - z, knee = Vec3(1f, 0f, 0.2f)))
            }
        }
        s.key("r", land(side, true)); s.key("l", land(-side, false))
        val air = airborne(st, if (skater) 16f else 22f, arms = LimbPose.armFk(80f, 25f, 30f), lean = 16f).let { a ->
            val f = ft(4f, st, 22f, pitch = 30f, knee = Vec3(1f, 0.4f, 0.1f))
            a.copy(legR = f, legL = f)
        }
        s.key("air", air)
        s.go("r", 0.3f)
        s.go("air", 0.34f, Easing.OUT)
        s.go("l", 0.34f, Easing.IN)
        s.go("l", 0.3f)
        s.go("air", 0.34f, Easing.OUT)
        s.go("r", 0.34f, Easing.IN)
        return s.spec(req, "r", Camera(yaw = 74f, pitch = 8f), setOf(GLUTES, QUADS), setOf(MuscleRegion.ADDUCTORS, CALVES))
    }

    private fun benchJumpOver(req: PatternRequest): MotionSpec {
        val eq = listOf(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(0f, 0f, 0f)), size = 40f, length = 110f))
        val s = Seq(eq)
        val st = 11f
        val side = 36f
        fun base(z: Float) = loaded(st, 0f, z = z).copy(lean = 30f)
        s.key("r", base(side)); s.key("l", base(-side))
        val air = airborne(st, 44f, arms = LimbPose.armFk(70f, 20f, 40f), lean = 12f).let { a ->
            val f = ft(10f, st, 50f, pitch = 30f, knee = Vec3(1f, 0.7f, 0.1f))
            a.copy(legR = f, legL = f, lumbar = 12f)
        }
        s.key("air", air)
        s.go("r", 0.3f)
        s.go("air", 0.4f, Easing.OUT)
        s.go("l", 0.4f, Easing.IN)
        s.go("l", 0.3f)
        s.go("air", 0.4f, Easing.OUT)
        s.go("r", 0.4f, Easing.IN)
        return s.spec(req, "air", Camera(yaw = 70f, pitch = 10f), setOf(QUADS, GLUTES), setOf(CALVES, HAMSTRINGS))
    }

    private fun boxJump(req: PatternRequest): MotionSpec {
        val boxH = 50f
        val eq = listOf(EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(62f, 0f, 0f)), size = boxH, length = 46f))
        val s = Seq(eq)
        val st = 12f
        s.key("start", standing(st, x = 0f))
        s.key("load", loaded(st, 0f).copy(lean = 44f, armR = LimbPose.armFk(-32f, 10f, 14f), armL = LimbPose.armFk(-32f, 10f, 14f)))
        s.go("start", 0.3f)
        s.go("load", 0.45f)
        s.hop("j", s.keys.getValue("load"), 56f, 0f, st, 30f, lean = 20f, landY = boxH, tuck = 30f)
        s.key("top", standing(st, x = 56f).let { it.copy(pelvis = it.pelvis + Vec3(0f, boxH, 0f), legR = ft(56f, st, boxH), legL = ft(56f, st, boxH)) })
        s.go("top", 0.45f)
        // Step back down, one foot then the other.
        s.key("down1", standing(st, x = 30f).let { it.copy(pelvis = Vec3(34f, it.pelvis.y + 18f, 0f), lean = 8f, legR = ft(52f, st, boxH, knee = KNEE_FWD), legL = ft(6f, st, 0f, pitch = 15f)) })
        s.go("down1", 0.55f)
        s.go("start", 0.5f)
        return s.spec(req, "j_air", Camera(yaw = 22f, pitch = 8f), setOf(QUADS, GLUTES), setOf(CALVES, HAMSTRINGS))
    }

    private fun depthJump(req: PatternRequest): MotionSpec {
        val boxH = 40f
        val eq = listOf(EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(-50f, 0f, 0f)), size = boxH, length = 46f))
        val s = Seq(eq)
        val st = 12f
        val onBox = standing(st, x = -48f).let { it.copy(pelvis = it.pelvis + Vec3(0f, boxH, 0f), legR = ft(-48f, st, boxH), legL = ft(-48f, st, boxH)) }
        s.key("box", onBox)
        s.key("step", onBox.copy(pelvis = onBox.pelvis + Vec3(10f, -6f, 0f), lean = 6f, legR = ft(-22f, st, boxH + 6f, pitch = 10f, knee = KNEE_FWD)))
        s.key("drop", airborne(st, boxH * 0.5f, x = -14f, arms = LimbPose.armFk(30f, 20f, 20f), lean = 4f))
        s.key("contact", loaded(st, 6f).copy(lean = 38f))
        s.go("box", 0.4f)
        s.go("step", 0.3f)
        s.go("drop", 0.18f, Easing.LINEAR)
        s.go("contact", 0.2f, Easing.IN)
        s.hop("j", s.keys.getValue("contact"), 6f, 0f, st, 34f, lean = 4f)
        s.key("stand", standing(st, x = 6f))
        s.go("stand", 0.35f)
        s.key("up1", standing(st, x = -20f).let { it.copy(pelvis = it.pelvis + Vec3(0f, 16f, 0f), lean = 14f, legR = ft(-44f, st, boxH, knee = KNEE_FWD), legL = ft(-6f, st, pitch = 20f)) })
        s.go("up1", 0.55f)
        s.go("box", 0.55f)
        return s.spec(req, "j_air", Camera(yaw = 22f, pitch = 8f), setOf(QUADS, GLUTES), setOf(CALVES, HAMSTRINGS))
    }

    private fun seatedBoxJump(req: PatternRequest): MotionSpec {
        val boxH = 45f
        val eq = listOf(
            EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-30f, 0f, 0f), yaw = 90f), size = 44f, length = 40f),
            EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(80f, 0f, 0f)), size = boxH, length = 46f),
        )
        val s = Seq(eq)
        val st = 13f
        val seatY = 44f - Body.ANCHOR_SEAT.y
        val sit = Pose(pelvis = Vec3(-30f, seatY, 0f), lean = 14f, legR = ft(14f, st, knee = Vec3(1f, 0.2f, 0.12f)), legL = ft(14f, st, knee = Vec3(1f, 0.2f, 0.12f)),
            armR = LimbPose.armFk(-24f, 10f, 16f), armL = LimbPose.armFk(-24f, 10f, 16f), effort = 0.5f)
        s.key("sit", sit)
        s.key("rock", sit.copy(lean = 38f, armR = LimbPose.armFk(-32f, 10f, 14f), armL = LimbPose.armFk(-32f, 10f, 14f), effort = 0.8f))
        s.go("sit", 0.5f)
        s.go("rock", 0.35f)
        s.hop("j", s.keys.getValue("rock").copy(legR = ft(14f, st)), 76f, 0f, st, 26f, lean = 22f, landY = boxH, tuck = 26f)
        for (i in s.steps.size - 2 until s.steps.size) s.steps[i] = s.steps[i].copy(seconds = s.steps[i].seconds * 1.35f)
        s.key("top", standing(st, x = 76f).let { it.copy(pelvis = it.pelvis + Vec3(0f, boxH, 0f), legR = ft(76f, st, boxH), legL = ft(76f, st, boxH)) })
        s.go("top", 0.4f)
        s.key("down", standing(st, x = 40f).let { it.copy(pelvis = Vec3(48f, it.pelvis.y + 16f, 0f), lean = 8f, legR = ft(72f, st, boxH, knee = KNEE_FWD), legL = ft(26f, st, pitch = 15f)) })
        s.go("down", 0.55f)
        s.key("walk", standing(st, x = 14f))
        s.go("walk", 0.55f)
        s.go("sit", 0.6f)
        return s.spec(req, "j_air", Camera(yaw = 22f, pitch = 8f), setOf(QUADS, GLUTES), setOf(CALVES, HAMSTRINGS))
    }

    private fun lateralBoxJump(req: PatternRequest): MotionSpec {
        val boxH = 40f
        val eq = listOf(EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(0f, 0f, -48f), yaw = 90f), size = boxH, length = 46f))
        val s = Seq(eq)
        val st = 11f
        s.key("start", standing(st, z = 14f))
        s.key("load", loaded(st, 0f, z = 14f).copy(lean = 34f))
        s.go("start", 0.3f)
        s.go("load", 0.4f)
        s.hop("j", s.keys.getValue("load"), 0f, -48f, st, 26f, lean = 12f, landY = boxH, tuck = 26f)
        s.key("top", standing(st, z = -48f).let { it.copy(pelvis = it.pelvis + Vec3(0f, boxH, 0f), legR = ft(0f, st - 48f, boxH), legL = ft(0f, st + 48f, boxH)) })
        s.go("top", 0.4f)
        s.key("down", standing(st, z = -20f).let { it.copy(pelvis = Vec3(-1f, it.pelvis.y + 18f, -24f), lean = 8f, legL = ft(0f, st + 44f, boxH), legR = ft(0f, st + 6f, pitch = 15f)) })
        s.go("down", 0.55f)
        s.go("start", 0.5f)
        return s.spec(req, "j_air", Camera(yaw = 70f, pitch = 10f), setOf(QUADS, GLUTES), setOf(CALVES, MuscleRegion.ADDUCTORS))
    }

    private fun boxPushOff(req: PatternRequest, alternate: Boolean): MotionSpec {
        val boxH = 32f
        val eq = listOf(EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(30f, 0f, 0f)), size = boxH, length = 46f))
        val st = 11f
        fun pose(rightUp: Boolean, air: Float): Pose {
            val yBase = standY(st) - 10f
            val up = ft(30f, st, boxH + air, knee = Vec3(1f, 0.3f, 0.1f))
            val down = ft(-4f, st, air, pitch = 20f)
            val arms = if (rightUp) LimbPose.armFk(-30f, 10f, 60f) to LimbPose.armFk(60f, 10f, 60f) else LimbPose.armFk(60f, 10f, 60f) to LimbPose.armFk(-30f, 10f, 60f)
            return Pose(pelvis = Vec3(4f, yBase + air * 1.4f + 8f, 0f), lean = 10f, legR = if (rightUp) up else down, legL = if (rightUp) down else up,
                armR = arms.first, armL = arms.second, effort = 0.5f + air / 30f)
        }
        val s = Seq(eq)
        s.key("a", pose(true, 0f)); s.key("airA", pose(true, 16f).copy(legL = ft(8f, st, 16f + boxH * 0.3f, pitch = 20f)))
        s.key("b", pose(false, 0f)); s.key("airB", pose(false, 16f).copy(legR = ft(8f, st, 16f + boxH * 0.3f, pitch = 20f)))
        if (alternate) {
            s.go("a", 0.2f); s.go("airA", 0.25f, Easing.OUT); s.go("b", 0.25f, Easing.IN)
            s.go("b", 0.2f); s.go("airB", 0.25f, Easing.OUT); s.go("a", 0.25f, Easing.IN)
        } else {
            s.go("a", 0.2f); s.go("airA", 0.28f, Easing.OUT); s.go("a", 0.28f, Easing.IN)
        }
        return s.spec(req, "airA", Camera(yaw = 22f, pitch = 8f), setOf(QUADS, GLUTES), setOf(CALVES, HAMSTRINGS))
    }

    private fun lateralBoxShuffle(req: PatternRequest): MotionSpec {
        val boxH = 30f
        val eq = listOf(EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(0f, 0f, 0f), yaw = 90f), size = boxH, length = 40f))
        val st = 0f
        fun pose(pz: Float, air: Float): Pose {
            // World z of the feet: one on the box near its edge, one on the floor beyond it.
            val onBox = if (pz > 0) 8f else -8f
            val floor = if (pz > 0) 42f else -42f
            val zr = if (pz > 0) floor else onBox
            val zl = if (pz > 0) onBox else floor
            val y = standY(17f) - 10f + boxH * 0.5f
            fun f(z: Float) = ft(0f, 0f, (if (abs(z) < 20f) boxH else 0f) + air, yaw = 10f, knee = Vec3(1f, 0f, 0.25f)).let { it.copy(target = Vec3(it.target.x, it.target.y, 0f)) }
            return Pose(pelvis = Vec3(-3f, y + air, pz), lean = 14f, legR = f(zr).copy(target = Vec3(0f, f(zr).target.y, zr)), legL = f(zl).copy(target = Vec3(0f, f(zl).target.y, -zl)),
                armR = LimbPose.armFk(40f, 25f, 60f), armL = LimbPose.armFk(40f, 25f, 60f), effort = 0.7f)
        }
        val s = Seq(eq)
        s.key("r", pose(24f, 0f)); s.key("air", pose(0.1f, 14f).let { it.copy(pelvis = Vec3(-3f, it.pelvis.y, 0f), legR = ft(0f, 22f, boxH + 14f), legL = ft(0f, 22f, boxH + 14f)) })
        s.key("l", pose(-24f, 0f))
        s.go("r", 0.2f); s.go("air", 0.22f, Easing.OUT); s.go("l", 0.22f, Easing.IN)
        s.go("l", 0.2f); s.go("air", 0.22f, Easing.OUT); s.go("r", 0.22f, Easing.IN)
        return s.spec(req, "r", Camera(yaw = 74f, pitch = 10f), setOf(QUADS, GLUTES), setOf(CALVES, MuscleRegion.ADDUCTORS))
    }

    private fun jumpLunge(req: PatternRequest, alternate: Boolean): MotionSpec {
        val w = 11f
        fun lunge(rightFront: Boolean): Pose {
            val front = ft(32f, w + 1f, knee = Vec3(1f, 0f, 0.1f))
            val back = ft(-32f, w, pitch = 70f, knee = Vec3(1f, -0.5f, 0.05f))
            val arms = if (rightFront) LimbPose.armFk(-25f, 10f, 70f) to LimbPose.armFk(45f, 10f, 70f) else LimbPose.armFk(45f, 10f, 70f) to LimbPose.armFk(-25f, 10f, 70f)
            return Pose(pelvis = Vec3(0f, 52f, 0f), lean = 6f, legR = if (rightFront) front else back, legL = if (rightFront) back else front,
                armR = arms.first, armL = arms.second, effort = 1f)
        }
        val air = airborne(w, 18f, arms = LimbPose.armFk(70f, 12f, 60f), lean = 2f).let { a ->
            a.copy(legR = ft(14f, w, 22f, pitch = 30f), legL = ft(-14f, w, 26f, pitch = 50f))
        }
        val s = Seq(emptyList())
        s.key("r", lunge(true)); s.key("l", lunge(false)); s.key("air", air)
        if (alternate) {
            s.go("r", 0.25f); s.go("air", 0.3f, Easing.OUT); s.go("l", 0.3f, Easing.IN)
            s.go("l", 0.25f); s.go("air", 0.3f, Easing.OUT); s.go("r", 0.3f, Easing.IN)
        } else {
            s.go("r", 0.3f); s.go("air", 0.3f, Easing.OUT); s.go("r", 0.3f, Easing.IN)
        }
        return s.spec(req, "r", Camera(yaw = 22f, pitch = 6f), setOf(QUADS, GLUTES), setOf(HAMSTRINGS, CALVES))
    }

    // ---------------------------------------------------------------- plyometric push-ups

    /**
     * Straight-body plank on the toes with the ankles at [ankleX] and the shoulders at [shoulderY]:
     * the trunk angle is solved so the body line passes through both.
     */
    private fun plankAt(ankleX: Float, shoulderY: Float, arms: Pair<LimbPose, LimbPose>, eq: List<EquipmentItem>, width: Float = 12f, effort: Float = 1f): Pose {
        val pitch = 68f
        val ay = ankleHeightAt(pitch)
        val foot = LimbPose.foot(ankleX, width, 0f, pitch = pitch, knee = Vec3(0f, -1f, 0f))
        val r = legReach(11f)
        fun at(lean: Float): Pose {
            val u = Vec3(sin(lean.toRad()), cos(lean.toRad()), 0f)
            return Pose(pelvis = Vec3(ankleX, ay, 0f) + u * r, lean = lean, neck = -8f, scapula = Vec3(1.5f, 0f, 0f), legR = foot, legL = foot, armR = arms.first, armL = arms.second, effort = effort)
        }
        var lo = 30f; var hi = 100f
        repeat(22) {
            val mid = (lo + hi) / 2f
            if (midShoulder(solve(at(mid), eq)).y > shoulderY) lo = mid else hi = mid
        }
        return at((lo + hi) / 2f)
    }

    private fun plyoPushUp(req: PatternRequest, mode: Int): MotionSpec {
        val depth = mode == 2
        val boxH = 14f
        val eq = if (depth) {
            listOf(
                EquipmentItem("box_r", EquipmentKind.BOX, Mount.Fixed(Vec3(40f, 0f, 42f), yaw = 90f), size = boxH, length = 24f),
                EquipmentItem("box_l", EquipmentKind.BOX, Mount.Fixed(Vec3(40f, 0f, -42f), yaw = 90f), size = boxH, length = 24f),
            )
        } else {
            emptyList()
        }
        val ankleX = -96f
        val handX = 40f
        val elbow = Vec3(-1f, 0f, 0.55f)
        fun hands(y: Float, z: Float) = LimbPose.hand(Vec3(handX, y + 4.5f, z), elbow = elbow).let { it to it }
        val topY = 4.5f + straightArmDrop(0f, 0f, slack = 1.2f) + (if (depth) boxH else 0f)
        val top = plankAt(ankleX, topY, hands(if (depth) boxH else 0f, if (depth) 34f else 20f), eq, effort = 0.5f)
        val bottom = plankAt(ankleX, 20f, hands(0f, if (depth) 18f else 20f), eq, effort = 1f)
        val air = plankAt(ankleX, topY + 14f, (if (mode == 0) LimbPose.hand(Vec3(handX + 6f, 30f, 4f), elbow = elbow) else LimbPose.hand(Vec3(handX, 22f, 24f), elbow = elbow)).let { it to it }, eq, effort = 0.9f)
        val s = Seq(eq)
        if (mode == 1) {
            // Clock: each explosive rep lands with the body turned a little further around the feet.
            fun turned(p: Pose, deg: Float): Pose {
                val pivot = Vec3(ankleX, 0f, 0f)
                val r = Mat3.rotY(deg)
                fun rot(v: Vec3) = pivot + r * (v - pivot)
                fun arm(lp: LimbPose, sign: Float): LimbPose {
                    val w = rot(Vec3(lp.target.x, lp.target.y, lp.target.z * sign))
                    return lp.copy(target = Vec3(w.x, w.y, w.z * sign))
                }
                return p.copy(pelvis = rot(p.pelvis), yaw = deg, armR = arm(p.armR, 1f), armL = arm(p.armL, -1f), legR = arm(p.legR, 1f), legL = arm(p.legL, -1f))
            }
            s.key("top", turned(top, 0f)); s.key("bottom", turned(bottom, 0f)); s.key("air", turned(air, -6f))
            s.key("top2", turned(top, -12f)); s.key("bottom2", turned(bottom, -12f)); s.key("air2", turned(air, -6f))
            s.go("top", 0.25f); s.go("bottom", 0.4f); s.go("air", 0.22f, Easing.OUT); s.go("top2", 0.22f, Easing.IN)
            s.go("bottom2", 0.4f); s.go("air2", 0.22f, Easing.OUT); s.go("top", 0.22f, Easing.IN)
        } else {
            s.key("top", top); s.key("bottom", bottom); s.key("air", air)
            s.go("top", 0.3f)
            s.go("bottom", 0.45f)
            s.go("air", 0.24f, Easing.OUT)
            s.go("top", 0.24f, Easing.IN)
        }
        return s.spec(req, "air", Camera(yaw = 20f, pitch = 10f), setOf(CHEST, TRICEPS), setOf(FRONT_DELTS, ABS))
    }

    // ---------------------------------------------------------------- medicine-ball throws

    private const val BALL = "ball"

    private fun ballItem(r: Float = 12f) = EquipmentItem(BALL, EquipmentKind.MEDICINE_BALL, Mount.Keyed(Vec3(30f, 120f, 0f)), size = r)

    private fun onBall(b: Vec3, elbow: Vec3 = Vec3(-1f, -0.5f, 0.6f), dx: Float = -4f): Pair<LimbPose, LimbPose> =
        LimbPose.hand(Vec3(b.x + dx, b.y, 11f), elbow = elbow).let { it to it }

    private fun Pose.withBall(b: Vec3, elbow: Vec3 = Vec3(-1f, -0.5f, 0.6f), dx: Float = -4f): Pose {
        val (r, l) = onBall(b, elbow, dx)
        return copy(armR = r, armL = l, equipment = mapOf(BALL to b))
    }

    private fun chestPass(req: PatternRequest): MotionSpec {
        val eq = listOf(ballItem())
        val s = Seq(eq)
        when (req.position) {
            BodyPosition.SUPINE -> {
                val knees = ft(30f, 14f, knee = Vec3(0.3f, 1f, 0.2f))
                val lie = Pose(pelvis = Vec3(-10f, 11f, 0f), lean = -90f, neck = 14f, legR = knees, legL = knees)
                val sk = solve(lie, emptyList())
                val chest = midShoulder(sk) + Vec3(7f, 22f, 0f)
                val elbowUp = Vec3(0f, 0f, 1f)
                s.key("chest", lie.withBall(chest, elbowUp, dx = 0f).copy(effort = 0.4f))
                s.key("release", lie.withBall(chest + Vec3(0f, 34f, 0f), elbowUp, dx = 0f).copy(effort = 1f))
                s.key("fly", lie.copy(armR = LimbPose.armFk(-80f, 20f, 8f), armL = LimbPose.armFk(-80f, 20f, 8f)).withBall(chest + Vec3(0f, 34f, 0f), elbowUp, dx = 0f).copy(equipment = mapOf(BALL to chest + Vec3(0f, 110f, 0f))))
                s.go("chest", 0.4f); s.go("release", 0.22f, Easing.OUT); s.go("fly", 0.4f, Easing.OUT); s.go("release", 0.4f, Easing.IN); s.go("chest", 0.35f)
                return s.spec(req, "release", Camera(yaw = 24f, pitch = 14f), setOf(CHEST, TRICEPS), setOf(FRONT_DELTS))
            }
            BodyPosition.KNEELING -> {
                val kneel = kneeling(0f)
                val sk = solve(kneel, emptyList())
                val sh = midShoulder(sk)
                s.key("chest", kneel.withBall(sh + Vec3(22f, -10f, 0f)).copy(effort = 0.4f))
                s.key("release", kneel.copy(lean = 10f).withBall(sh + Vec3(52f, -8f, 0f), Vec3(-1f, -1f, 0.3f)).copy(effort = 1f))
                s.key("fly", s.keys.getValue("release").copy(equipment = mapOf(BALL to sh + Vec3(130f, -16f, 0f))))
                s.go("chest", 0.45f); s.go("release", 0.2f, Easing.OUT); s.go("fly", 0.35f, Easing.OUT); s.go("release", 0.35f, Easing.IN); s.go("chest", 0.35f)
                return s.spec(req, "release", Camera(yaw = 24f, pitch = 8f), setOf(CHEST, TRICEPS), setOf(FRONT_DELTS, ABS))
            }
            else -> {
                val st = 14f
                val stand = standing(st).copy(legR = ft(14f, st), legL = ft(-14f, st, pitch = 10f))
                val sh = midShoulder(solve(stand, emptyList()))
                val load = stand.copy(pelvis = stand.pelvis + Vec3(-3f, -6f, 0f), lean = 4f)
                s.key("chest", load.withBall(sh + Vec3(22f, -14f, 0f)).copy(effort = 0.5f))
                s.key("release", stand.copy(pelvis = stand.pelvis + Vec3(6f, 0f, 0f), lean = 12f, legL = ft(-14f, st, pitch = 40f)).withBall(sh + Vec3(60f, -10f, 0f), Vec3(-1f, -1f, 0.3f)).copy(effort = 1f))
                s.key("fly", s.keys.getValue("release").copy(equipment = mapOf(BALL to sh + Vec3(140f, -18f, 0f))))
                s.go("chest", 0.45f); s.go("release", 0.2f, Easing.OUT); s.go("fly", 0.35f, Easing.OUT); s.go("release", 0.35f, Easing.IN); s.go("chest", 0.35f)
                return s.spec(req, "release", Camera(yaw = 24f, pitch = 8f), setOf(CHEST, TRICEPS), setOf(FRONT_DELTS, CALVES))
            }
        }
    }

    /** Tall kneeling on both knees, toes tucked; [lean] forward. */
    private fun kneeling(lean: Float): Pose {
        val knee = 5.5f
        val hipY = knee + Body.THIGH - 1.5f
        val foot = LimbPose(target = Vec3(-40f, 13.5f, 11f), pole = Vec3(0.2f, -1f, 0.1f), endPitch = 78f, endYaw = 4f)
        return Pose(pelvis = Vec3(2f, hipY, 0f), lean = lean, legR = foot, legL = foot, armR = HANG, armL = HANG)
    }

    private fun overheadThrow(req: PatternRequest): MotionSpec {
        val eq = listOf(ballItem())
        val s = Seq(eq)
        val st = 14f
        val stand = standing(st).copy(legR = ft(16f, st), legL = ft(-16f, st, pitch = 10f))
        val sh = midShoulder(solve(stand, emptyList()))
        val elbowUp = Vec3(0.5f, 1f, 0.5f)
        s.key("load", stand.copy(lean = -8f, lumbar = -8f, pelvis = stand.pelvis + Vec3(-2f, -3f, 0f)).withBall(sh + Vec3(-2f, 42f, 0f), elbowUp, dx = 0f).copy(effort = 0.6f))
        s.key("release", stand.copy(lean = 16f, pelvis = stand.pelvis + Vec3(6f, -2f, 0f), legL = ft(-16f, st, pitch = 40f)).withBall(sh + Vec3(42f, 34f, 0f), Vec3(0.3f, 0.5f, 0.7f), dx = -2f).copy(effort = 1f))
        s.key("fly", s.keys.getValue("release").copy(equipment = mapOf(BALL to sh + Vec3(130f, 50f, 0f))))
        s.key("hold", stand.withBall(sh + Vec3(24f, -14f, 0f)).copy(effort = 0.3f))
        s.go("hold", 0.3f); s.go("load", 0.45f); s.go("release", 0.22f, Easing.OUT); s.go("fly", 0.35f, Easing.OUT); s.go("release", 0.35f, Easing.IN); s.go("hold", 0.4f)
        return s.spec(req, "load", Camera(yaw = 24f, pitch = 8f), setOf(LATS, TRICEPS), setOf(ABS, CHEST, FRONT_DELTS))
    }

    private fun backwardThrow(req: PatternRequest): MotionSpec {
        val eq = listOf(ballItem())
        val s = Seq(eq)
        val st = 16f
        val low = crouched(st, 34f, 46f)
        val lowSk = solve(low, emptyList())
        val lowBall = Vec3(lowSk.pelvis.x + 30f, 30f, 0f)
        s.key("low", low.withBall(lowBall, Vec3(-1f, 0f, 0.4f), dx = -2f).copy(effort = 0.6f))
        val ext = standing(st, pitch = 40f, lean = -14f).copy(lumbar = -14f)
        val extSh = midShoulder(solve(ext, emptyList()))
        s.key("release", ext.withBall(extSh + Vec3(8f, 58f, 0f), Vec3(0.5f, 1f, 0.5f), dx = 0f).copy(effort = 1f))
        s.key("fly", s.keys.getValue("release").copy(equipment = mapOf(BALL to Vec3(-90f, 230f, 0f))))
        val stand = standing(st)
        val standSh = midShoulder(solve(stand, emptyList()))
        s.key("catch", stand.withBall(standSh + Vec3(24f, -16f, 0f)).copy(effort = 0.2f))
        s.go("catch", 0.4f); s.go("low", 0.55f); s.go("release", 0.3f, Easing.OUT); s.go("fly", 0.35f, Easing.OUT)
        s.go("catch", 0.6f, Easing.IN_OUT)
        return s.spec(req, "release", Camera(yaw = 22f, pitch = 8f), setOf(GLUTES, HAMSTRINGS), setOf(LATS, QUADS, MuscleRegion.LOWER_BACK))
    }

    private fun slam(req: PatternRequest, rotational: Boolean): MotionSpec {
        val oneArm = sideOf(req.params) == SideMode.ONE
        val eq = listOf(ballItem())
        val s = Seq(eq)
        val st = 16f
        val top = standing(st, pitch = 26f, lean = -4f)
        val topSh = midShoulder(solve(top, emptyList()))
        val upBall = topSh + Vec3(14f, 58f, 0f)
        val floorX = 40f
        val bottom = crouched(st, 34f, 48f)
        val botSh = midShoulder(solve(bottom, emptyList()))
        fun hold(p: Pose, b: Vec3, elbow: Vec3, dx: Float = 0f): Pose = if (oneArm) {
            p.copy(armR = LimbPose.hand(Vec3(b.x + dx, b.y + 10f, 4f), elbow = elbow), armL = LimbPose.armFk(10f, 20f, 20f), equipment = mapOf(BALL to b))
        } else {
            p.withBall(b, elbow, dx)
        }
        if (rotational) {
            val twistTop = top.copy(twist = 18f, yaw = 10f)
            s.key("top", hold(twistTop, upBall + Vec3(0f, 0f, -6f), Vec3(0.5f, 1f, 0.6f)).copy(effort = 0.6f))
            val side = bottom.copy(twist = -30f, yaw = -30f, lean = 40f)
            val sideBall = Vec3(36f, 12f, 22f)
            s.key("slam", side.copy(armR = LimbPose.hand(Vec3(sideBall.x - 6f, sideBall.y + 6f, sideBall.z + 2f), elbow = Vec3(-1f, 0f, 0.4f)),
                armL = LimbPose.hand(Vec3(sideBall.x - 2f, sideBall.y + 6f, -(sideBall.z - 28f)), elbow = Vec3(-1f, 0f, 0.4f)), equipment = mapOf(BALL to sideBall)).copy(effort = 1f))
            s.key("bounce", s.keys.getValue("slam").copy(equipment = mapOf(BALL to sideBall + Vec3(0f, 34f, 0f))))
        } else {
            s.key("top", hold(top, upBall, Vec3(0.5f, 1f, 0.6f)).copy(effort = 0.6f))
            val floorBall = Vec3(floorX, 12f, 0f)
            s.key("slam", hold(bottom, floorBall, Vec3(-1f, 0f, 0.4f), dx = -4f).copy(effort = 1f))
            s.key("bounce", s.keys.getValue("slam").copy(equipment = mapOf(BALL to floorBall + Vec3(0f, 34f, 0f))))
        }
        val midBall = Vec3(38f, 112f, 0f)
        val midPose = standing(st, lean = 14f).copy(twist = if (rotational) -10f else 0f)
        s.key("mid", hold(midPose, midBall, Vec3(-0.5f, -0.6f, 0.8f), dx = -6f).copy(effort = 0.9f))
        s.go("top", 0.4f)
        s.go("slam", 0.36f, Easing.IN, listOf("mid"))
        s.go("bounce", 0.22f, Easing.OUT)
        s.go("slam", 0.22f, Easing.IN)
        s.go("top", 0.8f, Easing.IN_OUT, listOf("mid"))
        return s.spec(req, "slam", if (rotational) Camera(yaw = 48f, pitch = 8f) else Camera(yaw = 24f, pitch = 8f), setOf(LATS, ABS), setOf(GLUTES, TRICEPS, FRONT_DELTS))
    }
}
