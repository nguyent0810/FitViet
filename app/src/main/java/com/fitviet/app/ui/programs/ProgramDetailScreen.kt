package com.fitviet.app.ui.programs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.PlanPhase
import com.fitviet.app.domain.ProgramPresets
import com.fitviet.app.domain.ProgramPreview
import com.fitviet.app.domain.ProgramPreviewSession
import com.fitviet.app.domain.ProgramPreviewWeek
import com.fitviet.app.ui.common.SharedKeys
import com.fitviet.app.ui.common.hrSharedBounds
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.ShimmerBlock
import com.fitviet.app.ui.common.musclemap.MuscleBodyMap
import com.fitviet.app.ui.common.musclemap.regionList
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.ui.theme.tabular
import com.fitviet.app.util.sessionLabelText
import com.fitviet.app.util.shortLabelRes

/**
 * W2-I — program detail. Answers, top to bottom: what is it (title, split, days, length, level,
 * equipment), who it's for and why, which muscles it trains (body map), and what the next four weeks
 * look like (week tabs with set volume; the deload week is marked). The sticky bottom bar starts it,
 * switches to it, or — when the active plan came from it — opens the monthly plan. Starting always
 * goes through [ProgramStartSheet], which spells out what happens to the current plan.
 */
@Composable
fun ProgramDetailScreen(
    viewModel: ProgramDetailViewModel,
    onBack: () -> Unit,
    /** Caller generates via [ProgramDetailViewModel.start], then navigates; [trainNow] = straight into today's session. */
    onStart: (trainNow: Boolean) -> Unit,
    onOpenMonthlyPlan: () -> Unit,
    onSampleSession: () -> Unit,
    onShare: (ProgramEntity) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showStartSheet by rememberSaveable { mutableStateOf(false) }
    val program = uiState.program

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = onBack)
            if (program != null) {
                Text(
                    text = programSplitLabel(program).uppercase(),
                    style = HrType.overline,
                    color = HrColors.TextLow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        when {
            uiState.isLoading -> HrLoading(modifier = Modifier.fillMaxSize().padding(HrDimens.ScreenPaddingHorizontal))
            program == null -> HrEmptyState(
                title = stringResource(R.string.w2i_detail_not_found_title),
                body = stringResource(R.string.w2i_detail_not_found_body),
                actionLabel = stringResource(R.string.common_back),
                onAction = onBack,
                modifier = Modifier.fillMaxSize(),
            )
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(HrDimens.CardGapVertical),
                ) {
                    item(key = "hero") { DetailHero(program = program, isActive = uiState.isActiveProgram) }
                    if (uiState.isActiveProgram && uiState.currentPlan != null) {
                        item(key = "active") { ActiveBanner(week = uiState.currentPlan!!.currentWeek, totalWeeks = uiState.currentPlan!!.totalWeeks) }
                    }
                    item(key = "why") { WhyCard(program = program) }
                    item(key = "focus") { FocusCard(preview = uiState.preview, loading = uiState.isPreviewLoading) }
                    item(key = "roadmap") { RoadmapCard(program = program, preview = uiState.preview, loading = uiState.isPreviewLoading) }
                    item(key = "secondary") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedAction(label = stringResource(R.string.w2i_detail_sample_session), onClick = onSampleSession)
                            OutlinedAction(label = stringResource(R.string.w2i_detail_share), onClick = { onShare(program) })
                        }
                    }
                }
                DetailBottomBar(
                    isActive = uiState.isActiveProgram,
                    hasPlan = uiState.currentPlan != null,
                    isStarting = uiState.isStarting,
                    onPrimary = { if (uiState.isActiveProgram) onOpenMonthlyPlan() else showStartSheet = true },
                    onRestart = { showStartSheet = true },
                )
            }
        }
    }

    if (showStartSheet && program != null) {
        ProgramStartSheet(
            program = program,
            sessionsPerWeek = uiState.preview?.sessionsPerWeek?.takeIf { it > 0 } ?: program.sessionsPerWeek,
            currentPlan = uiState.currentPlan,
            isRestart = uiState.isActiveProgram,
            isStarting = uiState.isStarting,
            onDismiss = { showStartSheet = false },
            onConfirm = { trainNow ->
                showStartSheet = false
                onStart(trainNow)
            },
        )
    }
}

@Composable
private fun DetailHero(program: ProgramEntity, isActive: Boolean) {
    Column(
        modifier = Modifier
            .hrSharedBounds(SharedKeys.programCard(program.id))
            .fillMaxWidth()
            .clip(HrShapes.CardHero)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd), start = Offset(0f, 0f)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardHero)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isActive) ActiveProgramPill()
        Text(text = programTitle(program), style = HrType.headlineM, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
        programDescription(program)?.let { Text(text = it, style = HrType.bodyS, color = HrColors.TextMid) }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCell(value = program.sessionsPerWeek, label = stringResource(R.string.w2i_detail_stat_days), modifier = Modifier.weight(1f))
            StatCell(value = program.durationWeeks, label = stringResource(R.string.w2i_detail_stat_weeks), modifier = Modifier.weight(1f))
            StatCell(value = programSessionMinutes(program), label = stringResource(R.string.w2i_detail_stat_minutes), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier.clip(PillShape).background(HrColors.Surface).padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DifficultyBars(level = program.level, barWidth = 12.dp)
                Text(text = programLevelLabel(program.level), style = HrType.labelXS, color = HrColors.TextMid)
            }
            Text(
                text = programEquipmentLabel(program.equipment),
                style = HrType.labelXS,
                color = HrColors.TextMid,
                modifier = Modifier.clip(PillShape).background(HrColors.Surface).padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun StatCell(value: Int, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .padding(vertical = 10.dp, horizontal = 8.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value.toString(), style = HrType.numericM, color = HrColors.Accent)
        Text(text = label, style = HrType.caption, color = HrColors.TextLow, textAlign = TextAlign.Center, maxLines = 2)
    }
}

@Composable
private fun ActiveBanner(week: Int, totalWeeks: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceAccent)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardSmall)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(imageVector = FitVietIcons.Check, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(18.dp))
        Text(text = stringResource(R.string.w2i_detail_active_banner, week, totalWeeks), style = HrType.labelS, color = HrColors.TextHi)
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text = title, style = HrType.titleS, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
        content()
    }
}

@Composable
private fun WhyCard(program: ProgramEntity) {
    // An imported program has no "who it's for": the card opens straight on "why".
    val builtIn = ProgramPresets.keyOf(program) != null
    SectionCard(title = stringResource(if (builtIn) R.string.w2i_detail_audience_title else R.string.w2i_detail_why_title)) {
        if (builtIn) {
            Text(text = programAudience(program), style = HrType.bodyM, color = HrColors.TextMid)
            Text(
                text = stringResource(R.string.w2i_detail_why_title),
                style = HrType.titleS,
                color = HrColors.TextHi,
                modifier = Modifier.padding(top = 6.dp).semantics { heading() },
            )
        }
        programWhyPoints(program).forEach { point ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier.padding(top = 2.dp).size(18.dp).clip(PillShape).background(HrColors.SurfaceAccent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(imageVector = FitVietIcons.Check, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(12.dp))
                }
                Text(text = point, style = HrType.bodyM, color = HrColors.TextMid, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FocusCard(preview: ProgramPreview?, loading: Boolean) {
    if (!loading && (preview == null || preview.focus.isEmpty())) return
    SectionCard(title = stringResource(R.string.w2i_detail_focus_title)) {
        if (preview == null) {
            ShimmerBlock(modifier = Modifier.fillMaxWidth().height(180.dp))
            return@SectionCard
        }
        val top = preview.focus.entries.filter { it.value > 0 }.sortedByDescending { it.value }.take(4).map { it.key }
        val description = stringResource(R.string.w2i_card_map_cd, regionList(top))
        MuscleBodyMap(
            levels = preview.focus,
            description = description,
            modifier = Modifier.widthIn(max = 260.dp).align(Alignment.CenterHorizontally),
        )
        Text(text = stringResource(R.string.w2i_detail_focus_caption), style = HrType.bodyXS, color = HrColors.TextLow)
        TopRegionChips(top)
    }
}

@Composable
private fun TopRegionChips(regions: List<MuscleRegion>) {
    if (regions.isEmpty()) return
    Text(
        text = regionList(regions),
        style = HrType.labelS,
        color = HrColors.Accent,
        modifier = Modifier.clearAndSetSemantics { },
    )
}

@Composable
private fun RoadmapCard(program: ProgramEntity, preview: ProgramPreview?, loading: Boolean) {
    SectionCard(title = stringResource(R.string.w2i_detail_roadmap_title)) {
        Text(text = stringResource(R.string.w2i_detail_roadmap_body), style = HrType.bodyS, color = HrColors.TextLow)
        if (program.durationWeeks > 4) {
            Text(text = stringResource(R.string.w2i_detail_block_note, program.durationWeeks), style = HrType.bodyXS, color = HrColors.TextFaint)
        }
        when {
            preview != null && preview.weeks.isNotEmpty() -> WeekRoadmap(preview)
            loading -> ShimmerBlock(modifier = Modifier.fillMaxWidth().height(220.dp))
            else -> Text(text = stringResource(R.string.w2i_detail_preview_unavailable), style = HrType.bodyS, color = HrColors.TextMid)
        }
    }
}

@Composable
private fun WeekRoadmap(preview: ProgramPreview) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val week = preview.weeks.getOrNull(selected) ?: preview.weeks.first()
    Row(modifier = Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        preview.weeks.forEachIndexed { index, w ->
            WeekTab(
                week = w,
                maxSets = preview.maxWeeklySets,
                selected = index == selected,
                onClick = { selected = index },
                modifier = Modifier.weight(1f),
            )
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.w2i_detail_week_summary, week.sessions.size, week.totalSets),
            style = HrType.labelS,
            color = HrColors.TextHi,
        )
        if (week.isDeload) {
            Text(text = "· " + stringResource(R.string.w2i_detail_deload_hint), style = HrType.bodyXS, color = HrColors.TextLow)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        week.sessions.forEachIndexed { index, session ->
            SessionRow(session = session, key = "${week.weekIndex}-$index")
        }
    }
    if (week.restDays.isNotEmpty()) {
        Text(
            text = stringResource(R.string.w2i_detail_rest_days, restDayList(week)),
            style = HrType.bodyXS,
            color = HrColors.TextFaint,
        )
    }
}

@Composable
private fun restDayList(week: ProgramPreviewWeek): String = week.restDays.map { stringResource(it.shortLabelRes()) }.joinToString(", ")

@Composable
private fun phaseLabel(phase: PlanPhase): String = stringResource(
    when (phase) {
        PlanPhase.BASE -> R.string.monthly_plan_phase_base
        PlanPhase.BUILD -> R.string.monthly_plan_phase_build
        PlanPhase.PEAK -> R.string.monthly_plan_phase_peak
        PlanPhase.DELOAD -> R.string.monthly_plan_phase_deload
    },
)

@Composable
private fun WeekTab(week: ProgramPreviewWeek, maxSets: Int, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val phase = phaseLabel(week.phase)
    val cd = stringResource(R.string.w2i_detail_week_tab_cd, week.weekIndex + 1, phase, week.totalSets)
    val reducedMotion = rememberReducedMotion()
    val fraction by animateFloatAsState(
        targetValue = if (maxSets > 0) week.totalSets.toFloat() / maxSets else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 400),
        label = "weekVolume",
    )
    Column(
        modifier = modifier
            .clip(HrShapes.CardSmall)
            .background(if (selected) HrColors.SurfaceAccent else HrColors.SurfaceInput)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) HrColors.Accent else HrColors.BorderSoft, HrShapes.CardSmall)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = cd }
            .heightIn(min = Dimens.MinTouchTarget)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // Set volume as a small bar: the deload week visibly drops.
        Box(modifier = Modifier.height(28.dp).width(10.dp).clip(PillShape).background(HrColors.BarDim), contentAlignment = Alignment.BottomCenter) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fraction.coerceIn(0.08f, 1f))
                    .clip(PillShape)
                    .background(if (week.isDeload) HrColors.TextLow else HrColors.Accent),
            )
        }
        Text(text = stringResource(R.string.w2i_detail_week_tab, week.weekIndex + 1), style = HrType.labelXS, color = if (selected) HrColors.TextHi else HrColors.TextMid, maxLines = 1)
        Text(
            text = phase,
            style = HrType.caption,
            color = if (week.isDeload) HrColors.Accent else HrColors.TextFaint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SessionRow(session: ProgramPreviewSession, key: String) {
    var expanded by rememberSaveable(key) { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotion()
    val stateText = stringResource(if (expanded) R.string.w2i_detail_hide_exercises else R.string.w2i_detail_show_exercises)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceInput),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = stateText) { expanded = !expanded }
                .semantics(mergeDescendants = true) { stateDescription = stateText }
                .heightIn(min = Dimens.MinTouchTarget)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(session.dayOfWeek.shortLabelRes()),
                style = HrType.labelXS,
                color = HrColors.Accent,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(40.dp).clip(PillShape).background(HrColors.SurfaceAccent).padding(vertical = 4.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = sessionLabelText(session.sessionType), style = HrType.labelL, color = HrColors.TextHi)
                Text(
                    text = stringResource(R.string.w2i_detail_session_meta, session.exercises.size, session.totalSets),
                    style = HrType.bodyXS,
                    color = HrColors.TextLow,
                )
            }
            Icon(
                imageVector = if (expanded) FitVietIcons.ChevronUp else FitVietIcons.ChevronDown,
                contentDescription = null,
                tint = HrColors.TextLow,
                modifier = Modifier.size(18.dp),
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = if (reducedMotion) EnterTransition.None else expandVertically() + fadeIn(),
            exit = if (reducedMotion) ExitTransition.None else shrinkVertically() + fadeOut(),
        ) {
            Column(modifier = Modifier.padding(start = 64.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                session.exercises.forEach { exercise ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = exercise.nameVi, style = HrType.bodyS, color = HrColors.TextMid, modifier = Modifier.weight(1f).padding(end = 8.dp))
                        Text(
                            text = setsRepsText(exercise.sets, exercise.repsMin, exercise.repsMax),
                            style = HrType.caption.tabular(),
                            color = HrColors.TextLow,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OutlinedAction(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonCta)
            .border(1.dp, HrColors.Border, HrShapes.ButtonCta)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = HrType.labelM, color = HrColors.TextMid)
    }
}

@Composable
private fun DetailBottomBar(isActive: Boolean, hasPlan: Boolean, isStarting: Boolean, onPrimary: () -> Unit, onRestart: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(HrColors.Surface)
            .border(1.dp, HrColors.BorderSoft)
            .navigationBarsPadding()
            .padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val label = stringResource(
            when {
                isStarting -> R.string.w2i_start_generating
                isActive -> R.string.w2i_detail_cta_open_plan
                hasPlan -> R.string.w2i_detail_cta_switch
                else -> R.string.w2i_detail_cta_start
            },
        )
        PrimaryButton(label = label, enabled = !isStarting, onClick = onPrimary)
        if (isActive) {
            Text(
                text = stringResource(R.string.w2i_detail_restart),
                style = HrType.labelS,
                color = HrColors.TextLow,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clickable(role = Role.Button, enabled = !isStarting, onClick = onRestart)
                    .padding(vertical = 14.dp),
            )
        }
    }
}

@Composable
internal fun PrimaryButton(label: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = HrDimens.CtaHeight)
            .pressScale(enabled = enabled, onClick = onClick)
            .clip(HrShapes.ButtonCta)
            .background(if (enabled) HrColors.AccentFill else HrColors.BarDim),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = HrType.button, color = if (enabled) HrColors.OnAccent else HrColors.TextLow, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
    }
}
