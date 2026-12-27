@file:Suppress("unused")

package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.domain.MuscleRegion.ADDUCTORS
import com.fitviet.app.domain.MuscleRegion.CALVES
import com.fitviet.app.domain.MuscleRegion.FRONT_DELTS
import com.fitviet.app.domain.MuscleRegion.GLUTES
import com.fitviet.app.domain.MuscleRegion.HAMSTRINGS
import com.fitviet.app.domain.MuscleRegion.LOWER_BACK
import com.fitviet.app.domain.MuscleRegion.QUADS
import com.fitviet.app.domain.MuscleRegion.SIDE_DELTS
import com.fitviet.app.domain.MuscleRegion.TRICEPS
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Lower-body movement patterns: squats, lunges / single-leg work, calf raises.
 *
 * Templates for: SQUAT, LUNGE, CALF. Each `build` turns a [PatternRequest] into a [MotionSpec]; `variantOf`
 * picks the template variant for a catalog row (keyword rules on its catalogKey / familyKey), used by
 * [MotionDerivation] when the row has no explicit spec. Shared geometry helpers: TemplateKit.kt.
 *
 * Squat variants: back (also narrow / wide / olympic / safety-bar / Smith), front, bodyweight, db, goblet,
 * db_front, kb_front, landmine, zercher, overhead, oh_kb, sumo_db, cyclist, band, box, thruster, wall_ball,
 * man_maker, leg_press, leg_press_flat, wall_sit, hack, pendulum, reverse_hack, barbell_hack, belt_squat,
 * dip_belt, sissy, spanish, jefferson.
 * Lunge variants: forward, walking, reverse, deficit_reverse, split, bulgarian, ffe_split, suspension_split,
 * lateral, cossack, curtsy, step_up, step_up_knee, lateral_step_up, step_down, pistol, box_pistol,
 * assisted_pistol, skater, pass_through, tgu.
 * Calf variants: standing, seated, donkey, leg_press_calf, hack_calf.
 */
internal object LowerPatterns {

    fun build(req: PatternRequest): MotionSpec = when (req.pattern) {
        MovementPattern.SQUAT -> squatFamily(req)
        MovementPattern.LUNGE -> lungeFamily(req)
        MovementPattern.CALF -> calfFamily(req)
        else -> unsupported(req)
    }

    fun variantOf(row: MotionRow): String? = when (row.pattern) {
        "SQUAT" -> squatVariant(row.key) ?: row.familyKey?.let { squatVariant(it) }
        "LUNGE" -> lungeVariant(row.key) ?: row.familyKey?.let { lungeVariant(it) }
        "CALF" -> calfVariant(row.key, row.position) ?: row.familyKey?.let { calfVariant(it, row.position) }
        else -> null
    }

    private fun String.has(vararg w: String) = w.any { contains(it) }

    private fun squatVariant(k: String): String? = when {
        k == "seated-leg-press" -> "leg_press_flat"
        k.has("leg-press") -> "leg_press"
        k.has("wall-sit") -> "wall_sit"
        k.has("reverse-hack") -> "reverse_hack"
        k.has("barbell-hack") -> "barbell_hack"
        k.has("pendulum") -> "pendulum"
        k.has("hack-squat") -> "hack"
        k.has("dip-belt") -> "dip_belt"
        k.has("belt-squat") -> "belt_squat"
        k.has("sissy") -> "sissy"
        k.has("spanish") -> "spanish"
        k.has("box-squat") -> "box"
        k.has("thruster") -> "thruster"
        k.has("wall-ball") -> "wall_ball"
        k.has("man-maker") -> "man_maker"
        k.has("goblet") -> "goblet"
        k.has("landmine") -> "landmine"
        k.has("zercher") -> "zercher"
        k.has("overhead-kettlebell") -> "oh_kb"
        k.has("overhead-squat") -> "overhead"
        k.has("kettlebell-front") -> "kb_front"
        k.has("dumbbell-front") -> "db_front"
        k.has("front-squat") -> "front"
        k.has("sumo") -> "sumo_db"
        k.has("cyclist") -> "cyclist"
        k.has("jefferson") -> "jefferson"
        k.has("band-squat") -> "band"
        k.has("bodyweight-squat") -> "bodyweight"
        k.has("dumbbell-squat") -> "db"
        k.has("barbell-squat", "narrow-stance-squat", "wide-stance-squat", "olympic-squat", "safety-bar", "smith-machine-squat") -> "back"
        else -> null
    }

    private fun lungeVariant(k: String): String? = when {
        k.has("turkish") -> "tgu"
        k.has("pass-through") -> "pass_through"
        k.has("suspension-split") -> "suspension_split"
        k.has("front-foot-elevated") -> "ffe_split"
        k.has("bulgarian") -> "bulgarian"
        k.has("split-squat") -> "split"
        k.has("deficit-reverse") -> "deficit_reverse"
        k.has("smith-machine-reverse") -> "split"
        k.has("reverse-lunge") -> "reverse"
        k.has("walking-lunge") -> "walking"
        k.has("lateral-step-up") -> "lateral_step_up"
        k.has("knee-raise") -> "step_up_knee"
        k.has("step-up") -> "step_up"
        k.has("step-down") -> "step_down"
        k.has("lateral-lunge") -> "lateral"
        k.has("cossack") -> "cossack"
        k.has("curtsy") -> "curtsy"
        k.has("box-pistol") -> "box_pistol"
        k.has("assisted-pistol") -> "assisted_pistol"
        k.has("pistol") -> "pistol"
        k.has("skater") -> "skater"
        k.has("lunge") -> "forward"
        else -> null
    }

    private fun calfVariant(k: String, position: String): String? = when {
        k.has("donkey") -> "donkey"
        k.has("leg-press") -> "leg_press_calf"
        k.has("hack-squat") -> "hack_calf"
        k.has("seated") -> "seated"
        k.has("calf-raise") -> "standing"
        else -> null
    }

    // ================================================================== holds (what the hands carry)

    private enum class HoldKind {
        BACK_BAR, FRONT_BAR, SMITH_BACK, SMITH_FRONT, ZERCHER, OVERHEAD_BAR, OH_KB, DB_SIDES, DB_SHOULDERS, KB_RACK,
        GOBLET_KB, GOBLET_DB, SUMO_DB, PLATE_CHEST, BAND_SHOULDERS, LANDMINE, ARMS_FORWARD, ARMS_HANG, HANDS_HIPS,
    }

    /** Equipment and arm drivers for a hold; [lean] is the trunk lean of the pose the arms are for (FK arms hang plumb). */
    private class Hold(val kind: HoldKind, val eq: List<EquipmentItem>, val bar: Boolean, val arms: (lean: Float) -> Pair<LimbPose, LimbPose>)

    private fun hold(kind: HoldKind, p: MotionParams, barX: Float = MIDFOOT): Hold {
        fun both(l: LimbPose): (Float) -> Pair<LimbPose, LimbPose> = { _ -> l to l }
        return when (kind) {
            HoldKind.BACK_BAR, HoldKind.SMITH_BACK -> {
                val eq = mutableListOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.UPPER_BACK)))
                if (kind == HoldKind.SMITH_BACK) eq += EquipmentItem("smith", EquipmentKind.SMITH_RACK, Mount.Fixed(Vec3(barX, 0f, 0f)))
                Hold(kind, eq, true, both(LimbPose.hand(Vec3(0f, 0f, gripZ(p, 40f).coerceAtLeast(36f)), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-0.9f, -1f, 0.25f))))
            }
            HoldKind.FRONT_BAR, HoldKind.SMITH_FRONT -> {
                val eq = mutableListOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.FRONT_RACK)))
                if (kind == HoldKind.SMITH_FRONT) eq += EquipmentItem("smith", EquipmentKind.SMITH_RACK, Mount.Fixed(Vec3(barX, 0f, 0f)))
                // Clean-grip rack: fingertips under the bar just outside the shoulders, elbows high and forward.
                Hold(kind, eq, true, both(LimbPose.hand(Vec3(4f, -1f, 30f), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(1f, -0.3f, 0.7f))))
            }
            HoldKind.ZERCHER -> Hold(
                kind, listOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.CHEST, Vec3(9f, -14f, 0f)))), true,
                both(LimbPose.hand(Vec3(27f, 9f, 7f), TargetSpace.CHEST, elbow = Vec3(0.2f, -1f, 0.35f))),
            )
            HoldKind.OVERHEAD_BAR -> Hold(
                kind, listOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.HEAD, Vec3(15f, 41f, 0f)))), true,
                both(LimbPose.hand(Vec3(0f, 0f, 44f), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(-0.3f, 0f, 1f))),
            )
            HoldKind.OH_KB -> Hold(
                kind, listOf(EquipmentItem("kb", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HAND_R), length = 1f)), false,
            ) { _ -> LimbPose.armFk(flex = 172f, abd = 6f, bend = 4f, pronation = 90f) to LimbPose.armFk(flex = 30f, abd = 40f, bend = 14f) }
            HoldKind.DB_SIDES -> Hold(
                kind,
                listOf(EquipmentItem("db_r", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_R)), EquipmentItem("db_l", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_L))),
                false,
            ) { lean -> LimbPose.armFk(flex = lean * 0.92f, abd = 8f, bend = 6f, pronation = 90f).let { it to it } }
            HoldKind.DB_SHOULDERS -> Hold(
                kind,
                listOf(EquipmentItem("db_r", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_R)), EquipmentItem("db_l", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_L))),
                false, both(LimbPose.hand(Vec3(18f, 17f, 15f), TargetSpace.CHEST, elbow = Vec3(1f, -0.7f, 0.3f)).copy(endYaw = 90f)),
            )
            HoldKind.KB_RACK -> Hold(
                kind,
                listOf(
                    EquipmentItem("kb_r", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HAND_R), length = 1f),
                    EquipmentItem("kb_l", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HAND_L), length = 1f),
                ),
                false, both(LimbPose.hand(Vec3(18f, 15f, 10f), TargetSpace.CHEST, elbow = Vec3(0.6f, -1f, 0.15f)).copy(endYaw = 90f)),
            )
            HoldKind.GOBLET_KB, HoldKind.GOBLET_DB -> Hold(
                kind,
                listOf(
                    if (kind == HoldKind.GOBLET_KB) {
                        EquipmentItem("kb", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HANDS))
                    } else {
                        EquipmentItem("db", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HANDS))
                    },
                ),
                false, both(LimbPose.hand(Vec3(21f, 9f, 5f), TargetSpace.CHEST, elbow = Vec3(0.15f, -1f, 0.45f))),
            )
            HoldKind.SUMO_DB -> Hold(
                kind, listOf(EquipmentItem("db", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HANDS, Vec3(0f, -9f, 0f)))), false,
            ) { lean -> LimbPose.armFk(flex = lean * 0.9f, abd = -12f, bend = 4f, pronation = 90f).let { it to it } }
            HoldKind.PLATE_CHEST -> Hold(
                kind, listOf(EquipmentItem("plate", EquipmentKind.PLATE, Mount.Anchored(BodyAnchor.CHEST, Vec3(7f, 0f, 0f)), size = 17f)), false,
                both(LimbPose.hand(Vec3(21f, 12f, 8f), TargetSpace.CHEST, elbow = Vec3(0.2f, -1f, 0.5f))),
            )
            HoldKind.BAND_SHOULDERS -> Hold(
                kind,
                listOf(
                    EquipmentItem("band_r", EquipmentKind.BAND, Mount.Anchored(BodyAnchor.FOOT_R, Vec3(6f, -7f, 0f)), link = "grip_r"),
                    EquipmentItem("band_l", EquipmentKind.BAND, Mount.Anchored(BodyAnchor.FOOT_L, Vec3(6f, -7f, 0f)), link = "grip_l"),
                    EquipmentItem("grip_r", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_R)),
                    EquipmentItem("grip_l", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_L)),
                ),
                false, both(LimbPose.hand(Vec3(19f, 19f, 16f), TargetSpace.CHEST, elbow = Vec3(1f, -0.7f, 0.3f))),
            )
            HoldKind.LANDMINE -> Hold(
                kind,
                listOf(
                    EquipmentItem("lm", EquipmentKind.LANDMINE, Mount.Fixed(Vec3(150f, 0f, 0f)), link = "lm_end"),
                    EquipmentItem("lm_end", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.CHEST, Vec3(30f, -16f, 0f))),
                ),
                false, both(LimbPose.hand(Vec3(22f, 10f, 4f), TargetSpace.CHEST, elbow = Vec3(0.2f, -1f, 0.5f))),
            )
            HoldKind.ARMS_FORWARD -> Hold(kind, emptyList(), false) { lean ->
                LimbPose.armFk(flex = 62f + lean * 0.7f, abd = 8f, bend = 10f).let { it to it }
            }
            HoldKind.ARMS_HANG -> Hold(kind, emptyList(), false) { lean -> LimbPose.armFk(flex = lean * 0.85f + 3f, abd = 8f, bend = 10f).let { it to it } }
            HoldKind.HANDS_HIPS -> Hold(kind, emptyList(), false, both(LimbPose.hand(Vec3(2f, -24f, 21f), TargetSpace.CHEST, elbow = Vec3(-0.3f, 0f, 1f))))
        }
    }

    /** The hold a squat / lunge / calf raise uses for its implement (and variant). */
    private fun holdFor(req: PatternRequest, front: Boolean = false, bodyweight: HoldKind = HoldKind.ARMS_HANG): HoldKind = when (req.implement) {
        Implement.BARBELL -> if (front) HoldKind.FRONT_BAR else HoldKind.BACK_BAR
        Implement.SMITH_MACHINE -> if (front) HoldKind.SMITH_FRONT else HoldKind.SMITH_BACK
        Implement.DUMBBELL -> HoldKind.DB_SIDES
        Implement.KETTLEBELL -> HoldKind.GOBLET_KB
        Implement.PLATE -> HoldKind.PLATE_CHEST
        Implement.BAND -> HoldKind.BAND_SHOULDERS
        Implement.MEDICINE_BALL -> HoldKind.GOBLET_KB
        else -> bodyweight
    }

    private fun Pose.withArms(h: Hold): Pose {
        val (r, l) = h.arms(lean)
        return copy(armR = r, armL = l)
    }

    // ================================================================== squat

    private fun squatFamily(req: PatternRequest): MotionSpec = when (val v = req.variant ?: "back") {
        "back", "front", "bodyweight", "db", "goblet", "db_front", "kb_front", "landmine", "zercher", "overhead", "oh_kb",
        "sumo_db", "cyclist", "band", "box",
        -> freeSquat(req, v)
        "thruster" -> thruster(req)
        "wall_ball" -> wallBall(req)
        "man_maker" -> manMaker(req)
        "leg_press" -> legPress(req, flat = false, calf = false)
        "leg_press_flat" -> legPress(req, flat = true, calf = false)
        "wall_sit" -> wallSit(req)
        "hack", "pendulum", "reverse_hack" -> hackSquat(req, v, calf = false)
        "barbell_hack" -> barbellHack(req)
        "belt_squat", "dip_belt" -> beltSquat(req, v)
        "sissy" -> sissy(req)
        "spanish" -> spanish(req)
        "jefferson" -> jefferson(req)
        else -> unsupported(req)
    }

    private class SquatSetup(
        val stance: Float,
        val toeOut: Float,
        val depth: Float,
        /** Fixed bottom lean, or null: the smallest lean (from [minLean]) that keeps the ankle in range. */
        val lean: Float?,
        val minLean: Float,
        val heelPitch: Float,
        val hold: Hold,
    )

    private fun squatHoldKind(req: PatternRequest, v: String): HoldKind = when (v) {
        "back" -> when {
            req.implement == Implement.SMITH_MACHINE -> HoldKind.SMITH_BACK
            req.variant == null && req.params.s("barPosition", "back") == "front" -> HoldKind.FRONT_BAR
            else -> HoldKind.BACK_BAR
        }
        "front" -> if (req.implement == Implement.SMITH_MACHINE) HoldKind.SMITH_FRONT else HoldKind.FRONT_BAR
        "bodyweight" -> HoldKind.ARMS_FORWARD
        "db", "cyclist" -> HoldKind.DB_SIDES
        "goblet" -> if (req.implement == Implement.DUMBBELL) HoldKind.GOBLET_DB else HoldKind.GOBLET_KB
        "db_front" -> HoldKind.DB_SHOULDERS
        "kb_front" -> HoldKind.KB_RACK
        "landmine" -> HoldKind.LANDMINE
        "zercher" -> HoldKind.ZERCHER
        "overhead" -> HoldKind.OVERHEAD_BAR
        "oh_kb" -> HoldKind.OH_KB
        "sumo_db" -> HoldKind.SUMO_DB
        "band" -> HoldKind.BAND_SHOULDERS
        "box" -> when (req.implement) {
            Implement.BARBELL -> HoldKind.BACK_BAR
            Implement.DUMBBELL -> HoldKind.DB_SIDES
            else -> HoldKind.ARMS_FORWARD
        }
        else -> HoldKind.ARMS_FORWARD
    }

    private fun squatSetup(req: PatternRequest, v: String): SquatSetup {
        val p = req.params
        val explicit = v == "back" && req.variant == null
        val kind = squatHoldKind(req, v)
        val toeOut = when (v) {
            "back" -> p.f("toeOut", 20f)
            "sumo_db" -> 32f
            "cyclist" -> 6f
            else -> 18f
        }
        val stance = when (v) {
            "sumo_db" -> stanceZ(p, 30f)
            "cyclist" -> stanceZ(p, 9f)
            "back" -> stanceZ(p, 17f)
            else -> stanceZ(p, 16f)
        }
        val barX = MIDFOOT * cos(toeOut.toRad())
        val depth = when {
            v == "back" -> p.f("depth", 41f)
            v == "overhead" || v == "oh_kb" -> 45f
            v == "cyclist" -> 44f
            v == "sumo_db" -> 46f
            else -> 42f
        }
        val lean = if (explicit) {
            p.f("leanBottom", when (kind) { HoldKind.FRONT_BAR -> 22f; HoldKind.BACK_BAR -> 41f; else -> 30f })
        } else {
            null
        }
        val minLean = when (kind) {
            HoldKind.BACK_BAR, HoldKind.SMITH_BACK -> 38f
            HoldKind.FRONT_BAR, HoldKind.SMITH_FRONT, HoldKind.OVERHEAD_BAR, HoldKind.OH_KB -> 16f
            HoldKind.GOBLET_KB, HoldKind.GOBLET_DB, HoldKind.KB_RACK, HoldKind.DB_SHOULDERS, HoldKind.ZERCHER, HoldKind.LANDMINE -> 20f
            else -> 26f
        }
        return SquatSetup(stance, toeOut, depth, lean, minLean, if (v == "cyclist") 14f else 0f, hold(kind, p, barX))
    }

    /** Standing top and squat bottom with the load (bar / centre of mass) balanced over midfoot. */
    /** Top, bottom, and (for searched bottoms) a via pose half-way down that keeps the ankles in range on the way. */
    private class SquatPoses(val top: Pose, val bottom: Pose, val mid: Pose?) {
        operator fun component1() = top
        operator fun component2() = bottom
        val keys: Map<String, Pose> get() = if (mid != null) mapOf("top" to top, "mid" to mid, "bottom" to bottom) else mapOf("top" to top, "bottom" to bottom)
        val via: List<String> get() = if (mid != null) listOf("mid") else emptyList()
    }

    private fun squatPoses(s: SquatSetup, extraEq: List<EquipmentItem> = emptyList()): SquatPoses {
        val eq = s.hold.eq + extraEq
        val knee = Vec3(1f, 0f, tan(s.toeOut.toRad()) + 0.05f)
        val feet = LimbPose.foot(0f, s.stance, s.toeOut, pitch = s.heelPitch, knee = knee)
        val midfoot = MIDFOOT * cos(s.toeOut.toRad())
        // Bar loads balance the bar over midfoot; otherwise the shoulders sit a little ahead of midfoot (the
        // thighs, shanks and a load held in front carry the centre of mass forward of the pelvis–shoulder midpoint).
        fun balanceX(sk: Skeleton): Float = if (s.hold.bar) sk.equipment(BAR)!!.position.x else lerp(sk.pelvis.x, midShoulder(sk).x, 0.78f)
        fun place(pose: Pose): Pose {
            var q = pose
            repeat(3) { q = q.shift(Vec3(midfoot - balanceX(solve(q, eq)), 0f, 0f)) }
            return q
        }
        val ankleY = ankleHeightAt(s.heelPitch)
        var top = Pose(pelvis = Vec3(0f, Body.HIP_HEIGHT - 3f, 0f), lean = 4f, neck = -3f, legR = feet, legL = feet, effort = 0.15f).withArms(s.hold)
        top = place(top)
        top = top.copy(pelvis = Vec3(top.pelvis.x, hipHeightOver(0f, ankleY, s.stance, top.pelvis.x, 6f), 0f))
        top = place(top)
        fun bottomAt(depth: Float, lean: Float) = place(
            Pose(pelvis = Vec3(-15f, depth, 0f), lean = lean, neck = -lean * 0.35f, legR = feet, legL = feet, effort = 1f).withArms(s.hold),
        )
        val bottom = if (s.lean != null) {
            bottomAt(s.depth, s.lean)
        } else {
            // The deepest bottom (from the template depth, up to 12 cm higher) whose ankles and hips stay in range,
            // with the least trunk lean that achieves it.
            var found: Pose? = null
            var depth = s.depth
            search@ while (depth <= s.depth + 12f) {
                var lean = s.minLean
                while (lean <= 56f) {
                    val b = bottomAt(depth, lean)
                    val a = JointAngles.of(solve(b, eq))
                    if (a.ankleDorsi[0] <= 39f && a.ankleDorsi[1] <= 39f && a.hipFlex[0] <= 132f && a.hipFlex[1] <= 132f) {
                        found = b
                        break@search
                    }
                    lean += 3f
                }
                depth += 2f
            }
            found ?: bottomAt(s.depth + 12f, 40f)
        }
        if (s.lean != null) return SquatPoses(top, bottom, null)
        val midDepth = (top.pelvis.y + bottom.pelvis.y) / 2f
        var lean = lerp(top.lean, bottom.lean, 0.35f)
        var mid = bottomAt(midDepth, lean)
        while (lean < bottom.lean) {
            val a = JointAngles.of(solve(mid, eq))
            if (a.ankleDorsi[0] <= 36f && a.ankleDorsi[1] <= 36f) break
            lean += 3f
            mid = bottomAt(midDepth, lean)
        }
        return SquatPoses(top, bottom, mid.copy(effort = 0.7f))
    }

    private fun freeSquat(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        var s = squatSetup(req, v)
        val extra = ArrayList<EquipmentItem>()
        if (v == "cyclist") extra += EquipmentItem("wedge", EquipmentKind.BOX, Mount.Fixed(Vec3(-3f, 0f, 0f)), size = 4.5f, length = 14f)
        var sp = squatPoses(s, extra)
        var (top, bottom) = sp
        if (v == "box") {
            // Sit back onto a box: lower the bottom until the seat touches the box top.
            val boxH = 44f
            repeat(2) {
                val sk = solve(bottom, s.hold.eq)
                val seat = sk.pelvis + sk.pelvisFrame * Body.ANCHOR_SEAT
                s = SquatSetup(s.stance, s.toeOut, s.depth + (boxH + 0.5f - seat.y), s.lean, s.minLean, s.heelPitch, s.hold)
                sp = squatPoses(s, extra)
                top = sp.top; bottom = sp.bottom
            }
            val sk = solve(bottom, s.hold.eq)
            val seat = sk.pelvis + sk.pelvisFrame * Body.ANCHOR_SEAT
            extra += EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(seat.x - 6f, 0f, 0f)), size = boxH, length = 40f)
        }
        val heavy = s.hold.bar || v == "goblet" || v == "db" || v == "kb_front" || v == "db_front"
        return MotionSpec(
            id = req.id,
            keyframes = sp.keys,
            sequence = lowerFirst("top", "bottom", Tempo.from(p, Tempo(ecc = 2f, pause = if (v == "box") 0.5f else 0.3f, con = 1.1f, hold = 0.6f)), viaDown = sp.via),
            staticPose = "bottom",
            camera = Camera(yaw = if (heavy) 28f else 26f, pitch = 8f),
            equipment = s.hold.eq + extra,
            primary = setOf(QUADS, GLUTES),
            secondary = setOf(ADDUCTORS, HAMSTRINGS, LOWER_BACK),
        )
    }

    /** Front squat into an overhead press (dumbbells or kettlebells at the shoulders). */
    private fun thruster(req: PatternRequest): MotionSpec {
        val kind = if (req.implement == Implement.KETTLEBELL) HoldKind.KB_RACK else HoldKind.DB_SHOULDERS
        val h = hold(kind, req.params)
        val s = SquatSetup(stanceZ(req.params, 16f), 18f, 43f, null, 20f, 0f, h)
        val sp = squatPoses(s)
        val (top, bottom) = sp
        val up = LimbPose.armFk(flex = 170f, abd = 12f, bend = 6f, pronation = 90f)
        val press = top.copy(arms = up, effort = 0.8f)
        return MotionSpec(
            id = req.id,
            keyframes = sp.keys + ("press" to press),
            sequence = listOf(
                Step("top", 0.3f),
                Step("bottom", 1.3f, Easing.IN_OUT, sp.via),
                Step("bottom", 0.15f),
                Step("press", 1.0f, Easing.IN_OUT, sp.via + "top"),
                Step("press", 0.3f),
                Step("top", 0.9f),
            ),
            staticPose = "bottom",
            camera = Camera(yaw = 28f, pitch = 8f),
            equipment = h.eq,
            primary = setOf(QUADS, GLUTES, FRONT_DELTS),
            secondary = setOf(TRICEPS, SIDE_DELTS, HAMSTRINGS),
        )
    }

    private fun Pose.copy(arms: LimbPose, effort: Float) = copy(armR = arms, armL = arms, effort = effort)

    /** Squat with a medicine ball at the chest, drive up and throw it to a target on the wall, catch. */
    private fun wallBall(req: PatternRequest): MotionSpec {
        val ball = "ball"
        val wallX = 70f
        val eq = listOf(
            EquipmentItem(ball, EquipmentKind.MEDICINE_BALL, Mount.Keyed(Vec3(30f, 130f, 0f)), size = 12f),
            EquipmentItem("wall", EquipmentKind.WALL, Mount.Fixed(Vec3(wallX, 0f, 0f))),
        )
        val hands = LimbPose.hand(Vec3(-3f, 1f, 11.5f), TargetSpace.EQUIPMENT, ball, elbow = Vec3(0.1f, -1f, 0.5f))
        val h = Hold(HoldKind.GOBLET_KB, emptyList(), false) { _ -> hands to hands }
        val s = SquatSetup(stanceZ(req.params, 17f), 18f, 43f, null, 22f, 0f, h)
        fun withBall(pose: Pose): Pose {
            val sk = solve(pose.copy(armR = LimbPose.ARM_HANG, armL = LimbPose.ARM_HANG), emptyList())
            val at = sk.waist + sk.chestFrame * Vec3(30f, 10f, 0f)
            return pose.copy(equipment = mapOf(ball to at))
        }
        val sp = squatPoses(s)
        val top = withBall(sp.top)
        val bottom = withBall(sp.bottom)
        val mid = sp.mid?.let { withBall(it) }
        val up = LimbPose.armFk(flex = 150f, abd = 10f, bend = 10f)
        val throwPose = top.copy(armR = up, armL = up, lean = -2f, neck = -14f, effort = 0.9f)
        val tsk = solve(throwPose, eq)
        val release = lerp(tsk.limb(Limb.ARM_R).end, tsk.limb(Limb.ARM_L).end, 0.5f) + Vec3(4f, 6f, 0f)
        val throwK = throwPose.copy(equipment = mapOf(ball to Vec3(release.x, release.y, 0f)))
        val flight = throwPose.copy(arms = LimbPose.armFk(flex = 140f, abd = 12f, bend = 14f), effort = 0.5f).copy(equipment = mapOf(ball to Vec3(wallX - 13f, 250f, 0f)))
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("top" to top, "bottom" to bottom, "throw" to throwK, "flight" to flight) + listOfNotNull(mid?.let { "mid" to it }),
            sequence = listOf(
                Step("top", 0.25f),
                Step("bottom", 0.9f, Easing.IN_OUT, sp.via),
                Step("bottom", 0.1f),
                Step("throw", 0.55f, Easing.IN_OUT, sp.via),
                Step("flight", 0.45f, Easing.OUT),
                Step("top", 0.7f, Easing.IN),
            ),
            staticPose = "bottom",
            camera = Camera(yaw = 26f, pitch = 6f),
            equipment = eq,
            primary = setOf(QUADS, GLUTES, FRONT_DELTS),
            secondary = setOf(TRICEPS, HAMSTRINGS),
        )
    }

    /** Man maker: dumbbells on the floor → plank on the bells → push-up → row each side → jump in → clean → thruster. */
    private fun manMaker(req: PatternRequest): MotionSpec {
        val eq = listOf(
            EquipmentItem("db_r", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_R)),
            EquipmentItem("db_l", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_L)),
        )
        val width = 13f
        val standFoot = LimbPose.foot(0f, width, 8f)
        val standY = hipHeightOver(0f, Body.ANKLE_HEIGHT, width, -1f, 5f)
        val hang = LimbPose.armFk(flex = 2f, abd = 8f, bend = 6f, pronation = 90f)
        val stand = Pose(pelvis = Vec3(-1f, standY, 0f), lean = 2f, legR = standFoot, legL = standFoot, armR = hang, armL = hang, effort = 0.2f)
        // Hands on the bells on the floor (grip 6.5 cm up), shoulders over them.
        val handX = 34f
        val gripY = 7f
        val handsDown = LimbPose.hand(Vec3(handX, gripY, 17f), elbow = Vec3(-1f, 0f, 0.3f)).copy(endYaw = 90f)
        val shoulder = Vec3(handX, gripY + straightArmDrop(0f, 17f - Body.SHOULDER_IN_CHEST.z, slack = 1.5f), 0f)
        fun overHands(proto: Pose) = proto.shift(shoulder - midShoulder(solve(proto, emptyList())))
        val crouchFoot = LimbPose.foot(0f, width + 3f, 15f, pitch = 26f, knee = Vec3(1f, 0f, 0.3f))
        val crouch = overHands(Pose(pelvis = Vec3.ZERO, lean = 58f, neck = -22f, legR = crouchFoot, legL = crouchFoot, armR = handsDown, armL = handsDown, effort = 0.6f))
        val pitch = 68f
        val ankleY = ankleHeightAt(pitch)
        val length = Body.LUMBAR + Body.THORACIC + Body.LEG_REACH
        val slope = Math.toDegrees(kotlin.math.atan2((shoulder.y - ankleY).toDouble(), length.toDouble())).toFloat()
        var plank = overHands(Pose(pelvis = Vec3.ZERO, lean = 90f - slope, neck = -8f, armR = handsDown, armL = handsDown, effort = 0.8f))
        val psk = solve(plank, emptyList())
        val reach = legReach(3f)
        val ankleX = psk.pelvis.x - sqrt((reach * reach - (psk.pelvis.y - ankleY) * (psk.pelvis.y - ankleY)).coerceAtLeast(1f))
        val plankFoot = LimbPose.foot(ankleX, width, 0f, pitch = pitch, knee = Vec3(0f, -1f, 0f))
        plank = plank.legs(plankFoot)
        // Push-up bottom: chest lowered between the hands, elbows bend.
        val pushShoulder = shoulder + Vec3(-2f, -24f, 0f)
        val pushProto = plank.copy(lean = 90f - slope + 6f, armR = handsDown.copy(pole = Vec3(-0.6f, 0f, 1f)), armL = handsDown.copy(pole = Vec3(-0.6f, 0f, 1f)))
        val push = pushProto.shift(pushShoulder - midShoulder(solve(pushProto, emptyList()))).copy(effort = 1f)
        // Row: one bell lifted to the ribs while the body stays square on the other hand.
        val rowArm = LimbPose.hand(Vec3(4f, 2f, 17f), TargetSpace.CHEST, elbow = Vec3(-1f, 0.4f, 0.2f)).copy(endYaw = 90f)
        val rowR = plank.copy(armR = rowArm, effort = 0.9f)
        val rowL = plank.copy(armL = rowArm, effort = 0.9f)
        val kickFoot = LimbPose(target = Vec3(lerp(0f, ankleX, 0.6f), 28f, width + 3f), pole = Vec3(-0.2f, -1f, 0.1f), endPitch = 55f, endYaw = 8f)
        val kick = overHands(Pose(pelvis = Vec3.ZERO, lean = lerp(58f, 90f - slope, 0.5f) + 4f, neck = -14f, legR = kickFoot, legL = kickFoot, armR = handsDown, armL = handsDown, effort = 0.7f))
        val rack = LimbPose.hand(Vec3(18f, 17f, 15f), TargetSpace.CHEST, elbow = Vec3(1f, -0.7f, 0.3f)).copy(endYaw = 90f)
        val squatFoot = LimbPose.foot(0f, width + 3f, 16f, knee = Vec3(1f, 0f, 0.35f))
        val squatBottom = Pose(pelvis = Vec3(-14f, 48f, 0f), lean = 26f, neck = -8f, legR = squatFoot, legL = squatFoot, armR = rack, armL = rack, effort = 0.9f)
        val rackStand = stand.copy(armR = rack, armL = rack, effort = 0.5f)
        val up = LimbPose.armFk(flex = 170f, abd = 12f, bend = 6f, pronation = 90f)
        val press = stand.copy(armR = up, armL = up, effort = 0.8f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf(
                "stand" to stand, "crouch" to crouch, "kick" to kick, "plank" to plank, "push" to push, "rowR" to rowR, "rowL" to rowL,
                "squat" to squatBottom, "rack" to rackStand, "press" to press,
            ),
            sequence = listOf(
                Step("stand", 0.3f),
                Step("crouch", 0.6f),
                Step("plank", 0.5f, Easing.IN_OUT, listOf("kick")),
                Step("push", 0.6f),
                Step("plank", 0.5f),
                Step("rowR", 0.5f),
                Step("plank", 0.4f),
                Step("rowL", 0.5f),
                Step("plank", 0.4f),
                Step("crouch", 0.5f, Easing.IN_OUT, listOf("kick")),
                Step("squat", 0.55f),
                Step("rack", 0.6f),
                Step("press", 0.6f),
                Step("press", 0.25f),
                Step("stand", 0.8f, Easing.IN_OUT, listOf("rack")),
            ),
            staticPose = "plank",
            camera = Camera(yaw = 24f, pitch = 8f),
            equipment = eq,
            primary = setOf(QUADS, GLUTES, FRONT_DELTS),
            secondary = setOf(TRICEPS, HAMSTRINGS),
        )
    }

    // ------------------------------------------------------------------ machines and supported squats

    /**
     * 45° leg press (or a near-horizontal seated press): reclined on a machine seat, feet on a sled that
     * runs along its rails. [calf] keeps the knees soft and pushes the sled with the balls of the feet.
     */
    private fun legPress(req: PatternRequest, flat: Boolean, calf: Boolean): MotionSpec {
        val p = req.params
        val rail = if (flat) 12f else 45f
        val back = if (flat) 78f else 48f
        val seatH = 40f
        val depthSeat = 36f
        val stance = stanceZ(p, 15f)
        val one = sideOf(p) == SideMode.ONE
        val a = back.toRad()
        val hinge = Vec3(-depthSeat / 2f, seatH, 0f)
        val front = Vec3(sin(a), cos(a), 0f)
        val dir = Vec3(-cos(a), sin(a), 0f)
        val pelvis = hinge + front * 12.5f + dir * 7f
        val lean = -(90f - back)
        val railDir = Vec3(cos(rail.toRad()), sin(rail.toRad()), 0f)
        val footPitch = -(90f + rail)
        val pole = Vec3(-railDir.y, railDir.x, 0.15f)
        val dz = stance - Body.HIP_HALF
        fun along(bend: Float): Float { val r = legReach(bend); return sqrt((r * r - dz * dz).coerceAtLeast(1f)) }
        fun foot(d: Float, pitchAdd: Float = 0f): LimbPose {
            val at = pelvis + railDir * d
            return LimbPose(target = Vec3(at.x, at.y, stance), pole = pole, endPitch = footPitch + pitchAdd, endYaw = 10f)
        }
        val eq = listOf(
            EquipmentItem("seat", EquipmentKind.MACHINE_SEAT, Mount.Fixed(Vec3(0f, 0f, 0f)), size = seatH, length = depthSeat, angle = back),
            EquipmentItem("sled", EquipmentKind.MACHINE_SLED, Mount.Anchored(BodyAnchor.FEET, railDir * 9.5f), angle = rail),
        )
        // Hands on the seat handles beside the hips.
        val arms = LimbPose.armFk(flex = -4f, abd = 28f, bend = 24f)
        val rest = LimbPose(target = Vec3(pelvis.x + 40f, 14f, 22f), pole = Vec3(0.3f, 1f, 0.2f), endPitch = 0f, endYaw = 10f)
        fun pose(d: Float, effort: Float, pitchAdd: Float = 0f): Pose {
            val r = foot(d, pitchAdd)
            return Pose(pelvis = pelvis, lean = lean, neck = 10f, legR = r, legL = if (one) rest else r, armR = arms, armL = arms, effort = effort)
        }
        val top: Pose
        val bottom: Pose
        if (calf) {
            top = pose(along(16f) - 2f, 1f, pitchAdd = 34f)
            bottom = pose(along(16f), 0.3f, pitchAdd = -8f)
        } else {
            top = pose(along(12f), 0.3f)
            bottom = pose(along(if (flat) 82f else 84f), 1f)
        }
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("top" to top, "bottom" to bottom),
            sequence = if (calf) {
                liftFirst("bottom", "top", Tempo.from(p, Tempo(ecc = 1.4f, pause = 0.4f, con = 0.9f, hold = 0.6f)))
            } else {
                lowerFirst("top", "bottom", Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1.1f, hold = 0.5f)))
            },
            staticPose = if (calf) "top" else "bottom",
            camera = Camera(yaw = 26f, pitch = 10f),
            equipment = eq,
            primary = if (calf) setOf(CALVES) else setOf(QUADS, GLUTES),
            secondary = if (calf) emptySet() else setOf(HAMSTRINGS, ADDUCTORS),
        )
    }

    /** Wall sit: back flat on a wall, thighs level, shins vertical; a breathing hold. */
    private fun wallSit(req: PatternRequest): MotionSpec {
        val p = req.params
        val stance = stanceZ(p, 13f)
        val kneeY = Body.ANKLE_HEIGHT + Body.SHANK
        val pelvis = Vec3(-Body.THIGH, kneeY + 1f, 0f)
        val weighted = req.implement == Implement.PLATE
        val h = hold(if (weighted) HoldKind.PLATE_CHEST else HoldKind.ARMS_HANG, p)
        val feet = LimbPose.foot(1.5f, stance, 8f, knee = Vec3(1f, 0f, 0.1f))
        val sit = Pose(pelvis = pelvis, lean = 0f, neck = -2f, legR = feet, legL = feet, effort = 0.8f).withArms(h).let {
            if (weighted) it else it.copy(armR = LimbPose.armFk(flex = 8f, abd = 10f, bend = 12f), armL = LimbPose.armFk(flex = 8f, abd = 10f, bend = 12f))
        }
        val inhale = sit.copy(pelvis = pelvis + Vec3(0f, 0.8f, 0f), thoracic = -2f, effort = 1f)
        val eq = h.eq + EquipmentItem("wall", EquipmentKind.WALL, Mount.Fixed(Vec3(pelvis.x - 14f - 6f, 0f, 0f)))
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("hold" to sit, "inhale" to inhale),
            sequence = breathingSequence("hold", "inhale"),
            staticPose = "hold",
            camera = Camera(yaw = 24f, pitch = 8f),
            equipment = eq,
            primary = setOf(QUADS),
            secondary = setOf(GLUTES, ADDUCTORS),
        )
    }

    /**
     * Hack squat / pendulum squat machines: the back rides an inclined pad (drawn as a fixed incline
     * surface the back slides on) with shoulder pads; the trunk keeps its angle and travels along the pad.
     * Reverse hack faces the pad. [calf] stays tall and raises the heels.
     */
    private fun hackSquat(req: PatternRequest, v: String, calf: Boolean): MotionSpec {
        val p = req.params
        val reverse = v == "reverse_hack"
        val a = when (v) {
            "pendulum" -> 70f
            "reverse_hack" -> 74f
            else -> 62f
        }
        val stance = stanceZ(p, 14f)
        val toeOut = 14f
        val r = a.toRad()
        // Body line direction (from the feet up towards the head).
        val up = if (reverse) Vec3(cos(r), sin(r), 0f) else Vec3(-cos(r), sin(r), 0f)
        val ankle = Vec3(0f, Body.ANKLE_HEIGHT, 0f)
        val reachTop = legReach(10f)
        val topHip = Vec3(ankle.x + up.x * reachTop * (if (reverse) -0.15f else 1f), 0f, 0f).let { x ->
            Vec3(x.x, hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, x.x, 9f), 0f)
        }
        val travel = if (calf) 0f else 40f
        val down = Vec3(-up.x, -up.y, 0f)
        val lean = if (reverse) 90f - a else -(90f - a)
        val feet = LimbPose.foot(0f, stance, toeOut, knee = Vec3(1f, 0f, tan(toeOut.toRad()) + 0.05f))
        val handsSide = LimbPose.armFk(flex = 8f, abd = 22f, bend = 26f)
        fun pose(hip: Vec3, effort: Float, heel: Float = 0f): Pose {
            val f = if (heel > 0f) LimbPose.foot(0f, stance, toeOut, pitch = heel, knee = feet.pole) else feet
            return Pose(pelvis = hip, lean = lean, neck = if (reverse) -10f else 6f, legR = f, legL = f, armR = handsSide, armL = handsSide, effort = effort)
        }
        val top: Pose
        val bottom: Pose
        if (calf) {
            bottom = pose(topHip, 0.3f)
            top = pose(Vec3(topHip.x + 1f, topHip.y + ankleHeightAt(34f) - Body.ANKLE_HEIGHT, 0f), 1f, heel = 34f)
        } else {
            top = pose(topHip, 0.3f)
            val bHip = topHip + down * travel
            bottom = pose(Vec3(bHip.x + if (reverse) -14f else 0f, bHip.y, 0f), 1f)
        }
        // Pad surface line: behind the back (in front of the chest for the reverse hack), through the top pose.
        val sk = solve(top, emptyList())
        val frontN = sk.chestFrame.xAxis
        val surface = sk.waist + sk.chestFrame.yAxis * 8f + frontN * (if (reverse) 12.5f else -12f)
        val padH = 7f
        val t = (surface.y - padH) / up.y
        val hinge = surface - up * t
        val eq = listOf(
            EquipmentItem("pad", EquipmentKind.BENCH, Mount.Fixed(Vec3(hinge.x, 0f, 0f), yaw = if (reverse) 180f else 0f), size = padH, length = 104f, angle = a),
            EquipmentItem("yoke", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.CHEST, Vec3(-16f, 16f, 0f)), size = 4.5f, length = 50f),
        )
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("top" to top, "bottom" to bottom),
            sequence = if (calf) {
                liftFirst("bottom", "top", Tempo.from(p, Tempo(ecc = 1.4f, pause = 0.4f, con = 0.9f, hold = 0.6f)))
            } else {
                lowerFirst("top", "bottom", Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1.1f, hold = 0.5f)))
            },
            staticPose = if (calf) "top" else "bottom",
            camera = Camera(yaw = 26f, pitch = 8f),
            equipment = eq,
            primary = if (calf) setOf(CALVES) else setOf(QUADS, GLUTES),
            secondary = if (calf) emptySet() else setOf(ADDUCTORS, HAMSTRINGS),
        )
    }

    /** Barbell hack squat: the bar held behind the legs with straight arms, trunk upright. */
    private fun barbellHack(req: PatternRequest): MotionSpec {
        val p = req.params
        val stance = stanceZ(p, 12f)
        val grip = 24f
        val barX = -9f
        val feet = LimbPose.foot(0f, stance, 10f, knee = Vec3(1f, 0f, 0.2f))
        val eq = listOf(EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Keyed(Vec3(barX, 50f, 0f))))
        val hands = LimbPose.hand(Vec3(0f, 0f, grip), TargetSpace.EQUIPMENT, BAR, elbow = Vec3(1f, 0f, 0.3f))
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        fun at(pelvisY: Float, lean: Float, effort: Float): Pose {
            var q = Pose(pelvis = Vec3(-6f, pelvisY, 0f), lean = lean, neck = -lean * 0.4f, legR = feet, legL = feet, armR = hands, armL = hands, effort = effort, reachAssist = true)
            repeat(3) {
                val s = midShoulder(solve(q.copy(reachAssist = false), eq))
                q = q.shift(Vec3(barX + 2f - s.x, 0f, 0f))
            }
            val s = midShoulder(solve(q.copy(reachAssist = false), eq))
            return q.copy(equipment = mapOf(BAR to Vec3(barX, s.y - straightArmDrop(barX - s.x, dz, slack = 0.4f), 0f)))
        }
        val topY = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, 4f, 6f)
        val top = at(topY, 6f, 0.4f)
        val bottom = at(50f, 22f, 1f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("top" to top, "bottom" to bottom),
            sequence = liftFirst("bottom", "top", Tempo.from(p, Tempo(ecc = 1.8f, pause = 0.4f, con = 1.2f, hold = 0.5f))),
            staticPose = "bottom",
            camera = Camera(yaw = 30f, pitch = 8f),
            equipment = eq,
            primary = setOf(QUADS, GLUTES),
            secondary = setOf(HAMSTRINGS, LOWER_BACK),
        )
    }

    /** Belt squat (machine: belt cable to the floor, hands on the rail) or dip-belt squat on two boxes. */
    private fun beltSquat(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val machine = v == "belt_squat"
        val stance = stanceZ(p, if (machine) 17f else 24f)
        val toeOut = 22f
        val feet = LimbPose.foot(0f, stance, toeOut, knee = Vec3(1f, 0f, tan(toeOut.toRad()) + 0.05f))
        val handle = Vec3(36f, 104f, 22f)
        val armsTop: LimbPose
        val eq = ArrayList<EquipmentItem>()
        if (machine) {
            armsTop = LimbPose.hand(handle, elbow = Vec3(-0.5f, -1f, 0.4f))
            eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(62f, 0f, 0f)), size = 160f)
            eq += EquipmentItem("rail", EquipmentKind.STICK, Mount.Fixed(Vec3(handle.x, handle.y, 0f)), length = 64f, size = 1.6f)
            eq += EquipmentItem("belt", EquipmentKind.ROPE, Mount.Anchored(BodyAnchor.SEAT, Vec3(6f, 4f, 0f)), length = 1.2f, link = "floor")
            eq += EquipmentItem("floor", EquipmentKind.MARKER, Mount.Fixed(Vec3(2f, 0f, 0f)))
        } else {
            armsTop = LimbPose.armFk(flex = 40f, abd = 10f, bend = 90f)
            for (s in floatArrayOf(-1f, 1f)) eq += EquipmentItem("box$s", EquipmentKind.BOX, Mount.Fixed(Vec3(4f, -40f, 38f * s)), size = 40f, length = 42f)
            eq += EquipmentItem("plate", EquipmentKind.PLATE, Mount.Anchored(BodyAnchor.SEAT, Vec3(10f, -36f, 0f)), size = 20f)
            eq += EquipmentItem("chain", EquipmentKind.ROPE, Mount.Anchored(BodyAnchor.SEAT, Vec3(8f, 4f, 0f)), length = 0.8f, link = "plate")
        }
        val topY = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, -2f, 6f)
        val top = Pose(pelvis = Vec3(-2f, topY, 0f), lean = 4f, legR = feet, legL = feet, armR = armsTop, armL = armsTop, effort = 0.3f)
        val bottom = Pose(pelvis = Vec3(-14f, 50f, 0f), lean = 14f, neck = -4f, legR = feet, legL = feet, armR = armsTop, armL = armsTop, effort = 1f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("top" to top, "bottom" to bottom),
            sequence = lowerFirst("top", "bottom", Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1.1f, hold = 0.5f))),
            staticPose = "bottom",
            camera = Camera(yaw = 28f, pitch = 8f),
            equipment = eq,
            primary = setOf(QUADS, GLUTES),
            secondary = setOf(ADDUCTORS, HAMSTRINGS),
        )
    }

    /**
     * Sissy squat: heels up, knees travel forward, hips stay extended so knees, hips and shoulders lie on
     * one line that leans back.
     */
    private fun sissy(req: PatternRequest): MotionSpec {
        val p = req.params
        val stance = stanceZ(p, 12f)
        val weighted = req.implement == Implement.PLATE
        fun at(shin: Float, back: Float, heel: Float, effort: Float): Pose {
            val ankle = Vec3(0f, ankleHeightAt(heel), 0f)
            val knee = ankle + Vec3(sin(shin.toRad()), cos(shin.toRad()), 0f) * Body.SHANK
            val hip = knee + Vec3(-sin(back.toRad()), cos(back.toRad()), 0f) * Body.THIGH
            val foot = LimbPose.foot(0f, stance, 10f, pitch = heel, knee = Vec3(1f, 0f, 0.15f))
            val arms = LimbPose.armFk(flex = 84f - back, abd = 10f, bend = 10f)
            val base = Pose(pelvis = Vec3(hip.x, hip.y - 0.5f, 0f), lean = -back, neck = 10f + back * 0.3f, legR = foot, legL = foot, armR = arms, armL = arms, effort = effort)
            return if (weighted) base.withArms(hold(HoldKind.PLATE_CHEST, p)) else base
        }
        val top = at(4f, 2f, 10f, 0.3f)
        val bottom = at(52f, 52f, 40f, 1f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("top" to top, "bottom" to bottom),
            sequence = lowerFirst("top", "bottom", Tempo.from(p, Tempo(ecc = 2.2f, pause = 0.3f, con = 1.2f, hold = 0.5f))),
            staticPose = "bottom",
            camera = Camera(yaw = 24f, pitch = 6f),
            equipment = if (weighted) hold(HoldKind.PLATE_CHEST, p).eq else emptyList(),
            primary = setOf(QUADS),
            secondary = setOf(ADDUCTORS),
        )
    }

    /** Spanish squat: a band round the back of the knees, anchored to a rack in front; shins vertical, sit back. */
    private fun spanish(req: PatternRequest): MotionSpec {
        val p = req.params
        val stance = stanceZ(p, 14f)
        val feet = LimbPose.foot(0f, stance, 8f, knee = Vec3(1f, 0f, 0.12f))
        val arms = LimbPose.armFk(flex = 80f, abd = 8f, bend = 10f)
        val eq = listOf(
            EquipmentItem("rack", EquipmentKind.RACK, Mount.Fixed(Vec3(70f, 0f, 0f)), size = 60f),
            EquipmentItem("band_r", EquipmentKind.BAND, Mount.Fixed(Vec3(64f, 46f, 40f)), link = "knee_r"),
            EquipmentItem("band_l", EquipmentKind.BAND, Mount.Fixed(Vec3(64f, 46f, -40f)), link = "knee_l"),
            EquipmentItem("knee_r", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.FOOT_R, Vec3(-3f, 38f, 0f))),
            EquipmentItem("knee_l", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.FOOT_L, Vec3(-3f, 38f, 0f))),
        )
        val topY = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, -3f, 8f)
        val top = Pose(pelvis = Vec3(-3f, topY, 0f), lean = 2f, legR = feet, legL = feet, armR = arms, armL = arms, effort = 0.3f)
        val bottom = Pose(pelvis = Vec3(-36f, 54f, 0f), lean = 10f, neck = -4f, legR = feet, legL = feet, armR = arms, armL = arms, effort = 1f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("top" to top, "bottom" to bottom),
            sequence = lowerFirst("top", "bottom", Tempo.from(p, Tempo(ecc = 2f, pause = 0.6f, con = 1.2f, hold = 0.4f))),
            staticPose = "bottom",
            camera = Camera(yaw = 26f, pitch = 8f),
            equipment = eq,
            primary = setOf(QUADS),
            secondary = setOf(GLUTES),
        )
    }

    /**
     * Jefferson squat: straddling a barbell that runs front to back between the legs, one hand in front of
     * the body and one behind. The bar is drawn as two landmine halves from its centre.
     */
    private fun jefferson(req: PatternRequest): MotionSpec {
        val p = req.params
        val stance = stanceZ(p, 28f)
        val toeOut = 30f
        val feet = LimbPose.foot(0f, stance, toeOut, knee = Vec3(1f, 0f, tan(toeOut.toRad()) + 0.05f))
        val c = "bar_c"
        val eq = listOf(
            EquipmentItem(c, EquipmentKind.MARKER, Mount.Keyed(Vec3(0f, 50f, 0f))),
            EquipmentItem("half_f", EquipmentKind.LANDMINE, Mount.Keyed(Vec3(0f, 50f, 0f)), link = "end_f"),
            EquipmentItem("half_b", EquipmentKind.LANDMINE, Mount.Keyed(Vec3(0f, 50f, 0f)), link = "end_b"),
            EquipmentItem("end_f", EquipmentKind.MARKER, Mount.Keyed(Vec3(30f, 50f, 0f))),
            EquipmentItem("end_b", EquipmentKind.MARKER, Mount.Keyed(Vec3(-30f, 50f, 0f))),
        )
        val handR = LimbPose.hand(Vec3(11f, 0f, 0f), TargetSpace.EQUIPMENT, c, elbow = Vec3(-0.3f, -0.4f, 1f))
        val handL = LimbPose.hand(Vec3(-11f, 0f, 0f), TargetSpace.EQUIPMENT, c, elbow = Vec3(-0.3f, -0.4f, 1f))
        fun at(pelvisY: Float, lean: Float, effort: Float): Pose {
            val proto = Pose(pelvis = Vec3(-3f, pelvisY, 0f), lean = lean, neck = -lean * 0.3f, legR = feet, legL = feet, armR = handR, armL = handL, effort = effort)
            val s = midShoulder(solve(proto.copy(armR = LimbPose.ARM_HANG, armL = LimbPose.ARM_HANG), emptyList()))
            val bar = Vec3(s.x + 1f, s.y - 56f, 0f)
            val m = mapOf(c to bar, "half_f" to bar, "half_b" to bar, "end_f" to bar + Vec3(20f, 0f, 0f), "end_b" to bar - Vec3(20f, 0f, 0f))
            return proto.copy(equipment = m)
        }
        val top = at(hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, -3f, 8f), 6f, 0.4f)
        val bottom = at(56f, 22f, 1f)
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("top" to top, "bottom" to bottom),
            sequence = liftFirst("bottom", "top", Tempo.from(p, Tempo(ecc = 1.8f, pause = 0.4f, con = 1.2f, hold = 0.5f))),
            staticPose = "bottom",
            camera = Camera(yaw = 34f, pitch = 10f),
            equipment = eq,
            primary = setOf(QUADS, GLUTES, ADDUCTORS),
            secondary = setOf(HAMSTRINGS, LOWER_BACK),
        )
    }

    // ================================================================== lunge

    private fun lungeFamily(req: PatternRequest): MotionSpec = when (val v = req.variant ?: "forward") {
        "forward", "walking", "reverse", "deficit_reverse", "split", "bulgarian", "ffe_split", "suspension_split" -> splitStance(req, v)
        "lateral", "cossack" -> lateral(req, v)
        "curtsy" -> curtsy(req)
        "step_up", "step_up_knee" -> stepUp(req, v)
        "lateral_step_up" -> lateralStepUp(req)
        "step_down" -> stepDown(req)
        "pistol", "box_pistol", "assisted_pistol" -> pistol(req, v)
        "skater" -> skater(req)
        "pass_through" -> passThrough(req)
        "tgu" -> turkishGetUp(req)
        else -> unsupported(req)
    }

    private fun lungeHold(req: PatternRequest): Hold {
        val kind = when (req.implement) {
            Implement.BARBELL -> HoldKind.BACK_BAR
            Implement.SMITH_MACHINE -> HoldKind.SMITH_BACK
            Implement.DUMBBELL -> HoldKind.DB_SIDES
            Implement.KETTLEBELL -> HoldKind.GOBLET_KB
            else -> HoldKind.HANDS_HIPS
        }
        return hold(kind, req.params)
    }

    /** One-rep sequence (right leg leads) for UNILATERAL rows, both sides for ALTERNATING rows. */
    private fun sided(req: PatternRequest, keys: Map<String, Pose>, seq: List<Step>, shared: Set<String>): Pair<Map<String, Pose>, List<Step>> =
        if (sideOf(req.params) == SideMode.ALTERNATE || req.variant == "walking") alternate(keys, seq, shared) else keys to seq

    /**
     * Split-stance family. Forward / walking: step forward into the lunge; reverse: step back; split squat:
     * feet stay in the split stance; Bulgarian / suspension: rear foot up on a bench / in a strap;
     * front-foot-elevated: front foot on a low box; deficit reverse: standing on a box, step back down.
     */
    private fun splitStance(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val explicitForward = req.variant == null
        val h = lungeHold(req)
        val width = p.f("stanceWidth", 11f)
        val stride = p.f("stride", 64f)
        val eq = ArrayList(h.eq)
        val standFoot = LimbPose.foot(0f, width, 8f)
        val standY = hipHeightOver(0f, Body.ANKLE_HEIGHT, width, -2f, 5f)
        val stand = Pose(pelvis = Vec3(-2f, standY, 0f), lean = 2f, legR = standFoot, legL = standFoot, effort = 0.1f).withArms(h)
        val backKnee = Vec3(1f, -0.5f, 0.05f)
        when (v) {
            "forward", "walking" -> {
                // The phase-1 forward lunge, kept exactly for its explicit entries.
                val lift = stand.copy(
                    pelvis = Vec3(6f, standY - 2.5f, 0f), lean = 4f,
                    legR = LimbPose(target = Vec3(26f, 24f, width + 1f), pole = Vec3(1f, 0.4f, 0.12f), endPitch = 8f, endYaw = 8f),
                    legL = LimbPose.foot(0f, width, 8f), effort = 0.3f,
                ).withArms(h)
                val bottom = stand.copy(
                    pelvis = Vec3(p.f("pelvisX", 18f), p.f("depth", 52f), 0f), lean = 6f,
                    legR = LimbPose.foot(stride - 4f, width + 1f, 8f, knee = Vec3(1f, 0f, 0.1f)),
                    legL = LimbPose.foot(-30f, width, 4f, pitch = 70f, knee = backKnee), effort = 1f,
                ).withArms(h)
                val keys = mapOf("stand" to stand, "lift" to lift, "bottom" to bottom)
                val seq = listOf(
                    Step("stand", 0.5f),
                    Step("bottom", p.f("ecc", 1.9f), Easing.IN_OUT, listOf("lift")),
                    Step("bottom", p.f("pause", 0.3f)),
                    Step("stand", p.f("con", 1.2f), Easing.IN_OUT, listOf("lift")),
                )
                val (k, s) = if (explicitForward) keys to seq else sided(req, keys, seq, setOf("stand"))
                return lungeSpec(req.id, k, s, "bottom", eq, 24f)
            }
            "reverse", "deficit_reverse" -> {
                val deficit = v == "deficit_reverse"
                val boxH = if (deficit) 12f else 0f
                val frontFoot = if (deficit) LimbPose(target = Vec3(0f, boxH + Body.ANKLE_HEIGHT, width), pole = Vec3(1f, 0f, 0.1f), endYaw = 8f) else standFoot
                val start = if (deficit) stand.copy(pelvis = stand.pelvis + Vec3(0f, boxH, 0f), legR = frontFoot, legL = frontFoot.copy(target = Vec3(0f, boxH + Body.ANKLE_HEIGHT, width))) else stand
                if (deficit) eq += EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(4f, 0f, 0f)), size = boxH, length = 40f)
                val lift = start.copy(
                    pelvis = start.pelvis + Vec3(-4f, -3f, 0f), lean = 5f,
                    legL = LimbPose(target = Vec3(-30f, boxH + 22f, width), pole = Vec3(1f, -0.3f, 0.1f), endPitch = 40f, endYaw = 6f),
                    effort = 0.3f,
                ).withArms(h)
                val bottom = start.copy(
                    pelvis = Vec3(-40f, 52f + boxH * 0.6f, 0f), lean = 8f,
                    legR = if (deficit) frontFoot else LimbPose.foot(0f, width + 1f, 8f, knee = Vec3(1f, 0f, 0.1f)),
                    legL = LimbPose.foot(-92f, width, 4f, pitch = 70f, knee = backKnee), effort = 1f,
                ).withArms(h)
                val keys = mapOf("stand" to start, "lift" to lift, "bottom" to bottom)
                val seq = listOf(
                    Step("stand", 0.45f),
                    Step("bottom", 1.8f, Easing.IN_OUT, listOf("lift")),
                    Step("bottom", 0.3f),
                    Step("stand", 1.2f, Easing.IN_OUT, listOf("lift")),
                )
                val (k, s) = sided(req, keys, seq, setOf("stand"))
                return lungeSpec(req.id, k, s, "bottom", eq, 24f)
            }
            else -> {
                // Stationary split stance: front foot at +30, rear foot behind (floor, bench, strap) or front on a box.
                val frontX = 30f
                var frontFoot = LimbPose.foot(frontX, width + 1f, 8f, knee = Vec3(1f, 0f, 0.1f))
                var rearTop: LimbPose = LimbPose.foot(-58f, width, 4f, pitch = 55f, knee = backKnee)
                var rearBottom: LimbPose = LimbPose.foot(-58f, width, 4f, pitch = 72f, knee = backKnee)
                var bottomPelvis = Vec3(-12f, 52f, 0f)
                var topBend = 12f
                when (v) {
                    "bulgarian", "suspension_split" -> {
                        val rear = Vec3(-50f, if (v == "bulgarian") 49f else 52f, width)
                        val f = LimbPose(target = rear, pole = Vec3(0f, -1f, 0.05f), endPitch = 165f, endYaw = 4f)
                        rearTop = f; rearBottom = f
                        bottomPelvis = Vec3(-6f, 50f, 0f)
                        topBend = 18f
                        if (v == "bulgarian") {
                            eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-55f, 0f, 0f), yaw = 90f), size = 45f, length = 100f)
                        } else {
                            eq += EquipmentItem("strap", EquipmentKind.SUSPENSION, Mount.Fixed(Vec3(-64f, 215f, -width)), link = "cradle")
                            eq += EquipmentItem("cradle", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.FOOT_L, Vec3(-2f, 5f, 0f)))
                        }
                    }
                    "ffe_split" -> {
                        val boxH = 15f
                        frontFoot = LimbPose(target = Vec3(frontX, boxH + Body.ANKLE_HEIGHT, width + 1f), pole = Vec3(1f, 0f, 0.1f), endYaw = 8f)
                        eq += EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(frontX + 4f, 0f, 0f)), size = boxH, length = 36f)
                        bottomPelvis = Vec3(-12f, 54f, 0f)
                    }
                }
                val frontAnkle = if (frontFoot.grounded) Vec3(frontX, Body.ANKLE_HEIGHT, width + 1f) else frontFoot.target
                val rearA = if (rearTop.grounded) Vec3(rearTop.target.x, ankleHeightAt(rearTop.endPitch), width) else rearTop.target
                var topY = hipHeightOver(frontAnkle.x, frontAnkle.y, frontAnkle.z, bottomPelvis.x, topBend)
                topY = minOf(topY, hipHeightOver(rearA.x, rearA.y, rearA.z, bottomPelvis.x, 8f))
                val top = stand.copy(pelvis = Vec3(bottomPelvis.x, topY - 0.5f, 0f), lean = 3f, legR = frontFoot, legL = rearTop, effort = 0.3f).withArms(h)
                val bottom = stand.copy(pelvis = bottomPelvis, lean = 7f, legR = frontFoot, legL = rearBottom, effort = 1f).withArms(h)
                if (h.kind == HoldKind.SMITH_BACK) {
                    eq.removeAll { it.id == "smith" }
                    val bx = solve(bottom, h.eq).equipment(BAR)!!.position.x
                    eq += EquipmentItem("smith", EquipmentKind.SMITH_RACK, Mount.Fixed(Vec3(bx, 0f, 0f)))
                }
                val keys = mapOf("top" to top, "bottom" to bottom)
                val seq = lowerFirst("top", "bottom", Tempo.from(p, Tempo(ecc = 1.9f, pause = 0.3f, con = 1.1f, hold = 0.5f)))
                val (k, s) = sided(req, keys, seq, emptySet())
                return lungeSpec(req.id, k, s, "bottom", eq, 26f)
            }
        }
    }

    private fun lungeSpec(id: String, keys: Map<String, Pose>, seq: List<Step>, still: String, eq: List<EquipmentItem>, yaw: Float, pitch: Float = 8f) = MotionSpec(
        id = id,
        keyframes = keys,
        sequence = seq,
        staticPose = still,
        camera = Camera(yaw = yaw, pitch = pitch),
        equipment = eq,
        primary = setOf(QUADS, GLUTES),
        secondary = setOf(HAMSTRINGS, ADDUCTORS, CALVES),
    )

    /** Lateral lunge (step out to the side, hips back, trailing leg straight) or Cossack squat (wide, deep, toes of the straight leg up). Front-ish camera. */
    private fun lateral(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val cossack = v == "cossack"
        val h = lungeHold(req).let { if (it.kind == HoldKind.HANDS_HIPS) hold(HoldKind.ARMS_FORWARD, p) else it }
        val width = 12f
        val outZ = if (cossack) 46f else 58f
        val standFoot = LimbPose.foot(0f, width, 8f)
        val standY = hipHeightOver(0f, Body.ANKLE_HEIGHT, width, -2f, 5f)
        val startFootR = if (cossack) LimbPose.foot(0f, outZ, 22f) else standFoot
        val startFootL = if (cossack) LimbPose.foot(0f, outZ, 22f) else standFoot
        val startY = if (cossack) hipHeightOver(0f, Body.ANKLE_HEIGHT, outZ, -2f, 6f) else standY
        val stand = Pose(pelvis = Vec3(-2f, startY, 0f), lean = 3f, legR = startFootR, legL = startFootL, effort = 0.1f).withArms(h)
        val bentFoot = LimbPose.foot(0f, outZ, 24f, knee = Vec3(1f, 0f, 0.55f))
        val straight = if (cossack) LimbPose.foot(0f, outZ, 30f, pitch = -38f, knee = Vec3(1f, 0f, 0.3f)) else LimbPose.foot(0f, width, 10f, knee = Vec3(1f, 0f, 0.3f))
        val bottom = stand.copy(
            pelvis = Vec3(-16f, if (cossack) 40f else 58f, if (cossack) 30f else 30f),
            lean = if (cossack) 30f else 36f, neck = -10f, legR = bentFoot, legL = straight, effort = 1f,
        ).withArms(h)
        val lift = stand.copy(
            pelvis = Vec3(-4f, standY - 3f, 8f), legR = LimbPose(target = Vec3(2f, 16f, 34f), pole = Vec3(1f, 0.3f, 0.3f), endYaw = 16f), effort = 0.3f,
        ).withArms(h)
        val keys = if (cossack) mapOf("stand" to stand, "bottom" to bottom) else mapOf("stand" to stand, "lift" to lift, "bottom" to bottom)
        val via = if (cossack) emptyList() else listOf("lift")
        val seq = listOf(
            Step("stand", 0.4f),
            Step("bottom", 1.8f, Easing.IN_OUT, via),
            Step("bottom", 0.3f),
            Step("stand", 1.2f, Easing.IN_OUT, via),
        )
        val (k, s) = sided(req, keys, seq, setOf("stand"))
        return lungeSpec(req.id, k, s, "bottom", h.eq, 64f, 10f).copy(secondary = setOf(ADDUCTORS, HAMSTRINGS))
    }

    /** Curtsy lunge: the trailing leg steps behind and across. */
    private fun curtsy(req: PatternRequest): MotionSpec {
        val h = lungeHold(req)
        val width = 11f
        val standFoot = LimbPose.foot(0f, width, 8f)
        val standY = hipHeightOver(0f, Body.ANKLE_HEIGHT, width, -2f, 5f)
        val stand = Pose(pelvis = Vec3(-2f, standY, 0f), lean = 2f, legR = standFoot, legL = standFoot, effort = 0.1f).withArms(h)
        val lift = stand.copy(pelvis = Vec3(-6f, standY - 4f, 2f), legR = LimbPose(target = Vec3(-26f, 22f, 2f), pole = Vec3(1f, -0.3f, 0f), endPitch = 40f, endYaw = 0f), effort = 0.3f).withArms(h)
        val bottom = stand.copy(
            pelvis = Vec3(-22f, 56f, -4f), lean = 10f, yaw = -10f,
            legL = LimbPose.foot(0f, width + 2f, 12f, knee = Vec3(1f, 0f, 0.15f)),
            legR = LimbPose.foot(-46f, -14f, 0f, pitch = 70f, knee = Vec3(1f, -0.5f, -0.2f)), effort = 1f,
        ).withArms(h)
        val keys = mapOf("stand" to stand, "lift" to lift, "bottom" to bottom)
        val seq = listOf(Step("stand", 0.4f), Step("bottom", 1.7f, Easing.IN_OUT, listOf("lift")), Step("bottom", 0.3f), Step("stand", 1.2f, Easing.IN_OUT, listOf("lift")))
        val (k, s) = sided(req, keys, seq, setOf("stand"))
        return lungeSpec(req.id, k, s, "bottom", h.eq, 40f).copy(secondary = setOf(ADDUCTORS, HAMSTRINGS))
    }

    /** Step-up onto a box (optionally driving the other knee up at the top). */
    private fun stepUp(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val h = lungeHold(req).let { if (it.kind == HoldKind.HANDS_HIPS) hold(HoldKind.ARMS_HANG, p) else it }
        val boxH = 45f
        val boxX = 42f
        val width = 11f
        val upFoot = LimbPose(target = Vec3(boxX - 6f, boxH + Body.ANKLE_HEIGHT, width), pole = Vec3(1f, 0f, 0.1f), endYaw = 8f)
        val floorFoot = LimbPose.foot(0f, width, 8f)
        val startX = 10f
        val startY = hipHeightOver(0f, Body.ANKLE_HEIGHT, width, startX, 8f) - 1f
        val start = Pose(pelvis = Vec3(startX, startY, 0f), lean = 10f, neck = -6f, legR = upFoot, legL = floorFoot, effort = 0.5f).withArms(h)
        val topX = boxX - 9f
        val topY = boxH + Body.HIP_HEIGHT - 2.5f
        val trail = if (v == "step_up_knee") {
            LimbPose(target = Vec3(topX + 30f, topY - 52f, width), pole = Vec3(1f, 0.6f, 0.1f), endPitch = 20f, endYaw = 8f)
        } else {
            LimbPose(target = Vec3(topX - 12f, boxH + Body.ANKLE_HEIGHT + 6f, width), pole = Vec3(1f, 0f, 0.1f), endPitch = 18f, endYaw = 8f)
        }
        val top = start.copy(pelvis = Vec3(topX, topY, 0f), lean = 3f, neck = -2f, legL = trail, effort = 1f).withArms(h)
        val midP = Vec3(lerp(startX, topX, 0.6f), lerp(startY, topY, 0.55f), 0f)
        val mid = start.copy(pelvis = midP, lean = 14f, legL = LimbPose(target = Vec3(midP.x - 26f, (midP.y - 78f).coerceAtLeast(12f), width), pole = Vec3(1f, 0f, 0.1f), endPitch = 40f, endYaw = 8f), effort = 0.9f).withArms(h)
        val eq = h.eq + EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(boxX, 0f, 0f)), size = boxH, length = 40f)
        val keys = mapOf("start" to start, "mid" to mid, "top" to top)
        val seq = liftFirst("start", "top", Tempo.from(p, Tempo(ecc = 1.4f, pause = 0.3f, con = 1.2f, hold = 0.4f)), viaUp = listOf("mid"))
        val (k, s) = sided(req, keys, seq, emptySet())
        return lungeSpec(req.id, k, s, "top", eq, 26f)
    }

    /** Lateral step-up: the box is beside the working leg; front-ish camera. */
    private fun lateralStepUp(req: PatternRequest): MotionSpec {
        val p = req.params
        val h = lungeHold(req).let { if (it.kind == HoldKind.HANDS_HIPS) hold(HoldKind.ARMS_HANG, p) else it }
        val boxH = 40f
        val boxZ = 50f
        val upFoot = LimbPose(target = Vec3(0f, boxH + Body.ANKLE_HEIGHT, boxZ - 6f), pole = Vec3(1f, 0f, 0.15f), endYaw = 8f)
        val floorFoot = LimbPose.foot(0f, 10f, 8f)
        val start = Pose(pelvis = Vec3(-6f, 84f, 14f), lean = 8f, legR = upFoot, legL = floorFoot, effort = 0.5f).withArms(h)
        val top = start.copy(pelvis = Vec3(-2f, boxH + Body.HIP_HEIGHT - 3f, boxZ - 14f), lean = 3f,
            legL = LimbPose(target = Vec3(0f, boxH + Body.ANKLE_HEIGHT + 10f, -(boxZ - 26f)), pole = Vec3(1f, 0f, 0.1f), endPitch = 10f, endYaw = 8f), effort = 1f).withArms(h)
        val eq = h.eq + EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(2f, 0f, boxZ)), size = boxH, length = 44f)
        return lungeSpec(req.id, mapOf("start" to start, "top" to top), liftFirst("start", "top", Tempo.from(p, Tempo(ecc = 1.4f, pause = 0.3f, con = 1.1f, hold = 0.4f))), "top", eq, 64f, 10f)
    }

    /** Step-down: standing on a box on the working leg, lower the other heel to tap the floor in front. */
    private fun stepDown(req: PatternRequest): MotionSpec {
        val p = req.params
        val h = hold(HoldKind.ARMS_FORWARD, p)
        val boxH = 30f
        val width = 9f
        val stance = LimbPose(target = Vec3(0f, boxH + Body.ANKLE_HEIGHT, width), pole = Vec3(1f, 0f, 0.1f), endYaw = 8f)
        val topY = boxH + Body.HIP_HEIGHT - 3f
        val top = Pose(pelvis = Vec3(-2f, topY, 0f), lean = 4f, legR = stance,
            legL = LimbPose(target = Vec3(10f, boxH + 14f, width), pole = Vec3(1f, 0f, 0.1f), endPitch = 10f, endYaw = 8f), effort = 0.3f).withArms(h)
        val bottom = top.copy(pelvis = Vec3(-16f, topY - 36f, 0f), lean = 22f, legL = LimbPose(target = Vec3(24f, Body.ANKLE_HEIGHT + 1f, width), pole = Vec3(1f, 0f, 0.1f), endPitch = -14f, endYaw = 8f), effort = 1f).withArms(h)
        val eq = h.eq + EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(-2f, 0f, 0f)), size = boxH, length = 40f)
        return lungeSpec(req.id, mapOf("top" to top, "bottom" to bottom), lowerFirst("top", "bottom", Tempo.from(p, Tempo(ecc = 1.8f, pause = 0.2f, con = 1.1f, hold = 0.4f))), "bottom", eq, 26f)
    }

    /** Pistol squat on the right leg, left leg held out in front; box pistol sits to a bench; assisted holds straps. */
    private fun pistol(req: PatternRequest, v: String): MotionSpec {
        val p = req.params
        val width = 8f
        val foot = LimbPose.foot(0f, width, 10f, knee = Vec3(1f, 0f, 0.15f))
        val eq = ArrayList<EquipmentItem>()
        val box = v == "box_pistol"
        val assisted = v == "assisted_pistol"
        val kb = req.implement == Implement.KETTLEBELL
        val h = when {
            kb -> hold(HoldKind.GOBLET_KB, p)
            else -> hold(HoldKind.ARMS_FORWARD, p)
        }
        eq += h.eq
        val handle = Vec3(40f, 104f, 20f)
        val armsA = LimbPose.hand(handle, elbow = Vec3(-0.4f, -1f, 0.4f))
        if (assisted) {
            eq += EquipmentItem("strap", EquipmentKind.SUSPENSION, Mount.Fixed(Vec3(62f, 235f, 0f)), link = "g_r,g_l")
            eq += EquipmentItem("g_r", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_R))
            eq += EquipmentItem("g_l", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_L))
        }
        val bottomY = if (box) 60f else 46f
        val bottomLean = if (box) 32f else 38f
        val topY = hipHeightOver(0f, Body.ANKLE_HEIGHT, width, -1f, 6f) - 1f
        val freeTop = LimbPose(ik = false, flex = 48f, abd = 2f, bend = 14f, endPitch = -20f, endYaw = 8f)
        fun withArms(q: Pose) = if (assisted) q.copy(armR = armsA, armL = armsA) else q.withArms(h)
        val top = withArms(Pose(pelvis = Vec3(-1f, topY, 0f), lean = 6f, legR = foot, legL = freeTop, effort = 0.3f))
        val bottomPelvis = Vec3(-20f, bottomY, 0f)
        // The free leg held out in front (FK: hip flexion is relative to the leaning pelvis).
        val freeBottom = LimbPose(ik = false, flex = bottomLean + 68f, abd = 2f, bend = 6f, endPitch = -55f, endYaw = 8f)
        val bottom = withArms(Pose(pelvis = bottomPelvis, lean = bottomLean, neck = -12f, legR = foot, legL = freeBottom, effort = 1f))
        if (box) {
            val sk = solve(bottom, eq)
            val seat = sk.pelvis + sk.pelvisFrame * Body.ANCHOR_SEAT
            eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(seat.x - 4f, 0f, 0f), yaw = 90f), size = seat.y - 0.5f, length = 90f)
        }
        return lungeSpec(req.id, mapOf("top" to top, "bottom" to bottom), lowerFirst("top", "bottom", Tempo.from(p, Tempo(ecc = 2.2f, pause = 0.3f, con = 1.3f, hold = 0.4f))), "bottom", eq, 26f)
    }

    /** Skater squat: single-leg squat with the free knee bending behind towards the floor, arms reaching forward. */
    private fun skater(req: PatternRequest): MotionSpec {
        val p = req.params
        val width = 8f
        val foot = LimbPose.foot(0f, width, 10f, knee = Vec3(1f, 0f, 0.15f))
        val h = hold(HoldKind.ARMS_FORWARD, p)
        val topY = hipHeightOver(0f, Body.ANKLE_HEIGHT, width, -1f, 6f) - 1f
        val top = Pose(pelvis = Vec3(-1f, topY, 0f), lean = 8f, legR = foot, legL = LimbPose(target = Vec3(-30f, 40f, 10f), pole = Vec3(0.3f, -1f, 0f), endPitch = 60f, endYaw = 4f), effort = 0.3f).withArms(h)
        val bottom = Pose(pelvis = Vec3(-18f, 54f, 0f), lean = 40f, neck = -12f, legR = foot, legL = LimbPose(target = Vec3(-52f, 14f, 10f), pole = Vec3(0.3f, -1f, 0f), endPitch = 62f, endYaw = 4f), effort = 1f).withArms(h)
        return lungeSpec(req.id, mapOf("top" to top, "bottom" to bottom), lowerFirst("top", "bottom", Tempo.from(p, Tempo(ecc = 2f, pause = 0.3f, con = 1.2f, hold = 0.4f))), "bottom", h.eq, 26f)
    }

    /** Kettlebell lunge pass-through: alternating forward lunges, the bell passed under the front thigh from hand to hand. */
    private fun passThrough(req: PatternRequest): MotionSpec {
        val p = req.params
        val kb = "kb"
        val width = 11f
        val eq = listOf(EquipmentItem(kb, EquipmentKind.KETTLEBELL, Mount.Keyed(Vec3(0f, 60f, 26f))))
        val hold = LimbPose.hand(Vec3(0f, 0f, 0f), TargetSpace.EQUIPMENT, kb, elbow = Vec3(-1f, 0f, 0.3f)).copy(endYaw = 90f)
        val free = LimbPose.armFk(flex = 4f, abd = 10f, bend = 12f)
        val standFoot = LimbPose.foot(0f, width, 8f)
        val standY = hipHeightOver(0f, Body.ANKLE_HEIGHT, width, -2f, 5f)
        fun kbAtHand(q: Pose, right: Boolean): Pose {
            val sk = solve(q.copy(armR = LimbPose.armFk(flex = q.lean * 0.9f, abd = 9f, bend = 6f), armL = LimbPose.armFk(flex = q.lean * 0.9f, abd = 9f, bend = 6f)), emptyList())
            val hnd = sk.limb(if (right) Limb.ARM_R else Limb.ARM_L).end
            return q.copy(equipment = mapOf(kb to hnd), armR = if (right) hold else free, armL = if (right) free else hold)
        }
        val standR = kbAtHand(Pose(pelvis = Vec3(-2f, standY, 0f), lean = 2f, legR = standFoot, legL = standFoot, effort = 0.1f), true)
        val bottomBase = Pose(
            pelvis = Vec3(18f, 52f, 0f), lean = 16f,
            legR = LimbPose.foot(60f, width + 1f, 8f, knee = Vec3(1f, 0f, 0.1f)),
            legL = LimbPose.foot(-30f, width, 4f, pitch = 70f, knee = Vec3(1f, -0.5f, 0.05f)), effort = 1f,
        )
        // Under the front (right) thigh, at the midline-inner side, both hands meet the bell.
        val bsk = solve(bottomBase, emptyList())
        val thighMid = lerp(bsk.limb(Limb.LEG_R).root, bsk.limb(Limb.LEG_R).mid, 0.55f)
        val under = Vec3(thighMid.x, thighMid.y - 12f, 0f)
        val bottom = bottomBase.copy(equipment = mapOf(kb to under), armR = hold, armL = hold)
        val standL = kbAtHand(standR.copy(), false)
        val keys = mapOf("standR" to standR, "bottom" to bottom, "standL" to standL)
        val seq = listOf(Step("standR", 0.4f), Step("bottom", 1.6f), Step("bottom", 0.35f), Step("standL", 1.2f))
        val mirroredBottom = bottom.mirrored()
        val all = keys + mapOf("bottom_l" to mirroredBottom)
        val full = seq + listOf(Step("standL", 0.4f), Step("bottom_l", 1.6f), Step("bottom_l", 0.35f), Step("standR", 1.2f))
        return lungeSpec(req.id, all, full, "bottom", eq, 30f)
    }

    /**
     * Turkish get-up (right hand holds the bell overhead all the way): lie → onto the elbow → onto the hand →
     * hips up → sweep the left leg back to a half kneel → stand; then the same way back down.
     */
    private fun turkishGetUp(req: PatternRequest): MotionSpec {
        val eq = listOf(EquipmentItem("kb", EquipmentKind.KETTLEBELL, Mount.Anchored(BodyAnchor.HAND_R), length = 1f))
        fun up(q: Pose): Pose {
            // Right arm vertical over the right shoulder.
            val sk = solve(q.copy(armR = LimbPose.ARM_HANG), eq)
            val s = sk.shoulders[0]
            // A touch forward of the chest's long axis, so the shoulder never reads as hyper-extended.
            val t = s + (Vec3.Y * 57f + sk.chestFrame.xAxis * 14f).normalized() * 57f
            return q.copy(armR = LimbPose.hand(Vec3(t.x, t.y, t.z + 2f), elbow = Vec3(-0.3f, 0f, 1f)).copy(endYaw = 90f))
        }
        /** Left hand planted on the floor out to the side of the left shoulder (straight-ish arm). */
        fun lHand(q: Pose, out: Float = 14f): Pose {
            val sk = solve(q.copy(armL = LimbPose.ARM_HANG), eq)
            val sh = sk.shoulders[1]
            return q.copy(armL = LimbPose.hand(Vec3(sh.x - 6f, 4.5f, -sh.z + out), elbow = Vec3(0f, -0.3f, 1f)))
        }
        val rFoot = { x: Float -> LimbPose.foot(x, 14f, 10f, knee = Vec3(0.2f, 1f, 0.2f)) }
        val lFlat = { x: Float -> LimbPose.foot(x, 28f, 10f, pitch = -70f, knee = Vec3(0f, 1f, 0f)) }
        val lie = up(Pose(pelvis = Vec3(0f, 11f, 0f), lean = -88f, neck = 12f, legR = rFoot(36f), legL = lFlat(80f), effort = 0.3f).let { lHand(it, 40f) })
        val elbow = up(lHand(Pose(pelvis = Vec3(0f, 11f, 0f), lean = -58f, roll = 12f, neck = 18f, legR = rFoot(36f), legL = lFlat(80f), effort = 0.6f), 46f))
        val hand = up(lHand(Pose(pelvis = Vec3(0f, 11f, 0f), lean = -38f, roll = 10f, neck = 10f, legR = rFoot(36f), legL = lFlat(80f), effort = 0.6f), 42f))
        val bridge = up(lHand(Pose(pelvis = Vec3(4f, 32f, 0f), lean = -80f, roll = 8f, neck = 14f, legR = rFoot(36f), legL = lFlat(80f), effort = 0.8f), 40f))
        val kneelL = LimbPose(target = Vec3(-38f, 10f, 14f), pole = Vec3(0.2f, -1f, 0f), endPitch = 100f, endYaw = 0f)
        val sweep = up(lHand(Pose(pelvis = Vec3(4f, 44f, 0f), lean = -6f, roll = 6f, neck = 2f, legR = rFoot(36f), legL = kneelL, effort = 0.8f), 40f))
        val halfKneel = up(Pose(pelvis = Vec3(4f, 58f, 0f), lean = 2f, neck = 0f, legR = rFoot(36f), legL = kneelL, armL = LimbPose.armFk(flex = 10f, abd = 20f, bend = 10f), effort = 0.7f))
        val standFoot = LimbPose.foot(30f, 13f, 8f)
        val stand = up(Pose(pelvis = Vec3(30f, hipHeightOver(30f, Body.ANKLE_HEIGHT, 13f, 30f, 5f), 0f), lean = 2f, legR = standFoot, legL = standFoot,
            armL = LimbPose.armFk(flex = 4f, abd = 14f, bend = 10f), effort = 0.5f))
        // (The leg sweep happens on the way from the bridge to the half kneel, as the hand leaves the floor.)
        val keys = mapOf("lie" to lie, "elbow" to elbow, "hand" to hand, "bridge" to bridge, "kneel" to halfKneel, "stand" to stand)
        val order = listOf("lie", "elbow", "hand", "bridge", "kneel", "stand")
        val seq = ArrayList<Step>()
        seq += Step("lie", 0.6f)
        for (k in order.drop(1)) seq += Step(k, 0.9f)
        seq += Step("stand", 0.6f)
        for (k in order.reversed().drop(1)) seq += Step(k, 0.9f)
        return MotionSpec(
            id = req.id,
            keyframes = keys,
            sequence = seq,
            staticPose = "kneel",
            camera = Camera(yaw = 30f, pitch = 12f),
            equipment = eq,
            primary = setOf(GLUTES, FRONT_DELTS),
            secondary = setOf(QUADS, SIDE_DELTS, TRICEPS),
        )
    }

    // ================================================================== calf raises

    private fun calfFamily(req: PatternRequest): MotionSpec = when (req.variant ?: "standing") {
        "standing" -> standingCalf(req, donkey = false)
        "donkey" -> standingCalf(req, donkey = true)
        "seated" -> seatedCalf(req)
        "leg_press_calf" -> legPress(req, flat = false, calf = true)
        "hack_calf" -> hackSquat(req, "hack", calf = true)
        else -> unsupported(req)
    }

    /** Ankle target that keeps the ball of the foot on the spot ([ballX]) at heel pitch [pitch]. */
    private fun ankleXFor(ballX: Float, pitch: Float): Float {
        val r = pitch.toRad()
        return ballX - (Body.BALL.x * cos(r) + Body.BALL.y * sin(r))
    }

    /** Standing calf raise (machine shoulder pads, bar, Smith, dumbbells, band, bodyweight; one leg; on a step) or donkey calf raise (bent over). */
    private fun standingCalf(req: PatternRequest, donkey: Boolean): MotionSpec {
        val p = req.params
        val one = sideOf(p) == SideMode.ONE
        val stance = if (one) 9f else stanceZ(p, 12f)
        val step = req.has(Implement.BOX) || req.implement == Implement.SMITH_MACHINE
        val eq = ArrayList<EquipmentItem>()
        val h: Hold = when {
            donkey -> hold(HoldKind.ARMS_HANG, p)
            req.implement == Implement.MACHINE -> {
                eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(-42f, 0f, 0f)), size = 200f, length = 40f)
                eq += EquipmentItem("pads", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.CHEST, Vec3(-19f, 15f, 0f)), size = 4.5f, length = 48f)
                Hold(HoldKind.ARMS_HANG, emptyList(), false) { _ -> LimbPose.armFk(flex = 30f, abd = 26f, bend = 120f).let { it to it } }
            }
            req.implement == Implement.DUMBBELL && one -> Hold(
                HoldKind.DB_SIDES, listOf(EquipmentItem("db_r", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_R))), false,
            ) { _ -> LimbPose.armFk(flex = 2f, abd = 8f, bend = 6f, pronation = 90f) to LimbPose.armFk(flex = 50f, abd = 10f, bend = 20f) }
            else -> hold(holdFor(req, bodyweight = HoldKind.HANDS_HIPS), p)
        }
        eq += h.eq
        if (step) eq += EquipmentItem("step", EquipmentKind.BOX, Mount.Fixed(Vec3(6f, -14f, 0f)), size = 14f, length = 30f)
        val ballX = 13f
        val lean = if (donkey) 78f else 2f
        fun foot(pitch: Float) = LimbPose.foot(ankleXFor(ballX, pitch), stance, 6f, pitch = pitch, knee = Vec3(1f, 0f, 0.1f))
        val freeL = LimbPose(target = Vec3(-12f, 24f, 4f), pole = Vec3(0.3f, -1f, 0f), endPitch = 40f, endYaw = 0f)
        fun pose(pitch: Float, effort: Float): Pose {
            val ankX = ankleXFor(ballX, pitch)
            val ankY = ankleHeightAt(pitch)
            val px = ankX - if (donkey) 8f else 2f
            val q = Pose(
                pelvis = Vec3(px, hipHeightOver(ankX, ankY, stance, px, 22f), 0f), lean = lean, neck = if (donkey) -26f else -2f,
                legR = foot(pitch), legL = if (one) freeL else foot(pitch), effort = effort,
            ).withArms(h)
            return if (donkey) {
                q.copy(armR = LimbPose.hand(Vec3(px + 66f, 82f, 22f), elbow = Vec3(-0.6f, -1f, 0.4f)), armL = LimbPose.hand(Vec3(px + 66f, 82f, 22f), elbow = Vec3(-0.6f, -1f, 0.4f)))
            } else {
                q
            }
        }
        val low = if (step) -12f else 0f
        val bottom = pose(low, 0.3f)
        val top = pose(36f, 1f)
        val mid = pose((low + 36f) / 2f, 0.7f)
        if (donkey) {
            eq += EquipmentItem("support", EquipmentKind.BOX, Mount.Fixed(Vec3(bottom.pelvis.x + 72f, 0f, 0f)), size = 76f, length = 24f)
            eq += EquipmentItem("hip_pad", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.HIPS, Vec3(-12f, 10f, 0f)), size = 6f, length = 40f)
        }
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("bottom" to bottom, "mid" to mid, "top" to top),
            sequence = liftFirst("bottom", "top", Tempo.from(p, Tempo(ecc = 1.4f, pause = 0.4f, con = 0.9f, hold = 0.6f)), viaUp = listOf("mid")),
            staticPose = "top",
            camera = Camera(yaw = 26f, pitch = 6f),
            equipment = eq,
            primary = setOf(CALVES),
            secondary = emptySet(),
        )
    }

    /** Seated calf raise: machine knee pad, a barbell across the knees, or a dumbbell held on one knee. */
    private fun seatedCalf(req: PatternRequest): MotionSpec {
        val p = req.params
        val one = sideOf(p) == SideMode.ONE
        val stance = 12f
        val seatH = 46f
        val pelvis = Vec3(-6f, seatH + 11.5f, 0f)
        val ballX = pelvis.x + Body.THIGH + 13f
        val eq = ArrayList<EquipmentItem>()
        val machine = req.implement == Implement.MACHINE
        eq += if (machine) {
            EquipmentItem("seat", EquipmentKind.MACHINE_SEAT, Mount.Fixed(Vec3(-6f, 0f, 0f)), size = seatH, length = 38f)
        } else {
            EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-20f, 0f, 0f)), size = seatH, length = 90f)
        }
        // Arms are solved before foot-carried equipment, so hands on the knee / bar get world targets per pose.
        var barOnKnees = false
        var dbOnKnee = false
        when (req.implement) {
            Implement.BARBELL -> {
                eq += EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.FEET, Vec3(1f, 51f, 0f)))
                barOnKnees = true
            }
            Implement.DUMBBELL -> {
                eq += EquipmentItem("db_r", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HAND_R))
                dbOnKnee = true
            }
            else -> eq += EquipmentItem("knee_pad", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.FEET, Vec3(2f, 52f, 0f)), size = 5f, length = 40f)
        }
        val rest = LimbPose.armFk(flex = 30f, abd = 14f, bend = 40f)
        eq += EquipmentItem("block", EquipmentKind.BOX, Mount.Fixed(Vec3(ballX - 2f, -10f, 0f)), size = 10f, length = 20f)
        fun foot(pitch: Float) = LimbPose.foot(ankleXFor(ballX, pitch), stance, 6f, pitch = pitch, knee = Vec3(1f, 0.3f, 0.1f))
        val restL = LimbPose.foot(pelvis.x + 50f, 20f, 12f, knee = Vec3(1f, 0.3f, 0.2f))
        fun pose(pitch: Float, effort: Float): Pose {
            val q = Pose(pelvis = pelvis, lean = 6f, neck = -4f, legR = foot(pitch), legL = if (one) restL else foot(pitch), armR = rest, armL = rest, effort = effort)
            val sk = solve(q, eq)
            return when {
                barOnKnees -> {
                    val b = sk.equipment(BAR)!!.position
                    val hnd = LimbPose.hand(Vec3(b.x, b.y, 22f), elbow = Vec3(-0.4f, -0.4f, 1f))
                    q.copy(armR = hnd, armL = hnd)
                }
                dbOnKnee -> {
                    val k = sk.limb(Limb.LEG_R).mid
                    q.copy(armR = LimbPose.hand(Vec3(k.x + 1f, k.y + 8f, k.z), elbow = Vec3(-0.5f, -1f, 0.4f)).copy(endYaw = 90f))
                }
                else -> q
            }
        }
        return MotionSpec(
            id = req.id,
            keyframes = mapOf("bottom" to pose(-10f, 0.3f), "top" to pose(34f, 1f)),
            sequence = liftFirst("bottom", "top", Tempo.from(p, Tempo(ecc = 1.4f, pause = 0.4f, con = 0.9f, hold = 0.6f))),
            staticPose = "top",
            camera = Camera(yaw = 26f, pitch = 8f),
            equipment = eq,
            primary = setOf(CALVES),
            secondary = emptySet(),
        )
    }
}
