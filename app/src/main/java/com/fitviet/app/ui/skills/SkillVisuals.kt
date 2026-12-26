package com.fitviet.app.ui.skills

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fitviet.app.domain.skills.SkillTreeId
import com.fitviet.app.domain.skills.StepStatus
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import kotlin.math.cos
import kotlin.math.sin

/** The tree's glyph; the handstand is the standing person turned upside down. */
@Composable
internal fun SkillGlyph(tree: SkillTreeId, tint: Color, size: Dp, modifier: Modifier = Modifier) {
    Icon(
        imageVector = tree.glyph(),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size).then(if (tree == SkillTreeId.HANDSTAND) Modifier.rotate(180f) else Modifier),
    )
}

/**
 * A tree's emblem: its glyph inside a ring of one segment per step, lit for done steps and a partial
 * arc for the current step. Decorative; the caller describes the tree.
 */
@Composable
internal fun SkillEmblem(tree: SkillTreeId, steps: Int, done: Int, currentFraction: Float, size: Dp = 56.dp, complete: Boolean = false) {
    val lit = HrColors.Accent
    val dim = HrColors.BarDim
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = this.size.minDimension * 0.075f
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val gap = 10f
            val sweep = 360f / steps
            for (i in 0 until steps) {
                val start = -90f + i * sweep + gap / 2f
                val full = sweep - gap
                drawArc(dim, start, full, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                val fill = when {
                    i < done -> 1f
                    i == done -> currentFraction.coerceIn(0f, 1f)
                    else -> 0f
                }
                if (fill > 0f) {
                    drawArc(lit, start, full * fill, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
        }
        Box(
            modifier = Modifier
                .size(size * 0.66f)
                .clip(CircleShape)
                .background(if (complete) HrColors.AccentFill else HrColors.SurfaceAccent),
            contentAlignment = Alignment.Center,
        ) {
            SkillGlyph(tree, tint = if (complete) HrColors.OnAccent else HrColors.Accent, size = size * 0.36f)
        }
    }
}

/**
 * A finished tree's medallion: a lime-to-gold disc with sun rays, a rim, and the tree glyph. Locked
 * medallions are flat and faint. Decorative; the caller describes it.
 */
@Composable
internal fun SkillBadge(tree: SkillTreeId, earned: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val accent = HrColors.AccentFill
    val warm = HrColors.MacroCarb
    val rim = HrColors.Accent
    val faint = HrColors.BarDim
    val surface = HrColors.SurfaceAccent
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            if (earned) {
                // Twelve short rays around the disc.
                rotate(15f, c) {
                    for (i in 0 until 12) {
                        val a = Math.toRadians(i * 30.0)
                        val from = Offset(c.x + cos(a).toFloat() * r * 0.80f, c.y + sin(a).toFloat() * r * 0.80f)
                        val to = Offset(c.x + cos(a).toFloat() * r * 0.98f, c.y + sin(a).toFloat() * r * 0.98f)
                        drawLine(rim.copy(alpha = 0.55f), from, to, strokeWidth = r * 0.06f, cap = StrokeCap.Round)
                    }
                }
                drawCircle(Brush.linearGradient(listOf(accent, warm), start = Offset(c.x - r, c.y - r), end = Offset(c.x + r, c.y + r)), radius = r * 0.74f, center = c)
                drawCircle(rim, radius = r * 0.74f, center = c, style = Stroke(r * 0.05f))
                drawCircle(Color.White.copy(alpha = 0.35f), radius = r * 0.62f, center = c, style = Stroke(r * 0.025f))
            } else {
                drawCircle(surface, radius = r * 0.74f, center = c)
                drawCircle(faint, radius = r * 0.74f, center = c, style = Stroke(r * 0.04f))
            }
        }
        SkillGlyph(tree, tint = if (earned) HrColors.OnAccent else HrColors.TextFaint, size = size * 0.36f)
    }
}

/**
 * A step's node on the path: filled with a tick when mastered, ringed tick when passed, a progress
 * arc with a soft halo for the current step (the halo breathes unless motion is reduced), and a
 * muted number when locked.
 */
@Composable
internal fun SkillNode(status: StepStatus, number: Int, fraction: Float, size: Dp = 40.dp) {
    val reducedMotion = rememberReducedMotion()
    Box(modifier = Modifier.size(size + 12.dp), contentAlignment = Alignment.Center) {
        if (status == StepStatus.CURRENT) {
            val halo = if (reducedMotion) {
                0.5f
            } else {
                val transition = rememberInfiniteTransition(label = "skillHalo")
                val value by transition.animateFloat(0.25f, 0.75f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "skillHaloAlpha")
                value
            }
            Box(Modifier.size(size + 12.dp).clip(CircleShape).background(HrColors.Accent.copy(alpha = 0.18f * halo * 2f)))
        }
        val shape = CircleShape
        when (status) {
            StepStatus.MASTERED -> Box(
                Modifier.size(size).clip(shape).background(HrColors.AccentFill),
                contentAlignment = Alignment.Center,
            ) { Icon(FitVietIcons.Check, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(size * 0.5f)) }
            StepStatus.PASSED -> Box(
                Modifier.size(size).clip(shape).background(HrColors.Surface).border(2.dp, HrColors.BorderAccentDim, shape),
                contentAlignment = Alignment.Center,
            ) { Icon(FitVietIcons.Check, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(size * 0.45f)) }
            StepStatus.CURRENT -> Box(
                Modifier.size(size).clip(shape).background(HrColors.Surface),
                contentAlignment = Alignment.Center,
            ) {
                val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(if (reducedMotion) 0 else 700), label = "skillNodeProgress")
                CircularProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier.fillMaxSize(),
                    color = HrColors.BarDim,
                    strokeWidth = 3.dp,
                    trackColor = Color.Transparent,
                )
                CircularProgressIndicator(
                    progress = { animated },
                    modifier = Modifier.fillMaxSize(),
                    color = HrColors.Accent,
                    strokeWidth = 3.dp,
                    trackColor = Color.Transparent,
                    strokeCap = StrokeCap.Round,
                )
                Text(text = number.toString(), style = HrType.labelL, color = HrColors.TextHi)
            }
            StepStatus.LOCKED -> Box(
                Modifier.size(size).clip(shape).background(HrColors.SurfaceInput).border(1.dp, HrColors.Border, shape),
                contentAlignment = Alignment.Center,
            ) { Text(text = number.toString(), style = HrType.labelM, color = HrColors.TextFaint) }
        }
    }
}

/** A slim progress bar in the accent colour (lime in dark, deep olive in light, for contrast on white). */
@Composable
internal fun SkillProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    val reducedMotion = rememberReducedMotion()
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(if (reducedMotion) 0 else 700), label = "skillBar")
    Box(modifier = modifier.fillMaxWidth().height(6.dp).clip(HrShapes.ButtonCta).background(HrColors.BarDim)) {
        Box(Modifier.fillMaxWidth(animated).height(6.dp).clip(HrShapes.ButtonCta).background(HrColors.Accent))
    }
}

/** Lime filled call to action, at least 52 dp tall. */
@Composable
internal fun SkillPrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .pressScale(enabled = enabled, onClick = onClick)
            .clip(HrShapes.ButtonCta)
            .background(if (enabled) HrColors.AccentFill else HrColors.BarDim)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = HrType.button, color = if (enabled) HrColors.OnAccent else HrColors.TextLow, textAlign = TextAlign.Center)
    }
}

/** Outlined secondary action, same height as [SkillPrimaryButton]. */
@Composable
internal fun SkillSecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .heightIn(min = 52.dp)
            .pressScale(onClick = onClick)
            .clip(HrShapes.ButtonCta)
            .border(Dimens.SelectedBorderWidth, HrColors.BorderAccentDim, HrShapes.ButtonCta)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = HrType.button, color = HrColors.Accent, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Small rounded pill for goals ("3 × 8 lần"). */
@Composable
internal fun SkillPill(text: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    Box(
        modifier = modifier
            .clip(HrShapes.ButtonCta)
            .background(if (accent) HrColors.SurfaceAccent else HrColors.SurfaceInput)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text = text, style = HrType.labelXS, color = if (accent) HrColors.Accent else HrColors.TextMid)
    }
}

internal fun Modifier.skillCard(highlight: Boolean = false): Modifier = this
    .fillMaxWidth()
    .clip(HrShapes.CardRegular)
    .background(HrColors.Surface)
    .border(if (highlight) 1.5.dp else 1.dp, if (highlight) HrColors.BorderAccentDim else HrColors.Border, HrShapes.CardRegular)

/** Marks a clickable container as a button for TalkBack (used with merged semantics). */
internal fun Modifier.asButton(): Modifier = semantics { role = Role.Button }
