package com.fitviet.app.ui.exercise.motion

import com.fitviet.app.domain.MuscleRegion

/**
 * Everything needed to draw one exercise's animation: named keyframes, the looping sequence through
 * them (the tempo), the camera, the equipment and the target muscles. Built by a movement pattern
 * ([MotionPatterns]) from a few parameters, so most exercises are a few lines of data.
 */
data class MotionSpec(
    val id: String,
    val keyframes: Map<String, Pose>,
    /** One rep, looping: each step moves to a keyframe over a duration. The last step should end on the first pose. */
    val sequence: List<Step>,
    /** The most informative still: shown for thumbnails and when animations are off. */
    val staticPose: String,
    val camera: Camera = Camera(),
    val equipment: List<EquipmentItem> = emptyList(),
    val primary: Set<MuscleRegion> = emptySet(),
    val secondary: Set<MuscleRegion> = emptySet(),
) {
    val cycleSeconds: Float = sequence.sumOf { it.seconds.toDouble() }.toFloat()

    init {
        require(sequence.isNotEmpty()) { "$id: empty sequence" }
        require(staticPose in keyframes) { "$id: static pose '$staticPose' is not a keyframe" }
        sequence.forEach { step ->
            require(step.pose in keyframes) { "$id: step to unknown pose '${step.pose}'" }
            step.via.forEach { require(it in keyframes) { "$id: via unknown pose '$it'" } }
        }
        require(cycleSeconds > 0f) { "$id: zero-length cycle" }
    }
}

/**
 * Move to [pose] over [seconds] with [easing]; a step to the pose already held is a pause. [via]
 * poses are passed through on the way (e.g. a deadlift's knee pass, a fly's arc) with the easing
 * applied to the whole step, so there is no stop at the intermediate poses.
 */
data class Step(val pose: String, val seconds: Float, val easing: Easing = Easing.IN_OUT, val via: List<String> = emptyList())

/**
 * Orthographic camera. yaw 0 = pure side view (body faces screen-right); 90 = front view.
 * A small yaw (≈20°) shows the far limbs for depth while keeping the side-view read of the movement.
 */
data class Camera(val yaw: Float = 22f, val pitch: Float = 8f, val zoom: Float = 1f)

enum class EquipmentKind {
    BARBELL,
    DUMBBELL,
    BENCH,
    PULLUP_BAR,
    CABLE_STACK,
    CABLE_HANDLE,
    MAT,

    // Phase 2 (drawn by [EquipmentGeometry]); see each kind's notes there for size / length / angle.
    KETTLEBELL,
    EZ_BAR,
    TRAP_BAR,
    /** A bar without plates (dowel, PVC stick, straight cable bar). */
    STICK,
    /** Smith machine rails (scenery); the bar is a separate keyed BARBELL. */
    SMITH_RACK,
    /** Power-rack uprights with a bar rest at [EquipmentItem.size] height (scenery). */
    RACK,
    /** Landmine: a barbell from a floor pivot ([Mount.Fixed]) to the [EquipmentItem.link]ed end. */
    LANDMINE,
    /** A resistance band from its anchor (this item) to the [EquipmentItem.link]ed grip or foot. */
    BAND,
    BOX,
    DIP_BARS,
    /** Gymnastic rings / suspension trainer: straps from an overhead anchor to the linked hand. */
    RINGS,
    SUSPENSION,
    MEDICINE_BALL,
    STABILITY_BALL,
    PLATE,
    SLED,
    STATIONARY_BIKE,
    ROWER,
    TREADMILL,
    FOAM_ROLLER,
    AB_WHEEL,
    /** 45° back-extension bench / GHD: foot plate + hip pad. */
    HYPER_BENCH,
    /** Seat + back pad of a machine (back pad at [EquipmentItem.angle]). */
    MACHINE_SEAT,
    /** Upright machine frame / weight-stack tower (scenery), [EquipmentItem.size] tall. */
    MACHINE_FRAME,
    /** A pad or roller that follows a body point (leg-extension roller, pec-deck arm pad, sled footplate). */
    MACHINE_PAD,
    /** Leg-press / hack-squat sled: a plate on rails at [EquipmentItem.angle]. */
    MACHINE_SLED,
    /** Long rope (battle rope / jump rope / climbing rope) from this item to the linked point. */
    ROPE,
    SANDBAG,
    /** Wall or upright surface (handstands, wall sits, wall push-ups). */
    WALL,

    /** Draws nothing: a point other items link to (a landmine's sleeve end, a band's far end, a lever pivot). */
    MARKER,
}

/** How equipment is positioned on each frame. */
sealed interface Mount {
    /** Never moves (bench, pull-up bar, cable stack). [yaw] turns it about the vertical axis. */
    data class Fixed(val at: Vec3, val yaw: Float = 0f) : Mount

    /** Position comes from each keyframe's [Pose.equipment] entry (e.g. a deadlift bar's path). */
    data class Keyed(val default: Vec3) : Mount

    /** Rides on a body point (bar on the back, dumbbell in a hand). [offset] is in the anchor's frame. */
    data class Anchored(val anchor: BodyAnchor, val offset: Vec3 = Vec3.ZERO) : Mount
}

/**
 * [size] meaning per kind: BARBELL plate radius (22.5 = 20 kg bumper), DUMBBELL head radius,
 * BENCH pad height, PULLUP_BAR bar height, CABLE_STACK pulley height, MAT length.
 * [link] ties a cable handle to the stack its cable runs from (and bands, straps, ropes, landmines
 * to the equipment item at their other end).
 * [angle]: BENCH / MACHINE_SEAT back-pad angle above horizontal (0 = flat, 90 = upright, negative =
 * decline), MACHINE_SLED rail angle; other kinds ignore it.
 */
data class EquipmentItem(
    val id: String,
    val kind: EquipmentKind,
    val mount: Mount,
    val size: Float = 0f,
    val length: Float = 0f,
    val link: String? = null,
    val angle: Float = 0f,
)
