package com.fitviet.app.domain

import java.time.LocalDate

/** The last milestone shown, tied to the streak run it was shown for ([WeekStreakState.runStart]). */
data class CelebratedMilestone(val runStart: LocalDate, val weeks: Int)

/**
 * Week-streak milestones that open the celebration overlay (plan W1-C: 2/4/8/12/26/52 weeks).
 *
 * Celebrations belong to one streak run: once a streak goes back to 0 and starts again (a new
 * [WeekStreakState.runStart]), the earlier milestones can be celebrated again. The old day-based
 * version kept a lifetime high-water mark, so a user who once reached 30 days never saw 7 again.
 */
object StreakMilestones {
    val MILESTONES = listOf(2, 4, 8, 12, 26, 52)

    /**
     * The highest milestone the current run has reached but not celebrated yet, or null. Only the
     * highest one, so opening the app after a long gap shows one overlay, not a backlog.
     */
    fun crossedMilestone(streakWeeks: Int, runStart: LocalDate?, celebrated: CelebratedMilestone?): Int? {
        if (runStart == null || streakWeeks <= 0) return null
        val alreadyShown = if (celebrated?.runStart == runStart) celebrated.weeks else 0
        return MILESTONES.filter { it in (alreadyShown + 1)..streakWeeks }.maxOrNull()
    }

    /** The next milestone above [streakWeeks], or null past the last one. */
    fun next(streakWeeks: Int): Int? = MILESTONES.firstOrNull { it > streakWeeks }
}
