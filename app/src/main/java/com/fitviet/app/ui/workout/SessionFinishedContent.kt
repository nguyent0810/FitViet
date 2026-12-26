package com.fitviet.app.ui.workout

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitviet.app.R
import com.fitviet.app.domain.CaloriesCalculator
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.labelRes
import com.fitviet.app.ui.common.HrAutoShrinkText
import com.fitviet.app.ui.common.prBadgeLabel
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.Motion
import com.fitviet.app.util.buildSessionShareText
import com.fitviet.app.util.formatMinutesSeconds
import com.fitviet.app.util.formatVi
import com.fitviet.app.util.sessionLabelText
import com.fitviet.app.util.shareTextIntent
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val COUNT_UP_DURATION_MS = 1800
private const val TILE_STAGGER_MS = 60L
private const val CONFETTI_PARTICLE_COUNT = 140

// Falling-rain duration for the clock loop. Must cover every particle's worst-case lifetime
// (max startDelayMs 1200 + max fallDurationMs 3800 = 5000ms below), not just the nominal "~4.5s"
// from the brief — stopping the clock short of that leaves slow-drawn particles frozen mid-fall
// at whatever alpha they had when the loop exited, instead of finishing their fade-out.
private const val CONFETTI_MAX_START_DELAY_MS = 1200f
private const val CONFETTI_MAX_FALL_DURATION_MS = 3800f
private const val CONFETTI_DURATION_MS = CONFETTI_MAX_START_DELAY_MS + CONFETTI_MAX_FALL_DURATION_MS + 100f

private data class ConfettiParticle(
    val startXFraction: Float,
    val fallDurationMs: Float,
    val startDelayMs: Float,
    val driftAmplitudePx: Float,
    val rotationDegreesPerMs: Float,
    val sizePx: Float,
    val colorIndex: Int,
)

/**
 * Premium-pass Moment 3 (Gate A4, direction 1a) — session-finished summary with synced count-up
 * tiles and a falling-rain confetti backdrop. Signature unchanged from before that gate.
 *
 * Redesign Gate 4b — same deliberate-deviation call as [RestContent]'s own doc: the mock's own
 * finished screen (design HTML lines ~318-345, inside the interactive prototype) is a flat "XONG!"
 * with no confetti, but the Premium Moments handoff locks this mechanic by name ("2f Finished —
 * chốt theo 1a: confetti rơi + count-up đồng bộ") and the redesign's own motion clause protects
 * *existing* motion from being removed (README line 147). Kept, re-skinned to Hr tokens. The
 * share button opens the Android share sheet with a text summary of the session (it used to post to
 * the local-only Community feed, which is hidden until it has a real backend).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionFinishedContent(uiState: WorkoutUiState, onBackToHome: () -> Unit, onSaveTemplate: (String) -> Unit = {}) {
    val reducedMotion = rememberReducedMotion()
    val haptics = LocalHapticFeedback.current
    var showSaveTemplate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // HapticFeedbackType.Confirm isn't available in this project's Compose BOM — LongPress is
        // the closest available "meaningful moment" feel.
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    val countUp = remember { Animatable(0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            countUp.snapTo(1f)
        } else {
            countUp.animateTo(1f, tween(COUNT_UP_DURATION_MS, easing = FastOutSlowInEasing))
        }
    }

    val tileScales = remember { List(4) { Animatable(0f) } }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            tileScales.forEach { it.snapTo(1f) }
        } else {
            tileScales.forEachIndexed { index, anim ->
                launch {
                    kotlinx.coroutines.delay(index * TILE_STAGGER_MS)
                    anim.animateTo(1f, Motion.SpringBouncy)
                }
            }
        }
    }

    val t = countUp.value
    val kcalTotal = CaloriesCalculator.estimateKcal(uiState.sessionElapsedSeconds)
    val muscles = trainedMuscles(uiState)

    Box(modifier = Modifier.fillMaxSize().background(HrColors.BgDeep)) {
        // Confetti must stay a sibling of (not painted over by) the Column below.
        if (!reducedMotion) {
            ConfettiOverlay(modifier = Modifier.fillMaxSize())
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.workout_session_finished_title),
                style = HrType.displayXL,
                color = HrColors.Accent,
                textAlign = TextAlign.Center,
            )
            Text(
                text = sessionLabelText(uiState.dayLabel),
                style = HrType.titleM,
                color = HrColors.TextHi,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                text = sessionFinishedSubtitle(uiState),
                style = HrType.bodyM,
                color = HrColors.TextMid,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
            Row(modifier = Modifier.fillMaxWidth().padding(top = 20.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HrSummaryTile(
                    value = (uiState.sessionTotalSets * t).roundToInt().toString(),
                    label = stringResource(R.string.workout_stat_sets),
                    accent = true,
                    modifier = Modifier.weight(1f).fillMaxHeight().scale(tileScales[0].value),
                )
                HrSummaryTile(
                    value = formatVi(uiState.sessionTotalVolumeKg * t),
                    label = stringResource(R.string.workout_stat_volume),
                    modifier = Modifier.weight(1f).fillMaxHeight().scale(tileScales[1].value),
                )
                HrSummaryTile(
                    value = formatMinutesSeconds((uiState.sessionElapsedSeconds * t).roundToInt()),
                    label = stringResource(R.string.workout_stat_time),
                    modifier = Modifier.weight(1f).fillMaxHeight().scale(tileScales[2].value),
                )
                HrSummaryTile(
                    // Feature #10 — a rough estimate, not a precise measurement; see CaloriesCalculator's doc comment.
                    value = (kcalTotal * t).roundToInt().toString(),
                    label = stringResource(R.string.workout_stat_kcal),
                    modifier = Modifier.weight(1f).fillMaxHeight().scale(tileScales[3].value),
                )
            }
            if (uiState.sessionPrs.isNotEmpty()) {
                FinishedSection(title = stringResource(R.string.wp_finished_prs, uiState.sessionPrs.size)) {
                    uiState.sessionPrs.forEach { pr ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(FitVietIcons.Trophy, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(18.dp))
                            Text(pr.exerciseName, style = HrType.labelM, color = HrColors.TextHi, modifier = Modifier.weight(1f).padding(start = 8.dp))
                            Text(stringResource(R.string.workout_weight_kg, formatSetWeight(pr.weightKg)), style = HrType.titleS, color = HrColors.Accent)
                        }
                    }
                }
            }
            if (muscles.isNotEmpty()) {
                FinishedSection(title = stringResource(R.string.wp_finished_muscles)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        muscles.forEach { muscle ->
                            Text(
                                text = stringResource(muscle.labelRes()),
                                style = HrType.labelXS,
                                color = HrColors.TextHi,
                                modifier = Modifier
                                    .clip(HrShapes.ButtonSmall)
                                    .background(HrColors.Surface)
                                    .border(1.dp, HrColors.Border, HrShapes.ButtonSmall)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
            if (uiState.notes.isNotBlank()) {
                FinishedSection(title = stringResource(R.string.wp_finished_notes)) {
                    Text(uiState.notes, style = HrType.bodyS, color = HrColors.TextMid)
                }
            }
            val context = LocalContext.current
            val shareText = sessionShareText(uiState)
            val chooserTitle = stringResource(R.string.workout_share_chooser_title)
            Row(modifier = Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ShareSessionButton(
                    onClick = { context.startActivity(shareTextIntent(shareText, chooserTitle)) },
                    modifier = Modifier.weight(1f),
                )
                val saved = uiState.savedTemplateName != null
                SecondaryOutlineButton(
                    text = stringResource(if (saved) R.string.wp_template_saved_short else R.string.wp_save_template),
                    enabled = !saved,
                    onClick = { showSaveTemplate = true },
                    modifier = Modifier.weight(1f),
                )
            }
            com.fitviet.app.widget.WidgetPinInvite(modifier = Modifier.padding(top = 16.dp)) // W2-A, shown once
            HrPrimaryActionButton(
                text = stringResource(R.string.workout_back_to_home),
                onClick = onBackToHome,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
    if (showSaveTemplate) {
        SaveTemplateDialog(defaultName = uiState.dayLabel, onSave = onSaveTemplate, onDismiss = { showSaveTemplate = false })
    }
}

/** Muscle groups the session actually worked (exercises with at least one working set). */
private fun trainedMuscles(uiState: WorkoutUiState): List<MuscleGroup> =
    uiState.blocks.flatMap { block ->
        when (block) {
            is WorkoutBlockPlan.Straight -> listOf(block.plan.exercise to block.plan.exerciseOrder)
            is WorkoutBlockPlan.Superset -> listOf(block.plan.exerciseA to block.plan.orderA, block.plan.exerciseB to block.plan.orderB)
        }
    }
        .filter { (_, order) -> uiState.loggedFor(order).any { !it.isWarmup } }
        .mapNotNull { (exercise, _) -> MuscleGroup.entries.firstOrNull { it.name == exercise.muscleGroupCode } }
        .distinct()

@Composable
private fun FinishedSection(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(title, style = HrType.overline, color = HrColors.TextLow, modifier = Modifier.padding(bottom = 6.dp))
        content()
    }
}

@Composable
private fun SecondaryOutlineButton(text: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .pressScale(enabled = enabled, onClick = onClick)
            .clip(HrShapes.ButtonCta)
            .border(Dimens.SelectedBorderWidth, if (enabled) HrColors.BorderAccentDim else HrColors.Border, HrShapes.ButtonCta)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = HrType.button, color = if (enabled) HrColors.Accent else HrColors.TextLow, textAlign = TextAlign.Center, maxLines = 1)
    }
}

/** "Buổi N/M · chuỗi X ngày liên tiếp" when [WorkoutUiState.sessionNumberInPlan]/`sessionTotalInPlan`
 * resolved a plan row (see [WorkoutViewModel.readSessionPlanProgress]'s own doc for when they
 * don't); streak-only otherwise — there's always a streak stat to show (0 on a first-ever session),
 * so this never has a "nothing to say" case, unlike a true null-when-empty helper. */
@Composable
private fun sessionFinishedSubtitle(uiState: WorkoutUiState): String {
    val number = uiState.sessionNumberInPlan
    val total = uiState.sessionTotalInPlan
    return if (number != null && total != null) {
        stringResource(R.string.workout_session_finished_subtitle_with_plan, number, total, uiState.sessionStreakDays)
    } else {
        stringResource(R.string.workout_session_finished_subtitle_streak_only, uiState.sessionStreakDays)
    }
}

/** One [withFrameNanos] clock drives every particle's position — particles are plain data
 * (no per-particle composition state), positions are a pure function of elapsed time. */
@Composable
private fun ConfettiOverlay(modifier: Modifier = Modifier) {
    // HrColors has no multi-hue chart/macro palette (single-accent by design, see its own doc) —
    // variety here comes from alpha/lightness variants of the one accent plus a couple of neutral
    // text tokens, not a second or third hue, same reasoning as RestContent's ring gradient.
    // Review finding (Gate 4b) — Color.copy(alpha=) REPLACES alpha, it doesn't multiply, so a
    // color's own base alpha has to be tracked per-particle and combined with the fall-fade alpha
    // at draw time (see the multiply below), not baked into this list via a second .copy() here.
    val colors = listOf(HrColors.Accent, HrColors.AccentHover, HrColors.Accent, HrColors.TextHi, HrColors.BorderAccentDim)
    val baseAlphas = listOf(1f, 1f, 0.7f, 1f, 1f)
    val particles = remember {
        val random = Random(seed = 42)
        List(CONFETTI_PARTICLE_COUNT) {
            ConfettiParticle(
                startXFraction = random.nextFloat(),
                fallDurationMs = 2200f + random.nextFloat() * 1600f,
                startDelayMs = random.nextFloat() * 1200f,
                driftAmplitudePx = 20f + random.nextFloat() * 40f,
                rotationDegreesPerMs = (random.nextFloat() - 0.5f) * 0.6f,
                sizePx = 6f + random.nextFloat() * 6f,
                colorIndex = random.nextInt(colors.size),
            )
        }
    }

    var elapsedMs by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (elapsedMs < CONFETTI_DURATION_MS) {
            val now = withFrameNanos { it }
            elapsedMs = (now - startNanos) / 1_000_000f
        }
    }

    Canvas(modifier = modifier) {
        particles.forEach { particle ->
            val localElapsed = elapsedMs - particle.startDelayMs
            if (localElapsed < 0f) return@forEach
            val fallProgress = (localElapsed / particle.fallDurationMs).coerceIn(0f, 1f)
            if (fallProgress >= 1f) return@forEach

            val y = fallProgress * (size.height + particle.sizePx * 2f) - particle.sizePx
            val drift = sin(fallProgress * Math.PI.toFloat() * 2f) * particle.driftAmplitudePx
            val x = particle.startXFraction * size.width + drift
            val alpha = (1f - fallProgress).coerceIn(0f, 1f)

            rotate(degrees = localElapsed * particle.rotationDegreesPerMs, pivot = Offset(x, y)) {
                drawRect(
                    color = colors[particle.colorIndex].copy(alpha = alpha * baseAlphas[particle.colorIndex]),
                    topLeft = Offset(x - particle.sizePx / 2f, y - particle.sizePx / 2f),
                    size = androidx.compose.ui.geometry.Size(particle.sizePx, particle.sizePx),
                )
            }
        }
    }
}

/** The session summary shared through the system share sheet: day label, the four headline stats
 * (sets, kg, time, estimated kcal — the same numbers as the tiles above), the PR line when this
 * session set one, and the app sign-off. */
@Composable
private fun sessionShareText(uiState: WorkoutUiState): String {
    val kcal = CaloriesCalculator.estimateKcal(uiState.sessionElapsedSeconds)
    return buildSessionShareText(
        headline = stringResource(R.string.workout_share_text_headline, sessionLabelText(uiState.dayLabel)),
        stats = stringResource(
            R.string.workout_share_text_stats,
            uiState.sessionTotalSets,
            formatVi(uiState.sessionTotalVolumeKg),
            formatMinutesSeconds(uiState.sessionElapsedSeconds),
            kcal,
        ),
        prLine = uiState.sessionPrBadgeText?.let { prBadgeLabel(it) },
        footer = stringResource(R.string.workout_share_text_footer),
    )
}

/** Outlined secondary action (the app's established style, e.g. `RemindersScreen`'s "+ Thêm nhắc
 * nhở"). Sharing through the share sheet can be repeated, so there is no "already shared" state. */
@Composable
private fun ShareSessionButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(onClick = onClick)
            .semantics { role = Role.Button }
            .clip(HrShapes.ButtonCta)
            .border(Dimens.SelectedBorderWidth, HrColors.BorderAccentDim, HrShapes.ButtonCta)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.workout_share_button),
            style = HrType.button,
            color = HrColors.Accent,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

/** Hr-token stat tile, per the mock's own dims (20sp value/11sp label vs. the legacy `SummaryTile`'s
 * former 22sp/12sp). `internal`, not `private` — `SupersetScreens.kt` (Gate 4c) also uses this for
 * its own done-screen stat tiles, same reasoning as [HrPrimaryActionButton]'s own `internal`
 * scoping; `CommunityScreen`'s `WorkoutSharePostCard` (Gate 6a) moved here too once that legacy
 * composable's last remaining consumer was this one, so `SummaryTile` itself is now deleted. `accent` mirrors
 * that legacy composable's own parameter — the mock gives only the "Set" tile the lime value
 * color, matching `SupersetScreens.kt`'s existing `accent = true` on the same stat. */
@Composable
internal fun HrSummaryTile(value: String, label: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    Column(
        modifier = modifier
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .padding(horizontal = 6.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // One line always: a five-digit volume used to break mid-number onto a second line.
        HrAutoShrinkText(
            text = value,
            maxFontSize = 20.sp,
            minFontSize = 12.sp,
            resizeKey = value.length,
            fontFamily = HrDisplay,
            fontWeight = FontWeight.ExtraBold,
            color = if (accent) HrColors.Accent else HrColors.TextHi,
        )
        Text(
            text = label,
            fontFamily = HrBody,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = HrColors.TextLow,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
