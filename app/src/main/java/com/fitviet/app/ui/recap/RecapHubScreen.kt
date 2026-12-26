package com.fitviet.app.ui.recap

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.highlights.RecapEntry
import com.fitviet.app.data.highlights.RecapIndex
import com.fitviet.app.domain.recap.RecapPeriod
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrErrorState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.entranceFade
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.premiumShadow
import com.fitviet.app.util.labelRes

/** W2-C — every recap the user can open: this season's year in review, then finished months. */
@Composable
fun RecapHubScreen(viewModel: RecapHubViewModel, onBack: () -> Unit, onOpen: (RecapPeriod) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = onBack)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.w2c_hub_title), style = HrType.headlineM, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
                Text(text = stringResource(R.string.w2c_hub_subtitle), style = HrType.bodyXS, color = HrColors.TextLow)
            }
        }
        when (val s = state) {
            RecapHubUiState.Loading -> HrLoading(Modifier.padding(Dimens.ScreenPaddingHorizontal))
            RecapHubUiState.Failed -> HrErrorState(onRetry = viewModel::retry, modifier = Modifier.padding(Dimens.ScreenPaddingHorizontal))
            is RecapHubUiState.Ready -> RecapHubContent(index = s.index, onOpen = onOpen)
        }
    }
}

@Composable
private fun RecapHubContent(index: RecapIndex, onOpen: (RecapPeriod) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Dimens.ScreenPaddingHorizontal, end = Dimens.ScreenPaddingHorizontal, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        index.year?.let { year -> item(key = "year") { YearCard(entry = year, onClick = { onOpen(year.period) }) } }
        if (index.year == null && index.months.isEmpty()) {
            item(key = "empty") {
                val body = index.nextOpensOn?.let { stringResource(R.string.w2c_empty_next, shortDate(it)) } ?: stringResource(R.string.w2c_empty_no_session)
                HrEmptyState(
                    title = stringResource(R.string.w2c_empty_title),
                    body = body,
                    icon = FitVietIcons.Calendar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(HrShapes.CardRegular)
                        .background(HrColors.Surface)
                        .border(1.dp, HrColors.Border, HrShapes.CardRegular),
                )
            }
        }
        if (index.months.isNotEmpty()) {
            item(key = "months_header") {
                Text(
                    text = stringResource(R.string.w2c_months_header),
                    style = HrType.titleS,
                    color = HrColors.TextHi,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp).semantics { heading() },
                )
            }
            items(index.months, key = { it.period.key }) { entry -> MonthRow(entry = entry, onClick = { onOpen(entry.period) }) }
        }
        item(key = "rule") {
            Text(
                text = stringResource(R.string.w2c_year_rule),
                style = HrType.caption,
                color = HrColors.TextLow,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun YearCard(entry: RecapEntry, onClick: () -> Unit) {
    val title = stringResource(R.string.w2c_year_title, entry.period.start.year)
    val meta = entryMeta(entry)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .entranceFade()
            .premiumShadow(radius = 18.dp, accentBloom = true)
            .clip(HrShapes.CardHero)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardHero)
            .pressScale(enabled = true, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "$title, $meta" }
            .padding(Dimens.CardPaddingLarge),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.w2c_cover_eyebrow).uppercase(androidx.compose.ui.platform.LocalConfiguration.current.locales[0] ?: java.util.Locale.ROOT),
                style = HrType.overline,
                color = HrColors.Accent,
                modifier = Modifier.weight(1f),
            )
            if (!entry.opened) NewPill()
        }
        Text(text = title, style = HrType.displayS, color = HrColors.TextHi)
        Text(text = meta, style = HrType.bodyM, color = HrColors.TextMid)
        Text(text = stringResource(R.string.w2c_year_hub_body), style = HrType.bodyS, color = HrColors.TextLow)
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .heightIn(min = Dimens.MinTouchTarget)
                .clip(HrShapes.ButtonCta)
                .background(HrColors.AccentFill)
                .padding(horizontal = 22.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = stringResource(R.string.w2c_open), style = HrType.button, color = HrColors.OnAccent)
        }
    }
}

@Composable
private fun MonthRow(entry: RecapEntry, onClick: () -> Unit) {
    val month = stringResource(entry.period.start.month.labelRes())
    val title = stringResource(R.string.w2c_month_title, month, entry.period.start.year)
    val meta = entryMeta(entry)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .pressScale(enabled = true, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "$title, $meta" }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier.size(44.dp).clip(HrShapes.CardSmall).background(HrColors.SurfaceAccent),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = entry.period.start.monthValue.toString(), style = HrType.numericS, color = HrColors.Accent)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = HrType.labelL, color = HrColors.TextHi)
            Text(text = meta, style = HrType.bodyS, color = HrColors.TextLow)
        }
        if (!entry.opened) NewPill()
        Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun NewPill() {
    Text(
        text = stringResource(R.string.w2c_new),
        style = HrType.labelXS,
        color = HrColors.OnAccent,
        modifier = Modifier.clip(HrShapes.ButtonSmall).background(HrColors.AccentFill).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun entryMeta(entry: RecapEntry): String = if (entry.volumeKg > 0) {
    pluralStringResource(R.plurals.w2c_count_workouts, entry.sessions, entry.sessions) + " · " +
        stringResource(R.string.w2c_tonnes, formatNumber(entry.volumeKg / 1000.0, uiLocale(), 1))
} else {
    pluralStringResource(R.plurals.w2c_count_workouts, entry.sessions, entry.sessions)
}
