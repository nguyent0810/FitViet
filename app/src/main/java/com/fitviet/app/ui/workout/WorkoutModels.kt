package com.fitviet.app.ui.workout

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.SetType
import com.fitviet.app.util.formatOneDecimal

/** One row of an exercise's set table. [type] (W2-G) says how it counts — see [SetType]. */
data class PlannedSet(val weightKg: Double, val reps: Int, val type: SetType = SetType.NORMAL) {
    /** P1-4 shorthand kept for callers that only know warm-up vs working. */
    constructor(weightKg: Double, reps: Int, isWarmup: Boolean) : this(weightKg, reps, if (isWarmup) SetType.WARMUP else SetType.NORMAL)

    /** A warm-up row — logged and shown, never counted in volume or PRs. */
    val isWarmup: Boolean get() = type.isWarmup
}

/** A straight-set block: one exercise, sets performed one after another with rest in between. */
data class StraightBlockPlan(
    val exercise: ExerciseEntity,
    val plannedSets: List<PlannedSet>,
    /** Planned with the "Tăng dần" set style. */
    val isAscending: Boolean = false,
    /** Stable `set_logs.exerciseOrder` of this exercise in the session. Assigned by
     * [WorkoutViewModel] when the session is built (planners leave the -1 default), and kept when
     * exercises are reordered so logged sets keep pointing at the right exercise. */
    val exerciseOrder: Int = -1,
    /** W2-G — top of the planned rep range, for the "đủ rep trần" progression hint; null when unknown. */
    val repsMax: Int? = null,
) {
    /** Numbered working sets (drops belong to their top set, warm-ups don't count). */
    val workingSetCount: Int get() = plannedSets.count { it.type.isNumberedWorkingSet }
    val hasWarmups: Boolean get() = plannedSets.any { it.isWarmup }
}

/** A superset block: two exercises performed back-to-back with no rest, then rest, for N rounds. */
data class SupersetBlockPlan(
    val exerciseA: ExerciseEntity,
    val plannedA: PlannedSet,
    val exerciseB: ExerciseEntity,
    val plannedB: PlannedSet,
    val totalRounds: Int,
    /** Stable `exerciseOrder`s of A and B — see [StraightBlockPlan.exerciseOrder]. */
    val orderA: Int = -1,
    val orderB: Int = -1,
)

sealed class WorkoutBlockPlan {
    data class Straight(val plan: StraightBlockPlan) : WorkoutBlockPlan()
    data class Superset(val plan: SupersetBlockPlan) : WorkoutBlockPlan()

    /** The `exerciseOrder`s this block logs under: one for a straight block, A then B for a superset. */
    val orders: List<Int>
        get() = when (this) {
            is Straight -> listOf(plan.exerciseOrder)
            is Superset -> listOf(plan.orderA, plan.orderB)
        }

    /** Stable identity of the block within a session (survives reordering). */
    val key: Int get() = orders.first()

    val exercises: List<ExerciseEntity>
        get() = when (this) {
            is Straight -> listOf(plan.exercise)
            is Superset -> listOf(plan.exerciseA, plan.exerciseB)
        }
}

/** A set as actually performed, ready to persist to Room. */
data class LoggedSet(
    val exerciseId: Long,
    val exerciseOrder: Int,
    val setIndex: Int,
    val weightKg: Double,
    val reps: Int,
    val type: SetType = SetType.NORMAL,
    /** W2-G — optional effort rating, 6.0–10.0 in half steps. */
    val rpe: Double? = null,
    /** W2-G — optional note for this one set. */
    val note: String? = null,
) {
    constructor(exerciseId: Long, exerciseOrder: Int, setIndex: Int, weightKg: Double, reps: Int, isWarmup: Boolean) :
        this(exerciseId, exerciseOrder, setIndex, weightKg, reps, if (isWarmup) SetType.WARMUP else SetType.NORMAL)

    val isWarmup: Boolean get() = type.isWarmup

    /** Volume this set adds: warm-ups never count (P1-4); drop sets do. */
    val volumeKg: Double get() = if (type.countsTowardVolume) weightKg * reps else 0.0

    /** The same row as the plan/table sees it. */
    fun asPlanned(): PlannedSet = PlannedSet(weightKg, reps, type)
}

/** RPE choices offered in the player: 6 to 10 in half steps. */
val RPE_VALUES: List<Double> = (12..20).map { it / 2.0 }

/** Longest per-set note kept. */
const val MAX_SET_NOTE_LENGTH = 200

/**
 * Weight shown on the live-session screens. One decimal is exactly what
 * the stepper's 2.5 kg step and direct entry's 0.5 kg snap need.
 *
 * Lives in this plain-Kotlin file (not next to the steppers that use it most) because
 * [WorkoutViewModel] formats its PR badge with it too, and the ViewModel's JVM unit tests shouldn't
 * have to load a Compose UI file to do that.
 */
internal fun formatSetWeight(kg: Double): String = formatOneDecimal(kg)

/** Redesign Gate 1c's reason for [WorkoutPhase.NoSessionToday] — reuses the exact same "nothing to
 * train today" outcomes Dashboard's [com.fitviet.app.domain.TodayMonthlyPlanCard] already
 * distinguishes, so [com.fitviet.app.ui.workout.NoSessionTodayContent] can show the same copy the
 * hero card would have shown instead of inventing separate wording. [ALREADY_COMPLETED] (Phase 2
 * checkpoint) mirrors [com.fitviet.app.domain.TodayMonthlyPlanCard.Completed] — reached only if the
 * bare `workout` entry point is opened after today's session is already locked. */
/** [CHOOSE] (P1-3): the start hub was opened on purpose, not because today has nothing planned. */
enum class NoSessionReason { REST_DAY, UNAVAILABLE, PLAN_FINISHED, ALREADY_COMPLETED, CHOOSE }

sealed class WorkoutPhase {
    /** Redesign Gate 1c replaced the old "pick a time budget" duration picker: a no-arg entry
     * (bottom-nav FAB) now resolves today's "Hit & Run" monthly-plan session itself via
     * [com.fitviet.app.data.repository.MonthlyPlanRepository.observeTodaySession] instead of
     * asking the user to size a generic session. This phase is the "nothing to train today"
     * outcome (rest day / a training day that resolved to zero exercises / the plan ran out) —
     * see [WorkoutViewModel.resolveTodaySessionAndStart]. */
    data class NoSessionToday(val reason: NoSessionReason) : WorkoutPhase()
    /** No active monthly plan at all — [com.fitviet.app.ui.workout.WorkoutScreen] reacts to this
     * by navigating to Quick Generate instead of rendering session content, since there's nothing
     * to log yet ([WorkoutViewModel] itself never navigates). */
    data object AwaitingPlanGeneration : WorkoutPhase()
    data object StraightLog : WorkoutPhase()
    // Redesign Gate 4a-i/4a-ii — the straight path's old interstitial (StraightBlockDone) between
    // exercises is gone: completing a block's last set now goes straight to an inter-exercise
    // StraightRest that hands off to the next block, matching the mock's own completeSet (see
    // WorkoutViewModel.completeCurrentSet's own doc). No replacement case needed — StraightRest
    // already covers it.
    data object StraightRest : WorkoutPhase()
    data object SupersetWork : WorkoutPhase()
    data object SupersetRest : WorkoutPhase()
    data object SupersetBlockDone : WorkoutPhase()
    data object SessionFinished : WorkoutPhase()

    /** True while a session is actually being trained (logging or resting) — the phases where
     * leaving would discard unsaved progress. [WorkoutScreen] keys its Back confirmation and its
     * keep-screen-on on this. An exhaustive `when` on purpose: a phase added later has to be
     * classified here rather than silently defaulting to "not in session". */
    val isInSession: Boolean
        get() = when (this) {
            StraightLog, StraightRest, SupersetWork, SupersetRest, SupersetBlockDone -> true
            is NoSessionToday, AwaitingPlanGeneration, SessionFinished -> false
        }
}
