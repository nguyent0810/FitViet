package com.fitviet.app.ui.legal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.HrShapes

/** Shared frame of the Legal & About pages: back chip + title, then a scrolling column. Same
 * paddings and header as SettingsScreen, which these pages are opened from. */
@Composable
internal fun LegalPage(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HrColors.Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.SectionGapSmall),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HrBackChip(onClick = onBack)
            Text(
                text = title,
                fontFamily = HrDisplay,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp,
                color = HrColors.TextHi,
                modifier = Modifier.semantics { heading() },
            )
        }
        content()
    }
}

/** A titled block of body text on a card. */
@Composable
internal fun LegalSection(heading: String, body: String) {
    LegalCard {
        Text(
            text = heading,
            fontFamily = HrBody,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = HrColors.TextHi,
            modifier = Modifier.semantics { heading() },
        )
        LegalBodyText(text = body)
    }
}

@Composable
internal fun LegalBodyText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontFamily = HrBody,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        color = HrColors.TextMid,
        modifier = modifier,
    )
}

@Composable
internal fun LegalCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .padding(Dimens.CardPaddingLarge),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
internal fun LegalCaption(text: String) {
    Text(text = text, fontFamily = HrBody, fontSize = 12.sp, color = HrColors.TextFaint)
}
