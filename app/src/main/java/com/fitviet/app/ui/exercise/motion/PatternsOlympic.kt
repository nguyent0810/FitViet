package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.domain.MuscleRegion.CALVES
import com.fitviet.app.domain.MuscleRegion.FRONT_DELTS
import com.fitviet.app.domain.MuscleRegion.GLUTES
import com.fitviet.app.domain.MuscleRegion.HAMSTRINGS
import com.fitviet.app.domain.MuscleRegion.LOWER_BACK
import com.fitviet.app.domain.MuscleRegion.QUADS
import com.fitviet.app.domain.MuscleRegion.SIDE_DELTS
import com.fitviet.app.domain.MuscleRegion.TRAPS
import com.fitviet.app.domain.MuscleRegion.TRICEPS
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Olympic lifts (OLYMPIC pattern) and their kettlebell / dumbbell / sandbag cousins. Simplified but
 * correct phases: the bar travels close to the body (first pull over midfoot, knees back out of its
 * path, triple extension on the toes), then the athlete drops under it: power = high catch, full =
 * deep front / overhead squat, split = split-stance catch; hang starts above (or below) the knee
 * from a standing hold; block starts with the bar resting on boxes. The variant is the catalog key;
 * its words pick the lift, start and catch.
 */
internal object OlympicLifts {

    fun variantOf(row: MotionRow): String? = row.key.takeIf { row.pattern == "OLYMPIC" }

    fun build(req: PatternRequest): MotionSpec {
        val v = req.variant ?: unsupported(req)
        return when (req.implement ?: Implement.BARBELL) {
            Implement.BARBELL -> barbell(req, v)
            Implement.KETTLEBELL, Implement.DUMBBELL -> bells(req, v)
            Implement.SANDBAG -> sandbag(req)
            else -> unsupported(req)
        }
    }

    // ---------------------------------------------------------------- shared

    private val KNEE = Vec3(1f, 0f, 0.15f)

    private fun ft(x: Float, z: Float, y: Float = 0f, pitch: Float = 0f, yaw: Float = 8f, knee: Vec3 = KNEE) =
        LimbPose(target = Vec3(x, y + ankleHeightAt(pitch), z), pole = knee, endPitch = pitch, endYaw = yaw)

    /** Pulls world-space hand / foot targets that are out of reach back onto the reachable sphere. */
    private fun fit(p: Pose, eq: List<EquipmentItem>): Pose {
        val sk = solve(p, eq)
        var q = p
        for (limb in Limb.entries) {
            val lp = p.limb(limb)
            val st = sk.limb(limb)
            if (!lp.ik || lp.space != TargetSpace.WORLD || lp.grounded || st.reachError < 0.15f) continue
            val max = (if (limb.isArm) Body.ARM_REACH else Body.LEG_REACH) - 0.8f
            val w = st.root + (st.end - st.root).normalized() * max
            val t = LimbPose(ik = true, target = Vec3(w.x, w.y, w.z * limb.side.sign), pole = lp.pole, endPitch = lp.endPitch, endYaw = lp.endYaw)
            q = when (limb) {
                Limb.ARM_R -> q.copy(armR = t)
                Limb.ARM_L -> q.copy(armL = t)
                Limb.LEG_R -> q.copy(legR = t)
                Limb.LEG_L -> q.copy(legL = t)
            }
        }
        return q
    }

    private class Seq(val eq: List<EquipmentItem>) {
        val keys = LinkedHashMap<String, Pose>()
        val steps = ArrayList<Step>()
        fun key(name: String, p: Pose) { keys[name] = p }
        fun go(name: String, seconds: Float, via: List<String> = emptyList()) { steps += Step(name, seconds, Easing.IN_OUT, via) }
        fun spec(req: PatternRequest, still: String, camera: Camera = Camera(yaw = 28f, pitch = 8f)) =
            MotionSpec(req.id, keys, steps, still, camera, eq, setOf(GLUTES, QUADS, HAMSTRINGS), setOf(TRAPS, CALVES, LOWER_BACK, FRONT_DELTS))
    }

    private enum class Lift { CLEAN, SNATCH, PULL, HIGH_PULL, SHRUG, DEADLIFT, CLEAN_JERK, CLEAN_PRESS, JERK, JERK_DIP, JERK_BALANCE, SNATCH_BALANCE }
    private enum class Start { FLOOR, HANG, HANG_LOW, BLOCK }
    private enum class Catch { FULL, POWER, SPLIT, MUSCLE }

    // ---------------------------------------------------------------- barbell

    private fun barbell(req: PatternRequest, v: String): MotionSpec {
        val lift = when {
            v.contains("clean-and-jerk") -> Lift.CLEAN_JERK
            v.contains("clean-and-press") -> Lift.CLEAN_PRESS
            v.contains("snatch-balance") -> Lift.SNATCH_BALANCE
            v.contains("jerk-dip") -> Lift.JERK_DIP
            v.contains("jerk-balance") -> Lift.JERK_BALANCE
            v.contains("jerk") -> Lift.JERK
            v.contains("deadlift") -> Lift.DEADLIFT
            v.contains("shrug") -> Lift.SHRUG
            v.contains("high-pull") -> Lift.HIGH_PULL
            v.contains("pull") -> Lift.PULL
            v.contains("snatch") -> Lift.SNATCH
            v.contains("clean") -> Lift.CLEAN
            else -> unsupported(req)
        }
        val snatchGrip = v.contains("snatch")
        val start = when {
            v.contains("block") -> Start.BLOCK
            v.contains("below-knee") -> Start.HANG_LOW
            v.contains("hang") || lift == Lift.SHRUG -> Start.HANG
            else -> Start.FLOOR
        }
        val catch = when {
            v.contains("split") -> Catch.SPLIT
            v.contains("muscle") -> Catch.MUSCLE
            v.contains("power") || v.contains("heaving") || lift == Lift.CLEAN_PRESS -> Catch.POWER
            else -> Catch.FULL
        }
        return Lifter(req, snatchGrip, start).sequence(lift, catch)
    }

    private class Lifter(val req: PatternRequest, val snatchGrip: Boolean, val start: Start) {
        val plateR = 22.5f
        val stance = 13f
        val grip = if (snatchGrip) 44f else 27f
        val rackGrip = 25f
        val barX = MIDFOOT * cos(8f.toRad())
        val feet = ft(0f, stance)
        val catchFeet = ft(0f, 17f, yaw = 18f, knee = Vec3(1f, 0f, 0.33f))
        val blockTop = 52f - plateR
        val eq: List<EquipmentItem> = buildList {
            add(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Keyed(Vec3(barX, plateR, 0f)), size = plateR))
            if (start == Start.BLOCK) {
                add(EquipmentItem("block_r", EquipmentKind.BOX, Mount.Fixed(Vec3(barX, 0f, 71f), yaw = 90f), size = blockTop, length = 34f))
                add(EquipmentItem("block_l", EquipmentKind.BOX, Mount.Fixed(Vec3(barX, 0f, -71f), yaw = 90f), size = blockTop, length = 34f))
            }
        }
        val dz = grip - Body.SHOULDER_IN_CHEST.z

        fun hands(g: Float, elbow: Vec3) = LimbPose.hand(Vec3(0f, 0f, g), TargetSpace.EQUIPMENT, BAR, elbow = elbow)
        val pullHands = hands(grip, Vec3(-1f, 0f, 0.3f))

        fun hingeAt(barY: Float, ahead: Float, lean: Float, effort: Float, neck: Float): Pose {
            val proto = Pose(pelvis = Vec3.ZERO, lean = lean, neck = neck, legR = feet, legL = feet, armR = pullHands, armL = pullHands,
                equipment = mapOf(BAR to Vec3(barX, barY, 0f)), effort = effort, reachAssist = true)
            val target = Vec3(barX + ahead, barY + straightArmDrop(ahead, dz, slack = 0.6f), 0f)
            return proto.shift(target - midShoulder(solve(proto.copy(reachAssist = false), eq)))
        }

        /** Trunk angle that puts the knee [kneeAhead] cm in front of the bar. */
        fun hinge(barY: Float, ahead: Float, kneeAhead: Float, effort: Float, neck: Float): Pose {
            var lo = 15f; var hi = 85f
            repeat(20) {
                val mid = (lo + hi) / 2f
                val knee = solve(hingeAt(barY, ahead, mid, effort, neck).copy(reachAssist = false), eq).limb(Limb.LEG_R).mid.x
                if (knee - barX > kneeAhead) lo = mid else hi = mid
            }
            return hingeAt(barY, ahead, (lo + hi) / 2f, effort, neck)
        }

        /** Standing (optionally on the toes at [pitch], knees bent [bend]) with straight arms; the bar hangs where the hands are. */
        fun hanging(lean: Float, pitch: Float, bend: Float, effort: Float, shrug: Float = 0f, px: Float = barX - 10f): Pose {
            val y = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, px, bend) + (ankleHeightAt(pitch) - Body.ANKLE_HEIGHT)
            val f = ft(0f, stance, pitch = pitch)
            val base = Pose(pelvis = Vec3(px, y, 0f), lean = lean, neck = -4f, scapula = Vec3(0f, shrug, 0f), legR = f, legL = f, armR = pullHands, armL = pullHands, effort = effort)
            val sh = midShoulder(solve(base, eq))
            val bx = maxOf(sh.x + 1f, barX - 1f)
            return base.copy(equipment = mapOf(BAR to Vec3(bx, sh.y - straightArmDrop(bx - sh.x, dz, slack = 0.8f), 0f)), reachAssist = true)
        }

        /** Bar at the chest, elbows high, on the toes. */
        fun highPull(pitch: Float = 28f): Pose {
            val y = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, barX - 9f, 4f) + (ankleHeightAt(pitch) - Body.ANKLE_HEIGHT)
            val f = ft(0f, stance, pitch = pitch)
            val h = hands(grip, Vec3(-0.2f, 1f, 1f))
            val base = Pose(pelvis = Vec3(barX - 9f, y, 0f), lean = -4f, neck = -2f, scapula = Vec3(0f, 3f, 0f), legR = f, legL = f, armR = h, armL = h, effort = 1f)
            val sk = solve(base, eq)
            val sh = midShoulder(sk)
            val front = sk.waist + sk.chestFrame * Vec3(17f, if (snatchGrip) 18f else 12f, 0f)
            return base.copy(equipment = mapOf(BAR to Vec3(front.x, if (snatchGrip) sh.y - 12f else sh.y - 20f, 0f)))
        }

        private fun squatFeet(drop: Float): Pair<LimbPose, LimbPose> = if (drop > 0f) catchFeet to catchFeet else feet to feet

        /** Front rack, pelvis [drop] below standing (0 = standing), balanced with the bar over midfoot. */
        fun rack(drop: Float, lean: Float, split: Boolean = false, dipOnly: Boolean = false, effort: Float = 0.7f): Pose {
            val h = hands(rackGrip, Vec3(1f, -0.25f, 0.5f))
            val (fr, fl) = if (split) splitFeet() else squatFeet(if (dipOnly) 0f else drop)
            var p = Pose(pelvis = Vec3(0f, 0f, 0f), lean = lean, neck = -3f, legR = fr, legL = fl, armR = h, armL = h, effort = effort)
            p = p.copy(pelvis = Vec3(-4f, standHip(split, if (dipOnly) 0f else drop) - (if (dipOnly) drop else 0f), 0f))
            repeat(3) {
                val sk = solve(p, eq)
                val bar = sk.waist + sk.chestFrame * Body.ANCHOR_FRONT_RACK + Vec3(7f, 1.5f, 0f)
                val targetX = if (split) 2f else barX
                p = p.copy(pelvis = p.pelvis + Vec3(targetX - bar.x, 0f, 0f), equipment = mapOf(BAR to bar))
            }
            val sk = solve(p, eq)
            return p.copy(equipment = mapOf(BAR to sk.waist + sk.chestFrame * Body.ANCHOR_FRONT_RACK + Vec3(7f, 1.5f, 0f)))
        }

        /** Bar overhead on straight arms, in line with the trunk (shoulders at ~175° flexion), balanced over the feet. */
        fun overhead(drop: Float, lean: Float, split: Boolean = false, g: Float = grip, effort: Float = 0.8f): Pose {
            val h = hands(g, Vec3(0f, -0.3f, 1f))
            val (fr, fl) = if (split) splitFeet() else squatFeet(drop)
            var p = Pose(pelvis = Vec3(-4f, standHip(split, drop), 0f), lean = lean, neck = 2f, scapula = Vec3(0f, 2f, 0f), legR = fr, legL = fl, armR = h, armL = h, effort = effort)
            val ddz = g - Body.SHOULDER_IN_CHEST.z
            val sagittal = straightArmDrop(0f, ddz, slack = 0.4f)
            fun barFor(q: Pose): Vec3 {
                val sk = solve(q, eq)
                val sh = midShoulder(sk)
                val up = sk.chestFrame.yAxis
                val ang = Math.toDegrees(kotlin.math.atan2(up.x.toDouble(), up.y.toDouble())).toFloat() + 4f
                return sh + Vec3(sin(ang.toRad()), cos(ang.toRad()), 0f) * sagittal
            }
            repeat(3) {
                val bar = barFor(p)
                val targetX = if (split) 2f else barX
                p = p.copy(pelvis = p.pelvis + Vec3(targetX - bar.x, 0f, 0f))
            }
            return p.copy(equipment = mapOf(BAR to barFor(p)))
        }

        /** Bar resting on the upper back (snatch balance start). */
        fun backRack(drop: Float): Pose {
            val h = hands(grip, Vec3(-0.9f, -1f, 0.25f))
            var p = Pose(pelvis = Vec3(-4f, standHip(false, 0f) - drop, 0f), lean = 4f, legR = feet, legL = feet, armR = h, armL = h, effort = 0.5f)
            repeat(2) {
                val sk = solve(p, eq)
                val bar = sk.waist + sk.chestFrame * Body.ANCHOR_UPPER_BACK
                p = p.copy(pelvis = p.pelvis + Vec3(barX - bar.x, 0f, 0f), equipment = mapOf(BAR to bar))
            }
            val sk = solve(p, eq)
            return p.copy(equipment = mapOf(BAR to sk.waist + sk.chestFrame * Body.ANCHOR_UPPER_BACK))
        }

        fun splitFeet(): Pair<LimbPose, LimbPose> =
            ft(34f, 13f, yaw = 6f, knee = Vec3(1f, 0f, 0.1f)) to ft(-44f, 12f, pitch = 62f, yaw = 4f, knee = Vec3(1f, -0.4f, 0.05f))

        fun standHip(split: Boolean, drop: Float): Float = if (split) {
            minOf(hipHeightOver(34f, Body.ANKLE_HEIGHT, 13f, -3f, 72f), hipHeightOver(-44f, ankleHeightAt(62f), 12f, -3f, 26f))
        } else {
            hipHeightOver(0f, Body.ANKLE_HEIGHT, if (drop > 0f) 17f else stance, -6f, 11f) - drop
        }

        /** Hold at the start: the floor, on the blocks, or standing with the bar at the thighs (hang). */
        fun startPose(): Pose = when (start) {
            Start.FLOOR -> if (snatchGrip) hinge(plateR, 1f, 13f, 0.6f, -24f) else hinge(plateR, 4f, 3f, 0.6f, -24f)
            Start.BLOCK -> hinge(52f, 2f, -6f, 0.6f, -18f)
            Start.HANG, Start.HANG_LOW -> hanging(-1f, 0f, 4f, 0.3f)
        }

        fun sequence(lift: Lift, catch: Catch): MotionSpec {
            val s = Seq(eq)
            val knee = hinge(50f, 2f, -6f, 1f, -18f)
            val thigh = hinge(if (snatchGrip) 70f else 64f, -2f, -8f, 0.9f, -10f)
            val hangLow = hinge(46f, 2f, -4f, 0.8f, -16f)
            val ext = hanging(-6f, 32f, 2f, 1f, shrug = 3f, px = barX - 12f)
            val lockout = hanging(-1f, 0f, 3f, 0.4f)
            s.key("start", startPose())
            s.key("lockout", lockout)
            s.key("knee", knee)
            s.key("thigh", thigh)
            s.key("hang_low", hangLow)
            s.key("ext", ext)
            // The pull: from the start position to triple extension.
            fun pull(): List<String> {
                when (start) {
                    Start.FLOOR -> { s.go("start", 0.6f); s.go("ext", 1.0f, listOf("knee", "thigh")) }
                    Start.BLOCK -> { s.go("start", 0.6f); s.go("ext", 0.75f, listOf("thigh")) }
                    Start.HANG -> { s.go("start", 0.5f); s.go("thigh", 0.55f); s.go("thigh", 0.15f); s.go("ext", 0.45f) }
                    Start.HANG_LOW -> { s.go("start", 0.5f); s.go("hang_low", 0.75f, listOf("thigh")); s.go("hang_low", 0.15f); s.go("ext", 0.6f, listOf("thigh")) }
                }
                return emptyList()
            }
            // Back down to the start (bar lowered along the thighs).
            fun lowerToStart(from: String) {
                when (start) {
                    Start.FLOOR -> { s.go("lockout", 0.7f); s.go("start", 1.0f, listOf("thigh", "knee")) }
                    Start.BLOCK -> { s.go("lockout", 0.7f); s.go("start", 0.8f, listOf("thigh")) }
                    else -> s.go("start", 0.7f)
                }
            }
            val drop = when (catch) { Catch.FULL -> if (snatchGrip) 50f else 48f; Catch.POWER -> 22f; Catch.MUSCLE -> 0f; Catch.SPLIT -> 0f }
            val split = catch == Catch.SPLIT
            when (lift) {
                Lift.PULL -> { pull(); lowerToStart("ext"); return s.spec(req, "ext") }
                Lift.SHRUG -> { pull(); s.go("ext", 0.2f); lowerToStart("ext"); return s.spec(req, "ext") }
                Lift.HIGH_PULL -> {
                    s.key("high", highPull())
                    pull(); s.go("high", 0.4f); s.go("high", 0.2f); s.go("ext", 0.5f); lowerToStart("ext")
                    return s.spec(req, "high")
                }
                Lift.DEADLIFT -> {
                    if (start == Start.FLOOR) { s.go("start", 0.6f); s.go("lockout", 1.5f, listOf("knee", "thigh")) } else { s.go("start", 0.6f); s.go("lockout", 1.1f, listOf("thigh")) }
                    s.go("lockout", 0.5f); lowerToStart("lockout")
                    return s.spec(req, "knee")
                }
                Lift.CLEAN, Lift.CLEAN_JERK, Lift.CLEAN_PRESS -> {
                    val cDrop = if (lift == Lift.CLEAN_PRESS) 22f else drop
                    s.key("turn", rack(cDrop * 0.4f, 8f, split, effort = 0.9f).let { r -> r.copy(equipment = r.equipment.mapValues { it.value + Vec3(1f, -6f, 0f) }) })
                    s.key("catch", rack(cDrop, if (cDrop > 30f) 24f else 14f, split, effort = 1f))
                    s.key("rack", rack(0f, 2f, effort = 0.5f))
                    s.key("rack_low", rack(0f, 2f, effort = 0.4f).let { r -> r.copy(equipment = r.equipment.mapValues { it.value + Vec3(10f, -18f, 0f) }) })
                    pull()
                    s.go("catch", 0.5f, listOf("turn"))
                    s.go("catch", 0.3f)
                    s.go("rack", if (cDrop > 30f) 1.1f else 0.7f)
                    s.go("rack", 0.3f)
                    if (lift == Lift.CLEAN_JERK) {
                        s.key("dip", rack(10f, 3f, dipOnly = true, effort = 0.8f))
                        s.key("drive", overhead(0f, 0f).let { o -> rackToward(o, 0.35f) })
                        s.key("jerk", overhead(0f, 2f, split = true, effort = 1f))
                        s.key("oh", overhead(0f, 0f, effort = 0.5f))
                        s.go("dip", 0.4f); s.go("drive", 0.22f); s.go("jerk", 0.3f); s.go("jerk", 0.3f); s.go("oh", 0.7f); s.go("oh", 0.3f); s.go("rack", 0.7f, listOf("drive"))
                    } else if (lift == Lift.CLEAN_PRESS) {
                        s.key("oh", overhead(0f, 0f, g = rackGrip, effort = 1f))
                        s.go("oh", 1.0f); s.go("oh", 0.3f); s.go("rack", 1.0f)
                    }
                    s.go("rack_low", 0.4f)
                    s.go("lockout", 0.45f)
                    lowerToStart("lockout")
                    return s.spec(req, "catch")
                }
                Lift.SNATCH -> {
                    s.key("high", highPull())
                    s.key("catch", overhead(drop, if (drop > 30f) 12f else 8f, split, effort = 1f))
                    s.key("oh", overhead(0f, 0f, effort = 0.5f))
                    s.key("down", highPull(0f).let { h -> h.copy(equipment = h.equipment.mapValues { it.value + Vec3(14f, 4f, 0f) }, effort = 0.3f) })
                    pull()
                    if (catch == Catch.MUSCLE) { s.go("high", 0.35f); s.go("oh", 0.5f) } else { s.go("catch", if (drop > 30f) 0.75f else 0.55f, listOf("high")); s.go("catch", 0.35f); s.go("oh", if (drop > 30f) 1.2f else 0.7f) }
                    s.go("oh", 0.4f)
                    s.go("lockout", 1.0f, listOf("down"))
                    lowerToStart("lockout")
                    return s.spec(req, if (catch == Catch.MUSCLE) "high" else "catch")
                }
                Lift.SNATCH_BALANCE -> {
                    val heaving = req.id.contains("heaving")
                    s.key("back", backRack(0f))
                    s.key("dip", backRack(9f))
                    s.key("drive", backRack(0f).let { b -> b.copy(legR = ft(0f, stance, pitch = 26f), legL = ft(0f, stance, pitch = 26f), pelvis = b.pelvis + Vec3(0f, 4f, 0f), equipment = b.equipment.mapValues { it.value + Vec3(0f, 10f, 0f) }) })
                    s.key("catch", overhead(if (heaving) 24f else 50f, if (heaving) 8f else 12f, effort = 1f))
                    s.key("oh", overhead(0f, 0f, effort = 0.5f))
                    s.go("back", 0.5f); s.go("dip", 0.4f)
                    if (heaving) { s.go("drive", 0.25f) }
                    s.go("catch", if (heaving) 0.5f else 0.95f, if (heaving) emptyList() else listOf("drive"))
                    s.go("catch", 0.4f); s.go("oh", 1.0f); s.go("oh", 0.3f); s.go("back", 0.9f)
                    return s.spec(req, "catch")
                }
                Lift.JERK, Lift.JERK_DIP, Lift.JERK_BALANCE -> {
                    val balance = lift == Lift.JERK_BALANCE
                    s.key("rack", rack(0f, 2f, split = balance, effort = 0.5f))
                    s.key("dip", rack(10f, 3f, split = balance, dipOnly = true, effort = 0.8f))
                    s.key("drive", rack(0f, 0f, split = balance, effort = 1f).let { r ->
                        if (balance) r else r.copy(legR = ft(0f, stance, pitch = 30f), legL = ft(0f, stance, pitch = 30f), pelvis = r.pelvis + Vec3(0f, ankleHeightAt(30f) - Body.ANKLE_HEIGHT, 0f),
                            equipment = r.equipment.mapValues { it.value + Vec3(0f, ankleHeightAt(30f) - Body.ANKLE_HEIGHT + 1f, 0f) })
                    })
                    s.go("rack", 0.6f); s.go("dip", 0.45f); s.go("drive", 0.25f)
                    if (lift == Lift.JERK_DIP) {
                        s.go("drive", 0.15f); s.go("rack", 0.6f)
                        return s.spec(req, "dip")
                    }
                    s.key("catch", overhead(if (split) 0f else 14f, 3f, split || balance, effort = 1f))
                    s.key("oh", overhead(0f, 0f, split = balance, effort = 0.5f))
                    s.go("catch", 0.3f); s.go("catch", 0.3f); s.go("oh", 0.6f); s.go("oh", 0.3f); s.go("rack", 0.8f)
                    return s.spec(req, "catch")
                }
            }
        }

        /** [o] with the bar only [t] of the way from the front rack to overhead (the drive off the shoulders). */
        fun rackToward(o: Pose, t: Float): Pose {
            val r = rack(0f, 0f)
            val rb = r.equipment.getValue(BAR)
            val ob = o.equipment.getValue(BAR)
            val f = ft(0f, stance, pitch = 30f)
            val lift = ankleHeightAt(30f) - Body.ANKLE_HEIGHT
            val h = hands(rackGrip + (grip - rackGrip) * t, Vec3(0.6f, -0.6f, 0.6f))
            return r.copy(pelvis = r.pelvis + Vec3(0f, lift, 0f), legR = f, legL = f, armR = h, armL = h,
                equipment = mapOf(BAR to lerp(rb, ob, t) + Vec3(0f, lift, 0f)), effort = 1f)
        }
    }

    // ---------------------------------------------------------------- kettlebell / dumbbell

    private fun bells(req: PatternRequest, v: String): MotionSpec {
        val kb = req.implement == Implement.KETTLEBELL
        val side = sideOf(req.params)
        val sumo = v.contains("sumo-high-pull")
        val double = !sumo && (side != SideMode.ONE)
        val alternate = side == SideMode.ALTERNATE
        val lift = when {
            sumo -> "sumo"
            v.contains("clean-and-press") -> "clean_press"
            v.contains("clean") -> "clean"
            v.contains("jerk") -> "jerk"
            v.contains("snatch") -> "snatch"
            else -> unsupported(req)
        }
        val stance = if (sumo) 27f else 15f
        val eq = buildList {
            if (sumo) {
                add(EquipmentItem("kb", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HANDS), size = 10f))
            } else {
                fun bell(id: String, a: BodyAnchor) = if (kb) EquipmentItem(id, EquipmentKind.KETTLEBELL, Mount.Anchored(a), length = 1f) else EquipmentItem(id, EquipmentKind.DUMBBELL, Mount.Anchored(a))
                add(bell("bell_r", BodyAnchor.HAND_R))
                if (double) add(bell("bell_l", BodyAnchor.HAND_L))
            }
        }
        val feet = ft(0f, stance, yaw = if (sumo) 28f else 12f, knee = Vec3(1f, 0f, if (sumo) 0.5f else 0.22f))
        val standY = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, -2f, 5f)
        val free = LimbPose.armFk(10f, 32f, 20f)
        fun body(drop: Float, lean: Float, px: Float = -4f, pitch: Float = 0f, effort: Float = 0.6f): Pose {
            val f = if (pitch > 0f) ft(0f, stance, pitch = pitch, yaw = 12f) else feet
            return Pose(pelvis = Vec3(px - drop * 0.4f, standY - drop + (ankleHeightAt(pitch) - Body.ANKLE_HEIGHT), 0f), lean = lean, neck = -lean * 0.3f, legR = f, legL = f, armR = free, armL = free, effort = effort)
        }
        fun withHands(p: Pose, both: Boolean, at: (Vec3) -> Vec3, elbow: Vec3, lateral: Float): Pose {
            val sh = midShoulder(solve(p, eq))
            val h = at(sh)
            val arm = LimbPose.hand(Vec3(h.x, h.y, lateral), elbow = elbow)
            return if (both) p.copy(armR = arm, armL = arm) else p.copy(armR = arm)
        }
        val both = double || sumo
        val lat = if (sumo) 4f else if (kb) 9f else 20f
        // Positions.
        val hike = withHands(body(30f, 52f, effort = 0.7f), both, { Vec3(-10f, if (kb) 44f else 52f, 0f) }, Vec3(-1f, 0f, 0.2f), if (kb) 6f else 16f)
        val floorGrab = withHands(body(if (sumo) 48f else 44f, if (sumo) 40f else 56f, effort = 0.6f), both, { Vec3(if (sumo) 6f else 10f, if (sumo) 23f else 9f, 0f) }, Vec3(-1f, 0f, 0.4f), if (sumo) lat else 8f)
        val pull = withHands(body(0f, -2f, pitch = 22f, effort = 1f), both, { sh -> sh + Vec3(18f, -36f, 0f) }, Vec3(-0.4f, 0.6f, 1f), lat)
        val rack = withHands(body(0f, 1f, effort = 0.5f), both, { sh -> sh + Vec3(17f, -12f, 0f) }, Vec3(0.2f, -1f, 0.4f), if (kb) 13f else 21f)
        val dip = withHands(body(10f, 3f, effort = 0.8f), both, { sh -> sh + Vec3(17f, -12f, 0f) }, Vec3(0.2f, -1f, 0.4f), if (kb) 13f else 21f)
        val press = withHands(body(0f, 0f, effort = 1f), both, { sh -> sh + Vec3(18f, 28f, 0f) }, Vec3(0.3f, -0.6f, 1f), 19f)
        val drive = withHands(body(0f, 0f, pitch = 28f, effort = 1f), both, { sh -> sh + Vec3(8f, 22f, 0f) }, Vec3(0.2f, -0.6f, 1f), 17f)
        val catchOh = withHands(body(14f, 4f, effort = 1f), both, { sh -> sh + Vec3(9f, 57f, 0f) }, Vec3(0f, -0.3f, 1f), 21f)
        val oh = withHands(body(0f, 0f, effort = 0.6f), both, { sh -> sh + Vec3(8f, 57f, 0f) }, Vec3(0f, -0.3f, 1f), 21f)
        val hang = withHands(body(0f, 2f, effort = 0.3f), both, { sh -> sh + Vec3(6f, -58f, 0f) }, Vec3(-1f, 0f, 0.3f), if (kb) 12f else 20f)
        val chin = withHands(body(0f, -2f, pitch = 20f, effort = 1f), true, { sh -> sh + Vec3(14f, -6f, 0f) }, Vec3(-0.2f, 1f, 1f), 4f)
        val s = Seq(eq)
        val keys = linkedMapOf("press" to press, "hike" to hike, "floor" to floorGrab, "pull" to pull, "rack" to rack, "dip" to dip, "drive" to drive, "catch" to catchOh, "oh" to oh, "hang" to hang, "chin" to chin)
        val steps = ArrayList<Step>()
        fun go(n: String, t: Float, via: List<String> = emptyList()) { steps += Step(n, t, Easing.IN_OUT, via) }
        val start = if (kb) "hike" else if (v.contains("snatch")) "floor" else "hang"
        var still = "rack"
        when (lift) {
            "sumo" -> { go("floor", 0.5f); go("chin", 0.6f, listOf("pull")); go("chin", 0.25f); go("floor", 0.9f, listOf("pull")); still = "chin" }
            "clean" -> {
                if (kb) { go("hang", 0.4f); go("hike", 0.5f); go("rack", 0.6f, listOf("pull")); go("rack", 0.5f); go("hike", 0.6f, listOf("pull")); go("hang", 0.5f) } else {
                    go("hang", 0.5f); go("hike", 0.5f); go("rack", 0.55f, listOf("pull")); go("rack", 0.5f); go("hang", 0.7f)
                }
            }
            "clean_press" -> {
                go(start, 0.4f); go("rack", 0.6f, listOf("pull")); go("rack", 0.3f); go("oh", 0.9f, listOf("press")); go("oh", 0.3f); go("rack", 0.9f, listOf("press")); go(start, 0.7f, listOf("pull")); still = "oh"
            }
            "jerk" -> { go("rack", 0.6f); go("dip", 0.4f); go("drive", 0.22f); go("catch", 0.28f); go("oh", 0.5f); go("oh", 0.3f); go("rack", 0.8f, listOf("press")); still = "catch" }
            "snatch" -> {
                if (kb) { go("hike", 0.5f); go("oh", 0.75f, listOf("pull")); go("oh", 0.45f); go("hike", 0.75f, listOf("pull")) } else {
                    go("floor", 0.5f); go("oh", 0.8f, listOf("pull")); go("oh", 0.45f); go("floor", 1.0f, listOf("pull"))
                }
                still = "pull"
            }
        }
        var k: Map<String, Pose> = keys
        var seq: List<Step> = steps
        if (alternate) {
            // Alternating: the right arm leads one rep, then the left, mirrored.
            val shared = emptySet<String>()
            val single = keys.mapValues { (_, p) -> p.copy(armL = free) }
            val alt = alternate(single, steps, shared)
            k = alt.first.mapValues { (name, p) ->
                // Both hands keep their bells: the resting arm holds its bell in the rack.
                val resting = LimbPose.hand(Vec3(15.5f, 9.5f, 13f), TargetSpace.CHEST, elbow = Vec3(0.2f, -1f, 0.4f))
                if (name.endsWith("_l")) p.copy(armR = resting) else p.copy(armL = resting)
            }
            seq = alt.second
        }
        val used = seq.flatMap { listOf(it.pose) + it.via }.toSet()
        return MotionSpec(req.id, k.filterKeys { it in used }.mapValues { fit(it.value, eq) }, seq, still, Camera(yaw = 30f, pitch = 8f), eq,
            setOf(GLUTES, HAMSTRINGS), setOf(FRONT_DELTS, SIDE_DELTS, TRAPS, QUADS, TRICEPS))
    }

    // ---------------------------------------------------------------- sandbag

    private fun sandbag(req: PatternRequest): MotionSpec {
        val eq = listOf(EquipmentItem("bag", EquipmentKind.SANDBAG, Mount.Anchored(BodyAnchor.HANDS, Vec3(0f, -6f, 0f))))
        val stance = 19f
        val feet = ft(0f, stance, yaw = 20f, knee = Vec3(1f, 0f, 0.4f))
        val standY = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, -3f, 5f)
        fun body(drop: Float, lean: Float, pitch: Float = 0f, effort: Float = 0.6f): Pose {
            val f = if (pitch > 0f) ft(0f, stance, pitch = pitch, yaw = 20f) else feet
            return Pose(pelvis = Vec3(-6f - drop * 0.3f, standY - drop + (ankleHeightAt(pitch) - Body.ANKLE_HEIGHT), 0f), lean = lean, neck = -lean * 0.3f, legR = f, legL = f, effort = effort)
        }
        fun hold(p: Pose, at: (Skeleton) -> Vec3, elbow: Vec3): Pose {
            val sk = solve(p, eq)
            val h = at(sk)
            return p.arms(LimbPose.hand(Vec3(h.x, h.y, 16f), elbow = elbow))
        }
        val floor = hold(body(44f, 54f), { Vec3(14f, 22f, 0f) }, Vec3(-1f, 0f, 0.5f))
        val lap = hold(body(44f, 20f, effort = 0.8f), { sk -> Vec3(sk.pelvis.x + 34f, sk.pelvis.y + 20f, 0f) }, Vec3(-0.5f, -1f, 0.6f))
        val pop = hold(body(0f, -4f, pitch = 20f, effort = 1f), { sk -> midShoulder(sk) + Vec3(26f, -24f, 0f) }, Vec3(-0.3f, -1f, 0.8f))
        val catch = hold(body(20f, 10f, effort = 0.9f), { sk -> midShoulder(sk) + Vec3(24f, -22f, 0f) }, Vec3(-0.3f, -1f, 0.8f))
        val stand = hold(body(0f, 0f, effort = 0.5f), { sk -> midShoulder(sk) + Vec3(24f, -22f, 0f) }, Vec3(-0.3f, -1f, 0.8f))
        val keys = mapOf("floor" to floor, "lap" to lap, "pop" to pop, "catch" to catch, "stand" to stand)
        val seq = listOf(
            Step("floor", 0.5f), Step("lap", 0.7f), Step("lap", 0.25f), Step("pop", 0.35f), Step("catch", 0.3f), Step("stand", 0.6f),
            Step("stand", 0.4f), Step("lap", 0.9f), Step("floor", 0.7f),
        )
        return MotionSpec(req.id, keys.mapValues { fit(it.value, eq) }, seq, "pop", Camera(yaw = 28f, pitch = 8f), eq, setOf(GLUTES, QUADS), setOf(HAMSTRINGS, LOWER_BACK, TRAPS))
    }
}
