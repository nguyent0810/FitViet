package com.fitviet.app.ui.workout.finish

import com.fitviet.app.ui.common.overlineCase
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import com.fitviet.app.feedback.HapticEvent
import androidx.compose.ui.platform.LocalDensity
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.common.rememberHrSounds
import com.fitviet.app.ui.workout.WorkoutFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.common.HrAutoShrinkText
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.share.ShareIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.Motion
import com.fitviet.app.ui.workout.PlannedSet
import com.fitviet.app.ui.workout.formatSetWeight
import com.fitviet.app.util.formatMinutesSeconds
import com.fitviet.app.util.formatVi
import com.fitviet.app.util.labelRes
import com.fitviet.app.util.sessionLabelText
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/** Test tags for the finish screen (androidTest `SessionFinishedScreenTest`). */
object FinishTags {
    const val TITLE = "finish_title"
    const val STATS = "finish_stats"
    const val PRS = "finish_prs"
    const val COMPARISON = "finish_comparison"
    const val FIRST = "finish_first"
    const val WEEK = "finish_week"
    const val FEEL = "finish_feel"
    const val SHARE = "finish_share"
    const val SAVE_TEMPLATE = "finish_save_template"
    const val HOME = "finish_home"
}

private const val COUNT_UP_MS = 1_200
private const val STEP_MS = 110L
private const val RING_MS = 900

/**
 * Plan W2-D — the ten seconds after a workout: a headline that names the moment (first workout, week
 * goal, record, or plain "XONG!"), three numbers counting up, the session's records, the comparison
 * with last time, this week's ring moving one notch, then share / save as template / home. A feel
 * rating and a note are optional. Confetti only for a record or the week goal. Sections arrive one
 * after another; with reduced motion everything is shown at once.
 *
 * Stateless apart from UI state, so the four variants can be tested with plain values.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionFinishedScreen(
    summary: FinishSummary,
    extras: FinishExtras,
    onShare: () -> Unit,
    onSaveTemplate: () -> Unit,
    onBackToHome: () -> Unit,
    onFeelChange: (SessionFeel?) -> Unit,
    onNotesChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** W2-B — newly unlocked badges, shown after the week card; renders nothing when there are none. */
    newBadges: @Composable () -> Unit = {},
) {
    val reducedMotion = rememberReducedMotion()
    val haptics = rememberHrHaptics()
    val sounds = rememberHrSounds()
    val week = extras.week
    val variant = finishVariant(extras.isFirstSession, week, summary.prs.size)
    val celebrate = extras.loaded && finishCelebrates(week, summary.prs.size)

    // W3-A — the finish moment: a confirm haptic and (sounds on, phone not silent) the "complete"
    // sound, once per screen — not again after a rotation or coming back from the share sheet.
    var finishFeedbackPlayed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!finishFeedbackPlayed) {
            finishFeedbackPlayed = true
            haptics.perform(WorkoutFeedback.finishHaptic)
            sounds.play(WorkoutFeedback.finishSound)
        }
    }

    val countUp = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) countUp.snapTo(1f) else countUp.animateTo(1f, tween(COUNT_UP_MS, easing = FastOutSlowInEasing))
    }
    val t = countUp.value

    Box(modifier = modifier.fillMaxSize().background(HrColors.BgDeep)) {
        if (celebrate && !reducedMotion) FinishConfetti(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = HrDimens.ScreenPaddingHorizontal)
                    .padding(top = 28.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Reveal(step = 0, reducedMotion = reducedMotion) { Hero(summary = summary, variant = variant) }
                Reveal(step = 1, reducedMotion = reducedMotion) { StatRow(summary = summary, t = t) }
                if (summary.prs.isNotEmpty()) {
                    Reveal(step = 2, reducedMotion = reducedMotion) { PrCard(summary) }
                }
                if (extras.isFirstSession) {
                    Reveal(step = 3, reducedMotion = reducedMotion) { FirstSessionCard() }
                } else {
                    summary.comparison?.let { comparison ->
                        Reveal(step = 3, reducedMotion = reducedMotion) { ComparisonCard(comparison) }
                    }
                }
                if (week != null) {
                    Reveal(step = 4, reducedMotion = reducedMotion) { WeekCard(week = week, reducedMotion = reducedMotion) }
                }
                com.fitviet.app.widget.WidgetPinInvite() // W2-A: one-time invite to pin the widget
                newBadges()
                if (summary.muscles.isNotEmpty()) {
                    Reveal(step = 5, reducedMotion = reducedMotion) {
                        FinishCard(title = stringResource(R.string.finish_muscles_title)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                summary.muscles.forEach { muscle ->
                                    Text(
                                        text = stringResource(muscle.labelRes()),
                                        style = HrType.labelXS,
                                        color = HrColors.TextHi,
                                        modifier = Modifier
                                            .clip(HrShapes.ButtonSmall)
                                            .background(HrColors.SurfaceInput)
                                            .border(1.dp, HrColors.Border, HrShapes.ButtonSmall)
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                if (extras.sessionUuid != null) {
                    Reveal(step = 6, reducedMotion = reducedMotion) {
                        FeelAndNotesCard(
                            feel = extras.feel,
                            initialNotes = summary.notes,
                            notesSaved = extras.notesSaved,
                            onFeelChange = onFeelChange,
                            onNotesChange = onNotesChange,
                        )
                    }
                } else if (summary.notes.isNotBlank()) {
                    FinishCard(title = stringResource(R.string.finish_notes_label)) {
                        Text(summary.notes, style = HrType.bodyS, color = HrColors.TextMid)
                    }
                }
            }
            BottomActions(
                templateSaved = summary.savedTemplateName != null,
                onShare = {
                    haptics.perform(HapticEvent.Tick)
                    onShare()
                },
                onSaveTemplate = onSaveTemplate,
                onBackToHome = onBackToHome,
            )
        }
    }
}

/** Fades and lifts a section in, [step] × [STEP_MS] after the screen opens. */
@Composable
private fun Reveal(step: Int, reducedMotion: Boolean, content: @Composable () -> Unit) {
    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            delay(step * STEP_MS)
            progress.animateTo(1f, tween(Motion.Duration.Medium4, easing = Motion.Easing.EmphasizedDecelerate))
        }
    }
    val riseBy = with(LocalDensity.current) { 16.dp.toPx() }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * riseBy
        },
    ) { content() }
}

@Composable
private fun Hero(summary: FinishSummary, variant: FinishVariant) {
    val title = when (variant) {
        FinishVariant.FIRST_SESSION -> stringResource(R.string.finish_title_first)
        FinishVariant.WEEK_MET -> stringResource(R.string.finish_title_week)
        FinishVariant.PR -> stringResource(R.string.finish_title_pr)
        FinishVariant.PLAIN -> stringResource(R.string.workout_session_finished_title)
    }
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            style = HrType.displayM,
            color = HrColors.Accent,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }.testTag(FinishTags.TITLE),
        )
        Text(
            text = sessionLabelText(summary.dayLabel),
            style = HrType.titleL,
            color = HrColors.TextHi,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
        val planNumber = summary.planNumber
        val planTotal = summary.planTotal
        if (planNumber != null && planTotal != null) {
            Text(
                text = stringResource(R.string.finish_subtitle_plan, planNumber, planTotal),
                style = HrType.bodyM,
                color = HrColors.TextMid,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun StatRow(summary: FinishSummary, t: Float) {
    Column(modifier = Modifier.fillMaxWidth().testTag(FinishTags.STATS)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (summary.isBodyweightOnly) {
                BigStat(formatVi((summary.totalReps * t).roundToInt()), stringResource(R.string.finish_stat_reps), accent = true, modifier = Modifier.weight(1.25f).fillMaxHeight())
            } else {
                BigStat(formatVi(summary.volumeKg * t), stringResource(R.string.workout_stat_volume), accent = true, modifier = Modifier.weight(1.25f).fillMaxHeight())
            }
            BigStat((summary.workingSets * t).roundToInt().toString(), stringResource(R.string.workout_stat_sets), modifier = Modifier.weight(1f).fillMaxHeight())
            BigStat(formatMinutesSeconds((summary.elapsedSeconds * t).roundToInt()), stringResource(R.string.workout_stat_time), modifier = Modifier.weight(1f).fillMaxHeight())
        }
        if (summary.kcal > 0) {
            Text(
                text = stringResource(R.string.finish_kcal_hint, summary.kcal),
                style = HrType.caption,
                color = HrColors.TextLow,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun BigStat(value: String, label: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    Column(
        modifier = modifier
            .clip(HrShapes.CardSmall)
            .background(if (accent) HrColors.SurfaceAccent else HrColors.Surface)
            .border(1.dp, if (accent) HrColors.BorderAccentDim else HrColors.Border, HrShapes.CardSmall)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 8.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        HrAutoShrinkText(
            text = value,
            maxFontSize = HrType.numericM.fontSize,
            minFontSize = HrType.MinTextSize,
            resizeKey = value.length,
            fontFamily = HrType.numericM.fontFamily,
            fontWeight = HrType.numericM.fontWeight,
            color = if (accent) HrColors.Accent else HrColors.TextHi,
        )
        Text(text = label, style = HrType.caption, color = HrColors.TextLow, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun PrCard(summary: FinishSummary) {
    FinishCard(
        title = stringResource(R.string.finish_prs_title, summary.prs.size),
        accent = true,
        modifier = Modifier.testTag(FinishTags.PRS),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            summary.prs.forEach { pr ->
                Row(
                    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(HrShapes.ButtonSmall).background(HrColors.AccentFill),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(FitVietIcons.Trophy, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        pr.exerciseName,
                        style = HrType.labelL,
                        color = HrColors.TextHi,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    )
                    Text(stringResource(R.string.workout_weight_kg, formatSetWeight(pr.weightKg)), style = HrType.titleM, color = HrColors.Accent)
                }
            }
        }
    }
}

@Composable
private fun ComparisonCard(comparison: FinishComparison) {
    FinishCard(title = stringResource(R.string.finish_compare_title), modifier = Modifier.testTag(FinishTags.COMPARISON)) {
        val steady = abs(comparison.volumeDeltaKg) < 0.5 && comparison.repsDelta == 0
        val lower = !steady && !comparison.improved
        if (steady) {
            Text(stringResource(R.string.finish_compare_steady), style = HrType.titleS, color = HrColors.TextHi)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
                DeltaValue(stringResource(R.string.finish_compare_kg, signed(comparison.volumeDeltaKg)), positive = comparison.volumeDeltaKg > 0)
                if (comparison.repsDelta != 0) {
                    DeltaValue(stringResource(R.string.finish_compare_reps, signed(comparison.repsDelta.toDouble())), positive = comparison.repsDelta > 0)
                }
            }
        }
        Text(
            text = if (lower) stringResource(R.string.finish_compare_lower) else pluralStringResource(R.plurals.finish_compare_scope, comparison.exercisesCompared, comparison.exercisesCompared),
            style = HrType.bodyXS,
            color = HrColors.TextLow,
            modifier = Modifier.padding(top = 4.dp),
        )
        if (comparison.rows.isNotEmpty()) {
            Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                comparison.rows.forEach { row ->
                    Column(modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                        Text(row.exerciseName, style = HrType.labelM, color = HrColors.TextHi, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val better = row.currentBest.isBetterThan(row.previousBest)
                        Text(
                            stringResource(
                                R.string.finish_compare_row,
                                formatSetWeight(row.previousBest.weightKg),
                                row.previousBest.reps,
                                formatSetWeight(row.currentBest.weightKg),
                                row.currentBest.reps,
                            ),
                            style = HrType.bodyS,
                            color = if (better) HrColors.Accent else HrColors.TextMid,
                        )
                    }
                }
            }
        }
    }
}

private fun PlannedSet.isBetterThan(other: PlannedSet): Boolean = weightKg > other.weightKg || (weightKg == other.weightKg && reps > other.reps)

/** "+450" / "−120" with the vi-VN grouping. Lower numbers are not red: an easy day is not a failure. */
private fun signed(value: Double): String = (if (value > 0) "+" else if (value < 0) "−" else "") + formatVi(abs(value))

@Composable
private fun DeltaValue(text: String, positive: Boolean) {
    Text(text = text, style = HrType.displayS, color = if (positive) HrColors.Accent else HrColors.TextMid)
}

@Composable
private fun FirstSessionCard() {
    FinishCard(accent = true, modifier = Modifier.testTag(FinishTags.FIRST)) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(FitVietIcons.Spark, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(stringResource(R.string.finish_first_title), style = HrType.titleS, color = HrColors.TextHi)
                Text(stringResource(R.string.finish_first_body), style = HrType.bodyS, color = HrColors.TextMid, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun WeekCard(week: FinishWeek, reducedMotion: Boolean) {
    val start = week.before.toFloat() / week.target
    val end = week.after.toFloat() / week.target
    val progress = remember { Animatable(if (reducedMotion) end else start) }
    LaunchedEffect(reducedMotion, end) {
        if (reducedMotion) {
            progress.snapTo(end)
        } else {
            delay(5 * STEP_MS + 250)
            progress.animateTo(end, tween(RING_MS, easing = FastOutSlowInEasing))
        }
    }
    val ringDescription = stringResource(R.string.finish_week_ring_description, week.after, week.target)
    FinishCard(title = stringResource(R.string.finish_week_title), accent = week.justMet, modifier = Modifier.testTag(FinishTags.WEEK)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics(mergeDescendants = true) {}) {
            Box(
                modifier = Modifier.size(84.dp).semantics { contentDescription = ringDescription },
                contentAlignment = Alignment.Center,
            ) {
                SegmentRing(segments = week.target, progress = progress.value, modifier = Modifier.fillMaxSize())
                Text("${week.after}/${week.target}", style = HrType.titleM, color = HrColors.TextHi)
            }
            Column(modifier = Modifier.padding(start = 16.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val message = when {
                    week.paused -> stringResource(R.string.finish_week_paused)
                    week.justMet -> pluralStringResource(R.plurals.finish_week_just_met, week.streakWeeks, week.streakWeeks)
                    week.alreadyMet || week.after >= week.target -> stringResource(R.string.finish_week_already_met, week.after, week.target)
                    else -> stringResource(R.string.finish_week_remaining, week.remaining.coerceAtLeast(1))
                }
                Text(message, style = HrType.labelL, color = HrColors.TextHi)
                if (week.streakWeeks > 0 && !week.justMet) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(FitVietIcons.Flame, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.finish_week_streak, week.streakWeeks), style = HrType.bodyS, color = HrColors.TextMid, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
        }
    }
}

/** A ring split into one arc per session of the week's goal; [progress] 0..1 fills them in order. */
@Composable
private fun SegmentRing(segments: Int, progress: Float, modifier: Modifier = Modifier) {
    val track = HrColors.BarDim
    val fill = HrColors.Accent
    Canvas(modifier = modifier) {
        val stroke = 9.dp.toPx()
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val count = segments.coerceIn(1, 14)
        // Round caps reach stroke/2 past each end of an arc: leave that room on top of the visible gap.
        val radius = arcSize.width / 2f
        val capDegrees = Math.toDegrees((stroke / radius).toDouble()).toFloat()
        val gap = if (count > 1) 9f + capDegrees else 0f
        val sweep = 360f / count - gap
        val filled = progress.coerceIn(0f, 1.5f) * count
        for (i in 0 until count) {
            val startAngle = -90f + i * (360f / count) + gap / 2f
            drawArc(track, startAngle, sweep, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            val part = (filled - i).coerceIn(0f, 1f)
            if (part > 0f) {
                drawArc(fill, startAngle, sweep * part, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
    }
}

@Composable
private fun FeelAndNotesCard(
    feel: SessionFeel?,
    initialNotes: String,
    notesSaved: Boolean,
    onFeelChange: (SessionFeel?) -> Unit,
    onNotesChange: (String) -> Unit,
) {
    var notes by rememberSaveable { mutableStateOf(initialNotes) }
    var showNotes by rememberSaveable { mutableStateOf(initialNotes.isNotBlank()) }
    FinishCard(modifier = Modifier.testTag(FinishTags.FEEL)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.finish_feel_title), style = HrType.titleS, color = HrColors.TextHi, modifier = Modifier.weight(1f).semantics { heading() })
            Text(stringResource(R.string.finish_feel_optional), style = HrType.caption, color = HrColors.TextLow)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SessionFeel.entries.forEach { option ->
                val selected = option == feel
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clip(HrShapes.ButtonSmall)
                        .background(if (selected) HrColors.AccentFill else HrColors.SurfaceInput)
                        .border(1.dp, if (selected) HrColors.AccentFill else HrColors.Border, HrShapes.ButtonSmall)
                        .selectable(selected = selected, role = Role.RadioButton) { onFeelChange(if (selected) null else option) }
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(option.labelRes()),
                        style = HrType.labelS,
                        color = if (selected) HrColors.OnAccent else HrColors.TextMid,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        if (!showNotes) {
            Row(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .pressScale(onClick = { showNotes = true })
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(FitVietIcons.Note, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.finish_notes_add), style = HrType.labelM, color = HrColors.Accent, modifier = Modifier.padding(start = 8.dp))
            }
        }
        AnimatedVisibility(visible = showNotes, enter = fadeIn() + expandVertically()) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                OutlinedTextField(
                    value = notes,
                    onValueChange = {
                        notes = it.take(FinishViewModel.MAX_NOTES_LENGTH)
                        onNotesChange(notes)
                    },
                    label = { Text(stringResource(R.string.finish_notes_label)) },
                    placeholder = { Text(stringResource(R.string.finish_notes_placeholder), color = HrColors.TextFaint) },
                    textStyle = HrType.bodyM.copy(color = HrColors.TextHi),
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HrColors.Accent,
                        unfocusedBorderColor = HrColors.Border,
                        cursorColor = HrColors.Accent,
                        focusedLabelColor = HrColors.Accent,
                        unfocusedLabelColor = HrColors.TextLow,
                    ),
                )
                if (notesSaved) {
                    Row(modifier = Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(FitVietIcons.Check, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(14.dp))
                        Text(stringResource(R.string.finish_notes_saved), style = HrType.caption, color = HrColors.TextLow, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
        }
    }
}

private fun SessionFeel.labelRes(): Int = when (this) {
    SessionFeel.EASY -> R.string.finish_feel_easy
    SessionFeel.GOOD -> R.string.finish_feel_good
    SessionFeel.HARD -> R.string.finish_feel_hard
}

@Composable
private fun FinishCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    accent: Boolean = false,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(if (accent) HrColors.SurfaceAccent else HrColors.Surface)
            .border(1.dp, if (accent) HrColors.BorderAccentDim else HrColors.Border, HrShapes.CardRegular)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        if (title != null) {
            Text(title.overlineCase(), style = HrType.overline, color = if (accent) HrColors.Accent else HrColors.TextLow, modifier = Modifier.padding(bottom = 8.dp).semantics { heading() })
        }
        content()
    }
}

@Composable
private fun BottomActions(templateSaved: Boolean, onShare: () -> Unit, onSaveTemplate: () -> Unit, onBackToHome: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(HrColors.BgDeep)
            .navigationBarsPadding()
            .padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = HrDimens.CtaHeight)
                .clip(HrShapes.ButtonCta)
                .background(HrColors.AccentFill)
                .pressScale(onClick = onShare)
                .testTag(FinishTags.SHARE)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(ShareIcons.Share, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.workout_share_button), style = HrType.titleM, color = HrColors.OnAccent, textAlign = TextAlign.Center)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
            OutlineAction(
                text = stringResource(if (templateSaved) R.string.wp_template_saved_short else R.string.wp_save_template),
                enabled = !templateSaved,
                onClick = onSaveTemplate,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag(FinishTags.SAVE_TEMPLATE),
            )
            OutlineAction(
                text = stringResource(R.string.workout_back_to_home),
                enabled = true,
                onClick = onBackToHome,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag(FinishTags.HOME),
            )
        }
    }
}

@Composable
private fun OutlineAction(text: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = Dimens.MinTouchTarget + 4.dp)
            .clip(HrShapes.ButtonCta)
            .border(Dimens.SelectedBorderWidth, if (enabled) HrColors.BorderAccentDim else HrColors.Border, HrShapes.ButtonCta)
            .pressScale(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = HrType.button, color = if (enabled) HrColors.Accent else HrColors.TextLow, textAlign = TextAlign.Center, maxLines = 2)
    }
}
