package com.fitviet.app.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType

/**
 * r2-craft-rest — the one "Xem lịch tháng ›"-style text link: label plus a drawn chevron (never the
 * "›" glyph, which sits low in Archivo and reads as punctuation to TalkBack). At least 48dp tall,
 * announced as a button with just its label.
 */
@Composable
fun HrTextLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = HrColors.Accent,
    style: TextStyle = HrType.labelS,
    horizontalPadding: Dp = 8.dp,
) {
    Row(
        modifier = modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = horizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = text, style = style, color = color, maxLines = 1)
        HrChevron(color = color)
    }
}

/** The trailing chevron of rows and links, decorative (the row's label says where it goes). */
@Composable
fun HrChevron(color: Color = HrColors.TextLow, size: Dp = 16.dp) {
    Icon(
        imageVector = FitVietIcons.ChevronRight,
        contentDescription = null,
        tint = color,
        modifier = Modifier.size(size).clearAndSetSemantics { },
    )
}
