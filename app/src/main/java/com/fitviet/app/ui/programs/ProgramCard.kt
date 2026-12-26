package com.fitviet.app.ui.programs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.ProgramDifficulty
import com.fitviet.app.ui.common.musclemap.MuscleBodyMap
import com.fitviet.app.ui.common.musclemap.regionList
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape

/**
 * W2-I — a compact program card: a small body map of what the program trains, the localized title,
 * "hợp với ai", and the facts people choose by (days per week, length, level, equipment). No
 * "MIỄN PHÍ" badge: everything in FitViet is free, so the badge said nothing. The whole card opens the
 * program's detail; starting a program is a deliberate step there, never a stray tap here.
 */
@Composable
fun ProgramCard(card: ProgramCardUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val program = card.program
    val openLabel = stringResource(R.string.w2i_card_open_cd)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(enabled = true, onClickLabel = openLabel, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(if (card.isActive) 1.5.dp else 1.dp, if (card.isActive) HrColors.Accent else HrColors.Border, HrShapes.CardRegular)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        ProgramFocusThumb(focus = card.focus, size = 76.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (card.isActive) ActiveProgramPill()
            Text(
                text = programTitle(program),
                style = HrType.titleS,
                color = HrColors.TextHi,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = programAudience(program),
                style = HrType.bodyS,
                color = HrColors.TextLow,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            ProgramFactChips(program = program, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

/** "Đang theo" — the active plan came from this program. */
@Composable
fun ActiveProgramPill(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.w2i_card_active).uppercase(),
        style = HrType.overline,
        color = HrColors.OnAccent,
        maxLines = 1,
        modifier = modifier
            .clip(PillShape)
            .background(HrColors.AccentFill)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** Days per week · weeks · level (with bars) · equipment, as small chips that wrap at large font sizes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgramFactChips(program: ProgramEntity, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        FactChip(text = stringResource(R.string.w2i_card_days, program.sessionsPerWeek), emphasized = true)
        FactChip(text = stringResource(R.string.w2i_card_weeks, program.durationWeeks))
        LevelChip(level = program.level)
        FactChip(text = programEquipmentLabel(program.equipment))
    }
}

@Composable
private fun FactChip(text: String, emphasized: Boolean = false) {
    Text(
        text = text,
        style = HrType.labelXS,
        color = if (emphasized) HrColors.Accent else HrColors.TextMid,
        maxLines = 1,
        modifier = Modifier
            .clip(PillShape)
            .background(if (emphasized) HrColors.SurfaceAccent else HrColors.SurfaceInput)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun LevelChip(level: String) {
    Row(
        modifier = Modifier
            .clip(PillShape)
            .background(HrColors.SurfaceInput)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DifficultyBars(level = level)
        Text(text = programLevelLabel(level), style = HrType.labelXS, color = HrColors.TextMid, maxLines = 1)
    }
}

/** Feature #8 (Gate 42) — 3 uniform flat bars filled up to [ProgramDifficulty.levelSteps]. Unrated
 * ("Mọi trình độ" or an imported level) uses [HrColors.GlyphFaint] for its empty bars, distinct from
 * a rated card's [HrColors.BarDim], so "no rating" never reads as "Beginner". Decorative: the level
 * label next to it carries the meaning. */
@Composable
fun DifficultyBars(level: String, barWidth: Dp = 10.dp) {
    val steps = ProgramDifficulty.levelSteps(level)
    val emptyColor = if (steps == null) HrColors.GlyphFaint else HrColors.BarDim
    Row(modifier = Modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(3) { index ->
            val filled = steps != null && index < steps
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(4.dp)
                    .clip(PillShape)
                    .background(if (filled) HrColors.Accent else emptyColor),
            )
        }
    }
}

/** The program's body map on a soft accent tile. Before the catalog has loaded every muscle is
 * level 0, which draws the plain silhouette rather than an empty box. */
@Composable
fun ProgramFocusThumb(focus: Map<MuscleRegion, Int>, size: Dp, modifier: Modifier = Modifier) {
    val top = focus.entries.filter { it.value > 0 }.sortedByDescending { it.value }.take(3).map { it.key }
    val description = if (top.isEmpty()) "" else stringResource(R.string.w2i_card_map_cd, regionList(top))
    Box(
        modifier = modifier
            .size(size)
            .clip(HrShapes.CardSmall)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd)))
            .border(1.dp, HrColors.BorderSoft, HrShapes.CardSmall)
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        MuscleBodyMap(levels = focus, description = description, showSideLabels = false)
    }
}
