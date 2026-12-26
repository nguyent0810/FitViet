package com.fitviet.app.ui.onboarding

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.domain.EquipmentProfiles
import com.fitviet.app.domain.NutritionGoal
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.PillShape

/** Display order for the 3 goal pills — the mock's own order (Tăng cơ · Giảm mỡ · Khỏe mạnh), which
 * doesn't match [NutritionGoal]'s declaration order (CUT, MAINTAIN, BULK). */
private val GOAL_PILLS = listOf(
    NutritionGoal.BULK to R.string.goal_muscle_gain_title,
    NutritionGoal.CUT to R.string.goal_fat_loss_title,
    NutritionGoal.MAINTAIN to R.string.onboarding_goal_maintain_pill,
)

private val DAYS_PER_WEEK_OPTIONS = 2..5

/**
 * "Hit & Run" redesign (Gate 2a) — the single-screen onboarding, replacing the old
 * GoalLevelScreen + SplitScreen pair. First screen in the app to use the redesign's own
 * [HrColors]/[HrDisplay]/[HrBody]/[HrShapes]/[HrDimens] tokens instead of the pre-redesign palette
 * (Gate 1a added them additively; nothing consumed them until this gate). Copy and layout match
 * the design handoff's onboarding mock verbatim.
 *
 * Two deliberate additions beyond the mock:
 *  - an optional "Tên của bạn" field after the 3 questions, so Profile/greetings show the user's
 *    own name instead of a placeholder identity (skippable — blank falls back to "Bạn"/"You");
 *  - layout hardening for small screens (360x640dp) and the keyboard: the scroll area reserves no
 *    more vertical padding than it needs, fades out at its bottom edge while more content is
 *    scrollable (so a card cut by the pinned CTA reads as "scroll for more", not as a clipped
 *    layout), and the whole screen lifts above the IME so neither the name field nor the CTA ends
 *    up under the keyboard.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onSubmit: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HrColors.Bg)
            // The activity is edge-to-edge (+ adjustResize), so the keyboard overlaps content
            // unless its inset is applied here. The app-level Scaffold already pads this screen
            // by the navigation bar, and the IME inset is measured from the very bottom of the
            // window (it INCLUDES the navigation-bar strip) — excluding that strip avoids padding
            // it twice. Equivalent to a plain imePadding() if an ancestor ever starts consuming
            // the navigation-bar inset itself.
            .windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.navigationBars)),
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    // Padding sits INSIDE the scroll container (after verticalScroll), so the 20dp at
                    // the bottom is real content padding: the last card always scrolls fully clear of
                    // the pinned CTA block below.
                    .padding(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, top = 18.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(HrDimens.CardGapVertical),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_kicker),
                    color = HrColors.Accent,
                    fontFamily = HrBody,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 2.sp,
                )
                Text(
                    text = stringResource(R.string.onboarding_title),
                    color = HrColors.TextHi,
                    fontFamily = HrDisplay,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 30.sp,
                    lineHeight = 32.sp,
                    letterSpacing = (-0.5).sp,
                )

                OnboardingQuestion(labelRes = R.string.onboarding_goal_label) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        GOAL_PILLS.forEach { (goal, titleRes) ->
                            HrPillChip(
                                label = stringResource(titleRes),
                                selected = uiState.goal == goal,
                                onClick = { viewModel.selectGoal(goal) },
                            )
                        }
                    }
                }

                OnboardingQuestion(labelRes = R.string.onboarding_equipment_label) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        HrBlockChip(
                            label = stringResource(R.string.programs_filter_gym),
                            selected = uiState.equipmentProfile == null,
                            onClick = { viewModel.selectEquipmentProfile(null) },
                            modifier = Modifier.weight(1f),
                        )
                        HrBlockChip(
                            label = stringResource(R.string.programs_filter_home),
                            selected = uiState.equipmentProfile == EquipmentProfiles.HOME_DUMBBELLS,
                            onClick = { viewModel.selectEquipmentProfile(EquipmentProfiles.HOME_DUMBBELLS) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                OnboardingQuestion(labelRes = R.string.onboarding_days_label) {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        DAYS_PER_WEEK_OPTIONS.forEach { days ->
                            HrBlockChip(
                                label = days.toString(),
                                selected = uiState.daysPerWeek == days,
                                onClick = { viewModel.selectDaysPerWeek(days) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                OnboardingQuestion(labelRes = R.string.onboarding_name_label) {
                    OnboardingNameField(
                        value = uiState.displayName,
                        onValueChange = viewModel::updateDisplayName,
                        onDone = { focusManager.clearFocus() },
                    )
                }

                Text(
                    text = stringResource(R.string.onboarding_note),
                    color = HrColors.TextLow,
                    fontFamily = HrBody,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(HrShapes.CardSmall)
                        .background(HrColors.Surface)
                        .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                        .padding(horizontal = 15.dp, vertical = 13.dp),
                )
            }

            // "More below" affordance: while the content can still scroll down, its bottom edge
            // fades into the page background instead of being hard-cut mid-line by the pinned CTA
            // (the 360x640dp audit finding). Disappears once the user reaches the end. Purely
            // decorative — no pointer input, so it never blocks taps/scrolls underneath.
            if (scrollState.canScrollForward) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(BottomFadeHeight)
                        .background(Brush.verticalGradient(listOf(HrColors.Bg.copy(alpha = 0f), HrColors.Bg))),
                )
            }
        }

        Column(
            modifier = Modifier.padding(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, top = 10.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = HrDimens.CtaHeight)
                    .pressScale(onClick = { if (!uiState.isSubmitting) onSubmit() })
                    .clip(HrShapes.ButtonCta)
                    .background(HrColors.AccentFill)
                    .padding(vertical = HrDimens.CtaPaddingVertical),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(
                        if (uiState.isSubmitting) R.string.quick_generate_generating else R.string.onboarding_submit,
                    ),
                    color = HrColors.OnAccent,
                    fontFamily = HrDisplay,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                )
            }
            Text(
                text = stringResource(R.string.onboarding_footer),
                color = HrColors.TextFaint,
                fontFamily = HrBody,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private val BottomFadeHeight = 32.dp

@Composable
private fun OnboardingQuestion(labelRes: Int, content: @Composable () -> Unit) {
    Column {
        Text(
            text = stringResource(labelRes),
            color = HrColors.TextLow,
            fontFamily = HrBody,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 7.dp),
        )
        content()
    }
}

/** Optional "Tên của bạn" field — same surface/border/type treatment as Profile's own name field
 * (`ui/profile/ProfileEditScreen.kt`'s `NameField`), with the placeholder drawn behind an empty
 * [BasicTextField]. 44dp min height keeps it a full touch target; "Done" just dismisses the
 * keyboard (the field is optional, so it never submits the form on its own). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OnboardingNameField(value: String, onValueChange: (String) -> Unit, onDone: () -> Unit) {
    // A focused text field only scrolls its own text line into view, which left this box's lower half
    // under the bottom fade. Ask for the whole box plus the fade's height, again on every step of the
    // keyboard animation, since the viewport keeps shrinking until it ends.
    val requester = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    LaunchedEffect(focused, imeBottom, boxSize) {
        if (focused) {
            val clearance = with(density) { BottomFadeHeight.toPx() }
            requester.bringIntoView(Rect(0f, 0f, boxSize.width.toFloat(), boxSize.height + clearance))
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(requester)
            .onSizeChanged { boxSize = it }
            .onFocusChanged { focused = it.hasFocus }
            .heightIn(min = 44.dp)
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.SurfaceInput)
            .border(1.5.dp, if (value.isNotBlank()) HrColors.BorderAccentDim else HrColors.BorderSoft, HrShapes.ButtonSmall)
            .padding(horizontal = 15.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(
                text = stringResource(R.string.onboarding_name_placeholder),
                fontFamily = HrBody,
                fontSize = 14.sp,
                color = HrColors.TextFaint,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = HrBody,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = HrColors.TextHi,
            ),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            cursorBrush = SolidColor(HrColors.Accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Fully-rounded pill — the MỤC TIÊU row's own treatment in the mock (`border-radius:99px`),
 * distinct from [HrBlockChip]'s smaller corner radius used everywhere else on this screen. */
@Composable
private fun HrPillChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(PillShape)
            .background(if (selected) HrColors.SurfaceAccent else Color.Transparent)
            .border(1.5.dp, if (selected) HrColors.Accent else HrColors.BorderSoft, PillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) HrColors.Accent else HrColors.TextLow,
            fontFamily = HrBody,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 13.sp,
        )
    }
}

/** 12dp-rounded-rect chip — BẠN TẬP Ở ĐÂU and SỐ BUỔI/TUẦN's own treatment in the mock. */
@Composable
private fun HrBlockChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(HrShapes.ButtonSmall)
            .background(if (selected) HrColors.SurfaceAccent else Color.Transparent)
            .border(1.5.dp, if (selected) HrColors.Accent else HrColors.BorderSoft, HrShapes.ButtonSmall)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) HrColors.Accent else HrColors.TextLow,
            fontFamily = HrBody,
            // Bold (700), not ExtraBold — HrBody only registers 400/600/700 per Gate 1a's type
            // table (see Type.kt), so ExtraBold would fall back to a synthetic emboldened 700.
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 13.sp,
        )
    }
}
