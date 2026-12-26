package com.fitviet.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.common.overlineCase
import com.fitviet.app.domain.CoachInsight
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.formatCompactKg
import com.fitviet.app.util.formatVi
import com.fitviet.app.util.labelRes

/** What a coach hint's button does; [DashboardScreen] maps each to a navigation callback. */
internal sealed interface CoachAction {
    data object StartWorkout : CoachAction
    data object ViewPlan : CoachAction
    data object OpenNutrition : CoachAction
    data class OpenExercise(val exerciseId: Long) : CoachAction
    data class OpenMuscleGroup(val muscleGroupCode: String) : CoachAction
}

internal fun CoachInsight.action(): CoachAction = when (this) {
    is CoachInsight.WeekClose -> CoachAction.StartWorkout
    is CoachInsight.TonnageNear -> CoachAction.StartWorkout
    is CoachInsight.DeloadAhead -> CoachAction.ViewPlan
    is CoachInsight.LowProtein -> CoachAction.OpenNutrition
    is CoachInsight.Stalled -> CoachAction.OpenExercise(exerciseId)
    is CoachInsight.Neglected -> CoachAction.OpenMuscleGroup(muscleGroup.name)
}

private data class CoachCopy(val title: String, val body: String, val action: String)

@Composable
private fun CoachInsight.copy(): CoachCopy = when (this) {
    is CoachInsight.WeekClose -> CoachCopy(
        title = if (streakWeeks > 0) {
            stringResource(R.string.w1c_coach_week_title_streak, streakWeeks)
        } else {
            stringResource(R.string.w1c_coach_week_title_new)
        },
        body = pluralStringResource(R.plurals.w1c_coach_week_body, remaining, remaining, daysLeft),
        action = stringResource(R.string.w1c_coach_week_action),
    )
    is CoachInsight.DeloadAhead -> CoachCopy(
        title = stringResource(if (startsInDays == 0) R.string.w1c_coach_deload_title_now else R.string.w1c_coach_deload_title_next),
        body = if (startsInDays == 0) {
            stringResource(R.string.w1c_coach_deload_body_now)
        } else {
            pluralStringResource(R.plurals.w1c_coach_deload_body_next, startsInDays, startsInDays)
        },
        action = stringResource(R.string.w1c_coach_deload_action),
    )
    is CoachInsight.Stalled -> CoachCopy(
        title = stringResource(R.string.w1c_coach_stalled_title, exerciseName),
        body = pluralStringResource(R.plurals.w1c_coach_stalled_body, sessions, sessions),
        action = stringResource(R.string.w1c_coach_stalled_action),
    )
    is CoachInsight.Neglected -> CoachCopy(
        title = stringResource(R.string.w1c_coach_neglected_title, days, stringResource(muscleGroup.labelRes())),
        body = stringResource(R.string.w1c_coach_neglected_body),
        action = stringResource(R.string.w1c_coach_neglected_action),
    )
    is CoachInsight.TonnageNear -> CoachCopy(
        title = stringResource(R.string.w1c_coach_tonnage_title, formatVi(milestoneKg / 1000.0)),
        body = stringResource(R.string.w1c_coach_tonnage_body, formatCompactKg(remainingKg)),
        action = stringResource(R.string.w1c_coach_tonnage_action),
    )
    is CoachInsight.LowProtein -> CoachCopy(
        title = stringResource(R.string.w1c_coach_protein_title),
        body = stringResource(R.string.w1c_coach_protein_body, averageG, targetG),
        action = stringResource(R.string.w1c_coach_protein_action),
    )
}

/** W1-C "Gợi ý cho bạn": one hint from the user's own data, one action, and "hide for today". */
@Composable
internal fun CoachCard(insight: CoachInsight, onAction: (CoachAction) -> Unit, onHide: () -> Unit) {
    val copy = insight.copy()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardRegular)
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(28.dp).clip(CircleShape).background(HrColors.SurfaceAccent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = FitVietIcons.Spark, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.w1c_coach_title).overlineCase(),
                style = HrType.overline,
                color = HrColors.Accent,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Box(
                modifier = Modifier
                    .size(Dimens.MinTouchTarget)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onHide),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = FitVietIcons.Close,
                    contentDescription = stringResource(R.string.w1c_coach_hide),
                    tint = HrColors.TextLow,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column(modifier = Modifier.padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = copy.title, style = HrType.titleS, color = HrColors.TextHi)
            Text(text = copy.body, style = HrType.bodyS, color = HrColors.TextMid)
        }
        Box(
            modifier = Modifier
                .padding(top = 6.dp, end = 12.dp)
                .heightIn(min = Dimens.MinTouchTarget)
                .pressScale(onClick = { onAction(insight.action()) })
                .clip(HrShapes.ButtonSmall)
                .background(HrColors.SurfaceAccent)
                .border(1.dp, HrColors.BorderAccentDim, HrShapes.ButtonSmall)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = copy.action, style = HrType.labelM, color = HrColors.Accent)
        }
    }
}
