package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.entity.MonthlyPlanExerciseEntity
import kotlin.math.round

/**
 * The pure decision behind Exercise Detail's "Thêm vào buổi hôm nay" action — everything
 * [com.fitviet.app.data.repository.MonthlyPlanRepository.addExerciseToToday] needs to decide that
 * does NOT touch Room, so it is unit-testable without a database (same "pure decide, transactional
 * persist" split as [MonthlyPlanTodayResolver]/[MonthlyPlanGenerator]).
 *
 * The repository resolves today's plan day with [MonthlyPlanTodayResolver.classify] (the exact
 * resolution the Dashboard Today card and the live session use), loads that day's exercise rows
 * and its "has any linked workout session" lock flag, then asks [decide].
 */
object AddExerciseToTodayPlanner {

    sealed interface Decision {
        /** No active plan, the plan has no row for today, today is a rest day, or today's training
         * day has no exercises at all ([TodayMonthlyPlanCard.Unavailable]) — nothing to add to. */
        data object NoTrainableDay : Decision

        /** Today's session already has a linked workout session (in progress, abandoned or
         * finished) — the same lock rule regenerate/swap enforce, so its exercise list is frozen. */
        data object DayLocked : Decision

        /** The exercise is already one of today's rows; adding it again would duplicate it. */
        data object AlreadyInSession : Decision

        /** Go ahead: append to [dayId] at [orderIndex] (one past the current last row). */
        data class Append(val dayId: Long, val orderIndex: Int) : Decision
    }

    /**
     * @param todayState today's classification for the active plan.
     * @param dayExercises the resolved day's current rows (ignored unless [todayState] is
     *   [TodayPlanDayState.HasSession]); any order.
     * @param hasLinkedSession true if ANY workout session row references that day.
     */
    fun decide(
        todayState: TodayPlanDayState,
        dayExercises: List<MonthlyPlanExerciseEntity>,
        hasLinkedSession: Boolean,
        exerciseId: Long,
    ): Decision {
        val session = todayState as? TodayPlanDayState.HasSession ?: return Decision.NoTrainableDay
        if (hasLinkedSession) return Decision.DayLocked
        if (dayExercises.isEmpty()) return Decision.NoTrainableDay
        if (dayExercises.any { it.exerciseId == exerciseId }) return Decision.AlreadyInSession
        // max()+1 rather than size: rows are not guaranteed to be densely indexed (a swap keeps the
        // replaced row's own index, a future removal could leave a gap), and a duplicate
        // orderIndex would make the day's ORDER BY orderIndex non-deterministic.
        val nextIndex = dayExercises.maxOf { it.orderIndex } + 1
        return Decision.Append(dayId = session.dayId, orderIndex = nextIndex)
    }

    /**
     * The tier a hand-picked exercise is filed under. It was not chosen by the generator's tier
     * plan, so this only has to be (a) a valid [ExerciseTier] and (b) the one a later "swap this
     * exercise" would re-pick a sensible replacement from: compound movements as
     * [ExerciseTier.SECONDARY_COMPOUND], everything else as [ExerciseTier.ISOLATION] — exactly how
     * [MonthlyPlanGenerator]'s own tier filter splits the catalog by movement type.
     */
    fun tierFor(movementType: String): ExerciseTier =
        if (movementType == MovementType.COMPOUND.name) ExerciseTier.SECONDARY_COMPOUND else ExerciseTier.ISOLATION

    /** `selectionReasonCode` for a user-added row — same pipe-delimited shape as the generator's
     * own trace, with a leading marker that says a person, not the generator, picked it. */
    fun reasonCode(muscleGroupCode: String): String = "$USER_ADDED_REASON|$muscleGroupCode"

    const val USER_ADDED_REASON = "USER_ADDED"

    data class Prescription(val targetSets: Int, val targetRepsMin: Int, val targetRepsMax: Int)

    /**
     * Last-resort prescription, used only when the generator's own progression can't be applied
     * (the exercise's muscle-group code or the plan's stored enum names don't parse — not expected
     * for seeded data, but never a reason to crash or refuse the add). Derived purely from the
     * exercise's own authored suggestion: the midpoint of its suggested sets (the same base the
     * generator starts every progression from) and its suggested rep range, each clamped to at
     * least 1 and to a well-ordered range.
     */
    fun fallbackPrescription(exercise: ExerciseEntity): Prescription {
        val sets = round((exercise.suggestedSetsMin + exercise.suggestedSetsMax) / 2.0).toInt().coerceAtLeast(1)
        val repsMin = exercise.suggestedRepsMin.coerceAtLeast(1)
        val repsMax = exercise.suggestedRepsMax.coerceAtLeast(repsMin)
        return Prescription(targetSets = sets, targetRepsMin = repsMin, targetRepsMax = repsMax)
    }
}
