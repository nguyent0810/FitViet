package com.fitviet.app.ui.programs

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.entity.MonthlyPlanDayEntity
import com.fitviet.app.data.local.entity.MonthlyPlanEntity
import com.fitviet.app.data.local.entity.MonthlyPlanWeekEntity
import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.data.preferences.StartedProgramStore
import com.fitviet.app.data.repository.ExerciseRepository
import com.fitviet.app.data.repository.MonthlyPlanRepository
import com.fitviet.app.data.repository.ProgramRepository
import com.fitviet.app.domain.MonthlyPlanProgress
import com.fitviet.app.domain.MonthlyPlanProgressSummary
import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.ProgramPresets
import com.fitviet.app.domain.ProgramPreviewBuilder
import com.fitviet.app.domain.SplitTemplate
import com.fitviet.app.domain.TodayMonthlyPlanCard
import com.fitviet.app.util.VietnameseText
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

/** Filter chip tag; null means "Tất cả" (no tag filter). */
data class ProgramFilter(@StringRes val labelRes: Int, val tag: String?)

val PROGRAM_FILTERS = listOf(
    ProgramFilter(R.string.programs_filter_all, null),
    ProgramFilter(R.string.programs_filter_muscle_gain, "Tăng cơ"),
    ProgramFilter(R.string.programs_filter_fat_loss, "Giảm mỡ"),
    ProgramFilter(R.string.programs_filter_home, "Tại nhà"),
    ProgramFilter(R.string.programs_filter_gym, "Phòng gym"),
    ProgramFilter(R.string.programs_filter_beginner, ProgramPresets.TAG_BEGINNER),
)

data class ProgramsUiState(
    val searchQuery: String = "",
    val selectedFilterIndex: Int = 0,
    /** Programs matching the selected filter chip. The text query is applied by the screen, which
     * matches the *displayed* (localized) title too — see [matchesProgramQuery]. */
    val programs: List<ProgramCardUi> = emptyList(),
    /** False until the program list has loaded once, so the screen shows a skeleton, not "no results". */
    val isLoaded: Boolean = false,
    /** Only populated while actively searching — the placeholder text says "Tìm giáo án, bài tập…". */
    val matchingExercises: List<ExerciseEntity> = emptyList(),
    /** Redesign Gate 2b — whether generating would replace an already-active monthly plan, so the
     * "Tạo lịch tháng tự động" entry point asks first. */
    val hasActivePlan: Boolean = false,
    /** Redesign Phase 3a — the Kế hoạch tab's progress/today/upcoming-days card cluster. Null with
     * no active plan (the tab falls back to its empty-state CTA instead). */
    val activePlan: ActivePlanUi? = null,
)

/** W2-I — one program card: the program, how hard it works each muscle (0..4, empty until the
 * exercise catalog has loaded) and whether the active plan was started from it. */
data class ProgramCardUi(
    val program: ProgramEntity,
    val focus: Map<MuscleRegion, Int>,
    val isActive: Boolean,
)

/** W2-I — accent-insensitive, any word order; [texts] are what the card shows (localized title,
 * audience) plus the stored title, so "day keo chan" finds "Đẩy · Kéo · Chân 6 buổi". */
fun matchesProgramQuery(query: String, texts: List<String>): Boolean {
    if (query.isBlank()) return true
    val haystack = texts.joinToString(" ") { VietnameseText.normalize(it) }
    return VietnameseText.matches(haystack, query)
}

/** Redesign Phase 3a. */
data class ActivePlanUi(
    /** Real value for the mock's literal "PLAN THÁNG 8" — this app has no separate plan name, so
     * the calendar month the plan was created in (1-12, local timezone) is the only real
     * substitute. */
    val creationMonth: Int,
    val splitTemplate: SplitTemplate,
    val totalWeeks: Int,
    val progress: MonthlyPlanProgressSummary,
    /** Reused as-is from [com.fitviet.app.data.repository.MonthlyPlanRepository.observeTodaySession]
     * — the exact same resolution Dashboard's Today card and the bare `workout` route already
     * share, so the Kế hoạch tab never disagrees with either about what "today" means. */
    val todayCard: TodayMonthlyPlanCard,
    /** "NGÀY N/T" — null together with [todayCard] not carrying a `dayId` (RestDay/PlanFinished/
     * NoPlan). */
    val dayOfPlan: Int?,
    /** The next 2 upcoming (not-yet-reached) days, for a short preview — the full month lives one
     * drill-in away at [com.fitviet.app.ui.monthlyplan.MonthlyPlanDetailScreen]. */
    val upcomingDays: List<UpcomingDayUi>,
)

data class UpcomingDayUi(
    val dayId: Long,
    val dayOfPlan: Int,
    val dayOfWeek: DayOfWeek,
    val isRestDay: Boolean,
    val sessionType: String?,
)

private data class ProgramsStage1(
    val programs: List<ProgramEntity>,
    val query: String,
    val filterIndex: Int,
    val exercises: List<ExerciseEntity>?,
    val activePlanId: Long?,
)

/** Redesign Phase 3a — the active plan's own raw data, joined via a sibling flow to
 * [ProgramsStage1] rather than nested inside its `combine{}` — nesting a second
 * `observeActivePlanId().flatMapLatest{}` inside the block that runs per [ProgramsStage1] emission
 * would re-subscribe to the plan/day-list query on every search-query/filter keystroke, not just on
 * a real plan-id change (the exact anti-pattern the Phase 2 checkpoint review's M4 finding caught
 * in [com.fitviet.app.data.repository.DashboardRepository]). Null with no active plan. */
private data class PlanStage(
    val plan: MonthlyPlanEntity,
    val weeks: List<MonthlyPlanWeekEntity>,
    val days: List<MonthlyPlanDayEntity>,
    val completedDayIds: Set<Long>,
    val todayCard: TodayMonthlyPlanCard,
)

class ProgramsViewModel(
    private val programRepository: ProgramRepository,
    private val monthlyPlanRepository: MonthlyPlanRepository,
    private val exerciseRepository: ExerciseRepository,
    private val startedProgramStore: StartedProgramStore,
    private val databaseReady: Deferred<Unit>,
) : ViewModel() {
    private val searchQuery = MutableStateFlow("")
    private val selectedFilterIndex = MutableStateFlow(0)

    // Awaits seeding first — a one-shot read taken before the async seed transaction commits
    // would otherwise emit an empty exercise list once and never refresh (unlike the programs
    // Flow above, which is Room-observed and updates on its own).
    private val allExercises = flow<List<ExerciseEntity>?> {
        databaseReady.await()
        emit(exerciseRepository.getAll())
    }.onStart { emit(null) }

    /** W2-I — per-program muscle focus for the cards' body maps: each program's first generated
     * week, built off the main thread once the catalog is in. Recomputed only when the program list
     * or catalog changes, never per keystroke. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val focusByProgramId = combine(programRepository.observeAll(), allExercises) { programs, catalog -> programs to catalog }
        .mapLatest { (programs, catalog) ->
            if (catalog.isNullOrEmpty()) {
                emptyMap()
            } else {
                withContext(Dispatchers.Default) {
                    programs.associate { program ->
                        val params = ProgramPresets.paramsFor(program, userEquipmentProfile = null, catalog = catalog)
                        program.id to (ProgramPreviewBuilder.build(params, catalog, today)?.focus ?: emptyMap())
                    }
                }
            }
        }
        .onStart { emit(emptyMap()) }

    // Recomputed once per ViewModel instance rather than a full day-ticker (see
    // com.fitviet.app.data.repository.DayTicker) — this tab isn't a long-lived background
    // subscription the way Dashboard is, so the small risk of "today" going stale across a
    // midnight rollover while the tab happens to stay open is an accepted, deliberate scope call,
    // same precedent as WorkoutViewModel.resolveTodaySessionAndStart's own `LocalDate.now()`.
    private val today = LocalDate.now()

    // Gate 3a review — observeActivePlanId() re-runs on ANY settings-row write (profile edits,
    // onboarding changes, the superset-hint flag, lastCelebratedStreakDays, ...), not just an
    // actual plan-id change, since it has no distinctUntilChanged of its own. Applied here so an
    // unrelated settings write can't tear down and re-subscribe planFlow's 5 inner queries.
    private val activePlanIdFlow = monthlyPlanRepository.observeActivePlanId().distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val planFlow = activePlanIdFlow.flatMapLatest { planId ->
        if (planId == null) {
            flowOf(null)
        } else {
            combine(
                monthlyPlanRepository.observePlan(planId),
                monthlyPlanRepository.observeWeeksForPlan(planId),
                monthlyPlanRepository.observeDaysForPlan(planId),
                monthlyPlanRepository.observeCompletedDayIds(planId),
                monthlyPlanRepository.observeTodaySession(today),
            ) { plan, weeks, days, completedDayIds, todayCard ->
                plan?.let { PlanStage(it, weeks, days, completedDayIds, todayCard) }
            }
        }
    }
        // Decouples uiState's first emission from planFlow's own (potentially several-query)
        // first emission, so the search/filter/program-list part of the screen (which doesn't
        // read `activePlan`) isn't held back by monthly-plan data it doesn't need. Traded off
        // against a warm re-subscribe (returning to the tab after WhileSubscribed's 5s window)
        // briefly showing activePlan = null before planFlow's real value lands — cosmetic, and
        // the cold-start gain this buys is likely dwarfed by allExercises' own databaseReady
        // wait anyway, so this is left as a minor, self-correcting flicker rather than solved
        // properly (e.g. caching the last non-null PlanStage across resubscribes).
        .onStart { emit(null) }

    private val programsFlow = programRepository.observeAll().map<List<ProgramEntity>, List<ProgramEntity>?> { it }.onStart { emit(null) }

    val uiState: StateFlow<ProgramsUiState> = combine(
        programsFlow,
        searchQuery,
        selectedFilterIndex,
        allExercises,
        activePlanIdFlow,
    ) { programs, query, filterIndex, exercises, activePlanId ->
        programs?.let { ProgramsStage1(it, query, filterIndex, exercises, activePlanId) }
    }.combine(planFlow) { stage1, planStage -> stage1 to planStage }
        .combine(focusByProgramId) { pair, focus -> Triple(pair.first, pair.second, focus) }
        .combine(startedProgramStore.started) { (stage1, planStage, focus), started ->
            if (stage1 == null) return@combine ProgramsUiState()
            val tag = PROGRAM_FILTERS[stage1.filterIndex].tag
            val activeProgramUuid = started?.takeIf { planStage != null && it.planUuid == planStage.plan.uuid }?.programUuid
            val cards = stage1.programs
                .filter { tag == null || it.tags.contains(tag) }
                .map { ProgramCardUi(it, focus[it.id].orEmpty(), isActive = it.uuid == activeProgramUuid) }
                // The program you're on comes first: it is the one you came back to look at.
                .sortedByDescending { it.isActive }
            val normalizedQuery = VietnameseText.normalize(stage1.query)
            val matchingExercises = if (normalizedQuery.isBlank()) {
                emptyList()
            } else {
                stage1.exercises.orEmpty().filter {
                    VietnameseText.normalize(it.nameVi).contains(normalizedQuery) ||
                        VietnameseText.normalize(it.nameEn).contains(normalizedQuery)
                }
            }
            ProgramsUiState(
                searchQuery = stage1.query,
                selectedFilterIndex = stage1.filterIndex,
                programs = cards,
                isLoaded = true,
                matchingExercises = matchingExercises,
                hasActivePlan = stage1.activePlanId != null,
                activePlan = planStage?.let(::toActivePlanUi),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgramsUiState())

    private fun toActivePlanUi(stage: PlanStage): ActivePlanUi {
        val resolvedTodayDayId = when (val card = stage.todayCard) {
            is TodayMonthlyPlanCard.Training -> card.dayId
            is TodayMonthlyPlanCard.Unavailable -> card.dayId
            is TodayMonthlyPlanCard.Completed -> card.dayId
            else -> null
        }
        val upcomingDays = stage.days
            .filter { it.effectiveEpochDay > today.toEpochDay() }
            .sortedBy { it.effectiveEpochDay }
            .take(2)
            .map { d ->
                UpcomingDayUi(
                    dayId = d.id,
                    dayOfPlan = MonthlyPlanProgress.dayOfPlan(stage.days, d.id) ?: 0,
                    dayOfWeek = LocalDate.ofEpochDay(d.effectiveEpochDay).dayOfWeek,
                    isRestDay = d.isRestDay,
                    sessionType = d.sessionType,
                )
            }
        return ActivePlanUi(
            creationMonth = Instant.ofEpochMilli(stage.plan.createdAtEpochMillis).atZone(ZoneId.systemDefault()).monthValue,
            splitTemplate = SplitTemplate.entries.find { it.name == stage.plan.splitTemplate } ?: SplitTemplate.FULL_BODY,
            totalWeeks = stage.plan.totalWeeks,
            progress = MonthlyPlanProgress.summarize(stage.weeks, stage.days, stage.completedDayIds, today),
            todayCard = stage.todayCard,
            dayOfPlan = resolvedTodayDayId?.let { MonthlyPlanProgress.dayOfPlan(stage.days, it) },
            upcomingDays = upcomingDays,
        )
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onFilterSelected(index: Int) {
        selectedFilterIndex.value = index
    }

    class Factory(
        private val programRepository: ProgramRepository,
        private val monthlyPlanRepository: MonthlyPlanRepository,
        private val exerciseRepository: ExerciseRepository,
        private val startedProgramStore: StartedProgramStore,
        private val databaseReady: Deferred<Unit>,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ProgramsViewModel(programRepository, monthlyPlanRepository, exerciseRepository, startedProgramStore, databaseReady) as T
    }
}

