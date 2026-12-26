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
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.res.stringResource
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
 * Start/end-position drawings for the seeded exercises that have a properly licensed image. All of them are
 * Everkinetic line drawings (CC BY-SA 3.0 via wger.de, or CC BY-SA 4.0 from github.com/everkinetic/data),
 * cropped, scaled onto a white 800x533 canvas and converted to WebP (`res/drawable-nodpi/`). Per-file author,
 * licence, source and changes are in `assets/credits/exercise_media.json`, shown on the credits screen; the
 * mapping and the reasons for every unmapped exercise are in docs/audit/2026-12-26-exercise-media-mapping.md.
 * Exercises with no entry here show the no-photo placeholder (see [ExerciseMediaBox] / [ExerciseThumbnail]).
 * Never add images without a matching credits entry: ExerciseMediaCreditsTest checks the two stay in sync.
 */
private val EXERCISE_PHOTOS: Map<String, List<Int>> = mapOf(
    SeedExerciseNames.BENCH_PRESS to listOf(R.drawable.wger_68, R.drawable.wger_70),
    SeedExerciseNames.SHOULDER_PRESS to listOf(R.drawable.wger_173, R.drawable.wger_174),
    SeedExerciseNames.CABLE_FLY to listOf(R.drawable.wger_128, R.drawable.wger_127),
    SeedExerciseNames.LATERAL_RAISE to listOf(R.drawable.wger_178, R.drawable.wger_177),
    SeedExerciseNames.SQUAT to listOf(R.drawable.ek_0122_relaxation, R.drawable.ek_0122_tension),
    SeedExerciseNames.DEADLIFT to listOf(R.drawable.ek_0099_relaxation, R.drawable.ek_0099_tension),
    SeedExerciseNames.BENT_OVER_ROW to listOf(R.drawable.wger_84, R.drawable.wger_90),
    SeedExerciseNames.BARBELL_CURL to listOf(R.drawable.wger_27, R.drawable.wger_28),
    SeedExerciseNames.TRICEPS_PUSHDOWN to listOf(R.drawable.ek_0205_relaxation, R.drawable.ek_0205_tension),
    SeedExerciseNames.LEG_PRESS to listOf(R.drawable.ek_0127_relaxation, R.drawable.ek_0127_tension),
    SeedExerciseNames.LUNGE to listOf(R.drawable.ek_0115_relaxation, R.drawable.ek_0115_tension),
    SeedExerciseNames.CRUNCH to listOf(R.drawable.wger_3, R.drawable.wger_4),
    SeedExerciseNames.PUSHUP to listOf(R.drawable.ek_0077_relaxation, R.drawable.ek_0077_tension),
    SeedExerciseNames.GLUTE_BARBELL_BRIDGE to listOf(R.drawable.ek_0109_relaxation, R.drawable.ek_0109_tension),
    SeedExerciseNames.GLUTE_SINGLE_LEG_BRIDGE to listOf(R.drawable.ek_0109_relaxation, R.drawable.ek_0109_tension),
    SeedExerciseNames.GLUTE_BUTT_LIFT to listOf(R.drawable.ek_0109_relaxation, R.drawable.ek_0109_tension),
    SeedExerciseNames.GLUTE_CABLE_KICKBACK to listOf(R.drawable.ek_0112_relaxation, R.drawable.ek_0112_tension),
    SeedExerciseNames.GLUTE_STEP_UP to listOf(R.drawable.ek_0137_relaxation, R.drawable.ek_0137_tension),
    SeedExerciseNames.BICEPS_DUMBBELL_CURL to listOf(R.drawable.wger_23, R.drawable.wger_24),
    SeedExerciseNames.BICEPS_HAMMER_CURL to listOf(R.drawable.wger_47, R.drawable.wger_48),
    SeedExerciseNames.BICEPS_CONCENTRATION_CURL to listOf(R.drawable.ek_0220_relaxation, R.drawable.ek_0220_tension),
    SeedExerciseNames.BICEPS_INCLINE_DUMBBELL_CURL to listOf(R.drawable.ek_0214_relaxation, R.drawable.ek_0214_tension),
    SeedExerciseNames.BICEPS_PREACHER_CURL to listOf(R.drawable.wger_93, R.drawable.wger_94),
    SeedExerciseNames.BICEPS_EZ_BAR_CURL to listOf(R.drawable.ek_0226_relaxation, R.drawable.ek_0226_tension),
    SeedExerciseNames.BICEPS_CABLE_HAMMER_CURL to listOf(R.drawable.wger_51, R.drawable.wger_52),
    SeedExerciseNames.BICEPS_STANDING_CABLE_CURL to listOf(R.drawable.wger_19, R.drawable.wger_20),
    SeedExerciseNames.BICEPS_MACHINE_CURL to listOf(R.drawable.ek_0253_relaxation, R.drawable.ek_0253_tension),
    SeedExerciseNames.BICEPS_ZOTTMAN_CURL to listOf(R.drawable.ek_0251_relaxation, R.drawable.ek_0251_tension),
    SeedExerciseNames.BICEPS_CLOSE_GRIP_EZ_CURL to listOf(R.drawable.ek_0218_relaxation, R.drawable.ek_0218_tension),
    SeedExerciseNames.BICEPS_REVERSE_BARBELL_CURL to listOf(R.drawable.ek_0257_relaxation, R.drawable.ek_0257_tension),
    SeedExerciseNames.TRICEPS_ROPE_PUSHDOWN to listOf(R.drawable.ek_0206_relaxation, R.drawable.ek_0206_tension),
    SeedExerciseNames.TRICEPS_CLOSE_GRIP_BENCH_PRESS to listOf(R.drawable.wger_15, R.drawable.wger_16),
    SeedExerciseNames.TRICEPS_SKULLCRUSHER to listOf(R.drawable.wger_60, R.drawable.wger_61),
    SeedExerciseNames.TRICEPS_BENCH_DIPS to listOf(R.drawable.wger_35, R.drawable.wger_36),
    SeedExerciseNames.TRICEPS_DIPS to listOf(R.drawable.ek_0172_relaxation, R.drawable.ek_0172_tension),
    SeedExerciseNames.TRICEPS_STANDING_DUMBBELL_EXTENSION to listOf(R.drawable.ek_0198_relaxation, R.drawable.ek_0198_tension),
    SeedExerciseNames.TRICEPS_DUMBBELL_KICKBACK to listOf(R.drawable.ek_0204_relaxation, R.drawable.ek_0204_tension),
    SeedExerciseNames.TRICEPS_LYING_DUMBBELL_EXTENSION to listOf(R.drawable.ek_0181_relaxation, R.drawable.ek_0181_tension),
    SeedExerciseNames.TRICEPS_MACHINE_EXTENSION to listOf(R.drawable.ek_0210_relaxation, R.drawable.ek_0210_tension),
    SeedExerciseNames.TRICEPS_DIP_MACHINE to listOf(R.drawable.ek_0171_relaxation, R.drawable.ek_0171_tension),
    SeedExerciseNames.DELT_BARBELL_SHOULDER_PRESS to listOf(R.drawable.wger_171, R.drawable.wger_172),
    SeedExerciseNames.DELT_SEATED_MILITARY_PRESS to listOf(R.drawable.wger_171, R.drawable.wger_172),
    SeedExerciseNames.DELT_FRONT_DUMBBELL_RAISE to listOf(R.drawable.ek_0033_relaxation, R.drawable.ek_0033_tension),
    SeedExerciseNames.DELT_REVERSE_FLYES to listOf(R.drawable.ek_0032_relaxation, R.drawable.ek_0032_tension),
    SeedExerciseNames.DELT_CABLE_REAR_FLY to listOf(R.drawable.ek_0017_relaxation, R.drawable.ek_0017_tension),
    SeedExerciseNames.DELT_UPRIGHT_ROW to listOf(R.drawable.ek_0014_relaxation, R.drawable.ek_0014_tension),
    SeedExerciseNames.DELT_FRONT_CABLE_RAISE to listOf(R.drawable.ek_0008_relaxation, R.drawable.ek_0008_tension),
    SeedExerciseNames.DELT_SEATED_LATERAL_RAISE to listOf(R.drawable.wger_178, R.drawable.wger_177),
    SeedExerciseNames.ABS_REVERSE_CRUNCH to listOf(R.drawable.wger_140, R.drawable.wger_139),
    SeedExerciseNames.ABS_CABLE_CRUNCH to listOf(R.drawable.ek_0288_relaxation, R.drawable.ek_0288_tension),
    SeedExerciseNames.ABS_SIDE_BRIDGE to listOf(R.drawable.ek_0113_relaxation, R.drawable.ek_0113_tension),
    SeedExerciseNames.ABS_AIR_BIKE to listOf(R.drawable.ek_0284_relaxation, R.drawable.ek_0284_tension),
    SeedExerciseNames.ABS_AB_ROLLER to listOf(R.drawable.ek_0286_relaxation, R.drawable.ek_0286_tension),
    SeedExerciseNames.ABS_DECLINE_CRUNCH to listOf(R.drawable.wger_135, R.drawable.wger_136),
    SeedExerciseNames.CHEST_INCLINE_BARBELL_BENCH_PRESS to listOf(R.drawable.wger_129, R.drawable.wger_130),
    SeedExerciseNames.CHEST_DECLINE_BARBELL_BENCH_PRESS to listOf(R.drawable.wger_115, R.drawable.wger_116),
    SeedExerciseNames.CHEST_DUMBBELL_BENCH_PRESS to listOf(R.drawable.wger_113, R.drawable.wger_114),
    SeedExerciseNames.CHEST_INCLINE_DUMBBELL_PRESS to listOf(R.drawable.wger_105, R.drawable.wger_106),
    SeedExerciseNames.CHEST_DECLINE_DUMBBELL_PRESS to listOf(R.drawable.ek_0052_relaxation, R.drawable.ek_0052_tension),
    SeedExerciseNames.CHEST_DUMBBELL_FLYES to listOf(R.drawable.ek_0056_relaxation, R.drawable.ek_0056_tension),
    SeedExerciseNames.CHEST_INCLINE_DUMBBELL_FLYES to listOf(R.drawable.ek_0062_relaxation, R.drawable.ek_0062_tension),
    SeedExerciseNames.CHEST_MACHINE_BENCH_PRESS to listOf(R.drawable.ek_0066_relaxation, R.drawable.ek_0066_tension),
    SeedExerciseNames.CHEST_BUTTERFLY to listOf(R.drawable.wger_112, R.drawable.wger_111),
    SeedExerciseNames.CHEST_DIPS to listOf(R.drawable.ek_0054_relaxation, R.drawable.ek_0054_tension),
    SeedExerciseNames.CHEST_FLAT_CABLE_FLYES to listOf(R.drawable.ek_0057_relaxation, R.drawable.ek_0057_tension),
    SeedExerciseNames.BACK_PULLUPS to listOf(R.drawable.ek_0087_relaxation, R.drawable.ek_0087_tension),
    SeedExerciseNames.BACK_CHINUP to listOf(R.drawable.wger_73, R.drawable.wger_75),
    SeedExerciseNames.BACK_SEATED_CABLE_ROW to listOf(R.drawable.wger_144, R.drawable.wger_143),
    SeedExerciseNames.BACK_T_BAR_ROW to listOf(R.drawable.wger_77, R.drawable.wger_79),
    SeedExerciseNames.BACK_CLOSE_GRIP_LAT_PULLDOWN to listOf(R.drawable.ek_0096_relaxation, R.drawable.ek_0096_tension),
    SeedExerciseNames.BACK_BARBELL_SHRUG to listOf(R.drawable.wger_43, R.drawable.wger_44),
    SeedExerciseNames.BACK_DUMBBELL_SHRUG to listOf(R.drawable.wger_40, R.drawable.wger_39),
    SeedExerciseNames.BACK_HYPEREXTENSION to listOf(R.drawable.wger_11, R.drawable.wger_12),
    SeedExerciseNames.BACK_RACK_PULLS to listOf(R.drawable.wger_146, R.drawable.wger_145),
    SeedExerciseNames.BACK_INVERTED_ROW to listOf(R.drawable.ek_0086_relaxation, R.drawable.ek_0086_tension),
    SeedExerciseNames.LEGS_FRONT_SQUAT to listOf(R.drawable.wger_149, R.drawable.wger_150),
    SeedExerciseNames.LEGS_GOBLET_SQUAT to listOf(R.drawable.ek_0130_relaxation, R.drawable.ek_0130_tension),
    SeedExerciseNames.LEGS_BARBELL_LUNGE to listOf(R.drawable.ek_0114_relaxation, R.drawable.ek_0114_tension),
    SeedExerciseNames.LEGS_LEG_EXTENSIONS to listOf(R.drawable.ek_0142_relaxation, R.drawable.ek_0142_tension),
    SeedExerciseNames.LEGS_LYING_LEG_CURL to listOf(R.drawable.wger_179, R.drawable.wger_180),
    SeedExerciseNames.LEGS_SEATED_LEG_CURL to listOf(R.drawable.wger_181, R.drawable.wger_182),
    SeedExerciseNames.LEGS_ROMANIAN_DEADLIFT to listOf(R.drawable.ek_0118_relaxation, R.drawable.ek_0118_tension),
    SeedExerciseNames.LEGS_STANDING_CALF_RAISE to listOf(R.drawable.ek_0282_relaxation, R.drawable.ek_0282_tension),
    SeedExerciseNames.LEGS_SEATED_CALF_RAISE to listOf(R.drawable.ek_0279_relaxation, R.drawable.ek_0279_tension),
    SeedExerciseNames.LEGS_THIGH_ABDUCTOR to listOf(R.drawable.ek_0156_relaxation, R.drawable.ek_0156_tension),
    SeedExerciseNames.LEGS_THIGH_ADDUCTOR to listOf(R.drawable.ek_0157_relaxation, R.drawable.ek_0157_tension),
    // P1-7 library expansion (tools/exercise-media/add_everkinetic.py, mapping.E_EXPANSION).
    SeedExerciseNames.CHEST_SMITH_BENCH_PRESS to listOf(R.drawable.ek_0078_relaxation, R.drawable.ek_0078_tension),
    SeedExerciseNames.CHEST_SMITH_INCLINE_PRESS to listOf(R.drawable.ek_0081_relaxation, R.drawable.ek_0081_tension),
    SeedExerciseNames.CHEST_DUMBBELL_PULLOVER to listOf(R.drawable.ek_0079_relaxation, R.drawable.ek_0079_tension),
    SeedExerciseNames.CHEST_INCLINE_CABLE_FLY to listOf(R.drawable.ek_0060_relaxation, R.drawable.ek_0060_tension),
    SeedExerciseNames.CHEST_DECLINE_PUSHUP to listOf(R.drawable.ek_0075_relaxation, R.drawable.ek_0075_tension),
    SeedExerciseNames.CHEST_BAND_FLY to listOf(R.drawable.ek_0050_relaxation, R.drawable.ek_0050_tension),
    SeedExerciseNames.BACK_STRAIGHT_ARM_PULLDOWN to listOf(R.drawable.ek_0092_relaxation, R.drawable.ek_0092_tension),
    SeedExerciseNames.BACK_UNDERHAND_PULLDOWN to listOf(R.drawable.ek_0093_relaxation, R.drawable.ek_0093_tension),
    SeedExerciseNames.BACK_REVERSE_GRIP_BB_ROW to listOf(R.drawable.ek_0026_relaxation, R.drawable.ek_0026_tension),
    SeedExerciseNames.BACK_DUMBBELL_DEADLIFT to listOf(R.drawable.ek_0107_relaxation, R.drawable.ek_0107_tension),
    SeedExerciseNames.BACK_GOOD_MORNING to listOf(R.drawable.ek_0101_relaxation, R.drawable.ek_0101_tension),
    SeedExerciseNames.BACK_SUPERMAN to listOf(R.drawable.ek_0105_relaxation, R.drawable.ek_0105_tension),
    SeedExerciseNames.BACK_BALL_EXTENSION to listOf(R.drawable.ek_0104_relaxation, R.drawable.ek_0104_tension),
    SeedExerciseNames.BACK_NEUTRAL_PULLUP to listOf(R.drawable.ek_0090_relaxation, R.drawable.ek_0090_tension),
    SeedExerciseNames.BACK_CABLE_SHRUG to listOf(R.drawable.ek_0009_relaxation, R.drawable.ek_0009_tension),
    SeedExerciseNames.BACK_WIDE_GRIP_CABLE_ROW to listOf(R.drawable.ek_0025_relaxation, R.drawable.ek_0025_tension),
    SeedExerciseNames.LEGS_HACK_SQUAT to listOf(R.drawable.ek_0123_relaxation, R.drawable.ek_0123_tension),
    SeedExerciseNames.LEGS_SMITH_SQUAT to listOf(R.drawable.ek_0124_relaxation, R.drawable.ek_0124_tension),
    SeedExerciseNames.LEGS_DB_REVERSE_LUNGE to listOf(R.drawable.ek_0129_relaxation, R.drawable.ek_0129_tension),
    SeedExerciseNames.LEGS_WALKING_LUNGE to listOf(R.drawable.ek_0121_relaxation, R.drawable.ek_0121_tension),
    SeedExerciseNames.LEGS_DB_SQUAT to listOf(R.drawable.ek_0130_relaxation, R.drawable.ek_0130_tension),
    SeedExerciseNames.LEGS_STANDING_LEG_CURL to listOf(R.drawable.ek_0120_relaxation, R.drawable.ek_0120_tension),
    SeedExerciseNames.LEGS_NARROW_LEG_PRESS to listOf(R.drawable.ek_0143_relaxation, R.drawable.ek_0143_tension),
    SeedExerciseNames.LEGS_LEG_PRESS_CALF_RAISE to listOf(R.drawable.ek_0273_relaxation, R.drawable.ek_0273_tension),
    SeedExerciseNames.LEGS_DB_STEP_UP to listOf(R.drawable.ek_0137_relaxation, R.drawable.ek_0137_tension),
    SeedExerciseNames.LEGS_DB_SUMO_SQUAT to listOf(R.drawable.ek_0152_relaxation, R.drawable.ek_0152_tension),
    SeedExerciseNames.GLUTE_45_BACK_EXTENSION to listOf(R.drawable.ek_0103_relaxation, R.drawable.ek_0103_tension),
    SeedExerciseNames.DELT_DB_UPRIGHT_ROW to listOf(R.drawable.ek_0016_relaxation, R.drawable.ek_0016_tension),
    SeedExerciseNames.DELT_CABLE_UPRIGHT_ROW to listOf(R.drawable.ek_0015_relaxation, R.drawable.ek_0015_tension),
    SeedExerciseNames.DELT_LYING_REAR_RAISE to listOf(R.drawable.ek_0023_relaxation, R.drawable.ek_0023_tension),
    SeedExerciseNames.DELT_BAND_PULL_APART to listOf(R.drawable.ek_0020_relaxation, R.drawable.ek_0020_tension),
    SeedExerciseNames.BICEPS_ALTERNATING_DB_CURL to listOf(R.drawable.ek_0223_relaxation, R.drawable.ek_0223_tension),
    SeedExerciseNames.BICEPS_CROSS_BODY_HAMMER_CURL to listOf(R.drawable.ek_0221_relaxation, R.drawable.ek_0221_tension),
    SeedExerciseNames.BICEPS_SPIDER_CURL to listOf(R.drawable.ek_0245_relaxation, R.drawable.ek_0245_tension),
    SeedExerciseNames.BICEPS_CABLE_PREACHER_CURL to listOf(R.drawable.ek_0217_relaxation, R.drawable.ek_0217_tension),
    SeedExerciseNames.BICEPS_HIGH_CABLE_CURL to listOf(R.drawable.ek_0229_relaxation, R.drawable.ek_0229_tension),
    SeedExerciseNames.BICEPS_DB_PREACHER_CURL to listOf(R.drawable.ek_0237_relaxation, R.drawable.ek_0237_tension),
    SeedExerciseNames.BICEPS_BAND_CURL to listOf(R.drawable.ek_0261_relaxation, R.drawable.ek_0261_tension),
    SeedExerciseNames.BICEPS_DRAG_CURL to listOf(R.drawable.ek_0222_relaxation, R.drawable.ek_0222_tension),
    SeedExerciseNames.TRICEPS_DIAMOND_PUSHUP to listOf(R.drawable.ek_0188_relaxation, R.drawable.ek_0188_tension),
    SeedExerciseNames.TRICEPS_SEATED_DB_OVERHEAD to listOf(R.drawable.ek_0192_relaxation, R.drawable.ek_0192_tension),
    SeedExerciseNames.TRICEPS_SINGLE_ARM_CABLE_EXTENSION to listOf(R.drawable.ek_0166_relaxation, R.drawable.ek_0166_tension),
    SeedExerciseNames.TRICEPS_REVERSE_GRIP_PUSHDOWN to listOf(R.drawable.ek_0189_relaxation, R.drawable.ek_0189_tension),
    SeedExerciseNames.TRICEPS_VBAR_PUSHDOWN to listOf(R.drawable.ek_0207_relaxation, R.drawable.ek_0207_tension),
    SeedExerciseNames.TRICEPS_JM_PRESS to listOf(R.drawable.ek_0175_relaxation, R.drawable.ek_0175_tension),
    SeedExerciseNames.ABS_LYING_LEG_RAISE to listOf(R.drawable.ek_0021_relaxation, R.drawable.ek_0021_tension),
    SeedExerciseNames.ABS_BENT_KNEE_HIP_RAISE to listOf(R.drawable.ek_0287_relaxation, R.drawable.ek_0287_tension),
    SeedExerciseNames.ABS_CROSS_BODY_CRUNCH to listOf(R.drawable.ek_0289_relaxation, R.drawable.ek_0289_tension),
    SeedExerciseNames.ABS_DB_SIDE_BEND to listOf(R.drawable.ek_0294_relaxation, R.drawable.ek_0294_tension),
    SeedExerciseNames.ABS_BALL_CRUNCH to listOf(R.drawable.ek_0295_relaxation, R.drawable.ek_0295_tension),
    SeedExerciseNames.ABS_BALL_KNEE_TUCK to listOf(R.drawable.ek_0296_relaxation, R.drawable.ek_0296_tension),
    SeedExerciseNames.ABS_FLUTTER_KICKS to listOf(R.drawable.ek_0116_relaxation, R.drawable.ek_0116_tension),
    SeedExerciseNames.STRETCH_ANKLE_CIRCLES to listOf(R.drawable.ek_0270_relaxation, R.drawable.ek_0270_tension),
    SeedExerciseNames.STRETCH_KNEE_CIRCLES to listOf(R.drawable.ek_0277_relaxation, R.drawable.ek_0277_tension),
    SeedExerciseNames.FOREARM_REVERSE_PLATE_CURL to listOf(R.drawable.ek_0241_relaxation, R.drawable.ek_0241_tension),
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
 * to cost fourteen full-size (then ~850x567) decodes on the UI thread before its first frame. This decodes on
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
 * Start/end-position drawings when [exercisePhotosFor] has an entry for this exercise, otherwise a
 * placeholder with the exercise's initial and a "no illustration yet" caption. Shared between the 1d detail screen and the in-workout
 * logging screen (1e) — both show the same exercise media, just at a different [height].
 *
 * With 2+ photos, crossfades through them in a loop (start position -> end position -> repeat) to
 * approximate an animated technique GIF — the licensed sources ship static start/end drawings, so the
 * motion is assembled client-side from what's already bundled. The drawings are black line art on
 * white, shown whole ([ContentScale.Fit]) so no limb or piece of equipment is cropped. They are
 * re-inked for the theme by [rememberIllustrationColorFilter] (light lines on a dark card in the dark
 * theme), and the card is painted [HrColors.IllustrationPaper] so the margins match the paper.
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
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = exercise.nameVi.trim().take(1).uppercase(),
                    fontFamily = HrDisplay,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 40.sp,
                    color = HrColors.TextFaint,
                )
                Text(
                    text = stringResource(R.string.exercise_media_no_illustration),
                    fontFamily = HrBody,
                    fontSize = 13.sp,
                    color = HrColors.TextFaint,
                )
            }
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
                .background(HrColors.IllustrationPaper)
                .border(1.dp, HrColors.Border, HrShapes.CardRegular)
                .onSizeChanged { boxSize = it },
        ) {
            val illustrationFilter = rememberIllustrationColorFilter()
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
                            // The drawings (800x533, 3:2) sit on their own paper, so Fit shows the
                            // whole figure; the card is painted the same paper colour around it.
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.Center,
                            colorFilter = illustrationFilter,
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
                    // Square crop of a 3:2 drawing: centred, since the figure sits in the middle.
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center,
                    alpha = alpha,
                    colorFilter = rememberIllustrationColorFilter(),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
