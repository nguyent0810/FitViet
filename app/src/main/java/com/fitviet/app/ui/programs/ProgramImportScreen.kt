package com.fitviet.app.ui.programs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.domain.ProgramPresets
import com.fitviet.app.domain.ProgramTransferDay
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.util.ProgramFileReadResult
import com.fitviet.app.util.sessionLabelText
import com.fitviet.app.util.shortLabelRes
import java.time.DayOfWeek

/**
 * W2-I — what a received program file contains, before it is imported: title, days per week,
 * length, level, equipment, the week of sessions in the file, and how many exercises this phone's
 * library lacks. Reached from "Nhập tệp" and from other apps (a `.fitviet.json` opened in Zalo or
 * Files). A broken, oversized or too-new file gets a clear explanation instead of a generic error.
 */
@Composable
fun ProgramImportScreen(
    viewModel: ProgramImportViewModel,
    onBack: () -> Unit,
    /** Caller runs [ProgramImportViewModel.import] and navigates to the new program. */
    onImport: (asCopy: Boolean) -> Unit,
    onOpenExisting: (programId: Long) -> Unit,
    onPickOther: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showDuplicateDialog by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HrBackChip(onClick = onBack)
            Text(text = stringResource(R.string.w2i_import_title), style = HrType.headlineM, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
        }
        when (val state = uiState) {
            ProgramImportUiState.Loading -> HrLoading(modifier = Modifier.fillMaxSize().padding(HrDimens.ScreenPaddingHorizontal))
            is ProgramImportUiState.Failed -> ImportFailure(reason = state.reason, onPickOther = onPickOther, modifier = Modifier.fillMaxSize())
            is ProgramImportUiState.Ready -> {
                ImportPreview(state = state, modifier = Modifier.weight(1f))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HrColors.Surface)
                        .border(1.dp, HrColors.BorderSoft)
                        .navigationBarsPadding()
                        .padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 12.dp),
                ) {
                    PrimaryButton(
                        label = stringResource(if (state.isImporting) R.string.w2i_import_importing else R.string.w2i_import_cta),
                        enabled = !state.isImporting,
                        onClick = { if (state.duplicate != null) showDuplicateDialog = true else onImport(false) },
                    )
                }
                if (showDuplicateDialog && state.duplicate != null) {
                    AlertDialog(
                        onDismissRequest = { showDuplicateDialog = false },
                        title = { Text(text = stringResource(R.string.w2i_import_dup_title)) },
                        text = { Text(text = stringResource(R.string.w2i_import_dup_body, programTitle(state.duplicate), state.copyTitle)) },
                        confirmButton = {
                            TextButton(onClick = {
                                showDuplicateDialog = false
                                onOpenExisting(state.duplicate.id)
                            }) { Text(text = stringResource(R.string.w2i_import_dup_open)) }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                showDuplicateDialog = false
                                onImport(true)
                            }) { Text(text = stringResource(R.string.w2i_import_dup_copy)) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ImportFailure(reason: ProgramFileReadResult, onPickOther: () -> Unit, modifier: Modifier = Modifier) {
    val (title, body) = when (reason) {
        ProgramFileReadResult.TooLarge -> stringResource(R.string.w2i_import_err_too_large_title) to stringResource(R.string.w2i_import_err_too_large_body)
        is ProgramFileReadResult.NewerVersion -> stringResource(R.string.w2i_import_err_newer_title) to stringResource(R.string.w2i_import_err_newer_body, reason.version)
        ProgramFileReadResult.Unreadable -> stringResource(R.string.w2i_import_err_unreadable_title) to stringResource(R.string.w2i_import_err_unreadable_body)
        else -> stringResource(R.string.w2i_import_err_invalid_title) to stringResource(R.string.w2i_import_err_invalid_body)
    }
    // "Chọn tệp khác", not "Thử lại": the same file would fail the same way.
    HrEmptyState(
        title = title,
        body = body,
        icon = FitVietIcons.AlertCircle,
        actionLabel = stringResource(R.string.w2i_import_pick_other),
        onAction = onPickOther,
        modifier = modifier,
    )
}

@Composable
private fun ImportPreview(state: ProgramImportUiState.Ready, modifier: Modifier = Modifier) {
    val data = state.data
    val preset = ProgramPresets.forKey(data.presetKey)
    val title = preset?.let { programTitle(it.toEntity()) } ?: data.titleVi
    val trainingDays = data.days.filterNot { it.isRestDay }.sortedBy { it.dayOfWeek }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(HrDimens.CardGapVertical),
    ) {
        item(key = "hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HrShapes.CardHero)
                    .background(HrColors.SurfaceAccent)
                    .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardHero)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = stringResource(R.string.w2i_import_overline).uppercase(), style = HrType.overline, color = HrColors.Accent)
                Text(text = title, style = HrType.headlineM, color = HrColors.TextHi)
                preset?.let { programAudience(it.toEntity()) }?.let { Text(text = it, style = HrType.bodyS, color = HrColors.TextMid) }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ImportChip(stringResource(R.string.w2i_card_days, data.sessionsPerWeek), emphasized = true)
                    ImportChip(stringResource(R.string.w2i_card_weeks, data.durationWeeks))
                    ImportChip(programLevelLabel(data.level))
                }
                ImportChip(programEquipmentLabel(data.equipment))
            }
        }
        item(key = "library") {
            val missing = state.missingExerciseCount
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(HrShapes.CardSmall)
                    .background(HrColors.Surface)
                    .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (missing == 0) FitVietIcons.Check else FitVietIcons.AlertCircle,
                    contentDescription = null,
                    tint = if (missing == 0) HrColors.Accent else HrColors.TextLow,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (missing == 0) stringResource(R.string.w2i_import_all_found) else pluralStringResource(R.plurals.w2i_import_missing, missing, missing),
                    style = HrType.bodyS,
                    color = HrColors.TextMid,
                )
            }
        }
        if (trainingDays.isNotEmpty()) {
            item(key = "week-title") {
                Text(text = stringResource(R.string.w2i_import_week_title), style = HrType.titleS, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
            }
            items(trainingDays, key = { "day-${it.dayOfWeek}" }) { day -> ImportDayRow(day) }
        }
        item(key = "note") {
            Text(text = stringResource(R.string.w2i_import_note), style = HrType.bodyXS, color = HrColors.TextLow)
        }
    }
}

@Composable
private fun ImportDayRow(day: ProgramTransferDay) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = stringResource(DayOfWeek.of(day.dayOfWeek).shortLabelRes()),
            style = HrType.labelXS,
            color = HrColors.Accent,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(40.dp).clip(PillShape).background(HrColors.SurfaceAccent).padding(vertical = 4.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = sessionLabelText(day.titleVi), style = HrType.labelL, color = HrColors.TextHi)
            val names = day.exercises.map { it.nameVi }
            val shown = names.take(3).joinToString(", ")
            val more = names.size - 3
            Text(
                text = if (more > 0) "$shown " + stringResource(R.string.w2i_import_exercises_more, more) else shown,
                style = HrType.bodyXS,
                color = HrColors.TextLow,
            )
        }
    }
}

@Composable
private fun ImportChip(text: String, emphasized: Boolean = false) {
    Text(
        text = text,
        style = HrType.labelXS,
        color = if (emphasized) HrColors.Accent else HrColors.TextMid,
        maxLines = 1,
        modifier = Modifier
            .clip(PillShape)
            .background(HrColors.Surface)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
