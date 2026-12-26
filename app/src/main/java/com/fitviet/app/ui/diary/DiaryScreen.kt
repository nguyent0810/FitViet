package com.fitviet.app.ui.diary

import android.graphics.Bitmap
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ProgressPhotoEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.MuscleGroupWorkload
import com.fitviet.app.domain.PersonalRecordTrend
import com.fitviet.app.domain.ProgressRange
import com.fitviet.app.domain.TrendBucket
import com.fitviet.app.domain.TrendBucketSize
import com.fitviet.app.domain.WeekSummary
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.share.RecordShareSheet
import com.fitviet.app.ui.share.SharePr
import com.fitviet.app.ui.share.ShareIcons
import com.fitviet.app.ui.common.RangePills
import com.fitviet.app.ui.common.charts.ChartScale
import com.fitviet.app.ui.common.charts.HrBarChart
import com.fitviet.app.ui.common.charts.HrLineChart
import com.fitviet.app.ui.common.charts.HrSparkline
import com.fitviet.app.ui.common.entranceFade
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.profile.MetricChips
import com.fitviet.app.ui.profile.MetricLineChart
import com.fitviet.app.ui.profile.MetricReadingGrid
import com.fitviet.app.ui.profile.UpdateMeasurementSheet
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.formatCompactKg
import com.fitviet.app.util.formatOneDecimal
import com.fitviet.app.util.formatVi
import com.fitviet.app.util.isoWeekNumber
import com.fitviet.app.util.labelRes
import com.fitviet.app.util.sessionLabelText
import com.fitviet.app.util.shortLabelRes
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

private val RANGE_OPTIONS = listOf(
    ProgressRange.FOUR_WEEKS to R.string.progress_range_4w,
    ProgressRange.TWELVE_WEEKS to R.string.progress_range_12w,
    ProgressRange.ALL to R.string.progress_range_all,
)

/**
 * The "Tiến độ" (Progress) tab, redesigned as a hub (plan §4, W3): this week at a glance, volume trend,
 * personal records with estimated-1RM trends, muscle balance, body (measurements, chart, photos) and
 * history. One range selector (4 / 12 weeks / all) drives every windowed section; the queries behind
 * it are bounded to that window (see ProgressRepository).
 *
 * Empty states: nothing renders below the header until the first read ([ProgressUiState.isLoaded]).
 * A user with no sessions and no body data gets one [HrEmptyState] with "Bắt đầu buổi tập"; with body
 * data but no sessions, the training sections collapse into one compact empty card and the body
 * section still shows.
 */
@Composable
fun DiaryScreen(
    viewModel: DiaryViewModel,
    onOpenCalendar: () -> Unit,
    onOpenWeeklyRecap: () -> Unit,
    onOpenExercise: (Long) -> Unit,
    onOpenPhotos: () -> Unit,
    loadThumbnail: suspend (String) -> Bitmap?,
    onStartWorkout: () -> Unit = {},
    /** W2-B/W2-C entry row (Thành tựu · Tổng kết), shown under this week's card. */
    highlights: @Composable () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(HrColors.Bg),
        contentPadding = PaddingValues(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.SectionGapLarge),
    ) {
        item(key = "header") { ProgressHeader(onOpenCalendar = onOpenCalendar) }
        if (!state.isLoaded) return@LazyColumn
        if (!state.hasAnySession && !state.hasBodyData) {
            item(key = "empty") {
                HrEmptyState(
                    title = stringResource(R.string.diary_empty_title),
                    body = stringResource(R.string.progress_empty_body),
                    icon = FitVietIcons.Progress,
                    actionLabel = stringResource(R.string.diary_empty_action),
                    onAction = onStartWorkout,
                    modifier = Modifier.card(),
                )
            }
            item(key = "empty_body") {
                SecondaryAction(label = stringResource(R.string.progress_add_measurement), onClick = viewModel::openMeasurementSheet)
            }
        } else {
            item(key = "range") {
                RangePills(options = RANGE_OPTIONS, selected = state.range, onSelect = viewModel::selectRange)
            }
            if (state.hasAnySession) {
                item(key = "week") { ThisWeekCard(summary = state.weekSummary, onOpenWeeklyRecap = onOpenWeeklyRecap) }
                item(key = "highlights") { highlights() }
                item(key = "heat") { HeatCalendarCard(heatmap = state.heatmap, selectedDate = state.selectedHeatDate, onSelectDay = viewModel::selectHeatDay) }
                item(key = "volume") {
                    VolumeTrendCard(
                        buckets = state.volumeTrend,
                        selectedIndex = state.selectedBucketIndex ?: state.volumeTrend.lastIndex,
                        onSelect = viewModel::selectBucket,
                    )
                }
                item(key = "records") { PersonalRecordsCard(records = state.personalRecords, weekStreak = state.weekSummary.weekStreak, onOpenExercise = onOpenExercise) }
                item(key = "muscles") {
                    MuscleMapCard(
                        data = state.muscleMap,
                        mode = state.muscleMapMode,
                        onModeChange = viewModel::selectMuscleMapMode,
                        selected = state.selectedRegion,
                        onSelect = viewModel::selectRegion,
                        onOpenExercise = onOpenExercise,
                    )
                }
            } else {
                item(key = "training_empty") {
                    HrEmptyState(
                        title = stringResource(R.string.progress_training_empty_title),
                        body = stringResource(R.string.progress_training_empty_body),
                        actionLabel = stringResource(R.string.diary_empty_action),
                        onAction = onStartWorkout,
                        compact = true,
                        modifier = Modifier.card(),
                    )
                }
            }
            item(key = "body") {
                BodyCard(
                    state = state,
                    onUpdate = viewModel::openMeasurementSheet,
                    onSelectMetric = viewModel::selectMetric,
                    onOpenPhotos = onOpenPhotos,
                    loadThumbnail = loadThumbnail,
                )
            }
            if (state.hasAnySession) {
                item(key = "history") { HistoryCard(sessions = state.recentSessions, onOpenCalendar = onOpenCalendar, onOpenWeeklyRecap = onOpenWeeklyRecap) }
            }
        }
    }

    if (state.showMeasurementSheet) {
        UpdateMeasurementSheet(
            prefill = null,
            isEditing = false,
            onSave = viewModel::saveMeasurement,
            onDismiss = viewModel::dismissMeasurementSheet,
        )
    }
}

@Composable
private fun Modifier.card(): Modifier = this
    .fillMaxWidth()
    .clip(HrShapes.CardRegular)
    .background(HrColors.Surface)
    .border(1.dp, HrColors.Border, HrShapes.CardRegular)

@Composable
internal fun CardColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .entranceFade()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            // Less on top: the title row is already 48dp tall for its link's touch target.
            .padding(start = Dimens.CardPaddingLarge, end = Dimens.CardPaddingLarge, top = 8.dp, bottom = Dimens.CardPaddingLarge)
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

@Composable
internal fun CardTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = HrType.labelL,
            fontWeight = FontWeight.Bold,
            color = HrColors.TextHi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing?.invoke()
    }
}

@Composable
private fun TextLink(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = HrType.labelS, color = HrColors.Accent, maxLines = 1)
    }
}

@Composable
private fun SecondaryAction(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonCta)
            .border(Dimens.SelectedBorderWidth, HrColors.BorderAccentDim, HrShapes.ButtonCta)
            .pressScale(onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = HrType.labelM, color = HrColors.Accent)
    }
}

@Composable
private fun ProgressHeader(onOpenCalendar: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.progress_title),
                style = HrType.headlineM,
                color = HrColors.TextHi,
                modifier = Modifier.semantics { heading() },
            )
            Text(text = stringResource(R.string.progress_subtitle), style = HrType.bodyXS, color = HrColors.TextLow)
        }
        Box(
            modifier = Modifier
                .heightIn(min = Dimens.MinTouchTarget)
                .clip(HrShapes.ButtonSmall)
                .background(HrColors.Surface)
                .border(1.dp, HrColors.Border, HrShapes.ButtonSmall)
                .clickable(role = Role.Button, onClick = onOpenCalendar)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = stringResource(R.string.calendar_open_button), style = HrType.labelS, color = HrColors.TextMid)
        }
    }
}

// ---------------------------------------------------------------- This week

@Composable
private fun ThisWeekCard(summary: WeekSummary, onOpenWeeklyRecap: () -> Unit) {
    val reducedMotion = rememberReducedMotion()
    val sweep by animateFloatAsState(
        targetValue = summary.goalFraction,
        animationSpec = if (reducedMotion) tween(0) else tween(900),
        label = "weekGoal",
    )
    val goalText = stringResource(R.string.progress_week_sessions, summary.sessions, summary.goal)
    CardColumn {
        CardTitle(text = stringResource(R.string.progress_week_title)) {
            TextLink(text = stringResource(R.string.diary_open_weekly_recap), onClick = onOpenWeeklyRecap)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            val ringDescription = stringResource(R.string.progress_week_ring_cd, summary.sessions, summary.goal)
            Box(
                modifier = Modifier.size(96.dp).clearAndSetSemantics { contentDescription = ringDescription },
                contentAlignment = Alignment.Center,
            ) {
                val track = HrColors.BarDim
                val accent = HrColors.Accent
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 9.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(track, -90f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    if (sweep > 0f) {
                        drawArc(accent, -90f, 360f * sweep, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = goalText, style = HrType.numericS, color = HrColors.TextHi)
                    Text(text = stringResource(R.string.progress_week_sessions_label), style = HrType.caption, color = HrColors.TextLow)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WeekStat(label = stringResource(R.string.progress_week_volume), value = stringResource(R.string.progress_kg, formatCompactKg(summary.volumeKg)))
                WeekStat(label = stringResource(R.string.progress_week_time), value = stringResource(R.string.diary_minutes, summary.minutes))
                WeekStat(
                    label = stringResource(R.string.progress_week_streak),
                    value = pluralStringResource(R.plurals.progress_week_streak_value, summary.weekStreak, summary.weekStreak),
                    highlight = summary.weekStreak >= 2,
                )
            }
        }
        val message = when {
            summary.sessions >= summary.goal -> stringResource(R.string.progress_week_goal_met)
            summary.sessions == 0 -> stringResource(R.string.progress_week_goal_none)
            else -> pluralStringResource(R.plurals.progress_week_goal_left, summary.goal - summary.sessions, summary.goal - summary.sessions)
        }
        Text(
            text = message,
            style = HrType.bodyS,
            color = if (summary.sessions >= summary.goal) HrColors.Accent else HrColors.TextMid,
            modifier = Modifier
                .fillMaxWidth()
                .clip(HrShapes.ButtonSmall)
                .background(HrColors.SurfaceInput)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun WeekStat(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = HrType.bodyS, color = HrColors.TextLow, modifier = Modifier.weight(1f), maxLines = 1)
        Text(text = value, style = HrType.labelM, color = if (highlight) HrColors.Accent else HrColors.TextHi, maxLines = 1)
    }
}

// ---------------------------------------------------------------- Volume trend

@Composable
private fun bucketLabel(bucket: TrendBucket): String = when (bucket.size) {
    TrendBucketSize.WEEK -> stringResource(R.string.diary_week_label, bucket.start.isoWeekNumber())
    TrendBucketSize.MONTH -> stringResource(R.string.progress_month_label, bucket.start.monthValue, bucket.start.year % 100)
}

@Composable
private fun VolumeTrendCard(buckets: List<TrendBucket>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    val selected = buckets.getOrNull(selectedIndex)
    val total = buckets.sumOf { it.volumeKg }
    val values = buckets.map { it.volumeKg }
    val labels = buckets.map { bucketLabel(it) }
    CardColumn {
        CardTitle(text = stringResource(R.string.progress_volume_title))
        if (selected != null) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = stringResource(R.string.progress_kg, formatVi(selected.volumeKg)), style = HrType.numericM, color = HrColors.TextHi)
                Text(
                    text = bucketLabel(selected) + " · " + pluralStringResource(R.plurals.progress_sessions_count, selected.sessions, selected.sessions),
                    style = HrType.bodyS,
                    color = HrColors.TextLow,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }
        val average = if (buckets.isEmpty()) 0.0 else total / buckets.size
        val best = buckets.maxByOrNull { it.volumeKg }
        // W2-H: one sentence that says what the chart means, for the selected bucket vs the others.
        val insight = selected?.let { sel ->
            val others = values.filterIndexed { i, _ -> i != selectedIndex }
            val pct = ChartScale.percentVsAverage(sel.volumeKg, others)
            when {
                pct == null || sel.volumeKg <= 0 -> null
                pct >= 5 -> stringResource(R.string.w2h_volume_above, bucketLabel(sel), pct)
                pct <= -5 -> stringResource(R.string.w2h_volume_below, bucketLabel(sel), -pct)
                else -> stringResource(R.string.w2h_volume_level, bucketLabel(sel))
            }
        }
        val description = if (best != null && best.volumeKg > 0) {
            stringResource(R.string.progress_volume_cd, buckets.size, formatVi(total), bucketLabel(best), formatVi(best.volumeKg)) + (insight?.let { " $it" } ?: "")
        } else {
            stringResource(R.string.progress_volume_cd_empty)
        }
        HrBarChart(
            values = values,
            xLabels = labels,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            description = description,
        )
        if (insight != null) InsightLine(text = insight)
        Text(
            text = stringResource(R.string.progress_volume_footer, formatVi(total), formatVi(average)),
            style = HrType.bodyXS,
            color = HrColors.TextLow,
        )
    }
}

/** The one-sentence conclusion under a chart (W2-H). */
@Composable
private fun InsightLine(text: String, accent: Boolean = false) {
    Text(
        text = text,
        style = HrType.bodyS,
        color = if (accent) HrColors.Accent else HrColors.TextMid,
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.SurfaceInput)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

// ---------------------------------------------------------------- Records

@Composable
private fun PersonalRecordsCard(records: List<PersonalRecordTrend>, weekStreak: Int, onOpenExercise: (Long) -> Unit) {
    // The record whose share card is open; null = sheet closed.
    var sharing by remember { mutableStateOf<PersonalRecordTrend?>(null) }
    sharing?.let { record ->
        RecordShareSheet(
            record = SharePr(exerciseName = record.name, weightKg = record.maxWeightKg),
            date = record.points.lastOrNull()?.date ?: java.time.LocalDate.now(),
            weekStreak = weekStreak,
            onDismiss = { sharing = null },
        )
    }
    CardColumn {
        CardTitle(text = stringResource(R.string.diary_pr_title))
        if (records.isEmpty()) {
            Text(text = stringResource(R.string.diary_pr_empty), style = HrType.bodyS, color = HrColors.TextLow)
        } else {
            Text(text = stringResource(R.string.progress_pr_hint), style = HrType.bodyXS, color = HrColors.TextLow)
            records.filter { it.points.size >= 3 }.maxByOrNull { it.points.size }?.let { FeaturedRecordChart(it) }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                records.forEach { record -> PersonalRecordRow(record = record, onClick = { onOpenExercise(record.exerciseId) }, onShare = { sharing = record }) }
            }
        }
    }
}

/** W2-H — the most-trained lift's estimated-1RM line, its best point labelled on the chart. */
@Composable
private fun FeaturedRecordChart(record: PersonalRecordTrend) {
    val values = record.points.map { it.e1rmKg }
    val best = values.indices.maxByOrNull { values[it] } ?: return
    val change = values.last() - values.first()
    val insight = when {
        change > 0.05 -> stringResource(R.string.w2h_pr_up, record.name, formatOneDecimal(change))
        change < -0.05 -> stringResource(R.string.w2h_pr_down, record.name, formatOneDecimal(-change))
        else -> stringResource(R.string.w2h_pr_flat, record.name)
    }
    val description = stringResource(
        R.string.w2h_pr_chart_cd,
        record.name,
        pluralStringResource(R.plurals.progress_sessions_count, values.size, values.size),
        formatOneDecimal(values.first()),
        formatOneDecimal(values.last()),
        formatOneDecimal(values[best]),
    ) + " " + insight
    val first = record.points.first().date
    val last = record.points.last().date
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.w2h_pr_chart_title, record.name),
            style = HrType.labelM,
            color = HrColors.TextHi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        HrLineChart(
            values = values,
            startLabel = stringResource(R.string.w2h_short_date, first.dayOfMonth, first.monthValue),
            endLabel = stringResource(R.string.w2h_short_date, last.dayOfMonth, last.monthValue),
            description = description,
            prIndex = best,
            prLabel = stringResource(R.string.w2h_pr_label, formatOneDecimal(values[best])),
        )
        InsightLine(text = insight, accent = change > 0.05)
    }
}

@Composable
private fun PersonalRecordRow(record: PersonalRecordTrend, onClick: () -> Unit, onShare: () -> Unit) {
    val change = record.e1rmChangeKg
    val changeText = when {
        change == null -> null
        abs(change) < 0.05 -> stringResource(R.string.progress_pr_change_flat)
        change > 0 -> stringResource(R.string.progress_pr_change_up, formatOneDecimal(change))
        else -> stringResource(R.string.progress_pr_change_down, formatOneDecimal(-change))
    }
    val rising = change != null && change > 0.05
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(HrShapes.ButtonSmall)
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.progress_pr_open), onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = record.name, style = HrType.labelM, color = HrColors.TextHi, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val e1rm = record.bestE1rmKg
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (e1rm != null) stringResource(R.string.progress_pr_e1rm, formatOneDecimal(e1rm)) else stringResource(R.string.progress_pr_not_in_range),
                    style = HrType.caption,
                    color = HrColors.TextLow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (changeText != null) {
                    Text(
                        text = changeText,
                        style = HrType.caption,
                        fontWeight = FontWeight.Bold,
                        color = if (rising) HrColors.Accent else HrColors.TextLow,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(HrShapes.ButtonSmall)
                            .background(if (rising) HrColors.SurfaceAccent else HrColors.SurfaceInput)
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = stringResource(R.string.progress_kg, formatOneDecimal(record.maxWeightKg)), style = HrType.titleS, color = HrColors.Accent, maxLines = 1)
            HrSparkline(values = record.points.map { it.e1rmKg }, modifier = Modifier.width(56.dp).height(18.dp))
        }
        val shareLabel = stringResource(R.string.w2h_share_record)
        Box(
            modifier = Modifier
                // Bleeds into the card's end padding so the record text keeps its room.
                .offset(x = 10.dp)
                .size(Dimens.MinTouchTarget)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClickLabel = shareLabel, onClick = onShare)
                .semantics { contentDescription = shareLabel },
            contentAlignment = Alignment.Center,
        ) {
            Icon(ShareIcons.Share, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(18.dp))
        }
    }
}

// ---------------------------------------------------------------- Body

@Composable
private fun BodyCard(
    state: ProgressUiState,
    onUpdate: () -> Unit,
    onSelectMetric: (com.fitviet.app.domain.BodyMetric) -> Unit,
    onOpenPhotos: () -> Unit,
    loadThumbnail: suspend (String) -> Bitmap?,
) {
    CardColumn {
        CardTitle(text = stringResource(R.string.progress_body_title)) {
            TextLink(text = stringResource(R.string.profile_update_cta), onClick = onUpdate)
        }
        if (state.latestReadings.isEmpty()) {
            Text(
                text = stringResource(R.string.profile_measurements_empty),
                style = HrType.bodyS,
                color = HrColors.TextLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HrShapes.ButtonSmall)
                    .background(HrColors.SurfaceInput)
                    .clickable(role = Role.Button, onClick = onUpdate)
                    .padding(14.dp),
            )
        } else {
            MetricReadingGrid(readings = state.latestReadings)
            if (state.availableMetrics.size > 1) {
                MetricChips(metrics = state.availableMetrics, selected = state.bodyMetric, onSelect = onSelectMetric)
            }
            when {
                state.bodyPoints.size >= 2 -> MetricLineChart(points = state.bodyPoints, metric = state.bodyMetric)
                state.bodyMetricDayCount >= 2 -> Text(text = stringResource(R.string.profile_weight_history_empty_range), style = HrType.bodyS, color = HrColors.TextLow)
                else -> Text(text = stringResource(R.string.profile_weight_history_empty), style = HrType.bodyS, color = HrColors.TextLow)
            }
        }
        PhotoStrip(photos = state.photos, total = state.photoCount, onOpenPhotos = onOpenPhotos, loadThumbnail = loadThumbnail)
    }
}

@Composable
private fun PhotoStrip(photos: List<ProgressPhotoEntity>, total: Int, onOpenPhotos: () -> Unit, loadThumbnail: suspend (String) -> Bitmap?) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.photos_title),
                style = HrType.labelM,
                color = HrColors.TextHi,
                modifier = Modifier.weight(1f),
            )
            TextLink(
                text = if (total >= 2) stringResource(R.string.photos_compare_link) else stringResource(R.string.photos_open_link),
                onClick = onOpenPhotos,
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "add") {
                val addLabel = stringResource(R.string.photos_add)
                Box(
                    modifier = Modifier
                        .size(width = 72.dp, height = 96.dp)
                        .clip(HrShapes.ButtonSmall)
                        .background(HrColors.SurfaceInput)
                        .border(Dimens.SelectedBorderWidth, HrColors.BorderAccentDim, HrShapes.ButtonSmall)
                        .clickable(role = Role.Button, onClickLabel = addLabel, onClick = onOpenPhotos)
                        .semantics { contentDescription = addLabel },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "+", style = HrType.headlineL, color = HrColors.Accent)
                }
            }
            items(photos, key = { it.id }) { photo ->
                PhotoThumb(photo = photo, loadThumbnail = loadThumbnail, onClick = onOpenPhotos, modifier = Modifier.size(width = 72.dp, height = 96.dp))
            }
        }
        if (total == 0) {
            Text(text = stringResource(R.string.photos_strip_empty), style = HrType.bodyXS, color = HrColors.TextLow)
        }
    }
}

/** A progress-photo thumbnail, decoded off the main thread (cached by ProgressPhotoStore). A missing
 * file (e.g. after restoring a backup, which carries rows but not images) shows a neutral tile. */
@Composable
fun PhotoThumb(
    photo: ProgressPhotoEntity,
    loadThumbnail: suspend (String) -> Bitmap?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
) {
    var bitmap by remember(photo.filePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(photo.filePath) { bitmap = loadThumbnail(photo.filePath) }
    val date = remember(photo.takenAt) { Instant.ofEpochMilli(photo.takenAt).atZone(ZoneId.systemDefault()).toLocalDate() }
    val description = stringResource(R.string.photos_item_cd, "${date.dayOfMonth}/${date.monthValue}/${date.year}")
    Box(
        modifier = modifier
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.SurfaceInput)
            .border(if (selected) 2.5.dp else 1.dp, if (selected) HrColors.Accent else HrColors.Border, HrShapes.ButtonSmall)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.BottomStart,
    ) {
        bitmap?.let {
            Image(bitmap = it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Text(
            text = "${date.dayOfMonth}/${date.monthValue}",
            style = HrType.caption,
            color = HrColors.TextHi,
            modifier = Modifier
                .padding(4.dp)
                .clip(HrShapes.ButtonSmall)
                .background(HrColors.Bg.copy(alpha = 0.72f))
                .padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
}

// ---------------------------------------------------------------- History

@Composable
private fun HistoryCard(sessions: List<WorkoutSessionEntity>, onOpenCalendar: () -> Unit, onOpenWeeklyRecap: () -> Unit) {
    val zone = remember { ZoneId.systemDefault() }
    CardColumn {
        CardTitle(text = stringResource(R.string.diary_recent_title)) {
            TextLink(text = stringResource(R.string.diary_recent_see_all), onClick = onOpenCalendar)
        }
        sessions.forEach { session ->
            val date = session.completedAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
            Row(
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier.size(42.dp).clip(HrShapes.ButtonSmall).background(HrColors.SurfaceAccent),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = date?.let { stringResource(it.dayOfWeek.shortLabelRes()) }.orEmpty(), style = HrType.caption, color = HrColors.Accent)
                        Text(text = date?.dayOfMonth?.toString().orEmpty(), style = HrType.labelM, color = HrColors.TextHi)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = sessionLabelText(session.dayLabel), style = HrType.labelM, color = HrColors.TextHi, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = stringResource(R.string.diary_recent_meta, (session.durationSeconds / 60).toString(), formatVi(session.totalVolumeKg)),
                        style = HrType.caption,
                        color = HrColors.TextLow,
                    )
                }
            }
        }
        SecondaryAction(label = stringResource(R.string.progress_open_recap), onClick = onOpenWeeklyRecap)
    }
}
