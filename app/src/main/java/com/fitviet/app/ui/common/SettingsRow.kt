package com.fitviet.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrType

/**
 * One label/value settings row, tap-to-act if [onClick] is non-null (a static informational row,
 * like "Sao lưu dữ liệu," passes `null`). Extracted from `ProfileScreen.kt` in Gate 37 so both
 * `ProfileScreen`/`ProfileEditScreen` and the new `ui/settings/SettingsScreen.kt` share one
 * implementation instead of two copies drifting apart.
 *
 * Redesign Gate 7a — sizes (15sp label / 14sp value) match the mock's own literal row markup,
 * checked against both its grouped-card form (`SETTINGS`, ~L691) and its standalone-card form
 * (`PROFILE OVERLAY`, ~L338-340) — [showDivider] is what tells the two apart, not a separate style.
 *
 * Layout: the label takes the remaining width and wraps; the value is capped at 180dp and
 * ellipsized, so a long value (a display name, a translated unit label at a large font scale) can
 * no longer push the label off-screen or itself past the card edge — the old plain `SpaceBetween`
 * row had no such guard. A tappable row announces as a button and is never shorter than 48dp.
 */
@Composable
fun SettingsRow(
    label: String,
    value: String,
    onClick: (() -> Unit)?,
    valueColor: Color = HrColors.TextLow,
    valueBold: Boolean = false,
    showDivider: Boolean = true,
    chevron: Boolean = false,
) {
    // r2-craft-rest: a value still ending in the old "›" glyph gets the drawn chevron instead.
    val glyph = value.trimEnd().endsWith('›')
    SettingsRowLayout(
        label = label,
        value = if (glyph) value.trimEnd().removeSuffix("›").trimEnd() else value,
        valueColor = valueColor,
        valueBold = valueBold,
        showDivider = showDivider,
        chevron = chevron || glyph,
        // A tappable row merges its texts through clickable; a static one merges them explicitly, so
        // TalkBack reads "label, value" as one item either way.
        interaction = if (onClick != null) {
            Modifier.clickable(role = Role.Button, onClick = onClick)
        } else {
            Modifier.semantics(mergeDescendants = true) {}
        },
    )
}

@Composable
private fun SettingsRowLayout(
    label: String,
    value: String,
    valueColor: Color,
    valueBold: Boolean,
    showDivider: Boolean,
    chevron: Boolean,
    interaction: Modifier,
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.MinTouchTarget)
                .then(interaction)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = HrType.labelL,
                color = HrColors.TextHi,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Text(
                text = value,
                style = HrType.bodyM,
                color = valueColor,
                fontWeight = if (valueBold) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 180.dp),
            )
            if (chevron) {
                Spacer(Modifier.width(4.dp))
                HrChevron(color = valueColor)
            }
        }
        if (showDivider) {
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(HrColors.Border))
        }
    }
}
