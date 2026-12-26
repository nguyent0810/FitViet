package com.fitviet.app.ui.recap

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.domain.recap.Recap
import com.fitviet.app.domain.recap.RecapKind
import com.fitviet.app.domain.recap.VolumeComparisons
import com.fitviet.app.domain.recap.VolumeThing
import com.fitviet.app.ui.achievements.BadgeGlyphs
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.labelRes
import com.fitviet.app.util.longLabelRes
import com.fitviet.app.util.shortLabelRes
import kotlin.math.max
import kotlin.math.roundToInt

/** The story's pages, in order. Pages with nothing true to say are left out. */
enum class RecapPageKind { COVER, VOLUME, RHYTHM, TOP, RECORD, HABITS, PERSONA, SUMMARY }

fun recapPages(recap: Recap): List<RecapPageKind> = buildList {
    add(RecapPageKind.COVER)
    add(RecapPageKind.VOLUME)
    add(RecapPageKind.RHYTHM)
    if (recap.topExercises.isNotEmpty()) add(RecapPageKind.TOP)
    if (recap.biggestPr != null) add(RecapPageKind.RECORD)
    if (recap.favoriteMuscle != null || recap.usualDayPart != null) add(RecapPageKind.HABITS)
    if (recap.persona != null) add(RecapPageKind.PERSONA)
    add(RecapPageKind.SUMMARY)
}

/**
 * One story page. Used twice: on screen inside the story chrome, and on the fixed 360 × 640 dp share
 * canvas ([forShare]: no room left for chrome, brand footer added).
 *
 * [revealProgress] (0..1) drives the staggered entrance and the count-up; the screen animates it when
 * the page settles, and passes 1 under reduced motion and for share images, so numbers show still.
 */
@Composable
internal fun RecapPage(kind: RecapPageKind, recap: Recap, revealProgress: Float, inProgress: Boolean, forShare: Boolean, modifier: Modifier = Modifier) {
    val onFill = kind == RecapPageKind.PERSONA
    val ink = if (onFill) HrColors.OnAccent else HrColors.TextHi
    val inkSoft = if (onFill) HrColors.OnAccent.copy(alpha = 0.78f) else HrColors.TextMid
    val accent = if (onFill) HrColors.OnAccent else HrColors.Accent
    Box(modifier = modifier.fillMaxSize().background(pageBackground(kind))) {
        if (!onFill) GlowBlob(kind)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp)
                .padding(top = if (forShare) 40.dp else 92.dp, bottom = if (forShare) 28.dp else 96.dp),
        ) {
            val p = revealProgress
            when (kind) {
                RecapPageKind.COVER -> CoverPage(recap, p, inProgress, ink, inkSoft, accent)
                RecapPageKind.VOLUME -> VolumePage(recap, p, ink, inkSoft, accent)
                RecapPageKind.RHYTHM -> RhythmPage(recap, p, ink, inkSoft, accent)
                RecapPageKind.TOP -> TopPage(recap, p, ink, inkSoft, accent)
                RecapPageKind.RECORD -> RecordPage(recap, p, ink, inkSoft, accent)
                RecapPageKind.HABITS -> HabitsPage(recap, p, ink, inkSoft, accent)
                RecapPageKind.PERSONA -> PersonaPage(recap, p, ink, inkSoft)
                RecapPageKind.SUMMARY -> SummaryPage(recap, p, ink, inkSoft, accent)
            }
            if (forShare || kind == RecapPageKind.SUMMARY) {
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.w2c_brand_footer),
                    style = HrType.labelS,
                    color = inkSoft,
                    modifier = Modifier.reveal(p, 6),
                )
            }
        }
    }
}

@Composable
private fun pageBackground(kind: RecapPageKind): Brush {
    val start = HrColors.GradientCardStart
    val end = HrColors.BgDeep
    return when (kind) {
        RecapPageKind.PERSONA -> Brush.linearGradient(listOf(HrColors.AccentFill, androidx.compose.ui.graphics.lerp(HrColors.AccentFill, Color(0xFF7FB82A), 0.45f)))
        RecapPageKind.COVER, RecapPageKind.SUMMARY -> Brush.verticalGradient(listOf(start, end))
        RecapPageKind.VOLUME, RecapPageKind.RECORD -> Brush.linearGradient(listOf(end, start), start = Offset.Zero, end = Offset(0f, Float.POSITIVE_INFINITY))
        else -> Brush.verticalGradient(listOf(HrColors.Bg, HrColors.SurfaceAccent))
    }
}

/** A soft lime glow in a corner, placed differently per page so swiping feels like moving through space. */
@Composable
private fun GlowBlob(kind: RecapPageKind) {
    val glow = HrColors.AccentFill.copy(alpha = if (HrColors.isLight) 0.30f else 0.16f)
    Canvas(modifier = Modifier.fillMaxSize().clearAndSetSemantics { }) {
        val (fx, fy) = when (kind.ordinal % 4) {
            0 -> 0.9f to 0.12f
            1 -> 0.1f to 0.3f
            2 -> 0.85f to 0.75f
            else -> 0.15f to 0.85f
        }
        val c = Offset(size.width * fx, size.height * fy)
        drawCircle(brush = Brush.radialGradient(listOf(glow, Color.Transparent), center = c, radius = size.width * 0.75f), radius = size.width * 0.75f, center = c)
    }
}

/** Staggered rise-and-fade for the [index]-th element of a page. */
private fun Modifier.reveal(progress: Float, index: Int): Modifier = graphicsLayer {
    val local = ((progress - index * 0.1f) / 0.5f).coerceIn(0f, 1f)
    alpha = local
    translationY = (1f - local) * 24.dp.toPx()
}

/** The share of the count-up done at [progress]: numbers finish a little after the entrance. */
private fun countUp(progress: Float): Float {
    val t = (progress / 0.9f).coerceIn(0f, 1f)
    return 1f - (1f - t) * (1f - t) * (1f - t)
}

@Composable
private fun Eyebrow(text: String, color: Color, progress: Float) {
    Text(text = text.uppercase(currentUiLocale()), style = HrType.overline, color = color, modifier = Modifier.reveal(progress, 0))
}

@Composable
private fun currentUiLocale(): java.util.Locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0] ?: java.util.Locale.ROOT

/**
 * The page's hero number: 1.6× the largest numeric tier, shrunk only as far as needed so the final
 * value fits on one line (measured once on [finalText], so the count-up never changes the size).
 * Read out as [finalText] by TalkBack, never as the in-between count.
 */
@Composable
private fun BigNumber(text: String, finalText: String, color: Color, progress: Float, index: Int, style: TextStyle = HrType.numericXL) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().reveal(progress, index).clearAndSetSemantics { contentDescription = finalText }) {
        val maxWidthPx = constraints.maxWidth
        val fitted = remember(finalText, maxWidthPx, style, density) {
            var size = style.fontSize * STORY_NUMBER_SCALE
            val floor = style.fontSize * 0.8f
            while (size > floor && measurer.measure(finalText, style.copy(fontSize = size)).size.width > maxWidthPx) {
                size *= 0.92f
            }
            style.copy(fontSize = size, lineHeight = size * 1.05f)
        }
        Text(text = text, style = fitted, color = color, maxLines = 1, softWrap = false)
    }
}

private const val STORY_NUMBER_SCALE = 1.6f

@Composable
private fun Chip(text: String, color: Color, background: Color, progress: Float, index: Int) {
    Text(
        text = text,
        style = HrType.labelM,
        color = color,
        modifier = Modifier
            .reveal(progress, index)
            .clip(HrShapes.ButtonSmall)
            .background(background)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

@Composable
private fun ColumnScope.CoverPage(recap: Recap, p: Float, inProgress: Boolean, ink: Color, inkSoft: Color, accent: Color) {
    val loc = uiLocale()
    // The title names the month or year; the eyebrow adds the year for months (share images have no
    // chrome to say it) and "so far" while the period is still running.
    val parts = listOfNotNull(
        stringResource(R.string.w2c_cover_eyebrow),
        when (recap.period.kind) {
            RecapKind.WEEK -> shortDate(recap.period.start) + " – " + shortDate(recap.period.end)
            RecapKind.MONTH -> recap.period.start.year.toString()
            RecapKind.YEAR -> null
        },
        stringResource(R.string.w2c_in_progress).takeIf { inProgress },
    )
    val eyebrow = parts.joinToString(" · ")
    Eyebrow(eyebrow, accent, p)
    Spacer(Modifier.height(14.dp))
    Text(text = coverTitle(recap.period), style = HrType.displayS, color = ink, modifier = Modifier.reveal(p, 1))
    Spacer(Modifier.weight(1f))
    BigNumber(formatNumber((recap.sessions * countUp(p)).roundToInt().toDouble(), loc), formatNumber(recap.sessions.toDouble(), loc), accent, p, 2)
    Text(text = pluralStringResource(R.plurals.w2c_sessions_label, recap.sessions), style = HrType.titleL, color = ink, modifier = Modifier.reveal(p, 2))
    Spacer(Modifier.height(10.dp))
    val hours = recap.totalMinutes / 60.0
    Text(
        text = if (recap.totalMinutes > 0) {
            pluralStringResource(R.plurals.w2c_count_training_days, recap.activeDays, recap.activeDays) + " · " +
                pluralStringResource(R.plurals.w2c_count_hours_on_floor, hours.roundToInt(), formatNumber(hours, loc, 1))
        } else {
            pluralStringResource(R.plurals.w2c_count_training_days, recap.activeDays, recap.activeDays)
        },
        style = HrType.bodyM,
        color = inkSoft,
        modifier = Modifier.reveal(p, 3),
    )
    Spacer(Modifier.height(16.dp))
    val diff = recap.sessions - recap.previousSessions
    // A period still running is not compared downwards: half a week against a full one is unfair.
    val comparison = when {
        inProgress && diff < 0 -> null
        recap.previousSessions == 0 -> stringResource(R.string.w2c_vs_previous_first)
        diff > 0 -> stringResource(
            when (recap.period.kind) {
                RecapKind.MONTH -> R.string.w2c_vs_previous_more_month
                RecapKind.YEAR -> R.string.w2c_vs_previous_more_year
                RecapKind.WEEK -> R.string.w2c_vs_previous_more_week
            },
            diff,
        )
        diff == 0 -> stringResource(R.string.w2c_vs_previous_same)
        else -> pluralStringResource(R.plurals.w2c_vs_previous_less, recap.previousSessions, recap.previousSessions)
    }
    comparison?.let { Chip(it, accent, HrColors.Surface.copy(alpha = 0.6f), p, 4) }
    Spacer(Modifier.weight(0.4f))
}

@Composable
private fun ColumnScope.VolumePage(recap: Recap, p: Float, ink: Color, inkSoft: Color, accent: Color) {
    val loc = uiLocale()
    Eyebrow(stringResource(R.string.w2c_volume_eyebrow), accent, p)
    Spacer(Modifier.weight(0.6f))
    if (recap.isBodyweightOnly) {
        BigNumber(formatNumber((recap.totalReps * countUp(p)).roundToInt().toDouble(), loc), formatNumber(recap.totalReps.toDouble(), loc), accent, p, 1)
        Text(text = stringResource(R.string.w2c_reps_label), style = HrType.titleL, color = ink, modifier = Modifier.reveal(p, 1))
        Spacer(Modifier.height(16.dp))
        Text(text = stringResource(R.string.w2c_bodyweight_body), style = HrType.bodyL, color = inkSoft, modifier = Modifier.reveal(p, 2))
    } else {
        BigNumber(formatNumber(recap.totalVolumeKg * countUp(p), loc), formatNumber(recap.totalVolumeKg, loc) + " kg", accent, p, 1)
        Text(text = stringResource(R.string.w2c_volume_label), style = HrType.titleL, color = ink, modifier = Modifier.reveal(p, 1))
        val comparison = VolumeComparisons.of(recap.totalVolumeKg)
        if (comparison != null) {
            Spacer(Modifier.height(28.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.reveal(p, 2)) {
                Box(
                    modifier = Modifier.size(64.dp).clip(HrShapes.CardSmall).background(HrColors.Surface.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(imageVector = thingGlyph(comparison.thing), contentDescription = null, tint = accent, modifier = Modifier.size(40.dp))
                }
                Text(
                    text = stringResource(R.string.w2c_volume_comparison, comparisonText(comparison)),
                    style = HrType.titleM,
                    color = ink,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
    Spacer(Modifier.height(20.dp))
    Text(text = stringResource(R.string.w2c_sets_meta, formatNumber(recap.totalSets.toDouble(), loc)), style = HrType.bodyM, color = inkSoft, modifier = Modifier.reveal(p, 3))
    if (!recap.isBodyweightOnly && recap.sessions > 0) {
        Text(
            text = stringResource(R.string.w2c_volume_per_session, formatNumber(recap.totalVolumeKg / recap.sessions, loc)),
            style = HrType.bodyM,
            color = inkSoft,
            modifier = Modifier.reveal(p, 3),
        )
    }
    Spacer(Modifier.weight(1f))
}

internal fun thingGlyph(thing: VolumeThing): ImageVector = when (thing) {
    VolumeThing.SCOOTER -> BadgeGlyphs.Scooter
    VolumeThing.ELEPHANT -> BadgeGlyphs.Elephant
    VolumeThing.BUS -> BadgeGlyphs.Bus
    VolumeThing.RAIL_CAR -> BadgeGlyphs.RailCar
    VolumeThing.BLUE_WHALE -> BadgeGlyphs.Whale
    VolumeThing.JUMBO_JET -> BadgeGlyphs.Jet
}

@Composable
private fun ColumnScope.RhythmPage(recap: Recap, p: Float, ink: Color, inkSoft: Color, accent: Color) {
    Eyebrow(stringResource(R.string.w2c_rhythm_eyebrow), accent, p)
    Spacer(Modifier.weight(0.5f))
    val best = recap.bestBucketIndex?.let { recap.buckets[it] }
    if (best != null) {
        Text(
            text = stringResource(
                when (recap.period.kind) {
                    RecapKind.YEAR -> R.string.w2c_best_month
                    RecapKind.MONTH -> R.string.w2c_best_week
                    RecapKind.WEEK -> R.string.w2c_best_day
                },
            ),
            style = HrType.labelL,
            color = inkSoft,
            modifier = Modifier.reveal(p, 1),
        )
        val bestLabel = when (recap.period.kind) {
            RecapKind.YEAR -> stringResource(best.start.month.labelRes())
            RecapKind.MONTH -> shortDate(best.start) + " – " + shortDate(best.start.plusDays(6))
            RecapKind.WEEK -> stringResource(best.start.dayOfWeek.longLabelRes())
        }
        Text(text = bestLabel, style = HrType.displayS, color = ink, modifier = Modifier.reveal(p, 1))
        Text(text = pluralStringResource(R.plurals.w2c_count_workouts, best.sessions, best.sessions), style = HrType.titleM, color = accent, modifier = Modifier.reveal(p, 2))
    }
    Spacer(Modifier.height(28.dp))
    RhythmChart(recap, p, accent, inkSoft, modifier = Modifier.reveal(p, 3))
    Spacer(Modifier.height(24.dp))
    // A streak counted inside a single week says nothing (and "0" would contradict Home's streak).
    if (recap.period.kind != RecapKind.WEEK) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.reveal(p, 4)) {
            Icon(imageVector = FitVietIcons.Flame, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Text(
                text = if (recap.longestWeekStreak > 0) pluralStringResource(R.plurals.w2c_streak_line, recap.longestWeekStreak, recap.longestWeekStreak) else stringResource(R.string.w2c_streak_none),
                style = HrType.bodyL,
                color = ink,
            )
        }
    }
    Spacer(Modifier.weight(1f))
}

@Composable
private fun RhythmChart(recap: Recap, p: Float, accent: Color, labelColor: Color, modifier: Modifier = Modifier) {
    val buckets = recap.buckets
    val maxSessions = max(1, buckets.maxOfOrNull { it.sessions } ?: 1)
    val dim = HrColors.BarDim
    val bestIndex = recap.bestBucketIndex
    val grow = countUp(p)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp).clearAndSetSemantics { }) {
            val n = buckets.size
            val gap = size.width * 0.025f
            val barWidth = (size.width - gap * (n - 1)) / n
            buckets.forEachIndexed { i, bucket ->
                val h = if (bucket.sessions == 0) 4.dp.toPx() else (size.height * bucket.sessions / maxSessions * grow).coerceAtLeast(4.dp.toPx())
                drawRoundRect(
                    color = if (i == bestIndex) accent else if (bucket.sessions > 0) accent.copy(alpha = 0.45f) else dim,
                    topLeft = Offset(i * (barWidth + gap), size.height - h),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(barWidth * 0.3f, barWidth * 0.3f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth().clearAndSetSemantics { }) {
            buckets.forEachIndexed { i, bucket ->
                val label = when (recap.period.kind) {
                    RecapKind.YEAR -> bucket.start.monthValue.toString()
                    RecapKind.MONTH -> shortDate(bucket.start)
                    RecapKind.WEEK -> stringResource(bucket.start.dayOfWeek.shortLabelRes())
                }
                val show = recap.period.kind != RecapKind.YEAR || i % 2 == 0 || i == bestIndex
                Text(
                    text = if (show) label else "",
                    style = HrType.caption,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}


@Composable
private fun ColumnScope.TopPage(recap: Recap, p: Float, ink: Color, inkSoft: Color, accent: Color) {
    Eyebrow(stringResource(R.string.w2c_top_eyebrow), accent, p)
    Spacer(Modifier.height(14.dp))
    Text(text = stringResource(R.string.w2c_top_title), style = HrType.headlineL, color = ink, modifier = Modifier.reveal(p, 1))
    Spacer(Modifier.weight(0.5f))
    recap.topExercises.forEachIndexed { index, tally ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
                .reveal(p, 2 + index)
                .semantics(mergeDescendants = true) { },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(text = "${index + 1}", style = HrType.numericL, color = if (index == 0) accent else inkSoft, modifier = Modifier.width(44.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exerciseName(recap.exerciseInfo[tally.exerciseId]),
                    style = HrType.titleM,
                    color = ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(text = pluralStringResource(R.plurals.w2c_count_workouts, tally.sessions, tally.sessions) + " · " + pluralStringResource(R.plurals.w2c_count_sets, tally.sets, tally.sets), style = HrType.bodyS, color = inkSoft)
            }
        }
    }
    Spacer(Modifier.weight(1f))
}

@Composable
private fun ColumnScope.RecordPage(recap: Recap, p: Float, ink: Color, inkSoft: Color, accent: Color) {
    val loc = uiLocale()
    val pr = recap.biggestPr ?: return
    Eyebrow(stringResource(R.string.w2c_pr_eyebrow), accent, p)
    Spacer(Modifier.weight(0.5f))
    Icon(imageVector = FitVietIcons.Trophy, contentDescription = null, tint = accent, modifier = Modifier.size(56.dp).reveal(p, 1))
    Spacer(Modifier.height(16.dp))
    Text(
        text = exerciseName(recap.exerciseInfo[pr.exerciseId]),
        style = HrType.headlineL,
        color = ink,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.reveal(p, 1),
    )
    Spacer(Modifier.height(8.dp))
    val weight = pr.weightKg * countUp(p)
    BigNumber("${formatNumber(weight, loc, 1)} kg", "${formatNumber(pr.weightKg, loc, 1)} kg", accent, p, 2)
    Spacer(Modifier.height(12.dp))
    if (pr.gainKg > 0 && pr.previousBestKg > 0) {
        Chip(stringResource(R.string.w2c_pr_gain, formatNumber(pr.gainKg, loc, 1)), accent, HrColors.Surface.copy(alpha = 0.6f), p, 3)
        Spacer(Modifier.height(16.dp))
    }
    Text(text = pluralStringResource(R.plurals.w2c_pr_count, recap.prCount, recap.prCount), style = HrType.bodyL, color = inkSoft, modifier = Modifier.reveal(p, 4))
    Spacer(Modifier.weight(1f))
}

@Composable
private fun ColumnScope.HabitsPage(recap: Recap, p: Float, ink: Color, inkSoft: Color, accent: Color) {
    Eyebrow(stringResource(R.string.w2c_habit_eyebrow), accent, p)
    Spacer(Modifier.weight(0.5f))
    recap.favoriteMuscle?.let { muscle ->
        Column(modifier = Modifier.reveal(p, 1).semantics(mergeDescendants = true) { }) {
            Text(text = stringResource(R.string.w2c_muscle_title), style = HrType.labelL, color = inkSoft)
            Text(text = stringResource(muscle.labelRes()), style = HrType.displayS, color = ink)
            Text(
                text = stringResource(R.string.w2c_muscle_share, (recap.favoriteMuscleShare * 100).roundToInt()),
                style = HrType.titleM,
                color = accent,
            )
        }
        Spacer(Modifier.height(36.dp))
    }
    recap.usualDayPart?.let { part ->
        Column(modifier = Modifier.reveal(p, 2).semantics(mergeDescendants = true) { }) {
            Text(text = stringResource(R.string.w2c_time_title), style = HrType.labelL, color = inkSoft)
            Text(text = stringResource(R.string.w2c_time_value, stringResource(part.labelRes())), style = HrType.headlineL, color = ink)
            recap.usualWeekday?.let { day ->
                Spacer(Modifier.height(6.dp))
                Text(text = stringResource(R.string.w2c_weekday_value, stringResource(day.longLabelRes())), style = HrType.bodyL, color = inkSoft)
            }
        }
    }
    Spacer(Modifier.weight(1f))
}

@Composable
private fun ColumnScope.PersonaPage(recap: Recap, p: Float, ink: Color, inkSoft: Color) {
    val persona = recap.persona ?: return
    Eyebrow(stringResource(R.string.w2c_persona_eyebrow), ink, p)
    Spacer(Modifier.weight(0.6f))
    Icon(
        imageVector = FitVietIcons.Spark,
        contentDescription = null,
        tint = ink,
        modifier = Modifier
            .size(72.dp)
            .reveal(p, 1)
            .graphicsLayer {
                val s = 0.6f + 0.4f * countUp(p)
                scaleX = s
                scaleY = s
                rotationZ = (1f - countUp(p)) * -30f
            },
    )
    Spacer(Modifier.height(20.dp))
    Text(text = stringResource(persona.titleRes()), style = HrType.displayM, color = ink, modifier = Modifier.reveal(p, 2))
    Spacer(Modifier.height(16.dp))
    Text(text = personaBody(persona, recap.prCount), style = HrType.bodyL, color = inkSoft, modifier = Modifier.reveal(p, 3))
    Spacer(Modifier.weight(1f))
}

@Composable
private fun ColumnScope.SummaryPage(recap: Recap, p: Float, ink: Color, inkSoft: Color, accent: Color) {
    val loc = uiLocale()
    Eyebrow(stringResource(R.string.w2c_summary_eyebrow) + " · " + periodLabel(recap.period), accent, p)
    Spacer(Modifier.height(12.dp))
    Text(text = coverTitle(recap.period), style = HrType.headlineL, color = ink, modifier = Modifier.reveal(p, 1))
    recap.persona?.let {
        Spacer(Modifier.height(4.dp))
        Text(text = stringResource(it.titleRes()), style = HrType.titleS, color = accent, modifier = Modifier.reveal(p, 1))
    }
    Spacer(Modifier.height(24.dp))
    val tiles = buildList {
        add(stringResource(R.string.w2c_summary_sessions) to formatNumber(recap.sessions.toDouble(), loc))
        if (recap.isBodyweightOnly) {
            add(stringResource(R.string.w2c_summary_reps) to formatNumber(recap.totalReps.toDouble(), loc))
        } else {
            add(stringResource(R.string.w2c_summary_volume) to stringResource(R.string.w2c_tonnes, formatNumber(recap.totalVolumeKg / 1000.0, loc, 1)))
        }
        if (recap.totalMinutes > 0) add(stringResource(R.string.w2c_summary_hours) to formatNumber(recap.totalMinutes / 60.0, loc, 0))
        add(stringResource(R.string.w2c_summary_records) to formatNumber(recap.prCount.toDouble(), loc))
        if (recap.period.kind != RecapKind.WEEK) add(stringResource(R.string.w2c_summary_streak) to formatNumber(recap.longestWeekStreak.toDouble(), loc))
    }
    tiles.chunked(2).forEachIndexed { row, pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp).reveal(p, 2 + row)) {
            pair.forEach { (label, value) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(HrShapes.CardSmall)
                        .background(HrColors.Surface.copy(alpha = 0.75f))
                        .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .semantics(mergeDescendants = true) { },
                ) {
                    Text(text = value, style = HrType.numericM, color = accent, maxLines = 1)
                    Text(text = label, style = HrType.caption, color = inkSoft, maxLines = 1)
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    recap.topExercises.firstOrNull()?.let { top ->
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.w2c_summary_top, exerciseName(recap.exerciseInfo[top.exerciseId])),
            style = HrType.bodyS,
            color = inkSoft,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.reveal(p, 5),
        )
    }
}

/** Drives a page's [RecapPage.revealProgress]: 0→1 once the page is current, instantly with reduced motion. */
@Composable
internal fun rememberReveal(active: Boolean, reducedMotion: Boolean): Float {
    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(active, reducedMotion) {
        when {
            reducedMotion -> progress.snapTo(1f)
            active -> progress.animateTo(1f, tween(durationMillis = 1300, easing = FastOutSlowInEasing))
            else -> progress.snapTo(0f)
        }
    }
    return progress.value
}
