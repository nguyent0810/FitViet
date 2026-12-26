package com.fitviet.app.ui.workout

import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.dao.CommunityPostDao
import com.fitviet.app.data.local.dao.SettingsDao
import com.fitviet.app.data.local.entity.CommunityPostEntity
import com.fitviet.app.data.local.entity.CommunityPostType
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.entity.MonthlyPlanDayEntity
import com.fitviet.app.data.local.entity.MonthlyPlanEntity
import com.fitviet.app.data.local.entity.MonthlyPlanExerciseEntity
import com.fitviet.app.data.local.entity.MonthlyPlanWeekEntity
import com.fitviet.app.data.local.entity.SettingsEntity
import com.fitviet.app.data.local.seed.SeedExerciseNames
import com.fitviet.app.data.repository.CommunityRepository
import com.fitviet.app.data.repository.ExerciseRepository
import com.fitviet.app.data.repository.MonthlyPlanRepository
import com.fitviet.app.data.repository.MonthlyPlanUserChoices
import com.fitviet.app.data.repository.OpenWorkoutSession
import com.fitviet.app.data.repository.RegenerateResult
import com.fitviet.app.data.repository.WorkoutRepository
import com.fitviet.app.domain.ExerciseDifficulty
import com.fitviet.app.domain.ExerciseHistoryEntry
import com.fitviet.app.domain.MonthlyPlanDayStatus
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.SessionPersonalRecord
import com.fitviet.app.domain.TodayMonthlyPlanCard
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Covers the workout flow state machine built in Gate 4 — the "unit test cho workout state
 * machine" requirement from the brief. Uses fake repositories (no Room) and an injectable clock
 * (see [WorkoutViewModel]'s `elapsedRealtimeMillis` param — `android.os.SystemClock` isn't usable
 * in plain JVM unit tests). That clock drives the debounce, the rest countdown and the elapsed
 * time alike, so the fake is tied to the test scheduler's virtual time — see [FakeClock].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // Stands in for SystemClock.elapsedRealtime, which WorkoutViewModel now uses for three things:
    // the action debounce, the rest countdown's deadline and the session's elapsed time. So it has
    // to agree with the coroutine scheduler: it follows virtual time (advanceTimeBy(60_000) moves
    // this clock by 60 s too, exactly like 60 s of awake real time would), plus a manual offset.
    //
    // The offset starts well past the debounce window so the very first debounced call in a test
    // isn't rejected by comparing against WorkoutViewModel's own zero-initialized
    // lastActionAtMillis. [advance] bumps only the offset — time passing on the clock WITHOUT the
    // scheduler running anything. Tests use that for two things: stepping past the debounce window
    // between two taps (Harness.tick), and modelling a device sleep, where elapsedRealtime keeps
    // counting but the uptime-based delay() the timers are parked in does not.
    private inner class FakeClock(private var offsetMillis: Long = 10_000L) {
        fun now(): Long = testDispatcher.scheduler.currentTime + offsetMillis
        fun advance(by: Long = 1_000L) {
            offsetMillis += by
        }
    }

    private class FakeExerciseRepository(private val exercises: List<ExerciseEntity>) : ExerciseRepository {
        override suspend fun getAll(): List<ExerciseEntity> = exercises
        override suspend fun getById(id: Long): ExerciseEntity? = exercises.firstOrNull { it.id == id }
    }

    /** Keeps session rows and their sets in memory, enough for the resume (P0-1) and lazy-creation
     * (P0-2) rules: [findOpenSession] mirrors the Room query (unfinished, has sets, not stale). */
    private class FakeWorkoutRepository : WorkoutRepository {
        class SessionRow(val id: Long, val monthlyPlanDayId: Long?, val startedAtMillis: Long) {
            var completed = false
            var endedEarly = false
            val sets = mutableListOf<LoggedSet>()
        }

        var nextSessionId = 1L
        val sessions = mutableListOf<SessionRow>()
        val startedSources = mutableListOf<com.fitviet.app.domain.WorkoutSessionSource>()
        val startedAtMillis = mutableListOf<Long>()
        var completedAtMillis: Long? = null
        var completedNotes: String? = null
        val updatedSets = mutableListOf<LoggedSet>()
        val deletedSets = mutableListOf<Pair<Int, Int>>()
        var discardedSessionId: Long? = null
        val savedTemplates = mutableListOf<Pair<String, List<com.fitviet.app.data.repository.WorkoutTemplateDraftItem>>>()
        val templatesById = mutableMapOf<Long, com.fitviet.app.data.repository.WorkoutTemplateDetail>()
        val usedTemplateIds = mutableListOf<Long>()
        val previousSetsByExercise = mutableMapOf<Long, List<PlannedSet>>()
        val personalBestByExercise = mutableMapOf<Long, Double>()
        val loggedSets = mutableListOf<LoggedSet>()
        var completedSessionId: Long? = null
        var completedVolumeKg: Double? = null
        var completedDurationSeconds: Int? = null
        var startedMonthlyPlanDayId: Long? = null
        var logSetGate: CompletableDeferred<Unit>? = null

        val sessionCount: Int get() = sessions.size

        override suspend fun startSession(dayLabel: String, startedAtMillis: Long, monthlyPlanDayId: Long?, source: com.fitviet.app.domain.WorkoutSessionSource): Long {
            startedMonthlyPlanDayId = monthlyPlanDayId
            startedSources += source
            this.startedAtMillis += startedAtMillis
            val id = nextSessionId++
            sessions += SessionRow(id, monthlyPlanDayId, startedAtMillis)
            return id
        }

        override suspend fun logSet(sessionId: Long, set: LoggedSet) {
            logSetGate?.await()
            loggedSets += set
            sessions.firstOrNull { it.id == sessionId }?.sets?.add(set)
        }

        override suspend fun completeSession(sessionId: Long, completedAtMillis: Long, totalVolumeKg: Double, durationSeconds: Int, notes: String?) {
            completedSessionId = sessionId
            this.completedAtMillis = completedAtMillis
            completedNotes = notes
            completedVolumeKg = totalVolumeKg
            completedDurationSeconds = durationSeconds
            sessions.firstOrNull { it.id == sessionId }?.completed = true
        }

        override suspend fun findOpenSession(monthlyPlanDayId: Long, nowMillis: Long): OpenWorkoutSession? {
            val open = sessions
                .filter { it.monthlyPlanDayId == monthlyPlanDayId && !it.completed && it.sets.isNotEmpty() }
                .maxByOrNull { it.startedAtMillis } ?: return null
            if (open.startedAtMillis < nowMillis - WorkoutRepository.STALE_SESSION_MILLIS) {
                closeStaleSessions(nowMillis)
                return null
            }
            return OpenWorkoutSession(open.id, open.startedAtMillis, open.sets.sortedWith(compareBy({ it.exerciseOrder }, { it.setIndex })))
        }

        override suspend fun endSessionEarly(sessionId: Long) {
            sessions.firstOrNull { it.id == sessionId && !it.completed }?.let {
                it.completed = true
                it.endedEarly = true
            }
        }

        override suspend fun closeStaleSessions(nowMillis: Long) {
            sessions.filter { !it.completed && it.sets.isNotEmpty() && it.startedAtMillis < nowMillis - WorkoutRepository.STALE_SESSION_MILLIS }
                .forEach {
                    it.completed = true
                    it.endedEarly = true
                }
            sessions.removeAll { !it.completed && it.sets.isEmpty() }
        }

        // No test needs a real "personal best" signal — a fixed null keeps every program-day test
        // deterministic on ProgramDayWorkoutPlanner.DEFAULT_RECOMMENDED_WEIGHT_KG.
        override suspend fun getRecommendedWeight(exerciseId: Long, reps: Int): Double? = null

        // No test asserts on a specific streak number today — a fixed 0 keeps every
        // finishSession()-reaching test deterministic without needing real completed-session dates.
        var streakDaysToReturn = 0
        override suspend fun getCurrentWeekStreak(today: LocalDate): Int = streakDaysToReturn

        // Nothing in this test file exercises Exercise Detail's "Tiến bộ" tab — a fixed empty flow
        // keeps this fake minimal rather than tracking per-exercise history nobody here reads.
        override fun observeHistoryForExercise(exerciseId: Long): Flow<List<ExerciseHistoryEntry>> = flowOf(emptyList())

        // A fixed null keeps every other finishSession()-reaching test deterministic (no PR badge
        // unless a test opts in), same "fixed default, opt-in per test" shape as streakDaysToReturn.
        var personalRecordToReturn: SessionPersonalRecord? = null
        override suspend fun findSessionPersonalRecord(sessionId: Long): SessionPersonalRecord? = personalRecordToReturn

        override suspend fun updateLoggedSet(sessionId: Long, set: LoggedSet) {
            updatedSets += set
            sessions.firstOrNull { it.id == sessionId }?.sets?.let { list ->
                val index = list.indexOfLast { it.exerciseOrder == set.exerciseOrder && it.setIndex == set.setIndex }
                if (index >= 0) list[index] = set
            }
        }

        override suspend fun deleteLoggedSet(sessionId: Long, exerciseOrder: Int, setIndex: Int) {
            deletedSets += exerciseOrder to setIndex
            sessions.firstOrNull { it.id == sessionId }?.sets?.removeAll { it.exerciseOrder == exerciseOrder && it.setIndex == setIndex }
        }

        override suspend fun discardSession(sessionId: Long, nowMillis: Long) {
            discardedSessionId = sessionId
            sessions.removeAll { it.id == sessionId }
        }

        override suspend fun getPreviousSets(exerciseId: Long, excludeSessionId: Long?): List<PlannedSet> =
            previousSetsByExercise[exerciseId].orEmpty()

        override suspend fun getPersonalBestKg(exerciseId: Long, excludeSessionId: Long?): Double? = personalBestByExercise[exerciseId]

        override suspend fun getTemplate(templateId: Long): com.fitviet.app.data.repository.WorkoutTemplateDetail? = templatesById[templateId]

        override suspend fun saveTemplate(name: String, items: List<com.fitviet.app.data.repository.WorkoutTemplateDraftItem>, nowMillis: Long): Long {
            savedTemplates += name to items
            return savedTemplates.size.toLong()
        }

        override suspend fun markTemplateUsed(templateId: Long, nowMillis: Long) {
            usedTemplateIds += templateId
        }
    }

    /** Records what the ViewModel asks of the background rest alarm (P1-2). */
    private class FakeRestTimerAlarm : com.fitviet.app.reminders.RestTimerAlarm {
        val scheduled = mutableListOf<Pair<Long, String?>>()
        var cancelCount = 0
        override fun schedule(deadlineElapsedMillis: Long, nextLabel: String?) {
            scheduled += deadlineElapsedMillis to nextLabel
        }
        override fun cancel() {
            cancelCount++
        }
    }

    /** W1-B — records what the ViewModel sends to the live notification. */
    private class FakeLiveSink : com.fitviet.app.workoutlive.WorkoutLiveSink {
        val published = mutableListOf<com.fitviet.app.workoutlive.WorkoutLiveState>()
        var clearCount = 0
        var controls: com.fitviet.app.workoutlive.WorkoutRestControls? = null
        val last: com.fitviet.app.workoutlive.WorkoutLiveState? get() = published.lastOrNull()
        override fun publish(state: com.fitviet.app.workoutlive.WorkoutLiveState) {
            published += state
        }
        override fun clear() {
            clearCount++
        }
        override fun attachControls(owner: Any, controls: com.fitviet.app.workoutlive.WorkoutRestControls?) {
            this.controls = controls
        }
    }

    /** Fakes the two Dao dependencies a real [CommunityRepository] is constructed with below — its
     * own logic (author-identity lookup, post construction) runs unmodified in tests, only the Room
     * layer underneath it is faked. */
    private class FakeSettingsDao(private var settings: SettingsEntity = SettingsEntity()) : SettingsDao {
        override fun observe(): Flow<SettingsEntity?> = flowOf(settings)
        override suspend fun get(): SettingsEntity? = settings
        override suspend fun upsert(settings: SettingsEntity) {
            this.settings = settings
        }
    }

    private class FakeCommunityPostDao : CommunityPostDao {
        val inserted = mutableListOf<CommunityPostEntity>()
        override fun observeAll(): Flow<List<CommunityPostEntity>> = flowOf(emptyList())
        override suspend fun count(): Int = 0
        override suspend fun insertAll(posts: List<CommunityPostEntity>) {}
        override suspend fun insert(post: CommunityPostEntity): Long {
            // A real suspension point (unlike a body with no `yield`/real I/O, which a
            // TestDispatcher just runs to completion atomically) — needed so the "sharing twice"
            // test below can actually exercise two submitShareComposer() coroutines interleaving,
            // the exact scenario independent review found WorkoutViewModel wasn't guarding against.
            yield()
            inserted += post
            return inserted.size.toLong()
        }
        override suspend fun setLiked(id: Long, liked: Boolean) {}
        override suspend fun deleteAll() { inserted.clear() }
    }

    /** [days]/[exercisesByDay] fake a single monthly plan's persisted state, keyed by day id —
     * enough for [MonthlyPlanDayWorkoutPlanner.resolveDay] to run against without a real Room
     * database. Every other [MonthlyPlanRepository] method (regenerate/adaptive-scheduling/PR
     * hook) is untested surface here; this file only covers the live-session entry point Gate 63+
     * Phase 4 wires up, not the repository's own logic (already covered independently). */
    private class FakeMonthlyPlanRepository(
        private val days: Map<Long, MonthlyPlanDayEntity> = emptyMap(),
        private val exercisesByDay: Map<Long, List<MonthlyPlanExerciseEntity>> = emptyMap(),
        // Redesign Gate 1c — backs the no-arg entry point's resolution
        // (WorkoutViewModel.resolveTodaySessionAndStart), the same source Dashboard's Today card
        // reads. Defaults to NoPlan (the safest "nothing set up" default) so tests that don't care
        // about the no-arg path (the explicit monthlyPlanDayId tests below) don't need to
        // configure it.
        private val todayCard: TodayMonthlyPlanCard = TodayMonthlyPlanCard.NoPlan,
        // Redesign Gate 4b — backs WorkoutViewModel.readSessionPlanProgress()'s "Buổi N/M" read.
        // Null activePlanId (the default) makes that read resolve to null, matching every test
        // below that doesn't configure it — nothing else in this file calls observeActivePlanId/
        // observeWeeksForPlan/observeDaysForPlan, so this is a purely additive default.
        private val activePlanId: Long? = null,
        private val weeksForActivePlan: List<MonthlyPlanWeekEntity> = emptyList(),
        private val daysForActivePlan: List<MonthlyPlanDayEntity> = emptyList(),
    ) : MonthlyPlanRepository {
        val completedDayIds = mutableListOf<Long>()

        override fun observeTodaySession(today: LocalDate): Flow<TodayMonthlyPlanCard> = flowOf(todayCard)
        override fun observeActivePlanId(): Flow<Long?> = flowOf(activePlanId)
        override fun observePlan(planId: Long): Flow<MonthlyPlanEntity?> = flowOf(null)
        override fun observeWeeksForPlan(planId: Long): Flow<List<MonthlyPlanWeekEntity>> = flowOf(weeksForActivePlan)
        override fun observeDaysForPlan(planId: Long): Flow<List<MonthlyPlanDayEntity>> = flowOf(daysForActivePlan)
        override fun observeExercisesForDay(dayId: Long): Flow<List<MonthlyPlanExerciseEntity>> = flowOf(exercisesByDay[dayId].orEmpty())
        override fun observeLockedDayIds(planId: Long): Flow<Set<Long>> = flowOf(emptySet())
        // Reflects completedDayIds live (not a fixed emptySet()) so a test can complete a session
        // via onMonthlyPlanSessionCompleted and then see it counted by a later
        // readSessionPlanProgress() read within the same test. WorkoutViewModel isn't this
        // method's only production consumer (ProgramsViewModel reads it too), but no OTHER test in
        // this file exercises it — this fake is file-local, so the change is still safely additive.
        override fun observeCompletedDayIds(planId: Long): Flow<Set<Long>> = flowOf(completedDayIds.toSet())
        override fun observeDay(dayId: Long): Flow<MonthlyPlanDayEntity?> = flowOf(days[dayId])
        override fun observeIsDayLocked(dayId: Long): Flow<Boolean> = flowOf(false)
        override fun observeIsDayCompleted(dayId: Long): Flow<Boolean> = flowOf(false)
        override suspend fun getDay(dayId: Long): MonthlyPlanDayEntity? = days[dayId]
        override suspend fun generate(choices: MonthlyPlanUserChoices, today: LocalDate): Long = 0L
        override suspend fun regenerateDay(dayId: Long, today: LocalDate): RegenerateResult = RegenerateResult.NotFound
        override suspend fun regenerateWeek(weekId: Long, today: LocalDate): RegenerateResult = RegenerateResult.NotFound
        override suspend fun regenerateMonth(planId: Long, today: LocalDate): RegenerateResult = RegenerateResult.NotFound
        override suspend fun swapExercise(monthlyPlanExerciseId: Long, avoidEquipment: String?): RegenerateResult = RegenerateResult.NotFound
        override suspend fun findMissedDays(planId: Long, today: LocalDate): List<MonthlyPlanDayEntity> = emptyList()
        override suspend fun markMissed(dayIds: List<Long>) {}
        override suspend fun pushMissedDayToToday(dayId: Long, today: LocalDate): RegenerateResult = RegenerateResult.NotFound
        override suspend fun skipMissedDay(dayId: Long): RegenerateResult = RegenerateResult.NotFound
        override suspend fun swapTwoDays(dayIdA: Long, dayIdB: Long): RegenerateResult = RegenerateResult.NotFound
        override suspend fun onMonthlyPlanSessionCompleted(monthlyPlanDayId: Long) {
            completedDayIds += monthlyPlanDayId
        }
    }

    private fun testMonthlyPlanDay(
        id: Long,
        sessionType: String?,
        isRestDay: Boolean = false,
    ) = MonthlyPlanDayEntity(
        id = id,
        monthlyPlanWeekId = 1L,
        plannedEpochDay = 0L,
        effectiveEpochDay = 0L,
        dayOfWeek = 1,
        isRestDay = isRestDay,
        sessionType = sessionType,
        muscleGroupCodes = emptyList(),
        status = MonthlyPlanDayStatus.SCHEDULED.name,
    )

    private fun testMonthlyPlanExercise(
        dayId: Long,
        exerciseId: Long,
        orderIndex: Int = 0,
        targetSets: Int = 3,
        targetRepsMin: Int = 8,
        targetRepsMax: Int = 10,
        targetWeightKg: Double? = null,
        supersetGroup: String? = null,
    ) = MonthlyPlanExerciseEntity(
        id = orderIndex.toLong() + dayId * 100,
        monthlyPlanDayId = dayId,
        exerciseId = exerciseId,
        orderIndex = orderIndex,
        tier = "MAIN_COMPOUND",
        selectionReasonCode = "test",
        targetSets = targetSets,
        targetRepsMin = targetRepsMin,
        targetRepsMax = targetRepsMax,
        targetWeightKg = targetWeightKg,
        supersetGroup = supersetGroup,
    )

    private fun testExercise(id: Long, nameVi: String) = ExerciseEntity(
        id = id,
        nameVi = nameVi,
        nameEn = nameVi,
        gifAsset = "test.gif",
        primaryMuscle = "Test",
        secondaryMuscles = emptyList(),
        equipment = "Test",
        instructions = emptyList(),
        suggestedSetsMin = 3,
        suggestedSetsMax = 3,
        suggestedRepsMin = 8,
        suggestedRepsMax = 8,
        suggestedRestSeconds = 60,
        muscleGroupCode = MuscleGroup.CHEST.name,
        movementType = MovementType.COMPOUND.name,
        difficultyCode = ExerciseDifficulty.BEGINNER.name,
    )

    private val testExercises = listOf(
        testExercise(1, SeedExerciseNames.BENCH_PRESS),
        testExercise(2, SeedExerciseNames.SHOULDER_PRESS),
        testExercise(3, SeedExerciseNames.CABLE_FLY),
        testExercise(4, SeedExerciseNames.LATERAL_RAISE),
    )

    // Redesign Gate 1c — [Harness]'s default no-arg session used to reach a fixed curated demo
    // (WorkoutPlanSeed) via the now-deleted duration picker. It now resolves through the same
    // "Hit & Run" monthly-plan Today-session path a real no-arg entry (bottom-nav FAB) uses, via
    // [FakeMonthlyPlanRepository]'s `todayCard`. Same 4-exercise/3-block shape as the old curated
    // demo (straight bench, straight shoulder, cable-fly+lateral-raise superset) so the bulk of the
    // block-by-block assertions below didn't need to change, just how the session gets created.
    private val DEMO_DAY_ID = 1L

    private fun demoExercises() = listOf(
        testMonthlyPlanExercise(dayId = DEMO_DAY_ID, exerciseId = 1L, orderIndex = 0, targetSets = 4, targetRepsMin = 8, targetRepsMax = 8, targetWeightKg = 40.0),
        testMonthlyPlanExercise(dayId = DEMO_DAY_ID, exerciseId = 2L, orderIndex = 1, targetSets = 3, targetRepsMin = 10, targetRepsMax = 10, targetWeightKg = 16.0),
        testMonthlyPlanExercise(dayId = DEMO_DAY_ID, exerciseId = 3L, orderIndex = 2, targetSets = 3, targetRepsMin = 12, targetRepsMax = 12, targetWeightKg = 15.0, supersetGroup = "SS1"),
        testMonthlyPlanExercise(dayId = DEMO_DAY_ID, exerciseId = 4L, orderIndex = 3, targetSets = 3, targetRepsMin = 15, targetRepsMax = 15, targetWeightKg = 8.0, supersetGroup = "SS1"),
    )

    private fun demoMonthlyPlanRepository() = FakeMonthlyPlanRepository(
        days = mapOf(DEMO_DAY_ID to testMonthlyPlanDay(id = DEMO_DAY_ID, sessionType = "Đẩy")),
        exercisesByDay = mapOf(DEMO_DAY_ID to demoExercises()),
        todayCard = TodayMonthlyPlanCard.Training(dayId = DEMO_DAY_ID, sessionType = "Đẩy", exerciseCount = 4, estimatedDurationMinutes = 30),
    )

    private inner class Harness(
        val workoutRepository: FakeWorkoutRepository = FakeWorkoutRepository(),
        val wallClockMillis: () -> Long = { WALL_CLOCK_START_MILLIS },
        val restTimerAlarm: FakeRestTimerAlarm = FakeRestTimerAlarm(),
        val launch: WorkoutLaunch = WorkoutLaunch(),
        val liveSink: FakeLiveSink = FakeLiveSink(),
    ) {
        val clock = FakeClock()
        val communityPostDao = FakeCommunityPostDao()
        val monthlyPlanRepository = demoMonthlyPlanRepository()
        val viewModel = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = workoutRepository,
            communityRepository = CommunityRepository(communityPostDao, FakeSettingsDao()),
            monthlyPlanRepository = monthlyPlanRepository,
            databaseReady = CompletableDeferred(Unit),
            elapsedRealtimeMillis = clock::now,
            currentTimeMillis = wallClockMillis,
            restTimerAlarm = restTimerAlarm,
            launch = launch,
            liveSink = liveSink,
        )

        init {
            // Unlike the old duration-picker flow, resolution isn't behind a debounced user action
            // (loadInitialSession() runs straight from ViewModel init), so there's no starting
            // timestamp to burn past here before the first real test action.
            testDispatcher.scheduler.runCurrent()
        }

        /** Advances the debounce clock so the next action isn't silently dropped by the previous one. */
        fun tick() {
            clock.advance()
            testDispatcher.scheduler.runCurrent()
        }

        /** Must run as the last statement of every test that reaches this Harness's constructor
         * (i.e. every test below except the no-arg-resolution outcome tests that never start a
         * session) — see [cancelTickerToAvoidRunTestHang]'s doc for why. */
        fun finish() = viewModel.cancelTickerToAvoidRunTestHang()
    }

    // ---- Redesign Gate 1c: single session entry point (replaces Gate 10's duration picker) ----

    @Test
    fun `no active plan lands on AwaitingPlanGeneration`() = runTest(testDispatcher) {
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = FakeWorkoutRepository(),
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = FakeMonthlyPlanRepository(), // todayCard defaults to NoPlan
            databaseReady = CompletableDeferred(Unit),
        )
        testDispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertEquals(WorkoutPhase.AwaitingPlanGeneration, state.phase)
        assertTrue(state.blocks.isEmpty())
    }

    @Test
    fun `a rest day lands on NoSessionToday with REST_DAY`() = runTest(testDispatcher) {
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = FakeWorkoutRepository(),
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = FakeMonthlyPlanRepository(todayCard = TodayMonthlyPlanCard.RestDay),
            databaseReady = CompletableDeferred(Unit),
        )
        testDispatcher.scheduler.runCurrent()

        assertEquals(WorkoutPhase.NoSessionToday(NoSessionReason.REST_DAY), vm.uiState.value.phase)
    }

    @Test
    fun `a training day that resolves to zero exercises lands on NoSessionToday with UNAVAILABLE`() = runTest(testDispatcher) {
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = FakeWorkoutRepository(),
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = FakeMonthlyPlanRepository(
                todayCard = TodayMonthlyPlanCard.Unavailable(dayId = 5L, sessionType = "Đẩy"),
            ),
            databaseReady = CompletableDeferred(Unit),
        )
        testDispatcher.scheduler.runCurrent()

        assertEquals(WorkoutPhase.NoSessionToday(NoSessionReason.UNAVAILABLE), vm.uiState.value.phase)
    }

    @Test
    fun `a finished plan lands on NoSessionToday with PLAN_FINISHED`() = runTest(testDispatcher) {
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = FakeWorkoutRepository(),
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = FakeMonthlyPlanRepository(todayCard = TodayMonthlyPlanCard.PlanFinished),
            databaseReady = CompletableDeferred(Unit),
        )
        testDispatcher.scheduler.runCurrent()

        assertEquals(WorkoutPhase.NoSessionToday(NoSessionReason.PLAN_FINISHED), vm.uiState.value.phase)
    }

    @Test
    fun `a training day resolves through observeTodaySession straight into logging`() = runTest(testDispatcher) {
        val h = Harness()
        val state = h.viewModel.uiState.value

        assertEquals(WorkoutPhase.StraightLog, state.phase)
        assertEquals("Đẩy", state.dayLabel)
        assertEquals(3, state.blocks.size) // bench, shoulder, superset(cable fly + lateral raise)
        assertEquals(0, h.workoutRepository.sessionCount) // P0-2: no row until a set is logged
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        assertEquals(1, h.workoutRepository.sessionCount) // the first set created the session row
        assertEquals(DEMO_DAY_ID, h.workoutRepository.startedMonthlyPlanDayId) // carrying the regenerate-lock FK
        h.finish()
    }

    @Test
    fun `initial state starts on block 0 with the first planned set`() = runTest(testDispatcher) {
        val h = Harness()
        val state = h.viewModel.uiState.value

        assertEquals(WorkoutPhase.StraightLog, state.phase)
        assertEquals(0, state.currentBlockIndex)
        assertEquals(0, state.currentSetIndex)
        assertEquals(40.0, state.editableWeightKg, 0.0)
        assertEquals(8, state.editableReps)
        h.finish()
    }

    @Test
    fun `completing a non-final set starts rest with the next set's planned values`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()

        val state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightRest, state.phase)
        assertEquals(1, state.currentSetIndex)
        assertEquals(60, state.restSecondsRemaining)
        assertEquals(40.0, state.editableWeightKg, 0.0) // bench press set 2 is also 40kg×8 in the plan
        assertEquals(1, h.workoutRepository.loggedSets.size)
        h.finish()
    }

    @Test
    fun `rest timer auto-returns to log when it reaches zero`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()

        testDispatcher.scheduler.advanceTimeBy(60_000)
        testDispatcher.scheduler.runCurrent()

        assertEquals(WorkoutPhase.StraightLog, h.viewModel.uiState.value.phase)
        h.finish()
    }

    @Test
    fun `rest is still counting down before 60 seconds pass`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()

        testDispatcher.scheduler.advanceTimeBy(30_000)
        testDispatcher.scheduler.runCurrent()

        val state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightRest, state.phase)
        assertEquals(30, state.restSecondsRemaining)
        h.finish()
    }

    @Test
    fun `skip rest returns to log immediately`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        h.tick()

        h.viewModel.skipRest()
        testDispatcher.scheduler.runCurrent()

        val state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightLog, state.phase)
        assertEquals(0, state.restSecondsRemaining)
        h.finish()
    }

    @Test
    fun `add rest extends the countdown by 15 seconds without changing phase`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()

        h.viewModel.addRest()
        testDispatcher.scheduler.runCurrent()

        assertEquals(75, h.viewModel.uiState.value.restSecondsRemaining)
        assertEquals(WorkoutPhase.StraightRest, h.viewModel.uiState.value.phase)
        h.finish()
    }

    @Test
    fun `completing the final set of a block starts rest pending a hand-off to the next block`() = runTest(testDispatcher) {
        val h = Harness()
        // Bench press has 4 planned sets: complete all, skipping rest between each.
        repeat(3) {
            h.viewModel.completeCurrentSet()
            testDispatcher.scheduler.runCurrent()
            h.tick()
            h.viewModel.skipRest()
            testDispatcher.scheduler.runCurrent()
            h.tick()
        }
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()

        val state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightRest, state.phase)
        assertEquals(1, state.pendingNextBlockIndex) // shoulder press, the next block
        assertEquals(0, state.currentBlockIndex) // not advanced yet — only rest has started
        assertEquals(4, state.loggedSetsThisExercise.size)
        assertEquals(4, h.workoutRepository.loggedSets.size)
        h.finish()
    }

    @Test
    fun `skipping the inter-exercise rest hands off to the next block's log screen`() = runTest(testDispatcher) {
        val h = Harness()
        repeat(3) {
            h.viewModel.completeCurrentSet()
            testDispatcher.scheduler.runCurrent()
            h.tick()
            h.viewModel.skipRest()
            testDispatcher.scheduler.runCurrent()
            h.tick()
        }
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        h.tick()

        h.viewModel.skipRest()
        testDispatcher.scheduler.runCurrent()

        val state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightLog, state.phase)
        assertEquals(1, state.currentBlockIndex)
        assertEquals(0, state.currentSetIndex)
        assertEquals(null, state.pendingNextBlockIndex)
        assertTrue(state.loggedSetsThisExercise.isEmpty()) // reset for the new block
        h.finish()
    }

    @Test
    fun `the inter-exercise rest timer auto-hands-off to the next block when it reaches zero`() = runTest(testDispatcher) {
        val h = Harness()
        repeat(3) {
            h.viewModel.completeCurrentSet()
            testDispatcher.scheduler.runCurrent()
            h.tick()
            h.viewModel.skipRest()
            testDispatcher.scheduler.runCurrent()
            h.tick()
        }
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()

        testDispatcher.scheduler.advanceTimeBy(60_000)
        testDispatcher.scheduler.runCurrent()

        val state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightLog, state.phase)
        assertEquals(1, state.currentBlockIndex)
        assertEquals(null, state.pendingNextBlockIndex)
        h.finish()
    }

    @Test
    fun `advancing past the last block finishes the session`() = runTest(testDispatcher) {
        val h = Harness()
        advanceThroughEntireSession(h)

        val state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.SessionFinished, state.phase)
        assertEquals(1L, h.workoutRepository.completedSessionId)
        assertTrue(h.workoutRepository.completedVolumeKg!! > 0.0)
        h.finish()
    }

    // ---- Gate 40: workout-share ----

    @Test
    fun `finishing a session computes and stores the streak from the workout repository`() = runTest(testDispatcher) {
        val h = Harness()
        h.workoutRepository.streakDaysToReturn = 5
        advanceThroughEntireSession(h)

        assertEquals(5, h.viewModel.uiState.value.sessionStreakDays)
        h.finish()
    }

    // ---- Gate 6d: PR badge ----

    @Test
    fun `finishing a session with a personal record formats the pre-set PR badge text`() = runTest(testDispatcher) {
        val h = Harness()
        h.workoutRepository.personalRecordToReturn = SessionPersonalRecord(exerciseId = 1L, exerciseName = "Kéo xô", weightKg = 25.0)
        advanceThroughEntireSession(h)

        assertEquals("PR MỚI · KÉO XÔ 25 KG", h.viewModel.uiState.value.sessionPrBadgeText)
        h.finish()
    }

    @Test
    fun `finishing a session with no personal record leaves the badge null`() = runTest(testDispatcher) {
        val h = Harness()
        advanceThroughEntireSession(h)

        assertEquals(null, h.viewModel.uiState.value.sessionPrBadgeText)
        h.finish()
    }

    @Test
    fun `the session's PR badge text is what actually gets posted`() = runTest(testDispatcher) {
        val h = Harness()
        h.workoutRepository.personalRecordToReturn = SessionPersonalRecord(exerciseId = 1L, exerciseName = "Deadlift", weightKg = 110.0)
        advanceThroughEntireSession(h)

        h.viewModel.openShareComposer()
        h.viewModel.submitShareComposer()
        testDispatcher.scheduler.runCurrent()

        val post = h.communityPostDao.inserted.single()
        assertEquals("PR MỚI · DEADLIFT 110 KG", post.badgeText)
        h.finish()
    }

    @Test
    fun `sharing a finished session creates a real community post from the session summary`() = runTest(testDispatcher) {
        val h = Harness()
        h.workoutRepository.streakDaysToReturn = 3
        advanceThroughEntireSession(h)
        val state = h.viewModel.uiState.value

        h.viewModel.openShareComposer()
        h.viewModel.submitShareComposer()
        testDispatcher.scheduler.runCurrent()

        assertEquals(1, h.communityPostDao.inserted.size)
        val post = h.communityPostDao.inserted.single()
        assertEquals(CommunityPostType.WORKOUT_SHARE, post.postType)
        assertEquals(state.dayLabel, post.dayLabel)
        assertEquals(state.sessionElapsedSeconds, post.durationSeconds)
        assertEquals(state.sessionTotalVolumeKg, post.totalVolumeKg)
        assertEquals(3, post.streakDays)
        // Gate 6c — an untouched composer submits with its own defaults: empty draft text (so
        // shareWorkout()'s fallback copy lands in bodyText) and category pre-selected to PROGRESS
        // ("Tiến bộ", the mock's own pre-selected pill).
        assertEquals("Vừa hoàn thành buổi tập!", post.bodyText)
        assertEquals(CommunityPostType.PROGRESS, post.category)
        assertEquals("", post.timeLabel)
        assertTrue(post.createdAtMillis != null)
        assertTrue(h.viewModel.uiState.value.sessionShared)
        assertFalse(h.viewModel.uiState.value.isShareComposerOpen)
        h.finish()
    }

    @Test
    fun `opening the composer again after a real post already went through does not reopen it`() = runTest(testDispatcher) {
        val h = Harness()
        advanceThroughEntireSession(h)

        h.viewModel.openShareComposer()
        h.viewModel.submitShareComposer()
        testDispatcher.scheduler.runCurrent()
        assertTrue(h.viewModel.uiState.value.sessionShared)
        assertFalse(h.viewModel.uiState.value.isShareComposerOpen)

        h.viewModel.openShareComposer()

        assertFalse(h.viewModel.uiState.value.isShareComposerOpen)
        assertEquals(1, h.communityPostDao.inserted.size)
        h.finish()
    }

    @Test
    fun `the composer's own draft text and category are what actually get posted`() = runTest(testDispatcher) {
        val h = Harness()
        advanceThroughEntireSession(h)

        h.viewModel.openShareComposer()
        h.viewModel.updateShareComposerText("  Buổi tập tốt nhất tuần này!  ")
        h.viewModel.selectShareComposerCategory(CommunityPostType.QA)
        h.viewModel.submitShareComposer()
        testDispatcher.scheduler.runCurrent()

        val post = h.communityPostDao.inserted.single()
        assertEquals("Buổi tập tốt nhất tuần này!", post.bodyText)
        assertEquals(CommunityPostType.QA, post.category)
        assertEquals(CommunityPostType.WORKOUT_SHARE, post.postType)
        h.finish()
    }

    @Test
    fun `closing the composer discards the draft and does not post`() = runTest(testDispatcher) {
        val h = Harness()
        advanceThroughEntireSession(h)

        h.viewModel.openShareComposer()
        h.viewModel.updateShareComposerText("draft that should never be posted")
        h.viewModel.closeShareComposer()
        testDispatcher.scheduler.runCurrent()

        assertEquals(0, h.communityPostDao.inserted.size)
        assertFalse(h.viewModel.uiState.value.isShareComposerOpen)
        assertFalse(h.viewModel.uiState.value.sessionShared)
        assertEquals("", h.viewModel.uiState.value.shareComposerText)
        assertEquals(CommunityPostType.PROGRESS, h.viewModel.uiState.value.shareComposerCategory)
        h.finish()
    }

    @Test
    fun `sharing twice back-to-back before either coroutine resumes only creates one post`() = runTest(testDispatcher) {
        val h = Harness()
        advanceThroughEntireSession(h)
        h.viewModel.openShareComposer()

        // Deliberately no scheduler.runCurrent() between these two calls — both submitShareComposer()
        // invocations happen on this (single) calling thread before either launched coroutine has
        // had a chance to run at all. FakeCommunityPostDao.insert's yield() then lets the two
        // resulting coroutines genuinely interleave once the scheduler does run, reproducing the
        // exact race independent review found: without a synchronous check-and-set in
        // submitShareComposer() (fixed after that review, for the original shareToCommunity() this
        // replaced), this would insert two posts.
        h.viewModel.submitShareComposer()
        h.viewModel.submitShareComposer()
        testDispatcher.scheduler.runCurrent()

        assertEquals(1, h.communityPostDao.inserted.size)
        h.finish()
    }

    @Test
    fun `superset completing A moves to B with B's planned values, no rest between them`() = runTest(testDispatcher) {
        val h = Harness()
        advanceToSupersetBlock(h)

        val before = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.SupersetWork, before.phase)
        assertEquals(0, before.supersetSub)
        assertEquals(15.0, before.editableWeightKg, 0.0) // cable fly plan

        h.viewModel.supersetNext()
        testDispatcher.scheduler.runCurrent()

        val after = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.SupersetWork, after.phase) // no rest between A and B
        assertEquals(1, after.supersetSub)
        assertEquals(8.0, after.editableWeightKg, 0.0) // lateral raise plan
        h.finish()
    }

    @Test
    fun `superset completing B before the last round starts superset rest`() = runTest(testDispatcher) {
        val h = Harness()
        advanceToSupersetBlock(h)

        h.viewModel.supersetNext() // A -> B
        testDispatcher.scheduler.runCurrent()
        h.tick()
        h.viewModel.supersetNext() // B -> rest (round 1 of 3)
        testDispatcher.scheduler.runCurrent()

        val state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.SupersetRest, state.phase)
        assertEquals(60, state.supersetRestSecondsRemaining)
        h.finish()
    }

    @Test
    fun `superset rest auto-advances to the next round`() = runTest(testDispatcher) {
        val h = Harness()
        advanceToSupersetBlock(h)

        h.viewModel.supersetNext()
        testDispatcher.scheduler.runCurrent()
        h.tick()
        h.viewModel.supersetNext()
        testDispatcher.scheduler.runCurrent()

        testDispatcher.scheduler.advanceTimeBy(60_000)
        testDispatcher.scheduler.runCurrent()

        val state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.SupersetWork, state.phase)
        assertEquals(2, state.supersetRound)
        assertEquals(0, state.supersetSub)
        assertEquals(15.0, state.editableWeightKg, 0.0) // back to A's planned values for the new round
        h.finish()
    }

    @Test
    fun `superset finishing the last round's B goes to SupersetBlockDone`() = runTest(testDispatcher) {
        val h = Harness()
        advanceToSupersetBlock(h)
        repeat(2) { completeSupersetRound(h) } // rounds 1 and 2

        // Round 3 (last): A then B, no rest expected after.
        h.viewModel.supersetNext()
        testDispatcher.scheduler.runCurrent()
        h.tick()
        h.viewModel.supersetNext()
        testDispatcher.scheduler.runCurrent()

        val state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.SupersetBlockDone, state.phase)
        assertEquals(4, state.supersetRound) // totalRounds + 1
        h.finish()
    }

    @Test
    fun `a duplicate action within the debounce window is ignored`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.completeCurrentSet()
        h.viewModel.completeCurrentSet() // fired immediately after, clock hasn't advanced
        testDispatcher.scheduler.runCurrent()

        assertEquals(1, h.workoutRepository.loggedSets.size)
        assertEquals(1, h.viewModel.uiState.value.currentSetIndex)
        h.finish()
    }

    // Review finding (Gate 4a-i, MEDIUM-3) — the debounce guard alone does NOT protect the
    // session-final tap: finishSession() awaits Room round-trips before `phase` flips away from
    // StraightLog, so a second tap landing after the debounce window has cleared (but before those
    // awaits resolve) would still pass the `phase == StraightLog` check. This test proves
    // `finishInFlight` is what actually closes that window, not the phase guard — the middle
    // assertion (phase is still StraightLog) is what makes this a real regression test rather than
    // a tautology: remove `finishInFlight` and this still passes up to that line, but
    // `loggedSets.size` becomes 2.
    @Test
    fun `a second session-final tap after the debounce window clears cannot log the set twice`() = runTest(testDispatcher) {
        val monthlyPlanRepository = FakeMonthlyPlanRepository(
            days = mapOf(7L to testMonthlyPlanDay(id = 7L, sessionType = "Push")),
            exercisesByDay = mapOf(7L to listOf(testMonthlyPlanExercise(dayId = 7L, exerciseId = 1L, targetSets = 1, targetRepsMin = 8, targetRepsMax = 8))),
        )
        // Holds the final set's Room insert open, so finishSession() stays suspended on its join
        // and `phase` is still StraightLog when the second tap lands — the exact window
        // finishInFlight owns.
        val workoutRepository = FakeWorkoutRepository().apply { logSetGate = CompletableDeferred() }
        val clock = FakeClock()
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = workoutRepository,
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = monthlyPlanRepository,
            databaseReady = CompletableDeferred(Unit),
            monthlyPlanDayId = 7L,
            elapsedRealtimeMillis = clock::now,
        )
        testDispatcher.scheduler.runCurrent()

        vm.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        // Load-bearing: proves the phase guard alone would NOT reject the second tap below.
        assertEquals(WorkoutPhase.StraightLog, vm.uiState.value.phase)

        clock.advance(5_000) // debounce window long since cleared
        vm.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        assertEquals(1, vm.uiState.value.sessionTotalSets)

        workoutRepository.logSetGate?.complete(Unit)
        testDispatcher.scheduler.runCurrent()

        assertEquals(1, workoutRepository.loggedSets.size)
        assertEquals(WorkoutPhase.SessionFinished, vm.uiState.value.phase)
        vm.cancelTickerToAvoidRunTestHang()
    }

    @Test
    fun `reps floor at 1, matching the mock's Math_max(1, reps)`() = runTest(testDispatcher) {
        val h = Harness()
        repeat(20) { h.viewModel.adjustEditableReps(-1) }

        assertEquals(1, h.viewModel.uiState.value.editableReps)

        h.viewModel.adjustEditableReps(-5)
        assertEquals(1, h.viewModel.uiState.value.editableReps)
        h.finish()
    }

    @Test
    fun `reset re-resolves today's session and starts a fresh one at block 0`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        h.tick()

        h.viewModel.resetWorkout()
        testDispatcher.scheduler.runCurrent()

        val state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightLog, state.phase)
        assertEquals(0, state.currentBlockIndex)
        assertEquals(0, state.currentSetIndex)
        // The interrupted session was closed as ended early; the fresh one gets its row on its first set.
        assertTrue(h.workoutRepository.sessions.single().endedEarly)
        h.tick()
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        assertEquals(2, h.workoutRepository.sessionCount)
        h.finish()
    }

    @Test
    fun `a changed weight carries over to the next set while reps go back to the plan`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.setEditableWeight(42.5)
        h.viewModel.adjustEditableReps(2)
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()

        val state = h.viewModel.uiState.value
        assertEquals(1, state.currentSetIndex)
        assertEquals(42.5, state.editableWeightKg, 0.0)
        assertEquals(8, state.editableReps)
        h.finish()
    }

    @Test
    fun `ascending sets get heavier with fewer reps, and go on from what was really lifted`() = runTest(testDispatcher) {
        val clock = FakeClock()
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = FakeWorkoutRepository(),
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = demoMonthlyPlanRepository(),
            databaseReady = CompletableDeferred(Unit),
            elapsedRealtimeMillis = clock::now,
            useAscendingSets = { true },
        )
        testDispatcher.scheduler.runCurrent()
        // Bench press is planned as 4 x 8 at 40 kg.
        val bench = (vm.uiState.value.blocks.first() as WorkoutBlockPlan.Straight).plan
        assertEquals(
            listOf(PlannedSet(35.0, 13), PlannedSet(37.5, 10), PlannedSet(40.0, 8), PlannedSet(42.5, 5)),
            bench.plannedSets,
        )
        assertEquals(35.0, vm.uiState.value.editableWeightKg, 0.0)

        // Done as suggested: the plan stands.
        vm.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        assertEquals(37.5, vm.uiState.value.editableWeightKg, 0.0)
        assertEquals(10, vm.uiState.value.editableReps)
        clock.advance()
        vm.skipRest()
        clock.advance()

        // Done heavier: the two sets left follow from it, and the suggestion on screen with them.
        vm.setEditableWeight(50.0)
        vm.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        assertEquals(52.5, vm.uiState.value.editableWeightKg, 0.0)
        assertEquals(8, vm.uiState.value.editableReps)
        assertEquals(
            listOf(PlannedSet(35.0, 13), PlannedSet(50.0, 10), PlannedSet(52.5, 8), PlannedSet(55.0, 6)),
            (vm.uiState.value.blocks.first() as WorkoutBlockPlan.Straight).plan.plannedSets,
        )
        vm.cancelTickerToAvoidRunTestHang()
    }

    // ---- Direct weight/reps entry ----

    @Test
    fun `direct weight entry snaps to the nearest half kilo and clamps to the supported range`() = runTest(testDispatcher) {
        val h = Harness()

        h.viewModel.setEditableWeight(42.5)
        assertEquals(42.5, h.viewModel.uiState.value.editableWeightKg, 0.0)

        h.viewModel.setEditableWeight(42.3) // nearer 42.5 than 42.0
        assertEquals(42.5, h.viewModel.uiState.value.editableWeightKg, 0.0)

        h.viewModel.setEditableWeight(42.2) // nearer 42.0 than 42.5
        assertEquals(42.0, h.viewModel.uiState.value.editableWeightKg, 0.0)

        h.viewModel.setEditableWeight(-5.0)
        assertEquals(0.0, h.viewModel.uiState.value.editableWeightKg, 0.0) // bodyweight floor, same as the stepper's

        h.viewModel.setEditableWeight(5_000.0)
        assertEquals(999.5, h.viewModel.uiState.value.editableWeightKg, 0.0)

        h.viewModel.setEditableWeight(Double.NaN) // nothing sensible to store — ignored
        assertEquals(999.5, h.viewModel.uiState.value.editableWeightKg, 0.0)

        h.viewModel.adjustEditableWeight(2.5) // the stepper shares the same ceiling
        assertEquals(999.5, h.viewModel.uiState.value.editableWeightKg, 0.0)
        h.finish()
    }

    @Test
    fun `direct reps entry clamps between 1 and 999`() = runTest(testDispatcher) {
        val h = Harness()

        h.viewModel.setEditableReps(12)
        assertEquals(12, h.viewModel.uiState.value.editableReps)

        h.viewModel.setEditableReps(0)
        assertEquals(1, h.viewModel.uiState.value.editableReps)

        h.viewModel.setEditableReps(-3)
        assertEquals(1, h.viewModel.uiState.value.editableReps)

        h.viewModel.setEditableReps(5_000)
        assertEquals(999, h.viewModel.uiState.value.editableReps)

        h.viewModel.adjustEditableReps(1) // the stepper shares the same ceiling
        assertEquals(999, h.viewModel.uiState.value.editableReps)
        h.finish()
    }

    @Test
    fun `directly entered weight and reps are what the completed set logs`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.setEditableWeight(52.5)
        h.viewModel.setEditableReps(6)

        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()

        val logged = h.workoutRepository.loggedSets.single()
        assertEquals(52.5, logged.weightKg, 0.0)
        assertEquals(6, logged.reps)
        h.finish()
    }

    // ---- Clock-based timers (rest countdown + elapsed time survive a device sleep) ----

    @Test
    fun `rest countdown follows the clock across a device sleep instead of counting ticks`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()

        // The device sleeps 45 s: elapsedRealtime moves on, but the uptime-based delay() the timer
        // is parked in doesn't — only 1 s of scheduler (uptime) time passes before its next tick.
        h.clock.advance(45_000)
        testDispatcher.scheduler.advanceTimeBy(1_000)
        testDispatcher.scheduler.runCurrent()

        assertEquals(WorkoutPhase.StraightRest, h.viewModel.uiState.value.phase)
        assertEquals(14, h.viewModel.uiState.value.restSecondsRemaining) // 60 - 45 asleep - 1 awake

        // A second sleep that outlasts the rest: the very next tick ends it rather than resuming
        // the count from where it was frozen.
        h.clock.advance(60_000)
        testDispatcher.scheduler.advanceTimeBy(1_000)
        testDispatcher.scheduler.runCurrent()

        assertEquals(WorkoutPhase.StraightLog, h.viewModel.uiState.value.phase)
        assertEquals(0, h.viewModel.uiState.value.restSecondsRemaining)
        h.finish()
    }

    @Test
    fun `session elapsed time is read from the clock, so time spent asleep is counted`() = runTest(testDispatcher) {
        val h = Harness()

        h.clock.advance(120_000) // two minutes asleep, no ticks delivered
        testDispatcher.scheduler.advanceTimeBy(1_000)
        testDispatcher.scheduler.runCurrent()

        assertEquals(121, h.viewModel.uiState.value.sessionElapsedSeconds)
        h.finish()
    }

    @Test
    fun `finishing persists the clock's elapsed time even if the ticker had not caught up yet`() = runTest(testDispatcher) {
        val monthlyPlanRepository = FakeMonthlyPlanRepository(
            days = mapOf(7L to testMonthlyPlanDay(id = 7L, sessionType = "Push")),
            exercisesByDay = mapOf(7L to listOf(testMonthlyPlanExercise(dayId = 7L, exerciseId = 1L, targetSets = 1, targetRepsMin = 8, targetRepsMax = 8))),
        )
        val workoutRepository = FakeWorkoutRepository()
        val clock = FakeClock()
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = workoutRepository,
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = monthlyPlanRepository,
            databaseReady = CompletableDeferred(Unit),
            monthlyPlanDayId = 7L,
            elapsedRealtimeMillis = clock::now,
        )
        testDispatcher.scheduler.runCurrent()

        // 90 s pass on the clock with no scheduler time, so the header's ticker still reads 0.
        clock.advance(90_000)
        assertEquals(0, vm.uiState.value.sessionElapsedSeconds)

        vm.completeCurrentSet() // this day's only set, so it finishes the session
        testDispatcher.scheduler.runCurrent()

        assertEquals(WorkoutPhase.SessionFinished, vm.uiState.value.phase)
        assertEquals(90, workoutRepository.completedDurationSeconds)
        assertEquals(90, vm.uiState.value.sessionElapsedSeconds) // the finished screen shows the same value
        vm.cancelTickerToAvoidRunTestHang()
    }

    @Test
    fun `add rest outside a rest phase does nothing`() = runTest(testDispatcher) {
        val h = Harness()

        h.viewModel.addRest()
        h.viewModel.addSupersetRest()

        val state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightLog, state.phase)
        assertEquals(0, state.restSecondsRemaining)
        assertEquals(0, state.supersetRestSecondsRemaining)
        h.finish()
    }

    @Test
    fun `add superset rest extends the superset countdown by 15 seconds`() = runTest(testDispatcher) {
        val h = Harness()
        advanceToSupersetBlock(h)
        h.viewModel.supersetNext() // A -> B
        testDispatcher.scheduler.runCurrent()
        h.tick()
        h.viewModel.supersetNext() // B -> rest
        testDispatcher.scheduler.runCurrent()

        h.viewModel.addSupersetRest()
        testDispatcher.scheduler.runCurrent()

        assertEquals(WorkoutPhase.SupersetRest, h.viewModel.uiState.value.phase)
        assertEquals(75, h.viewModel.uiState.value.supersetRestSecondsRemaining)

        // The extension is real time on the deadline, not just a bumped number: the original 60 s
        // is no longer enough to end the rest, the full 75 s is.
        testDispatcher.scheduler.advanceTimeBy(60_000)
        testDispatcher.scheduler.runCurrent()
        assertEquals(WorkoutPhase.SupersetRest, h.viewModel.uiState.value.phase)
        assertEquals(15, h.viewModel.uiState.value.supersetRestSecondsRemaining)

        testDispatcher.scheduler.advanceTimeBy(15_000)
        testDispatcher.scheduler.runCurrent()
        assertEquals(WorkoutPhase.SupersetWork, h.viewModel.uiState.value.phase)
        h.finish()
    }

    // ---- Configurable rest length ----

    @Test
    fun `rest timers start from the injected rest length instead of the 60 second default`() = runTest(testDispatcher) {
        val clock = FakeClock()
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = FakeWorkoutRepository(),
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = demoMonthlyPlanRepository(),
            databaseReady = CompletableDeferred(Unit),
            elapsedRealtimeMillis = clock::now,
            defaultRestSeconds = { 90 },
        )
        testDispatcher.scheduler.runCurrent()
        assertEquals(90, vm.uiState.value.sessionRestSeconds)

        vm.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        assertEquals(90, vm.uiState.value.restSecondsRemaining)

        testDispatcher.scheduler.advanceTimeBy(60_000)
        testDispatcher.scheduler.runCurrent()
        assertEquals(WorkoutPhase.StraightRest, vm.uiState.value.phase) // the old hardcoded 60 s would have ended here
        assertEquals(30, vm.uiState.value.restSecondsRemaining)

        testDispatcher.scheduler.advanceTimeBy(30_000)
        testDispatcher.scheduler.runCurrent()
        assertEquals(WorkoutPhase.StraightLog, vm.uiState.value.phase)
        vm.cancelTickerToAvoidRunTestHang()
    }

    @Test
    fun `an out-of-range injected rest length is clamped rather than used as-is`() = runTest(testDispatcher) {
        val clock = FakeClock()
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = FakeWorkoutRepository(),
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = demoMonthlyPlanRepository(),
            databaseReady = CompletableDeferred(Unit),
            elapsedRealtimeMillis = clock::now,
            defaultRestSeconds = { 0 }, // would otherwise flash the rest screen for a single frame
        )
        testDispatcher.scheduler.runCurrent()

        assertEquals(5, vm.uiState.value.sessionRestSeconds)
        vm.cancelTickerToAvoidRunTestHang()
    }

    // ---- PR-bump hook on the no-arg ("today") route ----

    // The hook used to be keyed on the constructor's monthlyPlanDayId, which is null on this route
    // (the Harness builds the ViewModel without one, exactly like the bottom-nav FAB does) — so a
    // session resolved through observeTodaySession finished without ever bumping future targets.
    @Test
    fun `finishing a session started through the no-arg today route runs the PR-bump hook for the resolved day`() = runTest(testDispatcher) {
        val h = Harness()
        advanceThroughEntireSession(h)

        assertEquals(WorkoutPhase.SessionFinished, h.viewModel.uiState.value.phase)
        assertEquals(listOf(DEMO_DAY_ID), h.monthlyPlanRepository.completedDayIds)
        h.finish()
    }

    // ---- Gate 63+: monthly-plan-day-driven session ----

    @Test
    fun `a monthly-plan-day session skips the picker and builds blocks from that day's exercises`() = runTest(testDispatcher) {
        val monthlyPlanRepository = FakeMonthlyPlanRepository(
            days = mapOf(7L to testMonthlyPlanDay(id = 7L, sessionType = "Push")),
            exercisesByDay = mapOf(7L to listOf(testMonthlyPlanExercise(dayId = 7L, exerciseId = 1L, targetSets = 3, targetRepsMin = 8, targetRepsMax = 10))),
        )
        val workoutRepository = FakeWorkoutRepository()
        // Starting a session now reads the clock (the elapsed-time start timestamp), so even a
        // test that never taps anything needs the fake — the real SystemClock isn't usable on a
        // plain JVM.
        val clock = FakeClock()
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = workoutRepository,
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = monthlyPlanRepository,
            databaseReady = CompletableDeferred(Unit),
            monthlyPlanDayId = 7L,
            elapsedRealtimeMillis = clock::now,
        )
        testDispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertEquals(WorkoutPhase.StraightLog, state.phase)
        assertEquals("Push", state.dayLabel)
        assertEquals(1, state.blocks.size)
        val block = (state.blocks.first() as WorkoutBlockPlan.Straight).plan
        assertEquals(SeedExerciseNames.BENCH_PRESS, block.exercise.nameVi)
        assertEquals(3, block.plannedSets.size)
        assertEquals(9, block.plannedSets.first().reps) // midpoint of 8-10
        assertEquals(0, workoutRepository.sessionCount) // P0-2: no row until a set is logged
        vm.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        assertEquals(1, workoutRepository.sessionCount)
        assertEquals(7L, workoutRepository.startedMonthlyPlanDayId) // carrying the regenerate-lock FK
        vm.cancelTickerToAvoidRunTestHang()
    }

    @Test
    fun `finishing a monthly-plan-day session runs the PR-bump hook for that day`() = runTest(testDispatcher) {
        val monthlyPlanRepository = FakeMonthlyPlanRepository(
            days = mapOf(7L to testMonthlyPlanDay(id = 7L, sessionType = "Push")),
            exercisesByDay = mapOf(7L to listOf(testMonthlyPlanExercise(dayId = 7L, exerciseId = 1L, targetSets = 1, targetRepsMin = 8, targetRepsMax = 8))),
        )
        // Phase 1 checkpoint review — this test used to construct WorkoutViewModel without a fake
        // clock, comparing its debounced() completeCurrentSet() call against the real
        // SystemClock.elapsedRealtime, which is stubbed to a constant 0 in a plain JVM unit test —
        // the action was silently dropped, the ViewModel never left StraightLog, and the assertion
        // below failed before ever reaching this test's cancelTickerToAvoidRunTestHang() cleanup,
        // leaving the still-running elapsed ticker to hang runTest's own implicit teardown. A real
        // FakeClock (same pattern every other test in this file already uses) fixes both problems.
        val clock = FakeClock()
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = FakeWorkoutRepository(),
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = monthlyPlanRepository,
            databaseReady = CompletableDeferred(Unit),
            monthlyPlanDayId = 7L,
            elapsedRealtimeMillis = clock::now,
        )
        testDispatcher.scheduler.runCurrent()

        // Redesign Gate 4a-i — this day's only set is also the session's last, so
        // completeCurrentSet() now calls finishSession() directly (no more separate
        // advanceToNextBlock() step through a StraightBlockDone interstitial).
        vm.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()

        assertEquals(WorkoutPhase.SessionFinished, vm.uiState.value.phase)
        assertEquals(listOf(7L), monthlyPlanRepository.completedDayIds)
        vm.cancelTickerToAvoidRunTestHang()
    }

    // Redesign Gate 4b — the finished screen's "Buổi N/M" line, via
    // WorkoutViewModel.readSessionPlanProgress(). Three training days (7L, 9L, 10L) and one rest
    // day (8L, correctly excluded from both completedSessions/totalSessions per
    // MonthlyPlanProgress.summarize's own "trainingDays only" doc) in a 1-week plan; day 9L is
    // pre-seeded as already completed, day 10L is left NOT completed — this test's own completion
    // of day 7L is deliberately the second of three, not the last, so sessionNumberInPlan (2) and
    // sessionTotalInPlan (3) can't be satisfied by the same literal (a same-value fixture wouldn't
    // catch the two fields being swapped — caught by review before this landed).
    @Test
    fun `finishing a monthly-plan-day session resolves this plan's session progress for the finished screen`() = runTest(testDispatcher) {
        val planDays = listOf(
            testMonthlyPlanDay(id = 7L, sessionType = "Push"),
            testMonthlyPlanDay(id = 8L, sessionType = null, isRestDay = true),
            testMonthlyPlanDay(id = 9L, sessionType = "Pull"),
            testMonthlyPlanDay(id = 10L, sessionType = "Legs"),
        )
        val monthlyPlanRepository = FakeMonthlyPlanRepository(
            days = mapOf(7L to planDays[0]),
            exercisesByDay = mapOf(7L to listOf(testMonthlyPlanExercise(dayId = 7L, exerciseId = 1L, targetSets = 1, targetRepsMin = 8, targetRepsMax = 8))),
            activePlanId = 1L,
            weeksForActivePlan = listOf(MonthlyPlanWeekEntity(id = 1L, monthlyPlanId = 1L, weekIndex = 0, phase = "BASE")),
            daysForActivePlan = planDays,
        )
        monthlyPlanRepository.completedDayIds += 9L // this plan's other training day, already done
        // day 10L ("Legs") deliberately left incomplete — see this test's own comment above.
        val clock = FakeClock()
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = FakeWorkoutRepository(),
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = monthlyPlanRepository,
            databaseReady = CompletableDeferred(Unit),
            monthlyPlanDayId = 7L,
            elapsedRealtimeMillis = clock::now,
        )
        testDispatcher.scheduler.runCurrent()

        vm.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertEquals(WorkoutPhase.SessionFinished, state.phase)
        assertEquals(2, state.sessionNumberInPlan) // day 9L (pre-seeded) + day 7L (this session)
        assertEquals(3, state.sessionTotalInPlan) // 3 training days; the rest day doesn't count
        vm.cancelTickerToAvoidRunTestHang()
    }

    @Test
    fun `finishing a session with no active plan omits the session-in-plan progress`() = runTest(testDispatcher) {
        val monthlyPlanRepository = FakeMonthlyPlanRepository(
            days = mapOf(7L to testMonthlyPlanDay(id = 7L, sessionType = "Push")),
            exercisesByDay = mapOf(7L to listOf(testMonthlyPlanExercise(dayId = 7L, exerciseId = 1L, targetSets = 1, targetRepsMin = 8, targetRepsMax = 8))),
            // activePlanId defaults to null — no plan row for readSessionPlanProgress() to read.
        )
        val clock = FakeClock()
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = FakeWorkoutRepository(),
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = monthlyPlanRepository,
            databaseReady = CompletableDeferred(Unit),
            monthlyPlanDayId = 7L,
            elapsedRealtimeMillis = clock::now,
        )
        testDispatcher.scheduler.runCurrent()

        vm.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertEquals(WorkoutPhase.SessionFinished, state.phase)
        assertEquals(null, state.sessionNumberInPlan)
        assertEquals(null, state.sessionTotalInPlan)
        vm.cancelTickerToAvoidRunTestHang()
    }

    @Test
    fun `monthly-plan completion waits for the final set write before running the PR-bump hook`() = runTest(testDispatcher) {
        val monthlyPlanRepository = FakeMonthlyPlanRepository(
            days = mapOf(7L to testMonthlyPlanDay(id = 7L, sessionType = "Push")),
            exercisesByDay = mapOf(7L to listOf(testMonthlyPlanExercise(dayId = 7L, exerciseId = 1L, targetSets = 1))),
        )
        val workoutRepository = FakeWorkoutRepository().apply { logSetGate = CompletableDeferred() }
        // See the sibling PR-bump test above for why a real clock is required here.
        val clock = FakeClock()
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = workoutRepository,
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = monthlyPlanRepository,
            databaseReady = CompletableDeferred(Unit),
            monthlyPlanDayId = 7L,
            elapsedRealtimeMillis = clock::now,
        )
        testDispatcher.scheduler.runCurrent()

        // Redesign Gate 4a-i — this day's only (and therefore session-final) set now triggers
        // finishSession() directly from completeCurrentSet() itself; no separate advanceToNextBlock()
        // call needed.
        vm.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()

        assertEquals(emptyList<Long>(), monthlyPlanRepository.completedDayIds)
        assertEquals(null, workoutRepository.completedSessionId)

        workoutRepository.logSetGate?.complete(Unit)
        testDispatcher.scheduler.runCurrent()

        assertEquals(1, workoutRepository.loggedSets.size)
        assertEquals(listOf(7L), monthlyPlanRepository.completedDayIds)
        vm.cancelTickerToAvoidRunTestHang()
    }

    @Test
    fun `a monthly-plan rest day falls back to NoSessionToday`() = runTest(testDispatcher) {
        val monthlyPlanRepository = FakeMonthlyPlanRepository(
            days = mapOf(7L to testMonthlyPlanDay(id = 7L, sessionType = null, isRestDay = true)),
        )
        val vm = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(testExercises),
            workoutRepository = FakeWorkoutRepository(),
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = monthlyPlanRepository,
            databaseReady = CompletableDeferred(Unit),
            monthlyPlanDayId = 7L,
        )
        testDispatcher.scheduler.runCurrent()

        assertEquals(WorkoutPhase.NoSessionToday(NoSessionReason.UNAVAILABLE), vm.uiState.value.phase)
    }

    /** Completes bench press (4 sets) and shoulder press (3 sets), landing on the superset block.
     * Redesign Gate 4a-i — completing a block's last set now lands on [WorkoutPhase.StraightRest]
     * with a pending hand-off to the next block (no more `WorkoutPhase.StraightBlockDone`
     * interstitial), so [WorkoutViewModel.skipRest] is what consumes that hand-off now, not
     * [WorkoutViewModel.advanceToNextBlock] (which the straight path no longer reaches at all). */
    private fun advanceToSupersetBlock(h: Harness) {
        completeStraightBlock(h, setCount = 4)
        h.viewModel.skipRest()
        testDispatcher.scheduler.runCurrent()
        h.tick()

        completeStraightBlock(h, setCount = 3)
        h.viewModel.skipRest()
        testDispatcher.scheduler.runCurrent()
        h.tick()
    }

    private fun completeStraightBlock(h: Harness, setCount: Int) {
        repeat(setCount - 1) {
            h.viewModel.completeCurrentSet()
            testDispatcher.scheduler.runCurrent()
            h.tick()
            h.viewModel.skipRest()
            testDispatcher.scheduler.runCurrent()
            h.tick()
        }
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        h.tick()
    }

    private fun completeSupersetRound(h: Harness) {
        h.viewModel.supersetNext() // A -> B
        testDispatcher.scheduler.runCurrent()
        h.tick()
        h.viewModel.supersetNext() // B -> rest
        testDispatcher.scheduler.runCurrent()
        testDispatcher.scheduler.advanceTimeBy(60_000) // rest -> next round
        testDispatcher.scheduler.runCurrent()
        h.tick()
    }

    private fun advanceThroughEntireSession(h: Harness) {
        advanceToSupersetBlock(h)
        repeat(3) { completeSupersetRound(h) }
        h.viewModel.advanceToNextBlock()
        testDispatcher.scheduler.runCurrent()
    }

    // ---- P0-1 / P0-2: resume after process death, no junk sessions ----

    /** Logs one straight set and skips the rest that follows it. */
    private fun logStraightSetAndSkipRest(h: Harness) {
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        h.tick()
        h.viewModel.skipRest()
        testDispatcher.scheduler.runCurrent()
        h.tick()
    }

    @Test
    fun `killed after 3 sets, reopening resumes at set 4 of the same session`() = runTest(testDispatcher) {
        val first = Harness()
        logStraightSetAndSkipRest(first)
        logStraightSetAndSkipRest(first)
        first.viewModel.adjustEditableWeight(2.5) // the third set is done heavier than planned
        logStraightSetAndSkipRest(first)
        assertEquals(3, first.workoutRepository.loggedSets.size)
        first.finish() // process death: the ViewModel and its in-memory state are gone

        val second = Harness(workoutRepository = first.workoutRepository)
        val state = second.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightLog, state.phase)
        assertEquals(0, state.currentBlockIndex)
        assertEquals(3, state.currentSetIndex) // set 4 of 4
        assertEquals(3, state.loggedSetsThisExercise.size)
        assertEquals(3, state.sessionTotalSets)
        assertEquals(40.0 * 8 * 2 + 42.5 * 8, state.sessionTotalVolumeKg, 0.001)
        assertEquals(42.5, state.editableWeightKg, 0.0) // the heavier weight still carries over
        assertEquals(8, state.editableReps)

        second.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        assertEquals(1, second.workoutRepository.sessionCount) // still one session
        assertEquals(4, second.workoutRepository.sessions.single().sets.size)
        assertEquals(3, second.workoutRepository.loggedSets.last().setIndex)
        second.finish()
    }

    @Test
    fun `killed halfway through a superset round, reopening resumes on exercise B of that round`() = runTest(testDispatcher) {
        val first = Harness()
        advanceToSupersetBlock(first)
        first.viewModel.supersetNext() // exercise A of round 1 logged
        testDispatcher.scheduler.runCurrent()
        first.finish()

        val second = Harness(workoutRepository = first.workoutRepository)
        val state = second.viewModel.uiState.value
        assertEquals(WorkoutPhase.SupersetWork, state.phase)
        assertEquals(2, state.currentBlockIndex)
        assertEquals(1, state.supersetRound)
        assertEquals(1, state.supersetSub)
        assertEquals(8.0, state.editableWeightKg, 0.0) // lateral raise's planned weight
        assertEquals(15, state.editableReps)
        assertEquals(8, state.sessionTotalSets) // 4 bench + 3 shoulder + 1 cable fly
        assertEquals(1, second.workoutRepository.sessionCount)
        second.finish()
    }

    @Test
    fun `a resumed session counts the time since it started`() = runTest(testDispatcher) {
        val first = Harness()
        logStraightSetAndSkipRest(first)
        first.finish()

        val second = Harness(workoutRepository = first.workoutRepository, wallClockMillis = { WALL_CLOCK_START_MILLIS + 10 * 60_000L })
        assertTrue(second.viewModel.uiState.value.sessionElapsedSeconds >= 600)
        second.finish()
    }

    @Test
    fun `a session left open for more than 12 hours is closed as ended early, not resumed`() = runTest(testDispatcher) {
        val first = Harness()
        logStraightSetAndSkipRest(first)
        first.finish()

        val second = Harness(
            workoutRepository = first.workoutRepository,
            wallClockMillis = { WALL_CLOCK_START_MILLIS + WorkoutRepository.STALE_SESSION_MILLIS + 60_000L },
        )
        val state = second.viewModel.uiState.value
        assertEquals(0, state.currentSetIndex)
        assertEquals(0, state.sessionTotalSets)
        assertTrue(second.workoutRepository.sessions.single().endedEarly)
        second.finish()
    }

    @Test
    fun `opening the workout and leaving five times creates no session row`() = runTest(testDispatcher) {
        val workoutRepository = FakeWorkoutRepository()
        repeat(5) {
            val h = Harness(workoutRepository = workoutRepository)
            assertEquals(WorkoutPhase.StraightLog, h.viewModel.uiState.value.phase)
            h.finish()
        }
        assertEquals(0, workoutRepository.sessionCount)
    }

    @Test
    fun `sets logged in quick succession all land in the one lazily created session`() = runTest(testDispatcher) {
        val h = Harness()
        // Two sets queued before the coroutine that inserts the session row has run.
        h.viewModel.completeCurrentSet()
        h.clock.advance()
        h.viewModel.skipRest()
        h.clock.advance()
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()

        assertEquals(1, h.workoutRepository.sessionCount)
        assertEquals(2, h.workoutRepository.sessions.single().sets.size)
        h.finish()
    }

    // ---- Wave 3: set-table player (P1-1), rest alarm (P1-2), free/backdated/templates (P1-3), warm-ups & supersets (P1-4) ----

    private val squat = testExercise(5, "Squat")
    private val row = testExercise(6, "Row")

    private fun Harness.complete() {
        viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        tick()
    }

    private fun Harness.skip() {
        viewModel.skipRest()
        testDispatcher.scheduler.runCurrent()
        tick()
    }

    @Test
    fun `adding an exercise mid-workout appends a loggable block with its own exercise order`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.addExercise(squat)
        testDispatcher.scheduler.runCurrent()

        val state = h.viewModel.uiState.value
        assertEquals(4, state.blocks.size)
        val added = (state.blocks.last() as WorkoutBlockPlan.Straight).plan
        assertEquals(5L, added.exercise.id)
        assertEquals(4, added.exerciseOrder) // after bench 0, shoulder 1, superset 2+3
        assertEquals(3, added.plannedSets.size)
        assertEquals(0, state.currentBlockIndex) // the running exercise isn't interrupted

        h.viewModel.jumpToBlock(3)
        h.complete()
        val logged = h.workoutRepository.loggedSets.single()
        assertEquals(5L, logged.exerciseId)
        assertEquals(4, logged.exerciseOrder)
        h.finish()
    }

    @Test
    fun `an added exercise repeats the previous session's sets when there is history`() = runTest(testDispatcher) {
        val repo = FakeWorkoutRepository().apply { previousSetsByExercise[5L] = listOf(PlannedSet(60.0, 5), PlannedSet(62.5, 5)) }
        val h = Harness(workoutRepository = repo)
        h.viewModel.addExercise(squat)
        testDispatcher.scheduler.runCurrent()

        val added = (h.viewModel.uiState.value.blocks.last() as WorkoutBlockPlan.Straight).plan
        assertEquals(listOf(PlannedSet(60.0, 5), PlannedSet(62.5, 5)), added.plannedSets)
        assertEquals(listOf(PlannedSet(60.0, 5), PlannedSet(62.5, 5)), h.viewModel.uiState.value.previousSets[5L])
        h.finish()
    }

    @Test
    fun `an exercise can be removed only while nothing is logged for it`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.removeBlock(1)
        assertEquals(2, h.viewModel.uiState.value.blocks.size)

        h.complete() // a set on bench
        h.viewModel.removeBlock(0)
        assertEquals(2, h.viewModel.uiState.value.blocks.size)
        assertEquals(1L, h.viewModel.uiState.value.currentStraight?.exercise?.id)
        h.finish()
    }

    @Test
    fun `reordering keeps the current exercise and its logged sets`() = runTest(testDispatcher) {
        val h = Harness()
        h.complete()
        h.skip()
        h.viewModel.moveBlock(0, 2)

        val state = h.viewModel.uiState.value
        assertEquals(2, state.currentBlockIndex)
        assertEquals(1L, state.currentStraight?.exercise?.id)
        assertEquals(1, state.loggedSetsThisExercise.size)
        h.complete()
        val last = h.workoutRepository.loggedSets.last()
        assertEquals(0, last.exerciseOrder) // the order is stable, not the position
        assertEquals(1, last.setIndex)
        h.finish()
    }

    @Test
    fun `skipping and jumping between exercises resumes each at its next set`() = runTest(testDispatcher) {
        val h = Harness()
        h.complete()
        h.viewModel.goToNextExercise() // during the rest: ends it
        var state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightLog, state.phase)
        assertEquals(1, state.currentBlockIndex)
        assertEquals(0, state.currentSetIndex)
        assertTrue(h.restTimerAlarm.cancelCount > 0)

        h.viewModel.jumpToBlock(0)
        state = h.viewModel.uiState.value
        assertEquals(0, state.currentBlockIndex)
        assertEquals(1, state.currentSetIndex)
        assertEquals(40.0, state.editableWeightKg, 0.0)
        h.finish()
    }

    @Test
    fun `finishing a block hands off to an exercise skipped earlier`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.goToNextExercise() // skip bench, go to shoulder press
        repeat(3) {
            h.complete()
            if (it < 2) h.skip()
        }
        val state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightRest, state.phase)
        assertEquals(2, state.pendingNextBlockIndex) // the superset comes next…
        h.skip()
        // …and once it's done, the skipped bench press is what's left.
        repeat(3) { completeSupersetRound(h) }
        h.viewModel.advanceToNextBlock()
        testDispatcher.scheduler.runCurrent()
        assertEquals(0, h.viewModel.uiState.value.currentBlockIndex)
        assertEquals(WorkoutPhase.StraightLog, h.viewModel.uiState.value.phase)
        h.finish()
    }

    @Test
    fun `editing a completed set rewrites it and the session volume`() = runTest(testDispatcher) {
        val h = Harness()
        h.complete() // 40 x 8
        h.viewModel.editLoggedSet(0, 50.0, 5)
        testDispatcher.scheduler.runCurrent()

        val state = h.viewModel.uiState.value
        assertEquals(LoggedSet(1L, 0, 0, 50.0, 5), state.loggedSetsThisExercise.single())
        assertEquals(250.0, state.sessionTotalVolumeKg, 0.001)
        assertEquals(LoggedSet(1L, 0, 0, 50.0, 5), h.workoutRepository.updatedSets.single())
        assertEquals(LoggedSet(1L, 0, 0, 50.0, 5), h.workoutRepository.sessions.single().sets.single())
        h.finish()
    }

    @Test
    fun `undo takes back the last set and makes it the set to do again`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.setEditableWeight(45.0)
        h.complete()
        h.viewModel.undoLastSet()
        testDispatcher.scheduler.runCurrent()

        val state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightLog, state.phase)
        assertEquals(0, state.currentSetIndex)
        assertEquals(45.0, state.editableWeightKg, 0.0)
        assertEquals(0, state.sessionTotalSets)
        assertEquals(0.0, state.sessionTotalVolumeKg, 0.0)
        assertEquals(listOf(0 to 0), h.workoutRepository.deletedSets)
        assertTrue(h.workoutRepository.sessions.single().sets.isEmpty())
        h.finish()
    }

    @Test
    fun `sets can be added and pending ones removed`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.addSet()
        assertEquals(5, h.viewModel.uiState.value.currentStraight?.plannedSets?.size)
        h.viewModel.removeSet(4)
        assertEquals(4, h.viewModel.uiState.value.currentStraight?.plannedSets?.size)

        h.complete()
        h.viewModel.removeSet(0) // already done: stays
        assertEquals(4, h.viewModel.uiState.value.currentStraight?.plannedSets?.size)
        h.finish()
    }

    @Test
    fun `adding a set after the exercise is done keeps the player on it instead of handing off`() = runTest(testDispatcher) {
        val h = Harness()
        repeat(3) { h.complete(); h.skip() }
        h.complete() // last bench set: rest pending hand-off to shoulder press
        assertEquals(1, h.viewModel.uiState.value.pendingNextBlockIndex)

        h.viewModel.addSet()
        h.skip()
        val state = h.viewModel.uiState.value
        assertEquals(0, state.currentBlockIndex)
        assertEquals(4, state.currentSetIndex)
        assertEquals(5, state.currentStraight?.plannedSets?.size)
        h.finish()
    }

    @Test
    fun `warm-up sets ramp up to the working weight and never count toward volume`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.setEditableWeight(100.0)
        h.viewModel.addWarmupSets(barKg = 20.0)

        var state = h.viewModel.uiState.value
        val rows = state.currentStraight!!.plannedSets
        assertEquals(
            listOf(PlannedSet(40.0, 8, true), PlannedSet(60.0, 5, true), PlannedSet(80.0, 3, true), PlannedSet(100.0, 8)),
            rows.take(4),
        )
        assertEquals(7, rows.size)
        assertEquals(listOf(100.0, 100.0, 100.0), rows.drop(4).map { it.weightKg }) // the dialled-in weight carries over
        assertEquals(40.0, state.editableWeightKg, 0.0)

        h.complete()
        state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightLog, state.phase) // no rest between warm-ups
        assertEquals(60.0, state.editableWeightKg, 0.0)
        h.complete()
        h.complete()
        assertEquals(100.0, h.viewModel.uiState.value.editableWeightKg, 0.0)
        h.complete() // first working set, 100 x 8

        state = h.viewModel.uiState.value
        assertEquals(100.0, state.editableWeightKg, 0.0)
        assertEquals(800.0, state.sessionTotalVolumeKg, 0.001)
        assertEquals(1, state.sessionTotalSets)
        assertEquals(listOf(true, true, true, false), h.workoutRepository.loggedSets.map { it.isWarmup })

        h.viewModel.finishSessionNow()
        testDispatcher.scheduler.runCurrent()
        assertEquals(WorkoutPhase.SessionFinished, h.viewModel.uiState.value.phase)
        assertEquals(800.0, h.workoutRepository.completedVolumeKg!!, 0.001)
        h.finish()
    }

    @Test
    fun `warm-ups are offered only before the first set`() = runTest(testDispatcher) {
        val h = Harness()
        h.complete()
        h.skip()
        h.viewModel.addWarmupSets()
        assertTrue(h.viewModel.uiState.value.currentStraight!!.plannedSets.none { it.isWarmup })
        h.finish()
    }

    @Test
    fun `an empty free session has source FREE, no plan day, and stays open when everything is done`() = runTest(testDispatcher) {
        val h = Harness(launch = WorkoutLaunch(WorkoutLaunchMode.FREE))
        var state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightLog, state.phase)
        assertTrue(state.blocks.isEmpty())
        assertEquals(com.fitviet.app.domain.WorkoutSessionSource.FREE, state.sessionSource)

        h.viewModel.addExercise(squat)
        testDispatcher.scheduler.runCurrent()
        assertEquals(5L, h.viewModel.uiState.value.currentStraight?.exercise?.id)
        repeat(2) { h.complete(); h.skip() }
        h.complete()
        state = h.viewModel.uiState.value
        assertEquals(WorkoutPhase.StraightRest, state.phase) // not finished: the user may add more
        assertEquals(null, state.pendingNextBlockIndex)

        h.viewModel.finishSessionNow()
        testDispatcher.scheduler.runCurrent()
        assertEquals(WorkoutPhase.SessionFinished, h.viewModel.uiState.value.phase)
        assertEquals(listOf(com.fitviet.app.domain.WorkoutSessionSource.FREE), h.workoutRepository.startedSources)
        assertEquals(null, h.workoutRepository.startedMonthlyPlanDayId)
        assertEquals(WALL_CLOCK_START_MILLIS, h.workoutRepository.startedAtMillis.single())
        h.finish()
    }

    @Test
    fun `a backdated session is stamped at the chosen time and has no rest timer`() = runTest(testDispatcher) {
        val h = Harness(launch = WorkoutLaunch(WorkoutLaunchMode.HUB))
        assertEquals(WorkoutPhase.NoSessionToday(NoSessionReason.CHOOSE), h.viewModel.uiState.value.phase)
        val start = WALL_CLOCK_START_MILLIS - 2 * 24 * 60 * 60 * 1000L
        h.viewModel.startBackdatedSession(start, durationMinutes = 45)
        testDispatcher.scheduler.runCurrent()
        assertEquals(com.fitviet.app.domain.WorkoutSessionSource.BACKDATED, h.viewModel.uiState.value.sessionSource)
        assertEquals(45 * 60, h.viewModel.uiState.value.sessionElapsedSeconds)

        h.viewModel.addExercise(squat)
        testDispatcher.scheduler.runCurrent()
        h.complete()
        assertEquals(WorkoutPhase.StraightLog, h.viewModel.uiState.value.phase)
        assertTrue(h.restTimerAlarm.scheduled.isEmpty())

        h.viewModel.finishSessionNow()
        testDispatcher.scheduler.runCurrent()
        assertEquals(listOf(start), h.workoutRepository.startedAtMillis)
        assertEquals(listOf(com.fitviet.app.domain.WorkoutSessionSource.BACKDATED), h.workoutRepository.startedSources)
        assertEquals(start + 45 * 60_000L, h.workoutRepository.completedAtMillis)
        assertEquals(45 * 60, h.workoutRepository.completedDurationSeconds)
        h.finish()
    }

    @Test
    fun `a backdated session can't be in the future`() = runTest(testDispatcher) {
        val h = Harness(launch = WorkoutLaunch(WorkoutLaunchMode.HUB))
        h.viewModel.startBackdatedSession(WALL_CLOCK_START_MILLIS + 60_000L, durationMinutes = 30)
        testDispatcher.scheduler.runCurrent()
        assertEquals(WALL_CLOCK_START_MILLIS, h.viewModel.uiState.value.backdatedStartMillis)
        h.finish()
    }

    @Test
    fun `save as template stores what was really done, supersets included`() = runTest(testDispatcher) {
        val h = Harness()
        advanceThroughEntireSession(h)
        assertTrue(h.viewModel.saveAsTemplate("  Đẩy A "))
        testDispatcher.scheduler.runCurrent()

        val (name, items) = h.workoutRepository.savedTemplates.single()
        assertEquals("Đẩy A", name)
        assertEquals(listOf(1L, 2L, 3L, 4L), items.map { it.exerciseId })
        assertEquals(listOf(4, 3, 3, 3), items.map { it.targetSets })
        assertEquals(40.0, items[0].targetWeightKg!!, 0.0)
        assertEquals(listOf(null, null, "SS1", "SS1"), items.map { it.supersetGroup })
        assertEquals("Đẩy A", h.viewModel.uiState.value.savedTemplateName)
        assertFalse(h.viewModel.saveAsTemplate("again")) // once per session
        h.finish()
    }

    @Test
    fun `starting from a template builds its exercises as a free session`() = runTest(testDispatcher) {
        val repo = FakeWorkoutRepository().apply {
            templatesById[9L] = com.fitviet.app.data.repository.WorkoutTemplateDetail(
                id = 9L,
                name = "Chân thứ 6",
                items = listOf(
                    com.fitviet.app.data.repository.WorkoutTemplateItem(squat, targetSets = 3, targetRepsMin = 8, targetRepsMax = 10, targetWeightKg = 50.0),
                    com.fitviet.app.data.repository.WorkoutTemplateItem(row, targetSets = 2, targetRepsMin = 12, targetRepsMax = 12, targetWeightKg = null),
                ),
            )
        }
        val h = Harness(workoutRepository = repo, launch = WorkoutLaunch(WorkoutLaunchMode.TEMPLATE, templateId = 9L))
        val state = h.viewModel.uiState.value
        assertEquals("Chân thứ 6", state.dayLabel)
        assertEquals(2, state.blocks.size)
        assertEquals(50.0, state.editableWeightKg, 0.0)
        assertEquals(9, state.editableReps)
        assertEquals(listOf(9L), repo.usedTemplateIds)
        h.complete()
        assertEquals(listOf(com.fitviet.app.domain.WorkoutSessionSource.FREE), repo.startedSources)
        h.finish()
    }

    @Test
    fun `the rest alarm follows the rest deadline and is cancelled when the rest ends early`() = runTest(testDispatcher) {
        val h = Harness()
        val t0 = h.clock.now()
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        assertEquals(t0 + 60_000L, h.restTimerAlarm.scheduled.single().first)
        assertEquals(SeedExerciseNames.BENCH_PRESS, h.restTimerAlarm.scheduled.single().second)

        h.viewModel.addRest()
        assertEquals(t0 + 75_000L, h.restTimerAlarm.scheduled.last().first)

        val cancelsBefore = h.restTimerAlarm.cancelCount
        h.tick()
        h.viewModel.skipRest()
        assertEquals(cancelsBefore + 1, h.restTimerAlarm.cancelCount)
        h.finish()
    }

    // ---- W1-B: live notification ----

    @Test
    fun `the live notification follows the session from the first set to the rest and back`() = runTest(testDispatcher) {
        val h = Harness()
        val working = h.liveSink.last as com.fitviet.app.workoutlive.WorkoutLiveState.Working
        val current = working.current!!
        assertEquals(SeedExerciseNames.BENCH_PRESS, current.exerciseNameVi)
        assertEquals(1, current.setNumber)
        assertEquals(4, current.setCount)
        assertEquals(40.0, current.weightKg, 0.0)

        val t0 = h.clock.now()
        h.viewModel.completeCurrentSet()
        testDispatcher.scheduler.runCurrent()
        val resting = h.liveSink.last as com.fitviet.app.workoutlive.WorkoutLiveState.Resting
        assertEquals(t0 + 60_000L, resting.restEndsAtElapsedMillis)
        assertEquals(1, resting.doneSets)
        assertEquals(2, resting.next!!.setNumber)

        h.viewModel.addRest()
        testDispatcher.scheduler.runCurrent()
        assertEquals(t0 + 75_000L, (h.liveSink.last as com.fitviet.app.workoutlive.WorkoutLiveState.Resting).restEndsAtElapsedMillis)

        h.tick()
        h.skip()
        val after = h.liveSink.last as com.fitviet.app.workoutlive.WorkoutLiveState.Working
        assertEquals(2, after.current!!.setNumber)
        h.finish()
    }

    @Test
    fun `the live notification is not re-posted on every countdown tick`() = runTest(testDispatcher) {
        val h = Harness()
        h.complete()
        val posts = h.liveSink.published.size
        testDispatcher.scheduler.advanceTimeBy(10_000L)
        testDispatcher.scheduler.runCurrent()
        assertEquals(posts, h.liveSink.published.size)
        h.finish()
    }

    @Test
    fun `the notification actions drive the same rest timer as the screen`() = runTest(testDispatcher) {
        val h = Harness()
        val t0 = h.clock.now()
        h.complete()
        val controls = h.liveSink.controls!!
        controls.addRestTime()
        testDispatcher.scheduler.runCurrent()
        assertEquals(t0 + 75_000L, h.restTimerAlarm.scheduled.last().first)
        assertEquals(t0 + 75_000L, (h.liveSink.last as com.fitviet.app.workoutlive.WorkoutLiveState.Resting).restEndsAtElapsedMillis)

        h.tick()
        controls.skipRest()
        testDispatcher.scheduler.runCurrent()
        assertEquals(WorkoutPhase.StraightLog, h.viewModel.uiState.value.phase)
        assertTrue(h.liveSink.last is com.fitviet.app.workoutlive.WorkoutLiveState.Working)

        // Outside a rest the actions do nothing.
        val phase = h.viewModel.uiState.value.phase
        h.tick()
        controls.skipRest()
        controls.addRestTime()
        assertEquals(phase, h.viewModel.uiState.value.phase)
        h.finish()
    }

    @Test
    fun `finishing the session clears the live notification`() = runTest(testDispatcher) {
        val h = Harness()
        h.complete()
        val clearsBefore = h.liveSink.clearCount
        h.viewModel.finishSessionNow()
        testDispatcher.scheduler.runCurrent()
        assertEquals(WorkoutPhase.SessionFinished, h.viewModel.uiState.value.phase)
        assertEquals(clearsBefore + 1, h.liveSink.clearCount)
        h.finish()
    }

    @Test
    fun `a backdated session never shows a live notification`() = runTest(testDispatcher) {
        val h = Harness(launch = WorkoutLaunch(WorkoutLaunchMode.BACKDATED))
        h.viewModel.startBackdatedSession(WALL_CLOCK_START_MILLIS - 3_600_000L, 45)
        testDispatcher.scheduler.runCurrent()
        assertTrue(h.liveSink.published.isEmpty())
        h.finish()
    }

    @Test
    fun `the inter-exercise rest alarm names the next exercise and finishing cancels it`() = runTest(testDispatcher) {
        val h = Harness()
        repeat(3) { h.complete(); h.skip() }
        h.complete()
        assertEquals(SeedExerciseNames.SHOULDER_PRESS, h.restTimerAlarm.scheduled.last().second)

        val cancelsBefore = h.restTimerAlarm.cancelCount
        h.viewModel.finishSessionNow()
        testDispatcher.scheduler.runCurrent()
        assertTrue(h.restTimerAlarm.cancelCount > cancelsBefore)
        h.finish()
    }

    @Test
    fun `minus 15 seconds shortens the rest and ends it at zero`() = runTest(testDispatcher) {
        val h = Harness()
        h.complete()
        h.viewModel.subtractRest()
        assertEquals(44, h.viewModel.uiState.value.restSecondsRemaining) // 1 s already passed (tick)
        repeat(2) { h.viewModel.subtractRest() }
        assertEquals(WorkoutPhase.StraightRest, h.viewModel.uiState.value.phase)
        h.viewModel.subtractRest()
        assertEquals(WorkoutPhase.StraightLog, h.viewModel.uiState.value.phase)
        h.finish()
    }

    @Test
    fun `doing the next set during the rest ends the rest`() = runTest(testDispatcher) {
        val h = Harness()
        h.complete()
        assertEquals(WorkoutPhase.StraightRest, h.viewModel.uiState.value.phase)
        h.complete()
        assertEquals(2, h.workoutRepository.loggedSets.size)
        assertEquals(2, h.viewModel.uiState.value.currentSetIndex)
        h.finish()
    }

    @Test
    fun `a set heavier than the previous best fires one live PR`() = runTest(testDispatcher) {
        val repo = FakeWorkoutRepository().apply { personalBestByExercise[1L] = 40.0 }
        val h = Harness(workoutRepository = repo)
        h.complete() // 40 kg: ties, not a PR
        assertEquals(null, h.viewModel.uiState.value.livePr)
        h.skip()

        h.viewModel.setEditableWeight(42.5)
        h.complete()
        val pr = h.viewModel.uiState.value.livePr!!
        assertEquals(1L, pr.exerciseId)
        assertEquals(42.5, pr.weightKg, 0.0)
        h.viewModel.consumeLivePr(pr.id)
        assertEquals(null, h.viewModel.uiState.value.livePr)

        h.skip()
        h.complete() // 42.5 again: no longer beats the (new) best
        assertEquals(null, h.viewModel.uiState.value.livePr)
        assertEquals(1, h.viewModel.uiState.value.sessionPrs.size)
        h.finish()
    }

    @Test
    fun `two adjacent exercises can be linked into a superset and split again`() = runTest(testDispatcher) {
        val h = Harness(launch = WorkoutLaunch(WorkoutLaunchMode.FREE))
        h.viewModel.addExercise(squat)
        testDispatcher.scheduler.runCurrent()
        h.viewModel.addExercise(row)
        testDispatcher.scheduler.runCurrent()

        h.viewModel.linkSupersetWithNext(0)
        var state = h.viewModel.uiState.value
        val superset = (state.blocks.single() as WorkoutBlockPlan.Superset).plan
        assertEquals(listOf(0, 1), listOf(superset.orderA, superset.orderB))
        assertEquals(3, superset.totalRounds)
        assertEquals(WorkoutPhase.SupersetWork, state.phase)

        h.viewModel.unlinkSuperset(0)
        state = h.viewModel.uiState.value
        assertEquals(2, state.blocks.size)
        assertEquals(listOf(0, 1), state.blocks.map { it.key })
        assertEquals(WorkoutPhase.StraightLog, state.phase)
        h.finish()
    }

    @Test
    fun `a resumed session brings back exercises added mid-workout`() = runTest(testDispatcher) {
        val first = Harness()
        first.viewModel.addExercise(squat)
        testDispatcher.scheduler.runCurrent()
        first.viewModel.jumpToBlock(3)
        first.complete()
        first.finish()

        val repo = first.workoutRepository
        val exercises = testExercises + squat
        val second = WorkoutViewModel(
            exerciseRepository = FakeExerciseRepository(exercises),
            workoutRepository = repo,
            communityRepository = CommunityRepository(FakeCommunityPostDao(), FakeSettingsDao()),
            monthlyPlanRepository = demoMonthlyPlanRepository(),
            databaseReady = CompletableDeferred(Unit),
            elapsedRealtimeMillis = FakeClock()::now,
            currentTimeMillis = { WALL_CLOCK_START_MILLIS },
        )
        testDispatcher.scheduler.runCurrent()
        val state = second.uiState.value
        assertEquals(4, state.blocks.size)
        assertEquals(5L, (state.blocks.last() as WorkoutBlockPlan.Straight).plan.exercise.id)
        assertEquals(1, state.loggedFor(4).size)
        assertEquals(0, state.currentBlockIndex) // bench is the first exercise with sets left
        assertEquals(1, state.sessionTotalSets)
        second.cancelTickerToAvoidRunTestHang()
    }

    @Test
    fun `discarding deletes the session`() = runTest(testDispatcher) {
        val h = Harness()
        h.complete()
        h.viewModel.discardSession()
        testDispatcher.scheduler.runCurrent()
        assertEquals(1L, h.workoutRepository.discardedSessionId)
        assertEquals(0, h.workoutRepository.sessionCount)
        h.finish()
    }

    @Test
    fun `session notes are saved with the finished session`() = runTest(testDispatcher) {
        val h = Harness()
        h.viewModel.updateNotes("Ghế nấc 4")
        advanceThroughEntireSession(h)
        assertEquals("Ghế nấc 4", h.workoutRepository.completedNotes)
        h.finish()
    }


    // ---- W2-G: set types (normal, warm-up, drop, to failure), RPE, notes, progression ----

    private fun WorkoutViewModel.benchTypes() = uiState.value.currentStraight!!.plannedSets.map { it.type }

    @Test
    fun `a normal set counts toward volume, sets and live records and rests after it`() = runTest(testDispatcher) {
        val h = Harness(workoutRepository = FakeWorkoutRepository().apply { personalBestByExercise[1L] = 35.0 })
        try {
            h.complete() // 40 x 8, NORMAL
            val state = h.viewModel.uiState.value
            assertEquals(com.fitviet.app.domain.SetType.NORMAL, h.workoutRepository.loggedSets.single().type)
            assertEquals(320.0, state.sessionTotalVolumeKg, 0.001)
            assertEquals(1, state.sessionTotalSets)
            assertEquals(40.0, state.livePr!!.weightKg, 0.0)
            assertEquals(WorkoutPhase.StraightRest, state.phase)
        } finally {
            h.finish()
        }
    }

    @Test
    fun `a set marked to failure is logged as one and counts like a normal set`() = runTest(testDispatcher) {
        val h = Harness(workoutRepository = FakeWorkoutRepository().apply { personalBestByExercise[1L] = 35.0 })
        try {
            h.viewModel.setRowType(0, com.fitviet.app.domain.SetType.FAILURE)
            assertEquals(com.fitviet.app.domain.SetType.FAILURE, h.viewModel.benchTypes()[0])
            h.complete()
            val state = h.viewModel.uiState.value
            assertEquals(com.fitviet.app.domain.SetType.FAILURE, h.workoutRepository.loggedSets.single().type)
            assertEquals(320.0, state.sessionTotalVolumeKg, 0.001)
            assertEquals(1, state.sessionTotalSets)
            assertEquals(40.0, state.livePr!!.weightKg, 0.0) // a set to failure can be a record
            assertEquals(WorkoutPhase.StraightRest, state.phase)
        } finally {
            h.finish()
        }
    }

    @Test
    fun `a row turned into a warm-up counts toward nothing and flows into the next set without rest`() = runTest(testDispatcher) {
        val h = Harness(workoutRepository = FakeWorkoutRepository().apply { personalBestByExercise[1L] = 35.0 })
        try {
            h.viewModel.setRowType(0, com.fitviet.app.domain.SetType.WARMUP)
            h.complete()
            val state = h.viewModel.uiState.value
            assertTrue(h.workoutRepository.loggedSets.single().isWarmup)
            assertEquals(0.0, state.sessionTotalVolumeKg, 0.0)
            assertEquals(0, state.sessionTotalSets)
            assertEquals(null, state.livePr)
            assertEquals(WorkoutPhase.StraightLog, state.phase)
        } finally {
            h.finish()
        }
    }

    @Test
    fun `a drop set needs a working set before it`() = runTest(testDispatcher) {
        val h = Harness()
        try {
            h.viewModel.setRowType(0, com.fitviet.app.domain.SetType.DROP)
            assertEquals(com.fitviet.app.domain.SetType.NORMAL, h.viewModel.benchTypes()[0])
            h.viewModel.addDropSet() // nothing logged yet: nothing to drop from
            assertEquals(4, h.viewModel.benchTypes().size)
        } finally {
            h.finish()
        }
    }

    @Test
    fun `plus drop set inserts a lighter row after the set just done, ends the rest and counts its volume`() = runTest(testDispatcher) {
        val h = Harness()
        try {
            h.complete() // 40 x 8, now resting
            assertEquals(WorkoutPhase.StraightRest, h.viewModel.uiState.value.phase)

            h.viewModel.addDropSet()
            var state = h.viewModel.uiState.value
            assertEquals(WorkoutPhase.StraightLog, state.phase) // no rest before a drop
            assertEquals(1, state.currentSetIndex)
            assertEquals(30.0, state.editableWeightKg, 0.0) // 80 % of 40, down to the 2.5 kg step
            assertEquals(8, state.editableReps)
            assertEquals(
                listOf(com.fitviet.app.domain.SetType.NORMAL, com.fitviet.app.domain.SetType.DROP) + List(3) { com.fitviet.app.domain.SetType.NORMAL },
                h.viewModel.benchTypes(),
            )

            h.complete() // the drop
            state = h.viewModel.uiState.value
            assertEquals(com.fitviet.app.domain.SetType.DROP, h.workoutRepository.loggedSets.last().type)
            assertEquals(1, h.workoutRepository.loggedSets.last().setIndex)
            assertEquals(40.0 * 8 + 30.0 * 8, state.sessionTotalVolumeKg, 0.001)
            assertEquals(2, state.sessionTotalSets)
            assertEquals(WorkoutPhase.StraightRest, state.phase) // rest after the drop, before set 2
            assertEquals(40.0, state.editableWeightKg, 0.0) // set 2 is back at the working weight
        } finally {
            h.finish()
        }
    }

    @Test
    fun `chained drops are done back to back with no rest in between`() = runTest(testDispatcher) {
        val h = Harness()
        try {
            h.complete()
            h.viewModel.addDropSet() // 30
            h.complete()
            h.viewModel.addDropSet() // from 30: 22.5
            assertEquals(22.5, h.viewModel.uiState.value.editableWeightKg, 0.0)
            h.viewModel.undoLastSet() // take the first drop back: it is the set to do again, with the second drop queued
            testDispatcher.scheduler.runCurrent()
            h.tick()
            h.complete()
            assertEquals(WorkoutPhase.StraightLog, h.viewModel.uiState.value.phase) // next row is a drop: no rest
        } finally {
            h.finish()
        }
    }

    @Test
    fun `a drop set never becomes a live record, a later heavier normal set does`() = runTest(testDispatcher) {
        val h = Harness(workoutRepository = FakeWorkoutRepository().apply { personalBestByExercise[1L] = 50.0 })
        try {
            h.complete() // 40: not a record
            h.skip()
            h.viewModel.setRowType(1, com.fitviet.app.domain.SetType.DROP)
            h.viewModel.setEditableWeight(60.0) // a slip: a drop heavier than the record
            h.complete()
            assertEquals(null, h.viewModel.uiState.value.livePr)
            h.skip()
            h.viewModel.setEditableWeight(60.0)
            h.complete()
            assertEquals(60.0, h.viewModel.uiState.value.livePr!!.weightKg, 0.0)
        } finally {
            h.finish()
        }
    }

    @Test
    fun `turning a top set into a warm-up turns its drop back into a normal set and fixes the totals`() = runTest(testDispatcher) {
        val h = Harness()
        try {
            h.complete() // 40 x 8
            h.viewModel.addDropSet()
            h.complete() // 30 x 8 drop
            h.viewModel.setRowType(0, com.fitviet.app.domain.SetType.WARMUP)
            testDispatcher.scheduler.runCurrent()

            val state = h.viewModel.uiState.value
            assertEquals(listOf(com.fitviet.app.domain.SetType.WARMUP, com.fitviet.app.domain.SetType.NORMAL), state.loggedSetsThisExercise.map { it.type })
            assertEquals(30.0 * 8, state.sessionTotalVolumeKg, 0.001)
            assertEquals(1, state.sessionTotalSets)
            assertEquals(
                listOf(com.fitviet.app.domain.SetType.WARMUP, com.fitviet.app.domain.SetType.NORMAL),
                h.workoutRepository.sessions.single().sets.map { it.type },
            )
        } finally {
            h.finish()
        }
    }

    @Test
    fun `the picked RPE is logged with the set and then cleared`() = runTest(testDispatcher) {
        val h = Harness()
        try {
            h.viewModel.setEditableRpe(11.0) // out of range: ignored
            assertEquals(null, h.viewModel.uiState.value.editableRpe)
            h.viewModel.setEditableRpe(8.5)
            h.complete()
            assertEquals(8.5, h.workoutRepository.loggedSets.single().rpe!!, 0.0)
            assertEquals(null, h.viewModel.uiState.value.editableRpe)
        } finally {
            h.finish()
        }
    }

    @Test
    fun `a logged set's RPE and note can be added later and are saved`() = runTest(testDispatcher) {
        val h = Harness()
        try {
            h.complete()
            h.viewModel.updateLoggedSetDetails(0, rpe = 9.0, note = "  tay cầm hẹp  ")
            testDispatcher.scheduler.runCurrent()
            val set = h.viewModel.uiState.value.loggedSetsThisExercise.single()
            assertEquals(9.0, set.rpe!!, 0.0)
            assertEquals("tay cầm hẹp", set.note)
            assertEquals(set, h.workoutRepository.sessions.single().sets.single())
            h.viewModel.updateLoggedSetDetails(0, rpe = null, note = " ")
            testDispatcher.scheduler.runCurrent()
            assertEquals(LoggedSet(1L, 0, 0, 40.0, 8), h.workoutRepository.sessions.single().sets.single())
        } finally {
            h.finish()
        }
    }

    @Test
    fun `applying the progression hint moves the remaining working sets up`() = runTest(testDispatcher) {
        val h = Harness()
        try {
            assertEquals(8, h.viewModel.uiState.value.currentStraight!!.repsMax)
            h.viewModel.applyProgression(42.5)
            val state = h.viewModel.uiState.value
            assertEquals(List(4) { 42.5 }, state.currentStraight!!.plannedSets.map { it.weightKg })
            assertEquals(42.5, state.editableWeightKg, 0.0)
            h.viewModel.applyProgression(30.0) // never down
            assertEquals(42.5, h.viewModel.uiState.value.editableWeightKg, 0.0)
        } finally {
            h.finish()
        }
    }

    @Test
    fun `a session killed after a drop set resumes with the drop in place and the planned sets intact`() = runTest(testDispatcher) {
        val first = Harness()
        try {
            first.complete()
            first.viewModel.addDropSet()
            first.complete()
        } finally {
            first.finish()
        }

        val second = Harness(workoutRepository = first.workoutRepository)
        try {
            val state = second.viewModel.uiState.value
            assertEquals(
                listOf(com.fitviet.app.domain.SetType.NORMAL, com.fitviet.app.domain.SetType.DROP) + List(3) { com.fitviet.app.domain.SetType.NORMAL },
                state.currentStraight!!.plannedSets.map { it.type },
            )
            assertEquals(2, state.currentSetIndex)
            assertEquals(40.0, state.editableWeightKg, 0.0)
            assertEquals(40.0 * 8 + 30.0 * 8, state.sessionTotalVolumeKg, 0.001)
        } finally {
            second.finish()
        }
    }

    @Test
    fun `a template saved after drop sets keeps only the working sets`() = runTest(testDispatcher) {
        val h = Harness()
        try {
            h.complete()
            h.viewModel.addDropSet()
            h.complete()
            h.viewModel.finishSessionNow()
            testDispatcher.scheduler.runCurrent()
            assertTrue(h.viewModel.saveAsTemplate("Ngực"))
            testDispatcher.scheduler.runCurrent()
            val item = h.workoutRepository.savedTemplates.single().second.single()
            assertEquals(1, item.targetSets)
            assertEquals(40.0, item.targetWeightKg!!, 0.0)
        } finally {
            h.finish()
        }
    }

    @Test
    fun `superset rest runs on the rest bar and can be shortened by 15 seconds`() = runTest(testDispatcher) {
        val h = Harness()
        try {
            h.viewModel.jumpToBlock(2)
            h.viewModel.supersetNext() // A -> B
            testDispatcher.scheduler.runCurrent()
            h.tick()
            h.viewModel.supersetNext() // B -> rest
            testDispatcher.scheduler.runCurrent()
            assertEquals(WorkoutPhase.SupersetRest, h.viewModel.uiState.value.phase)
            assertEquals(60, h.viewModel.uiState.value.restTotalSeconds)

            h.viewModel.subtractRest()
            assertEquals(45, h.viewModel.uiState.value.supersetRestSecondsRemaining)
            assertEquals(45, h.viewModel.uiState.value.restTotalSeconds)
            repeat(3) { h.viewModel.subtractRest() }
            val state = h.viewModel.uiState.value
            assertEquals(WorkoutPhase.SupersetWork, state.phase)
            assertEquals(2, state.supersetRound)
        } finally {
            h.finish()
        }
    }
}

/** Wall-clock "now" the harness ViewModels see unless a test overrides it (P0-1 staleness). */
private const val WALL_CLOCK_START_MILLIS = 1_800_000_000_000L

/**
 * Phase 1 checkpoint review (HIGH 1) — pre-existing, not introduced by the Gate 1c rewrite, but it
 * blocked verifying that rewrite: once a session actually starts, [WorkoutViewModel]'s
 * `startElapsedTicker()` launches an unconditional `while (true) { delay(1_000); ... }` in
 * `viewModelScope`. Because [Dispatchers.setMain] points `Dispatchers.Main` (and so
 * `viewModelScope`) at the very same [StandardTestDispatcher] each test's `runTest(testDispatcher)`
 * block runs on, that ticker's suspended `delay` sits on the identical [TestCoroutineScheduler]
 * `runTest` drains to completion when the test body returns — and since the ticker always
 * re-enqueues itself, that drain never reaches "idle" and spins forever (measured at 900s before
 * being force-killed). `onCleared()` is `protected` (AndroidX's own contract), so it can't be
 * called from here directly; `viewModelScope` itself is a public extension property, so cancelling
 * it directly is the standard, non-hacky way to stop this without touching production code or
 * resorting to reflection. Every test that starts a real session (directly or via [Harness.finish])
 * must call this as its last statement so `runTest`'s implicit final drain has nothing left to spin
 * on — see each test body below.
 */
private fun WorkoutViewModel.cancelTickerToAvoidRunTestHang() {
    viewModelScope.cancel()
}
