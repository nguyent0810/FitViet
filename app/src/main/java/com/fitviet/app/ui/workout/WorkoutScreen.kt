package com.fitviet.app.ui.workout

import com.fitviet.app.ui.common.overlineCase
import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitviet.app.R
import com.fitviet.app.data.preferences.WorkoutPreferences
import com.fitviet.app.domain.PlateCalculator
import com.fitviet.app.domain.RowLabel
import com.fitviet.app.domain.SetRows
import com.fitviet.app.domain.WorkoutSessionSource
import com.fitviet.app.reminders.AlarmReminderScheduler
import com.fitviet.app.reminders.canPostRestNotifications
import com.fitviet.app.ui.common.HrLoading
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.HrMessageKind
import com.fitviet.app.ui.common.rememberReducedMotion
import com.fitviet.app.ui.common.rememberHrHaptics
import com.fitviet.app.ui.common.rememberHrSounds
import com.fitviet.app.ui.theme.Motion
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.formatMinutesSeconds
import com.fitviet.app.util.sessionLabelText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import com.fitviet.app.ui.common.TestTags
import androidx.compose.ui.platform.testTag

private const val LIVE_PR_VISIBLE_MILLIS = 2_600L

/** Which exercise picker is open: adding a new exercise, or swapping block [index]'s exercise. */
private sealed class PickerMode {
    data object Add : PickerMode()
    data class Replace(val index: Int) : PickerMode()
}

@Composable
fun WorkoutScreen(
    viewModel: WorkoutViewModel,
    onFinishToHome: () -> Unit,
    // Fires once when the no-arg entry point resolves to "no active plan".
    onNoPlan: () -> Unit,
    /** Bar weight for the plate calculator / warm-up ramp; null in previews. */
    workoutPreferences: WorkoutPreferences? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val messenger = LocalHrMessenger.current
    var showExitConfirm by remember { mutableStateOf(false) }
    var showExerciseList by remember { mutableStateOf(false) }
    var pickerMode by remember { mutableStateOf<PickerMode?>(null) }
    var plateWeight by remember { mutableStateOf<Double?>(null) }
    var editSetIndex by remember { mutableStateOf<Int?>(null) }
    var barKg by remember { mutableDoubleStateOf(workoutPreferences?.barWeightKg ?: PlateCalculator.DEFAULT_BAR_KG) }
    // W2-G — the user's own bars and plates, RPE on/off, and the set sheet behind a badge.
    var customBars by remember { mutableStateOf(workoutPreferences?.customBarsKg.orEmpty()) }
    var availablePlates by remember { mutableStateOf(workoutPreferences?.availablePlatesKg ?: PlateCalculator.STANDARD_PLATES_KG) }
    var rpeEnabled by remember { mutableStateOf(workoutPreferences?.rpeEnabled ?: false) }
    var openSetIndex by remember { mutableStateOf<Int?>(null) }

    val isInSession = !uiState.isLoading && uiState.phase.isInSession
    val isTerminalScreen = !uiState.isLoading &&
        (uiState.phase == WorkoutPhase.SessionFinished || uiState.phase is WorkoutPhase.NoSessionToday)

    BackHandler(enabled = isInSession) { showExitConfirm = true }
    BackHandler(enabled = isTerminalScreen) { onFinishToHome() }

    // Keep the screen on for the whole active session.
    val view = LocalView.current
    DisposableEffect(view, isInSession) {
        if (isInSession) {
            val wasKeepingScreenOn = view.keepScreenOn
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = wasKeepingScreenOn }
        } else {
            onDispose { }
        }
    }

    // P1-2 — re-check notification/exact-alarm access whenever the screen comes back (the user may
    // have just changed it in system settings), and buzz when a rest runs out on screen.
    val lifecycleOwner = LocalLifecycleOwner.current
    var accessCheck by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) accessCheck++ }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notificationsAllowed = remember(accessCheck) { canPostRestNotifications(context) }
    val exactAlarmsAllowed = remember(accessCheck) { AlarmReminderScheduler.canScheduleExact(context) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { accessCheck++ }
    var lastRestRemaining by remember { mutableIntStateOf(Int.MAX_VALUE) }
    LaunchedEffect(uiState.phase, uiState.restSecondsRemaining, uiState.supersetRestSecondsRemaining) {
        when (uiState.phase) {
            WorkoutPhase.StraightRest -> lastRestRemaining = uiState.restSecondsRemaining
            WorkoutPhase.SupersetRest -> lastRestRemaining = uiState.supersetRestSecondsRemaining
            else -> {
                if (lastRestRemaining <= 1 && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    vibrateRestOver(context)
                }
                lastRestRemaining = Int.MAX_VALUE
            }
        }
    }

    val restHint: @Composable () -> Unit = {
        RestBackgroundHint(
            notificationsAllowed = notificationsAllowed,
            exactAlarmsAllowed = exactAlarmsAllowed,
            onFixNotifications = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openNotificationSettings(context)
                }
            },
            onFixExactAlarms = { openExactAlarmSettings(context) },
        )
    }

    val actions = remember(viewModel) {
        PlayerActions(
            onOpenExerciseList = { showExerciseList = true },
            onAddExercise = {
                viewModel.ensureCatalog()
                pickerMode = PickerMode.Add
            },
            onReplaceExercise = { index ->
                viewModel.ensureCatalog()
                pickerMode = PickerMode.Replace(index)
            },
            onOpenPlates = { weight -> plateWeight = weight },
            onEditSet = { index -> editSetIndex = index },
            onOpenSet = { index -> openSetIndex = index },
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(HrColors.Bg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (uiState.isLoading) {
                HrLoading(modifier = Modifier.padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 16.dp))
                return@Column
            }

            if (uiState.phase.isInSession) {
                WorkoutHeader(uiState = uiState, onOpenList = { showExerciseList = true }, onExit = { showExitConfirm = true })
            }

            when (val phase = uiState.phase) {
                is WorkoutPhase.NoSessionToday -> NoSessionTodayContent(
                    reason = phase.reason,
                    templates = templates,
                    showBackdatedPicker = uiState.showBackdatedPicker,
                    onExit = onFinishToHome,
                    onStartFree = viewModel::startFreeSession,
                    onStartTemplate = viewModel::startFromTemplate,
                    onDeleteTemplate = viewModel::deleteTemplate,
                    onOpenBackdated = viewModel::openBackdatedPicker,
                    onDismissBackdated = viewModel::dismissBackdatedPicker,
                    onStartBackdated = viewModel::startBackdatedSession,
                )
                WorkoutPhase.AwaitingPlanGeneration -> {
                    HrLoading(modifier = Modifier.padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = 16.dp))
                    LaunchedEffect(Unit) { onNoPlan() }
                }
                WorkoutPhase.StraightLog, WorkoutPhase.StraightRest ->
                    SetTablePlayer(uiState = uiState, viewModel = viewModel, barKg = barKg, actions = actions, restHint = restHint, rpeEnabled = rpeEnabled)
                WorkoutPhase.SupersetWork, WorkoutPhase.SupersetRest ->
                    SupersetWorkContent(uiState = uiState, viewModel = viewModel, restHint = restHint)
                WorkoutPhase.SupersetBlockDone -> SupersetBlockDoneContent(uiState = uiState, viewModel = viewModel)
                WorkoutPhase.SessionFinished -> SessionFinishedContent(
                    uiState = uiState,
                    onBackToHome = onFinishToHome,
                    onSaveTemplate = { name ->
                        if (viewModel.saveAsTemplate(name)) {
                            messenger.show(R.string.wp_template_saved, name, kind = HrMessageKind.Success)
                        } else {
                            messenger.showError(R.string.wp_template_nothing_to_save)
                        }
                    },
                )
            }
        }

        // W1-E: the banner sits over the session header (title, timer, Thoát) instead of 64dp down,
        // where it covered the exercise name for its whole 2.6 s. The header is status, so hiding
        // it briefly costs nothing; taps still pass through (the banner is not clickable).
        LivePrBanner(
            pr = uiState.livePr,
            onShown = viewModel::consumeLivePr,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp, start = 16.dp, end = 16.dp),
        )
    }

    if (showExerciseList && uiState.phase.isInSession) {
        ExerciseListSheet(
            uiState = uiState,
            onJump = viewModel::jumpToBlock,
            onMove = viewModel::moveBlock,
            onRemove = viewModel::removeBlock,
            onLink = viewModel::linkSupersetWithNext,
            onUnlink = viewModel::unlinkSuperset,
            onAdd = {
                showExerciseList = false
                viewModel.ensureCatalog()
                pickerMode = PickerMode.Add
            },
            onDismiss = { showExerciseList = false },
        )
    }

    pickerMode?.let { mode ->
        val title = stringResource(if (mode is PickerMode.Replace) R.string.wp_replace_exercise else R.string.wp_add_exercise)
        val excluded = remember(uiState.blocks) { uiState.blocks.flatMap { it.exercises }.map { it.id }.toSet() }
        ExercisePickerSheet(
            title = title,
            catalog = catalog,
            excludeIds = excluded,
            onPick = { exercise ->
                when (mode) {
                    PickerMode.Add -> {
                        viewModel.addExercise(exercise)
                        messenger.show(R.string.wp_exercise_added, exercise.nameVi, kind = HrMessageKind.Success)
                    }
                    is PickerMode.Replace -> viewModel.replaceExercise(mode.index, exercise)
                }
                pickerMode = null
            },
            onDismiss = { pickerMode = null },
        )
    }

    plateWeight?.let { weight ->
        PlateCalculatorSheet(
            initialWeightKg = weight,
            barKg = barKg,
            customBars = customBars,
            plates = availablePlates,
            onBarChange = { kg ->
                barKg = kg
                workoutPreferences?.barWeightKg = kg
            },
            onCustomBarsChange = { bars ->
                customBars = bars
                workoutPreferences?.customBarsKg = bars
            },
            onPlatesChange = { selected ->
                availablePlates = selected
                workoutPreferences?.availablePlatesKg = selected
            },
            onUseWeight = viewModel::setEditableWeight,
            onDismiss = { plateWeight = null },
        )
    }

    editSetIndex?.let { index ->
        val set = uiState.loggedSetsThisExercise.getOrNull(index)
        if (set == null) {
            LaunchedEffect(index) { editSetIndex = null }
        } else {
            EditSetDialog(
                title = editTitle(rowLabelAt(uiState, index)),
                weightKg = set.weightKg,
                reps = set.reps,
                canUndo = index == uiState.loggedSetsThisExercise.lastIndex,
                onSave = { weight, reps -> viewModel.editLoggedSet(index, weight, reps) },
                onUndo = viewModel::undoLastSet,
                onDismiss = { editSetIndex = null },
            )
        }
    }

    openSetIndex?.let { index ->
        val block = uiState.currentStraight
        val row = block?.plannedSets?.getOrNull(index)
        if (block == null || row == null || !uiState.phase.isInSession) {
            LaunchedEffect(index) { openSetIndex = null }
        } else {
            val logged = uiState.loggedSetsThisExercise.getOrNull(index)
            val types = block.plannedSets.mapIndexed { i, planned -> uiState.loggedSetsThisExercise.getOrNull(i)?.type ?: planned.type }
            SetDetailsSheet(
                title = rowTitle(SetRows.labels(types)[index]),
                type = types[index],
                canBeDrop = SetRows.canBeDrop(types, index),
                isLogged = logged != null,
                rpeEnabled = rpeEnabled,
                rpe = logged?.rpe,
                note = logged?.note,
                onTypeChange = { type -> viewModel.setRowType(index, type) },
                onRpeEnabledChange = { enabled ->
                    rpeEnabled = enabled
                    workoutPreferences?.rpeEnabled = enabled
                    if (!enabled) viewModel.setEditableRpe(null)
                },
                onSaveDetails = { rpe, note -> viewModel.updateLoggedSetDetails(index, rpe, note) },
                onDismiss = { openSetIndex = null },
            )
        }
    }

    if (showExitConfirm) {
        ExitSessionDialog(
            hasLoggedSets = uiState.hasAnyLoggedSet,
            canResumeLater = uiState.sessionSource == WorkoutSessionSource.PLAN,
            onContinue = { showExitConfirm = false },
            onFinish = {
                showExitConfirm = false
                viewModel.finishSessionNow()
            },
            onLeave = {
                showExitConfirm = false
                onFinishToHome()
            },
            onDiscard = {
                showExitConfirm = false
                viewModel.discardSession()
                onFinishToHome()
            },
        )
    }
}

/** "Sửa set 2", "Sửa set khởi động 1", "Sửa drop set sau set 2". */
@Composable
private fun editTitle(label: RowLabel): String = when (label) {
    is RowLabel.Working -> stringResource(R.string.wp_edit_set_title, label.number)
    is RowLabel.Warmup -> stringResource(R.string.wp_edit_warmup_title, label.number)
    is RowLabel.Drop -> stringResource(R.string.w2g_edit_drop_title, label.parentNumber)
}

/** Row [index] of the current straight block as the table labels it (set 2, warm-up 1, drop…). */
private fun rowLabelAt(uiState: WorkoutUiState, index: Int): RowLabel {
    val block = uiState.currentStraight ?: return RowLabel.Working(index + 1)
    val logged = uiState.loggedSetsThisExercise
    val types = block.plannedSets.mapIndexed { i, row -> logged.getOrNull(i)?.type ?: row.type }
    return SetRows.labels(types).getOrNull(index) ?: RowLabel.Working(index + 1)
}

/**
 * Plan §4.1 top bar: session name and elapsed time (or the backdated date), "Bài 2/5 · 7/18 set",
 * a thin progress bar, the exercise-list button and "Thoát".
 */
@Composable
private fun WorkoutHeader(uiState: WorkoutUiState, onOpenList: () -> Unit, onExit: () -> Unit) {
    val reducedMotion = rememberReducedMotion()
    val total = uiState.totalSetRows
    val progress = if (total == 0) 0f else uiState.doneSetRows.toFloat() / total
    val animatedProgress by animateFloatAsState(
        progress,
        Motion.tweenOrSnap(Motion.Duration.Long2, Motion.Easing.EmphasizedDecelerate, reduced = reducedMotion),
        label = "sessionProgress",
    )
    val timeText = uiState.backdatedStartMillis?.let { start ->
        Instant.ofEpochMilli(start).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM · HH:mm"))
    } ?: formatMinutesSeconds(uiState.sessionElapsedSeconds)
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = HrDimens.ScreenPaddingHorizontal).padding(top = 10.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(HrShapes.CardSmall)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.wp_open_exercise_list), onClick = onOpenList)
                    .padding(vertical = 2.dp),
            ) {
                Text(
                    text = stringResource(R.string.wp_header_title, sessionLabelText(uiState.dayLabel), timeText),
                    style = HrType.labelL,
                    color = HrColors.TextHi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (uiState.blocks.isEmpty()) {
                        stringResource(R.string.wp_header_empty)
                    } else {
                        stringResource(R.string.wp_header_progress, (uiState.currentBlockIndex + 1).coerceAtMost(uiState.blocks.size), uiState.blocks.size, uiState.doneSetRows, total)
                    },
                    style = HrType.bodyXS,
                    color = HrColors.TextLow,
                    maxLines = 1,
                )
            }
            IconTapTarget(
                icon = FitVietIcons.List,
                description = stringResource(R.string.wp_open_exercise_list),
                onClick = onOpenList,
                modifier = Modifier.testTag(TestTags.WORKOUT_EXERCISE_LIST),
            )
            Box(
                modifier = Modifier
                    .heightIn(min = Dimens.MinTouchTarget)
                    .clip(HrShapes.CardSmall)
                    .background(HrColors.Surface)
                    .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.workout_exit_a11y), onClick = onExit)
                    .testTag(TestTags.WORKOUT_EXIT)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = stringResource(R.string.workout_exit), style = HrType.labelS, color = HrColors.TextLow)
            }
        }
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .height(4.dp)
                .clip(HrShapes.ButtonSmall)
                .background(HrColors.BarDim),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(4.dp)
                    .clip(HrShapes.ButtonSmall)
                    .background(HrColors.Accent),
            )
        }
    }
}

/** P1-1 — the quick, celebratory PR moment: a lime banner that pops in, buzzes, and leaves. */
@Composable
private fun LivePrBanner(pr: LivePr?, onShown: (Int) -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberHrHaptics()
    val sounds = rememberHrSounds()
    val reducedMotion = rememberReducedMotion()
    var shown by remember { mutableStateOf<LivePr?>(null) }
    LaunchedEffect(pr?.id) {
        if (pr != null) {
            shown = pr
            // W3-A — a record is the one in-session moment that earns the celebrate haptic and,
            // when the user turned sounds on (and the phone rings), the celebrate sound.
            haptics.perform(WorkoutFeedback.livePrHaptic)
            sounds.play(WorkoutFeedback.livePrSound)
            delay(LIVE_PR_VISIBLE_MILLIS)
            onShown(pr.id)
        }
    }
    AnimatedVisibility(
        visible = pr != null,
        modifier = modifier,
        enter = if (reducedMotion) {
            fadeIn(Motion.tweenOrSnap(Motion.Duration.Short4))
        } else {
            slideInVertically(Motion.offsetSpring(Motion.Springs.SpatialDefault)) { -it } +
                scaleIn(Motion.Springs.ExpressiveFast.spec(), initialScale = 0.8f) +
                fadeIn(Motion.Springs.EffectsDefault.spec())
        },
        exit = if (reducedMotion) {
            fadeOut(Motion.tweenOrSnap(Motion.Duration.Short4))
        } else {
            slideOutVertically(Motion.tweenOrSnap(Motion.Duration.Medium1, Motion.Easing.EmphasizedAccelerate)) { -it } +
                fadeOut(Motion.tweenOrSnap(Motion.Duration.Medium1))
        },
    ) {
        val current = shown ?: return@AnimatedVisibility
        Row(
            modifier = Modifier
                .clip(HrShapes.CardRegular)
                .background(HrColors.AccentFill)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Assertive },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(FitVietIcons.Trophy, contentDescription = null, tint = HrColors.OnAccent, modifier = Modifier.size(26.dp))
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(stringResource(R.string.wp_live_pr_title).overlineCase(), style = HrType.overline, color = HrColors.OnAccent)
                Text(
                    stringResource(R.string.wp_live_pr_body, current.exerciseName, formatSetWeight(current.weightKg)),
                    style = HrType.titleS,
                    color = HrColors.OnAccent,
                    // One line keeps the banner inside the header's height; TalkBack still reads it whole.
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
