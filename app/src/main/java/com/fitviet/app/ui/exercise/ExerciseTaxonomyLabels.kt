package com.fitviet.app.ui.exercise

import androidx.annotation.StringRes
import com.fitviet.app.R
import com.fitviet.app.domain.EquipmentType
import com.fitviet.app.domain.MovementPattern

/** R2 — display label of a movement pattern (filter chip). */
@StringRes
fun MovementPattern.labelRes(): Int = when (this) {
    MovementPattern.SQUAT -> R.string.r2lib_pattern_squat
    MovementPattern.HINGE -> R.string.r2lib_pattern_hinge
    MovementPattern.LUNGE -> R.string.r2lib_pattern_lunge
    MovementPattern.HORIZONTAL_PUSH -> R.string.r2lib_pattern_horizontal_push
    MovementPattern.VERTICAL_PUSH -> R.string.r2lib_pattern_vertical_push
    MovementPattern.HORIZONTAL_PULL -> R.string.r2lib_pattern_horizontal_pull
    MovementPattern.VERTICAL_PULL -> R.string.r2lib_pattern_vertical_pull
    MovementPattern.CARRY -> R.string.r2lib_pattern_carry
    MovementPattern.CORE_ANTI_EXTENSION -> R.string.r2lib_pattern_core_anti_extension
    MovementPattern.CORE_ANTI_ROTATION -> R.string.r2lib_pattern_core_anti_rotation
    MovementPattern.CORE_LATERAL -> R.string.r2lib_pattern_core_lateral
    MovementPattern.CORE_FLEXION -> R.string.r2lib_pattern_core_flexion
    MovementPattern.CORE_ROTATION -> R.string.r2lib_pattern_core_rotation
    MovementPattern.ARM_CURL -> R.string.r2lib_pattern_arm_curl
    MovementPattern.ARM_EXTENSION -> R.string.r2lib_pattern_arm_extension
    MovementPattern.GRIP -> R.string.r2lib_pattern_grip
    MovementPattern.CHEST_FLY -> R.string.r2lib_pattern_chest_fly
    MovementPattern.SHOULDER_ISOLATION -> R.string.r2lib_pattern_shoulder_isolation
    MovementPattern.LEG_ISOLATION -> R.string.r2lib_pattern_leg_isolation
    MovementPattern.CALF -> R.string.r2lib_pattern_calf
    MovementPattern.PLYOMETRIC -> R.string.r2lib_pattern_plyometric
    MovementPattern.OLYMPIC -> R.string.r2lib_pattern_olympic
    MovementPattern.CARDIO -> R.string.r2lib_pattern_cardio
    MovementPattern.MOBILITY -> R.string.r2lib_pattern_mobility
}

/** R2 — display label of a concrete piece of equipment (filter chip). */
@StringRes
fun EquipmentType.labelRes(): Int = when (this) {
    EquipmentType.BODYWEIGHT -> R.string.r2lib_equipment_bodyweight
    EquipmentType.BARBELL -> R.string.r2lib_equipment_barbell
    EquipmentType.EZ_BAR -> R.string.r2lib_equipment_ez_bar
    EquipmentType.TRAP_BAR -> R.string.r2lib_equipment_trap_bar
    EquipmentType.DUMBBELL -> R.string.r2lib_equipment_dumbbell
    EquipmentType.KETTLEBELL -> R.string.r2lib_equipment_kettlebell
    EquipmentType.PLATE -> R.string.r2lib_equipment_plate
    EquipmentType.CABLE -> R.string.r2lib_equipment_cable
    EquipmentType.MACHINE -> R.string.r2lib_equipment_machine
    EquipmentType.SMITH_MACHINE -> R.string.r2lib_equipment_smith_machine
    EquipmentType.BAND -> R.string.r2lib_equipment_band
    EquipmentType.MEDICINE_BALL -> R.string.r2lib_equipment_medicine_ball
    EquipmentType.STABILITY_BALL -> R.string.r2lib_equipment_stability_ball
    EquipmentType.BOSU_BALL -> R.string.r2lib_equipment_bosu_ball
    EquipmentType.FOAM_ROLLER -> R.string.r2lib_equipment_foam_roller
    EquipmentType.BENCH -> R.string.r2lib_equipment_bench
    EquipmentType.BOX -> R.string.r2lib_equipment_box
    EquipmentType.RACK -> R.string.r2lib_equipment_rack
    EquipmentType.PULL_UP_BAR -> R.string.r2lib_equipment_pull_up_bar
    EquipmentType.DIP_BARS -> R.string.r2lib_equipment_dip_bars
    EquipmentType.RINGS -> R.string.r2lib_equipment_rings
    EquipmentType.SUSPENSION -> R.string.r2lib_equipment_suspension
    EquipmentType.LANDMINE -> R.string.r2lib_equipment_landmine
    EquipmentType.SLED -> R.string.r2lib_equipment_sled
    EquipmentType.BATTLE_ROPE -> R.string.r2lib_equipment_battle_rope
    EquipmentType.CLIMBING_ROPE -> R.string.r2lib_equipment_climbing_rope
    EquipmentType.JUMP_ROPE -> R.string.r2lib_equipment_jump_rope
    EquipmentType.AB_WHEEL -> R.string.r2lib_equipment_ab_wheel
    EquipmentType.TREADMILL -> R.string.r2lib_equipment_treadmill
    EquipmentType.STATIONARY_BIKE -> R.string.r2lib_equipment_stationary_bike
    EquipmentType.ROWER -> R.string.r2lib_equipment_rower
    EquipmentType.ELLIPTICAL -> R.string.r2lib_equipment_elliptical
    EquipmentType.STAIR_CLIMBER -> R.string.r2lib_equipment_stair_climber
    EquipmentType.SANDBAG -> R.string.r2lib_equipment_sandbag
    EquipmentType.STRONGMAN_IMPLEMENT -> R.string.r2lib_equipment_strongman_implement
    EquipmentType.STRAP -> R.string.r2lib_equipment_strap
    EquipmentType.STICK -> R.string.r2lib_equipment_stick
    EquipmentType.HYPER_BENCH -> R.string.r2lib_equipment_hyper_bench
    EquipmentType.GHD -> R.string.r2lib_equipment_ghd
    EquipmentType.WRIST_ROLLER -> R.string.r2lib_equipment_wrist_roller
    EquipmentType.WEIGHT_BELT -> R.string.r2lib_equipment_weight_belt
    EquipmentType.CHAINS -> R.string.r2lib_equipment_chains
    EquipmentType.LOW_BAR -> R.string.r2lib_equipment_low_bar
}
