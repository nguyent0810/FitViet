package com.fitviet.app.ui.exercise.motion

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.theme.HrColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The exercise animation: a code-drawn mannequin performing one rep in a loop, target muscles lit in
 * the theme's accent. A deep module: give it a [MotionSpec] and whether it should play.
 *
 * - Animates only while [playing], the host screen is RESUMED, the canvas is on screen and system
 *   animations are on; otherwise it shows the spec's most informative still ([MotionSpec.staticPose]).
 * - [still] forces the still (list thumbnails): no frame loop at all, one cached scene.
 * - Each frame draws without recomposition: the clock is read only inside the draw lambda.
 * - [frozenAtSeconds] pins the clock (debug gallery / screenshots).
 */
@Composable
fun ExerciseAnimation(
    spec: MotionSpec,
    modifier: Modifier = Modifier,
    playing: Boolean = true,
    still: Boolean = false,
    contentDescription: String? = null,
    frozenAtSeconds: Float? = null,
) {
    val runtime = remember(spec) { MotionRuntime(spec) }
    ExerciseAnimation(runtime, modifier, playing, still, contentDescription, frozenAtSeconds)
}

/** Same as above for a runtime from [MotionLibrary.runtimeFor] (shared, cached per exercise). */
@Composable
fun ExerciseAnimation(
    runtime: MotionRuntime,
    modifier: Modifier = Modifier,
    playing: Boolean = true,
    still: Boolean = false,
    contentDescription: String? = null,
    frozenAtSeconds: Float? = null,
) {
    val reducedMotion = rememberReducedMotion()
    var onScreen by remember { mutableStateOf(true) }
    val animate = playing && !still && !reducedMotion && frozenAtSeconds == null
    val palette = rememberMotionPalette(runtime.style)
    val clock = remember(runtime) { mutableFloatStateOf(0f) }
    // The loop's framing samples ~40 poses: computed off the main thread, the still framing meanwhile.
    val loopBounds by produceState<Bounds?>(initialValue = null, runtime, animate || frozenAtSeconds != null) {
        if (animate || frozenAtSeconds != null) value = withContext(Dispatchers.Default) { runtime.loopBounds }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(runtime, animate, onScreen, lifecycleOwner) {
        if (!animate || !onScreen) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) clock.floatValue = (clock.floatValue + (now - last) / 1_000_000_000f) % runtime.clip.cycleSeconds
                    last = now
                }
            }
        }
    }
    val cache = remember { PathCache() }
    Canvas(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val r = coords.boundsInWindow()
                onScreen = r.width > 0f && r.height > 0f
            }
            .semantics {
                role = Role.Image
                if (contentDescription != null) this.contentDescription = contentDescription
            },
    ) {
        val moving = animate || frozenAtSeconds != null
        val bounds = if (moving) loopBounds ?: runtime.staticBounds else runtime.staticBounds
        val scene = when {
            frozenAtSeconds != null -> runtime.scene(frozenAtSeconds)
            animate && loopBounds != null -> runtime.scene(clock.floatValue)
            else -> runtime.still
        }
        drawMotionScene(scene, palette, bounds, if (still) STILL_PADDING else LOOP_PADDING, cache)
    }
}

private const val LOOP_PADDING = 0.04f
private const val STILL_PADDING = 0.07f

@Composable
fun rememberMotionPalette(style: MotionStyle = MotionStyle.SOLID): MotionPalette {
    val isLight = HrColors.isLight
    val paper = HrColors.IllustrationPaper
    val accent = HrColors.AccentFill
    return remember(isLight, paper, accent, style) { MotionPalette.of(isLight, paper.toArgb(), accent.toArgb(), style) }
}

/**
 * Reusable drawing state: two Compose paths (shape + clip), so a frame allocates no paths, and a
 * small brush cache keyed by gradient identity + ink + shade (the body's light gradient is one object
 * shared by most fills of a frame, so its shader is built once per frame instead of once per op).
 */
class PathCache {
    val shape = Path()
    val clip = Path()
    private val keys = arrayOfNulls<Gradient>(BRUSH_SLOTS)
    private val inks = arrayOfNulls<Ink>(BRUSH_SLOTS)
    private val shades = FloatArray(BRUSH_SLOTS)
    private val brushes = arrayOfNulls<Brush>(BRUSH_SLOTS)
    private var next = 0

    fun brush(gr: Gradient, ink: Ink, shade: Float, create: () -> Brush): Brush {
        for (i in 0 until BRUSH_SLOTS) {
            if (keys[i] === gr && inks[i] == ink && shades[i] == shade) return brushes[i]!!
        }
        val b = create()
        keys[next] = gr; inks[next] = ink; shades[next] = shade; brushes[next] = b
        next = (next + 1) % BRUSH_SLOTS
        return b
    }

    private companion object {
        const val BRUSH_SLOTS = 8
    }
}

private fun PathData.into(path: Path): Path {
    path.reset()
    var p = 0
    val q = pts
    for (i in 0 until cmdCount) {
        when (cmds[i]) {
            PathData.MOVE -> { path.moveTo(q[p], q[p + 1]); p += 2 }
            PathData.LINE -> { path.lineTo(q[p], q[p + 1]); p += 2 }
            PathData.CUBIC -> { path.cubicTo(q[p], q[p + 1], q[p + 2], q[p + 3], q[p + 4], q[p + 5]); p += 6 }
            else -> path.close()
        }
    }
    return path
}

/** Draws [scene] fitted into this canvas. Scene units are centimetres with y up; the transform flips y. */
fun DrawScope.drawMotionScene(scene: Scene, palette: MotionPalette, bounds: Bounds, padding: Float, cache: PathCache) {
    val f = MotionFrame.fit(bounds, size.width, size.height, padding)
    withTransform({
        translate(f.dx, f.dy)
        scale(f.scale, -f.scale, pivot = Offset.Zero)
    }) {
        val ops = scene.ops
        var i = 0
        while (i < ops.size) {
            val clip = ops[i].clip
            if (clip == null) {
                drawOp(ops[i], palette, cache)
                i++
                continue
            }
            // Consecutive ops sharing one clip (a chain's muscle highlights) share one clip block.
            var j = i + 1
            while (j < ops.size && ops[j].clip === clip) j++
            val from = i
            clipPath(clip.into(cache.clip)) { for (k in from until j) drawOp(ops[k], palette, cache) }
            i = j
        }
    }
}

private fun DrawScope.drawOp(op: Op, palette: MotionPalette, cache: PathCache) {
    if (palette.isInvisible(op.ink)) return
    if (op.stroke > 0f && !MotionRenderFlags.strokes) return
    if (op.radial != null && !MotionRenderFlags.radials) return
    val path = op.path.into(cache.shape)
    val style = if (op.stroke > 0f) Stroke(width = op.stroke, cap = StrokeCap.Round, join = StrokeJoin.Round) else Fill
    val gr = op.gradient
    val rd = op.radial
    when {
        rd != null -> {
            val c = Color(palette.color(op.ink, op.shade))
            drawPath(path, Brush.radialGradient(listOf(c, c.copy(alpha = 0f)), Offset(rd.cx, rd.cy), rd.r.coerceAtLeast(0.01f)), alpha = op.alpha, style = style)
        }
        gr != null -> {
            val brush = cache.brush(gr, op.ink, op.shade) {
                // Gradient alphas multiply the ink's own alpha (e.g. the translucent rim).
                val c0 = Color(palette.color(op.ink, op.shade + gr.shade0)).let { it.copy(alpha = it.alpha * gr.alpha0) }
                val c1 = Color(palette.color(op.ink, op.shade + gr.shade1)).let { it.copy(alpha = it.alpha * gr.alpha1) }
                Brush.linearGradient(listOf(c0, c1), Offset(gr.x0, gr.y0), Offset(gr.x1, gr.y1))
            }
            drawPath(path, brush, alpha = op.alpha, style = style)
        }
        else -> drawPath(path, Color(palette.color(op.ink, op.shade)), alpha = op.alpha, style = style)
    }
}

/** The animation for an exercise by catalog key ([com.fitviet.app.data.local.entity.ExerciseEntity.catalogKey]), or null. */
@Composable
fun rememberMotionRuntime(catalogKey: String?): MotionRuntime? {
    val context = LocalContext.current
    return remember(catalogKey) { catalogKey?.let { MotionLibrary.runtimeFor(context, it) } }
}

/** Profiling switches (debug gallery only); everything is on in the app. */
object MotionRenderFlags {
    var strokes = true
    var radials = true
}
