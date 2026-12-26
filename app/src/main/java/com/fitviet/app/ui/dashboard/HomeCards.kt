package com.fitviet.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.domain.DayPeriod
import com.fitviet.app.domain.KcalSummary
import com.fitviet.app.domain.UpcomingReminder
import com.fitviet.app.domain.avatarInitials
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.profile.AvatarStyle
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.longLabelRes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.ui.platform.testTag

/** Home header: date line, a greeting phrased for the time of day, and the profile avatar
 * (initials, or a person glyph while no name is set — never a "?"). */
@Composable
internal fun HomeHeader(today: LocalDate, period: DayPeriod, displayName: String, avatarId: Int, onAvatarClick: () -> Unit) {
    // P1-13: takes the date and day period, not a LocalDateTime: `now` differs on every
    // recomposition of Home, which made this header recompose with every card update.
    val name = displayName.trim()
    val greeting = if (name.isEmpty()) {
        stringResource(period.greetingRes())
    } else {
        stringResource(period.greetingNamedRes(), name)
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = stringResource(R.string.dashboard_date_line, stringResource(today.dayOfWeek.longLabelRes()), today.dayOfMonth, today.monthValue),
                style = HrType.bodyS,
                color = HrColors.TextLow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = greeting,
                style = HrType.headlineL,
                color = HrColors.TextHi,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
        }
        HomeAvatar(name = name, avatarId = avatarId, onClick = onAvatarClick)
    }
}

private fun DayPeriod.greetingRes(): Int = when (this) {
    DayPeriod.MORNING -> R.string.w3_home_greeting_morning
    DayPeriod.NOON -> R.string.w3_home_greeting_noon
    DayPeriod.AFTERNOON -> R.string.w3_home_greeting_afternoon
    DayPeriod.EVENING -> R.string.w3_home_greeting_evening
    DayPeriod.NIGHT -> R.string.w3_home_greeting_night
}

private fun DayPeriod.greetingNamedRes(): Int = when (this) {
    DayPeriod.MORNING -> R.string.w3_home_greeting_morning_named
    DayPeriod.NOON -> R.string.w3_home_greeting_noon_named
    DayPeriod.AFTERNOON -> R.string.w3_home_greeting_afternoon_named
    DayPeriod.EVENING -> R.string.w3_home_greeting_evening_named
    DayPeriod.NIGHT -> R.string.w3_home_greeting_night_named
}

@Composable
private fun HomeAvatar(name: String, avatarId: Int, onClick: () -> Unit) {
    val style = AvatarStyle.fromId(avatarId)
    val initials = remember(name) { avatarInitials(name) }
    val label = stringResource(R.string.dashboard_profile_cd)
    Box(
        modifier = Modifier
            .size(Dimens.MinTouchTarget)
            .clip(style.shape)
            .background(style.background)
            .then(style.border?.let { Modifier.border(1.5.dp, it, style.shape) } ?: Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (initials.isEmpty()) {
            Icon(imageVector = FitVietIcons.Person, contentDescription = null, tint = style.content, modifier = Modifier.size(24.dp))
        } else {
            Text(text = initials, style = if (initials.length > 1) HrType.titleS else HrType.titleM, color = style.content, maxLines = 1)
        }
    }
}

/** One quick action tile: icon in a tinted circle and a short (≤2 line) label. */
internal data class QuickAction(val icon: ImageVector, val labelRes: Int, val onClick: () -> Unit, val testTag: String = "")

@Composable
internal fun QuickActionsRow(actions: List<QuickAction>) {
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        actions.forEach { action ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(HrShapes.CardSmall)
                    .background(HrColors.Surface)
                    .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                    .clickable(role = Role.Button, onClick = action.onClick)
                    .testTag(action.testTag)
                    .padding(horizontal = 4.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(HrColors.SurfaceAccent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(imageVector = action.icon, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(22.dp))
                }
                Text(
                    text = stringResource(action.labelRes),
                    style = HrType.labelXS,
                    color = HrColors.TextMid,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** "Dinh dưỡng hôm nay": kcal left against the personal target. Going over is shown in a neutral
 * tone (plan §4.5), never red. */
@Composable
internal fun NutritionMiniCard(summary: KcalSummary, onClick: () -> Unit) {
    val over = summary.over > 0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(HrColors.SurfaceAccent), contentAlignment = Alignment.Center) {
                Icon(imageVector = FitVietIcons.Bowl, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.w3_home_nutrition_title), style = HrType.labelL, color = HrColors.TextHi)
                Text(
                    text = stringResource(R.string.w3_home_nutrition_eaten, summary.eaten, summary.goal),
                    style = HrType.bodyXS,
                    color = HrColors.TextLow,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = (if (over) summary.over else summary.left).toString(),
                    style = HrType.numericS,
                    color = if (over) HrColors.TextMid else HrColors.Accent,
                )
                Text(
                    text = stringResource(if (over) R.string.w3_home_nutrition_over else R.string.w3_home_nutrition_left),
                    style = HrType.caption,
                    color = HrColors.TextLow,
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(HrColors.BarDim)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(summary.fraction)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(if (over) HrColors.TextLow else HrColors.Accent),
            )
        }
    }
}

/** The next armed reminder ("Nhắc tiếp theo: Thứ Ba 07:00"), or an invitation to set one. */
@Composable
internal fun ReminderRow(upcoming: UpcomingReminder?, today: LocalDate, onClick: () -> Unit) {
    val text = if (upcoming == null) {
        stringResource(R.string.w3_home_reminder_none)
    } else {
        val date = upcoming.at.toLocalDate()
        val time = upcoming.at.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
        val day = when (date) {
            today -> stringResource(R.string.w3_home_today)
            today.plusDays(1) -> stringResource(R.string.w3_home_tomorrow)
            else -> stringResource(date.dayOfWeek.longLabelRes())
        }
        stringResource(R.string.w3_home_reminder_next, day, time)
    }
    val label = upcoming?.reminder?.label?.trim().orEmpty()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(imageVector = FitVietIcons.Bell, contentDescription = null, tint = if (upcoming != null) HrColors.Accent else HrColors.TextLow, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = text, style = HrType.labelM, color = HrColors.TextHi)
            if (label.isNotEmpty()) Text(text = label, style = HrType.bodyXS, color = HrColors.TextLow, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextFaint, modifier = Modifier.size(18.dp))
    }
}
