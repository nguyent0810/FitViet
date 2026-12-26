package com.fitviet.app.ui.share

import android.content.ActivityNotFoundException
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.canSaveToGallery
import com.fitviet.app.util.saveBitmapForSharing
import com.fitviet.app.util.saveBitmapToGallery
import com.fitviet.app.util.shareImageIntent
import com.fitviet.app.util.shareTextIntent
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min

/** Test tags of the share sheet (androidTest `ShareCardSheetTest`). */
object ShareSheetTags {
    const val SHEET = "share_sheet"
    const val PREVIEW = "share_preview"
    const val SHARE = "share_action_share"
    const val SAVE = "share_action_save"
    const val SHARE_TEXT = "share_action_text"
    fun template(t: ShareTemplate) = "share_template_${t.name}"
    fun ratio(r: ShareRatio) = "share_ratio_${r.name}"
    fun theme(t: ShareTheme) = "share_theme_${t.name}"
}

private val StyleSaver = Saver<ShareCardStyle, String>(
    save = { "${it.template.name}|${it.ratio.name}|${it.theme.name}" },
    restore = { raw ->
        raw.split('|').takeIf { it.size == 3 }?.let { (t, r, th) ->
            runCatching { ShareCardStyle(ShareTemplate.valueOf(t), ShareRatio.valueOf(r), ShareTheme.valueOf(th)) }.getOrNull()
        }
    },
)

/**
 * W1-A — full-height sheet that turns a finished session (or one PR) into an image worth posting:
 * three templates, story or feed ratio, dark or light card, then "Chia sẻ" (system share sheet with a
 * thumbnail) or "Lưu ảnh" (gallery, Android 10+). [shareText] adds the plain-text share as a
 * secondary option. The preview is the exact drawing that gets exported (see [ShareCardFrame]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareCardSheet(
    model: ShareCardModel,
    onDismiss: () -> Unit,
    shareText: String? = null,
    initialStyle: ShareCardStyle = ShareCardStyle(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = HrColors.Surface,
        dragHandle = null,
    ) {
        ShareCardSheetContent(model = model, onClose = onDismiss, shareText = shareText, initialStyle = initialStyle)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun ShareCardSheetContent(
    model: ShareCardModel,
    onClose: () -> Unit,
    shareText: String?,
    initialStyle: ShareCardStyle,
) {
    var style by rememberSaveable(stateSaver = StyleSaver) { mutableStateOf(model.coerce(initialStyle)) }
    var busy by remember { mutableStateOf<ShareAction?>(null) }
    // The sheet covers the app's snackbar host, so results are reported inside the sheet.
    var status by remember { mutableStateOf<SheetStatus?>(null) }
    val layer = rememberGraphicsLayer()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val chooserTitle = stringResource(R.string.share_card_chooser_title)

    fun export(action: ShareAction) {
        if (busy != null) return
        busy = action
        status = null
        scope.launch {
            try {
                val bitmap = layer.toImageBitmap().asAndroidBitmap()
                val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
                when (action) {
                    ShareAction.SHARE -> {
                        val uri = withContext(Dispatchers.IO) { saveBitmapForSharing(context, bitmap, "fitviet_share.png") }
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        context.startActivity(shareImageIntent(uri, chooserTitle))
                    }
                    ShareAction.SAVE -> if (canSaveToGallery) {
                        withContext(Dispatchers.IO) { saveBitmapToGallery(context, bitmap, "FitViet_$stamp.png") }
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        status = SheetStatus.Saved
                    }
                }
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "No share target", e)
                status = SheetStatus.Failed(R.string.share_card_no_target, retry = null)
            } catch (e: Exception) {
                Log.w(TAG, "Share card export failed", e)
                haptics.performHapticFeedback(HapticFeedbackType.Reject)
                status = SheetStatus.Failed(R.string.share_card_failed, retry = action)
            } finally {
                busy = null
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            // A sheet is its own window: re-enable tags as resource ids for Maestro (see TestTags).
            .semantics { testTagsAsResourceId = true }
            .testTag(ShareSheetTags.SHEET),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = HrDimens.ScreenPaddingHorizontal, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.share_card_sheet_title), style = HrType.titleL, color = HrColors.TextHi, modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(Dimens.MinTouchTarget)
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.Button, onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(FitVietIcons.Close, contentDescription = stringResource(R.string.share_card_close), tint = HrColors.TextMid, modifier = Modifier.size(24.dp))
            }
        }

        ShareCardPreview(
            model = model,
            style = style,
            layer = layer,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 12.dp),
        )

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = HrDimens.ScreenPaddingHorizontal),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Segmented(
                options = ShareTemplate.entries.map { t ->
                    SegmentOption(
                        label = stringResource(t.labelRes()),
                        tag = ShareSheetTags.template(t),
                        enabled = t in model.availableTemplates,
                        disabledHint = stringResource(R.string.share_card_pr_needs_record),
                    )
                },
                selectedIndex = style.template.ordinal,
                onSelect = { style = style.copy(template = ShareTemplate.entries[it]) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Segmented(
                    options = ShareRatio.entries.map { SegmentOption(stringResource(it.labelRes()), ShareSheetTags.ratio(it)) },
                    selectedIndex = style.ratio.ordinal,
                    onSelect = { style = style.copy(ratio = ShareRatio.entries[it]) },
                    modifier = Modifier.weight(1.4f),
                )
                Segmented(
                    options = ShareTheme.entries.map { SegmentOption(stringResource(it.labelRes()), ShareSheetTags.theme(it)) },
                    selectedIndex = style.theme.ordinal,
                    onSelect = { style = style.copy(theme = ShareTheme.entries[it]) },
                    modifier = Modifier.weight(1f),
                )
            }
            status?.let { current ->
                StatusLine(status = current, onRetry = { (current as? SheetStatus.Failed)?.retry?.let(::export) })
                LaunchedEffect(current) {
                    if (current == SheetStatus.Saved) {
                        delay(STATUS_VISIBLE_MS)
                        if (status == current) status = null
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                if (canSaveToGallery) {
                    SheetButton(
                        text = stringResource(R.string.share_card_save),
                        filled = false,
                        busy = busy == ShareAction.SAVE,
                        onClick = { export(ShareAction.SAVE) },
                        modifier = Modifier.weight(1f).testTag(ShareSheetTags.SAVE),
                    )
                }
                SheetButton(
                    text = stringResource(R.string.share_card_share),
                    filled = true,
                    busy = busy == ShareAction.SHARE,
                    onClick = { export(ShareAction.SHARE) },
                    modifier = Modifier.weight(1.4f).testTag(ShareSheetTags.SHARE),
                )
            }
            if (shareText != null) {
                Text(
                    text = stringResource(R.string.share_card_share_as_text),
                    style = HrType.labelM,
                    color = HrColors.TextMid,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clip(HrShapes.ButtonSmall)
                        .clickable(role = Role.Button) { context.startActivity(shareTextIntent(shareText, chooserTitle)) }
                        .padding(vertical = 14.dp)
                        .testTag(ShareSheetTags.SHARE_TEXT),
                )
            } else {
                Spacer(Modifier.size(12.dp))
            }
        }
    }
}

private enum class ShareAction { SHARE, SAVE }

private sealed interface SheetStatus {
    data object Saved : SheetStatus
    data class Failed(@StringRes val message: Int, val retry: ShareAction?) : SheetStatus
}

private const val STATUS_VISIBLE_MS = 3_000L

@Composable
private fun StatusLine(status: SheetStatus, onRetry: () -> Unit) {
    val saved = status == SheetStatus.Saved
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.ButtonSmall)
            .background(if (saved) HrColors.SurfaceAccent else HrColors.DangerSurface)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (saved) FitVietIcons.Check else FitVietIcons.AlertCircle,
            contentDescription = null,
            tint = if (saved) HrColors.Accent else HrColors.Danger,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(if (status is SheetStatus.Failed) status.message else R.string.share_card_saved),
            style = HrType.bodyS,
            color = HrColors.TextHi,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
        if (status is SheetStatus.Failed && status.retry != null) {
            Text(
                text = stringResource(R.string.common_retry),
                style = HrType.labelM,
                color = HrColors.Accent,
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .clickable(role = Role.Button, onClick = onRetry)
                    .padding(horizontal = 8.dp, vertical = 14.dp),
            )
        }
    }
}

/**
 * Scales a [ShareCardFrame] down to fit the space it gets and records it into [layer] at full size,
 * so `layer.toImageBitmap()` returns the 1080-px image, not the on-screen thumbnail.
 */
@Composable
fun ShareCardPreview(model: ShareCardModel, style: ShareCardStyle, layer: GraphicsLayer, modifier: Modifier = Modifier) {
    val description = stringResource(
        R.string.share_card_preview_description,
        stringResource(style.template.labelRes()),
        stringResource(style.ratio.labelRes()),
        stringResource(style.theme.labelRes()),
    )
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val availW = with(density) { maxWidth.toPx() }
        val availH = with(density) { maxHeight.toPx() }
        val scale = min(availW / style.ratio.widthPx, availH / style.ratio.heightPx).coerceAtLeast(0.01f)
        val shownW = with(density) { (style.ratio.widthPx * scale).toDp() }
        val shownH = with(density) { (style.ratio.heightPx * scale).toDp() }
        Box(
            modifier = Modifier
                .width(shownW)
                .heightIn(min = shownH, max = shownH)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, HrColors.Border, RoundedCornerShape(18.dp))
                .semantics(mergeDescendants = true) { contentDescription = description }
                .testTag(ShareSheetTags.PREVIEW),
            contentAlignment = Alignment.Center,
        ) {
            ShareCardFrame(
                model = model,
                style = style,
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        drawLayer(layer)
                    },
            )
        }
    }
}

private data class SegmentOption(val label: String, val tag: String, val enabled: Boolean = true, val disabledHint: String? = null)

@Composable
private fun Segmented(options: List<SegmentOption>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.SurfaceInput)
            .border(1.dp, HrColors.Border, HrShapes.ButtonSmall)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, option ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = Dimens.MinTouchTarget - 8.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) HrColors.AccentFill else HrColors.SurfaceInput)
                    .selectable(selected = selected, enabled = option.enabled, role = Role.Tab, onClick = { onSelect(index) })
                    .semantics { if (!option.enabled && option.disabledHint != null) stateDescription = option.disabledHint }
                    .testTag(option.tag)
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = option.label,
                    style = HrType.labelS,
                    color = when {
                        selected -> HrColors.OnAccent
                        option.enabled -> HrColors.TextMid
                        else -> HrColors.TextFaint
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SheetButton(text: String, filled: Boolean, busy: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = HrDimens.CtaHeight)
            .pressScale(enabled = !busy, onClick = onClick)
            .clip(HrShapes.ButtonCta)
            .then(
                if (filled) Modifier.background(HrColors.AccentFill) else Modifier.border(Dimens.SelectedBorderWidth, HrColors.BorderAccentDim, HrShapes.ButtonCta),
            )
            .padding(horizontal = 12.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(
                color = if (filled) HrColors.OnAccent else HrColors.Accent,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(22.dp),
            )
        } else {
            Text(
                text = text,
                style = HrType.button,
                color = if (filled) HrColors.OnAccent else HrColors.Accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 400.dp),
            )
        }
    }
}

private fun ShareTemplate.labelRes(): Int = when (this) {
    ShareTemplate.SUMMARY -> R.string.share_template_summary
    ShareTemplate.PR -> R.string.share_template_pr
    ShareTemplate.MINIMAL -> R.string.share_template_minimal
}

private fun ShareRatio.labelRes(): Int = when (this) {
    ShareRatio.STORY -> R.string.share_ratio_story
    ShareRatio.POST -> R.string.share_ratio_post
}

private fun ShareTheme.labelRes(): Int = when (this) {
    ShareTheme.DARK -> R.string.share_theme_dark
    ShareTheme.LIGHT -> R.string.share_theme_light
}

private const val TAG = "ShareCardSheet"

/**
 * One personal record as a share card (plan W1-A: "Thẻ PR mở được từ dòng PR ở tab Tiến độ"). A PR
 * row only needs `var shareRecord by remember { mutableStateOf<SharePr?>(null) }` and this call.
 */
@Composable
fun RecordShareSheet(record: SharePr, date: java.time.LocalDate, weekStreak: Int, onDismiss: () -> Unit) {
    val model = remember(record, date, weekStreak) { ShareCardModel.forRecord(record, date, weekStreak) }
    ShareCardSheet(model = model, onDismiss = onDismiss, initialStyle = ShareCardStyle(template = ShareTemplate.PR))
}
