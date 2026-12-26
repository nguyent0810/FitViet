package com.fitviet.app.ui.achievements

import com.fitviet.app.domain.achievements.AchievementBoard
import com.fitviet.app.domain.achievements.AchievementCatalog
import com.fitviet.app.domain.achievements.AchievementProgress
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** W2-D × W2-B — the finish screen's "Huy hiệu mới" list. */
class NewBadgeTrackerTest {
    private val day = LocalDate.of(2026, 12, 27)

    private fun board(unlocked: List<String>, seen: Set<String>) = AchievementBoard.of(
        AchievementCatalog.ALL.map { a -> AchievementProgress(a, if (a.id in unlocked) a.target else 0.0, if (a.id in unlocked) day else null) },
        emptyMap(),
        seen,
    )

    @Test
    fun showsOnlyBadgesThatAreNewAndMarksThemOnce() {
        val (items, fresh) = NewBadgeTracker.reveal(board(listOf("sessions_1", "pr_first"), seen = setOf("sessions_1")), emptySet())
        assertEquals(listOf("pr_first"), items.map { it.achievement.id })
        assertEquals(setOf("pr_first"), fresh)
    }

    @Test
    fun badgesStayListedAfterTheyAreMarkedSeen() {
        val (items, fresh) = NewBadgeTracker.reveal(board(listOf("pr_first"), seen = setOf("pr_first")), setOf("pr_first"))
        assertEquals(listOf("pr_first"), items.map { it.achievement.id })
        assertTrue(fresh.isEmpty())
    }

    @Test
    fun aBoardThatCatchesUpAddsItsBadges() {
        val first = NewBadgeTracker.reveal(board(emptyList(), seen = emptySet()), emptySet())
        assertTrue(first.first.isEmpty())
        val (items, fresh) = NewBadgeTracker.reveal(board(listOf("sessions_10"), seen = emptySet()), first.second)
        assertEquals(listOf("sessions_10"), items.map { it.achievement.id })
        assertEquals(setOf("sessions_10"), fresh)
    }

    @Test
    fun nothingNewShowsNothing() {
        assertTrue(NewBadgeTracker.reveal(board(listOf("sessions_1"), seen = setOf("sessions_1")), emptySet()).first.isEmpty())
    }
}
