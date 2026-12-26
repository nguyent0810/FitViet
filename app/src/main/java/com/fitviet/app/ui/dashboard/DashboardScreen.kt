package com.fitviet.app.ui.dashboard

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.MonthlyPlanDayEntity
import com.fitviet.app.data.repository.ResumableWorkout
import com.fitviet.app.domain.DayVolume
import com.fitviet.app.domain.StatsRange
import com.fitviet.app.domain.TodayMonthlyPlanCard
import com.fitviet.app.domain.WeekDayCell
import com.fitviet.app.domain.WeekDayCellState
import com.fitviet.app.ui.common.HrAutoShrinkText
import com.fitviet.app.ui.common.HrSelectableChip
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.tiltOnDrag
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.profile.AvatarStyle
import com.fitviet.app.ui.profile.MonogramAvatar
import com.fitviet.app.ui.profile.avatarInitial
import com.fitviet.app.ui.quickgenerate.GenerateSheet
import com.fitviet.app.ui.quickgenerate.QuickGenerateViewModel
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.util.formatCompactKg
import com.fitviet.app.util.formatVi
import com.fitviet.app.util.isoWeekNumber
import com.fitviet.app.util.longLabelRes
import com.fitviet.app.util.sessionLabelText
import com.fitviet.app.util.shortLabelRes
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import com.fitviet.app.domain.DayPeriod
import com.fitviet.app.domain.KcalSummary
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.fitviet.app.ui.common.TestTags
import androidx.compose.ui.platform.testTag

/**
 * Home (W3, plan §4.3). Hierarchy, top to bottom:
 *  1. greeting by time of day + avatar (initials / person glyph);
 *  2. the hero: "Tiếp tục buổi tập" when a session is open, else today's session card (or the
 *     "create a plan" card) — unchanged behaviour;
 *  3. "Tuần này" ([WeeklyStreakCard], W1-C): this calendar week vs the weekly goal, the shared week
 *     streak (tap: [StreakSheet] with buffer weeks and "Tạm nghỉ"), PRs / volume this week, Mon–Sun
 *     circles; then the coach card ([CoachCard]) when one of the user's own signals applies;
 *  4. quick actions (empty workout, past workout, log a meal, update weight);
 *  5. at most two secondary cards: nutrition (kcal left vs personal target, hidden by the Settings
 *     toggle) and the next reminder.
 * The per-week volume chart left Home for the Progress tab. `showRecommendationCard` now gates the
 * coach card; the muscle-balance toggle stays wired in the data layer but unrendered (as before).
 * Card composables live in HomeCards.kt.
 */
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenProfile: () -> Unit,
    // Redesign Gate 2c — the bottom "Nhật ký đầy đủ & số đo cơ thể" row. The mock's own HTML wires
    // this row to `openProfile` (same target as the avatar tap), on the assumption Profile already
    // has its own "Nhật ký & lịch tập đầy đủ" row through to Diary (README §14) — it doesn't yet;
    // that's Phase 7's Profile-cluster redesign, not built. Wiring this to Profile today would
    // leave Diary/WorkoutCalendar/WeeklyRecap completely unreachable (confirmed: nothing else in
    // the app navigates to them), so this stays pointed at Diary directly, same as before this
    // gate, until Phase 7 actually adds that onward link — a deliberate, temporary deviation from
    // the mock's literal binding, not an oversight.
    onOpenDiary: () -> Unit,
    // "Hit & Run" (Gate 63+) — starts today's monthly-plan-day session directly, bypassing
    // WorkoutPreview. A deliberate scope decision, not an oversight: retrofitting a preview
    // screen for monthly-plan days is deferred to a later gate, and going straight to the live
    // session is arguably closer to the feature's own "1-2 taps, no re-choosing" goal anyway.
    onStartMonthlyPlanDay: (dayId: Long) -> Unit,
    // Redesign Gate 3c — [GenerateSheet]'s own state holder, hosted locally by this screen (see
    // that file's own doc for why it's per-screen rather than a shared nav destination the old
    // full-screen "Quick Generate" was). Opened by the empty-state CTA and the Today card's
    // PlanFinished CTA (both previously navigated to that screen via a plain `onGenerateMonthlyPlan`
    // callback).
    quickGenerateViewModel: QuickGenerateViewModel,
    // Redesign Gate 3c — the sheet's own CTA tap: generate + await + navigate-to-Home + error-Toast,
    // same logic the retired Quick Generate screen's nav-host call site used to own.
    onGenerateConfirmed: () -> Unit,
    // "Hit & Run" (Gate 63+) Regenerate UI — the missed-day dialog's own "Xem lịch tháng" link.
    // Redesign Gate 2c also wires this into TodayCard's own "Xem kế hoạch tháng" link — without
    // that second wiring, MonthlyPlanDetailScreen was reachable only by way of an unresolved
    // missed day surfacing the dialog (the app's sole `navigate(...MonthlyPlanDetail...)` call
    // site was this one), stranding the whole screen the same way the Diary link above was
    // almost stranded.
    onViewMonthlyPlan: () -> Unit,
    // Redesign Gate 2c — Today card's "Chi tiết" link (labeled "Xem trước"/Preview in an earlier
    // draft, corrected — see the review that caught it: the destination screen has a regenerate
    // button and per-exercise swap actions, so "preview" overclaimed read-only-ness). Reuses the
    // existing Regenerate-UI day detail screen rather than building a new monthly-plan-aware
    // preview screen from scratch (that screen is program-day-only post-Gate-2b). Only ever called
    // with a real dayId (the link is hidden otherwise).
    onPreviewToday: (dayId: Long) -> Unit,
    // W3 — Home quick actions and small cards. The nav host routes each to the closest existing
    // screen until the dedicated flows (`workout/empty`, `workout/backdated`, `nutrition/quick-add`)
    // exist; see the TODOs there.
    onQuickEmptyWorkout: () -> Unit = {},
    onQuickBackdatedWorkout: () -> Unit = {},
    onQuickLogMeal: () -> Unit = {},
    onQuickUpdateWeight: () -> Unit = {},
    onOpenNutrition: () -> Unit = {},
    onOpenReminders: () -> Unit = {},
    // W1-C — coach card actions: an exercise's detail (stalled lift) and a muscle group's exercises.
    onOpenExercise: (exerciseId: Long) -> Unit = {},
    onOpenMuscleGroup: (muscleGroupCode: String) -> Unit = {},
    /** W2-B/W2-C — a ready recap or new badges; renders nothing when there is neither. */
    highlightCard: @Composable () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Not `remember`ed: recomputed each recomposition (including the ones the repository's
    // midnight tick and the reminder clock trigger) so the greeting doesn't freeze.
    val now = LocalDateTime.now()

    // Redesign Gate 3c — local to this screen, not hoisted into DashboardViewModel: it's pure UI
    // state (which sheet is showing), the same "screen owns its own dialog visibility" pattern
    // MissedDayDialog's own null-check below already uses, just for a sheet instead of a dialog.
    var isGenerateSheetOpen by remember { mutableStateOf(false) }
    var isStreakSheetOpen by rememberSaveable { mutableStateOf(false) }
    val messenger = LocalHrMessenger.current
    val openGenerateSheet = {
        quickGenerateViewModel.refreshPrefill()
        isGenerateSheetOpen = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HrColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(HrDimens.CardGapVertical),
    ) {
        HomeHeader(
            today = now.toLocalDate(),
            period = DayPeriod.of(now.toLocalTime()),
            displayName = uiState.displayName,
            avatarId = uiState.avatarId,
            onAvatarClick = onOpenProfile,
        )

        val monthlyPlanCard = uiState.todayMonthlyPlanCard
        val resumable = uiState.resumableWorkout
        if (resumable != null) {
            // P0-1 — an interrupted workout takes the Today card's place until it is resumed
            // (which continues the same session) or ended.
            ResumeWorkoutCard(
                workout = resumable,
                onResume = { onStartMonthlyPlanDay(resumable.monthlyPlanDayId) },
                onEnd = viewModel::endResumableWorkout,
            )
        } else if (monthlyPlanCard != TodayMonthlyPlanCard.NoPlan) {
            TodayCard(
                card = monthlyPlanCard,
                dayOfPlan = uiState.dayOfPlan,
                totalDaysInPlan = uiState.totalDaysInPlan,
                onStart = { (monthlyPlanCard as? TodayMonthlyPlanCard.Training)?.let { onStartMonthlyPlanDay(it.dayId) } },
                onPreview = {
                    val dayId = when (monthlyPlanCard) {
                        is TodayMonthlyPlanCard.Training -> monthlyPlanCard.dayId
                        is TodayMonthlyPlanCard.Unavailable -> monthlyPlanCard.dayId
                        is TodayMonthlyPlanCard.Completed -> monthlyPlanCard.dayId
                        else -> null
                    }
                    dayId?.let(onPreviewToday)
                },
                onViewMonthlyPlan = onViewMonthlyPlan,
                onGenerateMonthlyPlan = openGenerateSheet,
            )
        } else {
            EmptyPlanCard(onClick = openGenerateSheet)
        }

        val streak = uiState.weekStreak
        if (streak != null) {
            WeeklyStreakCard(
                streak = streak,
                prCount = uiState.prCountThisWeek,
                volumeKg = uiState.volumeThisWeekKg,
                cells = uiState.weekDayCells,
                todayCard = monthlyPlanCard,
                onOpenProgress = onOpenDiary,
                onOpenStreak = { isStreakSheetOpen = true },
                onResume = {
                    viewModel.endPause()
                    messenger.show(R.string.w1c_pause_ended)
                },
            )
        }

        highlightCard()

        // W1-C — one coach hint from the user's own data (hidden when none applies).
        AnimatedVisibility(
            visible = uiState.showRecommendationCard && uiState.coachInsight != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            // Keep the last hint while the exit animation runs.
            var shown by remember { mutableStateOf(uiState.coachInsight) }
            uiState.coachInsight?.let { shown = it }
            shown?.let { insight ->
                CoachCard(
                    insight = insight,
                    onAction = { action ->
                        when (action) {
                            CoachAction.StartWorkout -> (monthlyPlanCard as? TodayMonthlyPlanCard.Training)
                                ?.let { onStartMonthlyPlanDay(it.dayId) }
                                ?: onQuickEmptyWorkout()
                            CoachAction.ViewPlan -> onViewMonthlyPlan()
                            CoachAction.OpenNutrition -> onOpenNutrition()
                            is CoachAction.OpenExercise -> onOpenExercise(action.exerciseId)
                            is CoachAction.OpenMuscleGroup -> onOpenMuscleGroup(action.muscleGroupCode)
                        }
                    },
                    onHide = { viewModel.hideInsight(insight) },
                )
            }
        }

        QuickActionsRow(
            actions = listOf(
                QuickAction(FitVietIcons.Play, R.string.w3_home_quick_empty, onQuickEmptyWorkout, TestTags.HOME_QUICK_EMPTY),
                QuickAction(FitVietIcons.CalendarPast, R.string.w3_home_quick_backdated, onQuickBackdatedWorkout, TestTags.HOME_QUICK_BACKDATED),
                QuickAction(FitVietIcons.Bowl, R.string.w3_home_quick_meal, onQuickLogMeal, TestTags.HOME_QUICK_MEAL),
                QuickAction(FitVietIcons.Scale, R.string.w3_home_quick_weight, onQuickUpdateWeight, TestTags.HOME_QUICK_WEIGHT),
            ),
        )

        // At most two secondary cards (plan §4.3); the volume chart moved to the Progress tab.
        if (uiState.showNutritionCard) {
            NutritionMiniCard(summary = KcalSummary.of(uiState.kcalToday, uiState.kcalGoal), onClick = onOpenNutrition)
        }
        ReminderRow(upcoming = uiState.upcomingReminder, today = now.toLocalDate(), onClick = onOpenReminders)
    }

    // "Hit & Run" (Gate 63+) adaptive scheduling — see DashboardViewModel's `missedDay` doc for
    // why this is a one-shot-per-load check, not a continuously re-triggering prompt.
    // Gate D4 — a fresh streak milestone takes priority over the missed-day prompt when both are
    // non-null at once (rare, but both are independently derived so nothing rules it out): showing
    // both at the same time would stack two modal windows with competing back behavior. The missed
    // day isn't lost, just deferred — it's untouched here, so it reappears the moment the milestone
    // overlay above it is dismissed and this recomposes.
    val streakMilestone = uiState.streakMilestone
    if (streakMilestone != null) {
        StreakMilestoneOverlay(
            streakWeeks = uiState.weekStreak?.weeks ?: streakMilestone,
            milestone = streakMilestone,
            onDismiss = viewModel::dismissStreakMilestone,
        )
    } else {
        uiState.missedDay?.let { missed ->
            MissedDayDialog(
                missedDay = missed,
                onPushToday = viewModel::pushMissedDayToToday,
                onSkip = viewModel::skipMissedDay,
                onViewPlan = {
                    viewModel.dismissMissedDayToViewPlan()
                    onViewMonthlyPlan()
                },
            )
        }
    }

    val sheetStreak = uiState.weekStreak
    if (isStreakSheetOpen && sheetStreak != null) {
        StreakSheet(
            streak = sheetStreak,
            today = now.toLocalDate(),
            onDismiss = { isStreakSheetOpen = false },
            onStartPause = { weeks, reason, endLabel ->
                viewModel.startPause(weeks, reason)
                isStreakSheetOpen = false
                messenger.show(R.string.w1c_pause_started, endLabel)
            },
            onEndPause = {
                viewModel.endPause()
                isStreakSheetOpen = false
                messenger.show(R.string.w1c_pause_ended)
            },
        )
    }

    if (isGenerateSheetOpen) {
        // Closes immediately on tap rather than waiting for onGenerateConfirmed's async
        // generate()+navigate to finish — generation is a fast local DB write (no network round
        // trip), the mock's own demo shows no loading state either, and a failure still surfaces
        // via onGenerateConfirmed's error Toast after the sheet is gone. Keeping the sheet open
        // through the whole async call would need a success/failure signal threaded back from the
        // NavHost-owned onGenerateConfirmed into this screen's local sheet state, which isn't
        // worth the plumbing for an operation this fast.
        GenerateSheet(
            viewModel = quickGenerateViewModel,
            onDismiss = { isGenerateSheetOpen = false },
            onGenerateClick = {
                isGenerateSheetOpen = false
                onGenerateConfirmed()
            },
        )
    }
}

/** P0-1 — "Tiếp tục buổi tập": same hero shell as [TodayCard], for a session that has logged
 * sets but was never finished (the app was closed or killed mid-workout). */
@Composable
private fun ResumeWorkoutCard(workout: ResumableWorkout, onResume: () -> Unit, onEnd: () -> Unit) {
    var confirmEnd by remember { mutableStateOf(false) }
    val startedAt = remember(workout.startedAtMillis) {
        Instant.ofEpochMilli(workout.startedAtMillis).atZone(ZoneId.systemDefault()).toLocalTime()
            .format(DateTimeFormatter.ofPattern("HH:mm"))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardHero)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd), start = Offset(0f, 0f)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardHero)
            .padding(22.dp),
    ) {
        Text(
            text = stringResource(R.string.dashboard_resume_label),
            style = HrType.overline,
            color = HrColors.Accent,
        )
        Text(
            text = sessionLabelText(workout.dayLabel),
            style = HrType.displayS,
            color = HrColors.TextHi,
            modifier = Modifier.padding(top = 2.dp),
        )
        Text(
            text = pluralStringResource(R.plurals.dashboard_resume_meta, workout.setCount, workout.setCount, startedAt),
            style = HrType.bodyM,
            color = HrColors.TextLow,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .pressScale(onClick = onResume)
                .testTag(TestTags.HOME_RESUME)
                .clip(HrShapes.ButtonCta)
                .background(HrColors.AccentFill)
                .padding(vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.dashboard_resume_cta),
                style = HrType.titleM,
                color = HrColors.OnAccent,
            )
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.Center) {
            TodayCardLink(text = stringResource(R.string.dashboard_resume_end), onClick = { confirmEnd = true })
        }
    }
    if (confirmEnd) {
        AlertDialog(
            onDismissRequest = { confirmEnd = false },
            title = { Text(stringResource(R.string.dashboard_resume_end_confirm_title)) },
            text = { Text(stringResource(R.string.dashboard_resume_end_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmEnd = false
                    onEnd()
                }) { Text(stringResource(R.string.dashboard_resume_end_confirm_yes)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmEnd = false }) { Text(stringResource(R.string.dashboard_resume_end_confirm_cancel)) }
            },
        )
    }
}

/** The mock's Today card (variant "2a"). [onPreview] is only ever wired when the resolved card
 * carries a real day id (`Training`/`Unavailable`/`Completed`) — [TodayMonthlyPlanCard.RestDay]/
 * [TodayMonthlyPlanCard.PlanFinished] hide the link entirely rather than calling it with nothing to
 * preview. Equipment ("· Phòng gym" in the mock's meta line) isn't threaded through here —
 * [TodayMonthlyPlanCard.Training] doesn't carry it, and adding it would mean widening that type
 * just for this one label; the meta line reads "X bài · ~Y phút" without it, matching the design
 * HTML's own static (non-interactive) comparison block, which already omits it.
 *
 * Phase 2 checkpoint — the mock's own "Đổi buổi" link (bound to `goPlanTab`, a plain tab switch)
 * was dropped: post-Gate-2b the "Kế hoạch"/Programs tab it pointed at is a read-only
 * generation-input browser whose only two actions replace the whole active plan, not change
 * today's session — see [com.fitviet.app.ui.dashboard.DashboardViewModel]'s own
 * `dismissMissedDayToViewPlan` doc, which already documents that a real day-swap picker
 * ([com.fitviet.app.data.repository.MonthlyPlanRepository.swapTwoDays]) has no production caller
 * yet. "Chi tiết" already opens the one screen that actually can change today's session
 * (regenerate/swap), so the mock's two links' *destinations* survive under one label rather than
 * two mismatched ones. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodayCard(
    card: TodayMonthlyPlanCard,
    dayOfPlan: Int?,
    totalDaysInPlan: Int?,
    onStart: () -> Unit,
    onPreview: () -> Unit,
    onViewMonthlyPlan: () -> Unit,
    onGenerateMonthlyPlan: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .tiltOnDrag()
            .clip(HrShapes.CardHero)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd), start = Offset(0f, 0f)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardHero)
            .padding(22.dp),
    ) {
        Text(
            text = if (dayOfPlan != null && totalDaysInPlan != null) {
                stringResource(R.string.dashboard_hero_label_with_day, dayOfPlan, totalDaysInPlan)
            } else {
                stringResource(R.string.dashboard_hero_label)
            },
            style = HrType.overline,
            color = HrColors.Accent,
        )
        when (card) {
            is TodayMonthlyPlanCard.Training -> {
                Text(
                    text = sessionLabelText(card.sessionType),
                    style = HrType.displayM,
                    color = HrColors.TextHi,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Text(
                    text = stringResource(R.string.dashboard_hero_meta_monthly_plan, card.exerciseCount, card.estimatedDurationMinutes),
                    style = HrType.bodyM,
                    color = HrColors.TextLow,
                )
            }
            TodayMonthlyPlanCard.RestDay -> TodayCardStatusText(R.string.dashboard_rest_day_title, R.string.dashboard_rest_day_meta)
            is TodayMonthlyPlanCard.Unavailable -> TodayCardStatusText(R.string.dashboard_unavailable_title, R.string.dashboard_unavailable_meta)
            is TodayMonthlyPlanCard.Completed -> TodayCardStatusText(R.string.dashboard_already_completed_title, R.string.dashboard_already_completed_meta)
            TodayMonthlyPlanCard.PlanFinished, TodayMonthlyPlanCard.NoPlan ->
                TodayCardStatusText(R.string.dashboard_plan_finished_title, R.string.dashboard_plan_finished_meta)
        }
        // Phase 2 checkpoint fix — PlanFinished used to have no CTA at all, only the (now-removed,
        // wrong-destination — see this composable's own doc) "Đổi buổi" link as its sole onward
        // path; that made a finished 4-week plan a dead end on Dashboard. Reuses the CTA's exact
        // shell, just re-labeled/re-targeted, rather than a smaller secondary-looking button —
        // "make a new plan" deserves the same visual weight "start today's session" gets.
        val ctaLabelRes = when (card) {
            is TodayMonthlyPlanCard.Training -> R.string.dashboard_start_workout_today
            TodayMonthlyPlanCard.PlanFinished -> R.string.dashboard_generate_cta_button
            else -> null
        }
        if (ctaLabelRes != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .pressScale(onClick = if (card is TodayMonthlyPlanCard.Training) onStart else onGenerateMonthlyPlan)
                    .clip(HrShapes.ButtonCta)
                    .background(HrColors.AccentFill)
                    .padding(vertical = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(ctaLabelRes),
                    style = HrType.titleM,
                    color = HrColors.OnAccent,
                )
            }
        }
        val hasPreviewTarget = card is TodayMonthlyPlanCard.Training || card is TodayMonthlyPlanCard.Unavailable || card is TodayMonthlyPlanCard.Completed
        // FlowRow, not Row — even 2 links + 1 separator can exceed the card's inner width at large
        // font scales / narrow devices (flagged as width-fragile at the Gate 2c review with a plain
        // Row, when there were 3 links); wrapping to a second line beats an overflow clip.
        // Each link is a full 44dp-tall target (the text itself is ~18dp; the old 6dp vertical
        // padding made a ~30dp target right under the card's main CTA). The row's top padding
        // shrank from 10dp to 2dp to absorb the taller targets, so the card barely grows.
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            if (hasPreviewTarget) {
                TodayCardLink(text = stringResource(R.string.dashboard_preview_link), onClick = onPreview)
                Text(
                    text = "·",
                    style = HrType.bodyS,
                    color = HrColors.BorderSoft,
                    modifier = Modifier.align(Alignment.CenterVertically).clearAndSetSemantics { },
                )
            }
            // Redesign Gate 2c — not in the mock's own Today card; added so
            // MonthlyPlanDetailScreen stays reachable without an unresolved missed day (see
            // [DashboardScreen]'s own `onViewMonthlyPlan` doc). Reuses the pre-existing
            // "Xem lịch tháng ›" string the old hero card's link used, now otherwise unreferenced.
            TodayCardLink(text = stringResource(R.string.dashboard_view_monthly_plan), onClick = onViewMonthlyPlan)
        }
    }
}

@Composable
private fun TodayCardLink(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = HrType.labelS,
            color = HrColors.TextLow,
        )
    }
}

@Composable
private fun TodayCardStatusText(@StringRes titleRes: Int, @StringRes metaRes: Int) {
    Text(
        text = stringResource(titleRes),
        style = HrType.displayS,
        color = HrColors.TextHi,
        modifier = Modifier.padding(top = 2.dp),
    )
    Text(
        text = stringResource(metaRes),
        style = HrType.bodyM,
        color = HrColors.TextLow,
    )
}

/** "Hit & Run" (Gate 63+) empty-state CTA, shown in place of [TodayCard] when there's no active
 * plan yet — redesign Gate 2c re-skinned this against the mock's exact "planEmpty" block (same
 * gradient shell as the Today card itself, not the old accent-outline row treatment). */
@Composable
private fun EmptyPlanCard(onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardHero)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd), start = Offset(0f, 0f)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardHero)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.dashboard_generate_cta_title),
            style = HrType.headlineL,
            color = HrColors.TextHi,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.dashboard_generate_cta_body),
            style = HrType.bodyM,
            color = HrColors.TextLow,
            textAlign = TextAlign.Center,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .pressScale(onClick = onClick)
                .clip(HrShapes.ButtonCta)
                .background(HrColors.AccentFill)
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.dashboard_generate_cta_button),
                style = HrType.titleS,
                color = HrColors.OnAccent,
            )
        }
    }
}

/** "Hit & Run" (Gate 63+) adaptive scheduling — the 3-way missed-day prompt (see the "Hit & Run"
 * plan's adaptive-scheduling section: push-to-today / skip-and-continue / view monthly plan).
 * Implicit dismissal (back gesture / tap outside) is deliberately disabled because each explicit
 * option has a meaningfully different outcome; all three options dismiss the prompt themselves. */
@Composable
private fun MissedDayDialog(missedDay: MonthlyPlanDayEntity, onPushToday: () -> Unit, onSkip: () -> Unit, onViewPlan: () -> Unit) {
    val date = LocalDate.ofEpochDay(missedDay.effectiveEpochDay)
    AlertDialog(
        // A no-op, not onSkip: skipping is a real, persistent mutation (status -> SKIPPED) and
        // shouldn't fire from an implicit back-press/outside-tap — the user must pick one of the
        // 3 explicit options below. See Gate 8 review: an earlier version wired this to onSkip.
        onDismissRequest = {},
        title = { Text(text = stringResource(R.string.dashboard_missed_day_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(
                        R.string.dashboard_missed_day_body,
                        stringResource(date.dayOfWeek.longLabelRes()),
                        sessionLabelText(missedDay.sessionType),
                    ),
                )
                Text(
                    text = stringResource(R.string.dashboard_missed_day_view_plan),
                    style = HrType.labelM,
                    color = HrColors.Accent,
                    modifier = Modifier.heightIn(min = Dimens.MinTouchTarget).clickable(role = Role.Button, onClick = onViewPlan).wrapContentHeight(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onPushToday) {
                Text(text = stringResource(R.string.dashboard_missed_day_push_today))
            }
        },
        dismissButton = {
            TextButton(onClick = onSkip) {
                Text(text = stringResource(R.string.dashboard_missed_day_skip))
            }
        },
    )
}

