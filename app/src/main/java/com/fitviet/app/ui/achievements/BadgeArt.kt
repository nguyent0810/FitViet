package com.fitviet.app.ui.achievements

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitviet.app.domain.achievements.Achievement
import com.fitviet.app.domain.achievements.AchievementGroup
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrType
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** What sits in the middle of a badge: a line glyph, or a number with a small crest glyph above it. */
internal sealed interface BadgeMark {
    data class Glyph(val vector: ImageVector) : BadgeMark
    data class Numeral(val text: String, val crest: ImageVector?) : BadgeMark
}

/** The mark for [achievement]: count badges show their number, the rest a glyph of what they mean. */
internal fun badgeMark(achievement: Achievement, locale: Locale): BadgeMark {
    fun number(value: Double): String = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 }.format(value)
    return when (achievement.id) {
        "volume_1t" -> BadgeMark.Glyph(BadgeGlyphs.Scooter)
        "volume_4t" -> BadgeMark.Glyph(BadgeGlyphs.Elephant)
        "volume_12t" -> BadgeMark.Glyph(BadgeGlyphs.Bus)
        "volume_40t" -> BadgeMark.Glyph(BadgeGlyphs.RailCar)
        "volume_150t" -> BadgeMark.Glyph(BadgeGlyphs.Whale)
        "volume_400t" -> BadgeMark.Glyph(BadgeGlyphs.Jet)
        "session_5t" -> BadgeMark.Glyph(FitVietIcons.Barbell)
        "pr_first" -> BadgeMark.Glyph(FitVietIcons.Trophy)
        "pr_10" -> BadgeMark.Glyph(FitVietIcons.Bolt)
        "pr_50" -> BadgeMark.Glyph(FitVietIcons.StarFilled)
        "bench_bw", "squat_1_5bw", "deadlift_2bw" -> BadgeMark.Numeral(number(achievement.target) + "×", FitVietIcons.Barbell)
        "early_5" -> BadgeMark.Glyph(BadgeGlyphs.Sunrise)
        "late_5" -> BadgeMark.Glyph(BadgeGlyphs.Moon)
        "meals_7" -> BadgeMark.Glyph(FitVietIcons.Bowl)
        "meals_30" -> BadgeMark.Glyph(FitVietIcons.Note)
        "weigh_10" -> BadgeMark.Glyph(FitVietIcons.Scale)
        "full_week" -> BadgeMark.Glyph(FitVietIcons.Muscle)
        "tet" -> BadgeMark.Glyph(BadgeGlyphs.Blossom)
        "one_year" -> BadgeMark.Glyph(BadgeGlyphs.Laurel)
        "sessions_1" -> BadgeMark.Glyph(FitVietIcons.Play)
        else -> when (achievement.group) {
            AchievementGroup.CONSISTENCY -> BadgeMark.Numeral(number(achievement.target), FitVietIcons.Flame)
            AchievementGroup.MILESTONES -> BadgeMark.Numeral(number(achievement.target), null)
            else -> BadgeMark.Glyph(FitVietIcons.Star)
        }
    }
}

/**
 * A badge medallion drawn entirely in Compose. Each group has its own silhouette (hexagon for
 * consistency, plate for volume, shield for records, diamond for habits, rosette for milestones);
 * the tier adds rims, a dotted ring and finally a spark, and warms the lime towards gold. Locked
 * badges are a quiet outline with a progress ring around them.
 *
 * [sheen] (0..1) sweeps a highlight across an unlocked badge; pass null for none (reduced motion,
 * small sizes).
 */
@Composable
internal fun AchievementBadge(
    achievement: Achievement,
    unlocked: Boolean,
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    showRing: Boolean = true,
    sheen: Float? = null,
) {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.ROOT
    val mark = remember(achievement, locale) { badgeMark(achievement, locale) }
    val glyphPainter = rememberVectorPainter((mark as? BadgeMark.Glyph)?.vector ?: FitVietIcons.Star)
    val crestPainter = rememberVectorPainter((mark as? BadgeMark.Numeral)?.crest ?: FitVietIcons.Star)
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val ringWidth = s * 0.045f
        val r = s / 2f - if (showRing) ringWidth * 2.4f else s * 0.03f
        val c = center
        val shape = badgeShape(achievement.group, c, r)
        val tier = achievement.tier

        val markColor: Color
        if (unlocked) {
            val fill = tierColor(tier)
            drawCircle(
                brush = Brush.radialGradient(listOf(fill.copy(alpha = if (HrColors.isLight) 0.35f else 0.28f), Color.Transparent), center = c, radius = s / 2f),
                radius = s / 2f,
            )
            drawPath(
                path = shape,
                brush = Brush.linearGradient(
                    colors = listOf(lerp(fill, Color.White, 0.42f), fill, lerp(fill, DEEP_OLIVE, 0.5f)),
                    start = Offset(c.x - r, c.y - r),
                    end = Offset(c.x + r, c.y + r),
                ),
            )
            val rim = HrColors.OnAccent.copy(alpha = 0.24f)
            if (tier >= 2) drawPath(badgeShape(achievement.group, c, r * 0.85f), color = rim, style = Stroke(width = s * 0.016f))
            if (tier >= 3) {
                drawCircle(
                    color = rim,
                    radius = r * 0.7f,
                    center = c,
                    style = Stroke(width = s * 0.014f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, s * 0.045f))),
                )
            }
            clipPath(shape) {
                val band = sheen ?: 0.32f
                val x = c.x - r * 2f + band * r * 4f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = if (sheen != null) 0.45f else 0.22f), Color.White.copy(alpha = 0f)),
                        start = Offset(x - r * 0.5f, c.y - r),
                        end = Offset(x + r * 0.5f, c.y + r),
                    ),
                )
            }
            drawPath(
                path = shape,
                color = if (HrColors.isLight) HrColors.Accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.32f),
                style = Stroke(width = s * 0.014f),
            )
            if (tier >= 4) drawSpark(Offset(c.x + r * 0.62f, c.y - r * 0.62f), s * 0.07f, Color.White)
            markColor = HrColors.OnAccent
        } else {
            drawPath(shape, color = HrColors.BtnCircle)
            drawPath(shape, color = HrColors.Border, style = Stroke(width = s * 0.02f))
            if (showRing) {
                val ringRadius = s / 2f - ringWidth
                drawCircle(color = HrColors.Border, radius = ringRadius, center = c, style = Stroke(width = ringWidth))
                if (progress > 0f) {
                    drawArc(
                        color = HrColors.Accent,
                        startAngle = -90f,
                        sweepAngle = 360f * progress.coerceIn(0f, 1f),
                        useCenter = false,
                        topLeft = Offset(c.x - ringRadius, c.y - ringRadius),
                        size = Size(ringRadius * 2, ringRadius * 2),
                        style = Stroke(width = ringWidth, cap = StrokeCap.Round),
                    )
                }
            }
            markColor = HrColors.TextFaint
        }

        when (mark) {
            is BadgeMark.Glyph -> {
                val g = r * 0.95f
                translate(c.x - g / 2f, c.y - g / 2f) {
                    with(glyphPainter) { draw(Size(g, g), colorFilter = ColorFilter.tint(markColor)) }
                }
            }
            is BadgeMark.Numeral -> {
                val digits = mark.text.length
                val fontPx = r * when {
                    digits >= 4 -> 0.5f
                    digits == 3 -> 0.62f
                    else -> 0.78f
                }
                val style = TextStyle(
                    fontFamily = HrType.numericM.fontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    // Art, not reading text: sized from the badge, immune to the font-scale setting.
                    fontSize = (fontPx / density / fontScale).sp,
                    color = markColor,
                )
                val layout = textMeasurer.measure(mark.text, style)
                val crestSize = if (mark.crest != null) r * 0.42f else 0f
                val blockHeight = layout.size.height * 0.82f + crestSize
                val top = c.y - blockHeight / 2f
                if (mark.crest != null) {
                    translate(c.x - crestSize / 2f, top - crestSize * 0.1f) {
                        with(crestPainter) { draw(Size(crestSize, crestSize), colorFilter = ColorFilter.tint(markColor)) }
                    }
                }
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(c.x - layout.size.width / 2f, top + crestSize - layout.size.height * 0.09f),
                )
            }
        }
    }
}

private val DEEP_OLIVE = Color(0xFF2F4300)
private val GOLD = Color(0xFFF2C94C)

/** Lime for the first tiers, warming towards gold for the rarest. */
private fun tierColor(tier: Int): Color = when {
    tier <= 1 -> lerp(HrColors.AccentFill, Color(0xFF9FD36A), 0.35f)
    tier == 2 -> HrColors.AccentFill
    tier == 3 -> lerp(HrColors.AccentFill, GOLD, 0.35f)
    else -> lerp(HrColors.AccentFill, GOLD, 0.68f)
}

/** The silhouette for [group], centred on [c] with outer radius [r]. */
internal fun badgeShape(group: AchievementGroup, c: Offset, r: Float): Path = when (group) {
    AchievementGroup.CONSISTENCY -> roundedPolygon(regularPoints(6, c, r, -90f), r * 0.2f)
    AchievementGroup.VOLUME -> Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
    AchievementGroup.RECORDS -> roundedPolygon(
        listOf(
            Offset(c.x - r * 0.86f, c.y - r * 0.84f),
            Offset(c.x + r * 0.86f, c.y - r * 0.84f),
            Offset(c.x + r * 0.86f, c.y + r * 0.12f),
            Offset(c.x, c.y + r * 1.0f),
            Offset(c.x - r * 0.86f, c.y + r * 0.12f),
        ),
        r * 0.22f,
    )
    AchievementGroup.HABITS -> roundedPolygon(regularPoints(4, c, r * 1.04f, -90f), r * 0.26f)
    AchievementGroup.MILESTONES -> roundedPolygon(
        (0 until 24).map { i ->
            val radius = if (i % 2 == 0) r else r * 0.88f
            val angle = Math.toRadians(-90.0 + i * 15.0)
            Offset(c.x + (radius * cos(angle)).toFloat(), c.y + (radius * sin(angle)).toFloat())
        },
        r * 0.05f,
    )
}

private fun regularPoints(n: Int, c: Offset, r: Float, startDeg: Float): List<Offset> = (0 until n).map { i ->
    val angle = Math.toRadians(startDeg + i * 360.0 / n)
    Offset(c.x + (r * cos(angle)).toFloat(), c.y + (r * sin(angle)).toFloat())
}

/** A closed polygon whose corners are rounded with quadratic curves of about [radius]. */
internal fun roundedPolygon(points: List<Offset>, radius: Float): Path {
    val path = Path()
    val n = points.size
    for (i in 0 until n) {
        val prev = points[(i - 1 + n) % n]
        val cur = points[i]
        val next = points[(i + 1) % n]
        val toPrev = prev - cur
        val toNext = next - cur
        val lPrev = toPrev.getDistance()
        val lNext = toNext.getDistance()
        val rr = min(radius, min(lPrev, lNext) / 2f)
        val a = cur + toPrev * (rr / lPrev)
        val b = cur + toNext * (rr / lNext)
        if (i == 0) path.moveTo(a.x, a.y) else path.lineTo(a.x, a.y)
        path.quadraticTo(cur.x, cur.y, b.x, b.y)
    }
    path.close()
    return path
}

/** A four-point spark, the top tier's flourish. */
private fun DrawScope.drawSpark(c: Offset, r: Float, color: Color) {
    val inner = r * 0.28f
    val path = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticTo(c.x + inner * 0.3f, c.y - inner * 0.3f, c.x + r, c.y)
        quadraticTo(c.x + inner * 0.3f, c.y + inner * 0.3f, c.x, c.y + r)
        quadraticTo(c.x - inner * 0.3f, c.y + inner * 0.3f, c.x - r, c.y)
        quadraticTo(c.x - inner * 0.3f, c.y - inner * 0.3f, c.x, c.y - r)
        close()
    }
    drawPath(path, color = color.copy(alpha = 0.9f))
}
