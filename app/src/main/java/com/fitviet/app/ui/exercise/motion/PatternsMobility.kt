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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Mobility, stretching and foam-rolling patterns (holds that breathe, flows, rolling).
 *
 * Mobility work is mostly one-off positions, so every catalog row has its own recipe (the variant
 * word is the catalog key), built from a few blocks:
 * - **settle**: drops (or lifts) a floor pose until the lowest body surface touches the floor (or a
 *   foam roller / bench top), using the body's real ellipsoid and capsule extents, so authors give
 *   anatomical angles (FK) and the solver finds the height;
 * - **hold**: an authored key pose plus a breathing variant ([breathingSequence]) — the stretch
 *   deepens a little on the exhale;
 * - **flow**: 2–4 key poses played in a loop (cat-cow, inchworm, swings), **circle**: a closed path
 *   through via-poses at constant speed (arm / hip / knee / ankle circles);
 * - **roll**: the body slides back and forth over a fixed foam roller with planted hands / feet.
 * Unilateral rows work the right (camera-side) limb; alternating rows play both sides.
 */
internal object MobilityPatterns {

    fun build(req: PatternRequest): MotionSpec {
        val recipe = recipes[req.variant] ?: unsupported(req)
        val r = recipe(req)
        var keys = r.keys
        var seq = r.seq
        if (r.alternate && sideOf(req.params) == SideMode.ALTERNATE) {
            val (k, s) = alternate(keys, seq, r.shared)
            keys = k
            seq = s
        }
        return MotionSpec(
            id = req.id,
            keyframes = keys,
            sequence = seq,
            staticPose = r.static,
            camera = r.camera,
            equipment = r.eq,
            primary = r.primary,
            secondary = r.secondary,
        )
    }

    fun variantOf(row: MotionRow): String? = row.key.takeIf { it in recipes }

    // ================================================================== recipe model

    private class Rec(
        val keys: Map<String, Pose>,
        val seq: List<Step>,
        val static: String,
        val camera: Camera = Camera(),
        val eq: List<EquipmentItem> = emptyList(),
        val primary: Set<MuscleRegion> = setOf(HAMSTRINGS),
        val secondary: Set<MuscleRegion> = emptySet(),
        /** Alternating rows mirror the rep (poses in [shared] are symmetric and not duplicated). */
        val alternate: Boolean = false,
        val shared: Set<String> = emptySet(),
    )

    /** A held stretch: [a] is the position, [b] the exhale (a touch deeper). */
    private fun hold(
        a: Pose, b: Pose, camera: Camera = Camera(), eq: List<EquipmentItem> = emptyList(),
        primary: Set<MuscleRegion> = setOf(HAMSTRINGS), secondary: Set<MuscleRegion> = emptySet(), seconds: Float = 4.4f,
    ) = Rec(mapOf("hold" to a, "deep" to b), breathingSequence("hold", "deep", seconds), "deep", camera, eq, primary, secondary)

    /** Back-and-forth between two poses with easing at both ends (swings, flows of two positions). */
    private fun flow2(
        a: Pose, b: Pose, there: Float, back: Float = there, pause: Float = 0.25f, camera: Camera = Camera(), eq: List<EquipmentItem> = emptyList(),
        primary: Set<MuscleRegion> = setOf(HAMSTRINGS), secondary: Set<MuscleRegion> = emptySet(), static: String = "b", alternate: Boolean = false,
        viaThere: List<Pair<String, Pose>> = emptyList(), viaBack: List<String> = viaThere.map { it.first }.reversed(),
    ): Rec {
        val keys = LinkedHashMap<String, Pose>()
        keys["a"] = a
        keys["b"] = b
        for ((n, p) in viaThere) keys[n] = p
        return Rec(
            keys,
            listOf(Step("a", pause), Step("b", there, Easing.IN_OUT, viaThere.map { it.first }), Step("b", pause), Step("a", back, Easing.IN_OUT, viaBack)),
            static, camera, eq, primary, secondary, alternate,
        )
    }

    /** A closed loop through [points] at constant speed (circles). */
    private fun circle(
        points: List<Pose>, seconds: Float, camera: Camera = Camera(), eq: List<EquipmentItem> = emptyList(),
        primary: Set<MuscleRegion> = setOf(SIDE_DELTS), secondary: Set<MuscleRegion> = emptySet(),
    ): Rec {
        val keys = LinkedHashMap<String, Pose>()
        points.forEachIndexed { i, p -> keys["c$i"] = p }
        val via = (1 until points.size).map { "c$it" }
        return Rec(keys, listOf(Step("c0", seconds, Easing.LINEAR, via)), "c0", camera, eq, primary, secondary)
    }

    // ================================================================== limb shorthands

    private val HANG = LimbPose.armFk(flex = 3f, abd = 8f, bend = 10f)

    private fun arm(flex: Float, abd: Float = 6f, bend: Float = 8f, rot: Float = 0f, pron: Float = 0f) =
        LimbPose.armFk(flex = flex, abd = abd, bend = bend, rot = rot, pronation = pron)

    /** FK leg in the pelvis frame: hip flexion / abduction / internal rotation, knee bend; the foot is set by [autoFeet]. */
    private fun leg(flex: Float, abd: Float = 0f, bend: Float = 0f, rot: Float = 0f) =
        LimbPose(ik = false, flex = flex, abd = abd, bend = bend, rot = rot)

    private fun foot(x: Float, z: Float, yaw: Float = 8f, pitch: Float = 0f, knee: Vec3 = Vec3(1f, 0f, 0.15f)) = LimbPose.foot(x, z, yaw, pitch, knee)

    /** A hand reaching a world point (lateral z: + = outwards, mirrored per side). */
    private fun handTo(w: Vec3, side: Side, elbow: Vec3 = Vec3(-1f, -0.3f, 0.2f)) = LimbPose.hand(Vec3(w.x, w.y, w.z * side.sign), elbow = elbow)

    private fun Pose.withArm(side: Side, l: LimbPose) = if (side == Side.RIGHT) copy(armR = l) else copy(armL = l)
    private fun Pose.withLeg(side: Side, l: LimbPose) = if (side == Side.RIGHT) copy(legR = l) else copy(legL = l)

    private fun sk(p: Pose, eq: List<EquipmentItem> = emptyList()) = PoseSolver.solve(p, eq)

    private fun arm(s: Skeleton, side: Side) = s.limb(if (side == Side.RIGHT) Limb.ARM_R else Limb.ARM_L)
    private fun leg(s: Skeleton, side: Side) = s.limb(if (side == Side.RIGHT) Limb.LEG_R else Limb.LEG_L)

    /** Sets a hand's IK target to a point of the solved pose (e.g. on the other arm's elbow, on an ankle). */
    private fun Pose.handOn(side: Side, eq: List<EquipmentItem> = emptyList(), elbow: Vec3 = Vec3(-1f, -0.3f, 0.2f), at: (Skeleton) -> Vec3): Pose =
        withArm(side, handTo(at(sk(this, eq)), side, elbow))

    // ================================================================== floor contact

    private fun Mat3.extentY(a: Float, b: Float, c: Float): Float {
        val x = a * m10; val y = b * m11; val z = c * m12
        return sqrt(x * x + y * y + z * z)
    }

    /**
     * The lowest point of the body's surface (ellipsoids of the trunk and head, limb capsules, the
     * foot). [skip] limbs are left out (planted IK hands / feet that are placed afterwards).
     */
    private fun lowest(s: Skeleton, skip: Set<Limb> = emptySet()): Float {
        var m = Float.MAX_VALUE
        fun e(c: Vec3, f: Mat3, a: Float, b: Float, cz: Float) { m = minOf(m, c.y - f.extentY(a, b, cz)) }
        fun cap(a: Vec3, ra: Float, b: Vec3, rb: Float) { m = minOf(m, a.y - ra, b.y - rb) }
        val base = s.pelvisFrame; val lum = s.lumbarFrame; val chest = s.chestFrame
        e(s.pelvis + base * Vec3(-1f, 2f, 0f), base, 10.8f, 10.5f, 13.6f)
        for (k in floatArrayOf(1f, -1f)) e(s.pelvis + base * Vec3(-7f, -2.8f, 6.6f * k), base, 7.4f, 9.2f, 7.2f)
        e(s.pelvis + lum * Vec3(0.5f, 12f, 0f), lum, 10f, 13f, 12.2f)
        e(s.waist + chest * Vec3(0.5f, 13f, 0f), chest, 12.2f, 16.8f, 17.8f)
        e(s.head, s.headFrame, 9.8f, 11.2f, 8.3f)
        for (l in Limb.entries) {
            if (l in skip) continue
            val st = s.limb(l)
            if (l.isArm) {
                cap(st.root, 7f, st.mid, 4.5f)
                cap(st.mid, 4.5f, st.wrist, 2.8f)
                m = minOf(m, st.end.y - 3f)
            } else {
                cap(st.root, 9.6f, st.mid, 5.5f)
                cap(st.mid, 5.2f, st.end, 3f)
                for (q in arrayOf(Body.HEEL, Body.BALL, Body.TOE)) m = minOf(m, (st.end + st.endFrame * q).y)
            }
        }
        return m
    }

    /** A world point as a lateral target in the pose's pelvis frame (so it rides with the body). */
    private fun toPelvis(p: Pose, w: Vec3, side: Side): Vec3 {
        val s = sk(p)
        val f = s.pelvisFrame
        val d = w - s.pelvis
        val local = Vec3(f.xAxis dot d, f.yAxis dot d, f.zAxis dot d)
        return Vec3(local.x, local.y, local.z * side.sign)
    }

    /** Moves the pose up / down so its lowest surface rests at [floor]. */

    private fun ikLimbs(p: Pose): Set<Limb> = Limb.entries.filterTo(HashSet()) { p.limb(it).ik }

    private fun settle(p: Pose, eq: List<EquipmentItem> = emptyList(), floor: Float = 0f, skip: Set<Limb> = ikLimbs(p)): Pose {
        var q = p
        repeat(2) { q = q.shift(Vec3(0f, floor - lowest(sk(q, eq), skip), 0f)) }
        return q
    }

    /** Points the FK feet so each ankle sits at [dorsi] degrees (− = pointed toes): lying and kneeling legs. */
    private fun autoFeet(p: Pose, eq: List<EquipmentItem> = emptyList(), dorsi: Float = -20f): Pose {
        val s = sk(p, eq)
        fun fix(l: LimbPose, st: LimbState, side: Side): LimbPose {
            if (l.ik) return l
            val up = st.mid - st.end
            if (up.x * up.x + up.y * up.y < 1f) return l
            val ts = atan2(up.y, up.x).toDeg()
            // Toes point the way the knee faces: the foot is the shank turned towards the front.
            val front = st.bendDir
            val sign = if ((Vec3(-up.y, up.x, 0f) dot front) >= 0f) 1f else -1f
            val tf = ts - sign * (90f - dorsi)
            return l.copy(endPitch = -tf, endYaw = if (side == Side.RIGHT) l.endYaw else l.endYaw)
        }
        return p.copy(legR = fix(p.legR, s.limb(Limb.LEG_R), Side.RIGHT), legL = fix(p.legL, s.limb(Limb.LEG_L), Side.LEFT))
    }

    /** Settles and points the feet (twice, as the feet change the lowest point). */
    private fun ground(p: Pose, eq: List<EquipmentItem> = emptyList(), dorsi: Float = -20f, floor: Float = 0f, skip: Set<Limb> = ikLimbs(p)): Pose {
        var q = autoFeet(p, eq, dorsi)
        q = settle(q, eq, floor, skip)
        q = autoFeet(q, eq, dorsi)
        return settle(q, eq, floor, skip)
    }

    /** Hands planted on the floor at [dx] in front of each shoulder and [z] lateral. */
    private fun Pose.handsDown(dx: Float, z: Float, eq: List<EquipmentItem> = emptyList(), y: Float = 3.5f, elbow: Vec3 = Vec3(-1f, 0f, 0.3f), sides: List<Side> = listOf(Side.RIGHT, Side.LEFT)): Pose {
        val s = sk(this, eq)
        var q = this
        for (side in sides) {
            val sh = s.shoulders[if (side == Side.RIGHT) 0 else 1]
            q = q.withArm(side, LimbPose.hand(reachableFloor(sh, side, dx, z, y), elbow = elbow))
        }
        return q
    }

    /** A floor point [dx] ahead of the shoulder at lateral [z], pulled in towards the shoulder until a near-straight arm reaches it. */
    private fun reachableFloor(sh: Vec3, side: Side, dx: Float, z: Float, y: Float): Vec3 {
        val r = Body.ARM_REACH - 1.2f
        val h = sh.y - y
        val dz = z - sh.z * side.sign
        val d = sqrt((r * r - h * h - dz * dz).coerceAtLeast(0f))
        return Vec3(sh.x + dx.coerceIn(-d, d), y, z)
    }

    /** Shifts the pose so the mid-shoulder lands on [target] (hands planted under it). */
    private fun Pose.shouldersAt(target: Vec3, eq: List<EquipmentItem> = emptyList()) = shift(target - midShoulder(sk(this, eq)))

    // ================================================================== base positions

    private fun stand(stance: Float = 11f, x: Float = 0f, bend: Float = 4f, toe: Float = 8f): Pose {
        val f = foot(0f, stance, toe)
        return Pose(pelvis = Vec3(x, hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, x, bend), 0f), lean = 1f, legR = f, legL = f, armR = HANG, armL = HANG)
    }

    /** Standing on the left leg (the right one is free), pelvis over the stance foot. */
    private fun standOnLeft(right: LimbPose, x: Float = 0f, bend: Float = 5f): Pose {
        val shift = 4f
        val ankleZ = 9f
        val dz = ankleZ - (Body.HIP_HALF + shift)
        val r = legReach(bend)
        val y = Body.ANKLE_HEIGHT + sqrt(r * r - x * x - dz * dz)
        return Pose(pelvis = Vec3(x, y, -shift), lean = 1f, legL = foot(0f, ankleZ, 8f), legR = right, armR = HANG, armL = HANG)
    }

    // ================================================================== recipes

    private val recipes: Map<String, (PatternRequest) -> Rec> by lazy {
        mapOf(
            // --- standing ---
            "ankle-circles" to { _ -> ankleCircles() },
            "arm-circles" to { _ -> armCircles() },
            "arm-swings" to { _ -> armSwings() },
            "calf-stretch-hands-against-wall" to { _ -> wallCalf(soleus = false) },
            "standing-soleus-stretch" to { _ -> wallCalf(soleus = true) },
            "chest-and-front-of-shoulder-stretch" to { _ -> behindBack(stick = true) },
            "standing-biceps-stretch" to { _ -> behindBack(stick = false) },
            "deep-squat-hold" to { _ -> deepSquat() },
            "doorway-chest-stretch" to { _ -> doorway() },
            "elbow-circles" to { _ -> elbowCircles() },
            "elbows-back-chest-stretch" to { _ -> elbowsBack() },
            "front-to-back-leg-swings" to { _ -> legSwingFront() },
            "side-to-side-leg-swings" to { _ -> legSwingSide() },
            "heel-elevated-calf-stretch" to { _ -> heelElevatedCalf() },
            "knee-circles" to { _ -> kneeCircles() },
            "one-arm-wall-lat-stretch" to { _ -> wallLat() },
            "overhead-arm-swings" to { _ -> overheadSwings() },
            "rear-foot-elevated-quad-stretch" to { _ -> rearFootQuad() },
            "shoulder-rolls" to { _ -> shoulderRolls() },
            "shoulder-stretch" to { _ -> crossBody() },
            "standing-forward-fold" to { _ -> forwardFold() },
            "standing-hamstring-stretch" to { _ -> standingHamstring() },
            "standing-hip-circles" to { _ -> hipCircles() },
            "standing-lateral-stretch" to { _ -> lateralStretch() },
            "standing-overhead-reach" to { _ -> overheadReach() },
            "standing-quad-stretch" to { _ -> standingQuad() },
            "standing-torso-rotation-with-ball" to { _ -> torsoTwist(ball = true) },
            "standing-torso-twist" to { _ -> torsoTwist(ball = false) },
            "stick-shoulder-dislocates" to { _ -> dislocates() },
            "triceps-stretch" to { _ -> tricepsStretch() },
            "upper-back-stretch" to { _ -> upperBack() },
            "wall-angel" to { _ -> wallAngel() },
            "wrist-circles" to { _ -> wristCircles() },
            "90-90-hip-switch" to { _ -> hipSwitch9090() },
            "butterfly-stretch" to { _ -> butterfly(fold = false) },
            "groin-and-back-stretch" to { _ -> butterfly(fold = true) },
            "chair-spinal-twist" to { _ -> chairTwist() },
            "chin-to-chest-stretch" to { _ -> neckSeated("chin") },
            "isometric-neck-hold" to { _ -> neckSeated("iso") },
            "neck-side-stretch" to { _ -> neckSeated("side") },
            "seated-side-bend-stretch" to { _ -> seatedSideBend() },
            "foam-roll-calves" to { _ -> rollSeatedLeg(calf = true) },
            "foam-roll-hamstrings" to { _ -> rollSeatedLeg(calf = false) },
            "foam-roll-glutes" to { _ -> rollGlutes() },
            "foot-arch-roll" to { _ -> footArch() },
            "seated-calf-stretch" to { _ -> longSitFold(strap = true, single = true) },
            "seated-forward-fold" to { _ -> longSitFold(strap = false, single = false) },
            "seated-single-leg-hamstring-stretch" to { _ -> longSitFold(strap = false, single = true) },
            "seated-spinal-twist" to { _ -> seatedTwist() },
            "seated-straddle-stretch" to { _ -> straddle() },
            "90-90-hamstring-stretch" to { _ -> hamstring9090() },
            "bench-lying-quad-stretch" to { _ -> benchQuad() },
            "foam-roll-lower-back" to { _ -> rollBack(upper = false) },
            "foam-roll-upper-back" to { _ -> rollBack(upper = true) },
            "foam-roller-thoracic-extension" to { _ -> thoracicExtension() },
            "hamstring-stretch" to { _ -> strapLeg(flex = 78f, abd = 0f) },
            "lying-adductor-stretch-with-strap" to { _ -> strapLeg(flex = 58f, abd = 44f) },
            "lying-it-band-glute-stretch" to { _ -> strapLeg(flex = 62f, abd = -22f) },
            "happy-baby-pose" to { _ -> happyBaby() },
            "knees-to-chest-stretch" to { _ -> kneesToChest(both = true) },
            "single-knee-to-chest-stretch" to { _ -> kneesToChest(both = false) },
            "lying-figure-4-glute-stretch" to { _ -> figure4() },
            "supine-spinal-twist" to { _ -> supineTwist() },
            "supine-windmill" to { _ -> supineWindmill() },
            "cobra-stretch" to { _ -> cobra() },
            "foam-roll-quads" to { _ -> rollQuads() },
            "foam-roll-adductors" to { _ -> rollAdductors() },
            "pigeon-pose" to { _ -> pigeon() },
            "prone-quad-stretch-with-strap" to { _ -> proneQuadStrap() },
            "prone-scorpion" to { _ -> scorpion() },
            "foam-roll-it-band" to { _ -> rollSide("it") },
            "foam-roll-lats" to { _ -> rollSide("lats") },
            "foam-roll-peroneals" to { _ -> rollSide("peroneals") },
            "open-book-thoracic-rotation" to { _ -> openBook() },
            "quad-stretch" to { _ -> sideQuad() },
            "side-lying-groin-stretch" to { _ -> sideGroin() },
            "side-lying-side-body-stretch" to { _ -> sideBody() },
            "sleeper-stretch" to { _ -> sleeper() },
            "all-fours-quad-stretch" to { _ -> allFoursQuad() },
            "cat-cow" to { _ -> catCow(hold = false) },
            "cat-stretch" to { _ -> catCow(hold = true) },
            "foam-roll-shins" to { _ -> rollShins() },
            "frog-stretch" to { _ -> frog() },
            "quadruped-hip-circles" to { _ -> quadHipCircles() },
            "thread-the-needle" to { _ -> threadNeedle() },
            "camel-pose" to { _ -> camel() },
            "childs-pose" to { _ -> childsPose() },
            "kneeling-forearm-stretch" to { _ -> forearmStretch() },
            "stability-ball-chest-stretch" to { _ -> ballChest() },
            "couch-stretch" to { _ -> couch() },
            "kneeling-hip-flexor-stretch" to { _ -> kneelingHipFlexor() },
            "knee-to-wall-ankle-mobilization" to { _ -> kneeToWall() },
            "lizard-pose" to { _ -> lizard() },
            "reverse-lunge-with-torso-rotation" to { _ -> reverseLungeTwist() },
            "runners-stretch" to { _ -> runners() },
            "standing-hip-flexor-stretch" to { _ -> standingHipFlexor() },
            "worlds-greatest-stretch" to { _ -> worldsGreatest() },
            "downward-dog" to { _ -> downDog() },
            "groiner" to { _ -> groiner() },
            "inchworm" to { _ -> inchworm() },
            "one-arm-supported-hang" to { _ -> supportedHang() },
        )
    }

    // ------------------------------------------------------------------ standing

    private val FRONT = Camera(yaw = 64f, pitch = 6f)
    private val THREE_Q = Camera(yaw = 40f, pitch = 8f)

    private fun ankleCircles(): Rec {
        fun at(pitch: Float, yaw: Float) = standOnLeft(LimbPose(target = Vec3(20f, 14f, 11f), pole = Vec3(1f, 0.3f, 0.1f), endPitch = pitch, endYaw = yaw))
            .arms(arm(10f, 28f, 60f, rot = 60f))
        val pts = listOf(at(30f, 8f), at(14f, 34f), at(-18f, 26f), at(-26f, -4f), at(-6f, -22f), at(20f, -14f))
        return circle(pts, 3.2f, camera = THREE_Q, primary = setOf(CALVES))
    }

    private fun armCircles(): Rec {
        fun at(df: Float, da: Float) = stand(13f).arms(arm(df, 86f + da, 4f, pron = 180f))
        val n = 8
        val pts = (0 until n).map { i -> val a = i * 2f * Math.PI.toFloat() / n; at(12f * cos(a), 10f * sin(a)) }
        return circle(pts, 2.4f, camera = FRONT, primary = setOf(SIDE_DELTS, FRONT_DELTS), secondary = setOf(REAR_DELTS, TRAPS))
    }

    private fun armSwings(): Rec {
        val open = stand(13f).arms(arm(0f, 84f, 6f, pron = 90f)).copy(thoracic = -4f)
        val hug = stand(13f).arms(arm(88f, -28f, 14f, pron = 90f)).copy(thoracic = 4f)
        return flow2(open, hug, 0.9f, camera = Camera(yaw = 50f, pitch = 14f), primary = setOf(CHEST, REAR_DELTS), secondary = setOf(MID_BACK), static = "a")
    }

    private fun wall(x: Float) = EquipmentItem("wall", EquipmentKind.WALL, Mount.Fixed(Vec3(x, 0f, 0f)))

    private fun wallCalf(soleus: Boolean): Rec {
        val eq = listOf(wall(62f))
        val front = foot(26f, 11f, 8f, knee = Vec3(1f, 0f, 0.1f))
        val back = foot(if (soleus) -36f else -48f, 11f, 10f, knee = Vec3(1f, 0f, 0.1f))
        fun pose(dx: Float): Pose {
            val base = Pose(pelvis = Vec3(-6f + dx, 0f, 0f), lean = 14f + dx * 0.3f, legR = back, legL = front)
            val y = minOf(hipHeightOver(if (soleus) -36f else -48f, Body.ANKLE_HEIGHT, 11f, -6f + dx, if (soleus) 24f else 2f), hipHeightOver(26f, Body.ANKLE_HEIGHT, 11f, -6f + dx, 30f))
            val q = base.copy(pelvis = Vec3(-6f + dx, y, 0f))
            return q.copy(armR = LimbPose.hand(Vec3(59f, 128f, 20f), elbow = Vec3(-0.3f, -1f, 0.6f)), armL = LimbPose.hand(Vec3(59f, 128f, 20f), elbow = Vec3(-0.3f, -1f, 0.6f)))
        }
        return hold(pose(0f), pose(3.5f), camera = Camera(yaw = 20f, pitch = 6f), eq = eq, primary = setOf(CALVES))
    }

    private fun behindBack(stick: Boolean): Rec {
        val eq = if (stick) listOf(EquipmentItem("stick", EquipmentKind.STICK, Mount.Anchored(BodyAnchor.HANDS), length = 120f)) else emptyList()
        val a = stand(12f).arms(arm(-34f, if (stick) 22f else 10f, 4f, rot = -20f, pron = 180f)).copy(thoracic = -6f, neck = -4f, scapula = Vec3(-2f, 0f, 0f))
        val b = a.arms(arm(-48f, if (stick) 22f else 10f, 4f, rot = -20f, pron = 180f)).copy(lean = 6f, thoracic = -8f)
        return hold(a, b, camera = Camera(yaw = 28f, pitch = 8f), eq = eq, primary = if (stick) setOf(CHEST, FRONT_DELTS) else setOf(BICEPS, FRONT_DELTS), secondary = setOf(CHEST))
    }

    private fun deepSquat(): Rec {
        val st = 21f
        val f = foot(0f, st, 28f, knee = Vec3(1f, 0f, 0.62f))
        fun pose(y: Float, lean: Float) = Pose(pelvis = Vec3(-17f, y, 0f), lean = lean - 6f, lumbar = 8f, neck = -12f, legR = f, legL = f,
            armR = arm(62f, -10f, 112f, rot = 30f, pron = 90f), armL = arm(62f, -10f, 112f, rot = 30f, pron = 90f))
        return hold(pose(38f, 34f), pose(36f, 37f), camera = Camera(yaw = 34f, pitch = 8f), primary = setOf(ADDUCTORS, GLUTES), secondary = setOf(CALVES, QUADS))
    }

    private fun doorway(): Rec {
        val eq = listOf(EquipmentItem("door", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(-4f, 0f, 58f)), size = 210f))
        val f = foot(18f, 11f)
        val r = foot(-26f, 11f, pitch = 14f)
        fun pose(dx: Float): Pose {
            val y = minOf(hipHeightOver(18f, Body.ANKLE_HEIGHT, 11f, dx, 8f), hipHeightOver(-26f, 9.5f, 11f, dx, 4f))
            return Pose(pelvis = Vec3(dx, y, 0f), lean = 6f, legR = r, legL = f, armL = HANG,
                armR = LimbPose.hand(Vec3(-14f, 150f, 50f), elbow = Vec3(-0.2f, -1f, 0.4f)))
        }
        return hold(pose(0f), pose(5f), camera = Camera(yaw = 52f, pitch = 10f), eq = eq, primary = setOf(CHEST, FRONT_DELTS))
    }

    private fun elbowCircles(): Rec {
        fun at(df: Float, da: Float) = stand(13f).arms(arm(30f + df, 70f + da, 140f, rot = -10f, pron = 90f))
        val n = 8
        val pts = (0 until n).map { i -> val a = i * 2f * Math.PI.toFloat() / n; at(22f * cos(a), 14f * sin(a)) }
        return circle(pts, 2.6f, camera = Camera(yaw = 44f, pitch = 8f), primary = setOf(SIDE_DELTS, FRONT_DELTS), secondary = setOf(REAR_DELTS))
    }

    private fun elbowsBack(): Rec {
        fun pose(th: Float, back: Float): Pose {
            val p = stand(13f).copy(thoracic = th, scapula = Vec3(-back, 0f, 0f))
            val e = Vec3(0f, 0.1f, 1f)
            return p.handOn(Side.RIGHT, elbow = e) { s -> s.head + s.headFrame * Vec3(-6f, 3f, 5f) }
                .handOn(Side.LEFT, elbow = e) { s -> s.head + s.headFrame * Vec3(-6f, 3f, -5f) }
        }
        return hold(pose(-3f, 0.5f), pose(-7f, 1.5f), camera = Camera(yaw = 38f, pitch = 8f), primary = setOf(CHEST, FRONT_DELTS), secondary = setOf(MID_BACK))
    }

    private fun legSwingFront(): Rec {
        val fwd = standOnLeft(leg(62f, 2f, 8f)).copy(lean = -4f, armL = arm(20f, 40f, 30f), armR = arm(-30f, 10f, 30f))
        val back = standOnLeft(leg(-22f, 2f, 10f)).copy(lean = 10f, armL = arm(20f, 40f, 30f), armR = arm(30f, 10f, 30f))
        val a = autoFeet(fwd, dorsi = 0f)
        val b = autoFeet(back, dorsi = -25f)
        return flow2(b, a, 0.7f, pause = 0.05f, camera = Camera(yaw = 18f, pitch = 6f), primary = setOf(HAMSTRINGS, GLUTES), secondary = setOf(QUADS))
    }

    private fun legSwingSide(): Rec {
        val out = standOnLeft(leg(14f, 38f, 6f)).copy(sideBend = -6f, armL = arm(10f, 45f, 20f), armR = arm(10f, 30f, 20f))
        val across = standOnLeft(leg(24f, -20f, 8f, rot = 0f)).copy(sideBend = 4f, armL = arm(10f, 45f, 20f), armR = arm(10f, 30f, 20f))
        return flow2(autoFeet(across, dorsi = -10f), autoFeet(out, dorsi = -10f), 0.7f, pause = 0.05f, camera = Camera(yaw = 78f, pitch = 6f),
            primary = setOf(ADDUCTORS, GLUTES))
    }

    private fun heelElevatedCalf(): Rec {
        val eq = listOf(EquipmentItem("wedge", EquipmentKind.BOX, Mount.Fixed(Vec3(26f, 0f, 11f)), size = 9f, length = 18f), wall(64f))
        fun pose(dx: Float): Pose {
            val right = LimbPose(target = Vec3(17f, 9.5f, 11f), pole = Vec3(1f, 0f, 0.1f), endPitch = -28f, endYaw = 6f)
            val left = foot(-22f, 11f)
            val y = minOf(hipHeightOver(17f, 9.5f, 11f, dx, 2f), hipHeightOver(-22f, Body.ANKLE_HEIGHT, 11f, dx, 10f))
            return Pose(pelvis = Vec3(dx, y, 0f), lean = 8f + dx, legR = right, legL = left,
                armR = LimbPose.hand(Vec3(61f, 128f, 20f), elbow = Vec3(-0.3f, -1f, 0.6f)), armL = LimbPose.hand(Vec3(61f, 128f, 20f), elbow = Vec3(-0.3f, -1f, 0.6f)))
        }
        return hold(pose(0f), pose(3f), eq = eq, primary = setOf(CALVES))
    }

    private fun kneeCircles(): Rec {
        val f = foot(0f, 7f, 6f, knee = Vec3(1f, 0f, 0.1f))
        fun at(dx: Float, dz: Float): Pose {
            val q = Pose(pelvis = Vec3(-14f + dx, 0f, dz), lean = 40f, neck = -16f, legR = f, legL = f)
            val y = hipHeightOver(0f, Body.ANKLE_HEIGHT, 7f, -14f + dx, 58f) - 1f
            val p = q.copy(pelvis = Vec3(-14f + dx, y, dz * 0.6f))
            return p.handOn(Side.RIGHT, elbow = Vec3(-0.5f, -1f, 0.4f)) { s -> lerp(leg(s, Side.RIGHT).root, leg(s, Side.RIGHT).mid, 0.82f) + Vec3(2f, 6f, 0f) }
                .handOn(Side.LEFT, elbow = Vec3(-0.5f, -1f, 0.4f)) { s -> lerp(leg(s, Side.LEFT).root, leg(s, Side.LEFT).mid, 0.82f) + Vec3(2f, 6f, 0f) }
        }
        val n = 8
        val pts = (0 until n).map { i -> val a = i * 2f * Math.PI.toFloat() / n; at(5f * cos(a), 6f * sin(a)) }
        return circle(pts, 3f, camera = Camera(yaw = 40f, pitch = 10f), primary = setOf(QUADS), secondary = setOf(CALVES, HAMSTRINGS))
    }

    private fun wallLat(): Rec {
        val eq = listOf(wall(70f))
        val f = foot(0f, 12f)
        fun pose(lean: Float, x: Float): Pose {
            val y = hipHeightOver(0f, Body.ANKLE_HEIGHT, 12f, x, 12f)
            return Pose(pelvis = Vec3(x, y, 0f), lean = lean, thoracic = -6f, neck = -10f, legR = f, legL = f, armL = HANG,
                armR = LimbPose.hand(Vec3(67f, 140f, 16f), elbow = Vec3(0f, -1f, 0.6f)))
        }
        return hold(pose(42f, -14f), pose(50f, -18f), eq = eq, primary = setOf(LATS), secondary = setOf(REAR_DELTS))
    }

    private fun overheadSwings(): Rec {
        val down = stand(12f).arms(arm(-20f, 8f, 10f, pron = 90f))
        val up = stand(12f).arms(arm(172f, 12f, 8f, pron = 90f)).copy(thoracic = -5f)
        return flow2(down, up, 0.8f, pause = 0.1f, camera = Camera(yaw = 26f, pitch = 6f), primary = setOf(FRONT_DELTS), secondary = setOf(LATS, CHEST))
    }

    private fun rearFootQuad(): Rec {
        val eq = listOf(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-62f, 0f, 0f)), size = 44f, length = 60f))
        fun pose(y: Float, x: Float): Pose {
            val rear = LimbPose(target = Vec3(-50f, 50f, 10f), pole = Vec3(0.2f, -1f, 0.1f), endPitch = 160f, endYaw = 4f)
            return Pose(pelvis = Vec3(x, y, 0f), lean = 3f, legR = rear, legL = foot(22f, 11f, knee = Vec3(1f, 0f, 0.1f)),
                armR = arm(10f, 20f, 70f, rot = 40f), armL = arm(10f, 20f, 70f, rot = 40f))
        }
        val y0 = hipHeightOver(22f, Body.ANKLE_HEIGHT, 11f, -6f, 22f)
        val y1 = hipHeightOver(22f, Body.ANKLE_HEIGHT, 11f, -2f, 34f)
        return hold(pose(y0, -6f), pose(y1, -2f), eq = eq, primary = setOf(QUADS), secondary = setOf(GLUTES))
    }

    private fun shoulderRolls(): Rec {
        val n = 8
        val pts = (0 until n).map { i ->
            val a = i * 2f * Math.PI.toFloat() / n
            stand(12f).copy(scapula = Vec3(2.2f * cos(a), 2.6f * sin(a) + 1f, 0f))
        }
        return circle(pts, 2.4f, camera = Camera(yaw = 30f, pitch = 6f), primary = setOf(TRAPS), secondary = setOf(SIDE_DELTS))
    }

    private fun crossBody(): Rec {
        fun pose(abd: Float): Pose {
            val p = stand(13f).copy(armR = arm(88f, abd, 6f, pron = 90f))
            return p.handOn(Side.LEFT, elbow = Vec3(-0.3f, -1f, 0f)) { s -> val r = arm(s, Side.RIGHT); lerp(r.mid, r.root, 0.1f) + Vec3(2f, -3f, 0f) }
        }
        return hold(pose(-26f), pose(-34f), camera = FRONT, primary = setOf(REAR_DELTS), secondary = setOf(MID_BACK))
    }

    private fun forwardFold(): Rec {
        val f = foot(0f, 10f)
        fun pose(lean: Float, flex: Float): Pose {
            val x = -14f
            val y = hipHeightOver(0f, Body.ANKLE_HEIGHT, 10f, x, 12f)
            val p = Pose(pelvis = Vec3(x, y, 0f), lean = lean, lumbar = flex, thoracic = flex, neck = 20f, legR = f, legL = f)
            return p.handOn(Side.RIGHT, elbow = Vec3(-1f, 0f, 0.3f)) { s -> lerp(leg(s, Side.RIGHT).mid, leg(s, Side.RIGHT).end, 0.3f) + Vec3(5f, 0f, 2f) }
                .handOn(Side.LEFT, elbow = Vec3(-1f, 0f, 0.3f)) { s -> lerp(leg(s, Side.LEFT).mid, leg(s, Side.LEFT).end, 0.3f) + Vec3(5f, 0f, -2f) }
        }
        return hold(pose(70f, 18f), pose(76f, 24f), primary = setOf(HAMSTRINGS), secondary = setOf(LOWER_BACK, CALVES))
    }

    private fun standingHamstring(): Rec {
        val back = foot(-12f, 11f, knee = Vec3(1f, 0f, 0.1f))
        val y = hipHeightOver(-12f, Body.ANKLE_HEIGHT, 11f, -11f, 36f)
        val ax = -11f + sqrt(legReach(5f) * legReach(5f) - (y - 10f) * (y - 10f) - 4f)
        val front = LimbPose(target = Vec3(ax, 10f, 11f), pole = Vec3(1f, 0.3f, 0.1f), endPitch = -32f, endYaw = 6f)
        fun pose(lean: Float, x: Float): Pose {
            val p = Pose(pelvis = Vec3(-11f, y, 0f), lean = lean, lumbar = 4f, neck = -8f, legR = front, legL = back)
            return p.handOn(Side.RIGHT, elbow = Vec3(-0.5f, -0.5f, 0.5f)) { s -> lerp(leg(s, Side.RIGHT).root, leg(s, Side.RIGHT).mid, 0.75f) + Vec3(0f, 6f, 1f) }
                .handOn(Side.LEFT, elbow = Vec3(-0.5f, -0.5f, 0.5f)) { s -> lerp(leg(s, Side.RIGHT).root, leg(s, Side.RIGHT).mid, 0.6f) + Vec3(0f, 7f, -2f) }
        }
        return hold(pose(42f, 0f), pose(50f, 0f), primary = setOf(HAMSTRINGS), secondary = setOf(CALVES))
    }

    private fun hipCircles(): Rec {
        fun at(flex: Float, abd: Float, rot: Float = 0f) = autoFeet(standOnLeft(leg(flex, abd, 90f, rot)).copy(armL = arm(15f, 40f, 30f), armR = arm(10f, 30f, 40f)), dorsi = -10f)
        val pts = listOf(at(84f, 4f), at(70f, 30f, -10f), at(40f, 46f, -20f), at(8f, 34f, -10f), at(20f, 6f))
        return circle(pts, 3.4f, camera = THREE_Q, primary = setOf(GLUTES), secondary = setOf(ADDUCTORS, QUADS))
    }

    private fun lateralStretch(): Rec {
        val a = stand(16f).copy(sideBend = -18f, armR = arm(168f, 20f, 10f, pron = 90f), armL = arm(0f, 10f, 30f))
        val b = a.copy(sideBend = -26f, armR = arm(172f, 14f, 8f, pron = 90f))
        return hold(a, b, camera = Camera(yaw = 84f, pitch = 6f), primary = setOf(OBLIQUES, LATS))
    }

    private fun overheadReach(): Rec {
        val a = stand(12f).arms(arm(172f, 14f, 6f, pron = 90f)).copy(thoracic = -4f)
        val y = hipHeightOver(0f, 11f, 11f, 0f, 3f)
        val toes = foot(0f, 11f, pitch = 22f)
        val b = a.copy(pelvis = Vec3(0f, y, 0f), legR = toes, legL = toes, thoracic = -7f, arms = arm(178f, 10f, 4f, pron = 90f))
        return flow2(a, b, 1.4f, pause = 0.5f, camera = Camera(yaw = 30f, pitch = 6f), primary = setOf(LATS, FRONT_DELTS), secondary = setOf(ABS, CALVES))
    }

    private fun Pose.copy(pelvis: Vec3 = this.pelvis, legR: LimbPose = this.legR, legL: LimbPose = this.legL, thoracic: Float = this.thoracic, arms: LimbPose) =
        copy(pelvis = pelvis, legR = legR, legL = legL, thoracic = thoracic, armR = arms, armL = arms)

    private fun standingQuad(): Rec {
        fun pose(flex: Float): Pose {
            val p = autoFeet(standOnLeft(leg(flex, 3f, 142f)), dorsi = -40f).copy(armL = arm(30f, 40f, 20f))
            return p.handOn(Side.RIGHT, elbow = Vec3(0f, 0.3f, 1f)) { s -> leg(s, Side.RIGHT).end + Vec3(-3f, 2f, 3f) }
        }
        return hold(pose(-2f), pose(-10f), primary = setOf(QUADS), secondary = setOf(GLUTES))
    }

    private fun torsoTwist(ball: Boolean): Rec {
        val eq = if (ball) listOf(EquipmentItem("ball", EquipmentKind.MEDICINE_BALL, Mount.Anchored(BodyAnchor.HANDS), size = 11f)) else emptyList()
        val arms = if (ball) arm(70f, -18f, 30f, pron = 90f) else arm(70f, 20f, 100f, rot = 50f)
        fun at(t: Float) = stand(17f).copy(twist = t, yaw = t * 0.25f, armR = arms, armL = arms)
        val keys = mapOf("mid" to at(0f), "r" to at(-44f), "l" to at(44f))
        val seq = listOf(Step("r", 0.9f, Easing.IN_OUT, listOf("mid")), Step("r", 0.2f), Step("l", 1.4f, Easing.IN_OUT, listOf("mid")), Step("l", 0.2f))
        // The loop starts at "l" (the previous step), passes the middle and turns right, then left.
        return Rec(keys, seq, "r", camera = Camera(yaw = 50f, pitch = 10f), eq = eq, primary = setOf(OBLIQUES), secondary = setOf(ABS, LOWER_BACK))
    }

    private fun dislocates(): Rec {
        val eq = listOf(EquipmentItem("stick", EquipmentKind.STICK, Mount.Anchored(BodyAnchor.HANDS), length = 150f))
        fun at(flex: Float, abd: Float) = stand(13f).arms(arm(flex, abd, 3f, pron = 180f))
        val keys = mapOf("front" to at(18f, 24f), "up" to at(172f, 26f), "side" to at(186f, 92f), "back" to at(196f, 146f))
        val seq = listOf(Step("front", 0.3f), Step("back", 2.2f, Easing.IN_OUT, listOf("up", "side")), Step("back", 0.3f), Step("front", 2.2f, Easing.IN_OUT, listOf("side", "up")))
        return Rec(keys, seq, "up", camera = Camera(yaw = 50f, pitch = 8f), eq = eq, primary = setOf(FRONT_DELTS, CHEST), secondary = setOf(REAR_DELTS, SIDE_DELTS))
    }

    private fun tricepsStretch(): Rec {
        fun pose(flex: Float): Pose {
            val p = stand(13f).copy(armR = arm(flex, 18f, 148f, rot = -20f, pron = 90f))
            return p.handOn(Side.LEFT, elbow = Vec3(0.3f, 0.3f, 1f)) { s -> arm(s, Side.RIGHT).mid + Vec3(1f, 4f, -3f) }
        }
        return hold(pose(160f), pose(170f), camera = Camera(yaw = 56f, pitch = 4f), primary = setOf(TRICEPS), secondary = setOf(LATS))
    }

    private fun upperBack(): Rec {
        val a = stand(14f, x = -3f, bend = 14f).copy(lean = 8f, thoracic = 22f, neck = 18f, scapula = Vec3(3f, 0f, 0f), armR = arm(86f, -20f, 8f, pron = 90f), armL = arm(86f, -20f, 8f, pron = 90f))
        val b = a.copy(thoracic = 30f, neck = 24f, scapula = Vec3(4f, 0f, 0f))
        return hold(a, b, camera = Camera(yaw = 30f, pitch = 8f), primary = setOf(MID_BACK, TRAPS), secondary = setOf(REAR_DELTS))
    }

    private fun wallAngel(): Rec {
        val eq = listOf(EquipmentItem("wall", EquipmentKind.WALL, Mount.Fixed(Vec3(-26f, 0f, 0f), yaw = 180f)))
        val f = foot(4f, 12f)
        val y = hipHeightOver(4f, Body.ANKLE_HEIGHT, 12f, -6f, 10f)
        val base = Pose(pelvis = Vec3(-6f, y, 0f), lean = -1f, thoracic = -4f, legR = f, legL = f)
        val low = base.arms(arm(-8f, 84f, 92f, rot = -88f, pron = 0f))
        val high = base.arms(arm(-4f, 150f, 30f, rot = -88f, pron = 0f))
        return flow2(low, high, 1.5f, pause = 0.3f, camera = Camera(yaw = 70f, pitch = 6f), eq = eq, primary = setOf(MID_BACK, REAR_DELTS), secondary = setOf(TRAPS, SIDE_DELTS), static = "a")
    }

    private fun wristCircles(): Rec {
        val n = 6
        val pts = (0 until n).map { i ->
            val a = i * 2f * Math.PI.toFloat() / n
            stand(12f).arms(arm(80f + 6f * sin(a), -8f + 5f * cos(a), 30f + 10f * sin(a), pron = 90f + 70f * cos(a)))
        }
        return circle(pts, 2.4f, camera = Camera(yaw = 40f, pitch = 10f), primary = setOf(FOREARMS))
    }

    // ================================================================== floor bases

    private val ARM_REST = arm(-8f, 14f, 10f)

    /** Supine: head towards -x, feet towards +x. */
    private fun supine(legR: LimbPose = leg(0f), legL: LimbPose = legR, armR: LimbPose = ARM_REST, armL: LimbPose = armR, neck: Float = -8f, x: Float = 0f) =
        Pose(pelvis = Vec3(x, 14f, 0f), lean = -90f, neck = neck, legR = legR, legL = legL, armR = armR, armL = armL)

    /** Prone: head towards +x, face down. */
    private fun prone(legR: LimbPose = leg(0f), legL: LimbPose = legR, armR: LimbPose = ARM_REST, armL: LimbPose = armR, neck: Float = -10f) =
        Pose(pelvis = Vec3(0f, 14f, 0f), lean = 90f, neck = neck, legR = legR, legL = legL, armR = armR, armL = armL)

    /** Lying on the left side, facing the camera (+z), head towards +x; the right side is up. */
    private fun sideLying(legR: LimbPose = leg(0f), legL: LimbPose = legR, armR: LimbPose = arm(-6f, 4f, 8f), armL: LimbPose = arm(168f, 8f, 30f)) =
        Pose(pelvis = Vec3(0f, 20f, 0f), lean = 90f, roll = 90f, neck = -2f, legR = sideFoot(legR, Side.RIGHT), legL = sideFoot(legL, Side.LEFT), armR = armR, armL = armL)

    /** Side-lying feet point to the front (towards the camera). */
    private fun sideFoot(l: LimbPose, side: Side) = if (l.ik) l else l.copy(endYaw = 90f, endPitch = 0f)

    /** Sitting on the floor: [lean] trunk angle, legs [legLift]° above the floor (FK, so they follow the pelvis). */
    private fun seatedFloor(lean: Float, legR: LimbPose, legL: LimbPose = legR, armR: LimbPose = arm(-20f, 14f, 8f), armL: LimbPose = armR, lumbar: Float = 0f, thoracic: Float = 0f, neck: Float = 0f) =
        Pose(pelvis = Vec3(0f, 12f, 0f), lean = lean, lumbar = lumbar, thoracic = thoracic, neck = neck, legR = legR, legL = legL, armR = armR, armL = armL)

    /** Straight leg resting on the floor for a seated trunk at [lean]: hip flexion = 90 + lean. */
    private fun longLeg(lean: Float, abd: Float = 4f, bend: Float = 4f, lift: Float = 0f) = leg(90f + lean + lift, abd, bend)

    /** Cross-legged: ankles crossed in front of the pelvis (free IK feet, knees out). */
    private fun crossLegs(p: Pose): Pose {
        val s = sk(p)
        val x = s.pelvis.x + 26f
        return p.copy(
            legR = LimbPose(target = Vec3(x, 7f, -9f), pole = Vec3(0.5f, 0.3f, 1f), endPitch = 10f, endYaw = 40f),
            legL = LimbPose(target = Vec3(x + 3f, 7f, -11f), pole = Vec3(0.5f, 0.3f, 1f), endPitch = 10f, endYaw = 40f),
        )
    }

    /** All fours: hips over knees, shoulders over hands; [lean] is solved so the arms are nearly straight. */
    private fun quadruped(lumbar: Float = 0f, thoracic: Float = 0f, neck: Float = -14f, hipsBack: Float = 0f, armZ: Float = 17f, legAbd: Float = 3f): Pose {
        fun base(lean: Float): Pose {
            val p = Pose(pelvis = Vec3(0f, 50f, 0f), lean = lean, lumbar = lumbar, thoracic = thoracic, neck = neck,
                legR = leg(lean - hipsBack, legAbd, 90f - hipsBack * 0.4f), legL = leg(lean - hipsBack, legAbd, 90f - hipsBack * 0.4f), armR = HANG, armL = HANG)
            return ground(p, dorsi = -48f)
        }
        var lo = 50f; var hi = 118f

        repeat(18) {
            val m = (lo + hi) / 2f
            if (midShoulder(sk(base(m))).y > 56f) lo = m else hi = m
        }
        val q = base((lo + hi) / 2f)
        return q.handsDown(1.5f, armZ, elbow = Vec3(-1f, 0f, 0.2f))
    }

    /** Tall kneeling: thighs vertical, shins on the floor behind. */
    private fun kneeling(lean: Float = 0f, lumbar: Float = 0f, thoracic: Float = 0f, neck: Float = 0f, thigh: Float = 0f) =
        ground(Pose(pelvis = Vec3(0f, 55f, 0f), lean = lean, lumbar = lumbar, thoracic = thoracic, neck = neck,
            legR = leg(lean + thigh, 3f, 92f), legL = leg(lean + thigh, 3f, 92f), armR = HANG, armL = HANG), dorsi = -50f)

    private fun roller(x: Float, y: Float = 7.5f, z: Float = 0f, yaw: Float = 0f, r: Float = 7.5f, len: Float = 45f) =
        EquipmentItem("roller", EquipmentKind.FOAM_ROLLER, Mount.Fixed(Vec3(x, y, z), yaw = yaw), size = r, length = len)

    /** A strap from the [foot]'s sole to one hand (or both hands). */
    private fun strap(foot: BodyAnchor, hand: BodyAnchor) = listOf(
        EquipmentItem("strap_hand", EquipmentKind.MARKER, Mount.Anchored(hand)),
        EquipmentItem("strap", EquipmentKind.ROPE, Mount.Anchored(foot, Vec3(9f, -6.5f, 0f)), length = 1.3f, link = "strap_hand"),
    )

    /** Slides the body ±[dx] along x over fixed equipment (planted hands / feet keep their world targets). */
    private fun rollRec(p: Pose, dx: Float, eq: List<EquipmentItem>, camera: Camera = Camera(yaw = 22f, pitch = 10f), primary: Set<MuscleRegion>, dz: Float = 0f, seconds: Float = 1.5f): Rec {
        val a = p.shift(Vec3(-dx, 0f, -dz))
        val b = p.shift(Vec3(dx, 0f, dz))
        return flow2(a, b, seconds, pause = 0.15f, camera = camera, eq = eq, primary = primary, static = "a")
    }

    /** Settles [p] so the lowest body surface at the roller's x (±[w]) sits on the roller top. */
    private fun onRoller(p: Pose, eq: List<EquipmentItem>, rx: Float, top: Float, w: Float = 12f, skip: Set<Limb> = ikLimbs(p)): Pose {
        var q = p
        repeat(3) {
            val s = sk(q, eq)
            var m = Float.MAX_VALUE
            fun cap(a: Vec3, ra: Float, b: Vec3, rb: Float) {
                for (k in 0..10) {
                    val t = k / 10f
                    val c = lerp(a, b, t)
                    if (kotlin.math.abs(c.x - rx) <= w) m = minOf(m, c.y - lerp(ra, rb, t))
                }
            }
            val base = s.pelvisFrame; val chest = s.chestFrame
            cap(s.pelvis + base * Vec3(-1f, -4f, 0f), 10.5f, s.waist, 10.5f)
            cap(s.waist, 11f, s.waist + chest * Vec3(0f, 26f, 0f), 12.2f)
            for (l in Limb.entries) {
                if (l in skip) continue
                val st = s.limb(l)
                if (l.isArm) cap(st.root, 6f, st.mid, 4.5f) else { cap(st.root, 9f, st.mid, 5.5f); cap(st.mid, 5.2f, st.end, 3.2f) }
            }
            if (m < Float.MAX_VALUE) q = q.shift(Vec3(0f, top - m, 0f))
        }
        return q
    }

    // ------------------------------------------------------------------ seated

    /** Trunk halfway between two poses (limbs from [a]). */
    private fun lerp2(a: Pose, b: Pose) = a.copy(pelvis = lerp(a.pelvis, b.pelvis, 0.5f), lean = lerp(a.lean, b.lean, 0.5f), yaw = lerp(a.yaw, b.yaw, 0.5f),
        armR = a.armR, armL = a.armL)

    private fun hipSwitch9090(): Rec {
        fun ninety(lean: Float): Pose {
            val p = seatedFloor(lean, leg(0f), thoracic = 2f, neck = -4f)
            val q = p.copy(
                legR = LimbPose(target = Vec3(24f, 13f, -14f), pole = Vec3(0.6f, 0.1f, 1f), endPitch = 10f, endYaw = 60f),
                legL = LimbPose(target = Vec3(-26f, 6f, 31f), pole = Vec3(1f, 0f, 0.2f), endPitch = 0f, endYaw = -60f),
            )
            return settle(q.copy(yaw = 18f, armR = arm(30f, 18f, 30f), armL = arm(30f, 18f, 30f)))
        }
        val r = ninety(12f)
        val bent = LimbPose(target = Vec3(50f, 12f, 16f), pole = Vec3(0.3f, 1f, 0.1f), endPitch = 0f, endYaw = 10f)
        val mid0 = seatedFloor(-24f, leg(0f)).copy(legR = bent, legL = bent)
        val mid = settle(mid0).let { it.handsDown(-24f, 22f) }
        val l = r.mirrored()
        // Knees swing up through an arc: the back foot travels out to the side, not through the pelvis.
        val arc = lerp2(r, mid).copy(
            legL = LimbPose(target = Vec3(4f, 9f, 34f), pole = Vec3(0.6f, 0.6f, 0.4f), endPitch = 0f, endYaw = -20f),
            legR = LimbPose(target = Vec3(36f, 14f, 4f), pole = Vec3(0.5f, 0.6f, 0.6f), endPitch = 10f, endYaw = 30f),
        )
        val keys = mapOf("r" to r, "arc" to arc, "mid" to mid, "arcL" to arc.mirrored(), "l" to l)
        val seq = listOf(Step("r", 0.8f), Step("l", 2f, Easing.IN_OUT, listOf("arc", "mid", "arcL")), Step("l", 0.8f), Step("r", 2f, Easing.IN_OUT, listOf("arcL", "mid", "arc")))
        return Rec(keys, seq, "r", camera = Camera(yaw = 40f, pitch = 22f), primary = setOf(GLUTES), secondary = setOf(ADDUCTORS))
    }

    private fun butterfly(fold: Boolean): Rec {
        fun pose(lean: Float, th: Float): Pose {
            val p = seatedFloor(lean, leg(0f), thoracic = th, lumbar = th * 0.6f, neck = if (fold) 12f else -2f)
            val s = sk(p)
            val x = s.pelvis.x + 27f
            val q = p.copy(
                legR = LimbPose(target = Vec3(x, 7f, 4f), pole = Vec3(0.3f, 0.5f, 1f), endPitch = 0f, endYaw = 30f),
                legL = LimbPose(target = Vec3(x, 7f, 4f), pole = Vec3(0.3f, 0.5f, 1f), endPitch = 0f, endYaw = 30f),
            )
            val g = settle(q)
            return g.handOn(Side.RIGHT, elbow = Vec3(0f, -0.4f, 1f)) { k -> leg(k, Side.RIGHT).end + Vec3(6f, 4f, 2f) }
                .handOn(Side.LEFT, elbow = Vec3(0f, -0.4f, 1f)) { k -> leg(k, Side.LEFT).end + Vec3(6f, 4f, -2f) }
        }
        return if (fold) {
            hold(pose(8f, 22f), pose(12f, 28f), camera = Camera(yaw = 40f, pitch = 18f), primary = setOf(ADDUCTORS, LOWER_BACK))
        } else {
            hold(pose(4f, 0f), pose(10f, 4f), camera = Camera(yaw = 40f, pitch = 16f), primary = setOf(ADDUCTORS))
        }
    }

    private fun benchSeat(h: Float = 44f) = EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-6f, 0f, 0f)), size = h, length = 60f)

    /** Sitting on a seat of height [h], feet planted. */
    private fun seatedOn(h: Float, lean: Float = 0f, twist: Float = 0f, x: Float = 0f): Pose {
        val f = foot(x + 40f, 14f, 8f, knee = Vec3(1f, 0.15f, 0.1f))
        return Pose(pelvis = Vec3(x, h + 12f, 0f), lean = lean, twist = twist, legR = f, legL = f, armR = HANG, armL = HANG)
    }

    private fun chairTwist(): Rec {
        val eq = listOf(benchSeat())
        fun pose(t: Float): Pose {
            val p = seatedOn(44f, lean = 2f, twist = t, x = 2f)
            return p.handOn(Side.LEFT, elbow = Vec3(0f, -1f, 0.5f)) { k -> lerp(leg(k, Side.RIGHT).root, leg(k, Side.RIGHT).mid, 0.75f) + Vec3(0f, 6f, 2f) }
                .copy(armR = LimbPose.hand(Vec3(-24f, 47f, 20f), elbow = Vec3(-0.3f, -1f, 0.6f)))
        }
        return hold(pose(-34f), pose(-44f), camera = Camera(yaw = 36f, pitch = 10f), eq = eq, primary = setOf(OBLIQUES), secondary = setOf(LOWER_BACK))
    }

    private fun neckSeated(kind: String): Rec {
        fun base(neck: Float, side: Float = 0f) = settle(crossLegs(seatedFloor(0f, leg(0f), neck = neck).copy(sideBend = side)))
        return when (kind) {
            "chin" -> {
                fun p(n: Float) = base(n).handOn(Side.RIGHT, elbow = Vec3(0.3f, 0f, 1f)) { k -> k.head + k.headFrame * Vec3(-8f, 6f, 4f) }
                    .handOn(Side.LEFT, elbow = Vec3(0.3f, 0f, 1f)) { k -> k.head + k.headFrame * Vec3(-8f, 6f, -4f) }
                hold(p(30f), p(40f), camera = Camera(yaw = 30f, pitch = 8f), primary = setOf(TRAPS))
            }
            "iso" -> {
                fun p(n: Float) = base(n).handOn(Side.RIGHT, elbow = Vec3(-0.2f, -1f, 0.6f)) { k -> k.head + k.headFrame * Vec3(10f, 3f, 1f) }
                hold(p(0f), p(3f), camera = Camera(yaw = 30f, pitch = 8f), primary = setOf(TRAPS))
            }
            else -> {
                fun p(sb: Float) = base(0f, sb).handOn(Side.LEFT, elbow = Vec3(0f, 0.3f, 1f)) { k -> k.head + k.headFrame * Vec3(0f, 6f, 8f) }
                hold(p(-10f), p(-15f), camera = Camera(yaw = 80f, pitch = 8f), primary = setOf(TRAPS))
            }
        }
    }

    private fun seatedSideBend(): Rec {
        fun p(sb: Float) = settle(crossLegs(seatedFloor(0f, leg(0f), neck = 0f).copy(sideBend = sb, armR = arm(170f, 18f, 12f, pron = 90f))))
            .handsDown(0f, 34f, sides = listOf(Side.LEFT), elbow = Vec3(-0.3f, -0.3f, 1f))
        return hold(p(-20f), p(-28f), camera = Camera(yaw = 84f, pitch = 10f), primary = setOf(OBLIQUES, LATS))
    }

    /** Seated on the floor with one leg on the roller (calf or hamstring), hands behind, hips up. */
    private fun rollSeatedLeg(calf: Boolean): Rec {
        val rx = if (calf) 62f else 34f
        val eq = listOf(roller(rx))
        val p0 = seatedFloor(-40f, longLeg(-40f, 3f, 2f, lift = if (calf) 8f else 16f), foot(30f, 15f, 10f, knee = Vec3(0.4f, 1f, 0.2f)), thoracic = 6f, neck = 8f)
        val p1 = onRoller(p0, eq, rx, 15f, skip = setOf(Limb.ARM_R, Limb.ARM_L, Limb.LEG_L))
        val p2 = autoFeet(p1, eq, 5f).handsDown(24f, 18f, eq)
        return rollRec(p2, 6f, eq, primary = setOf(if (calf) CALVES else HAMSTRINGS))
    }

    private fun rollGlutes(): Rec {
        val eq = listOf(roller(0f))
        val p0 = seatedFloor(-40f, leg(0f), foot(36f, 14f, 10f, knee = Vec3(0.4f, 1f, 0.2f)), thoracic = 6f, neck = 8f)
        val p1 = onRoller(p0, eq, 0f, 15f, w = 10f, skip = setOf(Limb.ARM_R, Limb.ARM_L, Limb.LEG_L, Limb.LEG_R))
        val crossAt = sk(p1).limb(Limb.LEG_L).mid.let { Vec3(it.x + 2f, it.y + 3f, it.z + 4f) }
        val withFigure4 = p1.copy(legR = LimbPose(target = toPelvis(p1, crossAt, Side.RIGHT), space = TargetSpace.PELVIS, pole = Vec3(0.3f, 0.6f, 1f), endPitch = 0f, endYaw = 40f))
        val p2 = withFigure4.handsDown(2f, 20f, eq, sides = listOf(Side.RIGHT, Side.LEFT))
        return rollRec(p2, 6f, eq, primary = setOf(GLUTES), seconds = 1.2f)
    }

    private fun footArch(): Rec {
        val ball = EquipmentItem("ball", EquipmentKind.FOAM_ROLLER, Mount.Fixed(Vec3(38f, 3.5f, 14f)), size = 3.5f, length = 10f)
        val eq = listOf(benchSeat(), ball)
        fun pose(dx: Float): Pose {
            val p = seatedOn(44f, lean = 6f)
            return p.copy(legR = LimbPose(target = Vec3(38f - 4f - dx, 7f + Body.ANKLE_HEIGHT, 14f), pole = Vec3(1f, 0.2f, 0.1f), endPitch = 0f, endYaw = 8f),
                armR = arm(10f, 14f, 30f), armL = arm(10f, 14f, 30f))
        }
        return flow2(pose(-8f), pose(8f), 1.2f, pause = 0.1f, camera = Camera(yaw = 30f, pitch = 14f), eq = eq, primary = setOf(CALVES), static = "a")
    }

    private fun longSitFold(strap: Boolean, single: Boolean): Rec {
        val eq = if (strap) strap(BodyAnchor.FOOT_R, BodyAnchor.HANDS) else emptyList()
        fun pose(lean: Float, flex: Float): Pose {
            val left = if (single && !strap) {
                LimbPose(target = Vec3(30f, 7f, -2f), pole = Vec3(0.3f, 0.4f, 1f), endPitch = 0f, endYaw = 40f)
            } else {
                longLeg(lean, 4f, 4f)
            }
            val p = seatedFloor(lean, longLeg(lean, 3f, 2f), left, lumbar = flex * 0.6f, thoracic = flex, neck = 10f)
            val g = ground(p, eq, dorsi = if (strap) 10f else -15f)
            val toward = if (strap) 0.55f else 0.72f
            return g.handOn(Side.RIGHT, eq, Vec3(-0.3f, -1f, 0.4f)) { k -> lerp(leg(k, Side.RIGHT).root, leg(k, Side.RIGHT).end, toward) + Vec3(0f, 9f, 3f) }
                .handOn(Side.LEFT, eq, Vec3(-0.3f, -1f, 0.4f)) { k -> lerp(leg(k, Side.RIGHT).root, leg(k, Side.RIGHT).end, toward) + Vec3(0f, 9f, if (single) -3f else -18f) }
        }
        return hold(pose(if (strap) 8f else 22f, 12f), pose(if (strap) 14f else 28f, 18f), camera = Camera(yaw = 26f, pitch = 12f), eq = eq,
            primary = setOf(if (strap) CALVES else HAMSTRINGS), secondary = setOf(LOWER_BACK))
    }

    private fun seatedTwist(): Rec {
        fun pose(t: Float): Pose {
            val p = seatedFloor(-4f, foot(24f, 10f, 10f, knee = Vec3(0.3f, 1f, -0.2f)), longLeg(-4f, 2f, 2f), twist = t)
            val g = ground(p, dorsi = -15f)
            return g.handOn(Side.LEFT, elbow = Vec3(0f, -1f, 0.6f)) { k -> leg(k, Side.RIGHT).mid + Vec3(1f, 2f, 6f) }
                .handsDown(-22f, 18f, sides = listOf(Side.RIGHT), elbow = Vec3(0f, -0.3f, 1f))
        }
        return hold(pose(-34f), pose(-44f), camera = Camera(yaw = 34f, pitch = 14f), primary = setOf(OBLIQUES), secondary = setOf(GLUTES, LOWER_BACK))
    }


    private fun seatedFloor(lean: Float, legR: LimbPose, legL: LimbPose, twist: Float) = seatedFloor(lean, legR, legL).copy(twist = twist)

    private fun straddle(): Rec {
        fun pose(lean: Float): Pose {
            val l = longLeg(lean, 48f, 2f)
            val p = ground(seatedFloor(lean, l, l, lumbar = 10f, thoracic = 12f, neck = -6f), dorsi = -10f)
            return p.handsDown(30f, 24f)
        }
        return hold(pose(24f), pose(32f), camera = Camera(yaw = 52f, pitch = 22f), primary = setOf(ADDUCTORS, HAMSTRINGS))
    }

    // ------------------------------------------------------------------ supine

    private fun Pose.handsOnLeg(side: Side, at: Float, eq: List<EquipmentItem> = emptyList(), both: Boolean = true, off: Float = 4f): Pose {
        var q = handOn(side, eq, Vec3(0f, -0.3f, 1f)) { k -> lerp(leg(k, side).root, leg(k, side).mid, at) + Vec3(0f, off, 3f * side.sign) }
        if (both) {
            val other = if (side == Side.RIGHT) Side.LEFT else Side.RIGHT
            q = q.handOn(other, eq, Vec3(0f, -0.3f, 1f)) { k -> lerp(leg(k, side).root, leg(k, side).mid, at) + Vec3(0f, off, -3f * side.sign) }
        }
        return q
    }

    private fun hamstring9090(): Rec {
        fun pose(bend: Float) = ground(supine(leg(90f, 2f, bend), leg(0f, 3f, 3f)), dorsi = -5f).handsOnLeg(Side.RIGHT, 0.6f, off = 5f)
        return flow2(pose(88f), pose(18f), 1.6f, pause = 0.8f, camera = Camera(yaw = 24f, pitch = 12f), primary = setOf(HAMSTRINGS))
    }

    private fun benchQuad(): Rec {
        val eq = listOf(EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-8f, 0f, -12f)), size = 44f, length = 122f))
        fun pose(ext: Float): Pose {
            val p = supine(leg(-ext, 14f, 72f), foot(50f, 12f, 10f, knee = Vec3(0.3f, 1f, -0.2f)), armR = arm(-6f, 14f, 10f), armL = arm(-6f, 14f, 10f))
                .copy(pelvis = Vec3(0f, 58f, -10f))
            val q = ground(p, eq, dorsi = -30f, floor = 44f, skip = setOf(Limb.LEG_R, Limb.LEG_L, Limb.ARM_R))
            return q
        }
        return hold(pose(6f), pose(12f), camera = Camera(yaw = -20f, pitch = 14f), eq = eq, primary = setOf(QUADS), secondary = setOf(GLUTES))
    }

    private fun rollBack(upper: Boolean): Rec {
        val rx = if (upper) -36f else -14f
        val eq = listOf(roller(rx))
        val knees = foot(38f, 14f, 10f, knee = Vec3(0.3f, 1f, 0.15f))
        val p0 = supine(knees, knees, neck = if (upper) 20f else 6f).copy(lean = if (upper) -80f else -86f)
        val p1 = onRoller(p0, eq, rx, 15f, w = 9f, skip = setOf(Limb.ARM_R, Limb.ARM_L, Limb.LEG_R, Limb.LEG_L))
        val p2 = if (upper) {
            p1.handOn(Side.RIGHT, eq, Vec3(0.3f, 0.5f, 1f)) { k -> k.head + k.headFrame * Vec3(-9f, 3f, 6f) }
                .handOn(Side.LEFT, eq, Vec3(0.3f, 0.5f, 1f)) { k -> k.head + k.headFrame * Vec3(-9f, 3f, -6f) }
        } else {
            p1.copy(armR = arm(40f, -30f, 110f, rot = 30f), armL = arm(40f, -30f, 110f, rot = 30f))
        }
        // The feet stay planted while the body slides, so the roll is driven by the knees.
        return rollRec(p2, if (upper) 8f else 5f, eq, primary = setOf(if (upper) MID_BACK else LOWER_BACK), seconds = 1.6f)
    }

    private fun thoracicExtension(): Rec {
        val rx = -30f
        val eq = listOf(roller(rx))
        val knees = foot(40f, 14f, 10f, knee = Vec3(0.3f, 1f, 0.15f))
        fun pose(th: Float, lean: Float): Pose {
            val p0 = supine(knees, knees, neck = 14f).copy(lean = lean, thoracic = th)
            val p1 = onRoller(p0, eq, rx, 15f, w = 8f, skip = setOf(Limb.ARM_R, Limb.ARM_L, Limb.LEG_R, Limb.LEG_L))
            return p1.handOn(Side.RIGHT, eq, Vec3(0.3f, 0.5f, 1f)) { k -> k.head + k.headFrame * Vec3(-9f, 3f, 6f) }
                .handOn(Side.LEFT, eq, Vec3(0.3f, 0.5f, 1f)) { k -> k.head + k.headFrame * Vec3(-9f, 3f, -6f) }
        }
        return flow2(pose(10f, -70f), pose(-16f, -76f), 1.6f, pause = 0.5f, camera = Camera(yaw = 24f, pitch = 10f), eq = eq, primary = setOf(MID_BACK), secondary = setOf(LATS))
    }

    private fun strapLeg(flex: Float, abd: Float): Rec {
        val eq = strap(BodyAnchor.FOOT_R, if (abd < 0f) BodyAnchor.HAND_L else if (abd > 20f) BodyAnchor.HAND_R else BodyAnchor.HANDS)
        fun pose(f: Float): Pose {
            val p = ground(supine(leg(f, abd, 2f), leg(0f, 3f, 3f)), eq, dorsi = 5f)
            val s = sk(p, eq)
            val ft = leg(s, Side.RIGHT).end
            fun handFor(side: Side) = lerp(s.shoulders[if (side == Side.RIGHT) 0 else 1], ft, 0.5f).let { Vec3(it.x, it.y, it.z) }
            return when {
                abd < 0f -> p.withArm(Side.LEFT, handTo(handFor(Side.LEFT), Side.LEFT, Vec3(0f, -0.3f, 1f)))
                abd > 20f -> p.withArm(Side.RIGHT, handTo(handFor(Side.RIGHT), Side.RIGHT, Vec3(0f, -0.3f, 1f)))
                else -> p.withArm(Side.RIGHT, handTo(handFor(Side.RIGHT) + Vec3(0f, 0f, 3f), Side.RIGHT, Vec3(0f, -0.3f, 1f)))
                    .withArm(Side.LEFT, handTo(handFor(Side.RIGHT) + Vec3(0f, 0f, -3f), Side.LEFT, Vec3(0f, -0.3f, 1f)))
            }
        }
        val prim = when {
            abd > 20f -> setOf(ADDUCTORS)
            abd < 0f -> setOf(GLUTES)
            else -> setOf(HAMSTRINGS)
        }
        return hold(pose(flex), pose(flex + 8f), camera = Camera(yaw = if (abd != 0f) 50f else 22f, pitch = 16f), eq = eq, primary = prim)
    }

    private fun happyBaby(): Rec {
        fun pose(f: Float): Pose {
            val p0 = settle(supine(leg(90f, 30f, 60f), neck = 4f))
            val sh = midShoulder(sk(p0))
            val ft = LimbPose(target = Vec3(sh.x + f, 56f, 12f), pole = Vec3(0.7f, -0.4f, 0.5f), endPitch = -90f, endYaw = 10f)
            val p = p0.copy(legR = ft, legL = ft)
            return p.handOn(Side.RIGHT, elbow = Vec3(0f, 0f, 1f)) { k -> leg(k, Side.RIGHT).end + Vec3(2f, 8f, -2f) }
                .handOn(Side.LEFT, elbow = Vec3(0f, 0f, 1f)) { k -> leg(k, Side.LEFT).end + Vec3(2f, 8f, 2f) }
        }
        return hold(pose(26f), pose(20f), camera = Camera(yaw = 40f, pitch = 18f), primary = setOf(ADDUCTORS, GLUTES), secondary = setOf(LOWER_BACK))
    }

    private fun kneesToChest(both: Boolean): Rec {
        fun pose(f: Float): Pose {
            val l = leg(f, 6f, 125f)
            val p = ground(supine(l, if (both) l else leg(0f, 3f, 3f), neck = 6f), dorsi = -15f)
            var q = p.handOn(Side.RIGHT, elbow = Vec3(0f, -0.3f, 1f)) { k -> lerp(leg(k, Side.RIGHT).mid, leg(k, Side.RIGHT).end, 0.3f) + Vec3(0f, 5f, 2f) }
            q = q.handOn(Side.LEFT, elbow = Vec3(0f, -0.3f, 1f)) { k -> if (both) lerp(leg(k, Side.LEFT).mid, leg(k, Side.LEFT).end, 0.3f) + Vec3(0f, 5f, -2f) else leg(k, Side.RIGHT).mid + Vec3(-2f, 5f, -4f) }
            return q
        }
        return hold(pose(112f), pose(122f), camera = Camera(yaw = 22f, pitch = 14f), primary = setOf(LOWER_BACK, GLUTES))
    }

    private fun figure4(): Rec {
        fun pose(f: Float): Pose {
            val p = ground(supine(leg(0f), leg(f, 4f, 90f), neck = 6f), dorsi = -10f)
            val knee = sk(p).limb(Limb.LEG_L).mid
            val q = p.copy(legR = LimbPose(target = Vec3(knee.x + 2f, knee.y + 4f, -knee.z + 4f), pole = Vec3(0.4f, 0.5f, 1f), endPitch = -40f, endYaw = 40f))
            return q.handsOnLeg(Side.LEFT, 0.45f, off = 7f)
        }
        return hold(pose(78f), pose(90f), camera = Camera(yaw = 36f, pitch = 18f), primary = setOf(GLUTES))
    }

    private fun supineTwist(): Rec {
        fun pose(r: Float): Pose {
            val l = leg(88f, 0f, 92f)
            val p = supine(l, l, armR = arm(0f, 88f, 4f), armL = arm(0f, 88f, 4f), neck = -8f).copy(roll = r, twist = r)
            return ground(p, dorsi = -20f, skip = emptySet())
        }
        return hold(pose(-46f), pose(-50f), camera = Camera(yaw = 40f, pitch = 30f), primary = setOf(LOWER_BACK, OBLIQUES), secondary = setOf(GLUTES))
    }

    private fun supineWindmill(): Rec {
        fun pose(r: Float): Pose {
            val l = leg(88f, 0f, 92f)
            val p = supine(l, l, armR = arm(0f, 88f, 4f), armL = arm(0f, 88f, 4f), neck = -8f).copy(roll = r, twist = r)
            return ground(p, dorsi = -20f, skip = emptySet())
        }
        val keys = mapOf("r" to pose(-46f), "mid" to pose(0f), "l" to pose(46f))
        val seq = listOf(Step("r", 0.6f), Step("l", 1.8f, Easing.IN_OUT, listOf("mid")), Step("l", 0.6f), Step("r", 1.8f, Easing.IN_OUT, listOf("mid")))
        return Rec(keys, seq, "r", camera = Camera(yaw = 40f, pitch = 30f), primary = setOf(OBLIQUES), secondary = setOf(LOWER_BACK))
    }

    // ------------------------------------------------------------------ prone

    private fun cobra(): Rec {
        fun pose(ext: Float): Pose {
            val p0 = prone(leg(0f, 4f, 2f), neck = -18f).copy(lumbar = -ext, thoracic = -ext * 0.7f)
            val p = ground(p0, dorsi = -50f)
            val s = sk(p)
            return p.copy(armR = LimbPose.hand(Vec3(s.shoulders[0].x + 4f, 3.5f, 22f), elbow = Vec3(-1f, 0f, 0.3f)),
                armL = LimbPose.hand(Vec3(s.shoulders[1].x + 4f, 3.5f, 22f), elbow = Vec3(-1f, 0f, 0.3f)))
        }
        return hold(pose(22f), pose(28f), camera = Camera(yaw = 24f, pitch = 10f), primary = setOf(ABS), secondary = setOf(LOWER_BACK))
    }

    /** Prone on the forearms with the roller under the thighs. */
    private fun rollQuads(): Rec {
        val rx = -32f
        val eq = listOf(roller(rx))
        val p0 = prone(leg(0f, 3f, 4f), neck = -14f).copy(lean = 82f)
        val p1 = onRoller(p0, eq, rx, 15f, w = 10f, skip = setOf(Limb.ARM_R, Limb.ARM_L))
        val p2 = autoFeet(p1, eq, -40f)
        val s = sk(p2, eq)
        val p3 = p2.copy(armR = LimbPose.hand(Vec3(s.shoulders[0].x + 22f, 4f, 16f), elbow = Vec3(0f, -1f, 0.3f)),
            armL = LimbPose.hand(Vec3(s.shoulders[1].x + 22f, 4f, 16f), elbow = Vec3(0f, -1f, 0.3f)))
        return rollRec(p3, 10f, eq, primary = setOf(QUADS))
    }

    private fun rollAdductors(): Rec {
        val eq = listOf(roller(-14f, z = 34f, yaw = 90f, len = 60f))
        val p0 = prone(leg(30f, 48f, 90f, rot = 0f), leg(0f, 2f, 3f), neck = -14f).copy(lean = 80f)
        val p1 = onRoller(p0, eq, -14f, 15f, w = 30f, skip = setOf(Limb.ARM_R, Limb.ARM_L, Limb.LEG_L))
        val p2 = settle(p1, eq, skip = setOf(Limb.ARM_R, Limb.ARM_L, Limb.LEG_R)).let { autoFeet(it, eq, -40f) }
        val s = sk(p2, eq)
        val p3 = p2.copy(armR = LimbPose.hand(Vec3(s.shoulders[0].x + 22f, 4f, 16f), elbow = Vec3(0f, -1f, 0.3f)),
            armL = LimbPose.hand(Vec3(s.shoulders[1].x + 22f, 4f, 16f), elbow = Vec3(0f, -1f, 0.3f)))
        return rollRec(p3, 0f, eq, camera = Camera(yaw = 40f, pitch = 24f), primary = setOf(ADDUCTORS), dz = 6f)
    }

    private fun pigeon(): Rec {
        fun pose(lean: Float): Pose {
            val p0 = Pose(pelvis = Vec3(0f, 20f, 0f), lean = lean, lumbar = 8f, thoracic = 10f, neck = 6f,
                legR = LimbPose(target = Vec3(22f, 7f, -16f), pole = Vec3(0.5f, -0.2f, 1f), endPitch = -40f, endYaw = 70f),
                legL = leg(lean - 82f, 4f, 4f), armR = HANG, armL = HANG)
            val p = ground(p0, dorsi = -50f)
            val s = sk(p)
            return p.copy(armR = LimbPose.hand(Vec3(s.shoulders[0].x + 18f, 3.5f, 20f), elbow = Vec3(-0.4f, -1f, 0.2f)),
                armL = LimbPose.hand(Vec3(s.shoulders[1].x + 18f, 3.5f, 20f), elbow = Vec3(-0.4f, -1f, 0.2f)))
        }
        return hold(pose(58f), pose(64f), camera = Camera(yaw = 30f, pitch = 14f), primary = setOf(GLUTES), secondary = setOf(QUADS))
    }

    private fun proneQuadStrap(): Rec {
        val eq = strap(BodyAnchor.FOOT_R, BodyAnchor.HAND_R)
        fun pose(bend: Float): Pose {
            val p = ground(prone(leg(-4f, 4f, bend), leg(0f, 3f, 3f), armR = arm(-30f, 14f, 10f), armL = arm(150f, 30f, 120f, rot = 40f), neck = -6f), eq, dorsi = -45f)
            return p.handOn(Side.RIGHT, eq, Vec3(0f, 1f, 0.5f)) { k -> lerp(k.shoulders[0], k.pelvis, 0.85f) + Vec3(0f, 4f, 16f) }
        }
        return hold(pose(110f), pose(124f), camera = Camera(yaw = 24f, pitch = 14f), eq = eq, primary = setOf(QUADS))
    }

    private fun scorpion(): Rec {
        val t = arm(10f, 86f, 4f)
        val flat = ground(prone(leg(0f, 4f, 2f), armR = t, armL = t, neck = -6f), dorsi = -45f, skip = emptySet())
        val turned = ground(prone(leg(-14f, -18f, 80f, rot = 10f), leg(0f, 4f, 2f), armR = t, armL = t, neck = -6f).copy(roll = 40f, twist = 40f), dorsi = -30f, skip = setOf(Limb.LEG_R))
        return flow2(flat, turned, 1.4f, pause = 0.4f, camera = Camera(yaw = 30f, pitch = 34f), primary = setOf(ABS, OBLIQUES), secondary = setOf(GLUTES, LOWER_BACK), static = "b", alternate = true)
    }

    // ------------------------------------------------------------------ side-lying

    private fun rollSide(kind: String): Rec {
        val (rx, top) = when (kind) {
            "lats" -> 14f to 15f
            "peroneals" -> -78f to 15f
            else -> -34f to 15f
        }
        val eq = listOf(roller(rx))
        val topLeg = foot(-6f, 0f, 10f, knee = Vec3(0.6f, 1f, 0.3f))
        val p0 = sideLying(legR = leg(60f, 0f, 90f), legL = leg(0f, 0f, 2f), armR = arm(80f, 6f, 30f), armL = if (kind == "lats") arm(170f, 6f, 10f) else arm(80f, 4f, 95f))
            .copy(roll = 80f, neck = 0f)
        val p1 = onRoller(p0, eq, rx, top, w = 10f, skip = setOf(Limb.ARM_R, Limb.LEG_R) + if (kind == "lats") emptySet() else setOf(Limb.ARM_L))
        val s = sk(p1, eq)
        val front = s.pelvis + Vec3(14f, 0f, 30f)
        val p2 = p1.copy(legR = LimbPose(target = Vec3(front.x, 0f, front.z), grounded = true, pole = Vec3(0.3f, 1f, 0.4f), endYaw = 30f),
            armR = LimbPose.hand(Vec3(s.shoulders[0].x + 6f, 3.5f, 30f), elbow = Vec3(0f, 0.3f, 1f)))
        val p3 = if (kind == "lats") p2 else p2.copy(armL = LimbPose.hand(Vec3(s.shoulders[1].x + 24f, 4f, -8f), elbow = Vec3(0f, -1f, 0f)))
        return rollRec(p3, if (kind == "lats") 6f else 10f, eq, camera = Camera(yaw = 18f, pitch = 44f), primary = setOf(if (kind == "lats") LATS else if (kind == "it") QUADS else CALVES))
    }

    private fun openBook(): Rec {
        val l = leg(88f, 0f, 92f)
        val closed = ground(sideLying(l, l, armR = arm(90f, 0f, 4f), armL = arm(90f, 0f, 4f)), dorsi = 0f, skip = emptySet())
        val open = closed.copy(twist = -46f, armR = arm(90f, 84f, 6f, rot = 0f), neck = -6f)
        return flow2(closed, open, 1.7f, pause = 0.5f, camera = Camera(yaw = 30f, pitch = 40f), primary = setOf(MID_BACK, CHEST), secondary = setOf(OBLIQUES))
    }

    private fun sideQuad(): Rec {
        val eq = strap(BodyAnchor.FOOT_R, BodyAnchor.HAND_R)
        fun pose(f: Float): Pose {
            val p = ground(sideLying(legR = leg(f, 0f, 128f), legL = leg(40f, 0f, 70f)), eq, dorsi = 0f, skip = setOf(Limb.ARM_R))
            return p.handOn(Side.RIGHT, eq, Vec3(0f, 1f, 0.3f)) { k -> leg(k, Side.RIGHT).end + Vec3(10f, 6f, 0f) }
        }
        return hold(pose(-4f), pose(-14f), camera = Camera(yaw = 24f, pitch = 26f), eq = eq, primary = setOf(QUADS))
    }

    private fun sideGroin(): Rec {
        fun pose(abd: Float): Pose {
            val p = ground(sideLying(legR = leg(40f, abd, 95f, rot = -10f), legL = leg(10f, 0f, 20f)), dorsi = 0f, skip = setOf(Limb.ARM_R))
            return p.handOn(Side.RIGHT, elbow = Vec3(0f, 1f, 0.5f)) { k -> lerp(leg(k, Side.RIGHT).root, leg(k, Side.RIGHT).mid, 0.45f) + Vec3(0f, 0f, 6f) }
        }
        return hold(pose(40f), pose(50f), camera = Camera(yaw = 28f, pitch = 34f), primary = setOf(ADDUCTORS))
    }

    private fun sideBody(): Rec {
        fun pose(sb: Float) = ground(sideLying(legR = leg(-10f, 0f, 4f), legL = leg(14f, 0f, 30f), armR = arm(172f, 4f, 6f)).copy(sideBend = sb), dorsi = -10f, skip = emptySet())
        return hold(pose(-8f), pose(-14f), camera = Camera(yaw = 18f, pitch = 44f), primary = setOf(LATS, OBLIQUES))
    }

    private fun sleeper(): Rec {
        val l = leg(50f, 0f, 70f)
        fun pose(rot: Float): Pose {
            val p = ground(sideLying(l, l, armL = arm(90f, 0f, 92f, rot = rot), armR = arm(40f, 0f, 30f)).copy(roll = 70f), dorsi = 0f, skip = setOf(Limb.ARM_R))
            return p.handOn(Side.RIGHT, elbow = Vec3(1f, 1f, 0.5f)) { k -> lerp(arm(k, Side.LEFT).mid, arm(k, Side.LEFT).end, 0.7f) + Vec3(0f, 5f, 0f) }
        }
        return hold(pose(20f), pose(45f), camera = Camera(yaw = 18f, pitch = 46f), primary = setOf(REAR_DELTS))
    }

    // ------------------------------------------------------------------ quadruped / kneeling

    private fun allFoursQuad(): Rec {
        fun pose(bend: Float): Pose {
            val q = quadruped()
            val p = q.copy(legR = leg(q.lean + 20f, 4f, bend), twist = -45f, sideBend = 30f).let { autoFeet(it, dorsi = -48f) }
            return p.handOn(Side.RIGHT, elbow = Vec3(0f, 1f, 0.6f)) { k -> leg(k, Side.RIGHT).end + Vec3(6f, 4f, 2f) }
                .handsDown(1.5f, 14f, sides = listOf(Side.LEFT))
        }
        return hold(pose(142f), pose(148f), camera = Camera(yaw = 30f, pitch = 16f), primary = setOf(QUADS), secondary = setOf(GLUTES))
    }

    private fun catCow(hold: Boolean): Rec {
        val cat = quadruped(lumbar = 16f, thoracic = 26f, neck = 28f)
        val cow = quadruped(lumbar = -20f, thoracic = -12f, neck = -34f)
        return if (hold) {
            hold(cat, quadruped(lumbar = 20f, thoracic = 32f, neck = 32f), camera = Camera(yaw = 22f, pitch = 8f), primary = setOf(MID_BACK, LOWER_BACK))
        } else {
            flow2(cow, cat, 1.6f, pause = 0.4f, camera = Camera(yaw = 22f, pitch = 8f), primary = setOf(LOWER_BACK, ABS), secondary = setOf(MID_BACK))
        }
    }

    private fun rollShins(): Rec {
        val rx = -24f
        val eq = listOf(roller(rx))
        val q = quadruped()
        val p0 = q.copy(legR = leg(q.lean - 20f, 3f, 120f), legL = leg(q.lean - 20f, 3f, 120f))
        val p1 = onRoller(autoFeet(p0, eq, -48f), eq, rx, 15f, w = 8f, skip = setOf(Limb.ARM_R, Limb.ARM_L))
        val s = sk(p1, eq)
        val p2 = p1.handsDown(4f, 17f, eq)
        return rollRec(p2, 8f, eq, primary = setOf(CALVES))
    }

    private fun frog(): Rec {
        fun pose(back: Float): Pose {
            val l = leg(84f, 52f, 92f, rot = 20f)
            val p0 = Pose(pelvis = Vec3(-back, 40f, 0f), lean = 80f, neck = -12f, legR = l, legL = l, armR = HANG, armL = HANG)
            val p = ground(p0, dorsi = -40f)
            val s = sk(p)
            return p.copy(armR = LimbPose.hand(Vec3(s.shoulders[0].x + 8f, 3.5f, 18f), elbow = Vec3(0f, -1f, 0.3f)),
                armL = LimbPose.hand(Vec3(s.shoulders[1].x + 8f, 3.5f, 18f), elbow = Vec3(0f, -1f, 0.3f)))
        }
        return hold(pose(0f), pose(4f), camera = Camera(yaw = 46f, pitch = 26f), primary = setOf(ADDUCTORS), secondary = setOf(GLUTES))
    }

    private fun quadHipCircles(): Rec {
        val q = quadruped()
        fun at(flex: Float, abd: Float) = autoFeet(q.copy(legR = leg(q.lean + flex, abd, 92f)), dorsi = -48f)
        val pts = listOf(at(0f, 6f), at(-6f, 40f), at(-36f, 44f), at(-46f, 14f), at(-22f, 2f))
        return circle(pts, 3.2f, camera = Camera(yaw = 34f, pitch = 22f), primary = setOf(GLUTES), secondary = setOf(ADDUCTORS))
    }

    private fun threadNeedle(): Rec {
        val q = quadruped()
        val s = sk(q)
        val open = q.copy(twist = -40f, armR = arm(140f, 30f, 6f, pron = 90f), neck = -20f)

        val threaded = q.copy(twist = 18f,
 thoracic = 8f, neck = 10f, armR = LimbPose.hand(Vec3(s.shoulders[0].x - 2f, 6f, -8f), elbow = Vec3(-1f, 0f, 0.3f)))

        return flow2(open, threaded, 1.9f, pause = 0.5f, camera = Camera(yaw = 30f, pitch = 18f), primary = setOf(MID_BACK), secondary = setOf(REAR_DELTS), viaThere = listOf("mid" to q))

    }

    private fun camel(): Rec {
        fun pose(ext: Float): Pose {
            val p = kneeling(lean = -10f - ext * 0.15f, lumbar = -ext, thoracic = -ext * 0.6f, neck = -26f, thigh = -12f)
            return p.handOn(Side.RIGHT, elbow = Vec3(1f, 0f, 0.4f)) { k -> leg(k, Side.RIGHT).end + Vec3(4f, 6f, 2f) }
                .handOn(Side.LEFT, elbow = Vec3(1f, 0f, 0.4f)) { k -> leg(k, Side.LEFT).end + Vec3(4f, 6f, -2f) }
        }
        return hold(pose(22f), pose(27f), camera = Camera(yaw = 22f, pitch = 8f), primary = setOf(ABS, QUADS), secondary = setOf(CHEST))
    }

    private fun childsPose(): Rec {
        fun pose(lean: Float): Pose {
            val l = leg(lean + 32f, 12f, 146f)
            val p = ground(Pose(pelvis = Vec3(0f, 30f, 0f), lean = lean, lumbar = 6f, thoracic = 4f, neck = 14f, legR = l, legL = l, armR = HANG, armL = HANG), dorsi = -50f)
            val s = sk(p)
            return p.copy(armR = LimbPose.hand(Vec3(s.shoulders[0].x + 34f, 3.5f, 18f), elbow = Vec3(0f, -1f, 0.3f)),
                armL = LimbPose.hand(Vec3(s.shoulders[1].x + 34f, 3.5f, 18f), elbow = Vec3(0f, -1f, 0.3f)))
        }
        return hold(pose(100f), pose(104f), camera = Camera(yaw = 22f, pitch = 10f), primary = setOf(LATS, LOWER_BACK), secondary = setOf(GLUTES))
    }

    private fun forearmStretch(): Rec {
        fun pose(back: Float): Pose {
            val q = quadruped(hipsBack = back)
            val s = sk(q)
            return q.copy(armR = LimbPose.hand(Vec3(s.shoulders[0].x + 8f + back * 0.2f, 3.5f, 17f), elbow = Vec3(-1f, 0f, 0.2f)).copy(endYaw = 180f),
                armL = LimbPose.hand(Vec3(s.shoulders[1].x + 8f + back * 0.2f, 3.5f, 17f), elbow = Vec3(-1f, 0f, 0.2f)).copy(endYaw = 180f))
        }
        val a = pose(0f)
        return hold(a, a.copy(lumbar = -6f, neck = -18f), camera = Camera(yaw = 26f, pitch = 10f), primary = setOf(FOREARMS))
    }

    private fun ballChest(): Rec {
        val eq = listOf(EquipmentItem("ball", EquipmentKind.STABILITY_BALL, Mount.Fixed(Vec3(10f, 30f, 62f)), size = 30f))
        fun pose(lean: Float): Pose {
            val p = kneeling(lean = lean, neck = -10f, thigh = 4f)
            val q = p.handOn(Side.RIGHT, eq, Vec3(-0.4f, -1f, 0.2f)) { _ -> Vec3(14f, 61f, 58f) }
            return q.copy(armL = arm(30f, 20f, 70f, rot = 40f))
        }
        return hold(pose(52f), pose(58f), camera = Camera(yaw = 50f, pitch = 22f), eq = eq, primary = setOf(CHEST), secondary = setOf(FRONT_DELTS))
    }

    private fun couch(): Rec {
        val eq = listOf(EquipmentItem("wall", EquipmentKind.WALL, Mount.Fixed(Vec3(-36f, 0f, 0f), yaw = 180f)))
        fun pose(x: Float, lean: Float): Pose {
            val rear = LimbPose(target = Vec3(-32f, 40f, 11f), pole = Vec3(0f, -1f, 0f), endPitch = 110f, endYaw = 4f)
            val front = foot(x + 46f, 12f, 8f, knee = Vec3(1f, 0.2f, 0.1f))
            val p = Pose(pelvis = Vec3(x, 49f, 0f), lean = lean, neck = -4f, legR = rear, legL = front,
                armR = arm(10f, 18f, 60f, rot = 40f), armL = arm(10f, 18f, 60f, rot = 40f))
            return p
        }
        return hold(pose(-10f, 4f), pose(-7f, -2f), camera = Camera(yaw = 24f, pitch = 8f), eq = eq, primary = setOf(QUADS), secondary = setOf(GLUTES))
    }

    /** Half kneeling: right knee down behind, left foot forward. */
    private fun halfKneel(x: Float, lean: Float, kneeBack: Float = 16f): Pose {
        val rear = LimbPose(target = Vec3(x - kneeBack - 40f, 10f, 11f), pole = Vec3(0.2f, -1f, 0f), endPitch = 70f, endYaw = 4f)
        val front = foot(x + 44f, 12f, 8f, knee = Vec3(1f, 0.2f, 0.1f))
        return Pose(pelvis = Vec3(x, 48f, 0f), lean = lean, neck = -4f, legR = rear, legL = front, armR = HANG, armL = HANG)
    }

    private fun kneelingHipFlexor(): Rec {
        val a = halfKneel(-4f, 2f).copy(armR = arm(170f, 14f, 8f, pron = 90f), armL = arm(20f, 30f, 60f, rot = 50f))
        val b = halfKneel(2f, -2f, kneeBack = 18f).copy(pelvis = Vec3(2f, 46f, 0f), armR = arm(176f, 10f, 6f, pron = 90f), armL = arm(20f, 30f, 60f, rot = 50f), thoracic = -6f)
        return flow2(a, b, 1.5f, pause = 0.6f, camera = Camera(yaw = 22f, pitch = 8f), primary = setOf(QUADS), secondary = setOf(ABS))
    }

    // ------------------------------------------------------------------ lunge stance

    private fun lungePose(x: Float, y: Float, frontX: Float, backX: Float, backPitch: Float = 60f, lean: Float = 4f, front: Side = Side.RIGHT): Pose {
        val fr = foot(frontX, 12f, 8f, knee = Vec3(1f, 0f, 0.1f))
        val bk = foot(backX, 11f, 4f, pitch = backPitch, knee = Vec3(1f, -0.4f, 0.05f))
        val p = Pose(pelvis = Vec3(x, y, 0f), lean = lean, armR = HANG, armL = HANG)
        return if (front == Side.RIGHT) p.copy(legR = fr, legL = bk) else p.copy(legL = fr, legR = bk)
    }

    private fun kneeToWall(): Rec {
        val eq = listOf(wall(40f))
        fun pose(x: Float, y: Float): Pose {
            val p = lungePose(x, y, 12f, -40f, backPitch = 50f, lean = 10f)
            return p.copy(armR = LimbPose.hand(Vec3(37f, 120f, 18f), elbow = Vec3(-0.3f, -1f, 0.5f)), armL = LimbPose.hand(Vec3(37f, 120f, 18f), elbow = Vec3(-0.3f, -1f, 0.5f)))
        }
        return flow2(pose(-14f, 84f), pose(-4f, 76f), 1.2f, pause = 0.4f, camera = Camera(yaw = 22f, pitch = 8f), eq = eq, primary = setOf(CALVES), static = "b")
    }

    private fun lizard(): Rec {
        fun pose(y: Float): Pose {
            val front = foot(56f, 22f, 20f, knee = Vec3(1f, 0f, 0.5f))
            val rear = LimbPose(target = Vec3(-62f, 9f, 11f), pole = Vec3(0.2f, -1f, 0f), endPitch = 70f, endYaw = 4f)
            val p = Pose(pelvis = Vec3(0f, y, 0f), lean = 41f, lumbar = 28f, thoracic = 22f, neck = -20f, legR = front, legL = rear, armR = HANG, armL = HANG)
            val s = sk(p)
            return p.copy(armR = LimbPose.hand(reachableFloor(s.shoulders[0], Side.RIGHT, 4f, 6f, 4f), elbow = Vec3(-1f, 0f, 0.3f)), armL = LimbPose.hand(reachableFloor(s.shoulders[1], Side.LEFT, 4f, 14f, 4f), elbow = Vec3(-1f, 0f, 0.3f)))
        }
        return hold(pose(42f), pose(40f), camera = Camera(yaw = 28f, pitch = 10f), primary = setOf(GLUTES, ADDUCTORS), secondary = setOf(QUADS))
    }

    private fun reverseLungeTwist(): Rec {
        val standY = hipHeightOver(0f, Body.ANKLE_HEIGHT, 11f, 0f, 4f)
        val hugR = arm(80f, -14f, 70f, rot = 10f)
        val stand = stand(11f).copy(armR = hugR, armL = hugR)
        val low = lungePose(-10f, 52f, 12f, -62f, front = Side.LEFT)
.copy(twist = 38f, armR = hugR, armL = hugR)
        val keys = mapOf("stand" to stand, "low" to low)
        val seq = listOf(Step("stand", 0.4f), Step("low", 1.4f), Step("low", 0.4f), Step("stand", 1.2f))
        check(standY > 0f)
        return Rec(keys, seq, "low", camera = Camera(yaw = 30f, pitch = 8f), primary = setOf(QUADS, GLUTES), secondary = setOf(OBLIQUES), alternate = true, shared = setOf("stand"))
    }

    private fun runners(): Rec {
        fun low(): Pose {
            val p = Pose(pelvis = Vec3(-4f, 46f, 0f), lean = 44f, lumbar = 24f, thoracic = 20f, neck = -18f,
                legR = foot(50f, 13f, 10f, knee = Vec3(1f, 0f, 0.15f)), legL = foot(-80f, 11f, 4f, pitch = 62f, knee = Vec3(1f, -0.3f, 0.05f)), armR = HANG, armL = HANG)
            val s = sk(p)
            return p.copy(armR = LimbPose.hand(reachableFloor(s.shoulders[0], Side.RIGHT, 6f, 30f, 4f), elbow = Vec3(-1f, 0f, 0.3f)), armL = LimbPose.hand(reachableFloor(s.shoulders[1], Side.LEFT, 6f, 30f, 4f), elbow = Vec3(-1f, 0f, 0.3f)))
        }
        val a = low()
        val hands = a.armR to a.armL
        val back = Pose(pelvis = Vec3(-18f, 58f, 0f), lean = 66f, lumbar = 26f, thoracic = 22f, neck = -4f,
            legR = LimbPose(target = Vec3(50f, 7.5f, 13f), pole = Vec3(1f, 0.3f, 0.15f), endPitch = -24f, endYaw = 10f),
            legL = foot(-80f, 11f, 4f, pitch = 50f, knee = Vec3(1f, -0.3f, 0.05f)), armR = hands.first, armL = hands.second)
        return flow2(a, back, 1.6f, pause = 0.6f, camera = Camera(yaw = 26f, pitch = 10f), primary = setOf(QUADS, HAMSTRINGS), secondary = setOf(GLUTES), static = "b")
    }

    private fun standingHipFlexor(): Rec {
        val a = lungePose(0f, 76f, 34f, -54f, backPitch = 55f, lean = -2f, front = Side.LEFT).copy(armR = arm(172f, 12f, 8f, pron = 90f), armL = arm(10f, 30f, 70f, rot = 50f))
        val b = a.copy(pelvis = Vec3(4f, 72f, 0f), lean = -6f, sideBend = -8f, thoracic = -4f)
        return hold(a, b, camera = Camera(yaw = 24f, pitch = 8f), primary = setOf(QUADS), secondary = setOf(ABS, OBLIQUES))
    }

    private fun worldsGreatest(): Rec {
        val base = Pose(pelvis = Vec3(0f, 48f, 0f), lean = 42f, lumbar = 24f, thoracic = 18f, neck = -16f,
            legR = foot(44f, 16f, 12f, knee = Vec3(1f, 0f, 0.25f)), legL = foot(-78f, 11f, 4f, pitch = 62f, knee = Vec3(1f, -0.3f, 0.05f)), armR = HANG, armL = HANG)
        val s = sk(base)
        val plant = LimbPose.hand(reachableFloor(s.shoulders[1], Side.LEFT, 6f, 16f, 4f), elbow = Vec3(-1f, 0f, 0.3f))
        val elbowDown = base.copy(armL = plant).handOn(Side.RIGHT, elbow = Vec3(-0.3f, -1f, 0.2f)) { k -> leg(k, Side.RIGHT).end + Vec3(-4f, 18f, -12f) }
        val reach = base.copy(armL = plant, twist = -46f, neck = -30f, armR = arm(100f, 16f, 4f, pron = 90f))
        return flow2(elbowDown, reach, 1.6f, pause = 0.6f, camera = Camera(yaw = 34f, pitch = 14f), primary = setOf(GLUTES, QUADS), secondary = setOf(MID_BACK, HAMSTRINGS))
    }

    // ------------------------------------------------------------------ plank / hanging

    private fun downDog(): Rec {
        fun pose(y: Float, lean: Float): Pose {
            val p0 = Pose(pelvis = Vec3(0f, y, 0f), lean = lean, thoracic = -6f, neck = -8f, armR = HANG, armL = HANG)
            val ax = -sqrt((legReach(3f).let { it * it } - (y - 10f) * (y - 10f) - 9f).coerceAtLeast(1f))
            val feet = foot(ax, 12f, 4f, pitch = 22f, knee = Vec3(1f, 0f, 0.1f))
            val p = p0.copy(legR = feet, legL = feet)
            val s = sk(p)
            val sh = midShoulder(s)
            val dx = sqrt(((Body.ARM_REACH - 1.5f).let { it * it } - (sh.y - 3.5f) * (sh.y - 3.5f) - 4f).coerceAtLeast(1f))
            return p.copy(armR = LimbPose.hand(Vec3(sh.x + dx, 3.5f, 21f), elbow = Vec3(-1f, 0f, 0.4f)), armL = LimbPose.hand(Vec3(sh.x + dx, 3.5f, 21f), elbow = Vec3(-1f, 0f, 0.4f)))
        }
        return hold(pose(88f, 128f), pose(91f, 132f), camera = Camera(yaw = 22f, pitch = 8f), primary = setOf(HAMSTRINGS, CALVES), secondary = setOf(FRONT_DELTS, LATS))
    }

    /** High plank on the hands, body straight on the toes. */
    private fun highPlank(): Pose {
        val shoulder = Vec3(34f, 4.5f + straightArmDrop(0f, 17f - Body.SHOULDER_IN_CHEST.z, slack = 1.5f), 0f)
        val pitch = 68f
        val ankleY = ankleHeightAt(pitch)
        val length = Body.LUMBAR + Body.THORACIC + Body.LEG_REACH
        val slope = Math.toDegrees(kotlin.math.atan2((shoulder.y - ankleY).toDouble(), length.toDouble())).toFloat()
        val hands = LimbPose.hand(Vec3(34f, 4.5f, 17f), elbow = Vec3(-1f, 0f, 0.3f))
        var p = Pose(pelvis = Vec3.ZERO, lean = 90f - slope, neck = -8f, armR = hands, armL = hands).shouldersAt(shoulder)
        val s = sk(p)
        val reach = legReach(3f)
        val ankleX = s.pelvis.x - sqrt((reach * reach - (s.pelvis.y - ankleY) * (s.pelvis.y - ankleY)).coerceAtLeast(1f))
        p = p.legs(LimbPose.foot(ankleX, 11f, 0f, pitch = pitch, knee = Vec3(0f, -1f, 0f)))
        return p
    }

    private fun groiner(): Rec {
        val plank = highPlank()
        val s = sk(plank)
        val inStep = plank.copy(lean = plank.lean + 3f,
            legR = foot(s.limb(Limb.ARM_R).end.x - 50f, 19f, 30f, pitch = 40f, knee = Vec3(0.6f, 0.3f, 0.8f)), pelvis = plank.pelvis + Vec3(-2f, 3f, 0f), legL = plank.legL.copy(endPitch = 76f))

        return flow2(plank, inStep, 0.8f, pause = 0.3f, camera = Camera(yaw = 34f, pitch = 16f), primary = setOf(ADDUCTORS, GLUTES), secondary = setOf(ABS), alternate = true)
    }

    private fun inchworm(): Rec {
        val f = foot(0f, 11f)
        val standP = stand(11f)
        // Fold: hands to the floor in front of the feet.
        val fold0 = Pose(pelvis = Vec3(-18f, hipHeightOver(0f, Body.ANKLE_HEIGHT, 11f, -18f, 44f), 0f), lean = 88f, lumbar = 28f, thoracic = 28f, neck = 14f, legR = f, legL = f, armR = HANG, armL = HANG)
        val fs = sk(fold0)
        val fold = fold0.copy(armR = arm(138f, 8f, 8f), armL = arm(138f, 8f, 8f))
        // Plank with the feet where they stood: build it, then shift it so the ankles stay put.
        val plank0 = highPlank()
        val ankle = sk(plank0).limb(Limb.LEG_R).end
        val d = Vec3(-ankle.x, 0f, 0f)
        val plank = plank0.shift(d).let { p -> p.copy(armR = p.armR.copy(target = p.armR.target + d), armL = p.armL.copy(target = p.armL.target + d), legR = p.legR.copy(target = p.legR.target + d), legL = p.legL.copy(target = p.legL.target + d)) }
        // Pike half-way: hands between the fold and the plank, heels lifting, hips high.
        val handX = lerp(fold.armR.target.x, plank.armR.target.x, 0.5f)
        val sh = Vec3(handX - 6f, 3.5f + straightArmDrop(6f, 2f, slack = 2f), 0f)
        val toes = foot(0f, 11f, 4f, pitch = 44f, knee = Vec3(1f, 0f, 0.1f))
        val ankleAt = Vec3(0f, ankleHeightAt(44f), 11f)

        fun pikeAt(lean: Float) = Pose(pelvis = Vec3.ZERO, lean = lean, lumbar = 8f, thoracic = 6f, neck = 0f, legR = toes, legL = toes).shouldersAt(sh)
        var lo = 80f; var hi = 160f
        repeat(20) {
            val m = (lo + hi) / 2f
            val hip = sk(pikeAt(m)).limb(Limb.LEG_R).root
            if (hip.distanceTo(ankleAt) > legReach(6f)) lo = m else hi = m
        }
        val hands = LimbPose.hand(Vec3(handX, 3.5f, 17f), elbow = Vec3(-1f, 0f, 0.3f))
        val walk = pikeAt((lo + hi) / 2f).copy(armR = hands, armL = hands)

        val keys = mapOf("stand" to standP, "fold" to fold, "walk" to walk, "plank" to plank)
        val seq = listOf(
            Step("stand", 0.4f), Step("fold", 1.1f), Step("plank", 1.4f, Easing.IN_OUT, listOf("walk")), Step("plank", 0.4f),
            Step("fold", 1.4f, Easing.IN_OUT, listOf("walk")), Step("stand", 1.1f),
        )
        return Rec(keys, seq, "walk", camera = Camera(yaw = 22f, pitch = 8f), primary = setOf(HAMSTRINGS, ABS), secondary = setOf(FRONT_DELTS, CHEST))
    }

    private fun supportedHang(): Rec {
        val barH = 195f

        val eq = listOf(EquipmentItem("bar", EquipmentKind.PULLUP_BAR, Mount.Fixed(Vec3(0f, 0f, 0f)), size = barH, length = 124f))
        fun pose(sink: Float): Pose {
            val f = foot(4f, 12f, 8f, pitch = 10f)
            val y = hipHeightOver(4f, 8.5f, 12f, 0f, 6f + sink * 3f) - sink * 0.2f
            return Pose(pelvis = Vec3(0f, y, 0f), lean = -2f, sideBend = 4f, legR = f, legL = f,
                armR = LimbPose.hand(Vec3(2f, barH, 20f), elbow = Vec3(0f, -1f, 0.6f)), armL = arm(10f, 20f, 20f))
        }
        return hold(pose(0f), pose(4f), camera = Camera(yaw = 40f, pitch = 4f), eq = eq, primary = setOf(LATS, FOREARMS))
    }
}
