package com.fitviet.app.ui.nutrition.plan

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.nutrition.rememberFullSheetState
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.Motion
import com.fitviet.app.util.formatVi
import kotlin.math.abs

/**
 * Gate C8 — driven entirely by [state] + callbacks (same dumb-sheet idiom as
 * [com.fitviet.app.ui.profile.UpdateMeasurementSheet]/[com.fitviet.app.ui.workout.TechniquePickerSheet]),
 * owned by [PlanViewModel]. Shows one candidate at a time from the already-fetched
 * [SwapUiState.alternatives] pool; W3-B: an explicit "Đổi sang món này" button applies it (tapping
 * the card still works), "Gợi ý khác ↻" cycles to the next candidate in the pool.
 *
 * Redesign Gate 5d — token re-skin: legacy `Accent`/`SurfaceCard`/`CardBorder`/`MaterialTheme.typography`
 * tokens replaced with `HrColors`/`HrDisplay`/`HrBody`/`HrShapes`/`HrDimens` (the candidate card's
 * `SurfaceCard`→`HrColors.Surface` background is this same direct translation, not `SurfaceAccent`
 * — see the call-site comment below for why that distinction matters), `containerColor =
 * HrColors.Surface` matching `TechniquePickerSheet`'s own established `ModalBottomSheet` convention.
 *
 * Not a pure token swap — one call-site change rides along, same reasoning `PlanScreen`/
 * `CalendarScreen`'s own Gate 5d doc comments give for their analogous changes: the candidate
 * card's interior padding moved off the legacy `Dimens.CardPaddingLarge` (20dp) onto a raw 16dp,
 * matching `RecipeDetailScreen`/`NutritionLibraryScreen`/`ProgramsListScreen`'s `CardRegular`
 * cards (the 15-16dp modal value across the redesign).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SwapSheet(
    state: SwapUiState,
    onReroll: () -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Fully expanded from the start: at half height the bottom actions sit under the navigation bar.
    val sheetState = rememberFullSheetState()
    val reducedMotion = rememberReducedMotion()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier
                .padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(text = stringResource(R.string.nutrition_swap_title), style = HrType.titleM, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })

            val current = state.current
            when {
                current == null && state.isLoadingAlternatives -> HrLoading(modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp))
                current == null -> HrEmptyState(
                    title = stringResource(R.string.nutrition_swap_empty),
                    body = stringResource(R.string.w3b_swap_empty_body),
                    icon = FitVietIcons.Bowl,
                    compact = true,
                )
                else -> {
                    // The next suggestion fades through, so "Gợi ý khác" visibly does something.
                    AnimatedContent(
                        targetState = current,
                        transitionSpec = {
                            fadeIn(Motion.tweenOrSnap(Motion.Duration.FadeThroughIn, delayMillis = Motion.Duration.FadeThroughOut, reduced = reducedMotion)) togetherWith
                                fadeOut(Motion.tweenOrSnap(Motion.Duration.FadeThroughOut, reduced = reducedMotion))
                        },
                        label = "swapCandidate",
                    ) { candidate ->
                        val deltaKcal = candidate.kcal - state.originalKcal
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(HrShapes.CardRegular)
                                // Surface, not SurfaceAccent: a swap candidate is not a selection state.
                                .background(HrColors.SurfaceInput)
                                .border(1.dp, HrColors.Border, HrShapes.CardRegular)
                                .semantics(mergeDescendants = true) { }
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(text = candidate.recipeName, style = HrType.titleS, color = HrColors.TextHi)
                            Text(
                                text = stringResource(R.string.w3b_swap_kcal_line, formatVi(candidate.kcal), stringResource(
                                    if (deltaKcal < 0) R.string.nutrition_swap_kcal_delta_less else R.string.nutrition_swap_kcal_delta_more,
                                    formatVi(abs(deltaKcal)),
                                )),
                                style = HrType.labelS,
                                color = if (deltaKcal < 0) HrColors.Accent else HrColors.TextLow,
                            )
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        maxItemsInEachRow = 2,
                    ) {
                        if (state.alternatives.size > 1) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Dimens.MinTouchTarget)
                                    .clip(HrShapes.ButtonSmall)
                                    .border(1.5.dp, HrColors.BorderAccentDim, HrShapes.ButtonSmall)
                                    .clickable(enabled = !state.isApplying, role = Role.Button, onClick = onReroll)
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(FitVietIcons.Repeat, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(16.dp))
                                Text(text = stringResource(R.string.w3b_swap_next), style = HrType.labelM, color = HrColors.Accent, textAlign = TextAlign.Center)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.MinTouchTarget)
                                .alpha(if (state.isApplying) 0.6f else 1f)
                                .clip(HrShapes.ButtonSmall)
                                .background(HrColors.AccentFill)
                                .clickable(enabled = !state.isApplying, role = Role.Button, onClick = onApply)
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(text = stringResource(R.string.w3b_swap_apply), style = HrType.labelM, color = HrColors.OnAccent, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            Spacer(Modifier.size(8.dp))
        }
    }
}
