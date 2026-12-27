package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.domain.MuscleRegion.BICEPS
import com.fitviet.app.domain.MuscleRegion.FOREARMS
import com.fitviet.app.domain.MuscleRegion.LATS
import com.fitviet.app.domain.MuscleRegion.LOWER_BACK
import com.fitviet.app.domain.MuscleRegion.MID_BACK
import com.fitviet.app.domain.MuscleRegion.REAR_DELTS
import com.fitviet.app.domain.MuscleRegion.TRAPS
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pulling movement patterns.
 *
 * Templates for: HORIZONTAL_PULL, VERTICAL_PULL. Each `build` turns a [PatternRequest] into a [MotionSpec]; `variantOf`
 * picks the template variant for a catalog row (keyword rules on its catalogKey / familyKey), used by
 * [MotionDerivation] when the row has no explicit spec. Shared geometry helpers: TemplateKit.kt.
 *
 * Horizontal pulls: `bent_row` (barbell / smith / dumbbell / kettlebell / band, rear-delt and pendlay
 * flavours), `one_arm_bench` (knee and hand on a bench), `kroc` (hand on a bench), `landmine_row`
 * (meadows / long-bar, one arm), `tbar` (landmine between the legs), `gorilla`, `chest_supported` (prone on
 * an incline / flat bench, also standing "helms"), `seated_row` (cable / band / rope rear-delt), `machine_row`
 * and `machine_high_row`, `kneeling_row` (half-kneeling single arm), `kneeling_high_row`, `standing_row`
 * (split stance single arm, cable or band), `face_pull`, `suspension_row` / `suspension_face_pull`
 * (leaning back on straps), `sled_row`, `sled_rope`, `inverted_row` (bar / smith / rings / straps, feet on
 * the floor or a box), `renegade_row`.
 *
 * Vertical pulls: `pull_up` (grip width / type, weighted, band-assisted, towel, rings), `chest_to_bar`,
 * `archer`, `side_to_side`, `commando`, `negative`, `jumping`, `kipping`, `scapular`, `l_sit`, `flexed_hang`,
 * `rope_climb`, `muscle_up`, `negative_muscle_up`, `front_lever` (full / tuck / advanced tuck / one leg),
 * `front_lever_raise`, `rack_chin`, `lat_pulldown` (seated cable / machine), `kneeling_pulldown`, `assisted`
 * (kneeling assisted machine), `machine_pullover`, `straight_arm`, `pullover` (supine).
 */
internal object PullPatterns {

    fun build(req: PatternRequest): MotionSpec = when (req.pattern) {
        MovementPattern.HORIZONTAL_PULL -> horizontal(req)
        MovementPattern.VERTICAL_PULL -> vertical(req)
        else -> unsupported(req)
    }

    private fun horizontal(req: PatternRequest): MotionSpec {
        val pos = req.position ?: BodyPosition.BENT_OVER
        return when (req.variant ?: if (pos == BodyPosition.BENT_OVER) "bent_row" else "") {
            "bent_row", "pendlay", "rear_delt" -> when (req.implement ?: Implement.BARBELL) {
                Implement.BARBELL, Implement.SMITH_MACHINE, Implement.EZ_BAR -> bentRow(req)
                Implement.DUMBBELL, Implement.KETTLEBELL, Implement.BAND -> bellRow(req)
                else -> unsupported(req)
            }
            "gorilla" -> bellRow(req, gorilla = true)
            "one_arm_bench" -> benchSupportedRow(req, kneeOnBench = true)
            "kroc" -> benchSupportedRow(req, kneeOnBench = false)
            "landmine_row" -> landmineRow(req)
            "tbar" -> tBarRow(req)
            "chest_supported" -> chestSupportedRow(req)
            "seated_row" -> seatedRow(req)
            "machine_row" -> machineRow(req, high = false)
            "machine_high_row" -> machineRow(req, high = true)
            "kneeling_row" -> kneelingRow(req, high = false)
            "kneeling_high_row" -> kneelingRow(req, high = true)
            "standing_row" -> standingRow(req)
            "face_pull" -> facePull(req)
            "suspension_row" -> suspensionRow(req, face = false)
            "suspension_face_pull" -> suspensionRow(req, face = true)
            "sled_row" -> sledRow(req, rope = false)
            "sled_rope" -> sledRow(req, rope = true)
            "inverted_row" -> invertedRow(req)
            "renegade_row" -> renegadeRow(req)
            else -> unsupported(req)
        }
    }

    private fun vertical(req: PatternRequest): MotionSpec {
        val pos = req.position ?: BodyPosition.HANGING
        return when (req.variant ?: if (pos == BodyPosition.HANGING) "pull_up" else "") {
            "pull_up" -> pullUp(req)
            "chest_to_bar" -> pullUp(req, chest = true)
            "archer" -> pullUp(req, archer = 1f)
            "side_to_side" -> pullUp(req, archer = 0.5f)
            "l_sit" -> pullUp(req, lSit = true)
            "scapular" -> scapularPull(req)
            "negative" -> pullUp(req, negative = true)
            "jumping" -> jumpingPull(req)
            "kipping" -> kippingPull(req)
            "flexed_hang" -> flexedHang(req)
            "commando" -> commandoPull(req)
            "rope_climb" -> ropeClimb(req)
            "muscle_up" -> muscleUp(req, negative = false)
            "negative_muscle_up" -> muscleUp(req, negative = true)
            "front_lever" -> frontLever(req)
            "front_lever_raise" -> frontLeverRaise(req)
            "rack_chin" -> invertedRow(req, rackChin = true)
            "lat_pulldown" -> latPulldown(req, kneeling = false)
            "kneeling_pulldown" -> latPulldown(req, kneeling = true)
            "assisted" -> assistedPull(req)
            "machine_pullover" -> machinePullover(req)
            "straight_arm" -> straightArmPulldown(req)
            "pullover" -> pullover(req)
            else -> unsupported(req)
        }
    }

    fun variantOf(row: MotionRow): String? = when (row.pattern) {
        "HORIZONTAL_PULL" -> when (row.position) {
            "BENT_OVER" -> when {
                row.key.contains("helms") -> "chest_supported"
                row.key.contains("kroc") -> "kroc"
                row.named("meadows", "long-bar") -> "landmine_row"
                row.named("t-bar") -> "tbar"
                row.named("one-arm-dumbbell-row", "one-arm-kettlebell-row") && row.hasEquipment("BENCH") -> "one_arm_bench"
                row.named("gorilla") -> "gorilla"
                row.named("pendlay") -> "pendlay"
                row.named("rear-delt") -> "rear_delt"
                else -> "bent_row"
            }
            "PRONE" -> "chest_supported"
            "SEATED" -> when {
                row.named("high-row") -> "machine_high_row"
                row.hasEquipment("MACHINE") -> "machine_row"
                else -> "seated_row"
            }
            "HALF_KNEELING" -> "kneeling_row"
            "KNEELING" -> "kneeling_high_row"
            "LUNGE_STANCE" -> "standing_row"
            "STANDING" -> when {
                row.named("suspension-face-pull") -> "suspension_face_pull"
                row.named("face-pull") -> "face_pull"
                row.named("suspension") -> "suspension_row"
                row.named("sled-rope") -> "sled_rope"
                row.named("sled") -> "sled_row"
                else -> "standing_row"
            }
            "SUPINE" -> "inverted_row"
            "PLANK" -> "renegade_row"
            else -> null
        }
        "VERTICAL_PULL" -> when (row.position) {
            "HANGING" -> when {
                row.named("negative-muscle-up") -> "negative_muscle_up"
                row.named("muscle-up") -> "muscle_up"
                row.named("front-lever-raise") -> "front_lever_raise"
                row.named("front-lever") -> "front_lever"
                row.named("flexed-arm-hang") -> "flexed_hang"
                row.named("rope-climb") -> "rope_climb"
                row.named("kipping") -> "kipping"
                row.named("scapular") -> "scapular"
                row.named("archer") -> "archer"
                row.named("side-to-side") -> "side_to_side"
                row.named("commando") -> "commando"
                row.named("jumping") -> "jumping"
                row.named("negative") -> "negative"
                row.named("l-sit") -> "l_sit"
                row.named("rack-chin") -> "rack_chin"
                row.named("chest-to-bar", "sternum") -> "chest_to_bar"
                else -> "pull_up"
            }
            "SUPPORT" -> if (row.named("muscle-up")) "negative_muscle_up" else null
            "SEATED" -> if (row.named("pullover")) "machine_pullover" else "lat_pulldown"
            "KNEELING" -> if (row.named("assisted")) "assisted" else "kneeling_pulldown"
            "STANDING" -> "straight_arm"
            "SUPINE" -> "pullover"
            else -> null
        }
        else -> null
    }

    // ================================================================== shared helpers

    private val ROW_ELBOW = Vec3(-1f, -0.1f, 0.3f)
    private val HANG_ELBOW = Vec3(0.25f, -1f, 0.9f)
    private val PRIMARY_ROW = setOf(LATS, MID_BACK)
    private val SECONDARY_ROW = setOf(REAR_DELTS, BICEPS, TRAPS)

    private fun hand(t: Vec3, elbow: Vec3, pron: Float = 90f) = LimbPose.hand(t, elbow = elbow).copy(endYaw = pron)

    /** Right shoulder in lateral coordinates (the left side mirrors it for a symmetric pose). */
    private fun shoulderR(sk: Skeleton) = sk.shoulders[0]

    /** A straight-arm grip point from [s] towards [toward] (lateral coordinates), [slack] short of full reach. */
    private fun reach(s: Vec3, toward: Vec3, slack: Float = 1.2f) = s + (toward - s).normalized() * (Body.ARM_REACH - slack)

    /** Keeps a bent-arm grip target at least [min] cm from the shoulder (elbow flexion stays under the limit). */
    private fun atLeast(s: Vec3, t: Vec3, min: Float = 21f): Vec3 {
        val d = t - s
        return if (d.length >= min) t else s + d.normalized() * min
    }

    private fun pronation(req: PatternRequest, default: String) = pronationOf(req.params, default)

    private fun tempo(p: MotionParams, d: Tempo) = Tempo.from(p, d)

    /** Hand-held implement(s): dumbbells, kettlebells; only the right hand when [oneHand]. */
    private fun bells(req: PatternRequest, oneHand: Boolean): List<EquipmentItem> {
        val kind = if (req.implement == Implement.KETTLEBELL) EquipmentKind.KETTLEBELL else EquipmentKind.DUMBBELL
        val r = EquipmentItem("bell_r", kind, Mount.Anchored(BodyAnchor.HAND_R))
        return if (oneHand) listOf(r) else listOf(r, EquipmentItem("bell_l", kind, Mount.Anchored(BodyAnchor.HAND_L)))
    }

    private fun spec(
        req: PatternRequest, keys: Map<String, Pose>, seq: List<Step>, still: String, cam: Camera, eq: List<EquipmentItem>,
        primary: Set<com.fitviet.app.domain.MuscleRegion> = PRIMARY_ROW, secondary: Set<com.fitviet.app.domain.MuscleRegion> = SECONDARY_ROW,
    ) = MotionSpec(req.id, keys, seq, still, cam, eq, primary, secondary)

    /** Two-key rep, alternating sides when the row says so. */
    private fun rep(req: PatternRequest, start: Pose, end: Pose, t: Tempo, alternateSides: Boolean = sideOf(req.params) == SideMode.ALTERNATE): Pair<Map<String, Pose>, List<Step>> {
        val keys = mapOf("start" to start, "end" to end)
        val seq = liftFirst("start", "end", t)
        return if (alternateSides) alternate(keys, seq) else keys to seq
    }

    /** Kneeling leg: knee on the floor [kneeAhead] cm in front of the hip, toes tucked behind. */
    private fun kneelingLeg(pelvisX: Float, z: Float, kneeAhead: Float = 2f): LimbPose {
        val kneeX = pelvisX + kneeAhead
        val ankleY = 19.5f
        val dx = sqrt(Body.SHANK * Body.SHANK - (ankleY - 5f) * (ankleY - 5f))
        return LimbPose(target = Vec3(kneeX - dx, 0f, z), grounded = true, pole = Vec3(1f, -0.25f, 0.05f), endPitch = 85f, endYaw = 0f)
    }

    /** Hip height when kneeling upright on both knees. */
    private const val KNEEL_HIP = 49f

    /** A cable stack in front of the body (+x) whose pulley faces the body, at [pulleyH]. */
    private fun stackAhead(x: Float, pulleyH: Float, z: Float = 0f) =
        EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(x, 0f, z)), size = pulleyH)

    private fun pulleyOf(stackX: Float, pulleyH: Float, z: Float = 0f) = Vec3(stackX - 8f, pulleyH, z)

    /** Cable attachment(s) at the hands: straight bar (stick + cable), rope / V-handle (handle), or single handles. */
    private fun cableGrip(req: PatternRequest, bar: Boolean, oneHand: Boolean, barLength: Float = 110f): List<EquipmentItem> = when {
        oneHand -> listOf(EquipmentItem("handle", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HAND_R), link = "stack"))
        bar -> listOf(
            EquipmentItem("cbar", EquipmentKind.STICK, Mount.Anchored(BodyAnchor.HANDS), length = barLength),
            EquipmentItem("handle", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HANDS), link = "stack"),
        )
        else -> listOf(EquipmentItem("handle", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HANDS), link = "stack"))
    }

    /** A band from a fixed anchor point to one or both hands. */
    private fun bandTo(anchor: Vec3, oneHand: Boolean): List<EquipmentItem> {
        val out = ArrayList<EquipmentItem>()
        out += EquipmentItem("band_r", EquipmentKind.BAND, Mount.Fixed(anchor), size = 1f, link = "hm_r")
        out += EquipmentItem("hm_r", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_R))
        if (!oneHand) {
            out += EquipmentItem("band_l", EquipmentKind.BAND, Mount.Fixed(anchor), link = "hm_l")
            out += EquipmentItem("hm_l", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_L))
        }
        return out
    }

    /** Standing hinge: shoulders over [overX] at trunk [lean], knees bent [kneeBend]. */
    private fun hingeStance(stance: Float, lean: Float, kneeBend: Float, overX: Float, eq: List<EquipmentItem>, arms: LimbPose, toeOut: Float = 10f): Pose {
        val feet = LimbPose.foot(0f, stance, toeOut, knee = Vec3(1f, 0f, 0.15f))
        var hold = Pose(pelvis = Vec3(-25f, 80f, 0f), lean = lean, neck = -18f, legR = feet, legL = feet, armR = arms, armL = arms)
        repeat(3) {
            val s = midShoulder(solve(hold, eq))
            val x = hold.pelvis.x + (overX - s.x)
            hold = hold.copy(pelvis = Vec3(x, hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, x, kneeBend), 0f))
        }
        return hold
    }

    // ================================================================== horizontal pulls

    // ------------------------------------------------------------------ bent-over row (barbell, smith)

    private fun bentRow(req: PatternRequest): MotionSpec {
        val p = req.params
        val variant = req.variant ?: "bent_row"
        val stance = stanceZ(p, 15f)
        val grip = gripZ(p, if (variant == "rear_delt") 36f else 28f)
        // `lean` from an explicit entry tunes the plain row only (variants inherit the family's params).
        val lean = if (variant == "pendlay") 78f else if (variant == "rear_delt") 66f else p.f("lean", 58f)
        val smith = req.implement == Implement.SMITH_MACHINE
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem(BAR, if (req.implement == Implement.EZ_BAR) EquipmentKind.EZ_BAR else EquipmentKind.BARBELL, Mount.Keyed(Vec3(MIDFOOT, 40f, 0f)))
        if (smith) eq += EquipmentItem("smith", EquipmentKind.SMITH_RACK, Mount.Fixed(Vec3(MIDFOOT, 0f, 0f)))
        val pron = if (p.s("gripType", "pronated") == "supinated") 0f else 180f
        val elbow = if (variant == "rear_delt") Vec3(-0.5f, 0.1f, 1f) else ROW_ELBOW
        val hands = LimbPose.hand(Vec3(0f, 0f, grip), TargetSpace.EQUIPMENT, BAR, elbow = elbow).copy(endYaw = pron)
        val hold = hingeStance(stance, lean, p.f("kneeBend", if (variant == "pendlay") 34f else 24f), MIDFOOT, eq, hands)
        val sk = solve(hold, eq)
        val s = midShoulder(sk)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        val bottom = hold.copy(equipment = mapOf(BAR to Vec3(MIDFOOT, s.y - straightArmDrop(MIDFOOT - s.x, dz), 0f)), effort = 0.3f)
        // Top: the bar meets the torso where a vertical line over midfoot crosses its front (lower ribs; upper chest for rear-delt rows).
        var lo = -6f; var hi = 26f
        fun frontAt(t: Float): Vec3 = if (t >= 0f) sk.waist + sk.chestFrame * Vec3(13.3f, t, 0f) else sk.pelvis + sk.lumbarFrame * Vec3(12.5f, Body.LUMBAR + t, 0f)
        repeat(30) {
            val mid = (lo + hi) / 2f
            if (frontAt(mid).x < MIDFOOT) lo = mid else hi = mid
        }
        val contact = frontAt(lo)
        val top = hold.copy(equipment = mapOf(BAR to Vec3(MIDFOOT, contact.y - 2.2f, 0f)), effort = 1f)
        val t = tempo(p, if (variant == "pendlay") Tempo(ecc = 0.9f, pause = 0.5f, con = 0.6f, hold = 0.2f) else Tempo(ecc = 1.6f, pause = 0.3f, con = 0.9f, hold = 0.45f))
        return spec(
            req, mapOf("bottom" to bottom, "top" to top), liftFirst("bottom", "top", t), "top", Camera(yaw = 36f, pitch = 8f), eq,
            primary = if (variant == "rear_delt") setOf(REAR_DELTS, MID_BACK) else PRIMARY_ROW,
            secondary = setOf(REAR_DELTS, BICEPS, TRAPS, LOWER_BACK),
        )
    }

    // ------------------------------------------------------------------ bent-over row with dumbbells / kettlebells / band

    private fun bellRow(req: PatternRequest, gorilla: Boolean = false): MotionSpec {
        val p = req.params
        val variant = req.variant ?: "bent_row"
        val side = sideOf(p)
        val oneHand = side == SideMode.ONE
        val rear = variant == "rear_delt"
        val stance = if (gorilla) 30f else stanceZ(p, 15f)
        val lean = if (gorilla) 72f else if (rear) 66f else 58f
        val band = req.implement == Implement.BAND
        val eq = ArrayList<EquipmentItem>()
        if (band) eq += bandTo(Vec3(MIDFOOT, 1f, 0f), oneHand) else eq += bells(req, oneHand)
        val pron = if (rear) 180f else pronation(req, "neutral")
        val elbow = if (rear) Vec3(-0.45f, 0.1f, 1f) else ROW_ELBOW
        val armHang = hand(Vec3(MIDFOOT, 40f, 20f), elbow, pron)
        val hold = hingeStance(stance, lean, if (gorilla) 42f else 24f, MIDFOOT, emptyList(), armHang, toeOut = if (gorilla) 25f else 10f)
        val sk = solve(hold, emptyList())
        val s = shoulderR(sk)
        val gz = if (gorilla) 16f else if (rear) 26f else 20f
        val low = reach(s, Vec3(s.x + 3f, s.y - 70f, gz))
        // Top: hand beside the lower ribs (rear-delt: beside the chest, elbows wide).
        val ribs = sk.waist + sk.chestFrame * Vec3(if (rear) 4f else 0f, if (rear) 16f else 5f, 0f)
        val high = atLeast(s, Vec3(ribs.x + 8f, ribs.y - 5f, if (rear) 30f else 22f))
        val rest = if (oneHand) LimbPose.armFk(flex = 25f, abd = 10f, bend = 70f) else hand(low, elbow, pron)
        val start = hold.copy(armR = hand(low, elbow, pron), armL = rest, effort = 0.3f)
        val end = hold.copy(armR = hand(high, elbow, pron), armL = if (oneHand) rest else hand(high, elbow, pron), effort = 1f)
        val t = tempo(p, Tempo(ecc = 1.5f, pause = 0.3f, con = 0.9f, hold = 0.4f))
        val (keys, seq) = if (side == SideMode.ALTERNATE) {
            // Alternating: one arm rows while the other hangs.
            val a = hold.copy(armR = hand(low, elbow, pron), armL = hand(low, elbow, pron), effort = 0.3f)
            val b = a.copy(armR = hand(high, elbow, pron), effort = 1f)
            alternate(mapOf("start" to a, "end" to b), liftFirst("start", "end", t), shared = setOf("start"))
        } else {
            mapOf("start" to start, "end" to end) to liftFirst("start", "end", t)
        }
        return spec(req, keys, seq, if (side == SideMode.ALTERNATE) "end" else "end", Camera(yaw = 36f, pitch = 8f), eq,
            primary = if (rear) setOf(REAR_DELTS, MID_BACK) else PRIMARY_ROW)
    }

    // ------------------------------------------------------------------ one-arm row supported on a bench

    private fun benchSupportedRow(req: PatternRequest, kneeOnBench: Boolean): MotionSpec {
        val p = req.params
        val benchH = 44f
        val benchZ = -24f
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-5f, 0f, benchZ)), size = benchH, length = 110f)
        eq += bells(req, oneHand = true)
        val pron = pronation(req, "neutral")
        val lean = if (kneeOnBench) 78f else 64f
        // Left hand on the bench ahead of the shoulder, left knee (or nothing) on the bench, right foot planted.
        val supportHand = hand(Vec3(40f, benchH + 2f, -benchZ - 2f), Vec3(-1f, 0f, 0.1f), 90f)
        val legR = LimbPose.foot(if (kneeOnBench) -8f else -14f, 26f, 12f, knee = Vec3(1f, 0f, 0.2f))
        val pelvisY = if (kneeOnBench) benchH + 44f else 88f
        val legL = if (kneeOnBench) {
            // Shank lying on the bench: knee under the hip, ankle behind it on the pad.
            LimbPose(target = Vec3(-46f, benchH + 6f, -benchZ), pole = Vec3(1f, -0.6f, 0f), endPitch = 100f, endYaw = 0f)
        } else {
            LimbPose.foot(24f, 18f, 10f, knee = Vec3(1f, 0f, 0.15f))
        }
        var body = Pose(pelvis = Vec3(-4f, pelvisY, 0f), lean = lean, neck = -14f, legR = legR, legL = legL, armL = supportHand)
        // Keep the support shoulder over the bench hand at a comfortable reach.
        repeat(4) {
            val sk = solve(body, eq)
            val sl = sk.shoulders[1]
            val target = Vec3(40f, benchH + 2f, benchZ + 2f)
            val d = sl - target
            val want = Body.ARM_REACH - 5f
            val err = d.length - want
            body = body.shift(Vec3(-err * 0.6f, -err * 0.4f, 0f))
        }
        if (kneeOnBench) {
            // Shank on the pad: ankle straight behind the hip, at pad height.
            val hipL = solve(body, eq).limb(Limb.LEG_L).root
            body = body.copy(legL = body.legL.copy(target = Vec3(hipL.x - 40f, benchH + 6f, -benchZ)))
        }
        val sk = solve(body, eq)
        val s = shoulderR(sk)
        val low = reach(s, Vec3(s.x + 2f, s.y - 70f, 21f))
        val ribs = sk.waist + sk.chestFrame * Vec3(-1f, 3f, 0f)
        val high = atLeast(s, Vec3(ribs.x + 7f, ribs.y - 4f, 22f))
        val start = body.copy(armR = hand(low, ROW_ELBOW, pron), effort = 0.3f)
        val end = body.copy(armR = hand(high, ROW_ELBOW, pron), effort = 1f)
        val t = tempo(p, if (kneeOnBench) Tempo(ecc = 1.6f, pause = 0.3f, con = 0.9f, hold = 0.4f) else Tempo(ecc = 1.0f, pause = 0.2f, con = 0.6f, hold = 0.2f))
        return spec(req, mapOf("start" to start, "end" to end), liftFirst("start", "end", t), "end", Camera(yaw = 30f, pitch = 10f), eq)
    }

    // ------------------------------------------------------------------ landmine rows (meadows, long bar; t-bar)

    private fun landmineRow(req: PatternRequest): MotionSpec {
        val p = req.params
        val eq = ArrayList<EquipmentItem>()
        // The bar runs along the body's side; the pivot is far behind-right... in front of the lifter, to the right.
        eq += EquipmentItem("lm", EquipmentKind.LANDMINE, Mount.Fixed(Vec3(150f, 0f, 30f)), link = "end")
        eq += EquipmentItem("end", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_R))
        val legR = LimbPose.foot(-22f, 18f, 12f, knee = Vec3(1f, 0f, 0.15f))
        val legL = LimbPose.foot(26f, 16f, 10f, knee = Vec3(1f, 0f, 0.15f))
        var body = Pose(pelvis = Vec3(-6f, 80f, 0f), lean = 62f, neck = -14f, legR = legR, legL = legL,
            armL = LimbPose.armFk(flex = 40f, abd = 10f, bend = 70f))
        body = body.copy(pelvis = Vec3(-6f, minOf(hipHeightOver(-22f, Body.ANKLE_HEIGHT, 18f, -6f, 22f), hipHeightOver(26f, Body.ANKLE_HEIGHT, 16f, -6f, 30f)), 0f))
        val sk = solve(body, eq)
        val s = shoulderR(sk)
        val low = reach(s, Vec3(s.x + 4f, s.y - 70f, 24f))
        val ribs = sk.waist + sk.chestFrame * Vec3(0f, 4f, 0f)
        val high = atLeast(s, Vec3(ribs.x + 5f, ribs.y - 4f, 26f))
        val pron = pronation(req, "pronated")
        val start = body.copy(armR = hand(low, ROW_ELBOW, pron), effort = 0.3f)
        val end = body.copy(armR = hand(high, ROW_ELBOW, pron), effort = 1f)
        return spec(req, mapOf("start" to start, "end" to end), liftFirst("start", "end", tempo(p, Tempo(ecc = 1.5f, pause = 0.3f, con = 0.9f, hold = 0.4f))),
            "end", Camera(yaw = 36f, pitch = 10f), eq)
    }

    private fun tBarRow(req: PatternRequest): MotionSpec {
        val p = req.params
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("lm", EquipmentKind.LANDMINE, Mount.Fixed(Vec3(-150f, 0f, 0f)), link = "end")
        eq += EquipmentItem("end", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HANDS))
        eq += EquipmentItem("vh", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HANDS))
        val grip = 8f
        val arms = hand(Vec3(MIDFOOT, 40f, grip), ROW_ELBOW, 90f)
        val hold = hingeStance(stanceZ(p, 18f), 52f, 28f, MIDFOOT + 4f, emptyList(), arms)
        val sk = solve(hold, emptyList())
        val s = shoulderR(sk)
        val low = reach(s, Vec3(s.x + 4f, s.y - 70f, grip))
        val chest = sk.waist + sk.chestFrame * Vec3(14f, 8f, 0f)
        val high = atLeast(s, Vec3(chest.x + 6f, chest.y - 6f, grip), 22f)
        val start = hold.arms(hand(low, ROW_ELBOW, 90f)).copy(effort = 0.3f)
        val end = hold.arms(hand(high, Vec3(-1f, 0f, 0.6f), 90f)).copy(effort = 1f)
        return spec(req, mapOf("start" to start, "end" to end), liftFirst("start", "end", tempo(p, Tempo(ecc = 1.5f, pause = 0.3f, con = 0.9f, hold = 0.4f))),
            "end", Camera(yaw = 34f, pitch = 10f), eq)
    }

    // ------------------------------------------------------------------ chest-supported row (prone on a bench)

    private fun chestSupportedRow(req: PatternRequest): MotionSpec {
        val p = req.params
        // (The position can come from a family base's explicit entry, so the key decides.)
        val helms = req.id.contains("helms")
        val incline = if (helms) 42f else if (req.id.contains("seal")) 0f else p.f("incline", 30f).coerceAtLeast(15f)
        val flat = incline < 5f
        val benchH = if (flat) 78f else 46f
        val eq = ArrayList<EquipmentItem>()
        val pron = when {
            req.implement == Implement.BARBELL -> 180f
            p.s("grip", "") == "wide" -> 180f
            else -> pronation(req, "neutral")
        }
        val oneHand = sideOf(p) == SideMode.ONE
        val body: Pose
        if (flat) {
            // Seal row: lying flat on a high bench, legs straight along the pad.
            eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-20f, 0f, 0f)), size = benchH, length = 130f)
            val legs = LimbPose(ik = false, flex = 0f, abd = 3f, bend = 4f, endPitch = 40f)
            body = relaxFeet(Pose(pelvis = Vec3(-40f, benchH + 11f, 0f), lean = 90f, neck = -10f, legR = legs, legL = legs), emptyList(), dorsi = -40f)
        } else {
            // Incline bench turned round (back pad rising towards +x); chest on the pad, feet on the floor behind.
            eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(0f, 0f, 0f), yaw = 180f), size = benchH, angle = incline, length = 78f)
            val a = incline.toRad()
            val hinge = Vec3(0f, benchH, 0f)
            val dir = Vec3(cos(a), sin(a), 0f)
            val up = Vec3(-sin(a), cos(a), 0f)
            val pin = Pin(BodyAnchor.CHEST, hinge + dir * 46f + up * 1.5f)
            val proto = Pose(pelvis = Vec3.ZERO, lean = 90f - incline, neck = -14f + incline * 0.2f, pin = pin)
            val sk0 = solve(proto, emptyList())
            val hip = sk0.pelvis
            val ah = ankleHeightAt(48f)
            val rl = legReach(18f)
            val ankleX = hip.x - sqrt((rl * rl - (hip.y - ah) * (hip.y - ah) - 16f).coerceAtLeast(100f))
            val feet = LimbPose.foot(ankleX, 13f, 8f, pitch = 48f, knee = Vec3(1f, 0f, 0.1f))
            body = proto.copy(pelvis = hip, pin = null, legR = feet, legL = feet)
        }
        val bar = req.implement == Implement.BARBELL || req.implement == Implement.MACHINE
        if (req.implement == Implement.BARBELL) {
            eq += EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.HANDS))
        } else if (req.implement == Implement.MACHINE) {
            eq += EquipmentItem("pivot", EquipmentKind.MARKER, Mount.Fixed(Vec3(120f, 20f, 0f)))
            eq += EquipmentItem("lever_r", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.HAND_R), size = 2.2f, length = 12f, link = "pivot")
            eq += EquipmentItem("lever_l", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.HAND_L), size = 2.2f, length = 12f, link = "pivot")
        } else {
            eq += bells(req, oneHand)
        }
        val sk = solve(body, eq.filter { it.mount is Mount.Fixed })
        val s = shoulderR(sk)
        val wide = p.s("grip", "") == "wide" || req.implement == Implement.BARBELL
        val gz = if (wide) 30f else 22f
        val low = reach(s, Vec3(s.x + 2f, s.y - 80f, gz))
        val high = atLeast(s, Vec3(s.x - 8f, s.y - 19f, gz + 5f))
        val elbow = if (wide) Vec3(-0.5f, 0f, 1f) else ROW_ELBOW
        val rest = LimbPose.armFk(flex = 10f, abd = 18f, bend = 10f)
        val start = body.copy(armR = hand(low, elbow, pron), armL = if (oneHand) rest else hand(low, elbow, pron), effort = 0.3f)
        val end = body.copy(armR = hand(high, elbow, pron), armL = if (oneHand) rest else hand(high, elbow, pron), effort = 1f)
        return spec(req, mapOf("start" to start, "end" to end), liftFirst("start", "end", tempo(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 0.9f, hold = 0.45f))),
            "end", Camera(yaw = 30f, pitch = 12f), eq,
            primary = if (wide && req.implement != Implement.BARBELL) setOf(REAR_DELTS, MID_BACK) else PRIMARY_ROW)
    }

    // ------------------------------------------------------------------ seated cable / band row

    private fun seatedRow(req: PatternRequest): MotionSpec {
        val p = req.params
        val band = req.implement == Implement.BAND
        val rope = req.id.contains("rear-delt") || req.id.contains("rope")
        val oneHand = sideOf(p) == SideMode.ONE
        val seatTop = if (band) 0f else 42f
        val eq = ArrayList<EquipmentItem>()
        val stackX = 118f
        val pulleyH = if (band) 0f else 34f
        if (!band) {
            eq += EquipmentItem("seat", EquipmentKind.MACHINE_SEAT, Mount.Fixed(Vec3(-4f, 0f, 0f)), size = seatTop, length = 46f)
            eq += EquipmentItem("plate", EquipmentKind.BOX, Mount.Fixed(Vec3(80f, 0f, 0f)), size = 34f, length = 8f)
            eq += stackAhead(stackX, pulleyH)
            val straight = p.s("gripType", "neutral") != "neutral" && !rope
            eq += cableGrip(req, bar = straight || p.s("grip", "") == "wide", oneHand = oneHand, barLength = if (p.s("grip", "") == "wide") 120f else 90f)
        }
        val pelvisY = seatTop + 11.5f
        val legs = if (band) {
            LimbPose.foot(80f, 12f, 0f, pitch = -45f, knee = Vec3(0f, 1f, 0.1f))
        } else {
            LimbPose(target = Vec3(74f, 22f, 13f), pole = Vec3(0.2f, 1f, 0.15f), endPitch = -62f, endYaw = 4f)
        }
        if (band) eq += bandTo(Vec3(84f, 6f, 0f), oneHand)
        val pron = when {
            rope -> 180f
            else -> pronation(req, "neutral")
        }
        val grip = if (oneHand) 18f else if (rope) 16f else gripZ(p, 13f)
        val pulley = if (band) Vec3(84f, 6f, 0f) else pulleyOf(stackX, pulleyH)
        fun body(lean: Float) = Pose(pelvis = Vec3(0f, pelvisY, 0f), lean = lean, neck = -lean * 0.3f, legR = legs, legL = legs)
        val reachBody = body(16f)
        val pullBody = body(-6f)
        val rs = shoulderR(solve(reachBody, emptyList()))
        val low = reach(rs, Vec3(pulley.x, pulley.y + (rs.y - pulley.y) * 0.55f, grip))
        val psk = solve(pullBody, emptyList())
        val ps = shoulderR(psk)
        val target = if (rope) {
            Vec3(psk.head.x + 6f, psk.head.y - 6f, 26f)
        } else {
            val belly = psk.waist + psk.chestFrame * Vec3(14f, 2f, 0f)
            Vec3(belly.x + 4f, belly.y, grip)
        }
        val high = atLeast(ps, target, 22f)
        val elbow = if (rope) Vec3(-0.4f, 0.4f, 1f) else ROW_ELBOW
        val rest = LimbPose.armFk(flex = 30f, abd = 12f, bend = 40f)
        val start = reachBody.copy(armR = hand(low, elbow, pron), armL = if (oneHand) rest else hand(low, elbow, pron), effort = 0.3f)
        val end = pullBody.copy(armR = hand(high, elbow, pron), armL = if (oneHand) rest else hand(high, elbow, pron), effort = 1f)
        return spec(req, mapOf("start" to start, "end" to end), liftFirst("start", "end", tempo(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 1f, hold = 0.45f))),
            "end", Camera(yaw = 26f, pitch = 8f), eq,
            primary = if (rope) setOf(REAR_DELTS, MID_BACK) else PRIMARY_ROW)
    }

    // ------------------------------------------------------------------ machine rows

    private fun machineRow(req: PatternRequest, high: Boolean): MotionSpec {
        val p = req.params
        val seatTop = 46f
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("seat", EquipmentKind.MACHINE_SEAT, Mount.Fixed(Vec3(-4f, 0f, 0f)), size = seatTop, length = 40f)
        eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(92f, 0f, 0f)), size = 200f)
        if (!high) eq += EquipmentItem("chestpad", EquipmentKind.MACHINE_PAD, Mount.Fixed(Vec3(32f, 112f, 0f)), angle = 90f)
        val pivot = if (high) Vec3(70f, 215f, 0f) else Vec3(78f, 60f, 0f)
        eq += EquipmentItem("pivot", EquipmentKind.MARKER, Mount.Fixed(pivot))
        eq += EquipmentItem("lever_r", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.HAND_R), size = 2.4f, length = 13f, link = "pivot")
        eq += EquipmentItem("lever_l", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.HAND_L), size = 2.4f, length = 13f, link = "pivot")
        val feet = LimbPose.foot(48f, 15f, 8f, knee = Vec3(1f, 0.1f, 0.15f))
        val body = Pose(pelvis = Vec3(0f, seatTop + 11.5f, 0f), lean = if (high) 2f else 8f, neck = -4f, legR = feet, legL = feet)
        val sk = solve(body, emptyList())
        val s = shoulderR(sk)
        val pron = if (high) 180f else pronation(req, "neutral")
        val gz = if (high) 32f else 22f
        val low = if (high) reach(s, Vec3(s.x + 40f, s.y + 60f, gz)) else reach(s, Vec3(s.x + 70f, s.y - 12f, gz))
        val end = if (high) atLeast(s, Vec3(s.x + 6f, s.y - 12f, gz + 6f), 23f) else atLeast(s, Vec3(s.x + 4f, s.y - 22f, gz), 22f)
        val elbow = if (high) Vec3(0f, -1f, 1f) else ROW_ELBOW
        val a = body.arms(hand(low, elbow, pron)).copy(effort = 0.3f)
        val b = body.arms(hand(end, elbow, pron)).copy(effort = 1f)
        val (keys, seq) = rep(req, a, b, tempo(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 1f, hold = 0.45f)))
        return spec(req, keys, seq, "end", Camera(yaw = 28f, pitch = 8f), eq)
    }

    // ------------------------------------------------------------------ kneeling cable rows

    private fun kneelingRow(req: PatternRequest, high: Boolean): MotionSpec {
        val p = req.params
        val oneHand = sideOf(p) == SideMode.ONE
        val stackX = 120f
        val pulleyH = if (high) 190f else 95f
        val eq = ArrayList<EquipmentItem>()
        eq += stackAhead(stackX, pulleyH)
        eq += cableGrip(req, bar = false, oneHand = oneHand)
        val legs: Pair<LimbPose, LimbPose> = if (high) {
            kneelingLeg(0f, 12f) to kneelingLeg(0f, 12f)
        } else {
            // Half-kneeling: left foot forward, right knee down (the working side).
            kneelingLeg(0f, 12f) to LimbPose.foot(44f, 14f, 6f, knee = Vec3(1f, 0f, 0.1f))
        }
        val body = Pose(pelvis = Vec3(0f, KNEEL_HIP, 0f), lean = if (high) -6f else 4f, neck = 0f, legR = legs.first, legL = legs.second)
        val sk = solve(body, emptyList())
        val s = shoulderR(sk)
        val pulley = pulleyOf(stackX, pulleyH)
        val grip = if (oneHand) 20f else 12f
        val low = reach(s, Vec3(pulley.x, lerp(s.y, pulley.y, 0.6f), grip))
        val target = if (high) Vec3(sk.head.x + 4f, sk.head.y - 2f, 24f) else (sk.waist + sk.chestFrame * Vec3(10f, 4f, 0f)).let { Vec3(it.x, it.y, 22f) }
        val end = atLeast(s, target, 22f)
        val elbow = if (high) Vec3(-0.4f, 0.4f, 1f) else ROW_ELBOW
        val pron = if (high) 90f else pronation(req, "neutral")
        val rest = LimbPose.armFk(flex = 20f, abd = 14f, bend = 50f)
        val a = body.copy(armR = hand(low, elbow, pron), armL = if (oneHand) rest else hand(low, elbow, pron), effort = 0.3f)
        val b = body.copy(armR = hand(end, elbow, pron), armL = if (oneHand) rest else hand(end, elbow, pron), effort = 1f)
        return spec(req, mapOf("start" to a, "end" to b), liftFirst("start", "end", tempo(p, Tempo(ecc = 1.5f, pause = 0.3f, con = 0.9f, hold = 0.45f))),
            "end", Camera(yaw = 26f, pitch = 8f), eq,
            primary = if (high) setOf(REAR_DELTS, MID_BACK) else PRIMARY_ROW)
    }

    // ------------------------------------------------------------------ standing split-stance single-arm row (cable / band)

    private fun standingRow(req: PatternRequest): MotionSpec {
        val p = req.params
        val band = req.implement == Implement.BAND
        val stackX = 120f
        val pulleyH = 110f
        val eq = ArrayList<EquipmentItem>()
        if (band) eq += bandTo(Vec3(stackX, pulleyH, 0f), oneHand = true) else {
            eq += stackAhead(stackX, pulleyH)
            eq += cableGrip(req, bar = false, oneHand = true)
        }
        val legR = LimbPose.foot(-26f, 13f, 10f, pitch = 12f, knee = Vec3(1f, 0f, 0.1f))
        val legL = LimbPose.foot(30f, 13f, 8f, knee = Vec3(1f, 0f, 0.1f))
        val y = minOf(hipHeightOver(-26f, 9f, 13f, 0f, 10f), hipHeightOver(30f, Body.ANKLE_HEIGHT, 13f, 0f, 16f))
        val body = Pose(pelvis = Vec3(0f, y, 0f), lean = 14f, neck = -6f, legR = legR, legL = legL,
            armL = LimbPose.armFk(flex = 30f, abd = 12f, bend = 60f))
        val bodyA = body.copy(twist = -10f)
        val bodyB = body.copy(twist = 12f)
        val s = shoulderR(solve(bodyA, emptyList()))
        val low = reach(s, Vec3(stackX, pulleyH, 18f), slack = 2f)
        val skB = solve(bodyB, emptyList())
        val ribs = skB.waist + skB.chestFrame * Vec3(13f, 4f, 0f)
        val end = atLeast(shoulderR(skB), Vec3(ribs.x, ribs.y, 24f), 22f)
        val pron = pronation(req, "neutral")
        val a = bodyA.copy(armR = hand(low, ROW_ELBOW, pron), effort = 0.3f)
        val b = bodyB.copy(armR = hand(end, ROW_ELBOW, pron), effort = 1f)
        return spec(req, mapOf("start" to a, "end" to b), liftFirst("start", "end", tempo(p, Tempo(ecc = 1.5f, pause = 0.3f, con = 0.9f, hold = 0.45f))),
            "end", Camera(yaw = 26f, pitch = 8f), eq)
    }

    // ------------------------------------------------------------------ face pull (cable / band)

    private fun facePull(req: PatternRequest): MotionSpec {
        val p = req.params
        val band = req.implement == Implement.BAND
        val stackX = 125f
        val pulleyH = 172f
        val eq = ArrayList<EquipmentItem>()
        if (band) eq += bandTo(Vec3(stackX, pulleyH, 0f), oneHand = false) else {
            eq += stackAhead(stackX, pulleyH)
            eq += cableGrip(req, bar = false, oneHand = false)
        }
        val feet = LimbPose.foot(0f, stanceZ(p, 14f), 8f)
        val y = hipHeightOver(0f, Body.ANKLE_HEIGHT, stanceZ(p, 14f), -3f, 8f)
        val body = Pose(pelvis = Vec3(-3f, y, 0f), lean = -4f, neck = -2f, legR = feet, legL = feet)
        val sk = solve(body, emptyList())
        val s = shoulderR(sk)
        val low = reach(s, Vec3(stackX, pulleyH, 12f))
        val end = atLeast(s, Vec3(sk.head.x + 3f, sk.head.y - 1f, 26f), 23f)
        val elbow = Vec3(-0.3f, 0.5f, 1f)
        val a = body.arms(hand(low, elbow, 90f)).copy(effort = 0.3f)
        val b = body.arms(hand(end, elbow, 90f)).copy(effort = 1f)
        return spec(req, mapOf("start" to a, "end" to b), liftFirst("start", "end", tempo(p, Tempo(ecc = 1.5f, pause = 0.3f, con = 0.9f, hold = 0.6f))),
            "end", Camera(yaw = 30f, pitch = 6f), eq, primary = setOf(REAR_DELTS, TRAPS), secondary = setOf(MID_BACK, BICEPS))
    }

    // ------------------------------------------------------------------ suspension rows: leaning back on straps, feet planted

    private fun suspensionRow(req: PatternRequest, face: Boolean): MotionSpec {
        val p = req.params
        val oneHand = sideOf(p) == SideMode.ONE && !face
        val anchor = Vec3(150f, 240f, 0f)
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("straps", EquipmentKind.SUSPENSION, Mount.Fixed(anchor), link = if (oneHand) "hm_r" else "hm_r,hm_l")
        eq += EquipmentItem("hm_r", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_R))
        if (!oneHand) eq += EquipmentItem("hm_l", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_L))
        val feet = LimbPose.foot(0f, 13f, 8f, pitch = -6f, knee = Vec3(1f, 0f, 0.1f))
        val legLen = legReach(4f)
        fun lean(deg: Float): Pose {
            // Straight body pivoting about the ankles.
            val a = (-deg).toRad()
            val pelvis = Vec3(-sin(a) * legLen, Body.ANKLE_HEIGHT + cos(a) * legLen, 0f)
            return Pose(pelvis = pelvis, lean = deg, neck = 4f, legR = feet, legL = feet)
        }
        val bottomBody = lean(-32f)
        val bsk = solve(bottomBody, emptyList())
        val bs = shoulderR(bsk)
        val gz = if (face) 14f else if (oneHand) 22f else 18f
        val h0 = reach(bs, Vec3(anchor.x, anchor.y, gz), slack = 1.5f)
        val strap = (anchor - Vec3(h0.x, h0.y, 0f)).length
        val topBody = lean(-12f)
        val tsk = solve(topBody, emptyList())
        val ts = shoulderR(tsk)
        val want = if (face) Vec3(tsk.head.x + 4f, tsk.head.y, 28f) else (tsk.waist + tsk.chestFrame * Vec3(10f, 8f, 0f)).let { Vec3(it.x, it.y, 22f) }
        val dir = (Vec3(want.x, want.y, 0f) - anchor).normalized()
        val h1 = atLeast(ts, Vec3(anchor.x + dir.x * strap, anchor.y + dir.y * strap, want.z), 22f)
        val elbow = if (face) Vec3(-0.3f, 0.5f, 1f) else ROW_ELBOW
        val rest = LimbPose.armFk(flex = 10f, abd = 12f, bend = 20f)
        val a = bottomBody.copy(armR = hand(h0, elbow, 90f), armL = if (oneHand) rest else hand(h0, elbow, 90f), effort = 0.3f)
        val b = topBody.copy(armR = hand(h1, elbow, 90f), armL = if (oneHand) rest else hand(h1, elbow, 90f), effort = 1f)
        return spec(req, mapOf("start" to a, "end" to b), liftFirst("start", "end", tempo(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 1f, hold = 0.45f))),
            "end", Camera(yaw = 24f, pitch = 6f), eq,
            primary = if (face) setOf(REAR_DELTS, TRAPS) else PRIMARY_ROW)
    }

    // ------------------------------------------------------------------ sled row / sled rope pull

    private fun sledRow(req: PatternRequest, rope: Boolean): MotionSpec {
        val p = req.params
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("sled", EquipmentKind.SLED, Mount.Fixed(Vec3(165f, 0f, 0f), yaw = 180f), size = 60f)
        eq += EquipmentItem("hook", EquipmentKind.MARKER, Mount.Fixed(Vec3(132f, 12f, 0f)))
        eq += EquipmentItem("rope", EquipmentKind.ROPE, Mount.Anchored(BodyAnchor.HAND_R), size = 6f, link = "hook")
        if (!rope) eq += EquipmentItem("rope_l", EquipmentKind.ROPE, Mount.Anchored(BodyAnchor.HAND_L), size = 6f, link = "hook")
        val stance = 22f
        val feet = LimbPose.foot(0f, stance, 18f, knee = Vec3(1f, 0f, 0.3f))
        val y = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, -16f, 55f)
        val body = Pose(pelvis = Vec3(-16f, y, 0f), lean = 8f, neck = -6f, legR = feet, legL = feet)
        val sk = solve(body, emptyList())
        val s = shoulderR(sk)
        val low = reach(s, Vec3(s.x + 70f, s.y - 30f, 16f))
        val hip = sk.waist + sk.chestFrame * Vec3(12f, -2f, 0f)
        val end = atLeast(s, Vec3(hip.x, hip.y, 20f), 23f)
        val pron = 90f
        return if (rope) {
            // Hand over hand: right pulls in while the left reaches out, then the other way.
            val a = body.copy(armR = hand(low, ROW_ELBOW, pron), armL = hand(end, ROW_ELBOW, pron), twist = 8f, effort = 0.8f)
            val b = body.copy(armR = hand(end, ROW_ELBOW, pron), armL = hand(low, ROW_ELBOW, pron), twist = -8f, effort = 0.8f)
            spec(req, mapOf("a" to a, "b" to b), listOf(Step("a", 0.15f), Step("b", 0.7f), Step("b", 0.15f), Step("a", 0.7f)), "a",
                Camera(yaw = 24f, pitch = 8f), eq)
        } else {
            val a = body.arms(hand(low, ROW_ELBOW, pron)).copy(effort = 0.3f)
            val b = body.arms(hand(end, ROW_ELBOW, pron)).copy(lean = 0f, effort = 1f)
            spec(req, mapOf("start" to a, "end" to b), liftFirst("start", "end", tempo(p, Tempo(ecc = 1.0f, pause = 0.2f, con = 0.8f, hold = 0.3f))),
                "end", Camera(yaw = 24f, pitch = 8f), eq)
        }
    }

    // ------------------------------------------------------------------ inverted row (also rack chin)

    private fun invertedRow(req: PatternRequest, rackChin: Boolean = false): MotionSpec {
        val p = req.params
        val rings = req.implement == Implement.RINGS
        val straps = req.implement == Implement.SUSPENSION
        val feetUp = req.has(Implement.BOX) || rackChin
        val barH = if (rackChin) 118f else if (rings || straps) 95f else 100f
        val footY = if (rackChin) 44f else if (feetUp) 45f else 0f
        val grip = if (rings || straps) 22f else gripZ(p, if (rackChin) 20f else 30f)
        val pron = when {
            rackChin -> 0f
            rings -> 90f
            straps -> 90f
            else -> pronation(req, "pronated")
        }
        val eq = ArrayList<EquipmentItem>()
        when {
            rings || straps -> {
                eq += EquipmentItem("straps", if (rings) EquipmentKind.RINGS else EquipmentKind.SUSPENSION, Mount.Fixed(Vec3(0f, 250f, 0f)), link = "hm_r,hm_l")
                eq += EquipmentItem("hm_r", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_R))
                eq += EquipmentItem("hm_l", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_L))
            }
            req.implement == Implement.SMITH_MACHINE -> {
                eq += EquipmentItem("smith", EquipmentKind.SMITH_RACK, Mount.Fixed(Vec3(0f, 0f, 0f)))
                eq += EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Fixed(Vec3(0f, barH, 0f)))
            }
            req.has(Implement.RACK) || req.has(Implement.BARBELL) -> {
                eq += EquipmentItem("rack", EquipmentKind.RACK, Mount.Fixed(Vec3(0f, 0f, 0f)), size = barH)
                eq += EquipmentItem(BAR, EquipmentKind.BARBELL, Mount.Fixed(Vec3(0f, barH, 0f)))
            }
            else -> eq += EquipmentItem("lowbar", EquipmentKind.PULLUP_BAR, Mount.Fixed(Vec3.ZERO), size = barH, length = 110f)
        }
        val heelPitch = if (feetUp) 0f else -40f
        val legs = if (feetUp) {
            LimbPose(target = Vec3(0f, 0f, 12f), pole = Vec3(0f, 1f, 0.1f), endPitch = -30f, endYaw = 4f)
        } else {
            LimbPose.foot(0f, 12f, 4f, pitch = heelPitch, knee = Vec3(0f, 1f, 0.1f))
        }
        val legLen = legReach(if (rackChin) 40f else 3f)
        val ankleY = if (feetUp) footY + 9f else ankleHeightAt(heelPitch)
        val hands = Vec3(0f, barH, grip)
        // Body straight from the ankles. Top first: the bar over the sternum, the lean that puts the ankle
        // on the floor / box; then the bottom rotates about that ankle until the arms are straight.
        fun offsets(lean: Float): Pair<Vec3, Vec3> {
            val sk = solve(Pose(pelvis = Vec3.ZERO, lean = lean, neck = 10f), emptyList())
            return shoulderR(sk) to (sk.neckBase - sk.pelvis).normalized()
        }
        val topShoulder = Vec3(-11f, barH - 13f, 0f)
        fun ankleYAt(lean: Float): Float {
            val (sOff, axis) = offsets(lean)
            val pelvis = Vec3(topShoulder.x - sOff.x, topShoulder.y - sOff.y, 0f)
            return (pelvis - axis * legLen).y
        }
        var lo = -100f; var hi = -15f
        repeat(26) {
            val mid = (lo + hi) / 2f
            // A more upright body (lean towards -15) drops the ankle.
            if (ankleYAt(mid) > ankleY) lo = mid else hi = mid
        }
        val topLean = (lo + hi) / 2f
        val (tOff, tAxis) = offsets(topLean)
        val topPelvis = Vec3(topShoulder.x - tOff.x, topShoulder.y - tOff.y, 0f)
        val ankle = topPelvis - tAxis * legLen
        val leg = if (feetUp) legs.copy(target = Vec3(ankle.x, footY + 9f, 12f)) else legs.copy(target = Vec3(ankle.x, 0f, 12f))
        fun pelvisAt(lean: Float): Pair<Vec3, Vec3> {
            val (sOff, axis) = offsets(lean)
            val pelvis = Vec3(ankle.x, ankleY, 0f) + axis * legLen
            return pelvis to (pelvis + sOff)
        }
        val armLen = Body.ARM_REACH - 1.6f
        lo = -105f; hi = topLean
        repeat(26) {
            val mid = (lo + hi) / 2f
            val s = pelvisAt(mid).second
            // Flatter (more negative) moves the shoulders away from the bar.
            if ((hands - s).length > armLen) lo = mid else hi = mid
        }
        val bottomLean = (lo + hi) / 2f
        val top = Pose(pelvis = topPelvis, lean = topLean, neck = 6f, legR = leg, legL = leg)
        val bottom = Pose(pelvis = pelvisAt(bottomLean).first, lean = bottomLean, neck = 10f, legR = leg, legL = leg)
        val elbow = if (rackChin) Vec3(-1f, 0f, 0.3f) else Vec3(-1f, 0f, 0.6f)
        val a = bottom.arms(hand(hands, elbow, pron)).copy(effort = 0.3f)
        val b = top.arms(hand(hands, elbow, pron)).copy(effort = 1f)
        if (feetUp) eq += if (rackChin) {
            EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(ankle.x + 20f, 0f, 0f)), size = 44f, length = 80f)
        } else {
            EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(ankle.x + 4f, 0f, 0f)), size = 45f)
        }
        return spec(req, mapOf("start" to a, "end" to b), liftFirst("start", "end", tempo(p, Tempo(ecc = 1.5f, pause = 0.3f, con = 0.9f, hold = 0.4f))),
            "end", Camera(yaw = -24f, pitch = 10f), eq,
            secondary = if (rackChin) setOf(BICEPS, REAR_DELTS) else SECONDARY_ROW)
    }

    // ------------------------------------------------------------------ renegade row (plank on dumbbells)

    private fun renegadeRow(req: PatternRequest): MotionSpec {
        val p = req.params
        val eq = bells(req, oneHand = false)
        val handZ = 19f
        val handY = 6.5f
        val pitch = 70f
        val shoulder = Vec3(30f, handY + straightArmDrop(0f, handZ - Body.SHOULDER_IN_CHEST.z, slack = 1.5f), 0f)
        val ankleY = ankleHeightAt(pitch)
        val length = Body.LUMBAR + Body.THORACIC + Body.LEG_REACH
        val slope = Math.toDegrees(kotlin.math.atan2((shoulder.y - ankleY).toDouble(), length.toDouble())).toFloat()
        val support = hand(Vec3(30f, handY, handZ), Vec3(-1f, 0f, 0.3f), 90f)
        var plank = Pose(pelvis = Vec3.ZERO, lean = 90f - slope, neck = -8f, armR = support, armL = support, effort = 0.6f)
        plank = plank.shift(shoulder - midShoulder(solve(plank, emptyList())))
        val psk = solve(plank, emptyList())
        val rl = legReach(3f)
        val ankleX = psk.pelvis.x - sqrt((rl * rl - (psk.pelvis.y - ankleY) * (psk.pelvis.y - ankleY) - 169f).coerceAtLeast(1f))
        val foot = LimbPose.foot(ankleX, 22f, 0f, pitch = pitch, knee = Vec3(0f, -1f, 0f))
        plank = plank.legs(foot)
        val sk = solve(plank, emptyList())
        val s = shoulderR(sk)
        val ribs = sk.waist + sk.chestFrame * Vec3(-2f, 2f, 0f)
        val rowEnd = atLeast(s, Vec3(s.x - 10f, s.y - 18f, 22f), 22f)
        val row = plank.copy(armR = hand(rowEnd, ROW_ELBOW, 90f), roll = -6f, effort = 1f)
        val (keys, seq) = alternate(mapOf("plank" to plank, "row" to row), liftFirst("plank", "row", tempo(p, Tempo(ecc = 1.0f, pause = 0.3f, con = 0.8f, hold = 0.3f))), shared = setOf("plank"))
        return spec(req, keys, seq, "row", Camera(yaw = 22f, pitch = 12f), eq)
    }

    // ================================================================== vertical pulls

    private const val BAR_H = 232f

    private fun pullUpBar(req: PatternRequest, barH: Float = BAR_H): List<EquipmentItem> = when (req.implement) {
        Implement.RINGS -> listOf(
            EquipmentItem("rings", EquipmentKind.RINGS, Mount.Fixed(Vec3(0f, barH + 70f, 0f)), link = "hm_r,hm_l"),
            EquipmentItem("hm_r", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_R)),
            EquipmentItem("hm_l", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_L)),
        )
        else -> listOf(EquipmentItem("pullup", EquipmentKind.PULLUP_BAR, Mount.Fixed(Vec3.ZERO), size = barH, length = 124f))
    }

    private fun gripTypeOf(req: PatternRequest): Float = when (req.params.s("gripType", "pronated")) {
        "supinated" -> 0f
        "neutral", "rotating" -> 90f
        else -> 180f
    }

    /** Hanging pose with the shoulders at [shoulder] (mid-shoulder point) and the hands on the bar. */
    private fun hang(proto: Pose, shoulder: Vec3, eq: List<EquipmentItem>): Pose = relaxFeet(proto.shift(shoulder - midShoulder(solve(proto, eq))), eq)

    /** FK legs in the air: point each foot relaxed along its shank ([dorsi]° from neutral). */
    private fun relaxFeet(q: Pose, eq: List<EquipmentItem>, dorsi: Float = -28f): Pose {
        if (q.legR.ik && q.legL.ik) return q
        val sk = solve(q, eq)
        fun fix(l: LimbPose, st: LimbState): LimbPose {
            if (l.ik) return l
            val u = st.end - st.mid
            val alpha = kotlin.math.atan2(u.y, u.x).toDeg()
            var beta = alpha + 90f + dorsi
            while (beta > 180f) beta -= 360f
            while (beta < -180f) beta += 360f
            return l.copy(endPitch = -beta)
        }
        return q.copy(legR = fix(q.legR, sk.limb(Limb.LEG_R)), legL = fix(q.legL, sk.limb(Limb.LEG_L)))
    }

    private val HANG_LEGS = LimbPose(ik = false, flex = 14f, abd = -1f, bend = 28f, endPitch = 48f)

    private fun pullUp(req: PatternRequest, chest: Boolean = false, archer: Float = 0f, lSit: Boolean = false, negative: Boolean = false): MotionSpec {
        val p = req.params
        val rings = req.implement == Implement.RINGS
        val towel = req.has(Implement.STRAP)
        val barH = p.f("barHeight", if (req.has(Implement.STRAP)) BAR_H + 30f else BAR_H)
        val pron = gripTypeOf(req)
        val defaultGrip = when {
            archer > 0f -> 48f
            pron == 0f -> 22f
            pron == 90f -> 24f
            else -> 36f
        }
        val grip = if (rings) 24f else if (towel) 26f else if (archer > 0f) 46f else gripZ(p, defaultGrip)
        val handY = if (towel) barH - 32f else barH
        val eq = ArrayList(pullUpBar(req, barH))
        if (towel) {
            eq += EquipmentItem("towel_r", EquipmentKind.ROPE, Mount.Fixed(Vec3(0f, barH, grip)), length = 3.2f, link = "hm_r")
            eq += EquipmentItem("towel_l", EquipmentKind.ROPE, Mount.Fixed(Vec3(0f, barH, -grip)), length = 3.2f, link = "hm_l")
            eq += EquipmentItem("hm_r", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_R))
            eq += EquipmentItem("hm_l", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.HAND_L))
        }
        val weighted = req.has(Implement.WEIGHT_BELT)
        if (weighted) eq += EquipmentItem("plate", EquipmentKind.PLATE, Mount.Anchored(BodyAnchor.HIPS, Vec3(4f, -30f, 0f)), size = 16f)
        val assisted = req.has(Implement.BAND)
        val legs = when {
            lSit -> LimbPose(ik = false, flex = 88f, abd = 2f, bend = 2f, endPitch = 10f)
            assisted -> LimbPose(ik = false, flex = 30f, abd = 0f, bend = 80f, endPitch = 30f)
            else -> HANG_LEGS
        }
        if (assisted) {
            eq += EquipmentItem("band", EquipmentKind.BAND, Mount.Fixed(Vec3(0f, barH, 0f)), link = "knee")
            eq += EquipmentItem("knee", EquipmentKind.MARKER, Mount.Anchored(BodyAnchor.FEET))
        }
        val hands = hand(Vec3(0f, handY, grip), HANG_ELBOW, pron)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        fun proto(lean: Float, neck: Float, scap: Vec3, effort: Float) =
            Pose(pelvis = Vec3.ZERO, lean = lean, neck = neck, scapula = scap, armR = hands, armL = hands, legR = legs, legL = legs, effort = effort)
        val bottom = hang(proto(-5f, 0f, Vec3(0f, 3f, 0f), 0.25f), Vec3(-3f, handY - straightArmDrop(3f, dz, slack = if (archer > 0f) 3f else 1.2f), 0f), eq)
        val topShoulder = when {
            chest -> Vec3(-17f, handY - 9f, 0f)
            else -> Vec3(-10f, handY - 16f, 0f)
        }
        val top = hang(proto(if (chest) -30f else if (lSit) 4f else -16f, if (chest) -18f else -10f, Vec3(-1.5f, -2f, 0f), 1f), topShoulder, eq)
        val t = tempo(p, Tempo(ecc = 1.8f, pause = 0.5f, con = 1.1f, hold = 0.35f))
        if (archer > 0f) {
            // Pull towards the right hand; the left arm stays long (archer) or half bent (side to side).
            val sideTop = hang(proto(-14f, -8f, Vec3(-1f, -2f, 0f), 1f), Vec3(-9f, handY - 24f, 15f * archer), eq)
            val mid = hang(proto(-10f, -4f, Vec3(-0.5f, 0f, 0f), 0.7f), Vec3(-6f, handY - 40f, 7f * archer), eq)
            val keys = mapOf("bottom" to bottom, "mid" to mid, "top" to sideTop)
            val (k, s) = alternate(keys, liftFirst("bottom", "top", t, viaUp = listOf("mid")), shared = setOf("bottom"))
            return spec(req, k, s, "top", Camera(yaw = 40f, pitch = 4f), eq, primary = setOf(LATS), secondary = setOf(BICEPS, MID_BACK, REAR_DELTS))
        }
        val seq = if (negative) {
            listOf(Step("top", 0.6f), Step("bottom", 3.6f, Easing.IN_OUT), Step("bottom", 0.4f), Step("top", 0.9f, Easing.IN_OUT))
        } else {
            liftFirst("bottom", "top", t)
        }
        if (negative) eq += EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(-14f, 0f, 0f)), size = 45f)
        return spec(req, mapOf("bottom" to bottom, "top" to top), seq, "top", Camera(yaw = 26f, pitch = 4f), eq,
            primary = setOf(LATS), secondary = setOf(BICEPS, MID_BACK, REAR_DELTS, FOREARMS))
    }

    private fun scapularPull(req: PatternRequest): MotionSpec {
        val p = req.params
        val eq = pullUpBar(req)
        val grip = gripZ(p, 34f)
        val hands = hand(Vec3(0f, BAR_H, grip), HANG_ELBOW, 180f)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        val drop = straightArmDrop(2f, dz, slack = 0.8f)
        fun proto(scap: Vec3, lean: Float, effort: Float) = Pose(pelvis = Vec3.ZERO, lean = lean, scapula = scap, armR = hands, armL = hands, legR = HANG_LEGS, legL = HANG_LEGS, effort = effort)
        val bottom = hang(proto(Vec3(0f, 4f, 0f), -4f, 0.3f), Vec3(-2f, BAR_H - drop, 0f), eq)
        val top = hang(proto(Vec3(-1.5f, -2.5f, 0f), -8f, 1f), Vec3(-3f, BAR_H - drop + 0.5f, 0f), eq)
        // The shoulders rise as the blades depress: whole body lifts ~5 cm with straight arms.
        val topLift = top.shift(Vec3(0f, 0f, 0f))
        return spec(req, mapOf("bottom" to bottom, "top" to topLift), liftFirst("bottom", "top", tempo(p, Tempo(ecc = 1.0f, pause = 0.4f, con = 0.8f, hold = 0.6f))),
            "top", Camera(yaw = 26f, pitch = 4f), eq, primary = setOf(LATS, TRAPS), secondary = setOf(MID_BACK, FOREARMS))
    }

    private fun flexedHang(req: PatternRequest): MotionSpec {
        val eq = ArrayList(pullUpBar(req))
        eq += EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(-14f, 0f, 0f)), size = 45f)
        val grip = gripZ(req.params, 30f)
        val hands = hand(Vec3(0f, BAR_H, grip), HANG_ELBOW, gripTypeOf(req))
        val a = hang(Pose(pelvis = Vec3.ZERO, lean = -14f, neck = -10f, scapula = Vec3(-1.5f, -2f, 0f), armR = hands, armL = hands, legR = HANG_LEGS, legL = HANG_LEGS, effort = 0.9f), Vec3(-10f, BAR_H - 17f, 0f), eq)
        val b = hang(a.copy(pelvis = Vec3.ZERO, lean = -12f, effort = 1f), Vec3(-10f, BAR_H - 18.5f, 0f), eq)
        return spec(req, mapOf("hold" to a, "breath" to b), breathingSequence("hold", "breath"), "hold", Camera(yaw = 26f, pitch = 4f), eq,
            primary = setOf(LATS, BICEPS), secondary = setOf(FOREARMS, MID_BACK))
    }

    private fun jumpingPull(req: PatternRequest): MotionSpec {
        val p = req.params
        val eq = ArrayList(pullUpBar(req))
        val boxH = 45f
        eq += EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(-12f, 0f, 0f)), size = boxH)
        val grip = gripZ(p, 34f)
        val hands = hand(Vec3(0f, BAR_H, grip), HANG_ELBOW, 180f)
        val feet = LimbPose(target = Vec3(-8f, boxH + Body.ANKLE_HEIGHT, 12f), pole = Vec3(1f, 0f, 0.15f), endYaw = 8f)
        // Bottom: standing on the box, knees bent, arms straight up to the bar.
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        val bottomProto = Pose(pelvis = Vec3.ZERO, lean = 6f, neck = 0f, armR = hands, armL = hands, legR = feet, legL = feet, effort = 0.4f)
        val bottom = hang(bottomProto, Vec3(-4f, BAR_H - straightArmDrop(4f, dz, slack = 1.5f), 0f), eq)
        val top = hang(Pose(pelvis = Vec3.ZERO, lean = -14f, neck = -10f, scapula = Vec3(-1.5f, -2f, 0f), armR = hands, armL = hands, legR = HANG_LEGS, legL = HANG_LEGS, effort = 1f),
            Vec3(-10f, BAR_H - 16f, 0f), eq)
        return spec(req, mapOf("bottom" to bottom, "top" to top),
            listOf(Step("bottom", 0.4f), Step("top", 0.6f, Easing.IN_OUT), Step("top", 0.3f), Step("bottom", 1.6f, Easing.IN_OUT)), "top",
            Camera(yaw = 26f, pitch = 4f), eq, primary = setOf(LATS), secondary = setOf(BICEPS, QUADS_SET))
    }

    private val QUADS_SET = com.fitviet.app.domain.MuscleRegion.QUADS

    private fun kippingPull(req: PatternRequest): MotionSpec {
        val p = req.params
        val eq = pullUpBar(req)
        val grip = gripZ(p, 36f)
        val hands = hand(Vec3(0f, BAR_H, grip), HANG_ELBOW, 180f)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        val drop = straightArmDrop(3f, dz, slack = 1.2f)
        val arch = hang(Pose(pelvis = Vec3.ZERO, lean = -20f, lumbar = -10f, neck = -6f, scapula = Vec3(0f, 3f, 0f), armR = hands, armL = hands,
            legR = LimbPose(ik = false, flex = -14f, bend = 30f, endPitch = 50f), legL = LimbPose(ik = false, flex = -14f, bend = 30f, endPitch = 50f), effort = 0.4f),
            Vec3(10f, BAR_H - drop, 0f), eq)
        val hollow = hang(Pose(pelvis = Vec3.ZERO, lean = -2f, lumbar = 12f, neck = 8f, scapula = Vec3(1f, 1f, 0f), armR = hands, armL = hands,
            legR = LimbPose(ik = false, flex = 36f, bend = 6f, endPitch = 30f), legL = LimbPose(ik = false, flex = 36f, bend = 6f, endPitch = 30f), effort = 0.6f),
            Vec3(-12f, BAR_H - drop, 0f), eq)
        val top = hang(Pose(pelvis = Vec3.ZERO, lean = -10f, neck = -12f, scapula = Vec3(-1.5f, -2f, 0f), armR = hands, armL = hands,
            legR = LimbPose(ik = false, flex = 30f, bend = 20f, endPitch = 40f), legL = LimbPose(ik = false, flex = 30f, bend = 20f, endPitch = 40f), effort = 1f),
            Vec3(-8f, BAR_H - 15f, 0f), eq)
        return spec(req, mapOf("arch" to arch, "hollow" to hollow, "top" to top),
            listOf(Step("arch", 0.15f), Step("hollow", 0.45f), Step("top", 0.45f), Step("top", 0.1f), Step("arch", 0.7f)), "top",
            Camera(yaw = 26f, pitch = 4f), eq, primary = setOf(LATS), secondary = setOf(BICEPS, MID_BACK, REAR_DELTS))
    }

    private fun commandoPull(req: PatternRequest): MotionSpec {
        val p = req.params
        // The bar runs front to back; hands one in front of the other; the head passes alternate sides.
        val eq = listOf(EquipmentItem("pullup", EquipmentKind.PULLUP_BAR, Mount.Fixed(Vec3.ZERO, yaw = 90f), size = BAR_H, length = 110f))
        val handR = hand(Vec3(6f, BAR_H, 3f), Vec3(0.9f, -1f, 0.3f), 90f)
        val handL = hand(Vec3(-6f, BAR_H, 3f), Vec3(0.9f, -1f, 0.3f), 90f)
        fun proto(lean: Float, neck: Float, effort: Float) = Pose(pelvis = Vec3.ZERO, lean = lean, neck = neck, armR = handR, armL = handL, legR = HANG_LEGS, legL = HANG_LEGS, effort = effort)
        val bottom = hang(proto(-3f, 0f, 0.3f), Vec3(0f, BAR_H - 57f, 0f), eq)
        val top = hang(proto(-6f, -6f, 1f), Vec3(0f, BAR_H - 24f, 3f), eq)
        val keys = mapOf("bottom" to bottom, "top" to top, "top_l" to top.copy(pelvis = Vec3(top.pelvis.x, top.pelvis.y, -top.pelvis.z)))
        val t = tempo(p, Tempo(ecc = 1.6f, pause = 0.3f, con = 1f, hold = 0.3f))
        val seq = liftFirst("bottom", "top", t) + liftFirst("bottom", "top_l", t)
        return spec(req, keys, seq, "top", Camera(yaw = 60f, pitch = 4f), eq, primary = setOf(LATS, BICEPS), secondary = setOf(MID_BACK, FOREARMS))
    }

    private fun ropeClimb(req: PatternRequest): MotionSpec {
        val eq = listOf(
            EquipmentItem("rope", EquipmentKind.ROPE, Mount.Fixed(Vec3(14f, 330f, 0f)), length = 3.4f, link = "rope_end"),
            EquipmentItem("rope_end", EquipmentKind.MARKER, Mount.Fixed(Vec3(14f, 0f, 0f))),
        )
        val ropeX = 14f
        val legs = LimbPose(ik = false, flex = 55f, abd = -4f, bend = 70f, endPitch = 10f)
        val elbow = Vec3(0.3f, -1f, 0.6f)
        fun pose(shoulderY: Float, rY: Float, lY: Float, effort: Float): Pose {
            val proto = Pose(pelvis = Vec3.ZERO, lean = 4f, neck = -10f, armR = hand(Vec3(ropeX, rY, 2.5f), elbow, 90f), armL = hand(Vec3(ropeX, lY, 2.5f), elbow, 90f),
                legR = legs, legL = legs, effort = effort)
            return proto.shift(Vec3(-2f, shoulderY, 0f) - midShoulder(solve(proto, eq)))
        }
        val base = 140f
        // Right hand high, left low: pull (body rises), then left reaches over, etc.; then a controlled slide down.
        val a = pose(base, base + 52f, base + 24f, 0.6f)
        val b = pose(base + 22f, base + 52f, base + 24f, 1f)
        val c = pose(base + 22f, base + 52f, base + 76f, 0.6f)
        val d = pose(base + 44f, base + 52f, base + 76f, 1f)
        val e = pose(base + 44f, base + 100f, base + 76f, 0.6f)
        val back = pose(base, base + 56f, base + 28f, 0.4f)
        return spec(req, mapOf("a" to a, "b" to b, "c" to c, "d" to d, "e" to e, "back" to back),
            listOf(Step("a", 0.25f), Step("b", 0.6f), Step("c", 0.5f), Step("d", 0.6f), Step("e", 0.5f), Step("back", 1.8f, Easing.IN_OUT), Step("a", 0.4f)), "b",
            Camera(yaw = 30f, pitch = 4f), eq, primary = setOf(LATS, BICEPS), secondary = setOf(FOREARMS, MID_BACK))
    }

    // ------------------------------------------------------------------ muscle-up (bar / rings), negative muscle-up

    private fun muscleUp(req: PatternRequest, negative: Boolean): MotionSpec {
        val p = req.params
        val rings = req.implement == Implement.RINGS
        val barH = BAR_H
        val eq = ArrayList(pullUpBar(req, barH))
        if (negative) eq += EquipmentItem("box", EquipmentKind.BOX, Mount.Fixed(Vec3(-10f, 0f, 0f)), size = 60f)
        val grip = if (rings) 24f else 30f
        val pron = if (rings) 90f else 180f
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        fun at(lean: Float, neck: Float, elbow: Vec3, legs: LimbPose, shoulder: Vec3, effort: Float): Pose {
            val h = hand(Vec3(0f, barH, grip), elbow, pron)
            return hang(Pose(pelvis = Vec3.ZERO, lean = lean, neck = neck, armR = h, armL = h, legR = legs, legL = legs, effort = effort), shoulder, eq)
        }
        val hangPose = at(-6f, 0f, HANG_ELBOW, HANG_LEGS, Vec3(-3f, barH - straightArmDrop(3f, dz, slack = 1.2f), 0f), 0.3f)
        val pull = at(-34f, -16f, Vec3(0.2f, -1f, 0.8f), LimbPose(ik = false, flex = 30f, bend = 20f, endPitch = 40f), Vec3(-18f, barH - 10f, 0f), 1f)
        val transition = at(36f, -18f, Vec3(-1f, 0.2f, 0.4f), LimbPose(ik = false, flex = 28f, bend = 30f, endPitch = 40f), Vec3(3f, barH + 24f, 0f), 1f)
        val support = at(8f, -4f, Vec3(-1f, 0f, 0.3f), LimbPose(ik = false, flex = 10f, bend = 12f, endPitch = 40f), Vec3(-3f, barH + straightArmDrop(3f, dz, slack = 1.5f), 0f), 0.7f)
        // Shoulders level with the bar, elbows turning from down to back: the turnover between pull and transition.
        val over = at(-4f, -18f, Vec3(-0.6f, -1f, 0.5f), LimbPose(ik = false, flex = 32f, bend = 24f, endPitch = 40f), Vec3(-16f, barH + 7f, 0f), 1f)
        val keys = mapOf("hang" to hangPose, "pull" to pull, "over" to over, "transition" to transition, "support" to support)
        val seq = if (negative) {
            listOf(Step("support", 0.6f), Step("hang", 3.6f, Easing.IN_OUT, listOf("transition", "over", "pull")), Step("hang", 0.4f), Step("support", 1.3f, Easing.IN_OUT, listOf("pull", "over", "transition")))
        } else {
            listOf(Step("hang", 0.4f), Step("support", 1.7f, Easing.IN_OUT, listOf("pull", "over", "transition")), Step("support", 0.4f), Step("hang", 2f, Easing.IN_OUT, listOf("transition", "over", "pull")))
        }
        return spec(req, keys, seq, "transition", Camera(yaw = 26f, pitch = 4f), eq,
            primary = setOf(LATS, com.fitviet.app.domain.MuscleRegion.TRICEPS), secondary = setOf(BICEPS, com.fitviet.app.domain.MuscleRegion.CHEST, MID_BACK))
    }

    // ------------------------------------------------------------------ front lever holds and raises

    private fun leverPose(eq: List<EquipmentItem>, grip: Float, bodyAngle: Float, legs: Pair<LimbPose, LimbPose>, effort: Float): Pose {
        // Arms straight from the bar to the shoulders; [bodyAngle] 0 = hanging, 90 = horizontal (face up).
        val armAngle = bodyAngle * (125f / 90f) // arm vs trunk axis: 0 overhead in the hang, 125 in the lever
        val h = hand(Vec3(0f, BAR_H, grip), HANG_ELBOW, 180f)
        val proto = Pose(pelvis = Vec3.ZERO, lean = -bodyAngle, neck = 4f + bodyAngle * 0.1f, scapula = Vec3(-1f, -2f, 0f), armR = h, armL = h, legR = legs.first, legL = legs.second, effort = effort)
        // Shoulder sits on a circle round the hands at straight-arm length; arm direction from the body axis.
        val axis = Vec3(-sin(bodyAngle.toRad()), cos(bodyAngle.toRad()), 0f)
        val a = armAngle.toRad()
        // Rotate the trunk axis (pelvis→head) towards the body's front by the arm angle.
        val front = Vec3(cos(bodyAngle.toRad()), sin(bodyAngle.toRad()), 0f)
        val armDir = axis * cos(a) + front * sin(a)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        val armLen = sqrt(((Body.ARM_REACH - 1.5f) * (Body.ARM_REACH - 1.5f) - dz * dz).coerceAtLeast(1f))
        val shoulder = Vec3(0f, BAR_H, 0f) - armDir * armLen
        return hang(proto, shoulder, eq)
    }

    private fun leverLegs(kind: String): Pair<LimbPose, LimbPose> {
        val straight = LimbPose(ik = false, flex = 0f, abd = 1f, bend = 2f, endPitch = 40f)
        val tuck = LimbPose(ik = false, flex = 132f, abd = 4f, bend = 140f, endPitch = 30f)
        val adv = LimbPose(ik = false, flex = 80f, abd = 4f, bend = 95f, endPitch = 30f)
        return when (kind) {
            "tuck" -> tuck to tuck
            "advanced" -> adv to adv
            "one_leg" -> straight to tuck
            else -> straight to straight
        }
    }

    private fun frontLever(req: PatternRequest): MotionSpec {
        val eq = pullUpBar(req)
        val kind = when {
            req.id.contains("advanced") -> "advanced"
            req.id.contains("tuck") -> "tuck"
            req.id.contains("one-leg") -> "one_leg"
            else -> req.params.s("lever", "full")
        }
        val legs = leverLegs(kind)
        val a = leverPose(eq, 30f, 90f, legs, 1f)
        val b = leverPose(eq, 30f, 86f, legs, 0.9f)
        return spec(req, mapOf("hold" to a, "breath" to b), breathingSequence("hold", "breath"), "hold", Camera(yaw = 22f, pitch = 6f), eq,
            primary = setOf(LATS, com.fitviet.app.domain.MuscleRegion.ABS), secondary = setOf(MID_BACK, REAR_DELTS, FOREARMS))
    }

    private fun frontLeverRaise(req: PatternRequest): MotionSpec {
        val p = req.params
        val eq = pullUpBar(req)
        val legs = leverLegs("full")
        val keys = mapOf(
            "hang" to leverPose(eq, 30f, 4f, legs, 0.4f),
            "a" to leverPose(eq, 30f, 32f, legs, 0.7f),
            "b" to leverPose(eq, 30f, 62f, legs, 0.9f),
            "lever" to leverPose(eq, 30f, 90f, legs, 1f),
        )
        return spec(req, keys, liftFirst("hang", "lever", tempo(p, Tempo(ecc = 2f, pause = 0.4f, con = 1.6f, hold = 0.6f)), viaUp = listOf("a", "b")), "b",
            Camera(yaw = 22f, pitch = 6f), eq, primary = setOf(LATS, com.fitviet.app.domain.MuscleRegion.ABS), secondary = setOf(MID_BACK, REAR_DELTS))
    }

    // ------------------------------------------------------------------ lat pulldown (seated / kneeling)

    private fun latPulldown(req: PatternRequest, kneeling: Boolean): MotionSpec {
        val p = req.params
        val band = req.implement == Implement.BAND
        val machine = req.implement == Implement.MACHINE && !req.has(Implement.CABLE)
        val oneHand = sideOf(p) == SideMode.ONE
        val pron = gripTypeOf(req)
        val vbar = req.id.contains("v-bar") || (pron == 90f && !machine)
        val grip = when {
            oneHand -> 16f
            vbar -> 8f
            else -> gripZ(p, if (pron == 0f) 24f else 36f)
        }
        val stackX = 64f
        val pulleyH = 222f
        val eq = ArrayList<EquipmentItem>()
        val pulley = when {
            band -> Vec3(stackX, pulleyH, 0f)
            machine -> Vec3(-30f, 200f, 0f)
            else -> pulleyOf(stackX, pulleyH)
        }
        when {
            band -> eq += bandTo(Vec3(stackX, pulleyH, 0f), oneHand)
            machine -> {
                eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(-42f, 0f, 0f)), size = 215f, length = 50f)
                eq += EquipmentItem("pivot", EquipmentKind.MARKER, Mount.Fixed(pulley))
                eq += EquipmentItem("lever_r", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.HAND_R), size = 2.4f, length = 13f, link = "pivot")
                eq += EquipmentItem("lever_l", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.HAND_L), size = 2.4f, length = 13f, link = "pivot")
            }
            else -> {
                eq += stackAhead(stackX, pulleyH)
                eq += cableGrip(req, bar = !vbar, oneHand = oneHand, barLength = if (grip > 30f) 120f else 96f)
            }
        }
        val body = if (kneeling) {
            Pose(pelvis = Vec3(0f, KNEEL_HIP, 0f), lean = -6f, neck = -6f, legR = kneelingLeg(0f, 12f), legL = kneelingLeg(0f, 12f))
        } else {
            eq += EquipmentItem("seat", EquipmentKind.MACHINE_SEAT, Mount.Fixed(Vec3(-4f, 0f, 0f)), size = 46f, length = 40f)
            eq += EquipmentItem("thighpad", EquipmentKind.MACHINE_PAD, Mount.Fixed(Vec3(26f, 76f, 0f)), size = 5.5f, length = 40f)
            val feet = LimbPose.foot(44f, 14f, 8f, knee = Vec3(1f, 0.1f, 0.15f))
            Pose(pelvis = Vec3(0f, 46f + 11.5f, 0f), lean = -4f, neck = -4f, legR = feet, legL = feet)
        }
        val topBody = body.copy(lean = body.lean + 2f)
        val bottomBody = body.copy(lean = body.lean - 10f, neck = -10f)
        val tsk = solve(topBody, emptyList())
        val ts = shoulderR(tsk)
        val up = reach(ts, Vec3(lerp(ts.x, pulley.x, 0.3f), ts.y + 80f, grip + (grip - 19f) * 0.4f), slack = 2f)
        val bsk = solve(bottomBody, emptyList())
        val bs = shoulderR(bsk)
        val chest = bsk.waist + bsk.chestFrame * Vec3(16f, 21f, 0f)
        val down = atLeast(bs, Vec3(chest.x + 6f, chest.y, grip), 21f)
        val elbow = HANG_ELBOW
        val rest = LimbPose.armFk(flex = 6f, abd = 10f, bend = 15f)
        val a = topBody.copy(armR = hand(up, elbow, pron), armL = if (oneHand) rest else hand(up, elbow, pron), effort = 0.3f)
        val b = bottomBody.copy(armR = hand(down, elbow, pron), armL = if (oneHand) rest else hand(down, elbow, pron), effort = 1f)
        return spec(req, mapOf("top" to a, "bottom" to b), liftFirst("top", "bottom", tempo(p, Tempo(ecc = 1.8f, pause = 0.3f, con = 1f, hold = 0.4f))),
            "bottom", Camera(yaw = 30f, pitch = 4f), eq, primary = setOf(LATS), secondary = setOf(BICEPS, MID_BACK, REAR_DELTS))
    }

    // ------------------------------------------------------------------ assisted pull-up / chin-up machine (kneeling on the pad)

    private fun assistedPull(req: PatternRequest): MotionSpec {
        val p = req.params
        val pron = gripTypeOf(req)
        val grip = gripZ(p, if (pron == 0f) 22f else 36f)
        val barH = 218f
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(-40f, 0f, 0f)), size = 235f)
        eq += EquipmentItem("pullup", EquipmentKind.PULLUP_BAR, Mount.Fixed(Vec3.ZERO), size = barH, length = 110f)
        eq += EquipmentItem("pad", EquipmentKind.MACHINE_PAD, Mount.Anchored(BodyAnchor.FEET, Vec3(24f, -9f, 0f)), size = 6f, length = 42f)
        val legs = LimbPose(ik = false, flex = 2f, abd = 0f, bend = 92f, endPitch = 10f)
        val hands = hand(Vec3(0f, barH, grip), HANG_ELBOW, pron)
        val dz = grip - Body.SHOULDER_IN_CHEST.z
        fun proto(lean: Float, neck: Float, effort: Float) = Pose(pelvis = Vec3.ZERO, lean = lean, neck = neck, armR = hands, armL = hands, legR = legs, legL = legs, effort = effort)
        val bottom = hang(proto(-4f, 0f, 0.3f), Vec3(-3f, barH - straightArmDrop(3f, dz, slack = 1.2f), 0f), eq)
        val top = hang(proto(-14f, -10f, 1f), Vec3(-9f, barH - 16f, 0f), eq)
        return spec(req, mapOf("bottom" to bottom, "top" to top), liftFirst("bottom", "top", tempo(p, Tempo(ecc = 1.8f, pause = 0.4f, con = 1.1f, hold = 0.35f))),
            "top", Camera(yaw = 28f, pitch = 4f), eq, primary = setOf(LATS), secondary = setOf(BICEPS, MID_BACK))
    }

    // ------------------------------------------------------------------ machine pullover (seated, straight-arm arc)

    private fun machinePullover(req: PatternRequest): MotionSpec {
        val p = req.params
        val eq = ArrayList<EquipmentItem>()
        eq += EquipmentItem("seat", EquipmentKind.MACHINE_SEAT, Mount.Fixed(Vec3(-4f, 0f, 0f)), size = 46f, length = 40f, angle = 84f)
        eq += EquipmentItem("frame", EquipmentKind.MACHINE_FRAME, Mount.Fixed(Vec3(-60f, 0f, 0f)), size = 200f)
        eq += EquipmentItem("pivot", EquipmentKind.MARKER, Mount.Fixed(Vec3(-6f, 140f, 34f)))
        eq += EquipmentItem("bar", EquipmentKind.STICK, Mount.Anchored(BodyAnchor.HANDS), length = 80f)
        val feet = LimbPose.foot(44f, 14f, 8f, knee = Vec3(1f, 0.1f, 0.15f))
        val body = Pose(pelvis = Vec3(4f, 46f + 11.5f, 0f), lean = -4f, neck = -2f, legR = feet, legL = feet)
        val a = body.arms(LimbPose.armFk(flex = 168f, abd = 8f, bend = 18f, pronation = 180f)).copy(effort = 0.3f)
        val b = body.arms(LimbPose.armFk(flex = 18f, abd = 8f, bend = 18f, pronation = 180f)).copy(effort = 1f)
        val c = body.arms(LimbPose.armFk(flex = 95f, abd = 8f, bend = 18f, pronation = 180f)).copy(effort = 0.8f)
        return spec(req, mapOf("top" to a, "mid" to c, "bottom" to b), liftFirst("top", "bottom", tempo(p, Tempo(ecc = 2f, pause = 0.3f, con = 1.2f, hold = 0.4f)), viaUp = listOf("mid")),
            "mid", Camera(yaw = 26f, pitch = 4f), eq, primary = setOf(LATS), secondary = setOf(com.fitviet.app.domain.MuscleRegion.CHEST, com.fitviet.app.domain.MuscleRegion.TRICEPS))
    }

    // ------------------------------------------------------------------ straight-arm pulldown (standing)

    private fun straightArmPulldown(req: PatternRequest): MotionSpec {
        val p = req.params
        val band = req.implement == Implement.BAND
        val oneHand = sideOf(p) == SideMode.ONE
        val rope = req.id.contains("rope")
        val stackX = 128f
        val pulleyH = 205f
        val eq = ArrayList<EquipmentItem>()
        if (band) eq += bandTo(Vec3(stackX, pulleyH, 0f), oneHand) else {
            eq += stackAhead(stackX, pulleyH)
            eq += cableGrip(req, bar = !rope && !oneHand, oneHand = oneHand, barLength = 80f)
        }
        val stance = 14f
        val feet = LimbPose.foot(0f, stance, 8f)
        val y = hipHeightOver(0f, Body.ANKLE_HEIGHT, stance, -10f, 18f)
        val body = Pose(pelvis = Vec3(-10f, y, 0f), lean = 26f, neck = -10f, legR = feet, legL = feet)
        val pron = if (rope) 90f else 180f
        val abd = if (rope || oneHand) 4f else 10f
        val start = body.arms(LimbPose.armFk(flex = 125f, abd = abd, bend = 12f, pronation = pron)).copy(effort = 0.3f)
        val mid = body.arms(LimbPose.armFk(flex = 75f, abd = abd, bend = 10f, pronation = pron)).copy(effort = 0.8f)
        val end = body.arms(LimbPose.armFk(flex = 6f, abd = abd + 2f, bend = 8f, pronation = pron)).copy(effort = 1f)
        val rest = LimbPose.armFk(flex = 5f, abd = 8f, bend = 10f)
        fun one(q: Pose) = if (oneHand) q.copy(armL = rest) else q
        return spec(req, mapOf("start" to one(start), "mid" to one(mid), "end" to one(end)),
            liftFirst("start", "end", tempo(p, Tempo(ecc = 1.8f, pause = 0.3f, con = 1.1f, hold = 0.4f)), viaUp = listOf("mid")), "mid",
            Camera(yaw = 26f, pitch = 6f), eq, primary = setOf(LATS), secondary = setOf(com.fitviet.app.domain.MuscleRegion.TRICEPS, REAR_DELTS))
    }

    // ------------------------------------------------------------------ pullover (lying on a bench)

    private fun pullover(req: PatternRequest): MotionSpec {
        val p = req.params
        val incline = p.f("incline", 0f)
        val decline = incline < -5f
        val bar = req.implement == Implement.BARBELL || req.implement == Implement.EZ_BAR
        val cable = req.implement == Implement.CABLE
        val bent = req.id.contains("bent-arm")
        val benchH = 44f
        val eq = ArrayList<EquipmentItem>()
        val body: Pose
        if (decline) {
            eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(0f, 0f, 0f)), size = benchH + 10f, angle = incline, length = 82f)
            val a = incline.toRad()
            val hinge = Vec3(0f, benchH + 10f, 0f)
            val dir = Vec3(-cos(a), sin(a), 0f)
            val normal = Vec3(sin(a), cos(a), 0f)
            val legs = LimbPose(ik = false, flex = 30f, abd = 6f, bend = 95f, endPitch = 10f)
            val proto = Pose(pelvis = Vec3.ZERO, lean = -90f + incline, neck = 10f, legR = legs, legL = legs,
                pin = Pin(BodyAnchor.UPPER_BACK, hinge + dir * 54f + normal * 1f))
            body = relaxFeet(proto.copy(pelvis = solve(proto, emptyList()).pelvis, pin = null), emptyList())
        } else {
            eq += EquipmentItem("bench", EquipmentKind.BENCH, Mount.Fixed(Vec3(-8f, 0f, 0f)), size = benchH, length = 122f)
            val feet = LimbPose.foot(60f, 30f, 25f, knee = Vec3(0.3f, 1f, 0.45f))
            body = Pose(pelvis = Vec3(20f, benchH + 11f, 0f), lean = -90f, lumbar = -8f, neck = 6f, legR = feet, legL = feet)
        }
        when {
            bar -> eq += EquipmentItem("bar", if (req.implement == Implement.EZ_BAR) EquipmentKind.EZ_BAR else EquipmentKind.BARBELL, Mount.Anchored(BodyAnchor.HANDS), size = 16f)
            cable -> {
                eq += EquipmentItem("stack", EquipmentKind.CABLE_STACK, Mount.Fixed(Vec3(-120f, 0f, 0f), yaw = 180f), size = 40f)
                eq += EquipmentItem("cbar", EquipmentKind.STICK, Mount.Anchored(BodyAnchor.HANDS), length = 70f)
                eq += EquipmentItem("handle", EquipmentKind.CABLE_HANDLE, Mount.Anchored(BodyAnchor.HANDS), link = "stack")
            }
            else -> eq += EquipmentItem("db", EquipmentKind.DUMBBELL, Mount.Anchored(BodyAnchor.HANDS, Vec3(0f, 6f, 0f)), size = 7f)
        }
        val abd = if (bar || cable) 4f else -16f
        val bend = if (bent) 62f else 22f
        val pron = if (bar || cable) 180f else 90f
        val up = body.arms(LimbPose.armFk(flex = 88f, abd = abd, bend = bend, pronation = pron)).copy(effort = 0.3f)
        val back = body.arms(LimbPose.armFk(flex = if (bent) 146f else if (decline) 152f else 168f, abd = abd, bend = bend, pronation = pron)).copy(effort = 1f)
        return spec(req, mapOf("up" to up, "back" to back), lowerFirst("up", "back", tempo(p, Tempo(ecc = 2f, pause = 0.4f, con = 1.2f, hold = 0.4f))), "back",
            Camera(yaw = -30f, pitch = 18f), eq, primary = setOf(LATS, com.fitviet.app.domain.MuscleRegion.CHEST), secondary = setOf(com.fitviet.app.domain.MuscleRegion.TRICEPS, com.fitviet.app.domain.MuscleRegion.ABS))
    }
}
