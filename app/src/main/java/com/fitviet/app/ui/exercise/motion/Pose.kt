package com.fitviet.app.ui.exercise.motion

/**
 * The authored description of one body position (a keyframe). Everything is a *driver*: the solver
 * ([PoseSolver]) turns drivers into joint positions with forward kinematics for the trunk and
 * two-bone IK (or FK angles) for each limb, so constraints such as "feet planted" or "hands on the
 * bar" hold exactly on every interpolated frame, not just at the keyframes.
 *
 * Conventions (centimetres, degrees): x = forward, y = up (ground at 0), z = the body's right side.
 * Limb drivers use a *lateral* z (positive = away from the midline) and are mirrored for the left
 * side, so a symmetric pose is written once.
 */
data class Pose(
    /** Midpoint between the hip joints, in world space. */
    val pelvis: Vec3,
    /** Trunk lean: 0 = upright, +90 = prone (head towards +x), -90 = supine (head towards -x). */
    val lean: Float = 0f,
    /** Whole-body turn about the vertical axis (positive turns the front towards -z). */
    val yaw: Float = 0f,
    /**
     * Whole-body roll about the trunk's long axis, applied after [lean] (positive turns the front
     * towards +z, the camera side, when lying prone). Side planks and side-lying moves: lean 90 + roll ±90.
     */
    val roll: Float = 0f,
    /** Spine axial rotation of the chest relative to the pelvis (+ turns the chest's front towards -z). */
    val twist: Float = 0f,
    /** Spine lateral flexion (+ bends the trunk towards its right side, +z). */
    val sideBend: Float = 0f,
    /** Spine flexion (+, rounding forward) / extension (-), split between the lumbar and thoracic spine. */
    val lumbar: Float = 0f,
    val thoracic: Float = 0f,
    /** Head nod relative to the chest: + = chin towards the chest. */
    val neck: Float = 0f,
    /** Shoulder-girdle shift in the chest frame: x = protraction, y = elevation (shrug). */
    val scapula: Vec3 = Vec3.ZERO,
    val armR: LimbPose = LimbPose.ARM_HANG,
    val armL: LimbPose = LimbPose.ARM_HANG,
    val legR: LimbPose = LimbPose.LEG_STAND,
    val legL: LimbPose = LimbPose.LEG_STAND,
    /** World positions of keyframed equipment (see [Mount.Keyed]), by equipment id. */
    val equipment: Map<String, Vec3> = emptyMap(),
    /** Optional: translate the pelvis so this body anchor lands on a fixed point (e.g. upper back on a bench). */
    val pin: Pin? = null,
    /** 0..1 how hard the target muscles work here; drives the highlight pulse. */
    val effort: Float = 0f,
    /** Let the trunk follow the hands when a held bar is just out of reach between keyframes. */
    val reachAssist: Boolean = false,
) {
    fun limb(limb: Limb): LimbPose = when (limb) {
        Limb.ARM_R -> armR
        Limb.ARM_L -> armL
        Limb.LEG_R -> legR
        Limb.LEG_L -> legL
    }

    /** Same pose with both arms (or legs) replaced. */
    fun arms(p: LimbPose) = copy(armR = p, armL = p)
    fun legs(p: LimbPose) = copy(legR = p, legL = p)
}

data class Pin(val anchor: BodyAnchor, val at: Vec3)

enum class Side(val sign: Float) { RIGHT(1f), LEFT(-1f) }

enum class Limb(val side: Side, val isArm: Boolean) {
    ARM_R(Side.RIGHT, true),
    ARM_L(Side.LEFT, true),
    LEG_R(Side.RIGHT, false),
    LEG_L(Side.LEFT, false),
}

/** Where an IK target is expressed. Lateral z is mirrored for the left side in every space. */
enum class TargetSpace { WORLD, PELVIS, CHEST, EQUIPMENT }

/**
 * One limb's driver: either IK (reach for [target], bending towards [pole]) or FK angles.
 * Legs: the target is the ankle joint; with [grounded] its height is computed so the sole touches
 * the ground (only x and z are authored). Arms: the target is the centre of the grip.
 */
data class LimbPose(
    val ik: Boolean = true,
    val target: Vec3 = Vec3.ZERO,
    /** A guide, not a contact: set on targets synthesised by mixed-kind blends; reach misses are not errors. */
    val soft: Boolean = false,
    val space: TargetSpace = TargetSpace.WORLD,
    val equipment: String? = null,
    val grounded: Boolean = false,
    /** Bend direction (knee / elbow points this way): arms in the chest frame, legs in the heading frame (world turned by [Pose.yaw]). */
    val pole: Vec3 = Vec3.X,
    /** The pole is in world space (lateral z) instead of the root frame; set by mixed-kind blends. */
    val poleInWorld: Boolean = false,
    /** FK: flexion (+ forward), abduction (+ outward), internal rotation, and elbow/knee bend (0 = straight). */
    val flex: Float = 0f,
    val abd: Float = 0f,
    val rot: Float = 0f,
    val bend: Float = 0f,
    /** Foot: sole pitch vs the ground (0 = flat, + = heel up). Hand: unused. */
    val endPitch: Float = 0f,
    /** Foot: turn-out (deg, + = toes outward). Arm: forearm pronation for hand-held equipment. */
    val endYaw: Float = 0f,
) {
    companion object {
        val ARM_HANG = LimbPose(ik = false, flex = 0f, abd = 6f, bend = 8f)
        val LEG_STAND = LimbPose(target = Vec3(0f, 0f, 12f), grounded = true, pole = Vec3(1f, 0f, 0.15f), endYaw = 8f)

        fun foot(x: Float, z: Float, yaw: Float = 8f, pitch: Float = 0f, knee: Vec3 = Vec3(1f, 0f, 0.15f)) =
            LimbPose(target = Vec3(x, 0f, z), grounded = true, pole = knee, endYaw = yaw, endPitch = pitch)

        fun hand(at: Vec3, space: TargetSpace = TargetSpace.WORLD, equipment: String? = null, elbow: Vec3 = Vec3(-1f, -0.3f, 0.2f)) =
            LimbPose(target = at, space = space, equipment = equipment, pole = elbow)

        fun armFk(flex: Float, abd: Float = 6f, bend: Float = 8f, rot: Float = 0f, pronation: Float = 0f) =
            LimbPose(ik = false, flex = flex, abd = abd, bend = bend, rot = rot, endYaw = pronation)
    }
}

/** Points on the body that equipment can ride on or that a [Pin] can fix. */
enum class BodyAnchor {
    /** Bar position of a back squat: on the traps, a little below and behind the neck. */
    UPPER_BACK,

    /** Bar position of a front squat / start of an overhead press: on the front delts. */
    FRONT_RACK,

    /** Hip crease (a hip-thrust bar rests here). */
    HIPS,
    HAND_R,
    HAND_L,

    /** Midpoint between the two grips. */
    HANDS,

    /** Ankle joints (a leg-extension roller, an ankle strap, a band round the feet); offset in the foot frame. */
    FOOT_R,
    FOOT_L,

    /** Midpoint between the ankles. */
    FEET,

    /** Front of the chest (a plate held on the chest, a goblet bell against the sternum). */
    CHEST,

    /** Just behind the head (hands-behind-head moves, a neck harness). */
    HEAD,

    /** Under the buttocks: where a seat touches (rower seat, a seat that moves with the body). */
    SEAT,
}
