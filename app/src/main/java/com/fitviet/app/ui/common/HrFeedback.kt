package com.fitviet.app.ui.common

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fitviet.app.feedback.HapticEvent
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrPalettes
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How a message should look: neutral/success messages use the brand pill, errors get an alert mark. */
enum class HrMessageKind { Info, Success, Error }

private class HrSnackbarVisuals(
    override val message: String,
    override val actionLabel: String?,
    override val duration: SnackbarDuration,
    val kind: HrMessageKind,
) : SnackbarVisuals {
    override val withDismissAction: Boolean = false
}

/**
 * P1-11 — the app-wide way to show a short message (replaces `Toast`). Get it with
 * [LocalHrMessenger]`.current` inside any screen and call [show]; [HrSnackbarHost] (already placed by
 * the root scaffold) displays it above the bottom navigation.
 *
 * Messages are string resources, resolved here with the activity's (locale-aware) resources, so
 * callers never build user-visible text themselves. Error messages must be friendly and localized:
 * log the exception, never show `e.message`.
 *
 * A new message replaces the one on screen instead of queueing behind it, so a burst of events never
 * leaves a stale message showing for seconds.
 */
@Stable
class HrMessenger internal constructor(
    val hostState: SnackbarHostState,
    private val scope: CoroutineScope,
    private val context: Context,
) {
    fun show(
        @StringRes message: Int,
        vararg formatArgs: Any,
        kind: HrMessageKind = HrMessageKind.Info,
        @StringRes actionLabel: Int? = null,
        onAction: (() -> Unit)? = null,
    ) {
        val text = if (formatArgs.isEmpty()) context.getString(message) else context.getString(message, *formatArgs)
        showText(text, kind, actionLabel?.let(context::getString), onAction)
    }

    /**
     * W3-B — a message whose wording depends on a count ("Copied 1 item" / "Copied 3 items"). The
     * quantity picks the plural form; [formatArgs] fill the placeholders (usually the count first).
     */
    fun showPlural(
        @PluralsRes message: Int,
        quantity: Int,
        vararg formatArgs: Any,
        kind: HrMessageKind = HrMessageKind.Info,
        @StringRes actionLabel: Int? = null,
        onAction: (() -> Unit)? = null,
    ) {
        val args = if (formatArgs.isEmpty()) arrayOf<Any>(quantity) else formatArgs
        val text = context.resources.getQuantityString(message, quantity, *args)
        showText(text, kind, actionLabel?.let(context::getString), onAction)
    }

    /**
     * W3-B — "Đã xoá … · HOÀN TÁC" for a destructive action. Stays [UNDO_MILLIS] (longer than the 10 s
     * `SnackbarDuration.Long` ceiling): taking something back is the one action you must not miss, and
     * reaching the button can take a while (one hand, TalkBack, a slow phone).
     */
    fun showUndo(@StringRes message: Int, vararg formatArgs: Any, onUndo: () -> Unit) {
        val text = if (formatArgs.isEmpty()) context.getString(message) else context.getString(message, *formatArgs)
        showText(text, HrMessageKind.Info, context.getString(com.fitviet.app.R.string.food_log_undo), onUndo, holdMillis = UNDO_MILLIS)
    }

    /** Shows an error with an optional retry action. Pass [onRetry] whenever retrying makes sense. */
    fun showError(@StringRes message: Int, onRetry: (() -> Unit)? = null) {
        show(
            message,
            kind = HrMessageKind.Error,
            actionLabel = if (onRetry != null) com.fitviet.app.R.string.common_retry else null,
            onAction = onRetry,
        )
    }

    private fun showText(text: String, kind: HrMessageKind, actionLabel: String?, onAction: (() -> Unit)?, holdMillis: Long? = null) {
        scope.launch {
            hostState.currentSnackbarData?.dismiss()
            val duration = when {
                holdMillis != null -> SnackbarDuration.Indefinite
                actionLabel != null -> SnackbarDuration.Long
                kind == HrMessageKind.Error -> SnackbarDuration.Long
                else -> SnackbarDuration.Short
            }
            val visuals = HrSnackbarVisuals(text, actionLabel, duration, kind)
            // An "indefinite" message with its own timer: dismissed after holdMillis unless replaced first.
            val timer = holdMillis?.let { millis ->
                launch {
                    delay(millis)
                    hostState.currentSnackbarData?.takeIf { it.visuals === visuals }?.dismiss()
                }
            }
            val result = hostState.showSnackbar(visuals)
            timer?.cancel()
            if (result == SnackbarResult.ActionPerformed) onAction?.invoke()
        }
    }

    companion object {
        /** How long an undo offer stays on screen. */
        const val UNDO_MILLIS = 15_000L
    }
}

/** The current [HrMessenger]. Provided by [HrFeedbackProvider] at the root of every activity. */
val LocalHrMessenger = staticCompositionLocalOf<HrMessenger> {
    error("No HrMessenger: wrap the content in HrFeedbackProvider")
}

/**
 * Provides [LocalHrMessenger] to [content]. Place it once, right inside the theme. The host itself is
 * placed separately by whoever owns the layout ([HrSnackbarHost] in a Scaffold's `snackbarHost` slot,
 * or [HrSnackbarOverlay] where there is no Scaffold), so the message can sit above a bottom bar.
 */
@Composable
fun HrFeedbackProvider(content: @Composable () -> Unit) {
    val hostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val messenger = remember(hostState, scope, context) { HrMessenger(hostState, scope, context) }
    CompositionLocalProvider(LocalHrMessenger provides messenger, content = content)
}

/** Shows [LocalHrMessenger]'s messages. Put it in a Scaffold's `snackbarHost` slot. */
@Composable
fun HrSnackbarHost(modifier: Modifier = Modifier) {
    SnackbarHost(hostState = LocalHrMessenger.current.hostState, modifier = modifier) { data -> HrSnackbar(data) }
}

/** [HrSnackbarHost] laid over [content] at the bottom, for screens that have no Scaffold. */
@Composable
fun HrSnackbarOverlay(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier) {
        content()
        HrSnackbarHost(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp))
    }
}

/**
 * One message. Neutral and success messages are the handoff's lime pill; errors use a raised inverse
 * surface with an alert mark, so "something went wrong" never looks like "done". Both are high
 * contrast in either theme (the error surface is dark in both, Material's inverse-surface convention).
 * Announced politely by TalkBack; the action is a real ≥48dp button.
 */
@Composable
private fun HrSnackbar(data: SnackbarData) {
    val visuals = data.visuals
    val kind = (visuals as? HrSnackbarVisuals)?.kind ?: HrMessageKind.Info
    val isError = kind == HrMessageKind.Error
    val container = if (isError) HrColors.SurfaceRaised else HrColors.AccentFill
    val content = if (isError) HrPalettes.Dark.textHi else HrColors.OnAccent
    val actionColor = if (isError) HrPalettes.Dark.accent else HrColors.OnAccent
    // W2-F — an error is felt as well as seen. Success/info stay silent here: the action that
    // produced them usually already confirmed with its own haptic.
    val haptics = rememberHrHaptics()
    LaunchedEffect(data) { if (isError) haptics.perform(HapticEvent.Reject) }
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(container)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(start = 16.dp, end = if (visuals.actionLabel != null) 4.dp else 16.dp)
            .heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when (kind) {
            HrMessageKind.Error -> Icon(FitVietIcons.Alert, contentDescription = null, tint = HrPalettes.Dark.danger, modifier = Modifier.size(20.dp))
            HrMessageKind.Success -> Icon(FitVietIcons.Check, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            HrMessageKind.Info -> Unit
        }
        Text(
            text = visuals.message,
            style = HrType.labelM,
            color = content,
            modifier = Modifier.weight(1f).padding(vertical = 14.dp),
        )
        visuals.actionLabel?.let { label ->
            Box(
                modifier = Modifier
                    .hrMinTouchTarget()
                    .clip(HrShapes.CardSmall)
                    .clickable(role = Role.Button, onClick = data::performAction)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = label.uppercase(), style = HrType.labelM, color = actionColor)
            }
        }
    }
}
