package com.fitviet.app.ui.profile

import android.graphics.BlurMaskFilter
import android.graphics.Paint as FrameworkPaint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import com.fitviet.app.data.local.entity.SettingsEntity
import com.fitviet.app.domain.BodyMetric
import com.fitviet.app.domain.MetricPoint
import com.fitviet.app.domain.MetricReading
import com.fitviet.app.domain.WeightHistoryRange
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.RangePills
import com.fitviet.app.ui.common.SettingsRow
import com.fitviet.app.ui.common.entranceFade
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.domain.ExerciseDifficulty
import com.fitviet.app.domain.NutritionGoal
import com.fitviet.app.util.labelRes
import com.fitviet.app.util.titleRes
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.premiumShadow
import com.fitviet.app.util.formatLengthUnit
import com.fitviet.app.util.formatOneDecimal
import com.fitviet.app.util.formatWeightUnit
import com.fitviet.app.util.kgToLb
import java.time.LocalDate
import kotlin.math.abs

/**
 * Redesign Gate 7a — token re-skin against the mock's `PROFILE OVERLAY` section (~L318-346). The
 * mock's overlay is a slimmer summary (header, avatar/name/goal, one measurements card, 3 nav
 * rows, donate banner); this screen keeps its own extra, pre-existing functionality beyond that —
 * the weight-history line chart (feature #7) and the measurement-update/history sheets — as real
 * app extensions, same "keep functionality the mock doesn't show, re-skin what it does" precedent
 * every prior token-only gate in this redesign has followed (e.g. `WorkoutSharePostCard`'s stat
 * grid, Gate 6b). The mock also shows 3 nav rows (Nhật ký, Nhắc nhở, Cài đặt) where this screen
 * currently has 2 (Chỉnh sửa hồ sơ, Cài đặt) — restructuring Profile's navigation to add a direct
 * Diary/Reminders entry point is a scope decision beyond a token re-skin, deliberately left for a
 * later gate rather than folded in silently here.
 */
/** Off until lb/in is applied on every screen, not just this one: until then Profile shows
 * kg/cm whatever the stored setting says, and Settings hides the unit switch, so no screen mixes
 * units. */
private const val IMPERIAL_UNITS_ENABLED = false

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val useImperial = IMPERIAL_UNITS_ENABLED && uiState.settings.useImperialUnits

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HrColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.SectionGapLarge),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HrBackChip(onClick = onBack)
            Text(text = stringResource(R.string.profile_back), style = HrType.bodyS, color = HrColors.TextLow)
        }
        // Data-driven content waits for the first real read (see ProfileUiState.isLoaded) —
        // typically within a frame or two of opening.
        if (uiState.isLoaded) {
            ProfileHeader(settings = uiState.settings, weeksWithApp = uiState.weeksWithApp, onAvatarClick = onEditProfile)
            MeasurementsCard(
                readings = uiState.latestReadings,
                onUpdateClick = viewModel::openUpdateSheet,
                onHistoryClick = viewModel::openHistorySheet,
            )
            BodyHistoryCard(
                points = uiState.chartPoints,
                metric = uiState.chartMetric,
                metrics = uiState.availableMetrics,
                totalCheckInDays = uiState.chartMetricDayCount,
                range = uiState.weightHistoryRange,
                onRangeSelect = viewModel::selectWeightHistoryRange,
                onMetricSelect = viewModel::selectChartMetric,
            )
            SingleRowCard(label = stringResource(R.string.profile_settings_edit_profile), onClick = onEditProfile)
            SingleRowCard(label = stringResource(R.string.profile_settings_open_settings), onClick = onOpenSettings)
            SingleRowCard(label = stringResource(R.string.help_profile_row), onClick = onOpenHelp)
            // The donate banner is hidden: there is no real payment flow behind it yet (it only
            // flipped a local flag). DonateCard is kept for when one exists.
        }
    }

    if (uiState.showUpdateSheet) {
        UpdateMeasurementSheet(
            prefill = uiState.editingMeasurement ?: uiState.latestMeasurement,
            isEditing = uiState.editingMeasurement != null,
            onSave = viewModel::saveMeasurement,
            onDismiss = viewModel::dismissUpdateSheet,
        )
    }
    if (uiState.showHistorySheet) {
        MeasurementHistorySheet(
            history = uiState.measurementHistory,
            useImperial = useImperial,
            onEdit = viewModel::openEditSheet,
            onDelete = { viewModel.deleteMeasurement(it.id) },
            onDismiss = viewModel::dismissHistorySheet,
        )
    }
}

/**
 * Nothing in this header is placeholder data: the name falls back to a neutral "Bạn"/"You" while
 * the user hasn't set one (never a made-up identity), and the "N tuần đồng hành" tenure is derived
 * from the real onboarding-completion day ([weeksWithApp], see [weeksSinceOnboarding]) — it used
 * to be the literal text "8 tuần" baked into the string resource.
 */
@Composable
private fun ProfileHeader(settings: SettingsEntity, weeksWithApp: Int?, onAvatarClick: () -> Unit) {
    val avatarLabel = stringResource(R.string.profile_edit_avatar_label)
    val displayName = displayNameOrFallback(settings.displayName)
    val tenure = when {
        weeksWithApp == null -> null
        weeksWithApp < 1 -> stringResource(R.string.profile_tenure_first_week)
        else -> stringResource(R.string.profile_tenure_weeks, weeksWithApp)
    }
    val goalTitle = stringResource(NutritionGoal.fromStored(settings.selectedGoal).titleRes())
    val levelTitle = stringResource(
        (ExerciseDifficulty.entries.find { it.name == settings.selectedLevel } ?: ExerciseDifficulty.BEGINNER).labelRes(),
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        MonogramAvatar(
            initial = avatarInitial(displayName),
            avatarId = settings.avatarId,
            size = 60.dp,
            style = TextStyle(fontFamily = HrDisplay, fontWeight = FontWeight.ExtraBold, fontSize = 23.sp),
            borderWidth = 2.dp,
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onAvatarClick)
                .clearAndSetSemantics {
                    contentDescription = avatarLabel
                    role = Role.Button
                },
        )
        Column {
            Text(
                text = displayName,
                style = HrType.headlineM,
                color = HrColors.TextHi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = if (tenure != null) {
                    stringResource(R.string.profile_meta, levelTitle, goalTitle, tenure)
                } else {
                    stringResource(R.string.profile_meta_short, levelTitle, goalTitle)
                },
                style = HrType.bodyXS,
                color = HrColors.TextLow,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/** [readings] empty = the user has never logged a check-in: the card then shows a short explanation
 * (tappable, same action as "+ Cập nhật") instead of empty tiles, and hides the "Lịch sử" link. */
@Composable
private fun MeasurementsCard(
    readings: List<MetricReading>,
    onUpdateClick: () -> Unit,
    onHistoryClick: () -> Unit,
) {
    val hasMeasurements = readings.isNotEmpty()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(Dimens.CardPaddingLarge),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(text = stringResource(R.string.profile_measurements_title), style = HrType.labelL, fontWeight = FontWeight.Bold, color = HrColors.TextHi)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hasMeasurements) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = Dimens.MinTouchTarget)
                            .clickable(role = Role.Button, onClick = onHistoryClick)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = stringResource(R.string.profile_history_button), style = HrType.bodyS, color = HrColors.TextLow)
                    }
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clickable(role = Role.Button, onClick = onUpdateClick)
                        .padding(start = 4.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Text(text = stringResource(R.string.profile_update_cta), style = HrType.labelS, color = HrColors.Accent, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (!hasMeasurements) {
            Text(
                text = stringResource(R.string.profile_measurements_empty),
                style = HrType.bodyS,
                color = HrColors.TextLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HrShapes.ButtonSmall)
                    .background(HrColors.SurfaceInput)
                    .clickable(role = Role.Button, onClick = onUpdateClick)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            )
        } else {
            MetricReadingGrid(readings = readings)
        }
    }
}

private val WEIGHT_HISTORY_RANGES = listOf(
    WeightHistoryRange.THIRTY_DAYS to R.string.profile_weight_range_30d,
    WeightHistoryRange.THREE_MONTHS to R.string.profile_weight_range_3m,
    WeightHistoryRange.ALL_TIME to R.string.profile_weight_range_all,
)

/** P1-9 — history chart for any measured metric (chips), over 30 days / 3 months / all. */
@Composable
private fun BodyHistoryCard(
    points: List<MetricPoint>,
    metric: BodyMetric,
    metrics: List<BodyMetric>,
    totalCheckInDays: Int,
    range: WeightHistoryRange,
    onRangeSelect: (WeightHistoryRange) -> Unit,
    onMetricSelect: (BodyMetric) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(Dimens.CardPaddingLarge),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = stringResource(R.string.body_history_title), style = HrType.labelL, fontWeight = FontWeight.Bold, color = HrColors.TextHi)
        if (metrics.size > 1) MetricChips(metrics = metrics, selected = metric, onSelect = onMetricSelect)
        // A line needs 2 points. With fewer than 2 readings in total there is nothing any range could
        // show, so the range pills are hidden too; with enough overall but too few in the range, the
        // hint says to widen the range instead of asking for more check-ins.
        val hasEnoughOverall = totalCheckInDays >= 2
        if (hasEnoughOverall) RangePills(options = WEIGHT_HISTORY_RANGES, selected = range, onSelect = onRangeSelect)
        if (points.size < 2) {
            Text(
                text = stringResource(if (hasEnoughOverall) R.string.profile_weight_history_empty_range else R.string.profile_weight_history_empty),
                style = HrType.bodyS,
                color = HrColors.TextLow,
            )
        } else {
            MetricLineChart(points = points, metric = metric)
        }
    }
}

/** A single-row card wrapping the shared [SettingsRow] — used for the two Profile-level navigation
 * entries ("Chỉnh sửa hồ sơ ›", "Cài đặt ›") now that the old multi-row `SettingsCard`/
 * `DashboardWidgetsCard` have moved into `ui/settings/SettingsScreen.kt` (Gate 37). Per the mock's
 * own `PROFILE OVERLAY` markup (~L338-340) each nav row is its own standalone card — matches this
 * wrapper's existing shape exactly, nothing to restructure here. */
@Composable
private fun SingleRowCard(label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall),
    ) {
        SettingsRow(label = label, value = "", onClick = onClick, showDivider = false, chevron = true)
    }
}

@Composable
private fun DonateCard(donated: Boolean, onDonateClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .entranceFade()
            // "Donate surfaces" is one of premiumShadow's own doc-listed use cases (Gate A1).
            // Redesign Gate 7a — bg/border match the mock's own donate-banner literal exactly
            // (`linear-gradient(150deg,#1B2408,#10140A)` / `#2E3813`) = HrColors.GradientCardStart/
            // GradientCardEnd / BorderGradient, same tokens `ShareComposerOverlay`'s own gradient
            // result card already uses.
            .premiumShadow(radius = 18.dp, accentBloom = true)
            .clip(HrShapes.CardRegular)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardRegular)
            .padding(Dimens.CardPaddingLarge),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (donated) {
            Text(text = stringResource(R.string.profile_donated_title), style = HrType.titleS, color = HrColors.Accent)
            Text(text = stringResource(R.string.profile_donated_body), style = HrType.bodyXS, lineHeight = 18.sp, color = HrColors.TextMid)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScale(onClick = onDonateClick)
                    .clip(HrShapes.ButtonSmall)
                    .border(1.dp, HrColors.BorderGradient, HrShapes.ButtonSmall)
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.profile_donated_undo), style = HrType.bodyS, color = HrColors.TextLow)
            }
        } else {
            Text(text = stringResource(R.string.profile_donate_title), style = HrType.titleS, color = HrColors.TextHi)
            Text(text = stringResource(R.string.profile_donate_body), style = HrType.bodyXS, lineHeight = 18.sp, color = HrColors.TextMid)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pressScale(onClick = onDonateClick)
                    .clip(HrShapes.ButtonSmall)
                    .border(Dimens.SelectedBorderWidth, HrColors.Accent, HrShapes.ButtonSmall)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.profile_donate_cta), style = HrType.button, color = HrColors.Accent)
            }
        }
    }
}
