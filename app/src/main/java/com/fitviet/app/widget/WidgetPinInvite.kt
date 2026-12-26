package com.fitviet.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.fitviet.app.R
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * W2-A — the one-time invite on the finish screen to put the "Hôm nay" widget on the home screen
 * (`requestPinAppWidget`). Shown once ever, only when the launcher supports pinning and no FitViet
 * widget is placed yet; otherwise it takes no space.
 */
@Composable
fun WidgetPinInvite(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    // Decided once per finish screen; rememberSaveable so a rotation doesn't re-ask the launcher.
    var visible by rememberSaveable { mutableStateOf(false) }
    var decided by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (decided) return@LaunchedEffect
        decided = true
        visible = withContext(Dispatchers.IO) { WidgetPinning.shouldInvite(context) }
        if (visible) WidgetPreferences(context).pinInviteShown = true
    }
    val reducedMotion = rememberReducedMotion()
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reducedMotion) fadeIn() else fadeIn() + expandVertically(),
        exit = if (reducedMotion) fadeOut() else fadeOut() + shrinkVertically(),
    ) {
        WidgetPinCard(onAdd = { visible = false }, onLater = { visible = false })
    }
}

@Composable
private fun WidgetPinCard(onAdd: () -> Unit, onLater: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardRegular)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(HrColors.AccentFill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(FitVietIcons.Calendar, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    text = stringResource(R.string.w2a_pin_title),
                    style = HrType.titleS,
                    color = HrColors.TextHi,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.w2a_pin_body),
                    style = HrType.bodyS,
                    color = HrColors.TextMid,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .pressScale(onClick = onLater)
                    .semantics { role = Role.Button }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.w2a_pin_later), style = HrType.labelM, color = HrColors.TextMid)
            }
            Box(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonSmall)
                    .background(HrColors.AccentFill)
                    .pressScale(onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch { WidgetPinning.requestPin(context) }
                        onAdd()
                    })
                    .semantics { role = Role.Button }
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.w2a_pin_add), style = HrType.labelM, color = HrColors.OnAccent)
            }
        }
    }
}

internal object WidgetPinning {
    suspend fun shouldInvite(context: Context): Boolean {
        if (WidgetPreferences(context).pinInviteShown) return false
        val supported = runCatching { AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported }.getOrDefault(false)
        if (!supported) return false
        return !runCatching { WidgetSync.hasWidgets(context) }.getOrDefault(true)
    }

    suspend fun requestPin(context: Context) {
        runCatching { GlanceAppWidgetManager(context).requestPinGlanceAppWidget(TodayWidgetReceiver::class.java) }
    }
}
