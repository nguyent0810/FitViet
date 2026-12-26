package com.fitviet.app.workoutlive

import com.fitviet.app.domain.RowLabel
import com.fitviet.app.domain.SetRows
import com.fitviet.app.domain.SetType
import com.fitviet.app.ui.workout.PlannedSet
import com.fitviet.app.ui.workout.StraightBlockPlan
import com.fitviet.app.ui.workout.SupersetBlockPlan
import com.fitviet.app.ui.workout.WorkoutBlockPlan
import com.fitviet.app.ui.workout.WorkoutPhase
import com.fitviet.app.ui.workout.WorkoutUiState

/**
 * W1-B — the workout screen's state as the live notification sees it. Pure, so the ViewModel only
 * has to feed it its state and the two clock anchors it keeps outside that state.
 */
object WorkoutLiveStateMapper {

    /**
     * Null when there is no session being trained right now: still loading, the start hub, the
     * finished screen, or a backdated session (logged after the fact, nothing is "đang diễn ra").
     * Ticking fields (seconds remaining, elapsed seconds) are left out on purpose, so equal results
     * mean "nothing to re-post".
     */
    fun map(state: WorkoutUiState, restDeadlineElapsedMillis: Long, sessionStartElapsedMillis: Long): WorkoutLiveState? {
        if (state.isLoading || !state.phase.isInSession || state.isBackdated) return null
        val title = state.dayLabel
        val done = state.doneSetRows
        val total = state.totalSetRows
        val segments = state.blocks.map { block ->
            when (block) {
                is WorkoutBlockPlan.Straight -> block.plan.plannedSets.size
                is WorkoutBlockPlan.Superset -> block.plan.totalRounds * 2
            }
        }
        return when (state.phase) {
            WorkoutPhase.StraightLog -> WorkoutLiveState.Working(title, done, total, segments, sessionStartElapsedMillis, currentStraightSet(state))
            WorkoutPhase.StraightRest -> WorkoutLiveState.Resting(
                sessionTitle = title,
                doneSets = done,
                totalSets = total,
                blockSetCounts = segments,
                sessionStartElapsedMillis = sessionStartElapsedMillis,
                restEndsAtElapsedMillis = restDeadlineElapsedMillis,
                restTotalSeconds = state.restTotalSeconds,
                next = state.pendingNextBlockIndex
                    ?.let { index -> state.blocks.getOrNull(index)?.let { firstOpenSet(state, it) } }
                    ?: currentStraightSet(state),
            )
            WorkoutPhase.SupersetWork -> WorkoutLiveState.Working(title, done, total, segments, sessionStartElapsedMillis, currentSupersetSet(state))
            WorkoutPhase.SupersetRest -> WorkoutLiveState.Resting(
                sessionTitle = title,
                doneSets = done,
                totalSets = total,
                blockSetCounts = segments,
                sessionStartElapsedMillis = sessionStartElapsedMillis,
                restEndsAtElapsedMillis = restDeadlineElapsedMillis,
                restTotalSeconds = state.restTotalSeconds,
                next = (state.currentBlock as? WorkoutBlockPlan.Superset)?.plan?.let { roundSet(it, round = state.supersetRound + 1, sub = 0) },
                isSupersetRest = true,
            )
            WorkoutPhase.SupersetBlockDone -> WorkoutLiveState.Working(title, done, total, segments, sessionStartElapsedMillis, current = null)
            else -> null
        }
    }

    /** The straight block's set at the cursor, with the values the user is about to log. */
    private fun currentStraightSet(state: WorkoutUiState): LiveSetInfo? {
        val plan = state.currentStraight ?: return null
        if (state.currentSetIndex !in plan.plannedSets.indices) return null
        return straightSet(plan, state.currentSetIndex, state.editableWeightKg, state.editableReps)
    }

    private fun currentSupersetSet(state: WorkoutUiState): LiveSetInfo? {
        val plan = (state.currentBlock as? WorkoutBlockPlan.Superset)?.plan ?: return null
        if (state.supersetRound > plan.totalRounds) return null
        return roundSet(plan, state.supersetRound, state.supersetSub).copy(weightKg = state.editableWeightKg, reps = state.editableReps)
    }

    /** The first set still to do in [block] (the hand-off target of an inter-exercise rest). */
    private fun firstOpenSet(state: WorkoutUiState, block: WorkoutBlockPlan): LiveSetInfo? = when (block) {
        is WorkoutBlockPlan.Straight -> {
            val index = state.loggedFor(block.plan.exerciseOrder).size
            block.plan.plannedSets.getOrNull(index)?.let { straightSet(block.plan, index, it.weightKg, it.reps) }
        }
        is WorkoutBlockPlan.Superset -> {
            val round = state.loggedFor(block.plan.orderB).size + 1
            if (round > block.plan.totalRounds) null else roundSet(block.plan, round, sub = 0)
        }
    }

    /** Warm-ups and working sets are numbered separately ("Khởi động 1/2", then "Set 1/3"), like
     * the set table reads; a drop set (W2-G) names the working set it continues. */
    private fun straightSet(plan: StraightBlockPlan, index: Int, weightKg: Double, reps: Int): LiveSetInfo {
        val rows: List<PlannedSet> = plan.plannedSets
        val row = rows[index]
        val label = SetRows.labels(rows.map { it.type })[index]
        val (number, count) = when (label) {
            is RowLabel.Warmup -> label.number to rows.count { it.isWarmup }
            is RowLabel.Working -> label.number to rows.count { it.type.isNumberedWorkingSet }
            is RowLabel.Drop -> label.parentNumber to rows.count { it.type.isNumberedWorkingSet }
        }
        return LiveSetInfo(
            exerciseNameVi = plan.exercise.nameVi,
            exerciseNameEn = plan.exercise.nameEn,
            setNumber = number,
            setCount = count,
            weightKg = weightKg,
            reps = reps,
            isWarmup = row.isWarmup,
            isDrop = row.type == SetType.DROP,
        )
    }

    private fun roundSet(plan: SupersetBlockPlan, round: Int, sub: Int): LiveSetInfo {
        val exercise = if (sub == 0) plan.exerciseA else plan.exerciseB
        val planned = if (sub == 0) plan.plannedA else plan.plannedB
        return LiveSetInfo(
            exerciseNameVi = exercise.nameVi,
            exerciseNameEn = exercise.nameEn,
            setNumber = round.coerceAtMost(plan.totalRounds),
            setCount = plan.totalRounds,
            weightKg = planned.weightKg,
            reps = planned.reps,
            isSupersetRound = true,
        )
    }
}
