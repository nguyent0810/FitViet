package com.fitviet.app.ui.programs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.data.preferences.StartedProgram
import com.fitviet.app.data.preferences.StartedProgramStore
import com.fitviet.app.data.repository.ExerciseRepository
import com.fitviet.app.data.repository.MonthlyPlanRepository
import com.fitviet.app.data.repository.MonthlyPlanUserChoices
import com.fitviet.app.data.repository.OnboardingRepository
import com.fitviet.app.data.repository.ProgramRepository
import com.fitviet.app.domain.MonthlyPlanProgress
import com.fitviet.app.domain.ProgramPresets
import com.fitviet.app.domain.ProgramPreview
import com.fitviet.app.domain.ProgramPreviewBuilder
import com.fitviet.app.domain.SplitTemplate
import java.time.LocalDate
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

/** W2-I — the plan a start would replace, for the confirmation sheet's "what happens" lines. */
data class CurrentPlanUi(
    val splitTemplate: SplitTemplate,
    val currentWeek: Int,
    val totalWeeks: Int,
    val completedSessions: Int,
    val totalSessions: Int,
)

data class ProgramDetailUiState(
    val isLoading: Boolean = true,
    /** Null once loaded: the program doesn't exist (any more). */
    val program: ProgramEntity? = null,
    /** The 4-week block starting it today would generate, on the user's own equipment. Null while
     * building or when the generator can't build it ([isPreviewLoading] tells which). */
    val preview: ProgramPreview? = null,
    val isPreviewLoading: Boolean = true,
    /** The active monthly plan was started from this program. */
    val isActiveProgram: Boolean = false,
    /** Null without an active plan. */
    val currentPlan: CurrentPlanUi? = null,
    val isStarting: Boolean = false,
)

/**
 * W2-I — program detail: who it's for, why, the muscles it works, a week-by-week preview of the block
 * it would generate (deload week marked), and the start/switch flow. Starting is the only write; the
 * preview is computed, never stored.
 */
class ProgramDetailViewModel(
    private val programId: Long,
    private val programRepository: ProgramRepository,
    private val monthlyPlanRepository: MonthlyPlanRepository,
    private val onboardingRepository: OnboardingRepository,
    private val exerciseRepository: ExerciseRepository,
    private val startedProgramStore: StartedProgramStore,
    private val databaseReady: Deferred<Unit>,
    private val today: () -> LocalDate = LocalDate::now,
) : ViewModel() {
    private val isStarting = MutableStateFlow(false)

    private val programFlow: Flow<ProgramEntity?> = programRepository.observeAll()
        .map { programs -> programs.firstOrNull { it.id == programId } }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val previewFlow: Flow<Pair<Boolean, ProgramPreview?>> = programFlow
        .mapLatest { program ->
            if (program == null) return@mapLatest false to null
            databaseReady.await()
            val catalog = exerciseRepository.getAll()
            val userProfile = onboardingRepository.getSelections().equipmentProfile
            val preview = withContext(Dispatchers.Default) {
                ProgramPreviewBuilder.build(ProgramPresets.paramsFor(program, userProfile, catalog), catalog, today())
            }
            false to preview
        }
        .onStart { emit(true to null) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val currentPlanFlow: Flow<Pair<String, CurrentPlanUi>?> = monthlyPlanRepository.observeActivePlanId()
        .distinctUntilChanged()
        .flatMapLatest { planId ->
            if (planId == null) {
                flowOf(null)
            } else {
                combine(
                    monthlyPlanRepository.observePlan(planId),
                    monthlyPlanRepository.observeWeeksForPlan(planId),
                    monthlyPlanRepository.observeDaysForPlan(planId),
                    monthlyPlanRepository.observeCompletedDayIds(planId),
                ) { plan, weeks, days, completed ->
                    plan ?: return@combine null
                    val summary = MonthlyPlanProgress.summarize(weeks, days, completed, today())
                    plan.uuid to CurrentPlanUi(
                        splitTemplate = SplitTemplate.entries.find { it.name == plan.splitTemplate } ?: SplitTemplate.FULL_BODY,
                        currentWeek = summary.currentWeekNumber ?: 1,
                        totalWeeks = plan.totalWeeks,
                        completedSessions = summary.completedSessions,
                        totalSessions = summary.totalSessions,
                    )
                }
            }
        }

    private val loadedProgram: Flow<Pair<Boolean, ProgramEntity?>> = flow {
        databaseReady.await()
        emitAll(programFlow.map { false to it })
    }.onStart { emit(true to null) }

    val uiState: StateFlow<ProgramDetailUiState> = combine(
        loadedProgram,
        previewFlow,
        currentPlanFlow,
        startedProgramStore.started,
        isStarting,
    ) { (loading, program), (previewLoading, preview), currentPlan, started, starting ->
        ProgramDetailUiState(
            isLoading = loading,
            program = program,
            preview = preview,
            isPreviewLoading = previewLoading,
            isActiveProgram = program != null && currentPlan != null && started != null &&
                started.planUuid == currentPlan.first && started.programUuid == program.uuid,
            currentPlan = currentPlan?.second,
            isStarting = starting,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgramDetailUiState())

    /**
     * Generates a monthly plan from this program, replacing the active one (marked SUPERSEDED; its
     * logged sessions stay), and remembers which program it came from. The equipment profile is the
     * stricter of the program's and the user's onboarding answer (see [ProgramPresets.paramsFor]).
     * False if a start is already running or the program is gone.
     */
    suspend fun start(): Boolean {
        if (isStarting.value) return false
        isStarting.value = true
        return try {
            databaseReady.await()
            val program = programFlow.first() ?: return false
            val params = ProgramPresets.paramsFor(
                program = program,
                userEquipmentProfile = onboardingRepository.getSelections().equipmentProfile,
                catalog = exerciseRepository.getAll(),
            )
            val planId = monthlyPlanRepository.generate(
                MonthlyPlanUserChoices(
                    goal = params.goal,
                    level = params.level,
                    splitTemplate = params.splitTemplate,
                    daysPerWeek = params.daysPerWeek,
                    customSplitDays = params.customSplitDays,
                    equipmentProfile = params.equipmentProfile,
                    sessionDurationTargetMinutes = params.sessionDurationTargetMinutes,
                    exclusionExerciseIds = params.exclusionExerciseIds,
                ),
                today(),
            )
            monthlyPlanRepository.observePlan(planId).first()?.let { plan ->
                startedProgramStore.record(StartedProgram(programUuid = program.uuid, planUuid = plan.uuid))
            }
            true
        } finally {
            isStarting.value = false
        }
    }

    /** The program's JSON file content, for the share sheet. */
    suspend fun exportJson(): String? = programRepository.exportProgram(programId)

    class Factory(
        private val programId: Long,
        private val programRepository: ProgramRepository,
        private val monthlyPlanRepository: MonthlyPlanRepository,
        private val onboardingRepository: OnboardingRepository,
        private val exerciseRepository: ExerciseRepository,
        private val startedProgramStore: StartedProgramStore,
        private val databaseReady: Deferred<Unit>,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ProgramDetailViewModel(
            programId, programRepository, monthlyPlanRepository, onboardingRepository, exerciseRepository, startedProgramStore, databaseReady,
        ) as T
    }
}
