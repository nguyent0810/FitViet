package com.fitviet.app.ui.common

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitviet.app.R
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes

/**
 * Redesign Gate 3d — the small "‹" back affordance every Hr-token drill-in screen needs, extracted
 * from what used to be a private copy inside [com.fitviet.app.ui.monthlyplan.MonthlyPlanDetailScreen]
 * once Gate 3d's own drill-in screens (Handbook, Handbook muscle group, Exercise detail) needed the
 * same thing a second/third/fourth time (4 call sites total after this extraction).
 *
 * The visual chip is 40dp (34dp before P1-11 raised the target to 48dp), but
 * the actual tap target is 48dp ([com.fitviet.app.ui.theme.Dimens.MinTouchTarget]), via an outer
 * clickable box the visual chip sits inside. A same-sized 34dp *legacy*-token back chip elsewhere
 * in this codebase was already flagged and bumped to 44dp for the same reason (see PROGRESS.md's
 * own record of that fix) — this extraction fixes it correctly the first time here rather than
 * repeating that defect across 4 new call sites at once.
 *
 * [Alignment.CenterStart], not [Alignment.Center] — every call site's own left edge is already
 * flush with the screen's [com.fitviet.app.ui.theme.HrDimens.ScreenPaddingHorizontal] (matching
 * every card/text below it on the same screen), so growing the tap target only on the trailing
 * side keeps that shared left margin intact instead of shifting the visible chip 5dp off it. The
 * extra room lands between the chip and the row's next child, which is exactly where the pre-Gate-
 * 3d 34dp chip's own `spacedBy(12.dp)` already expected slack to be absorbed — so call sites keep
 * that same plain `spacedBy(12.dp)`, no per-call-site compensation needed.
 *
 * Accessibility: the "‹" glyph means nothing to a screen reader (TalkBack reads it as "single left
 * pointing angle quotation mark"), so the glyph's own semantics are cleared and the tap target
 * announces as a button labelled "Quay lại"/"Back". The ripple is drawn on the visible 40dp chip
 * (shared interaction source), not as a 48dp square around it.
 */
@Composable
fun HrBackChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val backLabel = stringResource(R.string.common_back)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(Dimens.MinTouchTarget)
            .semantics { contentDescription = backLabel }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                // 40dp (was 34dp): with the 48dp target, a 34dp chip left a visibly wide gap to the title.
                .size(40.dp)
                .clip(HrShapes.CardSmall)
                .background(HrColors.Surface)
                .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                .indication(interactionSource, LocalIndication.current),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "‹",
                fontFamily = HrBody,
                fontSize = 20.sp,
                color = HrColors.TextLow,
                modifier = Modifier.clearAndSetSemantics { },
            )
        }
    }
}
