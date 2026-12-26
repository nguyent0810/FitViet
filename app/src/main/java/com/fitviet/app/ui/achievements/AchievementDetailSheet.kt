package com.fitviet.app.ui.achievements

import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.domain.achievements.AchievementItem
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.recap.share.HighlightImageSharer
import com.fitviet.app.ui.recap.share.OffscreenShareCard
import com.fitviet.app.ui.recap.share.rememberShareCardCapture
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.Motion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Badge share images are 4:5 (1080 × 1350), the feed-friendly ratio. */
private const val BADGE_SHARE_HEIGHT_PX = 1350

/**
 * One badge up close. Unlocked: it pops in with a light sweep and a confirm haptic, shows its day
 * and can be shared as an image. Locked: how to earn it and how far along it is. Decorative motion
 * is skipped with reduced motion.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AchievementDetailSheet(item: AchievementItem, sharer: HighlightImageSharer, onDismiss: () -> Unit) {
    @Suppress("DEPRECATION")
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val reducedMotion = rememberReducedMotion()
    val haptics = LocalHapticFeedback.current
    val messenger = LocalHrMessenger.current
    val scope = rememberCoroutineScope()
    val capture = rememberShareCardCapture()
    val locale = currentLocale()
    val shareTitle = stringResource(R.string.w2b_share_chooser)
    var sharing by remember { mutableStateOf(false) }

    val scale = remember(item.achievement.id) { Animatable(if (reducedMotion) 1f else 0.6f) }
    val sheen = remember(item.achievement.id) { Animatable(0f) }
    LaunchedEffect(item.achievement.id) {
        if (item.isUnlocked) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        if (!reducedMotion) {
            launch { scale.animateTo(1f, Motion.SpringBouncy) }
            if (item.isUnlocked) sheen.animateTo(1f, tween(durationMillis = 1100, delayMillis = 250, easing = FastOutSlowInEasing))
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Box {
            if (item.isUnlocked) {
                OffscreenShareCard(capture = capture, heightPx = BADGE_SHARE_HEIGHT_PX) { BadgeShareCard(item) }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = Dimens.ScreenPaddingHorizontal)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AchievementBadge(
                    achievement = item.achievement,
                    unlocked = item.isUnlocked,
                    progress = item.progress.fraction.toFloat(),
                    size = 140.dp,
                    sheen = if (item.isUnlocked && !reducedMotion && sheen.value in 0.01f..0.99f) sheen.value else null,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale.value
                            scaleY = scale.value
                        }
                        .clearAndSetSemantics { },
                )
                Text(
                    text = stringResource(item.achievement.group.labelRes()).uppercase(locale),
                    style = HrType.overline,
                    color = HrColors.Accent,
                )
                Text(
                    text = stringResource(item.achievement.nameRes()),
                    style = HrType.headlineM,
                    color = HrColors.TextHi,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(item.achievement.descriptionRes()),
                    style = HrType.bodyM,
                    color = HrColors.TextMid,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                val unlockedOn = item.unlockedOn
                if (unlockedOn != null) {
                    Text(
                        text = stringResource(R.string.w2b_unlocked_on, formatBadgeDate(unlockedOn, locale)),
                        style = HrType.labelM,
                        color = HrColors.Accent,
                        modifier = Modifier
                            .clip(HrShapes.ButtonSmall)
                            .background(HrColors.SurfaceAccent)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                } else {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(text = stringResource(R.string.w2b_locked), style = HrType.labelM, color = HrColors.TextLow)
                        ProgressBar(fraction = item.progress.fraction.toFloat())
                        Text(text = progressText(item.progress), style = HrType.bodyS, color = HrColors.TextMid)
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (item.isUnlocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.MinTouchTarget)
                            .clip(HrShapes.ButtonCta)
                            .background(HrColors.AccentFill)
                            .pressScale(enabled = !sharing) {
                                sharing = true
                                scope.launch {
                                    try {
                                        sharer.share(capture.capture(), "badge_${item.achievement.id}.png", shareTitle)
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        Log.w("Achievements", "Sharing a badge failed", e)
                                        messenger.showError(R.string.w2b_share_failed)
                                    } finally {
                                        sharing = false
                                    }
                                }
                            }
                            .padding(vertical = 15.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = stringResource(R.string.w2b_share), style = HrType.button, color = HrColors.OnAccent)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouchTarget)
                        .clip(HrShapes.ButtonCta)
                        .border(Dimens.IdleBorderWidth, HrColors.Border, HrShapes.ButtonCta)
                        .pressScale(onClick = onDismiss)
                        .padding(vertical = 13.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = stringResource(R.string.w2b_close), style = HrType.labelL, color = HrColors.TextMid)
                }
            }
        }
    }
}

/** The badge as a 1080 × 1350 image, laid out on the 360 dp share canvas (so 360 × 450 dp). */
@Composable
internal fun BadgeShareCard(item: AchievementItem) {
    val locale = currentLocale()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.BgDeep)))
            .padding(horizontal = 28.dp, vertical = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = stringResource(R.string.w2b_share_headline).uppercase(locale), style = HrType.overline, color = HrColors.Accent)
        Spacer(Modifier.weight(1f))
        AchievementBadge(achievement = item.achievement, unlocked = true, progress = 1f, size = 180.dp, showRing = false)
        Spacer(Modifier.height(18.dp))
        Text(text = stringResource(item.achievement.nameRes()), style = HrType.headlineL, color = HrColors.TextHi, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(text = stringResource(item.achievement.descriptionRes()), style = HrType.bodyM, color = HrColors.TextMid, textAlign = TextAlign.Center)
        item.unlockedOn?.let { day ->
            Spacer(Modifier.height(12.dp))
            Text(text = stringResource(R.string.w2b_unlocked_on, formatBadgeDate(day, locale)), style = HrType.labelM, color = HrColors.Accent)
        }
        Spacer(Modifier.weight(1f))
        Text(text = stringResource(R.string.w2c_brand_footer), style = HrType.labelS, color = HrColors.TextLow)
    }
}
