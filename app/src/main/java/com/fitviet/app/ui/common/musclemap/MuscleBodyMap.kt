package com.fitviet.app.ui.common.musclemap

import com.fitviet.app.ui.theme.Motion
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.rememberHrHaptics
import android.graphics.Region
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.fitviet.app.R
import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.ui.common.charts.HeatRamp
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrType

/** Horizontal gap between the front and back figures, in figure units. */
private const val FIGURE_GAP = 36f
private const val TOTAL_WIDTH = BodyPathData.WIDTH * 2 + FIGURE_GAP

/**
 * The body map (W2-H): front and back figures side by side, every [MuscleRegion] filled with the
 * [HeatRamp] colour for its level (0..4). Colours cross-fade when levels change (instant with
 * reduced motion). [selected] gets an outline. With [onSelect], tapping a muscle selects it (with a
 * light haptic tick); tapping empty space clears the selection via `onSelect(null)`.
 *
 * Semantics: the figure is one node read as [description]. Screens put the per-muscle list next to
 * it as ordinary, focusable rows/chips (see `MuscleRegionChips`), so TalkBack can walk every muscle
 * and its state without hunting for small shapes.
 */
@Composable
fun MuscleBodyMap(
    levels: Map<MuscleRegion, Int>,
    description: String,
    modifier: Modifier = Modifier,
    selected: MuscleRegion? = null,
    onSelect: ((MuscleRegion?) -> Unit)? = null,
    showSideLabels: Boolean = true,
) {
    val palette = HrColors.palette
    val ramp = HeatRamp.colors(palette)
    val reducedMotion = rememberReducedMotion()
    val animated = MuscleRegion.entries.associateWith { region ->
        val target = ramp[(levels[region] ?: 0).coerceIn(0, 4)]
        val color by animateColorAsState(target, animationSpec = Motion.tweenOrSnap(Motion.Duration.Long1, reduced = reducedMotion), label = "muscle_$region")
        color
    }
    val body = ramp[0]
    val gap = HrColors.Surface
    val outline = HrColors.TextHi
    val haptics = rememberHrHaptics()
    val hitRegions = remember { HitRegions() }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(TOTAL_WIDTH / (BodyPathData.HEIGHT + 4f))
                .testTag("muscle_map")
                .semantics { contentDescription = description }
                .then(
                    if (onSelect == null) {
                        Modifier
                    } else {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val scale = size.width / TOTAL_WIDTH
                                val fx = offset.x / scale
                                val fy = offset.y / scale
                                val side = if (fx < BodyPathData.WIDTH + FIGURE_GAP / 2) BodySide.FRONT else BodySide.BACK
                                val localX = if (side == BodySide.FRONT) fx else fx - BodyPathData.WIDTH - FIGURE_GAP
                                val hit = hitRegions.hit(side, localX, fy)
                                if (hit != null) haptics.perform(HapticEvent.Segment)
                                onSelect(hit)
                            }
                        }
                    },
                ),
        ) {
            val scale = size.width / TOTAL_WIDTH
            withTransform({ scale(scale, scale, pivot = Offset.Zero) }) {
                drawFigure(BodySide.FRONT, animated, body, gap, outline, selected, scale)
                translate(left = BodyPathData.WIDTH + FIGURE_GAP) {
                    drawFigure(BodySide.BACK, animated, body, gap, outline, selected, scale)
                }
            }
        }
        if (showSideLabels) {
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf(R.string.w2h_map_front, R.string.w2h_map_back).forEach { res ->
                    Text(
                        text = stringResource(res),
                        style = HrType.caption,
                        color = HrColors.TextFaint,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/**
 * A small, static body map (front and back) for tiles and headers: no animation, no tap handling
 * and no semantics of its own (the tile around it says what it shows). Cheap enough for a grid of
 * a dozen. Same colours as [MuscleBodyMap].
 *
 * With [window] (a band height in figure units, out of [BodyPathData.HEIGHT]) it zooms in on the
 * vertical band around the strongest-lit muscles, e.g. the arms for "Tay trước" or the legs for
 * "Chân", so small muscles stay readable in a small tile. Every thumbnail with the same window has
 * the same shape.
 */
@Composable
fun MuscleMapThumbnail(
    levels: Map<MuscleRegion, Int>,
    modifier: Modifier = Modifier,
    /** The colour behind the figure: the thin lines between muscles are drawn in it. */
    background: Color = HrColors.Surface,
    window: Float? = null,
) {
    val ramp = HeatRamp.colors(HrColors.palette)
    val colors = MuscleRegion.entries.associateWith { ramp[(levels[it] ?: 0).coerceIn(0, 4)] }
    val body = ramp[0]
    val gap = background
    val height = window?.coerceIn(80f, BodyPathData.HEIGHT + 4f) ?: (BodyPathData.HEIGHT + 4f)
    val top = remember(levels, height) { if (window == null) 0f else focusTop(levels, height) }
    Canvas(modifier = modifier.aspectRatio(TOTAL_WIDTH / height).clipToBounds()) {
        val scale = size.width / TOTAL_WIDTH
        withTransform({
            scale(scale, scale, pivot = Offset.Zero)
            translate(top = -top)
        }) {
            drawFigure(BodySide.FRONT, colors, body, gap, gap, null, scale)
            translate(left = BodyPathData.WIDTH + FIGURE_GAP) {
                drawFigure(BodySide.BACK, colors, body, gap, gap, null, scale)
            }
        }
    }
}

/** Top of a [height]-tall band centred on the bounds of the strongest-lit regions (both sides). */
private fun focusTop(levels: Map<MuscleRegion, Int>, height: Float): Float {
    val max = levels.values.maxOrNull() ?: 0
    if (max <= 0) return 0f
    val strongest = levels.filterValues { it == max }.keys
    var minY = Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    BodySide.entries.forEach { side ->
        BodyGeometry.regions(side).forEach { (region, path) ->
            if (region in strongest) {
                val b = path.getBounds()
                minY = minOf(minY, b.top)
                maxY = maxOf(maxY, b.bottom)
            }
        }
    }
    if (minY > maxY) return 0f
    val centre = (minY + maxY) / 2f
    return (centre - height / 2f).coerceIn(0f, (BodyPathData.HEIGHT + 4f - height).coerceAtLeast(0f))
}

private fun DrawScope.drawFigure(
    side: BodySide,
    colors: Map<MuscleRegion, Color>,
    body: Color,
    gap: Color,
    outline: Color,
    selected: MuscleRegion?,
    scale: Float,
) {
    // Keep the separation lines ~1.4 dp-ish whatever the figure's size.
    val gapWidth = (1.4f * density) / scale
    drawPath(BodyGeometry.silhouette, body)
    BodyGeometry.regions(side).forEach { (region, path) ->
        drawPath(path, colors[region] ?: body)
        drawPath(path, gap, style = Stroke(width = gapWidth, join = StrokeJoin.Round))
    }
    drawPath(BodyGeometry.detail(side), gap.copy(alpha = 0.55f), style = Stroke(width = gapWidth * 0.7f, cap = StrokeCap.Round))
    if (selected != null) {
        BodyGeometry.regions(side)[selected]?.let { path ->
            drawPath(path, outline, style = Stroke(width = gapWidth * 1.6f, join = StrokeJoin.Round))
        }
    }
}

/** Lazily built android [Region]s for tap hit-testing, in figure units × [PRECISION]. */
private class HitRegions {
    private val cache = HashMap<BodySide, List<Pair<MuscleRegion, Region>>>()

    fun hit(side: BodySide, x: Float, y: Float): MuscleRegion? {
        val regions = cache.getOrPut(side) { build(side) }
        // Exact hit first, then a small ring around the finger so slim muscles (forearms,
        // adductors) are still easy to tap.
        PROBES.forEach { (dx, dy) ->
            val px = ((x + dx) * PRECISION).toInt()
            val py = ((y + dy) * PRECISION).toInt()
            regions.firstOrNull { (_, r) -> r.contains(px, py) }?.let { return it.first }
        }
        return null
    }

    private fun build(side: BodySide): List<Pair<MuscleRegion, Region>> {
        val clip = Region(0, 0, (BodyPathData.WIDTH * PRECISION).toInt(), (BodyPathData.HEIGHT * PRECISION).toInt())
        val matrix = android.graphics.Matrix().apply { setScale(PRECISION, PRECISION) }
        return BodyGeometry.regions(side).map { (region, path) ->
            val scaled = android.graphics.Path(path.asAndroidPath()).apply { transform(matrix) }
            region to Region().apply { setPath(scaled, clip) }
        }
    }

    companion object {
        const val PRECISION = 4f
        private const val R = 6f
        private val PROBES = listOf(0f to 0f, R to 0f, -R to 0f, 0f to R, 0f to -R, R to R, -R to R, R to -R, -R to -R)
    }
}
