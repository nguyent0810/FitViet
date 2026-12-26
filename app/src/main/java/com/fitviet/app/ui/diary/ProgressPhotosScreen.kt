package com.fitviet.app.ui.diary

import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.common.rememberHrHaptics
import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ProgressPhotoEntity
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.HrEmptyState
import com.fitviet.app.ui.common.HrMessageKind
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Danger
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * P1-9 progress photos: take one with the camera app or pick one with the system Photo Picker (no
 * storage or camera permission), browse them, compare two before/after with a slider, delete.
 * Images are copied into app-internal storage; nothing is written to the gallery.
 */
@Composable
fun ProgressPhotosScreen(viewModel: ProgressPhotosViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val event by viewModel.event.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val messenger = LocalHrMessenger.current
    val haptics = rememberHrHaptics()
    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val pickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.add(uri)
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val path = pendingCameraPath ?: return@rememberLauncherForActivityResult
        pendingCameraPath = null
        val file = File(path)
        if (taken && file.length() > 0) {
            viewModel.add(Uri.fromFile(file)) { file.delete() }
        } else {
            file.delete()
        }
    }

    LaunchedEffect(event) {
        when (event ?: return@LaunchedEffect) {
            PhotoEvent.Saved -> {
                haptics.perform(HapticEvent.Confirm)
                messenger.show(R.string.photos_saved, kind = HrMessageKind.Success)
            }
            PhotoEvent.ImportFailed -> messenger.showError(R.string.photos_import_failed)
            PhotoEvent.Deleted -> messenger.show(R.string.photos_deleted)
        }
        viewModel.consumeEvent()
    }

    val takePhoto: () -> Unit = {
        val file = viewModel.newCameraFile()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingCameraPath = file.path
        try {
            cameraLauncher.launch(uri)
        } catch (e: ActivityNotFoundException) {
            pendingCameraPath = null
            messenger.showError(R.string.photos_no_camera)
        }
    }
    val pickPhoto: () -> Unit = {
        try {
            pickLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        } catch (e: ActivityNotFoundException) {
            messenger.showError(R.string.settings_file_picker_unavailable)
        }
    }

    BackHandler(enabled = state.comparing != null || state.selectedIds.isNotEmpty()) {
        if (state.comparing != null) viewModel.closeCompare() else viewModel.clearSelection()
    }

    Box(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Dimens.ScreenPaddingHorizontal, end = Dimens.ScreenPaddingHorizontal, top = 16.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HrBackChip(onClick = onBack)
                        Text(
                            text = stringResource(R.string.photos_title),
                            style = HrType.headlineM,
                            color = HrColors.TextHi,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    PrivacyNote()
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionButton(stringResource(R.string.photos_take), primary = true, enabled = !state.isBusy, onClick = takePhoto, modifier = Modifier.weight(1f))
                        ActionButton(stringResource(R.string.photos_pick), primary = false, enabled = !state.isBusy, onClick = pickPhoto, modifier = Modifier.weight(1f))
                    }
                    if (state.photos.size >= 2) {
                        Text(
                            text = if (state.selectedIds.isEmpty()) stringResource(R.string.photos_select_hint) else pluralStringResource(R.plurals.photos_selected, state.selectedIds.size, state.selectedIds.size),
                            style = HrType.bodyS,
                            color = HrColors.TextLow,
                        )
                    }
                }
            }
            if (state.isLoaded && state.photos.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                    HrEmptyState(
                        title = stringResource(R.string.photos_empty_title),
                        body = stringResource(R.string.photos_empty_body),
                        icon = FitVietIcons.Camera,
                        actionLabel = stringResource(R.string.photos_take_first),
                        onAction = takePhoto,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(HrShapes.CardRegular)
                            .background(HrColors.Surface)
                            .border(1.dp, HrColors.Border, HrShapes.CardRegular),
                    )
                }
            }
            items(state.photos, key = { it.id }) { photo ->
                val selected = photo.id in state.selectedIds
                PhotoThumb(
                    photo = photo,
                    loadThumbnail = viewModel::loadThumbnail,
                    selected = selected,
                    onClick = {
                        haptics.perform(HapticEvent.Tick)
                        viewModel.toggleSelection(photo)
                    },
                    modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f).semantics { stateDescription = if (selected) "✓" else "" },
                )
            }
        }

        // Bottom action bar: compare / delete.
        if (state.photos.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(HrColors.Bg.copy(alpha = 0.96f))
                    .navigationBarsPadding()
                    .padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ActionButton(
                    label = stringResource(R.string.photos_compare),
                    primary = true,
                    enabled = state.comparePair != null,
                    onClick = viewModel::openCompare,
                    modifier = Modifier.weight(1f),
                )
                if (state.selectedIds.isNotEmpty()) {
                    ActionButton(
                        label = stringResource(R.string.photos_delete),
                        primary = false,
                        danger = true,
                        enabled = true,
                        onClick = { confirmDelete = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        AnimatedVisibility(visible = state.comparing != null, enter = fadeIn(), exit = fadeOut()) {
            state.comparing?.let { (before, after) ->
                CompareView(before = before, after = after, loadFull = viewModel::loadFull, onClose = viewModel::closeCompare)
            }
        }
    }

    if (confirmDelete) {
        val count = state.selectedIds.size
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(text = pluralStringResource(R.plurals.photos_delete_title, count, count)) },
            text = { Text(text = stringResource(R.string.photos_delete_body)) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; viewModel.deleteSelected() }) {
                    Text(text = stringResource(R.string.photos_delete), color = Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(text = stringResource(R.string.profile_history_delete_confirm_cancel)) }
            },
        )
    }
}

@Composable
private fun PrivacyNote() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.SurfaceAccent)
            .border(1.dp, HrColors.BorderAccentDim, HrShapes.CardSmall)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text = "🔒", style = HrType.bodyM)
        Text(text = stringResource(R.string.photos_privacy_note), style = HrType.bodyXS, color = HrColors.TextMid)
    }
}

@Composable
private fun ActionButton(
    label: String,
    primary: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
) {
    val background = when {
        !enabled -> HrColors.SurfaceInput
        primary -> HrColors.AccentFill
        else -> HrColors.Surface
    }
    val content = when {
        !enabled -> HrColors.TextFaint
        danger -> Danger
        primary -> HrColors.OnAccent
        else -> HrColors.Accent
    }
    Box(
        modifier = modifier
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonCta)
            .background(background)
            .border(1.dp, if (primary && enabled) HrColors.AccentFill else HrColors.Border, HrShapes.ButtonCta)
            .pressScale(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = HrType.labelM, color = content, maxLines = 1)
    }
}

/**
 * Before/after on top of each other: the older photo on the left of the divider, the newer on the
 * right. Drag anywhere (or tap) to move the divider; TalkBack users adjust it as a slider.
 */
@Composable
private fun CompareView(
    before: ProgressPhotoEntity,
    after: ProgressPhotoEntity,
    loadFull: suspend (String) -> Bitmap?,
    onClose: () -> Unit,
) {
    var beforeBitmap by remember(before.filePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(before.filePath) { beforeBitmap = loadFull(before.filePath) }
    var afterBitmap by remember(after.filePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(after.filePath) { afterBitmap = loadFull(after.filePath) }
    var split by rememberSaveable { mutableFloatStateOf(0.5f) }
    val zone = ZoneId.systemDefault()
    val beforeDate = Instant.ofEpochMilli(before.takenAt).atZone(zone).toLocalDate()
    val afterDate = Instant.ofEpochMilli(after.takenAt).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(beforeDate, afterDate).toInt()
    val sliderLabel = stringResource(R.string.photos_compare_slider_cd)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HrColors.BgDeep)
            .pointerInput(Unit) { detectTapGestures { } } // swallow taps to the grid below
            .navigationBarsPadding()
            .padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HrBackChip(onClick = onClose)
            Column {
                Text(text = stringResource(R.string.photos_compare_title), style = HrType.titleL, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
                Text(text = pluralStringResource(R.plurals.photos_compare_days, days, days), style = HrType.bodyS, color = HrColors.Accent)
            }
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(HrShapes.CardRegular)
                .background(HrColors.Surface)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        split = (change.position.x / size.width).coerceIn(0f, 1f)
                    }
                }
                .pointerInput(Unit) { detectTapGestures { offset -> split = (offset.x / size.width).coerceIn(0f, 1f) } }
                .semantics {
                    contentDescription = sliderLabel
                    progressBarRangeInfo = ProgressBarRangeInfo(split, 0f..1f)
                    setProgress { value -> split = value.coerceIn(0f, 1f); true }
                },
        ) {
            val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
            // Newer photo underneath, older one clipped to the left part on top.
            afterBitmap?.let {
                Image(bitmap = it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            beforeBitmap?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent { clipRect(right = size.width * split) { this@drawWithContent.drawContent() } },
                )
            }
            val accent = HrColors.Accent
            Canvas(modifier = Modifier.fillMaxSize()) {
                val x = size.width * split
                drawLine(accent, Offset(x, 0f), Offset(x, size.height), strokeWidth = 3.dp.toPx())
            }
            Box(
                modifier = Modifier
                    .offset { IntOffset((widthPx * split).roundToInt() - 22.dp.roundToPx(), 0) }
                    .align(Alignment.CenterStart)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(HrColors.AccentFill),
                contentAlignment = Alignment.Center,
            ) {
                Row {
                    Icon(FitVietIcons.ChevronLeft, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(18.dp))
                    Icon(FitVietIcons.ChevronRight, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(18.dp))
                }
            }
            DateBadge(text = stringResource(R.string.photos_before, "${beforeDate.dayOfMonth}/${beforeDate.monthValue}/${beforeDate.year}"), modifier = Modifier.align(Alignment.TopStart))
            DateBadge(text = stringResource(R.string.photos_after, "${afterDate.dayOfMonth}/${afterDate.monthValue}/${afterDate.year}"), modifier = Modifier.align(Alignment.TopEnd))
        }
        Text(text = stringResource(R.string.photos_compare_hint), style = HrType.bodyXS, color = HrColors.TextLow)
        // r2-craft-rest: tap alternative to dragging (and a precise one for TalkBack / Switch Access).
        CompareStepper(split = split, onSplit = { split = it })
    }
}

@Composable
private fun CompareStepper(split: Float, onSplit: (Float) -> Unit) {
    val haptics = rememberHrHaptics()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CompareStepButton(FitVietIcons.ChevronLeft, stringResource(R.string.r2cr_compare_step_left), enabled = split > 0f) {
            haptics.perform(HapticEvent.Tick)
            onSplit(CompareSplit.step(split, -1))
        }
        val percent = CompareSplit.beforePercent(split)
        Text(
            text = stringResource(R.string.r2cr_compare_center, percent, 100 - percent),
            style = HrType.labelM,
            color = HrColors.TextMid,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = Dimens.MinTouchTarget)
                .clip(HrShapes.ButtonSmall)
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.r2cr_compare_reset)) {
                    haptics.perform(HapticEvent.Tick)
                    onSplit(0.5f)
                }
                .wrapContentHeight(),
        )
        CompareStepButton(FitVietIcons.ChevronRight, stringResource(R.string.r2cr_compare_step_right), enabled = split < 1f) {
            haptics.perform(HapticEvent.Tick)
            onSplit(CompareSplit.step(split, 1))
        }
    }
}

@Composable
private fun CompareStepButton(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.ButtonSmall)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) HrColors.TextHi else HrColors.TextFaint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun DateBadge(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = HrType.labelXS,
        color = HrColors.TextHi,
        modifier = modifier
            .padding(10.dp)
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.Bg.copy(alpha = 0.8f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}
