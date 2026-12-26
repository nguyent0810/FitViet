package com.fitviet.app.ui.workout

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.CommunityPostType
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.repository.CommunityRepository
import com.fitviet.app.data.repository.ExerciseRepository
import com.fitviet.app.data.repository.MonthlyPlanRepository
import com.fitviet.app.data.repository.WorkoutRepository
import com.fitviet.app.data.repository.WorkoutTemplateDraftItem
import com.fitviet.app.data.repository.WorkoutTemplateSummary
import com.fitviet.app.domain.LiftedSet
import com.fitviet.app.domain.LoadCalculator
import com.fitviet.app.domain.MonthlyPlanProgress
import com.fitviet.app.domain.MonthlyPlanProgressSummary
import com.fitviet.app.domain.PersonalRecordCalculator
import com.fitviet.app.domain.PlateCalculator
import com.fitviet.app.domain.SessionPersonalRecord
import com.fitviet.app.domain.SetRows
import com.fitviet.app.domain.SetType
import com.fitviet.app.domain.TodayMonthlyPlanCard
import com.fitviet.app.domain.WarmupCalculator
import com.fitviet.app.domain.WorkoutSessionSource
import com.fitviet.app.reminders.NoOpRestTimerAlarm
import com.fitviet.app.reminders.RestTimerAlarm
import com.fitviet.app.ui.common.PR_BADGE_PREFIX
import com.fitviet.app.util.VietnameseText
import com.fitviet.app.workoutlive.NoOpWorkoutLiveSink
import com.fitviet.app.workoutlive.WorkoutLiveSink
import com.fitviet.app.workoutlive.WorkoutLiveStateMapper
import com.fitviet.app.workoutlive.WorkoutRestControls
import java.time.LocalDate
import kotlin.math.floor
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Not private: ProgramDayWorkoutPlanner.estimateDurationMinutes and
// MonthlyPlanDayCardEstimator/MonthlyPlanGenerator's time estimates need the same value the
// runtime rest timer actually uses so estimated session length matches what the app really runs.
const val DEFAULT_REST_SECONDS = 60
private const val SESSION_DAY_LABEL = "Thân trên"
private const val ACTION_DEBOUNCE_MILLIS = 350L
private const val REST_EXTENSION_MILLIS = 15_000L

// Sanity bounds for the injected per-session rest length (see WorkoutViewModel's
// `defaultRestSeconds`): a zero/negative value would flash the rest screen for a single frame, and
// an absurdly large one would strand the user on it.
private const val MIN_REST_SECONDS = 5
private const val MAX_REST_SECONDS = 600

// Upper bounds shared by the ± steppers and direct entry (WorkoutViewModel.setEditableWeight/
// setEditableReps) — three digits is the most the stepper's value slot and the entry dialog show.
private const val MAX_EDITABLE_WEIGHT_KG = SetValueLimits.MAX_WEIGHT_KG
private const val MAX_EDITABLE_REPS = SetValueLimits.MAX_REPS

/** Sets a newly added exercise starts with when it has no history (P1-1 "Thêm bài"). */
private const val ADDED_EXERCISE_DEFAULT_SETS = 3
private const val MAX_SETS_PER_EXERCISE = 20
private const val DEFAULT_BACKDATED_MINUTES = 60

/** What to insert as the session row once the first set is logged (P0-2). */
private data class PendingSessionStart(
    val dayLabel: String,
    val startedAtMillis: Long,
    val monthlyPlanDayId: Long?,
    val source: WorkoutSessionSource,
)

/** How the workout screen was opened (P1-3). */
enum class WorkoutLaunchMode {
    /** Today's plan session (or the "nothing today" hub). The bottom-nav FAB. */
    TODAY,

    /** Start an empty session right away. */
    FREE,

    /** Start from the template given in [WorkoutLaunch.templateId]. */
    TEMPLATE,

    /** Open the start hub with the "log a past workout" picker already showing. */
    BACKDATED,

    /** Open the start hub (free / template / past workout) without resolving today's plan. */
    HUB,
    ;

    companion object {
        fun fromRouteArg(value: String?): WorkoutLaunchMode = entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: TODAY
    }
}

data class WorkoutLaunch(val mode: WorkoutLaunchMode = WorkoutLaunchMode.TODAY, val templateId: Long? = null)

/** Session titles the ViewModel has to store without a Context (resolved by the caller). */
data class WorkoutLabels(
    val freeSession: String = "Buổi tập tự do",
    val backdatedSession: String = "Buổi tập đã qua",
)

/** A personal record set during the session (P1-1 live PR moment). [id] makes repeated PRs on the
 * same exercise distinct events. */
data class LivePr(val id: Int, val exerciseId: Long, val exerciseName: String, val weightKg: Double)

data class WorkoutUiState(
    val isLoading: Boolean = true,
    val dayLabel: String = SESSION_DAY_LABEL,
    val blocks: List<WorkoutBlockPlan> = emptyList(),
    val currentBlockIndex: Int = 0,
    val phase: WorkoutPhase = WorkoutPhase.AwaitingPlanGeneration,
    // Straight-block sub-state
    val currentSetIndex: Int = 0,
    val restSecondsRemaining: Int = 0,
    /** Length of the running rest including ±15 s adjustments — the rest ring's 100 %. */
    val restTotalSeconds: Int = 0,
    val editableWeightKg: Double = 0.0,
    val editableReps: Int = 0,
    /** P1-1 — every logged set of the session, by `exerciseOrder` (see [WorkoutBlockPlan.orders]). */
    val loggedSetsByOrder: Map<Int, List<LoggedSet>> = emptyMap(),
    /** Set only while [WorkoutPhase.StraightRest] is the *inter-exercise* rest between the block
     * just finished and this index's block. Ending that rest hands off to the new block. */
    val pendingNextBlockIndex: Int? = null,
    // Superset sub-state
    val supersetRound: Int = 1,
    val supersetSub: Int = 0,
    val supersetRestSecondsRemaining: Int = 0,
    /** W2-G — the RPE picked for the set about to be logged (null: none). Cleared after each set. */
    val editableRpe: Double? = null,
    // Session-level
    val sessionSource: WorkoutSessionSource = WorkoutSessionSource.PLAN,
    /** Wall-clock start of a backdated session (P1-3), null otherwise. */
    val backdatedStartMillis: Long? = null,
    /** P1-1 "Lần trước": the previous session's sets per exercise id. */
    val previousSets: Map<Long, List<PlannedSet>> = emptyMap(),
    val notes: String = "",
    /** The latest live PR, shown briefly by the player then cleared via [WorkoutViewModel.consumeLivePr]. */
    val livePr: LivePr? = null,
    /** Every exercise's best new PR this session, for the finished summary. */
    val sessionPrs: List<LivePr> = emptyList(),
    /** P1-3 — opens the "log a past workout" picker on the start hub. */
    val showBackdatedPicker: Boolean = false,
    /** P1-3 — name of the template this finished session was saved as. */
    val savedTemplateName: String? = null,
    val sessionRestSeconds: Int = DEFAULT_REST_SECONDS,
    val sessionElapsedSeconds: Int = 0,
    val sessionTotalVolumeKg: Double = 0.0,
    val sessionTotalSets: Int = 0,
    val sessionStreakDays: Int = 0,
    val sessionPrBadgeText: String? = null,
    val sessionNumberInPlan: Int? = null,
    val sessionTotalInPlan: Int? = null,
    val sessionShared: Boolean = false,
    val isShareComposerOpen: Boolean = false,
    val shareComposerText: String = "",
    val shareComposerCategory: Int = CommunityPostType.PROGRESS,
) {
    val currentBlock: WorkoutBlockPlan? get() = blocks.getOrNull(currentBlockIndex)

    val currentStraight: StraightBlockPlan? get() = (currentBlock as? WorkoutBlockPlan.Straight)?.plan

    /** Logged sets of the current straight block (empty for a superset or no block). */
    val loggedSetsThisExercise: List<LoggedSet>
        get() = currentStraight?.let { loggedFor(it.exerciseOrder) }.orEmpty()

    val isBackdated: Boolean get() = sessionSource == WorkoutSessionSource.BACKDATED

    fun loggedFor(order: Int): List<LoggedSet> = loggedSetsByOrder[order].orEmpty()

    fun isBlockDone(block: WorkoutBlockPlan): Boolean = when (block) {
        is WorkoutBlockPlan.Straight -> loggedFor(block.plan.exerciseOrder).size >= block.plan.plannedSets.size
        is WorkoutBlockPlan.Superset -> loggedFor(block.plan.orderB).size >= block.plan.totalRounds
    }

    fun hasLoggedSets(block: WorkoutBlockPlan): Boolean = block.orders.any { loggedFor(it).isNotEmpty() }

    /** All set rows of the session (warm-ups included) and how many are done — the header's
     * "5/14 set" progress. */
    val totalSetRows: Int
        get() = blocks.sumOf { block ->
            when (block) {
                is WorkoutBlockPlan.Straight -> block.plan.plannedSets.size
                is WorkoutBlockPlan.Superset -> block.plan.totalRounds * 2
            }
        }

    val doneSetRows: Int get() = loggedSetsByOrder.values.sumOf { it.size }

    val hasAnyLoggedSet: Boolean get() = loggedSetsByOrder.values.any { it.isNotEmpty() }

    /** True while the current straight block still has a set to do. */
    val currentBlockHasPendingSet: Boolean
        get() = currentStraight?.let { currentSetIndex < it.plannedSets.size } ?: false
}

class WorkoutViewModel(
    private val exerciseRepository: ExerciseRepository,
    private val workoutRepository: WorkoutRepository,
    private val communityRepository: CommunityRepository,
    private val monthlyPlanRepository: MonthlyPlanRepository,
    private val databaseReady: Deferred<Unit>,
    // Set when entered from a monthly-plan day (the Today card, a regenerate/preview flow). Null
    // for the free-standing entry points (bottom-nav FAB, the no-arg "resolve today" path).
    private val monthlyPlanDayId: Long? = null,
    // Injectable so tests can supply a controllable fake — android.os.SystemClock isn't usable in
    // plain JVM unit tests. Single source of truth for the debounce, the rest countdown and the
    // session's elapsed time (elapsedRealtime keeps counting while the device sleeps).
    private val elapsedRealtimeMillis: () -> Long = SystemClock::elapsedRealtime,
    // The user's preferred rest length. Read once per session start.
    private val defaultRestSeconds: suspend () -> Int = { DEFAULT_REST_SECONDS },
    // The user's "Kiểu set" setting, also read once per session start.
    private val useAscendingSets: suspend () -> Boolean = { false },
    // Wall clock for the session row's timestamps and the resume staleness check (P0-1/P0-2).
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
    /** P1-2 — background "rest is over" alarm. */
    private val restTimerAlarm: RestTimerAlarm = NoOpRestTimerAlarm,
    /** P1-3 — how the screen was opened. */
    private val launch: WorkoutLaunch = WorkoutLaunch(),
    private val labels: WorkoutLabels = WorkoutLabels(),
    /** W1-B — the ongoing "buổi tập đang diễn ra" notification. */
    private val liveSink: WorkoutLiveSink = NoOpWorkoutLiveSink,
) : ViewModel() {
    private val _uiState = MutableStateFlow(WorkoutUiState())
    val uiState: StateFlow<WorkoutUiState> = _uiState.asStateFlow()

    /** P1-3 — saved templates for the start hub. */
    val templates: StateFlow<List<WorkoutTemplateSummary>> =
        workoutRepository.observeTemplates().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The whole exercise library for the "Thêm bài" picker, loaded on first use. */
    private val _catalog = MutableStateFlow<List<ExerciseEntity>>(emptyList())
    val catalog: StateFlow<List<ExerciseEntity>> = _catalog.asStateFlow()

    /** The running session's row id. P0-2: the row is created lazily, by the first [persistSet]
     * (or by [finishSession] if nothing was logged). A resumed session (P0-1) starts with an
     * already-completed deferred of its existing id. */
    private var sessionIdDeferred: Deferred<Long>? = null
    /** The session id once known, for queries that must leave the running session out. */
    private var knownSessionId: Long? = null
    private var pendingSessionStart: PendingSessionStart? = null
    /** The monthly-plan day the RUNNING session was actually started for (null for free/backdated). */
    private var activeSessionDayId: Long? = null
    private var sessionRestSeconds: Int = DEFAULT_REST_SECONDS
    /** W1-B — the two clock anchors the live notification needs that aren't in [WorkoutUiState]:
     * (rest deadline, session start), mirrored by the setters below. */
    private val liveClock = MutableStateFlow(0L to 0L)
    /** [elapsedRealtimeMillis] timestamp the running rest ends at. */
    private var restDeadlineMillis = 0L
        set(value) {
            field = value
            liveClock.update { it.copy(first = value) }
        }
    /** [elapsedRealtimeMillis] timestamp the running session started at. */
    private var sessionStartedAtMillis = 0L
        set(value) {
            field = value
            liveClock.update { it.copy(second = value) }
        }
    /** A backdated session's duration: its elapsed time doesn't come from the clock. */
    private var fixedElapsedSeconds: Int? = null
    private var restJob: Job? = null
    private var elapsedJob: Job? = null
    private var sessionInitJob: Job? = null
    private var sessionFinishJob: Job? = null
    /** Set writes are launched off the UI action path; session completion must not overtake one
     * still suspended in Room, and an edit/undo must not overtake the insert it rewrites. */
    private val pendingSetLogJobs = mutableListOf<Job>()
    private var lastActionAtMillis = 0L
    /** See [resetWorkout]. Only set by [resolveTodaySessionAndStart]. */
    private var resolvedTodayDayId: Long? = null
    /** Latched the instant a set is decided to be the session's last (see [completeCurrentSet]), so
     * a second tap before [finishSession]'s awaits resolve can't log it twice. */
    private var finishInFlight = false
    /** Heaviest working set logged before this session, per exercise id (live PR detection). */
    private val priorBestKg = mutableMapOf<Long, Double?>()
    private var livePrCounter = 0
    private var nextExerciseOrder = 0

    /** W1-B — what the notification's "+15 giây" / "Bỏ qua" do: the same as the rest screen's buttons. */
    private val liveRestControls = object : WorkoutRestControls {
        override fun addRestTime() = when (_uiState.value.phase) {
            WorkoutPhase.StraightRest -> addRest()
            WorkoutPhase.SupersetRest -> addSupersetRest()
            else -> Unit
        }

        override fun skipRest() = when (_uiState.value.phase) {
            WorkoutPhase.StraightRest -> this@WorkoutViewModel.skipRest()
            WorkoutPhase.SupersetRest -> skipSupersetRest()
            else -> Unit
        }
    }

    init {
        loadInitialSession()
        publishLiveState()
    }

    /** W1-B — mirrors the session to [liveSink] whenever something it shows changes (not every
     * tick: the mapped state has no ticking fields). Outside a session it clears the notification,
     * which also drops one left behind by a process that was killed. */
    private fun publishLiveState() {
        liveSink.attachControls(this, liveRestControls)
        viewModelScope.launch {
            combine(_uiState, liveClock) { state, (restDeadline, sessionStart) ->
                WorkoutLiveStateMapper.map(state, restDeadline, sessionStart)
            }
                .distinctUntilChanged()
                .collect { live -> if (live != null) liveSink.publish(live) else liveSink.clear() }
        }
    }

    private fun loadInitialSession() {
        when (launch.mode) {
            WorkoutLaunchMode.FREE -> startFreeSession()
            WorkoutLaunchMode.TEMPLATE -> launch.templateId?.let(::startFromTemplate) ?: showHub()
            WorkoutLaunchMode.BACKDATED -> showHub(openBackdatedPicker = true)
            WorkoutLaunchMode.HUB -> showHub()
            WorkoutLaunchMode.TODAY -> if (monthlyPlanDayId != null) {
                startMonthlyPlanDaySession(monthlyPlanDayId)
            } else {
                resolveTodaySessionAndStart()
            }
        }
    }

    private fun showHub(openBackdatedPicker: Boolean = false) {
        _uiState.value = WorkoutUiState(
            isLoading = false,
            phase = WorkoutPhase.NoSessionToday(NoSessionReason.CHOOSE),
            showBackdatedPicker = openBackdatedPicker,
        )
    }

    private fun startMonthlyPlanDaySession(monthlyPlanDayId: Long, allowRestart: Boolean = false) {
        sessionInitJob?.cancel()
        sessionInitJob = viewModelScope.launch {
            databaseReady.await()
            runMonthlyPlanDaySession(monthlyPlanDayId, allowRestart)
        }
    }

    /** Resolves [monthlyPlanDayId] and starts (or P0-1 resumes) its session. [allowRestart] is true
     * only for [resetWorkout]'s explicit redo. */
    private suspend fun runMonthlyPlanDaySession(monthlyPlanDayId: Long, allowRestart: Boolean = false) {
        if (!allowRestart && monthlyPlanRepository.observeIsDayCompleted(monthlyPlanDayId).first()) {
            _uiState.value = WorkoutUiState(isLoading = false, phase = WorkoutPhase.NoSessionToday(NoSessionReason.ALREADY_COMPLETED))
            return
        }
        val resolved = MonthlyPlanDayWorkoutPlanner.resolveDay(monthlyPlanDayId, monthlyPlanRepository, exerciseRepository, workoutRepository)
        val planned = resolved?.let { ProgramDayWorkoutPlanner.buildBlocks(it.items, useAscendingSets()) }.orEmpty()
        if (resolved == null || planned.isEmpty()) {
            _uiState.value = WorkoutUiState(isLoading = false, phase = WorkoutPhase.NoSessionToday(NoSessionReason.UNAVAILABLE))
            return
        }
        var blocks = assignOrders(planned)
        sessionRestSeconds = defaultRestSeconds().coerceIn(MIN_REST_SECONDS, MAX_REST_SECONDS)
        activeSessionDayId = monthlyPlanDayId
        fixedElapsedSeconds = null
        val nowMillis = currentTimeMillis()
        // P0-1 — reopening a day whose session was interrupted continues that session. "Làm lại"
        // (allowRestart) is an explicit fresh start, so it never resumes.
        val open = if (allowRestart) null else workoutRepository.findOpenSession(monthlyPlanDayId, nowMillis)
        if (open != null) {
            blocks = withLoggedExercises(blocks, open.sets)
            val base = WorkoutUiState(
                blocks = blocks,
                isLoading = false,
                dayLabel = resolved.titleVi,
                sessionRestSeconds = sessionRestSeconds,
                sessionSource = WorkoutSessionSource.PLAN,
            )
            sessionIdDeferred = CompletableDeferred(open.sessionId)
            knownSessionId = open.sessionId
            pendingSessionStart = null
            val resumed = resumedState(base, open.sets)
            startElapsedTicker(alreadyElapsedMillis = (nowMillis - open.startedAtMillis).coerceAtLeast(0L))
            loadExerciseContext(blocks.flatMap { it.exercises }.map { it.id })
            if (resumed != null) {
                _uiState.value = resumed
            } else {
                // Every planned set was already logged; only the completion write was lost.
                _uiState.value = positionAt(withLogged(base, open.sets), blocks.lastIndex)
                finishInFlight = true
                finishSession()
            }
            return
        }
        beginSession(
            blocks = blocks,
            dayLabel = resolved.titleVi,
            source = WorkoutSessionSource.PLAN,
            startedAtMillis = nowMillis,
            monthlyPlanDayId = monthlyPlanDayId,
        )
    }

    /** Common start for every fresh session (plan, free, template, backdated). */
    private fun beginSession(
        blocks: List<WorkoutBlockPlan>,
        dayLabel: String,
        source: WorkoutSessionSource,
        startedAtMillis: Long,
        monthlyPlanDayId: Long?,
        backdatedDurationMinutes: Int? = null,
    ) {
        sessionIdDeferred = null
        knownSessionId = null
        pendingSessionStart = PendingSessionStart(dayLabel, startedAtMillis, monthlyPlanDayId, source)
        val base = WorkoutUiState(
            blocks = blocks,
            isLoading = false,
            dayLabel = dayLabel,
            sessionRestSeconds = sessionRestSeconds,
            sessionSource = source,
            backdatedStartMillis = startedAtMillis.takeIf { source == WorkoutSessionSource.BACKDATED },
        )
        _uiState.value = if (blocks.isEmpty()) {
            base.copy(phase = WorkoutPhase.StraightLog)
        } else {
            resetForBlock(base, 0, blocks.first())
        }
        if (backdatedDurationMinutes != null) {
            elapsedJob?.cancel()
            fixedElapsedSeconds = backdatedDurationMinutes * 60
            _uiState.update { it.copy(sessionElapsedSeconds = backdatedDurationMinutes * 60) }
        } else {
            fixedElapsedSeconds = null
            startElapsedTicker()
        }
        loadExerciseContext(blocks.flatMap { it.exercises }.map { it.id })
    }

    // ---- P1-3: free, template and backdated sessions ----

    /** "Buổi tập trống" — an empty session; exercises are added as the user goes. */
    fun startFreeSession() {
        sessionInitJob?.cancel()
        sessionInitJob = viewModelScope.launch {
            databaseReady.await()
            prepareFreshSession()
            beginSession(emptyList(), labels.freeSession, WorkoutSessionSource.FREE, currentTimeMillis(), monthlyPlanDayId = null)
        }
    }

    /** Starts a session from a saved template (source FREE: it isn't a plan day). */
    fun startFromTemplate(templateId: Long) {
        sessionInitJob?.cancel()
        sessionInitJob = viewModelScope.launch {
            databaseReady.await()
            val template = workoutRepository.getTemplate(templateId)
            if (template == null || template.items.isEmpty()) {
                showHub()
                return@launch
            }
            prepareFreshSession()
            val items = template.items.map { item ->
                val reps = ProgramDayWorkoutPlanner.midpointReps(item.targetRepsMin, item.targetRepsMax)
                ProgramDayWorkoutItem(
                    exercise = item.exercise,
                    targetSets = item.targetSets,
                    targetRepsMin = item.targetRepsMin,
                    targetRepsMax = item.targetRepsMax,
                    recommendedWeightKg = item.targetWeightKg
                        ?: workoutRepository.getRecommendedWeight(item.exercise.id, reps)
                        ?: ProgramDayWorkoutPlanner.defaultWeightKg(item.exercise),
                    supersetGroup = item.supersetGroup,
                )
            }
            val blocks = assignOrders(ProgramDayWorkoutPlanner.buildBlocks(items, useAscendingSets()))
            workoutRepository.markTemplateUsed(templateId, currentTimeMillis())
            beginSession(blocks, template.name, WorkoutSessionSource.FREE, currentTimeMillis(), monthlyPlanDayId = null)
        }
    }

    /** "Thêm buổi đã qua" — logs a workout that happened at [startedAtMillis] (wall clock) and
     * lasted [durationMinutes]. No rest timer; the session's timestamps are the chosen ones, so
     * streak, PRs and the calendar put it on the right day. */
    fun startBackdatedSession(startedAtMillis: Long, durationMinutes: Int = DEFAULT_BACKDATED_MINUTES) {
        val now = currentTimeMillis()
        val start = startedAtMillis.coerceAtMost(now)
        val minutes = durationMinutes.coerceIn(1, 24 * 60)
        sessionInitJob?.cancel()
        sessionInitJob = viewModelScope.launch {
            databaseReady.await()
            prepareFreshSession()
            beginSession(
                blocks = emptyList(),
                dayLabel = labels.backdatedSession,
                source = WorkoutSessionSource.BACKDATED,
                startedAtMillis = start,
                monthlyPlanDayId = null,
                backdatedDurationMinutes = minutes,
            )
        }
    }

    fun openBackdatedPicker() = _uiState.update { it.copy(showBackdatedPicker = true) }
    fun dismissBackdatedPicker() = _uiState.update { it.copy(showBackdatedPicker = false) }

    fun deleteTemplate(templateId: Long) {
        viewModelScope.launch { workoutRepository.deleteTemplate(templateId, currentTimeMillis()) }
    }

    private suspend fun prepareFreshSession() {
        cancelRest()
        finishInFlight = false
        activeSessionDayId = null
        priorBestKg.clear()
        nextExerciseOrder = 0
        sessionRestSeconds = defaultRestSeconds().coerceIn(MIN_REST_SECONDS, MAX_REST_SECONDS)
    }

    /** P0-1 — [base] moved to where a session that already logged [sets] left off: the first
     * block with sets still to do, at its next set. Null when every block is done. */
    private fun resumedState(base: WorkoutUiState, sets: List<LoggedSet>): WorkoutUiState? {
        val state = withLogged(base, sets)
        val index = state.blocks.indices.firstOrNull { !state.isBlockDone(state.blocks[it]) } ?: return null
        return positionAt(state, index)
    }

    /** [base] with [sets] as its logged sets and totals, and each straight block's rows reconciled
     * with what was logged (warm-ups put back in front, extra sets appended). */
    private fun withLogged(base: WorkoutUiState, sets: List<LoggedSet>): WorkoutUiState {
        val byOrder = sets.groupBy { it.exerciseOrder }.mapValues { (_, list) -> list.sortedBy { it.setIndex } }
        val blocks = base.blocks.map { block ->
            if (block !is WorkoutBlockPlan.Straight) return@map block
            val done = byOrder[block.plan.exerciseOrder].orEmpty()
            WorkoutBlockPlan.Straight(reconcileRows(block.plan, done))
        }
        return base.copy(
            blocks = blocks,
            loggedSetsByOrder = byOrder,
            sessionTotalVolumeKg = sets.sumOf { it.volumeKg },
            sessionTotalSets = sets.count { it.type.countsTowardVolume },
        )
    }

    private fun reconcileRows(plan: StraightBlockPlan, done: List<LoggedSet>): StraightBlockPlan {
        if (done.isEmpty()) return plan
        val doneWarmups = done.count { it.isWarmup }
        var rows = plan.plannedSets
        if (doneWarmups > 0 && !plan.hasWarmups) {
            rows = done.filter { it.isWarmup }.map { PlannedSet(it.weightKg, it.reps, true) } + rows
        }
        // W2-G — a drop set is inserted mid-table while training; plans never have one, so put each
        // logged drop back where it was logged instead of letting it shift the planned rows.
        if (done.any { it.type == SetType.DROP }) {
            val withDrops = rows.toMutableList()
            done.forEachIndexed { index, set ->
                if (set.type == SetType.DROP && withDrops.getOrNull(index)?.type != SetType.DROP) {
                    withDrops.add(index.coerceAtMost(withDrops.size), set.asPlanned())
                }
            }
            rows = withDrops
        }
        if (done.size > rows.size) {
            rows = rows + done.drop(rows.size).map { it.asPlanned() }
        }
        // What was logged decides each done row's kind (a set marked "tới ngưỡng" stays so).
        rows = rows.mapIndexed { index, row -> done.getOrNull(index)?.let { row.copy(type = it.type) } ?: row }
        return plan.copy(plannedSets = rows)
    }

    /** Puts the plan blocks next to whatever the resumed session logged that the plan doesn't know:
     * exercises added mid-workout become their own blocks again, swapped exercises are swapped back. */
    private suspend fun withLoggedExercises(blocks: List<WorkoutBlockPlan>, sets: List<LoggedSet>): List<WorkoutBlockPlan> {
        val byOrder = sets.groupBy { it.exerciseOrder }
        val swapped = blocks.map { block ->
            if (block !is WorkoutBlockPlan.Straight) return@map block
            val loggedExerciseId = byOrder[block.plan.exerciseOrder]?.firstOrNull()?.exerciseId
            if (loggedExerciseId == null || loggedExerciseId == block.plan.exercise.id) return@map block
            val exercise = exerciseRepository.getById(loggedExerciseId) ?: return@map block
            WorkoutBlockPlan.Straight(block.plan.copy(exercise = exercise, isAscending = false))
        }
        val known = swapped.flatMap { it.orders }.toSet()
        val extra = byOrder.keys.filter { it !in known }.sorted().mapNotNull { order ->
            val logged = byOrder.getValue(order).sortedBy { it.setIndex }
            val exercise = exerciseRepository.getById(logged.first().exerciseId) ?: return@mapNotNull null
            WorkoutBlockPlan.Straight(
                StraightBlockPlan(
                    exercise = exercise,
                    plannedSets = logged.map { it.asPlanned() },
                    exerciseOrder = order,
                ),
            )
        }
        nextExerciseOrder = (known + byOrder.keys).maxOrNull()?.plus(1) ?: 0
        return swapped + extra
    }

    /** Gives every planned block stable `exerciseOrder`s, in plan order. */
    private fun assignOrders(blocks: List<WorkoutBlockPlan>): List<WorkoutBlockPlan> {
        var order = 0
        return blocks.map { block ->
            when (block) {
                is WorkoutBlockPlan.Straight -> WorkoutBlockPlan.Straight(block.plan.copy(exerciseOrder = order++))
                is WorkoutBlockPlan.Superset -> WorkoutBlockPlan.Superset(block.plan.copy(orderA = order++, orderB = order++))
            }
        }.also { nextExerciseOrder = order }
    }

    /** [state] positioned on block [index]: its next undone set (or past the end when it's done),
     * replaying the per-set rules [completeCurrentSet] applies (ascending re-plan, weight
     * carry-over), so the set suggests exactly what it would have without an interruption/jump. */
    private fun positionAt(state: WorkoutUiState, index: Int): WorkoutUiState {
        val block = state.blocks.getOrNull(index) ?: return state.copy(phase = WorkoutPhase.StraightLog, pendingNextBlockIndex = null)
        return when (block) {
            is WorkoutBlockPlan.Straight -> positionStraight(state, index, block.plan)
            is WorkoutBlockPlan.Superset -> {
                val doneA = state.loggedFor(block.plan.orderA).size
                val doneB = state.loggedFor(block.plan.orderB).size
                if (doneB >= block.plan.totalRounds) {
                    resetForBlock(state, index, block).copy(
                        phase = WorkoutPhase.SupersetBlockDone,
                        supersetRound = block.plan.totalRounds + 1,
                    )
                } else {
                    val onB = doneA > doneB
                    val planned = if (onB) block.plan.plannedB else block.plan.plannedA
                    resetForBlock(state, index, block).copy(
                        supersetRound = doneB + 1,
                        supersetSub = if (onB) 1 else 0,
                        editableWeightKg = planned.weightKg,
                        editableReps = planned.reps,
                    )
                }
            }
        }
    }

    private fun positionStraight(state: WorkoutUiState, index: Int, block: StraightBlockPlan): WorkoutUiState {
        val done = state.loggedFor(block.exerciseOrder)
        var plan = block
        var weightKg = block.plannedSets.firstOrNull()?.weightKg ?: 0.0
        var reps = block.plannedSets.firstOrNull()?.reps ?: 1
        done.forEachIndexed { setIndex, set ->
            if (setIndex > plan.plannedSets.lastIndex) return@forEachIndexed
            val plannedSets = plannedSetsAfter(plan, setIndex, set.asPlanned())
            plan = plan.copy(plannedSets = plannedSets)
            val next = plannedSets.getOrNull(setIndex + 1)
            if (next == null) {
                weightKg = set.weightKg
                reps = set.reps
            } else {
                weightKg = if (next.weightKg == plannedSets[setIndex].weightKg) set.weightKg else next.weightKg.coerceAtMost(MAX_EDITABLE_WEIGHT_KG)
                reps = next.reps
            }
        }
        val replanned = WorkoutBlockPlan.Straight(plan)
        return resetForBlock(state, index, replanned).copy(
            blocks = state.blocks.mapIndexed { i, existing -> if (i == index) replanned else existing },
            currentSetIndex = done.size,
            editableWeightKg = weightKg,
            editableReps = reps,
        )
    }

    /** The no-arg entry point. Reuses [MonthlyPlanRepository.observeTodaySession], the same
     * resolution Dashboard's Today card uses. */
    private fun resolveTodaySessionAndStart() {
        sessionInitJob?.cancel()
        sessionInitJob = viewModelScope.launch {
            databaseReady.await()
            when (val card = monthlyPlanRepository.observeTodaySession(LocalDate.now()).first()) {
                is TodayMonthlyPlanCard.Training -> {
                    resolvedTodayDayId = card.dayId
                    runMonthlyPlanDaySession(card.dayId)
                }
                TodayMonthlyPlanCard.RestDay ->
                    _uiState.value = WorkoutUiState(isLoading = false, phase = WorkoutPhase.NoSessionToday(NoSessionReason.REST_DAY))
                is TodayMonthlyPlanCard.Unavailable ->
                    _uiState.value = WorkoutUiState(isLoading = false, phase = WorkoutPhase.NoSessionToday(NoSessionReason.UNAVAILABLE))
                is TodayMonthlyPlanCard.Completed -> {
                    resolvedTodayDayId = card.dayId
                    _uiState.value = WorkoutUiState(isLoading = false, phase = WorkoutPhase.NoSessionToday(NoSessionReason.ALREADY_COMPLETED))
                }
                TodayMonthlyPlanCard.PlanFinished ->
                    _uiState.value = WorkoutUiState(isLoading = false, phase = WorkoutPhase.NoSessionToday(NoSessionReason.PLAN_FINISHED))
                TodayMonthlyPlanCard.NoPlan ->
                    _uiState.value = WorkoutUiState(isLoading = false, phase = WorkoutPhase.AwaitingPlanGeneration)
            }
        }
    }

    /**
     * Every state-mutating tap that can be double-fired (set/round completion, rest skip, block
     * advance, reset) runs through this.
     */
    private inline fun debounced(action: () -> Unit) {
        val now = elapsedRealtimeMillis()
        if (now - lastActionAtMillis < ACTION_DEBOUNCE_MILLIS) return
        lastActionAtMillis = now
        action()
    }

    /** Restarts the same plan day from scratch ("Làm lại"). Dormant: no screen calls it today, but
     * it stays correct and tested for whenever a redo affordance gets a home. */
    fun resetWorkout() = debounced {
        cancelRest()
        elapsedJob?.cancel()
        sessionInitJob?.cancel()
        sessionFinishJob?.cancel()
        finishInFlight = false
        // The session being replaced is closed as ended early (a no-op if it already finished).
        sessionIdDeferred?.let { previous -> viewModelScope.launch { workoutRepository.endSessionEarly(previous.await()) } }
        sessionIdDeferred = null
        knownSessionId = null
        pendingSessionStart = null
        _uiState.value = WorkoutUiState()
        if (monthlyPlanDayId != null) {
            startMonthlyPlanDaySession(monthlyPlanDayId, allowRestart = true)
        } else {
            val dayId = resolvedTodayDayId
            if (dayId != null) startMonthlyPlanDaySession(dayId, allowRestart = true) else resolveTodaySessionAndStart()
        }
    }

    // ---- Straight block ----

    /**
     * Logs the current set with the editable values. The last set of a block rests and then hands
     * off to the next unfinished block; when nothing is left anywhere a plan session finishes, while
     * a free/backdated one stays open for more exercises. Also allowed during the rest that follows
     * a set of the same exercise (doing the next set early ends that rest).
     */
    fun completeCurrentSet() = debounced {
        val state = _uiState.value
        if (finishInFlight) return@debounced
        val restingOnSameBlock = state.phase == WorkoutPhase.StraightRest && state.pendingNextBlockIndex == null
        if (state.phase != WorkoutPhase.StraightLog && !restingOnSameBlock) return@debounced
        val block = state.currentStraight ?: return@debounced
        val planned = block.plannedSets.getOrNull(state.currentSetIndex) ?: return@debounced
        if (restingOnSameBlock) cancelRest()
        val logged = LoggedSet(
            exerciseId = block.exercise.id,
            exerciseOrder = block.exerciseOrder,
            setIndex = state.currentSetIndex,
            weightKg = state.editableWeightKg,
            reps = state.editableReps,
            type = planned.type,
            rpe = state.editableRpe,
        )
        persistSet(logged)
        _uiState.update { it.copy(editableRpe = null) }
        if (logged.type.countsTowardRecords) checkLivePr(block.exercise, logged.weightKg)

        if (state.currentSetIndex >= block.plannedSets.lastIndex) {
            val after = _uiState.value
            val nextIndex = nextUnfinishedIndex(after, state.currentBlockIndex)
            when {
                nextIndex == null && after.sessionSource == WorkoutSessionSource.PLAN -> {
                    finishInFlight = true
                    _uiState.update { it.copy(currentSetIndex = block.plannedSets.size) }
                    finishSession()
                }
                nextIndex == null -> {
                    // Free/backdated: everything planned is done, but the user may add more.
                    _uiState.update { it.copy(currentSetIndex = block.plannedSets.size) }
                    if (!after.isBackdated) startRest(pendingNextBlockIndex = null)
                }
                after.isBackdated -> _uiState.value = positionAt(_uiState.value.copy(currentSetIndex = block.plannedSets.size), nextIndex)
                else -> {
                    _uiState.update { it.copy(currentSetIndex = block.plannedSets.size) }
                    startRest(pendingNextBlockIndex = nextIndex)
                }
            }
        } else {
            val nextIndex = state.currentSetIndex + 1
            val plannedSets = plannedSetsAfter(block, state.currentSetIndex, logged.asPlanned())
            val nextPlanned = plannedSets[nextIndex]
            // The weight actually lifted carries over, so someone training heavier (or lighter) than
            // the plan sets it once per exercise, not once per set. A plan that itself changes the
            // weight between these two sets (ascending, warm-up ramp) still wins, and a drop set
            // (lighter on purpose) neither carries its weight nor receives one.
            val plannedWeight = plannedSets[state.currentSetIndex].weightKg
            val planKeepsWeight = nextPlanned.weightKg == plannedWeight &&
                logged.type != SetType.DROP && nextPlanned.type != SetType.DROP
            // Show the carried weight on the rows still to do, not the plan's old number.
            val shownSets = if (planKeepsWeight && logged.type.countsTowardRecords && logged.weightKg != plannedWeight) {
                plannedSets.mapIndexed { i, set ->
                    if (i > state.currentSetIndex && set.type.countsTowardRecords && set.weightKg == plannedWeight) set.copy(weightKg = logged.weightKg) else set
                }
            } else {
                plannedSets
            }
            _uiState.update {
                it.copy(
                    currentSetIndex = nextIndex,
                    blocks = it.blocks.mapIndexed { index, existing ->
                        if (index == state.currentBlockIndex) WorkoutBlockPlan.Straight(block.copy(plannedSets = shownSets)) else existing
                    },
                    editableWeightKg = if (planKeepsWeight) state.editableWeightKg else nextPlanned.weightKg.coerceAtMost(MAX_EDITABLE_WEIGHT_KG),
                    editableReps = nextPlanned.reps,
                )
            }
            // A warm-up flows straight into the next one, and a drop set is done with no rest at all
            // (that is the point of it); resting there only slows people down.
            if (!state.isBackdated && !logged.isWarmup && nextPlanned.type != SetType.DROP) startRest(pendingNextBlockIndex = null)
        }
    }

    /** [block]'s sets once set [doneIndex] was done as [done]. Only an ascending exercise's working
     * sets are planned again, and only when the user did something other than suggested. */
    private fun plannedSetsAfter(block: StraightBlockPlan, doneIndex: Int, done: PlannedSet): List<PlannedSet> {
        val planned = block.plannedSets.getOrNull(doneIndex) ?: return block.plannedSets
        if (!block.isAscending || planned.isWarmup || done == planned) return block.plannedSets
        val remaining = LoadCalculator.ascendingSetsAfter(LiftedSet(done.weightKg, done.reps), block.plannedSets.lastIndex - doneIndex)
        return block.plannedSets.take(doneIndex) + done + remaining.map { PlannedSet(it.weightKg, it.reps) }
    }

    /** The next block (after [fromIndex], wrapping round) that still has sets to do. */
    private fun nextUnfinishedIndex(state: WorkoutUiState, fromIndex: Int): Int? {
        val size = state.blocks.size
        for (step in 1 until size) {
            val index = (fromIndex + step) % size
            if (!state.isBlockDone(state.blocks[index])) return index
        }
        return null
    }

    fun skipRest() = debounced {
        if (_uiState.value.phase != WorkoutPhase.StraightRest) return@debounced
        cancelRest()
        endStraightRest()
    }

    private fun endStraightRest() {
        val state = _uiState.value
        val pendingIndex = state.pendingNextBlockIndex
        _uiState.value = if (pendingIndex != null) {
            positionAt(state.copy(restSecondsRemaining = 0), pendingIndex)
        } else {
            state.copy(phase = WorkoutPhase.StraightLog, restSecondsRemaining = 0)
        }
    }

    /** "+15 giây" — pushes the rest deadline out. Phase-guarded. */
    fun addRest() {
        if (_uiState.value.phase != WorkoutPhase.StraightRest) return
        adjustRestDeadline(REST_EXTENSION_MILLIS)
    }

    /** "−15 giây" — pulls the deadline in; ends the rest when that leaves nothing. */
    fun subtractRest() {
        when (_uiState.value.phase) {
            WorkoutPhase.StraightRest, WorkoutPhase.SupersetRest -> adjustRestDeadline(-REST_EXTENSION_MILLIS)
            else -> Unit
        }
    }

    fun adjustEditableWeight(deltaKg: Double) {
        _uiState.update { it.copy(editableWeightKg = (it.editableWeightKg + deltaKg).coerceIn(0.0, MAX_EDITABLE_WEIGHT_KG)) }
    }

    fun adjustEditableReps(delta: Int) {
        // Floors at 1: a 0-rep set isn't a meaningful log entry, unlike a 0 kg (bodyweight) one.
        _uiState.update { it.copy(editableReps = (it.editableReps + delta).coerceIn(1, MAX_EDITABLE_REPS)) }
    }

    /** Direct entry — clamped to 0..999.5 and snapped to the nearest 0.5 kg. */
    fun setEditableWeight(kg: Double) {
        if (kg.isNaN()) return
        _uiState.update { it.copy(editableWeightKg = snapWeight(kg)) }
    }

    fun setEditableReps(reps: Int) {
        _uiState.update { it.copy(editableReps = reps.coerceIn(1, MAX_EDITABLE_REPS)) }
    }

    private fun snapWeight(kg: Double): Double = Math.round(kg.coerceIn(0.0, MAX_EDITABLE_WEIGHT_KG) * 2.0) / 2.0

    // ---- P1-1: editing the table ----

    /** Rewrites a set already logged on the current straight block. Volume follows; PRs are
     * re-evaluated when the session finishes. */
    fun editLoggedSet(setIndex: Int, weightKg: Double, reps: Int) {
        val state = _uiState.value
        if (finishInFlight || !state.phase.isInSession) return
        val block = state.currentStraight ?: return
        val logged = state.loggedFor(block.exerciseOrder)
        val existing = logged.getOrNull(setIndex) ?: return
        val updated = existing.copy(weightKg = snapWeight(weightKg), reps = reps.coerceIn(1, MAX_EDITABLE_REPS))
        if (updated == existing) return
        _uiState.update {
            it.copy(
                loggedSetsByOrder = it.loggedSetsByOrder + (block.exerciseOrder to logged.map { set -> if (set.setIndex == setIndex) updated else set }),
                sessionTotalVolumeKg = it.sessionTotalVolumeKg - existing.volumeKg + updated.volumeKg,
            )
        }
        if (updated.type.countsTowardRecords) checkLivePr(block.exercise, updated.weightKg)
        afterPendingWrites { sessionId -> workoutRepository.updateLoggedSet(sessionId, updated) }
    }

    /** "Hoàn tác" — takes back the current straight block's last logged set: it's removed and
     * becomes the set to do again, with its values. */
    fun undoLastSet() {
        val state = _uiState.value
        if (finishInFlight || !state.phase.isInSession) return
        val block = state.currentStraight ?: return
        val logged = state.loggedFor(block.exerciseOrder)
        val last = logged.lastOrNull() ?: return
        cancelRest()
        _uiState.update {
            it.copy(
                loggedSetsByOrder = it.loggedSetsByOrder + (block.exerciseOrder to logged.dropLast(1)),
                sessionTotalVolumeKg = it.sessionTotalVolumeKg - last.volumeKg,
                sessionTotalSets = it.sessionTotalSets - if (last.type.countsTowardVolume) 1 else 0,
                currentSetIndex = last.setIndex,
                editableWeightKg = last.weightKg,
                editableReps = last.reps,
                phase = WorkoutPhase.StraightLog,
                pendingNextBlockIndex = null,
                restSecondsRemaining = 0,
            )
        }
        afterPendingWrites { sessionId -> workoutRepository.deleteLoggedSet(sessionId, last.exerciseOrder, last.setIndex) }
    }

    /** "+ Thêm set" on the current straight block: a copy of its last working row. */
    fun addSet() {
        val state = _uiState.value
        if (finishInFlight || !state.phase.isInSession) return
        val block = state.currentStraight ?: return
        if (block.plannedSets.size >= MAX_SETS_PER_EXERCISE) return
        val lastLogged = state.loggedFor(block.exerciseOrder).lastOrNull { it.type.countsTowardRecords }
        val template = block.plannedSets.lastOrNull { it.type.countsTowardRecords }
        val newSet = when {
            lastLogged != null && state.currentSetIndex >= block.plannedSets.size -> PlannedSet(lastLogged.weightKg, lastLogged.reps)
            template != null -> template.copy(type = SetType.NORMAL)
            else -> PlannedSet(ProgramDayWorkoutPlanner.defaultWeightKg(block.exercise), block.exercise.suggestedRepsMin.coerceAtLeast(1))
        }
        val wasComplete = state.currentSetIndex >= block.plannedSets.size
        val replanned = block.copy(plannedSets = block.plannedSets + newSet)
        _uiState.update {
            it.copy(
                blocks = it.blocks.replaceAt(it.currentBlockIndex, WorkoutBlockPlan.Straight(replanned)),
                editableWeightKg = if (wasComplete) newSet.weightKg else it.editableWeightKg,
                editableReps = if (wasComplete) newSet.reps else it.editableReps,
                // Resting before handing off to the next exercise: stay on this one instead.
                pendingNextBlockIndex = if (wasComplete) null else it.pendingNextBlockIndex,
            )
        }
    }

    /** Removes a not-yet-done row of the current straight block. */
    fun removeSet(setIndex: Int) {
        val state = _uiState.value
        if (finishInFlight || !state.phase.isInSession) return
        val block = state.currentStraight ?: return
        val doneCount = state.loggedFor(block.exerciseOrder).size
        if (setIndex < doneCount || setIndex > block.plannedSets.lastIndex) return
        // Keep at least one row on an exercise nothing was logged for: removing the exercise is
        // its own action.
        if (doneCount == 0 && block.plannedSets.size == 1) return
        val remaining = block.plannedSets.filterIndexed { i, _ -> i != setIndex }
        // A drop set whose top set was just removed becomes an ordinary set.
        val rows = remaining.zip(SetRows.normalized(remaining.map { it.type })) { row, type -> row.copy(type = type) }
        val replanned = block.copy(plannedSets = rows)
        var next = state.copy(blocks = state.blocks.replaceAt(state.currentBlockIndex, WorkoutBlockPlan.Straight(replanned)))
        if (setIndex == state.currentSetIndex) {
            rows.getOrNull(setIndex)?.let { row -> next = next.copy(editableWeightKg = row.weightKg, editableReps = row.reps) }
        }
        _uiState.value = next
        // The block just ran out of rows to do: move on, as completing its last set would have.
        if (next.phase == WorkoutPhase.StraightLog && next.currentSetIndex >= rows.size) {
            nextUnfinishedIndex(next, next.currentBlockIndex)?.let { _uiState.value = positionAt(next, it) }
        }
    }

    /** P1-4 — puts a 40/60/80 % warm-up ramp in front of the current straight block's working
     * sets. Only before its first set is done, and only once. */
    fun addWarmupSets(barKg: Double = PlateCalculator.DEFAULT_BAR_KG) {
        val state = _uiState.value
        if (finishInFlight || state.phase != WorkoutPhase.StraightLog) return
        val block = state.currentStraight ?: return
        if (block.hasWarmups || state.loggedFor(block.exerciseOrder).isNotEmpty()) return
        val firstWorking = block.plannedSets.firstOrNull() ?: return
        // What the user already dialled in for set 1 is the working weight.
        val workingKg = if (state.currentSetIndex == 0) state.editableWeightKg else firstWorking.weightKg
        val ramp = WarmupCalculator.ramp(workingKg, barKg)
        if (ramp.isEmpty()) return
        // The dialled-in weight replaces the planned one on every working row that shared it, the
        // same carry-over completing set 1 would have given the following sets.
        val working = block.plannedSets.mapIndexed { i, set ->
            when {
                i == 0 -> set.copy(weightKg = workingKg, reps = if (state.currentSetIndex == 0) state.editableReps else set.reps)
                set.weightKg == firstWorking.weightKg -> set.copy(weightKg = workingKg)
                else -> set
            }
        }
        val rows = ramp.map { PlannedSet(it.weightKg, it.reps, isWarmup = true) } + working
        _uiState.update {
            it.copy(
                blocks = it.blocks.replaceAt(it.currentBlockIndex, WorkoutBlockPlan.Straight(block.copy(plannedSets = rows))),
                currentSetIndex = 0,
                editableWeightKg = rows.first().weightKg,
                editableReps = rows.first().reps,
            )
        }
    }

    // ---- W2-G: set types, RPE, per-set notes, drop sets, progression ----

    /**
     * Changes row [index] of the current straight block to [type] — done or still to do. A drop
     * needs a working set before it; a change that leaves a drop without one turns that drop back
     * into an ordinary set. Logged rows are rewritten in Room and the session totals follow (a set
     * turned into a warm-up leaves the volume, a warm-up turned into a set joins it).
     */
    fun setRowType(index: Int, type: SetType) {
        val state = _uiState.value
        if (finishInFlight || !state.phase.isInSession) return
        val block = state.currentStraight ?: return
        if (index !in block.plannedSets.indices) return
        val logged = state.loggedFor(block.exerciseOrder)
        val currentTypes = block.plannedSets.mapIndexed { i, row -> logged.getOrNull(i)?.type ?: row.type }
        if (currentTypes[index] == type) return
        if (type == SetType.DROP && !SetRows.canBeDrop(currentTypes, index)) return
        val types = SetRows.normalized(currentTypes.mapIndexed { i, t -> if (i == index) type else t })
        val rows = block.plannedSets.mapIndexed { i, row -> row.copy(type = types[i]) }
        val changedLogged = logged.mapIndexedNotNull { i, set -> if (set.type != types[i]) set.copy(type = types[i]) else null }
        val newLogged = logged.mapIndexed { i, set -> if (set.type != types[i]) set.copy(type = types[i]) else set }
        _uiState.update {
            it.copy(
                blocks = it.blocks.replaceAt(it.currentBlockIndex, WorkoutBlockPlan.Straight(block.copy(plannedSets = rows))),
                loggedSetsByOrder = it.loggedSetsByOrder + (block.exerciseOrder to newLogged),
            ).withTotalsFromLogged()
        }
        changedLogged.forEach { set ->
            if (set.type.countsTowardRecords) checkLivePr(block.exercise, set.weightKg)
            afterPendingWrites { sessionId -> workoutRepository.updateLoggedSet(sessionId, set) }
        }
    }

    /** RPE and note of a set already logged on the current straight block. */
    fun updateLoggedSetDetails(index: Int, rpe: Double?, note: String?) {
        val state = _uiState.value
        if (finishInFlight || !state.phase.isInSession) return
        val block = state.currentStraight ?: return
        val logged = state.loggedFor(block.exerciseOrder)
        val existing = logged.getOrNull(index) ?: return
        val updated = existing.copy(
            rpe = rpe?.takeIf { it in RPE_VALUES },
            note = note?.trim()?.take(MAX_SET_NOTE_LENGTH)?.takeIf { it.isNotEmpty() },
        )
        if (updated == existing) return
        _uiState.update { it.copy(loggedSetsByOrder = it.loggedSetsByOrder + (block.exerciseOrder to logged.replaceAt(index, updated))) }
        afterPendingWrites { sessionId -> workoutRepository.updateLoggedSet(sessionId, updated) }
    }

    /** The RPE to log with the next set; null clears it. Only the 6–10 half steps are accepted. */
    fun setEditableRpe(rpe: Double?) {
        if (rpe != null && rpe !in RPE_VALUES) return
        _uiState.update { it.copy(editableRpe = rpe) }
    }

    /**
     * "+ Drop set" — right after a working (or drop) set of the current straight block: a new drop
     * row goes in next, 20 % lighter (rounded down to 2.5 kg) with the same reps, and becomes the set
     * to do now. Ends a running rest on this exercise — a drop set is done without rest — and, if
     * that rest was handing off to the next exercise, stays on this one.
     */
    fun addDropSet() {
        val state = _uiState.value
        if (finishInFlight || !state.phase.isInSession) return
        val onThisBlock = state.phase == WorkoutPhase.StraightLog ||
            (state.phase == WorkoutPhase.StraightRest && state.currentStraight != null)
        if (!onThisBlock) return
        val block = state.currentStraight ?: return
        if (block.plannedSets.size >= MAX_SETS_PER_EXERCISE) return
        val logged = state.loggedFor(block.exerciseOrder)
        val last = logged.lastOrNull() ?: return
        if (last.isWarmup) return
        val drop = PlannedSet(dropWeight(last.weightKg), last.reps, SetType.DROP)
        val at = logged.size
        val rows = block.plannedSets.toMutableList().apply { add(at.coerceAtMost(size), drop) }
        cancelRest()
        _uiState.update {
            it.copy(
                blocks = it.blocks.replaceAt(it.currentBlockIndex, WorkoutBlockPlan.Straight(block.copy(plannedSets = rows))),
                phase = WorkoutPhase.StraightLog,
                currentSetIndex = at,
                editableWeightKg = drop.weightKg,
                editableReps = drop.reps,
                editableRpe = null,
                pendingNextBlockIndex = null,
                restSecondsRemaining = 0,
            )
        }
    }

    /** 80 % of [kg], rounded down to the 2.5 kg step (never below 0). */
    private fun dropWeight(kg: Double): Double = (floor(kg * DROP_FRACTION / DROP_STEP_KG) * DROP_STEP_KG).coerceAtLeast(0.0)

    /**
     * Applies the "tăng tiến kép" hint: every working row of the current straight block still to do
     * that carries the planned working weight moves to [weightKg] (the active row's dialled-in value
     * too, when it had that weight).
     */
    fun applyProgression(weightKg: Double) {
        val state = _uiState.value
        if (finishInFlight || !state.phase.isInSession) return
        val block = state.currentStraight ?: return
        val target = snapWeight(weightKg)
        val doneCount = state.loggedFor(block.exerciseOrder).size
        val base = block.plannedSets.drop(doneCount).firstOrNull { it.type.countsTowardRecords }?.weightKg ?: return
        if (target <= base) return
        val rows = block.plannedSets.mapIndexed { i, row ->
            if (i >= doneCount && row.type.countsTowardRecords && row.weightKg == base) row.copy(weightKg = target) else row
        }
        val current = block.plannedSets.getOrNull(state.currentSetIndex)
        val movesEditable = current != null && state.currentSetIndex >= doneCount && current.type.countsTowardRecords &&
            state.editableWeightKg == base
        _uiState.update {
            it.copy(
                blocks = it.blocks.replaceAt(it.currentBlockIndex, WorkoutBlockPlan.Straight(block.copy(plannedSets = rows))),
                editableWeightKg = if (movesEditable) target else it.editableWeightKg,
            )
        }
    }

    private fun WorkoutUiState.withTotalsFromLogged(): WorkoutUiState {
        val all = loggedSetsByOrder.values.flatten()
        return copy(sessionTotalVolumeKg = all.sumOf { it.volumeKg }, sessionTotalSets = all.count { it.type.countsTowardVolume })
    }

    // ---- P1-1: exercise list (jump, skip, reorder, add, swap, remove, superset) ----

    /** Jumps to block [index] (any state): its next undone set. Ends a running rest. */
    fun jumpToBlock(index: Int) {
        val state = _uiState.value
        if (finishInFlight || !state.phase.isInSession || index !in state.blocks.indices) return
        if (index == state.currentBlockIndex && state.phase == WorkoutPhase.StraightLog) return
        cancelRest()
        _uiState.value = positionAt(state.copy(restSecondsRemaining = 0, supersetRestSecondsRemaining = 0), index)
    }

    /** "Bỏ qua bài" / "Bài tiếp theo" — the next unfinished exercise. */
    fun goToNextExercise() {
        val state = _uiState.value
        val next = nextUnfinishedIndex(state, state.currentBlockIndex) ?: return
        jumpToBlock(next)
    }

    /** Moves block [from] to position [to]. Logged sets keep their exercise (orders are stable). */
    fun moveBlock(from: Int, to: Int) {
        val state = _uiState.value
        if (finishInFlight || from !in state.blocks.indices || to !in state.blocks.indices || from == to) return
        val currentKey = state.currentBlock?.key
        val pendingKey = state.pendingNextBlockIndex?.let { state.blocks.getOrNull(it)?.key }
        val reordered = state.blocks.toMutableList().apply { add(to, removeAt(from)) }
        _uiState.value = state.copy(
            blocks = reordered,
            currentBlockIndex = reordered.indexOfFirst { it.key == currentKey }.coerceAtLeast(0),
            pendingNextBlockIndex = pendingKey?.let { key -> reordered.indexOfFirst { it.key == key }.takeIf { it >= 0 } },
        )
    }

    /** Removes an exercise nothing was logged for. */
    fun removeBlock(index: Int) {
        val state = _uiState.value
        if (finishInFlight || index !in state.blocks.indices) return
        val block = state.blocks[index]
        if (state.hasLoggedSets(block)) return
        val currentKey = state.currentBlock?.key
        val pendingKey = state.pendingNextBlockIndex?.let { state.blocks.getOrNull(it)?.key }
        val remaining = state.blocks.filterIndexed { i, _ -> i != index }
        var next = state.copy(blocks = remaining)
        if (remaining.isEmpty()) {
            cancelRest()
            _uiState.value = next.copy(currentBlockIndex = 0, currentSetIndex = 0, phase = WorkoutPhase.StraightLog, pendingNextBlockIndex = null)
            return
        }
        if (index == state.currentBlockIndex) {
            cancelRest()
            val target = (index until remaining.size).firstOrNull { !next.isBlockDone(remaining[it]) }
                ?: remaining.indices.firstOrNull { !next.isBlockDone(remaining[it]) }
                ?: (index - 1).coerceAtLeast(0)
            next = next.copy(currentBlockIndex = target)
            _uiState.value = positionAt(next, target)
        } else {
            val newPending = pendingKey?.let { key -> remaining.indexOfFirst { it.key == key }.takeIf { it >= 0 } }
            _uiState.value = next.copy(
                currentBlockIndex = remaining.indexOfFirst { it.key == currentKey }.coerceAtLeast(0),
                pendingNextBlockIndex = newPending,
            )
            // The removed block was the one this rest was about to hand off to.
            if (state.pendingNextBlockIndex == index && newPending == null) {
                val after = _uiState.value
                _uiState.update { it.copy(pendingNextBlockIndex = nextUnfinishedIndex(after, after.currentBlockIndex)) }
            }
        }
    }

    /** "Thêm bài" — appends [exercise] as a new straight block. Its sets repeat the previous
     * session's, or start from the usual recommendation. When the session has nothing left to do
     * (or is empty), the player moves straight to it. */
    fun addExercise(exercise: ExerciseEntity) {
        if (finishInFlight || !_uiState.value.phase.isInSession) return
        val order = nextExerciseOrder++
        viewModelScope.launch {
            val plan = buildAddedBlock(exercise, order)
            val state = _uiState.value
            val newIndex = state.blocks.size
            val withBlock = state.copy(blocks = state.blocks + WorkoutBlockPlan.Straight(plan))
            val currentDone = state.currentBlock?.let { state.isBlockDone(it) } ?: true
            _uiState.value = when {
                state.phase == WorkoutPhase.StraightRest && currentDone -> withBlock.copy(pendingNextBlockIndex = state.pendingNextBlockIndex ?: newIndex)
                state.phase == WorkoutPhase.StraightLog && currentDone -> positionAt(withBlock, newIndex)
                state.phase == WorkoutPhase.SupersetBlockDone -> withBlock
                else -> withBlock
            }
        }
    }

    /** Swaps the exercise of a straight block nothing was logged for, keeping its set count. */
    fun replaceExercise(index: Int, exercise: ExerciseEntity) {
        val state = _uiState.value
        if (finishInFlight) return
        val block = (state.blocks.getOrNull(index) as? WorkoutBlockPlan.Straight)?.plan ?: return
        if (state.hasLoggedSets(WorkoutBlockPlan.Straight(block))) return
        viewModelScope.launch {
            val fresh = buildAddedBlock(exercise, block.exerciseOrder, preferredSetCount = block.workingSetCount)
            val now = _uiState.value
            if (now.blocks.getOrNull(index)?.key != block.exerciseOrder) return@launch
            val replaced = now.copy(blocks = now.blocks.replaceAt(index, WorkoutBlockPlan.Straight(fresh)))
            _uiState.value = if (index == now.currentBlockIndex && now.phase == WorkoutPhase.StraightLog) positionAt(replaced, index) else replaced
        }
    }

    private suspend fun buildAddedBlock(exercise: ExerciseEntity, order: Int, preferredSetCount: Int? = null): StraightBlockPlan {
        val history = runCatching { workoutRepository.getPreviousSets(exercise.id, knownSessionId) }.getOrDefault(emptyList())
        rememberExerciseContext(exercise.id, history)
        val previous = history.filter { it.type.countsTowardRecords }
        val sets = if (previous.isNotEmpty() && preferredSetCount == null) {
            previous.map { PlannedSet(it.weightKg, it.reps) }
        } else {
            val reps = previous.firstOrNull()?.reps ?: ProgramDayWorkoutPlanner.midpointReps(exercise.suggestedRepsMin, exercise.suggestedRepsMax)
            val weight = previous.firstOrNull()?.weightKg
                ?: workoutRepository.getRecommendedWeight(exercise.id, reps)
                ?: ProgramDayWorkoutPlanner.defaultWeightKg(exercise)
            val count = (preferredSetCount ?: ADDED_EXERCISE_DEFAULT_SETS).coerceIn(1, MAX_SETS_PER_EXERCISE)
            List(count) { PlannedSet(weight, reps) }
        }
        return StraightBlockPlan(
            exercise = exercise,
            plannedSets = sets,
            exerciseOrder = order,
            repsMax = exercise.suggestedRepsMax.takeIf { it > 0 },
        )
    }

    /** P1-4 — links block [index] with the one after it into a superset (both untouched straight
     * blocks). Rounds = the smaller working-set count. */
    fun linkSupersetWithNext(index: Int) {
        val state = _uiState.value
        if (finishInFlight) return
        val a = (state.blocks.getOrNull(index) as? WorkoutBlockPlan.Straight)?.plan ?: return
        val b = (state.blocks.getOrNull(index + 1) as? WorkoutBlockPlan.Straight)?.plan ?: return
        if (state.hasLoggedSets(WorkoutBlockPlan.Straight(a)) || state.hasLoggedSets(WorkoutBlockPlan.Straight(b))) return
        val firstA = a.plannedSets.firstOrNull { it.type.countsTowardRecords } ?: return
        val firstB = b.plannedSets.firstOrNull { it.type.countsTowardRecords } ?: return
        val superset = WorkoutBlockPlan.Superset(
            SupersetBlockPlan(
                exerciseA = a.exercise,
                plannedA = firstA.copy(type = SetType.NORMAL),
                exerciseB = b.exercise,
                plannedB = firstB.copy(type = SetType.NORMAL),
                totalRounds = minOf(a.workingSetCount, b.workingSetCount).coerceAtLeast(1),
                orderA = a.exerciseOrder,
                orderB = b.exerciseOrder,
            ),
        )
        val blocks = state.blocks.toMutableList().apply {
            set(index, superset)
            removeAt(index + 1)
        }
        val shift = { i: Int -> if (i > index) i - 1 else i }
        val next = state.copy(
            blocks = blocks,
            currentBlockIndex = shift(state.currentBlockIndex),
            pendingNextBlockIndex = state.pendingNextBlockIndex?.let(shift),
        )
        val touchesCurrent = state.currentBlockIndex == index || state.currentBlockIndex == index + 1
        _uiState.value = if (touchesCurrent && state.phase == WorkoutPhase.StraightLog) positionAt(next, index) else next
    }

    /** Splits a superset nothing was logged for back into two straight blocks. */
    fun unlinkSuperset(index: Int) {
        val state = _uiState.value
        if (finishInFlight) return
        val superset = (state.blocks.getOrNull(index) as? WorkoutBlockPlan.Superset)?.plan ?: return
        if (state.hasLoggedSets(WorkoutBlockPlan.Superset(superset))) return
        val a = StraightBlockPlan(superset.exerciseA, List(superset.totalRounds) { superset.plannedA }, exerciseOrder = superset.orderA)
        val b = StraightBlockPlan(superset.exerciseB, List(superset.totalRounds) { superset.plannedB }, exerciseOrder = superset.orderB)
        val blocks = state.blocks.toMutableList().apply {
            set(index, WorkoutBlockPlan.Straight(a))
            add(index + 1, WorkoutBlockPlan.Straight(b))
        }
        val shift = { i: Int -> if (i > index) i + 1 else i }
        val next = state.copy(
            blocks = blocks,
            currentBlockIndex = shift(state.currentBlockIndex),
            pendingNextBlockIndex = state.pendingNextBlockIndex?.let(shift),
        )
        _uiState.value = if (state.currentBlockIndex == index && state.phase == WorkoutPhase.SupersetWork) positionAt(next, index) else next
    }

    /** Loads the exercise library for the picker (once). */
    fun ensureCatalog() {
        if (_catalog.value.isNotEmpty()) return
        viewModelScope.launch {
            databaseReady.await()
            _catalog.value = exerciseRepository.getAll().sortedBy { VietnameseText.normalize(it.nameVi) }
        }
    }

    fun updateNotes(text: String) = _uiState.update { it.copy(notes = text.take(MAX_NOTES_LENGTH)) }

    fun consumeLivePr(id: Int) = _uiState.update { if (it.livePr?.id == id) it.copy(livePr = null) else it }

    // ---- Rest clock ----
    //
    // Both rest timers count against a deadline on [elapsedRealtimeMillis]: each tick re-derives
    // the displayed seconds from the clock, so after a device sleep the next tick lands on the true
    // remaining time. P1-2: every deadline change is mirrored to [restTimerAlarm] so the user is
    // notified even when the app is in the background.

    private fun startRest(pendingNextBlockIndex: Int?) {
        _uiState.update {
            it.copy(
                phase = WorkoutPhase.StraightRest,
                restSecondsRemaining = sessionRestSeconds,
                restTotalSeconds = sessionRestSeconds,
                pendingNextBlockIndex = pendingNextBlockIndex,
            )
        }
        startRestTimer()
    }

    private fun restSecondsRemainingNow(): Int {
        val remainingMillis = restDeadlineMillis - elapsedRealtimeMillis()
        return if (remainingMillis <= 0L) 0 else ((remainingMillis + 999L) / 1_000L).toInt()
    }

    /** Moves the running rest's deadline by [deltaMillis] (extending from "now" if it already
     * slipped past). Ending at or before now ends the rest. */
    private fun adjustRestDeadline(deltaMillis: Long) {
        val now = elapsedRealtimeMillis()
        restDeadlineMillis = if (deltaMillis > 0) maxOf(restDeadlineMillis, now) + deltaMillis else restDeadlineMillis + deltaMillis
        val phase = _uiState.value.phase
        if (restDeadlineMillis <= now) {
            cancelRest()
            if (phase == WorkoutPhase.StraightRest) endStraightRest() else endSupersetRest()
            return
        }
        val remaining = restSecondsRemainingNow()
        _uiState.update {
            val total = (it.restTotalSeconds + (deltaMillis / 1_000L).toInt()).coerceAtLeast(remaining)
            if (phase == WorkoutPhase.StraightRest) {
                it.copy(restSecondsRemaining = remaining, restTotalSeconds = total)
            } else {
                it.copy(supersetRestSecondsRemaining = remaining, restTotalSeconds = total)
            }
        }
        restTimerAlarm.schedule(restDeadlineMillis, upcomingExerciseName())
    }

    private suspend fun runRestCountdown(publish: (Int) -> Unit) {
        while (true) {
            val remainingMillis = restDeadlineMillis - elapsedRealtimeMillis()
            if (remainingMillis <= 0L) {
                publish(0)
                return
            }
            publish(((remainingMillis + 999L) / 1_000L).toInt())
            delay((remainingMillis - 1L) % 1_000L + 1L)
        }
    }

    private fun startRestTimer() {
        restJob?.cancel()
        restDeadlineMillis = elapsedRealtimeMillis() + sessionRestSeconds * 1_000L
        restTimerAlarm.schedule(restDeadlineMillis, upcomingExerciseName())
        restJob = viewModelScope.launch {
            runRestCountdown { remaining -> _uiState.update { it.copy(restSecondsRemaining = remaining) } }
            // Natural end: the alarm is left to fire — its receiver stays quiet while the app is
            // in the foreground (the screen vibrates itself) and notifies otherwise.
            if (_uiState.value.phase == WorkoutPhase.StraightRest) endStraightRest()
        }
    }

    /** Stops the running rest (any kind) and its background alarm. */
    private fun cancelRest() {
        restJob?.cancel()
        restJob = null
        restTimerAlarm.cancel()
    }

    /** Name of the exercise the user will do when the rest ends, for the notification. */
    private fun upcomingExerciseName(): String? {
        val state = _uiState.value
        val block = state.pendingNextBlockIndex?.let { state.blocks.getOrNull(it) } ?: state.currentBlock ?: return null
        return when (block) {
            is WorkoutBlockPlan.Straight -> block.plan.exercise.nameVi
            is WorkoutBlockPlan.Superset -> block.plan.exerciseA.nameVi
        }
    }

    // ---- Superset block ----

    fun supersetNext() = debounced {
        val state = _uiState.value
        if (state.phase != WorkoutPhase.SupersetWork) return@debounced
        val block = (state.currentBlock as? WorkoutBlockPlan.Superset)?.plan ?: return@debounced

        if (state.supersetSub == 0) {
            persistSet(LoggedSet(block.exerciseA.id, block.orderA, state.supersetRound - 1, state.editableWeightKg, state.editableReps))
            checkLivePr(block.exerciseA, state.editableWeightKg)
            _uiState.update { it.copy(supersetSub = 1, editableWeightKg = block.plannedB.weightKg, editableReps = block.plannedB.reps) }
        } else {
            persistSet(LoggedSet(block.exerciseB.id, block.orderB, state.supersetRound - 1, state.editableWeightKg, state.editableReps))
            checkLivePr(block.exerciseB, state.editableWeightKg)
            if (state.supersetRound < block.totalRounds && !state.isBackdated) {
                _uiState.update {
                    it.copy(
                        phase = WorkoutPhase.SupersetRest,
                        supersetRestSecondsRemaining = sessionRestSeconds,
                        restTotalSeconds = sessionRestSeconds,
                    )
                }
                startSupersetRestTimer()
            } else if (state.supersetRound < block.totalRounds) {
                _uiState.update {
                    it.copy(supersetSub = 0, supersetRound = it.supersetRound + 1, editableWeightKg = block.plannedA.weightKg, editableReps = block.plannedA.reps)
                }
            } else {
                _uiState.update { it.copy(supersetRound = block.totalRounds + 1, supersetSub = 0, phase = WorkoutPhase.SupersetBlockDone) }
            }
        }
    }

    fun skipSupersetRest() = debounced {
        if (_uiState.value.phase != WorkoutPhase.SupersetRest) return@debounced
        cancelRest()
        endSupersetRest()
    }

    private fun endSupersetRest() {
        val plannedA = (_uiState.value.currentBlock as? WorkoutBlockPlan.Superset)?.plan?.plannedA
        _uiState.update {
            it.copy(
                phase = WorkoutPhase.SupersetWork,
                supersetSub = 0,
                supersetRound = it.supersetRound + 1,
                supersetRestSecondsRemaining = 0,
                editableWeightKg = plannedA?.weightKg ?: it.editableWeightKg,
                editableReps = plannedA?.reps ?: it.editableReps,
            )
        }
    }

    /** Superset counterpart of [addRest] — same deadline push, same phase guard. */
    fun addSupersetRest() {
        if (_uiState.value.phase != WorkoutPhase.SupersetRest) return
        adjustRestDeadline(REST_EXTENSION_MILLIS)
    }

    private fun startSupersetRestTimer() {
        restJob?.cancel()
        restDeadlineMillis = elapsedRealtimeMillis() + sessionRestSeconds * 1_000L
        restTimerAlarm.schedule(restDeadlineMillis, upcomingExerciseName())
        restJob = viewModelScope.launch {
            runRestCountdown { remaining -> _uiState.update { it.copy(supersetRestSecondsRemaining = remaining) } }
            if (_uiState.value.phase == WorkoutPhase.SupersetRest) endSupersetRest()
        }
    }

    // ---- Block/session transitions ----

    /** The superset done screen's CTA: the next unfinished block, or finish. */
    fun advanceToNextBlock() = debounced {
        val state = _uiState.value
        if (state.phase != WorkoutPhase.SupersetBlockDone) return@debounced
        val nextIndex = nextUnfinishedIndex(state, state.currentBlockIndex)
        if (nextIndex == null) {
            finishInFlight = true
            finishSession()
        } else {
            _uiState.value = positionAt(state, nextIndex)
        }
    }

    // Every branch clears `pendingNextBlockIndex`: this is where a pending inter-exercise hand-off
    // is consumed.
    private fun resetForBlock(state: WorkoutUiState, index: Int, block: WorkoutBlockPlan?): WorkoutUiState = when (block) {
        is WorkoutBlockPlan.Straight -> state.copy(
            currentBlockIndex = index,
            phase = WorkoutPhase.StraightLog,
            currentSetIndex = 0,
            restSecondsRemaining = 0,
            editableWeightKg = block.plan.plannedSets.firstOrNull()?.weightKg ?: 0.0,
            editableReps = block.plan.plannedSets.firstOrNull()?.reps ?: 1,
            pendingNextBlockIndex = null,
        )
        is WorkoutBlockPlan.Superset -> state.copy(
            currentBlockIndex = index,
            phase = WorkoutPhase.SupersetWork,
            supersetRound = 1,
            supersetSub = 0,
            editableWeightKg = block.plan.plannedA.weightKg,
            editableReps = block.plan.plannedA.reps,
            currentSetIndex = 0,
            restSecondsRemaining = 0,
            pendingNextBlockIndex = null,
        )
        null -> state.copy(phase = WorkoutPhase.SessionFinished, pendingNextBlockIndex = null)
    }

    /** "Kết thúc và lưu" — finishes the session now, whatever is left undone. Needs at least one
     * logged set (an empty session is discarded instead). */
    fun finishSessionNow() {
        val state = _uiState.value
        if (finishInFlight || !state.phase.isInSession || !state.hasAnyLoggedSet) return
        cancelRest()
        finishInFlight = true
        finishSession()
    }

    /** "Huỷ buổi tập" — deletes the running session and its sets. The write survives the screen
     * closing right after (the caller navigates away). */
    fun discardSession() {
        cancelRest()
        elapsedJob?.cancel()
        sessionInitJob?.cancel()
        finishInFlight = true
        pendingSessionStart = null
        val target = sessionIdDeferred ?: return
        val writes = pendingSetLogJobs.toList()
        pendingSetLogJobs.clear()
        // Undispatched into NonCancellable: the screen closes right after, and clearing the
        // ViewModel must not cancel the delete before it starts.
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            withContext(NonCancellable) {
                writes.joinAll()
                workoutRepository.discardSession(target.await(), currentTimeMillis())
            }
        }
    }

    /** Awaits [WorkoutRepository.completeSession] before reading the streak, PR and plan progress,
     * so they see this session already persisted. */
    private fun finishSession() {
        if (sessionFinishJob?.isActive == true) return
        elapsedJob?.cancel()
        restTimerAlarm.cancel()
        val finalElapsedSeconds = sessionElapsedSecondsNow()
        _uiState.update { it.copy(sessionElapsedSeconds = finalElapsedSeconds) }
        val state = _uiState.value
        val targetSession = ensureSession() ?: return
        val completedDayId = activeSessionDayId
        val completedAtMillis = state.backdatedStartMillis?.let { it + finalElapsedSeconds * 1_000L } ?: currentTimeMillis()
        sessionFinishJob = viewModelScope.launch {
            val setLogJobs = pendingSetLogJobs.toList()
            pendingSetLogJobs.clear()
            setLogJobs.forEach { it.join() }
            val targetSessionId = targetSession.await()
            workoutRepository.completeSession(
                sessionId = targetSessionId,
                completedAtMillis = completedAtMillis,
                totalVolumeKg = state.sessionTotalVolumeKg,
                durationSeconds = state.sessionElapsedSeconds,
                notes = state.notes,
            )
            completedDayId?.let { monthlyPlanRepository.onMonthlyPlanSessionCompleted(it) }
            val streakDays = workoutRepository.getCurrentWeekStreak(LocalDate.now())
            val planProgress = if (state.sessionSource == WorkoutSessionSource.PLAN) readSessionPlanProgress() else null
            val personalRecord = workoutRepository.findSessionPersonalRecord(targetSessionId)
            _uiState.update {
                it.copy(
                    phase = WorkoutPhase.SessionFinished,
                    sessionStreakDays = streakDays,
                    sessionPrBadgeText = personalRecord?.let(::formatPrBadgeText),
                    sessionNumberInPlan = planProgress?.completedSessions,
                    sessionTotalInPlan = planProgress?.totalSessions,
                    livePr = null,
                )
            }
        }
    }

    /** "PR MỚI · KÉO XÔ 25 KG" — the stored badge form. */
    private fun formatPrBadgeText(record: SessionPersonalRecord): String =
        "$PR_BADGE_PREFIX${record.exerciseName.uppercase()} ${formatSetWeight(record.weightKg)} KG"

    private suspend fun readSessionPlanProgress(): MonthlyPlanProgressSummary? {
        val planId = monthlyPlanRepository.observeActivePlanId().first() ?: return null
        val weeks = monthlyPlanRepository.observeWeeksForPlan(planId).first()
        val days = monthlyPlanRepository.observeDaysForPlan(planId).first()
        val completedDayIds = monthlyPlanRepository.observeCompletedDayIds(planId).first()
        return MonthlyPlanProgress.summarize(weeks, days, completedDayIds, LocalDate.now())
    }

    // ---- P1-3: save as template ----

    /** "Lưu thành mẫu" — stores this finished session's exercises (what was really done) as a
     * template. Returns false when there is nothing to save. */
    fun saveAsTemplate(name: String): Boolean {
        val state = _uiState.value
        val trimmed = name.trim()
        if (state.phase != WorkoutPhase.SessionFinished || trimmed.isEmpty() || state.savedTemplateName != null) return false
        val items = templateItemsFor(state)
        if (items.isEmpty()) return false
        _uiState.update { it.copy(savedTemplateName = trimmed) }
        viewModelScope.launch { workoutRepository.saveTemplate(trimmed, items, currentTimeMillis()) }
        return true
    }

    private fun templateItemsFor(state: WorkoutUiState): List<WorkoutTemplateDraftItem> {
        var supersetCount = 0
        return state.blocks.flatMap { block ->
            when (block) {
                is WorkoutBlockPlan.Straight -> {
                    // Drop sets belong to their top set: a template keeps the sets to plan, not the drops.
                    val working = state.loggedFor(block.plan.exerciseOrder).filter { it.type.countsTowardRecords }
                    if (working.isEmpty()) emptyList() else listOf(draftItem(block.plan.exercise.id, working, null))
                }
                is WorkoutBlockPlan.Superset -> {
                    val a = state.loggedFor(block.plan.orderA)
                    val b = state.loggedFor(block.plan.orderB)
                    if (a.isEmpty() || b.isEmpty()) {
                        emptyList()
                    } else {
                        val group = "SS${++supersetCount}"
                        listOf(draftItem(block.plan.exerciseA.id, a, group), draftItem(block.plan.exerciseB.id, b, group))
                    }
                }
            }
        }
    }

    private fun draftItem(exerciseId: Long, sets: List<LoggedSet>, group: String?) = WorkoutTemplateDraftItem(
        exerciseId = exerciseId,
        targetSets = sets.size,
        targetRepsMin = sets.minOf { it.reps },
        targetRepsMax = sets.maxOf { it.reps },
        targetWeightKg = sets.maxOf { it.weightKg },
        supersetGroup = group,
    )

    // The share-composer functions below are currently unreachable: the Community feed is hidden
    // until it has a real backend, and the finished screen shares through the Android share sheet.
    // Kept (with their tests) so posting can return without re-plumbing.

    fun openShareComposer() {
        val state = _uiState.value
        if (state.phase != WorkoutPhase.SessionFinished) return
        if (state.sessionShared) return
        _uiState.update { it.copy(isShareComposerOpen = true, shareComposerText = "", shareComposerCategory = CommunityPostType.PROGRESS) }
    }

    fun closeShareComposer() {
        _uiState.update { it.copy(isShareComposerOpen = false, shareComposerText = "", shareComposerCategory = CommunityPostType.PROGRESS) }
    }

    fun updateShareComposerText(text: String) {
        _uiState.update { it.copy(shareComposerText = text) }
    }

    fun selectShareComposerCategory(category: Int) {
        _uiState.update { it.copy(shareComposerCategory = category) }
    }

    /** The check-and-set for [WorkoutUiState.sessionShared] happens synchronously, before the
     * launch, so a rapid second tap can't create a duplicate post. */
    fun submitShareComposer() {
        val state = _uiState.value
        if (state.phase != WorkoutPhase.SessionFinished) return
        if (state.sessionShared) return
        _uiState.update { it.copy(sessionShared = true, isShareComposerOpen = false) }
        viewModelScope.launch {
            communityRepository.shareWorkout(
                dayLabel = state.dayLabel,
                durationSeconds = state.sessionElapsedSeconds,
                totalVolumeKg = state.sessionTotalVolumeKg,
                streakDays = state.sessionStreakDays,
                userText = state.shareComposerText,
                category = state.shareComposerCategory,
                prBadgeText = state.sessionPrBadgeText,
            )
        }
    }

    // ---- Persistence helpers ----

    private fun persistSet(set: LoggedSet) {
        _uiState.update {
            it.copy(
                sessionTotalVolumeKg = it.sessionTotalVolumeKg + set.volumeKg,
                sessionTotalSets = it.sessionTotalSets + if (set.type.countsTowardVolume) 1 else 0,
                loggedSetsByOrder = it.loggedSetsByOrder + (set.exerciseOrder to (it.loggedFor(set.exerciseOrder) + set)),
            )
        }
        // Capture now: resetWorkout() can replace the current session before a queued insert runs.
        val targetSession = ensureSession() ?: return
        pendingSetLogJobs += viewModelScope.launch { workoutRepository.logSet(targetSession.await(), set) }
    }

    /** Runs [write] against the session row once every earlier set write has landed. */
    private fun afterPendingWrites(write: suspend (Long) -> Unit) {
        val target = sessionIdDeferred ?: return
        val earlier = pendingSetLogJobs.toList()
        pendingSetLogJobs += viewModelScope.launch {
            earlier.joinAll()
            write(target.await())
        }
    }

    /** The running session's id, inserting its row on first use (P0-2). */
    private fun ensureSession(): Deferred<Long>? {
        sessionIdDeferred?.let { return it }
        val start = pendingSessionStart ?: return null
        pendingSessionStart = null
        return viewModelScope.async {
            workoutRepository.startSession(start.dayLabel, start.startedAtMillis, start.monthlyPlanDayId, start.source)
                .also { knownSessionId = it }
        }.also { sessionIdDeferred = it }
    }

    /** Loads the "Lần trước" rows and the PR baseline for [exerciseIds]. */
    private fun loadExerciseContext(exerciseIds: List<Long>) {
        val ids = exerciseIds.distinct().filter { it !in priorBestKg }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { id ->
                val previous = runCatching { workoutRepository.getPreviousSets(id, knownSessionId) }.getOrDefault(emptyList())
                rememberExerciseContext(id, previous)
            }
        }
    }

    private suspend fun rememberExerciseContext(exerciseId: Long, previous: List<PlannedSet>) {
        if (exerciseId !in priorBestKg) {
            priorBestKg[exerciseId] = runCatching { workoutRepository.getPersonalBestKg(exerciseId, knownSessionId) }.getOrNull()
        }
        if (previous.isNotEmpty()) _uiState.update { it.copy(previousSets = it.previousSets + (exerciseId to previous)) }
    }

    /** Celebrates a working set heavier than anything logged before for this exercise. */
    private fun checkLivePr(exercise: ExerciseEntity, weightKg: Double) {
        val prior = priorBestKg[exercise.id]
        if (!PersonalRecordCalculator.isNewRecord(weightKg, prior)) return
        priorBestKg[exercise.id] = weightKg
        val event = LivePr(++livePrCounter, exercise.id, exercise.nameVi, weightKg)
        _uiState.update { state ->
            state.copy(
                livePr = event,
                sessionPrs = state.sessionPrs.filter { it.exerciseId != exercise.id } + event,
            )
        }
    }

    private fun startElapsedTicker(alreadyElapsedMillis: Long = 0L) {
        elapsedJob?.cancel()
        sessionStartedAtMillis = elapsedRealtimeMillis() - alreadyElapsedMillis
        elapsedJob = viewModelScope.launch {
            while (true) {
                val elapsedMillis = (elapsedRealtimeMillis() - sessionStartedAtMillis).coerceAtLeast(0L)
                _uiState.update { it.copy(sessionElapsedSeconds = (elapsedMillis / 1_000L).toInt()) }
                delay(1_000L - elapsedMillis % 1_000L)
            }
        }
    }

    private fun sessionElapsedSecondsNow(): Int =
        fixedElapsedSeconds ?: ((elapsedRealtimeMillis() - sessionStartedAtMillis).coerceAtLeast(0L) / 1_000L).toInt()

    override fun onCleared() {
        restJob?.cancel()
        elapsedJob?.cancel()
        sessionFinishJob?.cancel()
        restTimerAlarm.cancel()
        liveSink.attachControls(this, null)
        liveSink.clear()
    }

    class Factory(
        private val exerciseRepository: ExerciseRepository,
        private val workoutRepository: WorkoutRepository,
        private val communityRepository: CommunityRepository,
        private val monthlyPlanRepository: MonthlyPlanRepository,
        private val databaseReady: Deferred<Unit>,
        private val monthlyPlanDayId: Long? = null,
        private val defaultRestSeconds: suspend () -> Int = { DEFAULT_REST_SECONDS },
        private val useAscendingSets: suspend () -> Boolean = { false },
        private val restTimerAlarm: RestTimerAlarm = NoOpRestTimerAlarm,
        private val launch: WorkoutLaunch = WorkoutLaunch(),
        private val labels: WorkoutLabels = WorkoutLabels(),
        private val liveSink: WorkoutLiveSink = NoOpWorkoutLiveSink,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = WorkoutViewModel(
            exerciseRepository = exerciseRepository,
            workoutRepository = workoutRepository,
            communityRepository = communityRepository,
            monthlyPlanRepository = monthlyPlanRepository,
            databaseReady = databaseReady,
            monthlyPlanDayId = monthlyPlanDayId,
            defaultRestSeconds = defaultRestSeconds,
            useAscendingSets = useAscendingSets,
            restTimerAlarm = restTimerAlarm,
            launch = launch,
            labels = labels,
            liveSink = liveSink,
        ) as T
    }

    private companion object {
        const val MAX_NOTES_LENGTH = 1_000
        const val DROP_FRACTION = 0.8
        const val DROP_STEP_KG = 2.5
    }
}

private fun <T> List<T>.replaceAt(index: Int, value: T): List<T> = mapIndexed { i, existing -> if (i == index) value else existing }
