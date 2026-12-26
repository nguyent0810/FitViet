package com.fitviet.app.ui.settings

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.theme.Motion
import com.fitviet.app.data.importer.ImportPlanner
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.ui.common.overlineCase
import com.fitviet.app.data.importer.ExerciseChoice
import com.fitviet.app.data.importer.ExerciseMatch
import com.fitviet.app.data.importer.ImportReviewItem
import com.fitviet.app.data.importer.ImportSourceApp
import com.fitviet.app.data.importer.LibraryExercise
import com.fitviet.app.data.importer.WeightUnit
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrErrorState
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.VietnameseText
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** W3-G — Settings › Dữ liệu › Nhập từ Hevy hoặc Strong. */
@Composable
fun ImportScreen(viewModel: ImportViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val importFailed by viewModel.importFailed.collectAsStateWithLifecycle()
    val messenger = LocalHrMessenger.current
    val haptics = rememberHrHaptics()
    val defaultTitle = stringResource(R.string.import_default_title)
    val reducedMotionScreen = rememberReducedMotion()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.onFilePicked(uri)
    }
    val pickFile: () -> Unit = {
        try {
            // Providers label CSV as text/csv, text/comma-separated-values or even text/plain.
            picker.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "application/octet-stream"))
        } catch (e: ActivityNotFoundException) {
            messenger.showError(R.string.settings_file_picker_unavailable)
        }
    }

    LaunchedEffect(importFailed) {
        if (importFailed) {
            messenger.showError(R.string.import_failed_write) { viewModel.import(defaultTitle) }
            viewModel.consumeImportFailed()
        }
    }
    LaunchedEffect(state is ImportUiState.Done) {
        // W3-A — finishing an import is a "done, saved" moment (Confirm); a file that can't be read
        // is refused (Reject). LongPress is kept for what it means: the long-press shortcut below.
        if (state is ImportUiState.Done) haptics.perform(HapticEvent.Confirm)
    }
    LaunchedEffect(state is ImportUiState.Failed) {
        if (state is ImportUiState.Failed) haptics.perform(HapticEvent.Reject)
    }

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = onBack)
            Text(text = stringResource(R.string.import_title), style = HrType.headlineM, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
        }
        AnimatedContent(
            targetState = state,
            contentKey = { it::class },
            transitionSpec = {
                fadeIn(Motion.tweenOrSnap(Motion.Duration.FadeThroughIn, delayMillis = Motion.Duration.FadeThroughOut, reduced = reducedMotionScreen)) togetherWith
                    fadeOut(Motion.tweenOrSnap(Motion.Duration.FadeThroughOut, reduced = reducedMotionScreen))
            },
            modifier = Modifier.weight(1f),
            label = "import-step",
        ) { current ->
            when (current) {
                ImportUiState.PickFile -> IntroStep(onPick = pickFile)
                ImportUiState.Reading -> ReadingStep()
                is ImportUiState.Failed -> FailedStep(current.reason, onPickOther = pickFile)
                is ImportUiState.Review -> ReviewStep(
                    review = current,
                    onUnit = viewModel::setUnit,
                    onChoice = { name, choice ->
                        haptics.perform(HapticEvent.Tick)
                        viewModel.setChoice(name, choice)
                    },
                    onToggleSkip = { name, choice ->
                        haptics.perform(HapticEvent.LongPress)
                        viewModel.setChoice(name, choice)
                        messenger.show(if (choice == ExerciseChoice.Skip) R.string.w3a_import_skipped else R.string.w3a_import_unskipped, name)
                    },
                    onImport = { viewModel.import(defaultTitle) },
                )
                is ImportUiState.Done -> DoneStep(current, onDone = onBack)
            }
        }
    }
}

@Composable
private fun IntroStep(onPick: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPaddingHorizontal),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HrShapes.CardRegular)
                    .background(HrColors.SurfaceAccent)
                    .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardRegular)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SourceBadge("Hevy")
                    SourceBadge("Strong")
                }
                Text(
                    text = stringResource(R.string.import_intro_title),
                    style = HrType.titleL,
                    color = HrColors.TextHi,
                    modifier = Modifier.semantics { heading() },
                )
                Text(text = stringResource(R.string.import_intro_body), style = HrType.bodyM, color = HrColors.TextMid)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HrShapes.CardRegular)
                    .background(HrColors.Surface)
                    .border(1.dp, HrColors.Border, HrShapes.CardRegular)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                StepRow(1, stringResource(R.string.import_step_1))
                StepRow(2, stringResource(R.string.import_step_2))
                StepRow(3, stringResource(R.string.import_step_3))
            }
            NoteRow(stringResource(R.string.import_note_duplicates))
            NoteRow(stringResource(R.string.import_note_cardio))
            Spacer(Modifier.size(8.dp))
        }
        PrimaryCta(label = stringResource(R.string.import_pick_file), enabled = true, busy = false, onClick = onPick)
    }
}

@Composable
private fun SourceBadge(name: String) {
    Text(
        text = name,
        style = HrType.labelS,
        color = HrColors.Accent,
        modifier = Modifier
            .clip(HrShapes.CardSmall)
            .background(HrColors.Bg)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardSmall)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun StepRow(number: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Box(
            modifier = Modifier.size(28.dp).clip(CircleShape).background(HrColors.AccentFill),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = number.toString(), style = HrType.labelM, color = HrColors.OnAccent)
        }
        Text(text = text, style = HrType.bodyM, color = HrColors.TextHi, modifier = Modifier.weight(1f).padding(top = 4.dp))
    }
}

@Composable
private fun NoteRow(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
        Icon(imageVector = FitVietIcons.Check, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(16.dp).padding(top = 2.dp))
        Text(text = text, style = HrType.bodyS, color = HrColors.TextLow, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ReadingStep() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = HrColors.Accent, strokeWidth = 3.dp, modifier = Modifier.size(40.dp))
        Spacer(Modifier.size(16.dp))
        Text(
            text = stringResource(R.string.import_reading),
            style = HrType.bodyM,
            color = HrColors.TextMid,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun FailedStep(reason: ImportFailure, onPickOther: () -> Unit) {
    val (title, body) = when (reason) {
        ImportFailure.UnknownFormat -> R.string.import_failed_unknown_title to R.string.import_failed_unknown_body
        ImportFailure.NoWorkouts -> R.string.import_failed_empty_title to R.string.import_failed_empty_body
        ImportFailure.TooLarge -> R.string.import_failed_large_title to R.string.import_failed_large_body
        ImportFailure.IoError -> R.string.import_failed_io_title to R.string.import_failed_io_body
    }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        HrErrorState(onRetry = null, title = stringResource(title), body = stringResource(body))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SecondaryButton(label = stringResource(R.string.import_pick_other), onClick = onPickOther)
        }
    }
}

@Composable
private fun ReviewStep(
    review: ImportUiState.Review,
    onUnit: (WeightUnit) -> Unit,
    onChoice: (String, ExerciseChoice) -> Unit,
    onImport: () -> Unit,
    onToggleSkip: (String, ExerciseChoice) -> Unit = onChoice,
) {
    val preview = review.preview
    val toReview = preview.items.filter { it.needsReview }
    val matched = preview.items.filterNot { it.needsReview }
    var showMatched by rememberSaveable { mutableStateOf(toReview.isEmpty()) }
    var pickerFor by rememberSaveable { mutableStateOf<String?>(null) }
    val libraryById = remember(preview) { preview.library.associateBy { it.id } }
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.ROOT
    val reducedMotion = rememberReducedMotion()

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "summary") { SummaryCard(review, locale) }
            item(key = "unit") { UnitCard(unit = review.unit, fromFile = review.unitFromFile, enabled = !review.importing, onUnit = onUnit) }
            if (toReview.isNotEmpty()) {
                item(key = "review-label") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 8.dp)) {
                        Label(stringResource(R.string.import_section_review, toReview.size))
                        Text(text = stringResource(R.string.import_review_hint), style = HrType.bodyXS, color = HrColors.TextLow)
                        Text(text = stringResource(R.string.w3a_import_long_press_hint), style = HrType.caption, color = HrColors.TextFaint)
                    }
                }
                items(toReview, key = { "r-" + it.name }) { item ->
                    ItemRow(
                        item,
                        review.choices[item.name],
                        libraryById,
                        enabled = !review.importing,
                        modifier = if (reducedMotion) Modifier else Modifier.animateItem(),
                        onLongClick = { onToggleSkip(item.name, quickToggleChoice(review.choices[item.name], item.match)) },
                    ) { pickerFor = item.name }
                }
            }
            item(key = "matched-label") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clip(HrShapes.CardSmall)
                        .clickable(role = Role.Button) { showMatched = !showMatched },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Label(stringResource(R.string.import_section_matched, matched.size), modifier = Modifier.weight(1f))
                    Text(
                        text = stringResource(if (showMatched) R.string.import_hide_matched else R.string.import_show_matched),
                        style = HrType.labelS,
                        color = HrColors.Accent,
                    )
                }
            }
            if (showMatched) {
                items(matched, key = { "m-" + it.name }) { item ->
                    ItemRow(
                        item,
                        review.choices[item.name],
                        libraryById,
                        enabled = !review.importing,
                        modifier = if (reducedMotion) Modifier else Modifier.animateItem(),
                        onLongClick = { onToggleSkip(item.name, quickToggleChoice(review.choices[item.name], item.match)) },
                    ) { pickerFor = item.name }
                }
            }
            item(key = "bottom-space") { Spacer(Modifier.size(8.dp)) }
        }
        val count = preview.newWorkouts
        PrimaryCta(
            label = when {
                review.importing -> stringResource(R.string.import_importing)
                count > 0 -> pluralStringResource(R.plurals.import_cta, count, count)
                else -> stringResource(R.string.import_cta_nothing)
            },
            enabled = count > 0 && review.setsToImport > 0 && !review.importing,
            busy = review.importing,
            onClick = onImport,
        )
    }

    pickerFor?.let { name ->
        val item = preview.items.firstOrNull { it.name == name }
        if (item != null) {
            ExercisePickerSheet(
                item = item,
                current = review.choices[name],
                library = preview.library,
                onPick = { choice ->
                    onChoice(name, choice)
                    pickerFor = null
                },
                onDismiss = { pickerFor = null },
            )
        }
    }
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) {
    Text(text = text.overlineCase(), style = HrType.overline, color = HrColors.TextFaint, modifier = modifier.semantics { heading() })
}

@Composable
private fun SummaryCard(review: ImportUiState.Review, locale: Locale) {
    val preview = review.preview
    val sourceName = when (preview.parsed.source) {
        ImportSourceApp.HEVY -> "Hevy"
        ImportSourceApp.STRONG -> "Strong"
    }
    val dateFormat = remember(locale) { DateFormat.getDateInstance(DateFormat.MEDIUM, locale) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .semantics(mergeDescendants = true) {}
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SourceBadge(stringResource(R.string.import_summary_from, sourceName))
            val first = preview.firstStartedAt
            val last = preview.lastStartedAt
            if (first != null && last != null) {
                Text(
                    text = stringResource(R.string.import_summary_range, dateFormat.format(Date(first)), dateFormat.format(Date(last))),
                    style = HrType.bodyXS,
                    color = HrColors.TextLow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat(preview.newWorkouts.toString(), stringResource(R.string.import_summary_workouts), Modifier.weight(1f))
            Stat(review.setsToImport.toString(), stringResource(R.string.import_summary_sets), Modifier.weight(1f))
            Stat(preview.items.size.toString(), stringResource(R.string.import_summary_exercises), Modifier.weight(1f))
        }
        if (preview.alreadyImported > 0) {
            Text(text = stringResource(R.string.import_summary_duplicates, preview.alreadyImported), style = HrType.bodyXS, color = HrColors.TextMid)
        }
        if (preview.parsed.skippedRows > 0) {
            Text(text = stringResource(R.string.import_summary_skipped_rows, preview.parsed.skippedRows), style = HrType.bodyXS, color = HrColors.TextLow)
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceInput)
            .border(1.dp, HrColors.BorderSoft, HrShapes.CardSmall)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = value, style = HrType.numericS, color = HrColors.TextHi)
        Text(text = label, style = HrType.caption, color = HrColors.TextLow, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun UnitCard(unit: WeightUnit, fromFile: Boolean, enabled: Boolean, onUnit: (WeightUnit) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, if (fromFile) HrColors.Border else HrColors.BorderAccentDim, HrShapes.CardRegular)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = stringResource(R.string.import_unit_title), style = HrType.labelL, color = HrColors.TextHi, modifier = Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(HrShapes.CardSmall)
                    .background(HrColors.SurfaceInput)
                    .padding(3.dp)
                    .selectableGroup(),
            ) {
                listOf(WeightUnit.KG to R.string.import_unit_kg, WeightUnit.LB to R.string.import_unit_lb).forEach { (value, label) ->
                    val selected = unit == value
                    Box(
                        modifier = Modifier
                            .heightIn(min = Dimens.MinTouchTarget)
                            .clip(HrShapes.CardSmall)
                            .background(if (selected) HrColors.AccentFill else HrColors.SurfaceInput)
                            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton) { onUnit(value) }
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = stringResource(label), style = HrType.labelM, color = if (selected) HrColors.OnAccent else HrColors.TextMid)
                    }
                }
            }
        }
        Text(
            text = stringResource(if (fromFile) R.string.import_unit_from_file else R.string.import_unit_unknown),
            style = HrType.bodyXS,
            color = if (fromFile) HrColors.TextLow else HrColors.Accent,
        )
    }
}

@Composable
private fun ItemRow(
    item: ImportReviewItem,
    choice: ExerciseChoice?,
    libraryById: Map<Long, LibraryExercise>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val choiceText: String
    val choiceColor = when (choice) {
        is ExerciseChoice.Library -> HrColors.TextHi
        ExerciseChoice.CreateCustom -> HrColors.Accent
        ExerciseChoice.Skip, null -> HrColors.TextFaint
    }
    choiceText = when (choice) {
        is ExerciseChoice.Library -> libraryById[choice.exerciseId]?.nameVi.orEmpty()
        ExerciseChoice.CreateCustom -> stringResource(R.string.import_choice_create)
        ExerciseChoice.Skip, null -> stringResource(R.string.import_choice_skip)
    }
    val isSuggested = item.match is ExerciseMatch.Suggested && choice == ExerciseChoice.Library((item.match as ExerciseMatch.Suggested).exerciseId)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = stringResource(R.string.w3a_import_row_choose),
                onLongClickLabel = stringResource(
                    if (choice == ExerciseChoice.Skip) R.string.w3a_import_row_unskip else R.string.w3a_import_row_skip,
                ),
                onLongClick = onLongClick,
                onClick = onClick,
            )
            .heightIn(min = 64.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = item.name, style = HrType.labelM, color = HrColors.TextHi, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                text = pluralStringResource(R.plurals.import_item_sets, item.setCount, item.setCount),
                style = HrType.caption,
                color = HrColors.TextLow,
            )
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (isSuggested) {
                Text(text = stringResource(R.string.import_choice_suggested), style = HrType.caption, color = HrColors.Accent)
            }
            Text(
                text = stringResource(R.string.w3a_import_choice_arrow, choiceText),
                style = HrType.bodyS,
                color = choiceColor,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExercisePickerSheet(
    item: ImportReviewItem,
    current: ExerciseChoice?,
    library: List<LibraryExercise>,
    onPick: (ExerciseChoice) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf("") }
    val suggestedId = (item.match as? ExerciseMatch.Suggested)?.exerciseId ?: (item.match as? ExerciseMatch.Exact)?.exerciseId
    val normalizedLibrary = remember(library) { library.map { it to VietnameseText.normalize(it.nameVi + " " + it.nameEn) } }
    val results = remember(query, normalizedLibrary, suggestedId) {
        val q = VietnameseText.normalize(query.trim())
        val matches = if (q.isEmpty()) normalizedLibrary else normalizedLibrary.filter { (_, key) -> q.split(' ').all { key.contains(it) } }
        matches.map { it.first }.sortedByDescending { it.id == suggestedId }.take(MAX_RESULTS)
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier.padding(horizontal = HrDimens.ScreenPaddingHorizontal).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = item.name, style = HrType.titleM, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
            PickerOption(
                title = stringResource(R.string.import_choice_create),
                description = stringResource(R.string.import_picker_create_desc),
                selected = current == ExerciseChoice.CreateCustom,
                onClick = { onPick(ExerciseChoice.CreateCustom) },
            )
            PickerOption(
                title = stringResource(R.string.import_choice_skip),
                description = stringResource(R.string.import_picker_skip_desc),
                selected = current == ExerciseChoice.Skip,
                onClick = { onPick(ExerciseChoice.Skip) },
            )
            PickerSearchField(query = query, onQueryChange = { query = it })
            LazyColumn(
                modifier = Modifier.heightIn(max = 420.dp).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (results.isEmpty()) {
                    item { HrEmptyState(title = stringResource(R.string.import_picker_empty), icon = null) }
                }
                items(results, key = { it.id }) { exercise ->
                    PickerOption(
                        title = exercise.nameVi,
                        description = exercise.nameEn.takeIf { it != exercise.nameVi },
                        selected = current == ExerciseChoice.Library(exercise.id),
                        badge = if (exercise.id == suggestedId) stringResource(R.string.import_choice_suggested) else null,
                        onClick = { onPick(ExerciseChoice.Library(exercise.id)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerOption(title: String, description: String?, selected: Boolean, onClick: () -> Unit, badge: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(if (selected) HrColors.SurfaceAccent else HrColors.Surface)
            .border(
                width = if (selected) Dimens.SelectedBorderWidth else Dimens.IdleBorderWidth,
                color = if (selected) HrColors.Accent else HrColors.Border,
                shape = HrShapes.CardSmall,
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = Dimens.MinTouchTarget)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = HrType.labelM, color = HrColors.TextHi)
            if (description != null) Text(text = description, style = HrType.bodyXS, color = HrColors.TextLow)
        }
        if (badge != null) Text(text = badge, style = HrType.caption, color = HrColors.Accent)
        if (selected) Icon(imageVector = FitVietIcons.Check, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun PickerSearchField(query: String, onQueryChange: (String) -> Unit) {
    val hint = stringResource(R.string.import_picker_search)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget + 4.dp)
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceInput)
            .border(1.dp, if (query.isNotEmpty()) HrColors.BorderAccentDim else HrColors.Border, HrShapes.CardSmall)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (query.isEmpty()) Text(text = hint, style = HrType.bodyM, color = HrColors.TextFaint)
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = HrType.bodyL.copy(color = HrColors.TextHi),
            cursorBrush = SolidColor(HrColors.Accent),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint },
        )
    }
}

@Composable
private fun DoneStep(done: ImportUiState.Done, onDone: () -> Unit) {
    val r = done.result
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            HrEmptyState(
                title = pluralStringResource(R.plurals.import_done_title, r.sessions, r.sessions),
                body = stringResource(R.string.import_done_body),
                icon = FitVietIcons.Check,
            )
            Column(
                modifier = Modifier
                    .padding(horizontal = Dimens.ScreenPaddingHorizontal)
                    .fillMaxWidth()
                    .clip(HrShapes.CardRegular)
                    .background(HrColors.Surface)
                    .border(1.dp, HrColors.Border, HrShapes.CardRegular)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(text = stringResource(R.string.import_done_sets, r.sets), style = HrType.bodyM, color = HrColors.TextHi)
                if (r.createdExercises > 0) Text(text = stringResource(R.string.import_done_created, r.createdExercises), style = HrType.bodyM, color = HrColors.TextMid)
                if (r.duplicates > 0) Text(text = stringResource(R.string.import_done_duplicates, r.duplicates), style = HrType.bodyM, color = HrColors.TextMid)
            }
        }
        PrimaryCta(label = stringResource(R.string.import_done_cta), enabled = true, busy = false, onClick = onDone)
    }
}

@Composable
private fun PrimaryCta(label: String, enabled: Boolean, busy: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(HrColors.Bg)
            .navigationBarsPadding()
            .padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = HrDimens.CtaHeight)
                .clip(HrShapes.ButtonCta)
                .background(if (enabled || busy) HrColors.AccentFill else HrColors.BarDim)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (busy) {
                CircularProgressIndicator(color = HrColors.OnAccent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(10.dp))
            }
            Text(text = label, style = HrType.button, color = if (enabled || busy) HrColors.OnAccent else HrColors.TextLow)
        }
    }
}

@Composable
private fun SecondaryButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonCta)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.ButtonCta)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = HrType.button, color = HrColors.Accent)
    }
}

private const val MAX_RESULTS = 60

/**
 * W3-A — the long-press shortcut on an import row: skip this exercise, or (if it is already
 * skipped) put back what the importer would have chosen on its own.
 */
internal fun quickToggleChoice(current: ExerciseChoice?, match: ExerciseMatch): ExerciseChoice =
    if (current == ExerciseChoice.Skip) ImportPlanner.defaultChoice(match) else ExerciseChoice.Skip
