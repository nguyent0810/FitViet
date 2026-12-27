package com.fitviet.app.ui.exercise

import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.CustomMotionRules
import com.fitviet.app.domain.MovementPattern
import com.fitviet.app.ui.exercise.motion.Bounds
import com.fitviet.app.ui.exercise.motion.Camera
import com.fitviet.app.ui.exercise.motion.MotionLibrary
import com.fitviet.app.ui.exercise.motion.MotionPalette
import com.fitviet.app.ui.exercise.motion.MotionRuntime
import com.fitviet.app.ui.exercise.motion.MotionSpec
import com.fitviet.app.ui.exercise.motion.PathCache
import com.fitviet.app.ui.exercise.motion.Scene
import com.fitviet.app.ui.exercise.motion.drawMotionScene
import com.fitviet.app.ui.exercise.motion.rememberMotionPalette
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/*
 * Exercise visuals, app-wide: every exercise image in the app comes from the motion engine
 * (ui/exercise/motion, design doc docs/research/2026-12-27-exercise-motion-system.md §10).
 *
 * - Lists show a STILL ([ExerciseThumbnail], [ExerciseMediaBox] with animate = false): the engine's thumbnail
 *   pose rendered once, off the main thread, into an [ImageBitmap] and kept in a byte-bounded LRU keyed by
 *   (exercise, theme colours, pixel size). Scrolling a 973-row list draws bitmaps only: no scene builds, no
 *   path rasterising on the UI thread.
 * - The exercise detail hero and the live workout animate ([ExerciseMotionCanvas]); the frame clock runs only
 *   while playing, the host is RESUMED and the canvas is actually on screen.
 * - Custom exercises (no catalogKey) are derived from their fields when they carry a movement pattern;
 *   anything that can't be animated shows [ExercisePlaceholder].
 */

/** Resolves an exercise to its animation, once per exercise (misses are remembered too). Never throws. */
internal object ExerciseMotion {
    private val NONE = Any()
    private val resolved = ConcurrentHashMap<String, Any>()

    /**
     * Stable cache key: the catalog slug, or for a user's own exercise its uuid plus its last edit
     * (an edit can change the fields the animation is derived from).
     */
    fun keyOf(e: ExerciseEntity): String = e.catalogKey ?: "custom:${e.uuid}:${e.updatedAt}"

    /**
     * Custom rows have no catalogKey; derivation keys its cache on one, so they get a synthetic, unique one.
     * It holds only digits besides the words of the catalog exercise the custom movement looks like
     * ([CustomMotionRules.lookOf]): the templates' keyword rules read the key, so a uuid's hex letters
     * must not spell a keyword ("dead", "face") by accident, and the look-alike words pick the right variant.
     * A stretch is matched by its exact catalog key (mobility recipes are looked up by key), so it shares
     * that catalog exercise's animation. The equipment to draw may be a stand-in (never stored).
     */
    fun derivable(e: ExerciseEntity): ExerciseEntity {
        if (e.catalogKey != null) return e
        val id = "custom-${e.uuid.hashCode().toUInt()}-${e.uuid.length}-${e.updatedAt}"
        val look = CustomMotionRules.lookOf(e.movementPattern, e.bodyPosition, e.equipmentCodes)
            ?: return e.copy(catalogKey = id)
        val key = when {
            look.lookalike == null -> id
            e.movementPattern == MovementPattern.MOBILITY.name -> look.lookalike
            else -> "$id-${look.lookalike}"
        }
        return e.copy(catalogKey = key, equipmentCodes = look.equipmentCodes)
    }

    /** True when [resolve] already ran for [e]; [peek] is then its answer. */
    fun isKnown(e: ExerciseEntity): Boolean = resolved.containsKey(keyOf(e))

    fun peek(e: ExerciseEntity): MotionRuntime? = resolved[keyOf(e)] as? MotionRuntime

    /** The shared runtime (from [MotionLibrary]) or null when the exercise can't be animated. Cheap after the first call. */
    fun resolve(context: Context, e: ExerciseEntity): MotionRuntime? {
        val key = keyOf(e)
        resolved[key]?.let { return it as? MotionRuntime }
        val runtime = try {
            MotionLibrary.runtimeFor(context, derivable(e))
        } catch (_: Exception) {
            // A template that can't solve an odd custom row must never take a screen down.
            null
        }
        resolved[key] = runtime ?: NONE
        return runtime
    }
}

/** null while resolving (first sight of an exercise), then [MotionLookup.Ready] or [MotionLookup.None]. */
internal sealed interface MotionLookup {
    data class Ready(val runtime: MotionRuntime) : MotionLookup
    data object None : MotionLookup
}

/** Resolves [exercise]'s animation off the main thread (synchronously when already known). */
@Composable
internal fun rememberExerciseMotion(exercise: ExerciseEntity): MotionLookup? {
    val context = LocalContext.current
    val key = ExerciseMotion.keyOf(exercise)
    val initial = if (ExerciseMotion.isKnown(exercise)) ExerciseMotion.peek(exercise)?.let { MotionLookup.Ready(it) } ?: MotionLookup.None else null
    val state = produceState(initialValue = initial, key) {
        if (value == null) {
            val runtime = withContext(Dispatchers.Default) { ExerciseMotion.resolve(context, exercise) }
            value = runtime?.let { MotionLookup.Ready(it) } ?: MotionLookup.None
        }
    }
    return state.value
}

/** Theme part of a still's cache key: the three colours its palette is built from. */
private data class StillTheme(val isLight: Boolean, val paper: Int, val accent: Int)

/** [compact]: a small list thumbnail, framed on the figure and the equipment it touches ([MotionFraming.compactBounds]). */
private data class StillKey(val motionKey: String, val width: Int, val height: Int, val theme: StillTheme, val compact: Boolean = false)

/** Padding (fraction of the box) around a still; matches the engine's own thumbnail framing. */
private const val STILL_PADDING = 0.07f

/**
 * Process-wide renderer + memory cache for list stills. A still costs one scene build (~0.5 ms) plus a
 * software raster of ~60–110 paths at thumbnail size (a few ms) — done on [Dispatchers.Default], at most two
 * at a time, and only once per (exercise, theme, size) while the LRU keeps it.
 */
private object MotionStillStore {
    private const val MIN_CACHE_BYTES = 4L * 1024 * 1024
    private const val MAX_CACHE_BYTES = 32L * 1024 * 1024

    /** 1/10 of the heap limit, clamped: a 64dp still at 3x is ~150 KB, so ~200 rows stay cached. */
    private val cacheBytes: Int = (Runtime.getRuntime().maxMemory() / 10).coerceIn(MIN_CACHE_BYTES, MAX_CACHE_BYTES).toInt()

    private val cache = object : LruCache<StillKey, ImageBitmap>(cacheBytes) {
        override fun sizeOf(key: StillKey, value: ImageBitmap): Int = value.asAndroidBitmap().byteCount
    }

    /** Last measured pixel size per exercise for fill-width cards, so a row scrolling back in can hit the cache on its first frame. */
    val lastSize = ConcurrentHashMap<String, IntSize>()

    private val gate = Semaphore(permits = 2)

    @Volatile private var trimRegistered = false

    fun peek(key: StillKey): ImageBitmap? = cache.get(key)

    suspend fun load(context: Context, exercise: ExerciseEntity, key: StillKey): ImageBitmap? {
        cache.get(key)?.let { return it }
        registerTrim(context)
        return gate.withPermit {
            withContext(Dispatchers.Default) {
                cache.get(key) ?: run {
                    val shared = ExerciseMotion.resolve(context, exercise) ?: return@withContext null
                    render(shared.spec, shared, key)?.also { cache.put(key, it) }
                }
            }
        }
    }

    private fun render(spec: MotionSpec, shared: MotionRuntime, key: StillKey): ImageBitmap? = try {
        // A private runtime: the shared one may be animating on the main thread, and the engine's
        // per-runtime caches are not thread-safe.
        val runtime = MotionRuntime(spec, shared.style)
        val palette = MotionPalette.of(key.theme.isLight, key.theme.paper, key.theme.accent, shared.style)
        val bitmap = ImageBitmap(key.width, key.height)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, ComposeCanvas(bitmap), Size(key.width.toFloat(), key.height.toFloat())) {
            val still = runtime.still
            val bounds = if (key.compact) MotionFraming.compactBounds(still, runtime.staticBounds) else runtime.staticBounds
            drawMotionScene(still, palette, bounds, STILL_PADDING, PathCache())
        }
        bitmap.prepareToDraw()
        bitmap
    } catch (_: OutOfMemoryError) {
        cache.evictAll()
        null
    } catch (_: RuntimeException) {
        null
    }

    private fun registerTrim(context: Context) {
        if (trimRegistered) return
        synchronized(this) {
            if (trimRegistered) return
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
            trimRegistered = true
        }
    }
}

@Composable
private fun rememberStillTheme(): StillTheme {
    val isLight = HrColors.isLight
    val paper = HrColors.IllustrationPaper
    val accent = HrColors.AccentFill
    return remember(isLight, paper, accent) { StillTheme(isLight, paper.toArgb(), accent.toArgb()) }
}

/**
 * The engine's still of [exercise] filling this box: a cached bitmap, faded in only on a fresh render.
 * [knownSize] (fixed-size thumbnails) lets the very first composition hit the cache; fill-width cards
 * measure first and remember their size per exercise.
 */
@Composable
private fun MotionStill(exercise: ExerciseEntity, knownSize: IntSize?, modifier: Modifier = Modifier, compact: Boolean = false) {
    val context = LocalContext.current
    val theme = rememberStillTheme()
    val motionKey = ExerciseMotion.keyOf(exercise)
    var size by remember(motionKey) { mutableStateOf(knownSize ?: MotionStillStore.lastSize[motionKey] ?: IntSize.Zero) }
    val key = if (size.width > 0 && size.height > 0) StillKey(motionKey, size.width, size.height, theme, compact) else null
    val known = ExerciseMotion.isKnown(exercise)
    val none = known && ExerciseMotion.peek(exercise) == null
    var bitmap by remember(key) { mutableStateOf(key?.let { MotionStillStore.peek(it) }) }
    var failed by remember(motionKey) { mutableStateOf(none) }
    LaunchedEffect(key) {
        if (key != null && bitmap == null && !failed) {
            val loaded = MotionStillStore.load(context, exercise, key)
            if (loaded != null) bitmap = loaded else failed = true
        }
    }
    Box(
        modifier = modifier.onSizeChanged {
            if (knownSize == null && it != size && it.width > 0 && it.height > 0) {
                size = it
                MotionStillStore.lastSize[motionKey] = it
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        if (failed) {
            ExercisePlaceholder(exercise = exercise, large = false, modifier = Modifier.fillMaxSize())
        } else {
            val shown = bitmap
            // First target is also the initial value: a cached still starts opaque (no fade while flinging).
            val alpha by animateFloatAsState(if (shown != null) 1f else 0f, tween(THUMBNAIL_FADE_MILLIS), label = "motionStillAlpha")
            if (shown != null) {
                Image(bitmap = shown, contentDescription = null, contentScale = ContentScale.Fit, alpha = alpha, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

private const val THUMBNAIL_FADE_MILLIS = com.fitviet.app.ui.theme.Motion.Duration.Short4

/**
 * A small still of [exercise] for list rows: the engine's thumbnail pose, cached as a bitmap, never
 * animated, so a long lazy list costs nothing while idle. [height] defaults to a square. Exercises the
 * engine can't animate (an unusual custom exercise) get [ExercisePlaceholder]. Decorative: the row it sits
 * in already names the exercise.
 */
@Composable
fun ExerciseThumbnail(exercise: ExerciseEntity, modifier: Modifier = Modifier, size: Dp = 56.dp, height: Dp = size) {
    val density = LocalDensity.current
    val px = with(density) { IntSize(size.roundToPx(), height.roundToPx()) }
    Box(
        modifier = modifier
            .size(size, height)
            .clip(HrShapes.CardSmall)
            .background(HrColors.IllustrationPaper)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall),
    ) {
        MotionStill(
            exercise = exercise,
            knownSize = px,
            compact = minOf(size, height) <= MotionFraming.COMPACT_MAX_DP.dp,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * The exercise's media card (full width × [height], paper background, card border): a cached still
 * ([animate] = false: list cards such as the workout preview) or the looping animation ([animate] = true:
 * live workout), which runs only while [playing]. Under reduced motion the animation shows its still.
 */
@Composable
fun ExerciseMediaBox(
    exercise: ExerciseEntity,
    modifier: Modifier = Modifier,
    height: Dp = 200.dp,
    animate: Boolean = false,
    playing: Boolean = true,
) {
    val card = modifier
        .fillMaxWidth()
        .height(height)
        .clip(HrShapes.CardRegular)
        .background(HrColors.IllustrationPaper)
        .border(1.dp, HrColors.Border, HrShapes.CardRegular)
    if (!animate) {
        Box(modifier = card.semantics { role = Role.Image; contentDescription = exercise.nameVi }) {
            MotionStill(exercise = exercise, knownSize = null, modifier = Modifier.fillMaxSize())
        }
        return
    }
    when (val lookup = rememberExerciseMotion(exercise)) {
        null -> Box(modifier = card)
        MotionLookup.None -> ExercisePlaceholder(exercise = exercise, large = height >= LARGE_PLACEHOLDER_MIN, modifier = card)
        is MotionLookup.Ready -> ExerciseMotionCanvas(
            runtime = lookup.runtime,
            playing = playing,
            contentDescription = exercise.nameVi,
            modifier = card,
        )
    }
}

private val LARGE_PLACEHOLDER_MIN = 120.dp

/** A runtime prepared off the main thread and then used on it only: the scene it draws and its framing. */
internal class PreparedMotion(val runtime: MotionRuntime, val still: Scene, val bounds: Bounds)

/** Builds a private runtime for [spec] (optionally re-aimed to [camera]) with its lazies forced, off the main thread. */
internal suspend fun prepareMotion(spec: MotionSpec, base: MotionRuntime, camera: Camera?): PreparedMotion =
    withContext(Dispatchers.Default) {
        val aimed = if (camera == null) spec else spec.copy(camera = camera)
        val runtime = MotionRuntime(aimed, base.style)
        PreparedMotion(runtime, runtime.still, runtime.loopBounds)
    }

/** Padding around the animated figure (fraction of the box). */
private const val LOOP_PADDING = 0.06f

/**
 * The animated exercise figure: loops [runtime]'s rep at [speed] while [playing]. The loop's framing is
 * used for the still too, so pressing play never makes the figure jump.
 *
 * Battery: the frame clock (one `withFrameNanos` loop) runs only while [playing] is true, the host is
 * RESUMED (backgrounded app / screen on the back stack stops it) and the canvas is on screen (scrolled
 * away, collapsed or covered by its parent's clip stops it). Each frame redraws without recomposition.
 * Before it has ever played (e.g. reduced motion), it shows the engine's still pose.
 */
@Composable
internal fun ExerciseMotionCanvas(
    runtime: MotionRuntime,
    playing: Boolean,
    modifier: Modifier = Modifier,
    speed: Float = 1f,
    camera: Camera? = null,
    contentDescription: String? = null,
    reducedMotionAware: Boolean = true,
) {
    val reducedMotion = com.fitviet.app.ui.common.rememberReducedMotion()
    val animate = playing && !(reducedMotionAware && reducedMotion)
    // The previous camera's preparation stays on screen until the next one is ready (no blank flash).
    val prepared by produceState<PreparedMotion?>(initialValue = null, runtime, camera) {
        value = prepareMotion(runtime.spec, runtime, camera)
    }
    val clock = remember(runtime) { mutableFloatStateOf(0f) }
    var started by remember(runtime) { mutableStateOf(false) }
    var onScreen by remember { mutableStateOf(true) }
    val currentSpeed by rememberUpdatedState(speed)
    val lifecycleOwner = LocalLifecycleOwner.current
    val current = prepared
    LaunchedEffect(current, animate, onScreen, lifecycleOwner) {
        if (current == null || !animate || !onScreen) return@LaunchedEffect
        started = true
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        val dt = (now - last) / 1_000_000_000f * currentSpeed
                        clock.floatValue = (clock.floatValue + dt) % current.runtime.clip.cycleSeconds
                    }
                    last = now
                }
            }
        }
    }
    val palette = rememberMotionPalette(runtime.style)
    val cache = remember { PathCache() }
    Canvas(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val r = coords.boundsInWindow()
                onScreen = r.width > 0f && r.height > 0f
            }
            .then(
                if (contentDescription != null) {
                    Modifier.clearAndSetSemantics { role = Role.Image; this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
    ) {
        val p = current ?: return@Canvas
        val scene = if (started) p.runtime.scene(clock.floatValue) else p.still
        drawMotionScene(scene, palette, p.bounds, LOOP_PADDING, cache)
    }
}
