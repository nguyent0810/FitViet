package com.fitviet.app.ui.exercise

import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.seed.SeedExerciseNames
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.HrShapes
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** How long each start/end-position frame is fully visible before crossfading to the next — a slow,
 * readable loop (not a fast flicker) since these are technique reference photos, not a real GIF's
 * original frame timing. */
private const val EXERCISE_MEDIA_HOLD_MILLIS = 900L
private const val EXERCISE_MEDIA_TRANSITION_MILLIS = 350
// Total cycle length: the crossfade itself must also complete inside this delay, otherwise every
// frame after the first is only fully visible for (hold - transition) ms instead of the full hold.
private const val EXERCISE_MEDIA_CYCLE_MILLIS = EXERCISE_MEDIA_HOLD_MILLIS + EXERCISE_MEDIA_TRANSITION_MILLIS
private const val EXERCISE_THUMBNAIL_FADE_MILLIS = 180

/**
 * Real start/end-position photos for the seeded exercises — replaces the 1d media placeholder for
 * exercises we have bundled images for. Sourced from free-exercise-db (github.com/yuhonas/free-exercise-db,
 * public domain / Unlicense); see licenses/exercise-photos/UNLICENSE-free-exercise-db.txt. Exercises with
 * no entry here fall back to the placeholder box (see [ExerciseMediaBox] below). The bundled files are
 * lossy WebP (`res/drawable-nodpi/<name>.webp`, converted from the original JPEGs) — same resource
 * names, so the ids below are unaffected by the format.
 */
private val EXERCISE_PHOTOS: Map<String, List<Int>> = mapOf(
    SeedExerciseNames.BENCH_PRESS to listOf(R.drawable.barbell_bench_press_0, R.drawable.barbell_bench_press_1),
    SeedExerciseNames.SHOULDER_PRESS to listOf(R.drawable.dumbbell_shoulder_press_0, R.drawable.dumbbell_shoulder_press_1),
    SeedExerciseNames.CABLE_FLY to listOf(R.drawable.cable_crossover_0, R.drawable.cable_crossover_1),
    SeedExerciseNames.LATERAL_RAISE to listOf(R.drawable.side_lateral_raise_0, R.drawable.side_lateral_raise_1),
    // Gate 9
    SeedExerciseNames.SQUAT to listOf(R.drawable.barbell_squat_0, R.drawable.barbell_squat_1),
    SeedExerciseNames.DEADLIFT to listOf(R.drawable.barbell_deadlift_0, R.drawable.barbell_deadlift_1),
    SeedExerciseNames.LAT_PULLDOWN to listOf(R.drawable.lat_pulldown_0, R.drawable.lat_pulldown_1),
    SeedExerciseNames.BENT_OVER_ROW to listOf(R.drawable.bent_over_row_0, R.drawable.bent_over_row_1),
    SeedExerciseNames.BARBELL_CURL to listOf(R.drawable.barbell_curl_0, R.drawable.barbell_curl_1),
    SeedExerciseNames.TRICEPS_PUSHDOWN to listOf(R.drawable.triceps_pushdown_0, R.drawable.triceps_pushdown_1),
    SeedExerciseNames.LEG_PRESS to listOf(R.drawable.leg_press_0, R.drawable.leg_press_1),
    SeedExerciseNames.LUNGE to listOf(R.drawable.dumbbell_lunges_0, R.drawable.dumbbell_lunges_1),
    SeedExerciseNames.CRUNCH to listOf(R.drawable.crunches_0, R.drawable.crunches_1),
    SeedExerciseNames.PUSHUP to listOf(R.drawable.pushups_0, R.drawable.pushups_1),
    // Gate 26 — Gluteus + Forearm library expansion
    SeedExerciseNames.GLUTE_BARBELL_HIP_THRUST to listOf(R.drawable.barbell_hip_thrust_0, R.drawable.barbell_hip_thrust_1),
    SeedExerciseNames.GLUTE_BARBELL_BRIDGE to listOf(R.drawable.barbell_glute_bridge_0, R.drawable.barbell_glute_bridge_1),
    SeedExerciseNames.GLUTE_KICKBACK to listOf(R.drawable.glute_kickback_0, R.drawable.glute_kickback_1),
    SeedExerciseNames.GLUTE_SINGLE_LEG_BRIDGE to listOf(R.drawable.single_leg_glute_bridge_0, R.drawable.single_leg_glute_bridge_1),
    SeedExerciseNames.GLUTE_BUTT_LIFT to listOf(R.drawable.butt_lift_bridge_0, R.drawable.butt_lift_bridge_1),
    SeedExerciseNames.GLUTE_PHYSIOBALL_BRIDGE to listOf(R.drawable.physioball_hip_bridge_0, R.drawable.physioball_hip_bridge_1),
    SeedExerciseNames.GLUTE_CABLE_KICKBACK to listOf(R.drawable.one_legged_cable_kickback_0, R.drawable.one_legged_cable_kickback_1),
    SeedExerciseNames.GLUTE_PULL_THROUGH to listOf(R.drawable.pull_through_0, R.drawable.pull_through_1),
    SeedExerciseNames.GLUTE_STEP_UP to listOf(R.drawable.step_up_with_knee_raise_0, R.drawable.step_up_with_knee_raise_1),
    SeedExerciseNames.GLUTE_BAND_HIP_EXTENSION to listOf(R.drawable.hip_extension_with_bands_0, R.drawable.hip_extension_with_bands_1),
    SeedExerciseNames.FOREARM_CABLE_WRIST_CURL to listOf(R.drawable.cable_wrist_curl_0, R.drawable.cable_wrist_curl_1),
    SeedExerciseNames.FOREARM_BARBELL_WRIST_CURL_UP to listOf(R.drawable.palms_up_barbell_wrist_curl_0, R.drawable.palms_up_barbell_wrist_curl_1),
    SeedExerciseNames.FOREARM_BARBELL_WRIST_CURL_DOWN to listOf(R.drawable.palms_down_wrist_curl_0, R.drawable.palms_down_wrist_curl_1),
    SeedExerciseNames.FOREARM_DUMBBELL_WRIST_CURL_UP to listOf(R.drawable.seated_dumbbell_palms_up_wrist_curl_0, R.drawable.seated_dumbbell_palms_up_wrist_curl_1),
    SeedExerciseNames.FOREARM_DUMBBELL_WRIST_CURL_DOWN to listOf(R.drawable.seated_dumbbell_palms_down_wrist_curl_0, R.drawable.seated_dumbbell_palms_down_wrist_curl_1),
    SeedExerciseNames.FOREARM_WRIST_ROLLER to listOf(R.drawable.wrist_roller_0, R.drawable.wrist_roller_1),
    SeedExerciseNames.FOREARM_PLATE_PINCH to listOf(R.drawable.plate_pinch_0, R.drawable.plate_pinch_1),
    SeedExerciseNames.FOREARM_FINGER_CURLS to listOf(R.drawable.finger_curls_0, R.drawable.finger_curls_1),
    SeedExerciseNames.FOREARM_RICKSHAW_CARRY to listOf(R.drawable.rickshaw_carry_0, R.drawable.rickshaw_carry_1),
    // Gate 27 — Functional + Cardio library expansion
    SeedExerciseNames.FUNC_CLEAN_AND_JERK to listOf(R.drawable.clean_and_jerk_0, R.drawable.clean_and_jerk_1),
    SeedExerciseNames.FUNC_CLEAN to listOf(R.drawable.clean_0, R.drawable.clean_1),
    SeedExerciseNames.FUNC_SNATCH to listOf(R.drawable.snatch_0, R.drawable.snatch_1),
    SeedExerciseNames.FUNC_HANG_CLEAN to listOf(R.drawable.hang_clean_0, R.drawable.hang_clean_1),
    SeedExerciseNames.FUNC_SLED_PUSH to listOf(R.drawable.sled_push_0, R.drawable.sled_push_1),
    SeedExerciseNames.FUNC_TIRE_FLIP to listOf(R.drawable.tire_flip_0, R.drawable.tire_flip_1),
    SeedExerciseNames.FUNC_SANDBAG_LOAD to listOf(R.drawable.sandbag_load_0, R.drawable.sandbag_load_1),
    SeedExerciseNames.FUNC_ATLAS_STONES to listOf(R.drawable.atlas_stones_0, R.drawable.atlas_stones_1),
    SeedExerciseNames.FUNC_YOKE_WALK to listOf(R.drawable.yoke_walk_0, R.drawable.yoke_walk_1),
    SeedExerciseNames.FUNC_FARMERS_WALK to listOf(R.drawable.farmers_walk_0, R.drawable.farmers_walk_1),
    SeedExerciseNames.CARDIO_TREADMILL_RUN to listOf(R.drawable.treadmill_run_0, R.drawable.treadmill_run_1),
    SeedExerciseNames.CARDIO_TREADMILL_WALK to listOf(R.drawable.treadmill_walk_0, R.drawable.treadmill_walk_1),
    SeedExerciseNames.CARDIO_STATIONARY_BIKE to listOf(R.drawable.stationary_bike_0, R.drawable.stationary_bike_1),
    SeedExerciseNames.CARDIO_ELLIPTICAL to listOf(R.drawable.elliptical_trainer_0, R.drawable.elliptical_trainer_1),
    SeedExerciseNames.CARDIO_ROWING to listOf(R.drawable.rowing_stationary_0, R.drawable.rowing_stationary_1),
    SeedExerciseNames.CARDIO_ROPE_JUMPING to listOf(R.drawable.rope_jumping_0, R.drawable.rope_jumping_1),
    SeedExerciseNames.CARDIO_STAIRMASTER to listOf(R.drawable.stairmaster_0, R.drawable.stairmaster_1),
    SeedExerciseNames.CARDIO_RECUMBENT_BIKE to listOf(R.drawable.recumbent_bike_0, R.drawable.recumbent_bike_1),
    SeedExerciseNames.CARDIO_TRAIL_RUN to listOf(R.drawable.trail_running_walking_0, R.drawable.trail_running_walking_1),
    SeedExerciseNames.CARDIO_PROWLER_SPRINT to listOf(R.drawable.prowler_sprint_0, R.drawable.prowler_sprint_1),
    SeedExerciseNames.CARDIO_STEP_MILL to listOf(R.drawable.step_mill_0, R.drawable.step_mill_1),
    // Gate 28 — Stretching library expansion
    SeedExerciseNames.STRETCH_HAMSTRING to listOf(R.drawable.hamstring_stretch_0, R.drawable.hamstring_stretch_1),
    SeedExerciseNames.STRETCH_QUAD to listOf(R.drawable.quad_stretch_0, R.drawable.quad_stretch_1),
    SeedExerciseNames.STRETCH_CALF_WALL to listOf(R.drawable.calf_stretch_wall_0, R.drawable.calf_stretch_wall_1),
    SeedExerciseNames.STRETCH_STANDING_LATERAL to listOf(R.drawable.standing_lateral_stretch_0, R.drawable.standing_lateral_stretch_1),
    SeedExerciseNames.STRETCH_CHILDS_POSE to listOf(R.drawable.childs_pose_0, R.drawable.childs_pose_1),
    SeedExerciseNames.STRETCH_CAT to listOf(R.drawable.cat_stretch_0, R.drawable.cat_stretch_1),
    SeedExerciseNames.STRETCH_SHOULDER to listOf(R.drawable.shoulder_stretch_0, R.drawable.shoulder_stretch_1),
    SeedExerciseNames.STRETCH_TRICEPS to listOf(R.drawable.triceps_stretch_0, R.drawable.triceps_stretch_1),
    SeedExerciseNames.STRETCH_CHEST_FRONT_SHOULDER to listOf(R.drawable.chest_front_shoulder_stretch_0, R.drawable.chest_front_shoulder_stretch_1),
    SeedExerciseNames.STRETCH_GROIN_BACK to listOf(R.drawable.groin_back_stretch_0, R.drawable.groin_back_stretch_1),
    SeedExerciseNames.STRETCH_WORLDS_GREATEST to listOf(R.drawable.worlds_greatest_stretch_0, R.drawable.worlds_greatest_stretch_1),
    SeedExerciseNames.STRETCH_UPPER_BACK to listOf(R.drawable.upper_back_stretch_0, R.drawable.upper_back_stretch_1),
    SeedExerciseNames.STRETCH_SEATED_CALF to listOf(R.drawable.seated_calf_stretch_0, R.drawable.seated_calf_stretch_1),
    // Gate 29 — Biceps + Triceps library expansion
    SeedExerciseNames.BICEPS_DUMBBELL_CURL to listOf(R.drawable.dumbbell_bicep_curl_0, R.drawable.dumbbell_bicep_curl_1),
    SeedExerciseNames.BICEPS_HAMMER_CURL to listOf(R.drawable.hammer_curls_0, R.drawable.hammer_curls_1),
    SeedExerciseNames.BICEPS_CONCENTRATION_CURL to listOf(R.drawable.concentration_curls_0, R.drawable.concentration_curls_1),
    SeedExerciseNames.BICEPS_INCLINE_DUMBBELL_CURL to listOf(R.drawable.incline_dumbbell_curl_0, R.drawable.incline_dumbbell_curl_1),
    SeedExerciseNames.BICEPS_PREACHER_CURL to listOf(R.drawable.preacher_curl_0, R.drawable.preacher_curl_1),
    SeedExerciseNames.BICEPS_EZ_BAR_CURL to listOf(R.drawable.ez_bar_curl_0, R.drawable.ez_bar_curl_1),
    SeedExerciseNames.BICEPS_CABLE_HAMMER_CURL to listOf(R.drawable.cable_hammer_curls_0, R.drawable.cable_hammer_curls_1),
    SeedExerciseNames.BICEPS_STANDING_CABLE_CURL to listOf(R.drawable.standing_biceps_cable_curl_0, R.drawable.standing_biceps_cable_curl_1),
    SeedExerciseNames.BICEPS_MACHINE_CURL to listOf(R.drawable.machine_bicep_curl_0, R.drawable.machine_bicep_curl_1),
    SeedExerciseNames.BICEPS_ZOTTMAN_CURL to listOf(R.drawable.zottman_curl_0, R.drawable.zottman_curl_1),
    SeedExerciseNames.BICEPS_CLOSE_GRIP_EZ_CURL to listOf(R.drawable.close_grip_ez_bar_curl_0, R.drawable.close_grip_ez_bar_curl_1),
    SeedExerciseNames.BICEPS_REVERSE_BARBELL_CURL to listOf(R.drawable.reverse_barbell_curl_0, R.drawable.reverse_barbell_curl_1),
    SeedExerciseNames.TRICEPS_ROPE_PUSHDOWN to listOf(R.drawable.triceps_rope_pushdown_0, R.drawable.triceps_rope_pushdown_1),
    SeedExerciseNames.TRICEPS_CLOSE_GRIP_BENCH_PRESS to listOf(R.drawable.close_grip_barbell_bench_press_0, R.drawable.close_grip_barbell_bench_press_1),
    SeedExerciseNames.TRICEPS_SKULLCRUSHER to listOf(R.drawable.ez_bar_skullcrusher_0, R.drawable.ez_bar_skullcrusher_1),
    SeedExerciseNames.TRICEPS_OVERHEAD_ROPE_EXTENSION to listOf(R.drawable.triceps_overhead_rope_extension_0, R.drawable.triceps_overhead_rope_extension_1),
    SeedExerciseNames.TRICEPS_BENCH_DIPS to listOf(R.drawable.bench_dips_0, R.drawable.bench_dips_1),
    SeedExerciseNames.TRICEPS_DIPS to listOf(R.drawable.dips_triceps_version_0, R.drawable.dips_triceps_version_1),
    SeedExerciseNames.TRICEPS_STANDING_DUMBBELL_EXTENSION to listOf(R.drawable.standing_dumbbell_triceps_extension_0, R.drawable.standing_dumbbell_triceps_extension_1),
    SeedExerciseNames.TRICEPS_DUMBBELL_KICKBACK to listOf(R.drawable.tricep_dumbbell_kickback_0, R.drawable.tricep_dumbbell_kickback_1),
    SeedExerciseNames.TRICEPS_LYING_DUMBBELL_EXTENSION to listOf(R.drawable.lying_dumbbell_tricep_extension_0, R.drawable.lying_dumbbell_tricep_extension_1),
    SeedExerciseNames.TRICEPS_CLOSE_GRIP_DUMBBELL_PRESS to listOf(R.drawable.close_grip_dumbbell_press_0, R.drawable.close_grip_dumbbell_press_1),
    SeedExerciseNames.TRICEPS_MACHINE_EXTENSION to listOf(R.drawable.machine_triceps_extension_0, R.drawable.machine_triceps_extension_1),
    SeedExerciseNames.TRICEPS_DIP_MACHINE to listOf(R.drawable.dip_machine_0, R.drawable.dip_machine_1),
    // Gate 30 — Deltoids library expansion
    SeedExerciseNames.DELT_BARBELL_SHOULDER_PRESS to listOf(R.drawable.barbell_shoulder_press_0, R.drawable.barbell_shoulder_press_1),
    SeedExerciseNames.DELT_STANDING_MILITARY_PRESS to listOf(R.drawable.standing_military_press_0, R.drawable.standing_military_press_1),
    SeedExerciseNames.DELT_ARNOLD_PRESS to listOf(R.drawable.arnold_dumbbell_press_0, R.drawable.arnold_dumbbell_press_1),
    SeedExerciseNames.DELT_SEATED_MILITARY_PRESS to listOf(R.drawable.seated_barbell_military_press_0, R.drawable.seated_barbell_military_press_1),
    SeedExerciseNames.DELT_FRONT_DUMBBELL_RAISE to listOf(R.drawable.front_dumbbell_raise_0, R.drawable.front_dumbbell_raise_1),
    SeedExerciseNames.DELT_REVERSE_FLYES to listOf(R.drawable.reverse_flyes_0, R.drawable.reverse_flyes_1),
    SeedExerciseNames.DELT_CABLE_REAR_FLY to listOf(R.drawable.cable_rear_delt_fly_0, R.drawable.cable_rear_delt_fly_1),
    SeedExerciseNames.DELT_FACE_PULL to listOf(R.drawable.face_pull_0, R.drawable.face_pull_1),
    SeedExerciseNames.DELT_UPRIGHT_ROW to listOf(R.drawable.upright_barbell_row_0, R.drawable.upright_barbell_row_1),
    SeedExerciseNames.DELT_CABLE_SHOULDER_PRESS to listOf(R.drawable.cable_shoulder_press_0, R.drawable.cable_shoulder_press_1),
    SeedExerciseNames.DELT_FRONT_CABLE_RAISE to listOf(R.drawable.front_cable_raise_0, R.drawable.front_cable_raise_1),
    SeedExerciseNames.DELT_SEATED_LATERAL_RAISE to listOf(R.drawable.seated_side_lateral_raise_0, R.drawable.seated_side_lateral_raise_1),
    SeedExerciseNames.DELT_PUSH_PRESS to listOf(R.drawable.push_press_0, R.drawable.push_press_1),
    // Gate 31 — Abs library expansion
    SeedExerciseNames.ABS_SITUP to listOf(R.drawable.situp_0, R.drawable.situp_1),
    SeedExerciseNames.ABS_REVERSE_CRUNCH to listOf(R.drawable.reverse_crunch_0, R.drawable.reverse_crunch_1),
    SeedExerciseNames.ABS_CABLE_CRUNCH to listOf(R.drawable.cable_crunch_0, R.drawable.cable_crunch_1),
    SeedExerciseNames.ABS_PLANK to listOf(R.drawable.plank_0, R.drawable.plank_1),
    SeedExerciseNames.ABS_SIDE_BRIDGE to listOf(R.drawable.side_bridge_0, R.drawable.side_bridge_1),
    SeedExerciseNames.ABS_RUSSIAN_TWIST to listOf(R.drawable.russian_twist_0, R.drawable.russian_twist_1),
    SeedExerciseNames.ABS_AIR_BIKE to listOf(R.drawable.air_bike_0, R.drawable.air_bike_1),
    SeedExerciseNames.ABS_HANGING_LEG_RAISE to listOf(R.drawable.hanging_leg_raise_0, R.drawable.hanging_leg_raise_1),
    SeedExerciseNames.ABS_AB_ROLLER to listOf(R.drawable.ab_roller_0, R.drawable.ab_roller_1),
    SeedExerciseNames.ABS_CRUNCH_MACHINE to listOf(R.drawable.ab_crunch_machine_0, R.drawable.ab_crunch_machine_1),
    SeedExerciseNames.ABS_DECLINE_CRUNCH to listOf(R.drawable.decline_crunch_0, R.drawable.decline_crunch_1),
    SeedExerciseNames.ABS_DEAD_BUG to listOf(R.drawable.dead_bug_0, R.drawable.dead_bug_1),
    // Gate 32 — Chest library expansion
    SeedExerciseNames.CHEST_INCLINE_BARBELL_BENCH_PRESS to listOf(R.drawable.incline_barbell_bench_press_0, R.drawable.incline_barbell_bench_press_1),
    SeedExerciseNames.CHEST_DECLINE_BARBELL_BENCH_PRESS to listOf(R.drawable.decline_barbell_bench_press_0, R.drawable.decline_barbell_bench_press_1),
    SeedExerciseNames.CHEST_DUMBBELL_BENCH_PRESS to listOf(R.drawable.dumbbell_bench_press_0, R.drawable.dumbbell_bench_press_1),
    SeedExerciseNames.CHEST_INCLINE_DUMBBELL_PRESS to listOf(R.drawable.incline_dumbbell_press_0, R.drawable.incline_dumbbell_press_1),
    SeedExerciseNames.CHEST_DECLINE_DUMBBELL_PRESS to listOf(R.drawable.decline_dumbbell_bench_press_0, R.drawable.decline_dumbbell_bench_press_1),
    SeedExerciseNames.CHEST_DUMBBELL_FLYES to listOf(R.drawable.dumbbell_flyes_0, R.drawable.dumbbell_flyes_1),
    SeedExerciseNames.CHEST_INCLINE_DUMBBELL_FLYES to listOf(R.drawable.incline_dumbbell_flyes_0, R.drawable.incline_dumbbell_flyes_1),
    SeedExerciseNames.CHEST_MACHINE_BENCH_PRESS to listOf(R.drawable.machine_bench_press_0, R.drawable.machine_bench_press_1),
    SeedExerciseNames.CHEST_BUTTERFLY to listOf(R.drawable.butterfly_0, R.drawable.butterfly_1),
    SeedExerciseNames.CHEST_DIPS to listOf(R.drawable.dips_chest_version_0, R.drawable.dips_chest_version_1),
    SeedExerciseNames.CHEST_PUSHUP_WIDE to listOf(R.drawable.pushup_wide_0, R.drawable.pushup_wide_1),
    SeedExerciseNames.CHEST_INCLINE_PUSHUP to listOf(R.drawable.incline_pushup_0, R.drawable.incline_pushup_1),
    SeedExerciseNames.CHEST_FLAT_CABLE_FLYES to listOf(R.drawable.flat_bench_cable_flyes_0, R.drawable.flat_bench_cable_flyes_1),
    // Gate 33 — Back library expansion
    SeedExerciseNames.BACK_PULLUPS to listOf(R.drawable.pullups_0, R.drawable.pullups_1),
    SeedExerciseNames.BACK_CHINUP to listOf(R.drawable.chinup_0, R.drawable.chinup_1),
    SeedExerciseNames.BACK_ONE_ARM_DUMBBELL_ROW to listOf(R.drawable.one_arm_dumbbell_row_0, R.drawable.one_arm_dumbbell_row_1),
    SeedExerciseNames.BACK_SEATED_CABLE_ROW to listOf(R.drawable.seated_cable_rows_0, R.drawable.seated_cable_rows_1),
    SeedExerciseNames.BACK_T_BAR_ROW to listOf(R.drawable.t_bar_row_0, R.drawable.t_bar_row_1),
    SeedExerciseNames.BACK_CLOSE_GRIP_LAT_PULLDOWN to listOf(R.drawable.close_grip_front_lat_pulldown_0, R.drawable.close_grip_front_lat_pulldown_1),
    SeedExerciseNames.BACK_ONE_ARM_LAT_PULLDOWN to listOf(R.drawable.one_arm_lat_pulldown_0, R.drawable.one_arm_lat_pulldown_1),
    SeedExerciseNames.BACK_BARBELL_SHRUG to listOf(R.drawable.barbell_shrug_0, R.drawable.barbell_shrug_1),
    SeedExerciseNames.BACK_DUMBBELL_SHRUG to listOf(R.drawable.dumbbell_shrug_0, R.drawable.dumbbell_shrug_1),
    SeedExerciseNames.BACK_HYPEREXTENSION to listOf(R.drawable.hyperextensions_0, R.drawable.hyperextensions_1),
    SeedExerciseNames.BACK_RACK_PULLS to listOf(R.drawable.rack_pulls_0, R.drawable.rack_pulls_1),
    SeedExerciseNames.BACK_INVERTED_ROW to listOf(R.drawable.inverted_row_0, R.drawable.inverted_row_1),
    SeedExerciseNames.BACK_BENT_OVER_ONE_ARM_ROW to listOf(R.drawable.bent_over_one_arm_row_0, R.drawable.bent_over_one_arm_row_1),
    // Gate 34 — Legs library expansion (final gate)
    SeedExerciseNames.LEGS_FRONT_SQUAT to listOf(R.drawable.front_squat_0, R.drawable.front_squat_1),
    SeedExerciseNames.LEGS_GOBLET_SQUAT to listOf(R.drawable.goblet_squat_0, R.drawable.goblet_squat_1),
    SeedExerciseNames.LEGS_BARBELL_LUNGE to listOf(R.drawable.barbell_lunge_0, R.drawable.barbell_lunge_1),
    SeedExerciseNames.LEGS_LEG_EXTENSIONS to listOf(R.drawable.leg_extensions_0, R.drawable.leg_extensions_1),
    SeedExerciseNames.LEGS_LYING_LEG_CURL to listOf(R.drawable.lying_leg_curls_0, R.drawable.lying_leg_curls_1),
    SeedExerciseNames.LEGS_SEATED_LEG_CURL to listOf(R.drawable.seated_leg_curl_0, R.drawable.seated_leg_curl_1),
    SeedExerciseNames.LEGS_ROMANIAN_DEADLIFT to listOf(R.drawable.romanian_deadlift_0, R.drawable.romanian_deadlift_1),
    SeedExerciseNames.LEGS_SUMO_DEADLIFT to listOf(R.drawable.sumo_deadlift_0, R.drawable.sumo_deadlift_1),
    SeedExerciseNames.LEGS_GLUTE_HAM_RAISE to listOf(R.drawable.glute_ham_raise_0, R.drawable.glute_ham_raise_1),
    SeedExerciseNames.LEGS_STANDING_CALF_RAISE to listOf(R.drawable.standing_calf_raises_0, R.drawable.standing_calf_raises_1),
    SeedExerciseNames.LEGS_SEATED_CALF_RAISE to listOf(R.drawable.seated_calf_raise_0, R.drawable.seated_calf_raise_1),
    SeedExerciseNames.LEGS_THIGH_ABDUCTOR to listOf(R.drawable.thigh_abductor_0, R.drawable.thigh_abductor_1),
    SeedExerciseNames.LEGS_THIGH_ADDUCTOR to listOf(R.drawable.thigh_adductor_0, R.drawable.thigh_adductor_1),
)

fun exercisePhotosFor(nameVi: String): List<Int> = EXERCISE_PHOTOS[nameVi].orEmpty()

/** Cache key: the same photo decoded at two different [sampleSize]s (full-width media box vs. a list
 * thumbnail) is two different bitmaps. */
private data class ExercisePhotoKey(val resId: Int, val sampleSize: Int)

/**
 * Process-wide decoder + memory cache for the bundled exercise photos.
 *
 * `painterResource` decodes a bitmap synchronously, on the main thread, at the file's full
 * resolution, the first time each composable using it enters composition — a seven-exercise day used
 * to cost fourteen ~850x567 decodes on the UI thread before its first frame. This decodes on
 * [Dispatchers.IO] instead, downsampled ([BitmapFactory.Options.inSampleSize]) to what the requesting
 * composable can actually show, and keeps the results in an [LruCache] bounded by bitmap bytes so
 * scrolling back to an item (or re-opening a screen) is a synchronous cache hit with no placeholder.
 */
private object ExercisePhotoStore {
    private const val MIN_CACHE_BYTES = 4L * 1024 * 1024
    private const val MAX_CACHE_BYTES = 48L * 1024 * 1024

    /** 1/8 of the app's heap limit, clamped — the cache is an optimisation, never a reason to OOM. */
    private val cacheBytes: Int = (Runtime.getRuntime().maxMemory() / 8).coerceIn(MIN_CACHE_BYTES, MAX_CACHE_BYTES).toInt()

    private val cache = object : LruCache<ExercisePhotoKey, ImageBitmap>(cacheBytes) {
        override fun sizeOf(key: ExercisePhotoKey, value: ImageBitmap): Int = value.asAndroidBitmap().byteCount
    }

    /** Source pixel size per resource id — tiny, never evicted. Knowing it is what lets [peek] work
     * out the cache key without touching the file again. */
    private val sourceSizes = ConcurrentHashMap<Int, IntSize>()

    /** At most two decodes in flight: enough to use a second core, not enough for a screenful of
     * cards to starve the UI thread of CPU while it is trying to draw the first frame. */
    private val decodeGate = Semaphore(permits = 2)

    @Volatile private var trimCallbacksRegistered = false

    /** Synchronous cache lookup — non-null only when this exact photo/size was decoded before. */
    fun peek(resId: Int, target: IntSize, lenient: Boolean): ImageBitmap? {
        if (target.width <= 0 || target.height <= 0) return null
        val source = sourceSizes[resId] ?: return null
        return cache.get(ExercisePhotoKey(resId, sampleSizeFor(source, target, lenient)))
    }

    /** Decodes [resId] for a [target]-pixel slot off the main thread (or returns the cached bitmap).
     * Null when the resource can't be decoded — callers keep showing their placeholder. */
    suspend fun load(context: Context, resId: Int, target: IntSize, lenient: Boolean): ImageBitmap? {
        if (target.width <= 0 || target.height <= 0) return null
        peek(resId, target, lenient)?.let { return it }
        registerTrimCallbacks(context)
        val resources = context.resources
        return decodeGate.withPermit {
            withContext(Dispatchers.IO) {
                val source = sourceSizes[resId] ?: readSourceSize(resources, resId)?.also { sourceSizes[resId] = it }
                    ?: return@withContext null
                val key = ExercisePhotoKey(resId, sampleSizeFor(source, target, lenient))
                // Re-check: another composable may have decoded the same key while this one waited.
                cache.get(key) ?: decode(resources, key)?.also { cache.put(key, it) }
            }
        }
    }

    private fun readSourceSize(resources: Resources, resId: Int): IntSize? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(resources, resId, options)
        return if (options.outWidth > 0 && options.outHeight > 0) IntSize(options.outWidth, options.outHeight) else null
    }

    private fun decode(resources: Resources, key: ExercisePhotoKey): ImageBitmap? {
        val options = BitmapFactory.Options().apply {
            inSampleSize = key.sampleSize
            // drawable-nodpi is never density-scaled anyway; stated explicitly so the decoded size is
            // always exactly source / sampleSize, which is what the cache's byte accounting assumes.
            inScaled = false
        }
        return try {
            BitmapFactory.decodeResource(resources, key.resId, options)?.let { bitmap ->
                // Starts the GPU texture upload now (on the render thread) instead of during the first
                // frame that draws it.
                bitmap.prepareToDraw()
                bitmap.asImageBitmap()
            }
        } catch (e: OutOfMemoryError) {
            cache.evictAll()
            null
        }
    }

    /**
     * Largest power-of-two sample size whose decoded bitmap still covers [target] in both dimensions —
     * the condition for [ContentScale.Crop] to never have to scale the bitmap *up*. [lenient] (list
     * thumbnails) accepts a decode up to ~30% smaller than the slot: at 56dp that upscale is
     * invisible, and it is usually the difference between a 1/2 and a 1/4 decode (4x fewer bytes).
     */
    private fun sampleSizeFor(source: IntSize, target: IntSize, lenient: Boolean): Int {
        val tolerance = if (lenient) 0.7f else 1f
        val minWidth = target.width * tolerance
        val minHeight = target.height * tolerance
        var sampleSize = 1
        while (source.width / (sampleSize * 2) >= minWidth && source.height / (sampleSize * 2) >= minHeight) {
            sampleSize *= 2
        }
        return sampleSize
    }

    /** Drops cached bitmaps when the system asks for memory back. Bitmaps still on screen stay alive
     * through their composables' own references — eviction never recycles anything. */
    private fun registerTrimCallbacks(context: Context) {
        if (trimCallbacksRegistered) return
        synchronized(this) {
            if (trimCallbacksRegistered) return
            context.applicationContext.registerComponentCallbacks(object : ComponentCallbacks2 {
                override fun onTrimMemory(level: Int) {
                    when {
                        level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> cache.evictAll()
                        level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> cache.trimToSize(cacheBytes / 2)
                    }
                }

                override fun onConfigurationChanged(newConfig: Configuration) = Unit

                @Deprecated("Deprecated in Java")
                override fun onLowMemory() = cache.evictAll()
            })
            trimCallbacksRegistered = true
        }
    }
}

/**
 * The decoded frames for [photos] at [target] pixels, in order — `null` entries are frames still
 * loading (or undecodable). Frames already in [ExercisePhotoStore]'s cache are returned on the very
 * first composition, so a lazy-list item scrolling back into view doesn't flash its placeholder; the
 * rest are decoded one after another, first frame first.
 */
@Composable
private fun rememberExercisePhotoFrames(photos: List<Int>, target: IntSize, lenient: Boolean): List<ImageBitmap?> {
    val context = LocalContext.current
    var frames by remember(photos, target, lenient) {
        mutableStateOf(photos.map { ExercisePhotoStore.peek(it, target, lenient) })
    }
    LaunchedEffect(photos, target, lenient) {
        photos.forEachIndexed { index, resId ->
            if (frames[index] == null) {
                val bitmap = ExercisePhotoStore.load(context, resId, target, lenient)
                if (bitmap != null) frames = frames.toMutableList().also { it[index] = bitmap }
            }
        }
    }
    return frames
}

/**
 * Real start/end-position photos when [exercisePhotosFor] has an entry for this exercise, otherwise
 * the original filename-placeholder box. Shared between the 1d detail screen and the in-workout
 * logging screen (1e) — both show the same exercise media, just at a different [height].
 *
 * With 2+ photos, crossfades through them in a loop (start position -> end position -> repeat) to
 * approximate an animated technique GIF — the actual source (free-exercise-db) only ships static
 * stills, no motion asset, so this is assembled client-side from what's already bundled rather than
 * needing any new download or a different, more restrictively-licensed source.
 *
 * Performance notes:
 *  - Photos are decoded off the main thread, downsampled to this box's measured pixel size, and cached
 *    (see [ExercisePhotoStore]); [HrColors.SurfaceAccent] shows until the first frame is ready, then
 *    it fades in.
 *  - The box's size comes from [onSizeChanged], deliberately not `BoxWithConstraints`: this composable
 *    is placed under `IntrinsicSize` parents (the workout preview's superset card), and
 *    `BoxWithConstraints` is a subcomposition layout, which throws on intrinsic measurement.
 *  - The frame loop only runs while the hosting screen is RESUMED (a screen left on the back stack, or
 *    the app in the background, stops ticking), only once every frame is decoded, and not at all when
 *    the user has turned animations off — then the start-position frame is simply shown still.
 */
@Composable
fun ExerciseMediaBox(exercise: ExerciseEntity, modifier: Modifier = Modifier, height: Dp = 200.dp) {
    val photos = exercisePhotosFor(exercise.nameVi)
    if (photos.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(HrShapes.CardRegular)
                .background(HrColors.SurfaceAccent)
                .border(1.dp, HrColors.Border, HrShapes.CardRegular),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "gif: ${exercise.gifAsset}", fontFamily = HrBody, fontSize = 13.sp, color = HrColors.TextFaint)
        }
    } else {
        var boxSize by remember { mutableStateOf(IntSize.Zero) }
        val frames = rememberExercisePhotoFrames(photos = photos, target = boxSize, lenient = false)
        val reducedMotion = rememberReducedMotion()
        val animate = !reducedMotion && frames.size >= 2 && frames.all { it != null }

        var frameIndex by remember(exercise.nameVi) { mutableIntStateOf(0) }
        val lifecycleOwner = LocalLifecycleOwner.current
        LaunchedEffect(exercise.nameVi, animate, lifecycleOwner) {
            if (!animate) {
                frameIndex = 0
                return@LaunchedEffect
            }
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(EXERCISE_MEDIA_CYCLE_MILLIS)
                    frameIndex = (frameIndex + 1) % photos.size
                }
            }
        }

        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(HrShapes.CardRegular)
                .background(HrColors.SurfaceAccent)
                .border(1.dp, HrColors.Border, HrShapes.CardRegular)
                .onSizeChanged { boxSize = it },
        ) {
            // Composed only once the box has been measured, so the Crossfade's *initial* state is
            // whatever the cache already holds for this size: a cached frame is simply there from the
            // start, and only a fresh decode (null -> frame) gets the fade-in. After that, frame ->
            // frame is the technique loop.
            if (boxSize != IntSize.Zero) {
                val shownFrame = frames.getOrNull(frameIndex) ?: frames.firstOrNull()
                Crossfade(targetState = shownFrame, animationSpec = tween(EXERCISE_MEDIA_TRANSITION_MILLIS), label = "exerciseMediaFrame") { frame ->
                    if (frame != null) {
                        Image(
                            bitmap = frame,
                            contentDescription = exercise.nameVi,
                            contentScale = ContentScale.Crop,
                            // The source photos (~850x567, a wide landscape framing) are almost always
                            // wider-cropped than the box they're shown in, so Crop trims height. Default
                            // Center alignment splits that trim evenly top+bottom, which cuts into the
                            // subject's head/the top of the equipment — anchoring to the top instead
                            // keeps that intact and trims only from the bottom (floor space), which
                            // loses less.
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

/**
 * A small static photo of [exercise] for list rows — the start-position frame only, decoded at roughly
 * thumbnail resolution (a fraction of the memory of [ExerciseMediaBox]'s frames) and never animated,
 * so a long lazy list of these costs nothing while idle. Exercises without a bundled photo get a
 * tinted box carrying the name's first letter instead, so every row keeps the same leading width.
 * Decorative: the row it sits in already names the exercise, so it has no content description.
 */
@Composable
fun ExerciseThumbnail(exercise: ExerciseEntity, modifier: Modifier = Modifier, size: Dp = 56.dp) {
    val photos = remember(exercise.nameVi) { exercisePhotosFor(exercise.nameVi).take(1) }
    Box(
        modifier = modifier
            .size(size)
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceAccent)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall),
        contentAlignment = Alignment.Center,
    ) {
        if (photos.isEmpty()) {
            Text(
                text = exercise.nameVi.trim().take(1).uppercase(),
                fontFamily = HrDisplay,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = HrColors.TextFaint,
            )
        } else {
            val sizePx = with(LocalDensity.current) { size.roundToPx() }
            val frame = rememberExercisePhotoFrames(photos = photos, target = IntSize(sizePx, sizePx), lenient = true).firstOrNull()
            // First target value is also the initial value, so a cached thumbnail starts fully opaque
            // (no fade while flinging through a list) and only a fresh decode fades in.
            val alpha by animateFloatAsState(
                targetValue = if (frame != null) 1f else 0f,
                animationSpec = tween(EXERCISE_THUMBNAIL_FADE_MILLIS),
                label = "exerciseThumbnailAlpha",
            )
            if (frame != null) {
                Image(
                    bitmap = frame,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    alpha = alpha,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
