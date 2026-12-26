package com.fitviet.app.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import kotlinx.coroutines.delay

/**
 * P1-11 / plan §4.6 — the one empty state: why it is empty ([title], optional [body]) plus at most one
 * primary action. Use it instead of a hand-rolled "Chưa có …" text block.
 *
 * [compact] drops the icon and tightens padding, for an empty card inside a larger screen.
 */
@Composable
fun HrEmptyState(
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    icon: ImageVector? = FitVietIcons.Tray,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    compact: Boolean = false,
) {
    HrStateLayout(
        modifier = modifier,
        icon = icon.takeUnless { compact },
        iconTint = HrColors.Accent,
        title = title,
        body = body,
        actionLabel = actionLabel,
        onAction = onAction,
        compact = compact,
    )
}

/**
 * An error that replaces a screen's or card's content, with a Retry action. For a transient failure
 * of a user action prefer [HrMessenger.showError] (a snackbar) instead.
 */
@Composable
fun HrErrorState(
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.error_state_title),
    body: String? = stringResource(R.string.error_state_body),
    compact: Boolean = false,
) {
    HrStateLayout(
        modifier = modifier,
        icon = FitVietIcons.Alert.takeUnless { compact },
        iconTint = HrColors.Danger,
        title = title,
        body = body,
        actionLabel = if (onRetry != null) stringResource(R.string.common_retry) else null,
        onAction = onRetry,
        compact = compact,
    )
}

/**
 * Loading placeholder: shows [LoadingSkeleton] (or [content] if given) only after [delayMillis], so a
 * load that finishes quickly never flashes a skeleton (plan §4.6: "only if it takes longer than ~150
 * ms"). Announced to TalkBack as "Loading".
 */
@Composable
fun HrLoading(
    modifier: Modifier = Modifier,
    delayMillis: Long = 150L,
    content: @Composable () -> Unit = { LoadingSkeleton() },
) {
    var visible by remember { mutableStateOf(delayMillis <= 0L) }
    LaunchedEffect(delayMillis) {
        if (!visible) {
            delay(delayMillis)
            visible = true
        }
    }
    val loadingLabel = stringResource(R.string.common_loading)
    Box(modifier = modifier.semantics { contentDescription = loadingLabel }) {
        AnimatedVisibility(visible = visible, enter = fadeIn()) { content() }
    }
}

@Composable
private fun HrStateLayout(
    modifier: Modifier,
    icon: ImageVector?,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    body: String?,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    compact: Boolean,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 4.dp else 24.dp, vertical = if (compact) 8.dp else 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(HrColors.SurfaceAccent)
                    .border(1.dp, HrColors.Border, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(28.dp))
            }
            Box(modifier = Modifier.size(4.dp))
        }
        Text(
            text = title,
            style = if (compact) HrType.labelL else HrType.titleM,
            color = HrColors.TextHi,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        if (body != null) {
            Text(text = body, style = HrType.bodyS, color = HrColors.TextLow, textAlign = TextAlign.Center)
        }
        if (actionLabel != null && onAction != null) {
            Box(modifier = Modifier.size(if (compact) 2.dp else 6.dp))
            Box(
                modifier = Modifier
                    .heightIn(min = if (compact) 48.dp else HrDimens.CtaHeight)
                    .clip(HrShapes.ButtonCta)
                    .background(HrColors.AccentFill)
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = actionLabel, style = HrType.button, color = HrColors.OnAccent)
            }
        }
    }
}
