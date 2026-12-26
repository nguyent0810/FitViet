package com.fitviet.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.ui.common.overlineCase
import com.fitviet.app.domain.BodyProfileForm
import com.fitviet.app.domain.EquipmentProfiles
import com.fitviet.app.domain.ExerciseDifficulty
import com.fitviet.app.domain.NutritionTargetsCalculator
import com.fitviet.app.domain.OnboardingGoal
import com.fitviet.app.domain.PlanRationale
import com.fitviet.app.domain.SplitTemplate
import com.fitviet.app.domain.defaultSplitTemplateFor
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.nutrition.BodyProfileSheet
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.util.labelRes
import kotlin.math.absoluteValue
import java.time.LocalDate
import com.fitviet.app.ui.common.TestTags
import androidx.compose.ui.platform.testTag
import com.fitviet.app.ui.common.HrChevron

private val DAYS_PER_WEEK_OPTIONS = 2..5
private const val STEP_COUNT = OnboardingViewModel.LAST_STEP + 1

private data class ChoiceCard<T>(val value: T, @StringRes val title: Int, @StringRes val body: Int, val icon: ImageVector)

/**
 * W3 (plan §4.2) — onboarding as four short steps, keeping the "answer 3 questions, train today"
 * speed: every answer is pre-selected, so "Tiếp tục" three times and one tap on the summary is a
 * complete run. Steps: 0 goal · 1 where you train + days/week · 2 experience + optional name ·
 * 3 summary of the plan the app will build, an optional "Hồ sơ cơ thể" (the shared
 * [BodyProfileSheet]) and two CTAs — train now, or create the plan and train later (the user may
 * not be at the gym yet). The medical-disclaimer acknowledgement still runs from the nav host
 * before the first plan is created. System Back goes to the previous step.
 *
 * Layout stays robust on 360x640dp and at font scale 1.3: each step scrolls, the CTA block is
 * pinned, and the whole screen lifts above the keyboard.
 */
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    /** [startNow] true = "Tạo lịch & vào tập", false = "Tạo lịch, tập sau". */
    onSubmit: (startNow: Boolean) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val reducedMotion = rememberReducedMotion()
    val haptics = LocalHapticFeedback.current
    var showBodySheet by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = uiState.step > 0) { viewModel.previousStep() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HrColors.Bg)
            // Edge-to-edge + adjustResize: the IME inset includes the nav-bar strip the app Scaffold
            // already pads, so exclude it (see the Gate 2a notes in git history).
            .windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.navigationBars)),
    ) {
        StepHeader(step = uiState.step, onBack = { viewModel.previousStep() })

        AnimatedContent(
            targetState = uiState.step,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(260)) { w -> if (forward) w / 5 else -w / 5 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(200)) { w -> if (forward) -w / 5 else w / 5 } + fadeOut(tween(160)))
                }
            },
            label = "onboardingStep",
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { step ->
            val scrollState = rememberScrollState()
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, top = 8.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    when (step) {
                        0 -> GoalStep(selected = uiState.goal, onSelect = viewModel::selectGoal)
                        1 -> TrainingStep(
                            equipmentProfile = uiState.equipmentProfile,
                            daysPerWeek = uiState.daysPerWeek,
                            onEquipment = viewModel::selectEquipmentProfile,
                            onDays = viewModel::selectDaysPerWeek,
                        )
                        2 -> ExperienceStep(
                            level = uiState.level,
                            displayName = uiState.displayName,
                            onLevel = viewModel::selectLevel,
                            onName = viewModel::updateDisplayName,
                        )
                        else -> SummaryStep(
                            state = uiState,
                            onEditStep = viewModel::goToStep,
                            onOpenBodyProfile = { showBodySheet = true },
                            onRemoveBodyProfile = viewModel::clearBodyProfile,
                        )
                    }
                }
                // "More below": the bottom edge fades into the page while the step can still scroll,
                // so a card cut by the pinned CTA reads as scrollable, not clipped. Decorative only.
                if (scrollState.canScrollForward) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(32.dp)
                            .background(Brush.verticalGradient(listOf(HrColors.Bg.copy(alpha = 0f), HrColors.Bg))),
                    )
                }
            }
        }

        BottomActions(
            isLastStep = uiState.step == OnboardingViewModel.LAST_STEP,
            isSubmitting = uiState.isSubmitting,
            onNext = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.nextStep()
            },
            onSubmit = { startNow -> if (!uiState.isSubmitting) onSubmit(startNow) },
        )
    }

    if (showBodySheet) {
        val initial = remember(uiState.bodyProfile, uiState.goal) {
            uiState.bodyProfile?.let {
                BodyProfileForm.from(it.sex, it.birthYear, it.heightCm, it.weightKg, it.activityLevel, it.goal)
            }?.copy(weightGain = uiState.goal.weightGain) ?: BodyProfileForm(goal = uiState.goal.nutritionGoal, weightGain = uiState.goal.weightGain)
        }
        BodyProfileSheet(
            initial = initial,
            onSave = { profile ->
                viewModel.setBodyProfile(profile)
                showBodySheet = false
            },
            onDismiss = { showBodySheet = false },
            showSkip = true,
        )
    }
}

@Composable
private fun StepHeader(step: Int, onBack: () -> Unit) {
    val stepLabel = stringResource(R.string.w3_onboarding_step_of, step + 1, STEP_COUNT)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = HrDimens.ScreenPaddingHorizontal),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(modifier = Modifier.size(Dimens.MinTouchTarget), contentAlignment = Alignment.Center) {
            if (step > 0) HrBackChip(onClick = onBack)
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {
                    contentDescription = stepLabel
                    liveRegion = LiveRegionMode.Polite
                },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(STEP_COUNT) { index ->
                val fill by animateFloatAsState(targetValue = if (index <= step) 1f else 0f, animationSpec = tween(250), label = "stepFill")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(PillShape)
                        .background(HrColors.BarDim),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fill)
                            .height(5.dp)
                            .clip(PillShape)
                            .background(HrColors.AccentFill),
                    )
                }
            }
        }
        Text(
            text = "${step + 1}/$STEP_COUNT",
            style = HrType.labelS,
            color = HrColors.TextLow,
            modifier = Modifier.width(Dimens.MinTouchTarget).clearAndSetSemantics { },
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun StepTitle(@StringRes kicker: Int?, @StringRes title: Int, @StringRes subtitle: Int?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (kicker != null) {
            Text(text = stringResource(kicker), style = HrType.overline.copy(letterSpacing = HrType.overline.letterSpacing * 2), color = HrColors.Accent)
        }
        Text(text = stringResource(title), style = HrType.headlineL, color = HrColors.TextHi, modifier = Modifier.semantics { heading() })
        if (subtitle != null) Text(text = stringResource(subtitle), style = HrType.bodyM, color = HrColors.TextLow)
    }
}

@Composable
private fun GoalStep(selected: OnboardingGoal, onSelect: (OnboardingGoal) -> Unit) {
    StepTitle(kicker = R.string.onboarding_kicker, title = R.string.w3_onboarding_goal_title, subtitle = R.string.w3_onboarding_value_prop)
    val cards = OnboardingGoal.entries.map { goal -> ChoiceCard(goal, goal.titleRes(), goal.bodyRes(), goal.icon()) }
    ChoiceList(cards = cards, selected = selected, onSelect = onSelect)
    ValuePoints()
}

@Composable
private fun TrainingStep(equipmentProfile: String?, daysPerWeek: Int, onEquipment: (String?) -> Unit, onDays: (Int) -> Unit) {
    StepTitle(kicker = null, title = R.string.w3_onboarding_where_title, subtitle = R.string.w3_onboarding_where_subtitle)
    val cards = ONBOARDING_EQUIPMENT.map { profile ->
        ChoiceCard(profile, equipmentTitleRes(profile), equipmentBodyRes(profile), equipmentIcon(profile))
    }
    ChoiceList(cards = cards, selected = equipmentProfile, onSelect = onEquipment)
    Spacer(Modifier.height(4.dp))
    SectionLabel(R.string.w3_onboarding_days_title)
    Row(modifier = Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DAYS_PER_WEEK_OPTIONS.forEach { days ->
            val selected = daysPerWeek == days
            val cd = stringResource(R.string.w3_onboarding_days_cd, days)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(HrShapes.ButtonSmall)
                    .background(if (selected) HrColors.AccentFill else HrColors.Surface)
                    .border(1.5.dp, if (selected) HrColors.AccentFill else HrColors.BorderSoft, HrShapes.ButtonSmall)
                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onDays(days) })
                    .clearAndSetSemantics { contentDescription = cd },
                contentAlignment = Alignment.Center,
            ) {
                Text(text = days.toString(), style = HrType.titleL, color = if (selected) HrColors.OnAccent else HrColors.TextMid)
            }
        }
    }
    val split = defaultSplitTemplateFor(daysPerWeek)
    Text(
        text = stringResource(R.string.w3_onboarding_days_hint, stringResource(splitLabelRes(split))),
        style = HrType.bodyS,
        color = HrColors.TextLow,
    )
}

@Composable
private fun ExperienceStep(level: ExerciseDifficulty, displayName: String, onLevel: (ExerciseDifficulty) -> Unit, onName: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    StepTitle(kicker = null, title = R.string.w3_onboarding_level_title, subtitle = R.string.w3_onboarding_level_subtitle)
    val cards = listOf(
        ChoiceCard(ExerciseDifficulty.BEGINNER, R.string.exercise_difficulty_beginner, R.string.w3_onboarding_level_beginner_body, FitVietIcons.Level1),
        ChoiceCard(ExerciseDifficulty.INTERMEDIATE, R.string.exercise_difficulty_intermediate, R.string.w3_onboarding_level_intermediate_body, FitVietIcons.Level2),
        ChoiceCard(ExerciseDifficulty.ADVANCED, R.string.exercise_difficulty_advanced, R.string.w3_onboarding_level_advanced_body, FitVietIcons.Level3),
    )
    ChoiceList(cards = cards, selected = level, onSelect = onLevel)
    Spacer(Modifier.height(4.dp))
    SectionLabel(R.string.onboarding_name_label)
    OnboardingNameField(value = displayName, onValueChange = onName, onDone = { focusManager.clearFocus() })
}

@Composable
private fun SummaryStep(
    state: OnboardingUiState,
    onEditStep: (Int) -> Unit,
    onOpenBodyProfile: () -> Unit,
    onRemoveBodyProfile: () -> Unit,
) {
    val name = state.displayName.trim()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = stringResource(R.string.w3_onboarding_summary_kicker), style = HrType.overline, color = HrColors.Accent)
        Text(
            text = if (name.isEmpty()) stringResource(R.string.w3_onboarding_summary_title) else stringResource(R.string.w3_onboarding_summary_title_named, name),
            style = HrType.headlineL,
            color = HrColors.TextHi,
            modifier = Modifier.semantics { heading() },
        )
    }

    val split = defaultSplitTemplateFor(state.daysPerWeek)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardHero)
            .background(Brush.linearGradient(listOf(HrColors.GradientCardStart, HrColors.GradientCardEnd)))
            .border(1.dp, HrColors.BorderGradient, HrShapes.CardHero)
            .padding(start = 20.dp, end = 16.dp, top = 18.dp, bottom = 8.dp),
    ) {
        Text(text = stringResource(splitLabelRes(split)), style = HrType.headlineL, color = HrColors.TextHi)
        Text(text = stringResource(R.string.w3_onboarding_summary_meta, state.daysPerWeek), style = HrType.bodyM, color = HrColors.TextMid)
        Spacer(Modifier.height(6.dp))
        SummaryRow(label = R.string.onboarding_goal_label, value = stringResource(state.goal.titleRes()), onEdit = { onEditStep(0) })
        SummaryRow(
            label = R.string.onboarding_equipment_label,
            value = stringResource(equipmentTitleRes(state.equipmentProfile)),
            onEdit = { onEditStep(1) },
        )
        SummaryRow(label = R.string.w3_onboarding_level_label, value = stringResource(state.level.labelRes()), onEdit = { onEditStep(2) })
    }

    WhyThisPlanCard(PlanRationale.of(state.goal, state.equipmentProfile, state.daysPerWeek))

    // Optional body profile — personal kcal targets from day one; skippable, editable later.
    val profile = state.bodyProfile
    val currentYear = remember { LocalDate.now().year }
    val kcal = profile?.let { NutritionTargetsCalculator.targetsFor(it, currentYear, weightGain = state.goal.weightGain).kcal }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, if (profile != null) HrColors.BorderAccentDim else HrColors.Border, HrShapes.CardRegular)
            .clickable(role = Role.Button, onClick = onOpenBodyProfile)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(HrColors.SurfaceAccent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = if (profile != null) FitVietIcons.Check else FitVietIcons.Scale, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(R.string.w3_onboarding_body_title), style = HrType.labelL, color = HrColors.TextHi)
            Text(
                text = if (kcal != null) stringResource(R.string.w3_onboarding_body_done, kcal) else stringResource(R.string.w3_onboarding_body_body),
                style = HrType.bodyS,
                color = if (kcal != null) HrColors.Accent else HrColors.TextLow,
            )
        }
        Text(
            text = stringResource(if (profile != null) R.string.w3_common_edit else R.string.w3_onboarding_body_add),
            style = HrType.labelM,
            color = HrColors.Accent,
        )
    }
    if (profile != null) {
        Box(
            modifier = Modifier
                .heightIn(min = Dimens.MinTouchTarget)
                .clip(HrShapes.ButtonSmall)
                .clickable(role = Role.Button, onClick = onRemoveBodyProfile)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(text = stringResource(R.string.w3_onboarding_body_remove), style = HrType.labelS, color = HrColors.TextLow)
        }
    }

    Text(
        text = stringResource(R.string.onboarding_note),
        style = HrType.bodyXS,
        color = HrColors.TextLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .padding(horizontal = 15.dp, vertical = 13.dp),
    )
}

@Composable
private fun SummaryRow(@StringRes label: Int, value: String, onEdit: () -> Unit) {
    val editLabel = stringResource(R.string.w3_common_edit)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .clickable(role = Role.Button, onClickLabel = editLabel, onClick = onEdit),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = stringResource(label).overlineCase(), style = HrType.overline, color = HrColors.TextLow, modifier = Modifier.weight(1f))
        Text(text = value, style = HrType.labelM, color = HrColors.TextHi)
        Spacer(Modifier.width(8.dp))
        HrChevron(color = HrColors.TextFaint)
    }
}

/** Three short promises under the first question — the value proposition without a splash screen. */
@Composable
private fun ValuePoints() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
        listOf(R.string.w3_onboarding_value_1, R.string.w3_onboarding_value_2, R.string.w3_onboarding_value_3).forEach { res ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(imageVector = FitVietIcons.Check, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(18.dp))
                Text(text = stringResource(res), style = HrType.bodyS, color = HrColors.TextMid)
            }
        }
    }
}

@Composable
private fun SectionLabel(@StringRes res: Int) {
    Text(text = stringResource(res).overlineCase(), style = HrType.overline, color = HrColors.TextLow, modifier = Modifier.semantics { heading() })
}

@Composable
private fun <T> ChoiceList(cards: List<ChoiceCard<T>>, selected: T, onSelect: (T) -> Unit) {
    Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        cards.forEach { card ->
            SelectionCard(
                title = stringResource(card.title),
                body = stringResource(card.body),
                icon = card.icon,
                selected = card.value == selected,
                onClick = { onSelect(card.value) },
            )
        }
    }
}

/** A large, single-select visual card: icon tile, title, one-line explanation and a radio mark. */
@Composable
private fun SelectionCard(title: String, body: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val borderWidth by animateFloatAsState(if (selected) 2f else 1f, tween(150), label = "cardBorder")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(HrShapes.CardRegular)
            .background(if (selected) HrColors.SurfaceAccent else HrColors.Surface)
            .border(borderWidth.dp, if (selected) HrColors.Accent else HrColors.Border, HrShapes.CardRegular)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(HrShapes.ButtonSmall)
                .background(if (selected) HrColors.AccentFill else HrColors.SurfaceAccent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = if (selected) HrColors.OnAccent else HrColors.Accent, modifier = Modifier.size(24.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = HrType.titleS, color = HrColors.TextHi)
            Text(text = body, style = HrType.bodyS, color = HrColors.TextLow)
        }
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .border(2.dp, if (selected) HrColors.Accent else HrColors.BorderSoft, CircleShape)
                .padding(5.dp)
                .clip(CircleShape)
                .background(if (selected) HrColors.Accent else Color.Transparent),
        )
    }
}

@Composable
private fun BottomActions(isLastStep: Boolean, isSubmitting: Boolean, onNext: () -> Unit, onSubmit: (Boolean) -> Unit) {
    Column(
        modifier = Modifier.padding(start = HrDimens.ScreenPaddingHorizontal, end = HrDimens.ScreenPaddingHorizontal, top = 8.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = HrDimens.CtaHeight)
                .pressScale(onClick = { if (isLastStep) onSubmit(true) else onNext() })
                .testTag(TestTags.ONBOARDING_PRIMARY)
                .clip(HrShapes.ButtonCta)
                .background(HrColors.AccentFill)
                .padding(vertical = 14.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(
                    when {
                        isSubmitting -> R.string.quick_generate_generating
                        isLastStep -> R.string.onboarding_submit
                        else -> R.string.w3_onboarding_next
                    },
                ),
                style = HrType.titleM,
                color = HrColors.OnAccent,
                textAlign = TextAlign.Center,
            )
        }
        if (isLastStep) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.ButtonCta)
                    .clickable(enabled = !isSubmitting, role = Role.Button) { onSubmit(false) },
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.w3_onboarding_submit_later), style = HrType.labelM, color = HrColors.TextMid)
            }
        }
        Text(
            text = stringResource(R.string.onboarding_footer),
            style = HrType.caption,
            color = HrColors.TextFaint,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** W1-F — the "why this plan fits you" card on the summary: three short lines, one each for how
 * often every muscle is trained, what the goal changes, and what equipment it needs. */
@Composable
private fun WhyThisPlanCard(rationale: PlanRationale) {
    val frequency = if (rationale.timesPerMuscleMin == rationale.timesPerMuscleMax) {
        rationale.timesPerMuscleMin.toString()
    } else {
        stringResource(R.string.w1f_why_range, rationale.timesPerMuscleMin, rationale.timesPerMuscleMax)
    }
    val percent = rationale.goal.calorieAdjustmentPercent.absoluteValue
    val goalLine = when (rationale.goal) {
        OnboardingGoal.BUILD_MUSCLE -> stringResource(R.string.w1f_why_goal_build)
        OnboardingGoal.GAIN_WEIGHT -> stringResource(R.string.w1f_why_goal_gain, percent)
        OnboardingGoal.LOSE_FAT -> stringResource(R.string.w1f_why_goal_lose, percent)
        OnboardingGoal.STAY_HEALTHY -> stringResource(R.string.w1f_why_goal_healthy)
    }
    val equipmentLine = stringResource(
        when (rationale.equipmentProfile) {
            null -> R.string.w1f_why_equipment_gym
            EquipmentProfiles.BAR_PARK -> R.string.w1f_why_equipment_bar_park
            else -> R.string.w1f_why_equipment_home
        },
    )
    val lines = listOf(
        FitVietIcons.Calendar to stringResource(R.string.w1f_why_frequency, frequency),
        rationale.goal.icon() to goalLine,
        equipmentIcon(rationale.equipmentProfile) to equipmentLine,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardRegular)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardRegular)
            .semantics(mergeDescendants = true) { }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text = stringResource(R.string.w1f_why_title), style = HrType.overline, color = HrColors.Accent, modifier = Modifier.semantics { heading() })
        lines.forEach { (icon, text) ->
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(HrColors.SurfaceAccent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(16.dp))
                }
                Text(text = text, style = HrType.bodyS, color = HrColors.TextMid, modifier = Modifier.weight(1f).padding(top = 4.dp))
            }
        }
    }
}

/** Onboarding's three answers to "Bạn tập ở đâu?": gym (unconstrained), home, bars/park. */
private val ONBOARDING_EQUIPMENT: List<String?> = listOf(null, EquipmentProfiles.HOME_DUMBBELLS, EquipmentProfiles.BAR_PARK)

@StringRes
private fun equipmentTitleRes(profile: String?): Int = when (profile) {
    null -> R.string.programs_filter_gym
    EquipmentProfiles.BAR_PARK -> R.string.w1f_equipment_bar_park_title
    else -> R.string.programs_filter_home
}

@StringRes
private fun equipmentBodyRes(profile: String?): Int = when (profile) {
    null -> R.string.w3_onboarding_gym_body
    EquipmentProfiles.BAR_PARK -> R.string.w1f_equipment_bar_park_body
    else -> R.string.w3_onboarding_home_body
}

private fun equipmentIcon(profile: String?): ImageVector = when (profile) {
    null -> FitVietIcons.Barbell
    EquipmentProfiles.BAR_PARK -> FitVietIcons.PullUpBar
    else -> FitVietIcons.House
}

@StringRes
private fun OnboardingGoal.titleRes(): Int = when (this) {
    OnboardingGoal.BUILD_MUSCLE -> R.string.goal_muscle_gain_title
    OnboardingGoal.GAIN_WEIGHT -> R.string.w1f_goal_gain_weight_title
    OnboardingGoal.LOSE_FAT -> R.string.goal_fat_loss_title
    OnboardingGoal.STAY_HEALTHY -> R.string.onboarding_goal_maintain_pill
}

@StringRes
private fun OnboardingGoal.bodyRes(): Int = when (this) {
    OnboardingGoal.BUILD_MUSCLE -> R.string.w3_onboarding_goal_bulk_body
    OnboardingGoal.GAIN_WEIGHT -> R.string.w1f_goal_gain_weight_body
    OnboardingGoal.LOSE_FAT -> R.string.w3_onboarding_goal_cut_body
    OnboardingGoal.STAY_HEALTHY -> R.string.w3_onboarding_goal_maintain_body
}

private fun OnboardingGoal.icon(): ImageVector = when (this) {
    OnboardingGoal.BUILD_MUSCLE -> FitVietIcons.Muscle
    OnboardingGoal.GAIN_WEIGHT -> FitVietIcons.ScaleUp
    OnboardingGoal.LOSE_FAT -> FitVietIcons.Flame
    OnboardingGoal.STAY_HEALTHY -> FitVietIcons.Heart
}

@StringRes
private fun splitLabelRes(template: SplitTemplate): Int = when (template) {
    SplitTemplate.PPL -> R.string.split_ppl_title
    SplitTemplate.UPPER_LOWER -> R.string.split_upper_lower_title
    SplitTemplate.FULL_BODY -> R.string.split_fullbody_title
    SplitTemplate.BRO_SPLIT -> R.string.split_bro_title
    SplitTemplate.PHUL -> R.string.split_phul_title
    SplitTemplate.CUSTOM -> R.string.split_custom_title
}

/** Optional "Tên của bạn" field. Keeps the whole box (not just the text line) visible above the
 * keyboard while it animates in. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OnboardingNameField(value: String, onValueChange: (String) -> Unit, onDone: () -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    LaunchedEffect(focused, imeBottom, boxSize) {
        if (focused) {
            val clearance = with(density) { 24.dp.toPx() }
            requester.bringIntoView(Rect(0f, 0f, boxSize.width.toFloat(), boxSize.height + clearance))
        }
    }
    val label = stringResource(R.string.onboarding_name_placeholder)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(requester)
            .onSizeChanged { boxSize = it }
            .onFocusChanged { focused = it.hasFocus }
            .heightIn(min = 52.dp)
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.SurfaceInput)
            .border(1.5.dp, if (value.isNotBlank()) HrColors.BorderAccentDim else HrColors.BorderSoft, HrShapes.ButtonSmall)
            .padding(horizontal = 15.dp, vertical = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(text = label, style = HrType.bodyM, color = HrColors.TextFaint)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = HrType.bodyL.copy(color = HrColors.TextHi),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            cursorBrush = SolidColor(HrColors.Accent),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        )
    }
}
