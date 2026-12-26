package com.fitviet.app.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.fitviet.app.data.repository.MonthlyPlanRepository
import com.fitviet.app.data.repository.MonthlyPlanUserChoices
import com.fitviet.app.data.repository.OnboardingRepository
import com.fitviet.app.data.repository.ProfileRepository
import com.fitviet.app.domain.BodyProfile
import com.fitviet.app.domain.ExerciseDifficulty
import com.fitviet.app.domain.OnboardingGoal
import com.fitviet.app.domain.defaultSplitTemplateFor
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class OnboardingUiState(
    /** W1-F — one of four cards; maps down to the stored NutritionGoal, the first plan's
     * TrainingGoal and the calorie surplus (see [OnboardingGoal]). */
    val goal: OnboardingGoal = OnboardingGoal.BUILD_MUSCLE,
    /** Null = "Phòng gym" (unconstrained), [com.fitviet.app.domain.EquipmentProfiles.HOME_DUMBBELLS]
     * = "Tại nhà", [com.fitviet.app.domain.EquipmentProfiles.BAR_PARK] = "Xà, công viên" (W1-F).
     * Same semantics as [com.fitviet.app.data.local.entity.SettingsEntity.equipmentProfile]. */
    val equipmentProfile: String? = null,
    // Mock pre-selects "4" on the SỐ BUỔI/TUẦN row (see the onboarding mock section).
    val daysPerWeek: Int = 4,
    /** Optional "Tên của bạn" answer — raw field text (may carry leading/trailing spaces while the
     * user is still typing; trimmed on [OnboardingViewModel.submit]). Blank = skipped. Capped at
     * [OnboardingViewModel.MAX_DISPLAY_NAME_LENGTH]. */
    val displayName: String = "",
    /** W3 — "Bạn đã tập bao lâu?"; was always BEGINNER. Drives the first plan's level and Profile. */
    val level: ExerciseDifficulty = ExerciseDifficulty.BEGINNER,
    /** W3 — optional body profile from the summary step (reused [com.fitviet.app.ui.nutrition.BodyProfileSheet]);
     * saved with the answers so nutrition targets are personal from day one. Null = skipped. */
    val bodyProfile: BodyProfile? = null,
    /** W3 — current step of the stepped flow, 0..[OnboardingViewModel.LAST_STEP]. */
    val step: Int = 0,
    val isSubmitting: Boolean = false,
)

/**
 * W3: the same answers, now asked as four short steps (goal · where + days · experience + name ·
 * summary) with the level actually asked and an optional body profile; still one atomic [submit].
 *
 * "Hit & Run" redesign (Gate 2a) — the single-screen onboarding replacing the old
 * GoalLevelScreen + SplitScreen pair. Purely local UI state: the old multi-step flow saved every
 * tap to Room incrementally because progress could be lost navigating between two screens: with
 * only one screen and one explicit submit action, [submit] just writes and generates atomically
 * instead. Level and split are never asked here: level defaults to [ExerciseDifficulty.BEGINNER]
 * (see [OnboardingRepository.updateSelectedLevel] for how Quick Generate later keeps it honest once
 * the user actually picks a level there), and split is auto-derived via [defaultSplitTemplateFor].
 */
class OnboardingViewModel(
    private val onboardingRepository: OnboardingRepository,
    private val monthlyPlanRepository: MonthlyPlanRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun selectGoal(goal: OnboardingGoal) =
        _uiState.update { it.copy(goal = goal, bodyProfile = it.bodyProfile?.copy(goal = goal.nutritionGoal)) }
    fun selectLevel(level: ExerciseDifficulty) = _uiState.update { it.copy(level = level) }

    /** The sheet has its own goal chips; whichever goal it saves becomes the onboarding goal too, so
     * the plan and the nutrition targets never disagree. */
    fun setBodyProfile(profile: BodyProfile) = _uiState.update {
        // The sheet only knows three goals: keep "Tăng cân" when it saved BULK.
        val goal = if (it.goal.nutritionGoal == profile.goal) it.goal else OnboardingGoal.from(profile.goal, weightGain = false)
        it.copy(bodyProfile = profile, goal = goal)
    }
    fun clearBodyProfile() = _uiState.update { it.copy(bodyProfile = null) }

    fun nextStep() = _uiState.update { it.copy(step = (it.step + 1).coerceAtMost(LAST_STEP)) }

    /** False when already on the first step (the caller lets the system handle Back). */
    fun previousStep(): Boolean {
        if (_uiState.value.step == 0) return false
        _uiState.update { it.copy(step = it.step - 1) }
        return true
    }

    fun goToStep(step: Int) = _uiState.update { it.copy(step = step.coerceIn(0, LAST_STEP)) }
    fun selectEquipmentProfile(equipmentProfile: String?) = _uiState.update { it.copy(equipmentProfile = equipmentProfile) }
    fun selectDaysPerWeek(days: Int) = _uiState.update { it.copy(daysPerWeek = days) }

    /** Single-line, length-capped: a pasted multi-line/overlong string is flattened and cut rather
     * than rejected, so the field never appears to "ignore" input. */
    fun updateDisplayName(name: String) = _uiState.update {
        it.copy(displayName = name.replace('\n', ' ').take(MAX_DISPLAY_NAME_LENGTH))
    }

    /**
     * "Tạo lịch & vào tập →" — writes the 3 answers, then generates the first monthly plan
     * directly (the mock's single-tap CTA; the caller navigates straight into the live workout
     * session on success — the exact same no-arg entry point Gate 1c's [com.fitviet.app.ui
     * .workout.WorkoutViewModel] already resolves "today" through, guaranteed trainable by
     * Gate 1d-i's today-anchored offsets). Returns false (a no-op) if already submitting, same
     * double-tap guard [com.fitviet.app.ui.quickgenerate.QuickGenerateViewModel.generate] uses;
     * lets real exceptions propagate for the same reason — caught and toasted at the nav call site,
     * not swallowed here.
     */
    suspend fun submit(): Boolean {
        val state = _uiState.value
        if (state.isSubmitting) return false
        _uiState.update { it.copy(isSubmitting = true) }
        return try {
            onboardingRepository.completeOnboarding(
                goal = state.goal.nutritionGoal,
                equipmentProfile = state.equipmentProfile,
                daysPerWeek = state.daysPerWeek,
                displayName = state.displayName.trim(),
            )
            onboardingRepository.updateSelectedLevel(state.level)
            // Before saveBodyProfile, which sizes the surplus from this flag.
            profileRepository.setWeightGain(state.goal.weightGain)
            // After completeOnboarding: saveBodyProfile also writes selectedGoal (same value).
            state.bodyProfile?.let { profileRepository.saveBodyProfile(it.copy(goal = state.goal.nutritionGoal)) }
            monthlyPlanRepository.generate(
                MonthlyPlanUserChoices(
                    goal = state.goal.trainingGoal,
                    level = state.level,
                    splitTemplate = defaultSplitTemplateFor(state.daysPerWeek),
                    daysPerWeek = state.daysPerWeek,
                    equipmentProfile = state.equipmentProfile,
                ),
                LocalDate.now(),
            )
            true
        } finally {
            _uiState.update { it.copy(isSubmitting = false) }
        }
    }

    companion object {
        const val MAX_DISPLAY_NAME_LENGTH = 24
        /** Steps: 0 goal · 1 where + days · 2 experience + name · 3 summary (+ optional body profile). */
        const val LAST_STEP = 3
    }

    class Factory(
        private val onboardingRepository: OnboardingRepository,
        private val monthlyPlanRepository: MonthlyPlanRepository,
        private val profileRepository: ProfileRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            OnboardingViewModel(onboardingRepository, monthlyPlanRepository, profileRepository) as T
    }
}
