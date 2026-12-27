package com.fitviet.app.ui.programs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.common.overlineCase
import com.fitviet.app.domain.TodayMonthlyPlanCard
import com.fitviet.app.ui.common.HrChevron
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.util.sessionLabelText
import com.fitviet.app.util.shortLabelRes

/* W2-I — the active-plan card cluster of the Giáo án tab, split out of ProgramsListScreen.kt
 * (which had grown past 1,000 lines) and moved to HrType. Behaviour unchanged. */

/** "Hit & Run" (Gate 63+) entry point — same accent-tinted-card treatment as Dashboard's own Quick
 * Generate CTA, so the feature reads consistently wherever it's offered. */
@Composable
internal fun GenerateMonthlyPlanHeaderCard(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(onClick = onClick)
            .clip(HrShapes.CardRegular)
            .background(HrColors.SurfaceAccent)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardRegular)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = stringResource(R.string.programs_generate_cta_title), style = HrType.labelL.copy(fontWeight = FontWeight.Bold), color = HrColors.Accent)
            Text(
                text = stringResource(R.string.programs_generate_cta_body),
                style = HrType.bodyXS,
                color = HrColors.TextMid,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Text(text = stringResource(R.string.programs_generate_cta_button), style = HrType.labelL.copy(fontWeight = FontWeight.Bold), color = HrColors.Accent)
    }
}

/** Redesign Phase 3a — the active plan's month/split/week label, progress bar and "X/Y buổi hoàn
 * thành" line. The month number is the plan's own creation month: the app has no separate plan name. */
@Composable
internal fun PlanProgressCard(plan: ActivePlanUi, onRegenerateClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardHero)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd), start = Offset(0f, 0f)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardHero)
            .padding(18.dp),
    ) {
        // W3-D: the overline used to carry month, split and week in one line and wrapped to two.
        // Now the short "THÁNG 12 · TUẦN 1/4" overline sits above the split name as the card title.
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(
                    R.string.w3d_plan_overline,
                    plan.creationMonth,
                    plan.progress.currentWeekNumber ?: 1,
                    plan.totalWeeks,
                ),
                style = HrType.overline,
                color = HrColors.Accent,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Text(
                text = stringResource(R.string.programs_plan_regenerate_link),
                style = HrType.labelXS,
                color = HrColors.TextLow,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clickable(role = Role.Button, onClick = onRegenerateClick)
                    .padding(vertical = 12.dp),
            )
        }
        Text(
            text = stringResource(splitTemplateLabelRes(plan.splitTemplate)),
            style = HrType.titleM,
            color = HrColors.TextHi,
        )
        val fraction = if (plan.progress.totalSessions > 0) plan.progress.completedSessions.toFloat() / plan.progress.totalSessions else 0f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 4.dp)
                .height(6.dp)
                .clip(PillShape)
                .background(HrColors.Border),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(PillShape)
                    .background(HrColors.Accent),
            )
        }
        Text(
            text = stringResource(R.string.programs_plan_sessions_completed, plan.progress.completedSessions, plan.progress.totalSessions),
            style = HrType.bodyXS,
            color = HrColors.TextLow,
        )
    }
}

/** Redesign Phase 3a — the highlighted "today" row, condensed vs. Dashboard's hero. Covers all six
 * [TodayMonthlyPlanCard] cases so it never contradicts Dashboard: Training shows the session and a
 * "TẬP ›" CTA; Unavailable/Completed open the day; RestDay/PlanFinished/NoPlan are status only. */
@Composable
internal fun PlanTodayCard(card: TodayMonthlyPlanCard, dayOfPlan: Int?, onStart: (dayId: Long) -> Unit, onOpenDay: (dayId: Long) -> Unit) {
    val openableDayId = when (card) {
        is TodayMonthlyPlanCard.Training -> card.dayId
        is TodayMonthlyPlanCard.Unavailable -> card.dayId
        is TodayMonthlyPlanCard.Completed -> card.dayId
        else -> null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.SurfaceAccent)
            .border(1.5.dp, HrColors.Accent, HrShapes.CardRegular)
            .let {
                if (openableDayId != null && card !is TodayMonthlyPlanCard.Training) {
                    it.clickable(role = Role.Button) { onOpenDay(openableDayId) }
                } else {
                    it
                }
            }
            .padding(15.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = if (dayOfPlan != null) {
                    stringResource(R.string.programs_today_label_with_day, dayOfPlan)
                } else {
                    stringResource(R.string.programs_today_label)
                },
                style = HrType.overline,
                color = HrColors.Accent,
            )
            val titleText = when (card) {
                is TodayMonthlyPlanCard.Training -> sessionLabelText(card.sessionType)
                TodayMonthlyPlanCard.RestDay -> stringResource(R.string.dashboard_rest_day_title)
                is TodayMonthlyPlanCard.Unavailable -> stringResource(R.string.dashboard_unavailable_title)
                is TodayMonthlyPlanCard.Completed -> stringResource(R.string.dashboard_already_completed_title)
                TodayMonthlyPlanCard.PlanFinished, TodayMonthlyPlanCard.NoPlan -> stringResource(R.string.dashboard_plan_finished_title)
            }
            Text(text = titleText, style = HrType.titleM, color = HrColors.TextHi, modifier = Modifier.padding(top = 2.dp))
            if (card is TodayMonthlyPlanCard.Training) {
                Text(
                    text = stringResource(R.string.dashboard_hero_meta_monthly_plan, card.exerciseCount, card.estimatedDurationMinutes),
                    style = HrType.bodyXS,
                    color = HrColors.TextLow,
                )
            }
        }
        if (card is TodayMonthlyPlanCard.Training) {
            Box(
                modifier = Modifier
                    .pressScale(onClick = { onStart(card.dayId) })
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .background(HrColors.AccentFill)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.programs_today_cta),
                        style = HrType.labelM.copy(fontWeight = FontWeight.Bold),
                        color = HrColors.OnAccent,
                        maxLines = 1,
                        softWrap = false,
                    )
                    HrChevron(color = HrColors.OnAccent)
                }
            }
        }
    }
}

@Composable
internal fun UpcomingDayRow(day: UpcomingDayUi, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, if (day.isRestDay) HrColors.BorderSoft else HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = stringResource(R.string.programs_upcoming_day_label, stringResource(day.dayOfWeek.shortLabelRes()), day.dayOfPlan).overlineCase(),
                style = HrType.overline,
                color = HrColors.TextFaint,
            )
            Text(
                // A future rest day gets its own neutral label, never "Hôm nay là ngày nghỉ".
                text = day.sessionType?.takeUnless { day.isRestDay }?.let { sessionLabelText(it) } ?: stringResource(R.string.programs_upcoming_rest_day),
                style = HrType.labelL,
                color = if (day.isRestDay) HrColors.TextLow else HrColors.TextMid,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Chevron()
    }
}

@Composable
internal fun Chevron() {
    Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(18.dp))
}
