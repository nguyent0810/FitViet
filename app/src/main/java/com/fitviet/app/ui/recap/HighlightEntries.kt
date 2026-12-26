package com.fitviet.app.ui.recap

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitviet.app.R
import com.fitviet.app.data.highlights.HighlightsRepository
import com.fitviet.app.data.highlights.HomeHighlight
import com.fitviet.app.domain.achievements.AchievementCatalog
import com.fitviet.app.domain.recap.RecapKind
import com.fitviet.app.domain.recap.RecapPeriod
import com.fitviet.app.ui.achievements.AchievementBadge
import com.fitviet.app.ui.achievements.nameRes
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.labelRes
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** What the Progress-tab row shows. */
data class HighlightsEntryState(
    val unlocked: Int = 0,
    val total: Int = AchievementCatalog.ALL.size,
    val hasNewBadges: Boolean = false,
    /** The newest recap ready to open, if any. */
    val readyRecap: RecapPeriod? = null,
    val readyRecapIsNew: Boolean = false,
    /** The most recently unlocked badge, shown on the tile. */
    val showcaseId: String? = null,
    val isLoaded: Boolean = false,
)

class HighlightsEntryViewModel(repository: HighlightsRepository) : ViewModel() {
    val entry: StateFlow<HighlightsEntryState> = combine(repository.observeBoard(), repository.observeRecapIndex()) { board, index ->
        val ready = index.year ?: index.months.firstOrNull()
        HighlightsEntryState(
            unlocked = board.unlockedCount,
            total = board.total,
            hasNewBadges = board.newItems.isNotEmpty(),
            readyRecap = ready?.period,
            readyRecapIsNew = ready?.opened == false,
            showcaseId = board.items.filter { it.isUnlocked }.maxByOrNull { it.unlockedOn!! }?.achievement?.id,
            isLoaded = true,
        )
    }.catch { emit(HighlightsEntryState(isLoaded = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HighlightsEntryState())

    val homeHighlight: StateFlow<HomeHighlight?> = repository.observeHomeHighlight()
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    class Factory(private val repository: HighlightsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = HighlightsEntryViewModel(repository) as T
    }
}

/**
 * The Progress tab's entry: one card, two rows, "Thành tựu · 25/33 huy hiệu" and "Tổng kết" (naming
 * the recap that is ready). A lime dot marks badges or a recap not seen yet. Rows, not side-by-side
 * tiles, so long labels and large font sizes never truncate.
 */
@Composable
fun ProgressHighlightsRow(repository: HighlightsRepository, onOpenAchievements: () -> Unit, onOpenRecaps: () -> Unit) {
    val viewModel: HighlightsEntryViewModel = viewModel(factory = HighlightsEntryViewModel.Factory(repository))
    val state by viewModel.entry.collectAsStateWithLifecycle()
    if (!state.isLoaded) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular),
    ) {
        EntryRow(
            title = stringResource(R.string.w2b_entry_title),
            value = pluralStringResource(R.plurals.w2b_entry_value, state.total, state.unlocked, state.total),
            dot = state.hasNewBadges,
            onClick = onOpenAchievements,
        ) {
            val showcase = state.showcaseId?.let { AchievementCatalog.byId(it) }
            AchievementBadge(achievement = showcase ?: AchievementCatalog.ALL.first(), unlocked = showcase != null, progress = 0f, size = 44.dp, showRing = false)
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(HrColors.Border))
        val ready = state.readyRecap
        EntryRow(
            title = stringResource(R.string.w2c_entry_title),
            value = when (ready?.kind) {
                RecapKind.YEAR -> stringResource(R.string.w2c_entry_value_year, ready.start.year)
                RecapKind.MONTH -> stringResource(R.string.w2c_entry_value_month, stringResource(ready.start.month.labelRes()))
                else -> stringResource(R.string.w2c_entry_value_default)
            },
            dot = state.readyRecapIsNew,
            onClick = onOpenRecaps,
        ) {
            Box(Modifier.size(44.dp).clip(HrShapes.CardSmall).background(HrColors.SurfaceAccent), contentAlignment = Alignment.Center) {
                Icon(imageVector = FitVietIcons.Calendar, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun EntryRow(title: String, value: String, dot: Boolean, onClick: () -> Unit, leading: @Composable () -> Unit) {
    val newLabel = stringResource(R.string.w2b_badge_a11y_new)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .pressScale(enabled = true, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "$title, $value" + if (dot) ", $newLabel" else "" }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(modifier = Modifier.clearAndSetSemantics { }) { leading() }
        Column(modifier = Modifier.weight(1f).clearAndSetSemantics { }) {
            Text(text = title, style = HrType.labelL, color = HrColors.TextHi)
            Text(text = value, style = HrType.bodyS, color = HrColors.TextLow)
        }
        if (dot) Box(Modifier.size(8.dp).clip(HrShapes.ButtonCta).background(HrColors.AccentFill).clearAndSetSemantics { })
        Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(20.dp).clearAndSetSemantics { })
    }
}

/**
 * Home's one highlight card: "Năm 2026 của bạn đã sẵn sàng" in recap season, else newly unlocked
 * badges. Shows nothing at all otherwise, so Home never grows an empty slot.
 */
@Composable
fun HomeHighlightCard(repository: HighlightsRepository, onOpenRecap: (RecapPeriod) -> Unit, onOpenAchievements: () -> Unit) {
    val viewModel: HighlightsEntryViewModel = viewModel(factory = HighlightsEntryViewModel.Factory(repository))
    val highlight by viewModel.homeHighlight.collectAsStateWithLifecycle()
    // Keep the last content while the exit animation runs.
    var shown by remember { mutableStateOf(highlight) }
    highlight?.let { shown = it }
    AnimatedVisibility(visible = highlight != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        when (val h = shown) {
            is HomeHighlight.RecapReady -> HighlightCardLayout(
                title = when (h.period.kind) {
                    RecapKind.YEAR -> stringResource(R.string.w2c_home_year_title, h.period.start.year)
                    else -> stringResource(R.string.w2c_home_month_title, stringResource(h.period.start.month.labelRes()))
                },
                body = stringResource(R.string.w2c_home_body),
                action = stringResource(R.string.w2c_home_action),
                onClick = { onOpenRecap(h.period) },
            ) {
                Box(Modifier.size(52.dp).clip(HrShapes.CardSmall).background(HrColors.AccentFill), contentAlignment = Alignment.Center) {
                    Icon(imageVector = FitVietIcons.Spark, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(28.dp))
                }
            }
            is HomeHighlight.NewBadges -> {
                val badges = h.ids.mapNotNull { AchievementCatalog.byId(it) }
                val first = badges.firstOrNull() ?: return@AnimatedVisibility
                val firstName = stringResource(first.nameRes())
                HighlightCardLayout(
                    title = stringResource(R.string.w2b_home_new_title),
                    body = if (badges.size > 1) pluralStringResource(R.plurals.w2b_home_new_more, badges.size - 1, firstName, badges.size - 1) else firstName,
                    action = stringResource(R.string.w2b_home_new_action),
                    onClick = onOpenAchievements,
                ) {
                    AchievementBadge(achievement = first, unlocked = true, progress = 1f, size = 56.dp, showRing = false)
                }
            }
            null -> Unit
        }
    }
}

@Composable
private fun HighlightCardLayout(title: String, body: String, action: String, onClick: () -> Unit, leading: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardRegular)
            .pressScale(enabled = true, role = Role.Button, onClickLabel = action, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = "$title. $body" }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(modifier = Modifier.clearAndSetSemantics { }) { leading() }
        Column(modifier = Modifier.weight(1f).clearAndSetSemantics { }, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = HrType.titleS, color = HrColors.TextHi)
            Text(text = body, style = HrType.bodyS, color = HrColors.TextMid, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(text = action, style = HrType.labelS, color = HrColors.Accent, modifier = Modifier.padding(top = 4.dp))
        }
        Icon(imageVector = FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(20.dp).clearAndSetSemantics { })
    }
}
