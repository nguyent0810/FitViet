package com.fitviet.app.ui.programs

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.ui.common.HrAutoShrinkText
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.ShimmerBlock
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.quickgenerate.GenerateSheet
import com.fitviet.app.ui.quickgenerate.QuickGenerateViewModel
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType

/**
 * The "Giáo án" tab: the active plan's progress/today/upcoming cards, the auto-generate entry point,
 * search and filters, and the program cards.
 *
 * W2-I — a program card now opens [ProgramDetailScreen] (week-by-week preview, "why", start/switch
 * with a clear confirmation) instead of generating a plan on tap; "Nhập tệp" opens the import
 * preview ([ProgramImportScreen]) instead of importing blindly. The file was split: the plan cards
 * live in ProgramsPlanCards.kt, search/filter rows in ProgramsSearch.kt, the card in ProgramCard.kt.
 */
@Composable
fun ProgramsListScreen(
    viewModel: ProgramsViewModel,
    onOpenProgram: (programId: Long) -> Unit,
    /** A file the user picked with "Nhập tệp"; the caller opens the import preview for it. */
    onImportFile: (Uri) -> Unit,
    onExerciseClick: (ExerciseEntity) -> Unit,
    // Redesign Gate 3c — GenerateSheet's own state holder, hosted by this screen.
    quickGenerateViewModel: QuickGenerateViewModel,
    // The sheet's CTA: generate + await + navigate-to-Home + error message, done by the nav host.
    onGenerateConfirmed: () -> Unit,
    onStartMonthlyPlanDay: (dayId: Long) -> Unit,
    onOpenMonthlyPlanDay: (dayId: Long) -> Unit,
    onViewFullMonth: () -> Unit,
    onOpenExerciseLibrary: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Same confirm gate as before for the generate sheet: generating replaces the active plan.
    var pendingRegenerateConfirm by remember { mutableStateOf(false) }
    var isGenerateSheetOpen by rememberSaveable { mutableStateOf(false) }
    val openGenerateSheet = {
        quickGenerateViewModel.refreshPrefill()
        isGenerateSheetOpen = true
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onImportFile(uri)
    }

    // The text query also matches the displayed, localized title ("day keo chan" finds
    // "Đẩy · Kéo · Chân"), which only composition can resolve.
    val resources = LocalResources.current
    val visiblePrograms = remember(uiState.programs, uiState.searchQuery, resources) {
        uiState.programs.filter { card ->
            matchesProgramQuery(uiState.searchQuery, listOf(resources.programTitle(card.program), card.program.titleVi))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HrColors.Bg)
            .padding(horizontal = HrDimens.ScreenPaddingHorizontal),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(HrDimens.CardGapVertical),
    ) {
        item(key = "header") {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // Steps down to fit next to the import button on a 360dp screen.
                HrAutoShrinkText(
                    text = stringResource(R.string.programs_title),
                    maxFontSize = 30.sp,
                    minFontSize = 20.sp,
                    fontFamily = HrDisplay,
                    fontWeight = FontWeight.ExtraBold,
                    color = HrColors.TextHi,
                    modifier = Modifier.weight(1f).padding(end = 12.dp).semantics { heading() },
                )
                ImportFileButton(onClick = { importLauncher.launch("*/*") })
            }
        }

        val activePlan = uiState.activePlan
        if (activePlan != null) {
            item(key = "plan-progress") {
                PlanProgressCard(plan = activePlan, onRegenerateClick = { pendingRegenerateConfirm = true })
            }
            item(key = "plan-today") {
                PlanTodayCard(
                    card = activePlan.todayCard,
                    dayOfPlan = activePlan.dayOfPlan,
                    onStart = onStartMonthlyPlanDay,
                    onOpenDay = onOpenMonthlyPlanDay,
                )
            }
            items(activePlan.upcomingDays, key = { "upcoming-${it.dayId}" }) { day ->
                UpcomingDayRow(day = day, onClick = { onOpenMonthlyPlanDay(day.dayId) })
            }
            item(key = "plan-links") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (activePlan.upcomingDays.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.programs_upcoming_hint),
                            style = HrType.bodyXS,
                            color = HrColors.TextFaint,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    // Always reachable while a plan is active, also on its last day.
                    Text(
                        text = stringResource(R.string.programs_view_full_month),
                        style = HrType.labelS,
                        color = HrColors.Accent,
                        modifier = Modifier
                            .heightIn(min = Dimens.MinTouchTarget)
                            .clickable(role = Role.Button, onClick = onViewFullMonth)
                            .padding(vertical = 12.dp),
                    )
                }
            }
        }

        item(key = "generate") {
            GenerateMonthlyPlanHeaderCard(
                onClick = { if (uiState.hasActivePlan) pendingRegenerateConfirm = true else openGenerateSheet() },
            )
        }
        item(key = "search") {
            ProgramSearchField(query = uiState.searchQuery, onQueryChange = viewModel::onSearchQueryChange)
        }
        item(key = "filters") {
            ProgramFilterChips(selectedIndex = uiState.selectedFilterIndex, onSelect = viewModel::onFilterSelected)
        }
        item(key = "library") {
            // The exercise library's only entry point since Handbook lost its tab.
            LibraryEntryRow(onClick = onOpenExerciseLibrary)
        }
        if (uiState.matchingExercises.isNotEmpty()) {
            item(key = "exercises-heading") {
                Text(
                    text = stringResource(R.string.programs_exercises_section).uppercase(),
                    style = HrType.overline,
                    color = HrColors.TextLow,
                    modifier = Modifier.semantics { heading() },
                )
            }
            items(uiState.matchingExercises, key = { "exercise-${it.id}" }) { exercise ->
                ExerciseResultRow(exercise = exercise, onClick = { onExerciseClick(exercise) })
            }
        }

        when {
            !uiState.isLoaded -> items(3, key = { "skeleton-$it" }) {
                ShimmerBlock(modifier = Modifier.fillMaxWidth().height(104.dp), shape = HrShapes.CardRegular)
            }
            visiblePrograms.isEmpty() && uiState.matchingExercises.isEmpty() -> item(key = "empty") {
                HrEmptyState(
                    title = stringResource(R.string.programs_empty),
                    icon = FitVietIcons.Search,
                    actionLabel = stringResource(R.string.programs_filter_all),
                    onAction = {
                        viewModel.onSearchQueryChange("")
                        viewModel.onFilterSelected(0)
                    },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            visiblePrograms.isNotEmpty() -> {
                item(key = "programs-heading") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.w2i_list_section),
                            style = HrType.titleM,
                            color = HrColors.TextHi,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = pluralStringResource(R.plurals.w2i_list_count, visiblePrograms.size, visiblePrograms.size),
                            style = HrType.bodyXS,
                            color = HrColors.TextFaint,
                        )
                    }
                }
                items(visiblePrograms, key = { it.program.id }) { card ->
                    ProgramCard(card = card, onClick = { onOpenProgram(card.program.id) }, modifier = Modifier.animateItem())
                }
            }
        }
    }

    if (pendingRegenerateConfirm) {
        AlertDialog(
            onDismissRequest = { pendingRegenerateConfirm = false },
            title = { Text(text = stringResource(R.string.programs_replace_plan_title)) },
            text = { Text(text = stringResource(R.string.programs_regenerate_body)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingRegenerateConfirm = false
                    openGenerateSheet()
                }) {
                    Text(text = stringResource(R.string.programs_replace_plan_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRegenerateConfirm = false }) {
                    Text(text = stringResource(R.string.w2i_cancel))
                }
            },
        )
    }

    if (isGenerateSheetOpen) {
        GenerateSheet(
            viewModel = quickGenerateViewModel,
            onDismiss = { isGenerateSheetOpen = false },
            onGenerateClick = {
                isGenerateSheetOpen = false
                onGenerateConfirmed()
            },
        )
    }
}

@Composable
private fun ImportFileButton(onClick: () -> Unit) {
    val label = stringResource(R.string.w2i_list_import_cd)
    Row(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .semantics(mergeDescendants = true) { contentDescription = label }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(imageVector = FitVietIcons.Plus, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(16.dp))
        Text(text = stringResource(R.string.w2i_list_import), style = HrType.labelS, color = HrColors.TextMid, maxLines = 1, softWrap = false)
    }
}
