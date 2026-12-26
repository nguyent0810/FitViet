package com.fitviet.app.domain.achievements

import com.fitviet.app.domain.PauseReason
import com.fitviet.app.domain.StreakPause
import com.fitviet.app.domain.recap.Fx
import com.fitviet.app.domain.recap.Fx.BENCH
import com.fitviet.app.domain.recap.Fx.CRUNCH
import com.fitviet.app.domain.recap.Fx.CURL
import com.fitviet.app.domain.recap.Fx.CUSTOM_BENCH
import com.fitviet.app.domain.recap.Fx.DEADLIFT
import com.fitviet.app.domain.recap.Fx.HIP_THRUST
import com.fitviet.app.domain.recap.Fx.MONDAY
import com.fitviet.app.domain.recap.Fx.PRESS
import com.fitviet.app.domain.recap.Fx.PUSHDOWN
import com.fitviet.app.domain.recap.Fx.PUSH_UP
import com.fitviet.app.domain.recap.Fx.ROW
import com.fitviet.app.domain.recap.Fx.SQUAT
import com.fitviet.app.domain.recap.Fx.SUMO
import com.fitviet.app.domain.recap.Fx.daily
import com.fitviet.app.domain.recap.Fx.history
import com.fitviet.app.domain.recap.Fx.session
import com.fitviet.app.domain.recap.Fx.set
import com.fitviet.app.domain.recap.Fx.weekly
import com.fitviet.app.domain.recap.StreakInputs
import com.fitviet.app.domain.recap.TrainedSession
import com.fitviet.app.domain.recap.TrainingHistory
import com.fitviet.app.domain.recap.WeightEntry
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** W2-B — one or more cases per badge rule, plus the board merge with stored unlock days. */
class AchievementEngineTest {

    private val farToday: LocalDate = LocalDate.of(2027, 12, 31)

    private fun progress(id: String, history: TrainingHistory, today: LocalDate = farToday): AchievementProgress =
        AchievementEngine.evaluate(history, today).first { it.achievement.id == id }

    private fun unlocked(id: String, history: TrainingHistory, today: LocalDate = farToday) = progress(id, history, today).isUnlocked

    // ── Catalogue ────────────────────────────────────────────────────────────────────────────────

    @Test
    fun catalogueHasAboutThirtyBadgesWithUniqueIds() {
        val ids = AchievementCatalog.ALL.map { it.id }
        assertTrue(ids.size in 30..35)
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun everyGroupHasAtLeastFiveBadges() {
        AchievementGroup.entries.forEach { group -> assertTrue(group.name, AchievementCatalog.ALL.count { it.group == group } >= 5) }
    }

    @Test
    fun tiersAndTargetsAreSane() {
        AchievementCatalog.ALL.forEach {
            assertTrue(it.id, it.tier in 1..4)
            assertTrue(it.id, it.target > 0)
        }
    }

    @Test
    fun byIdFindsBadgesAndRejectsUnknown() {
        assertEquals("tet", AchievementCatalog.byId("tet")?.id)
        assertNull(AchievementCatalog.byId("nope"))
    }

    // ── Nothing without real logging ─────────────────────────────────────────────────────────────

    @Test
    fun emptyHistoryUnlocksNothing() {
        val all = AchievementEngine.evaluate(TrainingHistory.EMPTY, farToday)
        assertTrue(all.none { it.isUnlocked })
        assertTrue(all.all { it.current == 0.0 })
    }

    @Test
    fun finishedSessionsWithoutSetsUnlockNoTrainingBadge() {
        val empty = (0 until 12).map { session(MONDAY.plusDays(it.toLong()), sets = emptyList(), hour = 6) }
        val all = AchievementEngine.evaluate(history(empty, allCompletedDates = emptyList()), farToday)
        assertTrue(all.none { it.isUnlocked })
    }

    @Test
    fun ratioBadgesNeedALoggedBodyWeight() {
        val h = history(listOf(session(MONDAY, listOf(set(BENCH, 200.0, 1)))))
        val p = progress("bench_bw", h)
        assertTrue(p.needsBodyWeight)
        assertFalse(p.isUnlocked)
    }

    @Test
    fun nonRatioBadgesNeverNeedBodyWeight() {
        val h = history(listOf(session(MONDAY)))
        assertFalse(progress("sessions_1", h).needsBodyWeight)
    }

    // ── Dấu mốc: sessions ────────────────────────────────────────────────────────────────────────

    @Test
    fun firstSessionUnlocksOnItsDay() {
        val p = progress("sessions_1", history(listOf(session(MONDAY.plusDays(3)))))
        assertEquals(MONDAY.plusDays(3), p.achievedOn)
    }

    @Test
    fun tenSessionsUnlockOnTheTenth() {
        val p = progress("sessions_10", history(daily(MONDAY, 12)))
        assertEquals(MONDAY.plusDays(9), p.achievedOn)
        assertEquals(12.0, p.current, 0.0)
    }

    @Test
    fun nineSessionsAreNinetyPercent() {
        val p = progress("sessions_10", history(daily(MONDAY, 9)))
        assertNull(p.achievedOn)
        assertEquals(0.9, p.fraction, 1e-9)
        assertEquals(1.0, p.remaining, 1e-9)
    }

    @Test
    fun sessionsWithoutSetsDoNotCount() {
        val sessions = daily(MONDAY, 9) + session(MONDAY.plusDays(20), sets = emptyList())
        assertFalse(unlocked("sessions_10", history(sessions)))
    }

    @Test
    fun sessionsAfterTodayAreIgnored() {
        val p = progress("sessions_1", history(listOf(session(MONDAY.plusDays(5)))), today = MONDAY)
        assertFalse(p.isUnlocked)
    }

    @Test
    fun twoSessionsOnOneDayCountTwice() {
        val sessions = (0 until 5).flatMap { listOf(session(MONDAY.plusDays(it.toLong()), hour = 7), session(MONDAY.plusDays(it.toLong()), hour = 18)) }
        assertEquals(MONDAY.plusDays(4), progress("sessions_10", history(sessions)).achievedOn)
    }

    // ── Khối lượng ───────────────────────────────────────────────────────────────────────────────

    @Test
    fun totalVolumeAddsUpAcrossSessions() {
        // 500 kg per session (50 × 10).
        val p = progress("volume_1t", history(daily(MONDAY, 3)))
        assertEquals(MONDAY.plusDays(1), p.achievedOn)
        assertEquals(1500.0, p.current, 1e-9)
    }

    @Test
    fun justUnderATonneStaysLocked() {
        val h = history(listOf(session(MONDAY, listOf(set(BENCH, 99.9, 10)))))
        assertFalse(unlocked("volume_1t", h))
    }

    @Test
    fun exactlyATonneUnlocks() {
        val h = history(listOf(session(MONDAY, listOf(set(BENCH, 100.0, 10)))))
        assertTrue(unlocked("volume_1t", h))
    }

    @Test
    fun fourTonnesIsTheElephant() {
        val h = history(daily(MONDAY, 8))
        assertEquals(MONDAY.plusDays(7), progress("volume_4t", h).achievedOn)
        assertFalse(unlocked("volume_12t", h))
    }

    @Test
    fun bodyweightSetsAddNoVolume() {
        val h = history(daily(MONDAY, 30, listOf(set(PUSH_UP, 0.0, 30))))
        assertEquals(0.0, progress("volume_1t", h).current, 0.0)
    }

    @Test
    fun fiveTonneSessionNeedsOneBigSession() {
        val h = history(listOf(session(MONDAY, listOf(set(SQUAT, 100.0, 30))), session(MONDAY.plusDays(1), listOf(set(SQUAT, 100.0, 30)))))
        val p = progress("session_5t", h)
        assertFalse(p.isUnlocked)
        assertEquals(3000.0, p.current, 1e-9)
    }

    @Test
    fun fiveTonneSessionUnlocksOnThatDay() {
        val big = List(10) { set(SQUAT, 100.0, 5) }
        val h = history(listOf(session(MONDAY), session(MONDAY.plusDays(4), big)))
        assertEquals(MONDAY.plusDays(4), progress("session_5t", h).achievedOn)
    }

    // ── Kỷ lục ───────────────────────────────────────────────────────────────────────────────────

    @Test
    fun firstDayOnAnExerciseIsNeverARecord() {
        assertFalse(unlocked("pr_first", history(listOf(session(MONDAY, listOf(set(BENCH, 100.0, 5)))))))
    }

    @Test
    fun heavierSecondDayIsTheFirstRecord() {
        val h = history(listOf(session(MONDAY, listOf(set(BENCH, 60.0, 5))), session(MONDAY.plusDays(2), listOf(set(BENCH, 62.5, 5)))))
        assertEquals(MONDAY.plusDays(2), progress("pr_first", h).achievedOn)
    }

    @Test
    fun matchingTheBestIsNotARecord() {
        val h = history(listOf(session(MONDAY, listOf(set(BENCH, 60.0, 5))), session(MONDAY.plusDays(2), listOf(set(BENCH, 60.0, 8)))))
        assertFalse(unlocked("pr_first", h))
    }

    @Test
    fun rampingWithinOneDayCountsOnce() {
        val h = history(
            listOf(
                session(MONDAY, listOf(set(BENCH, 50.0, 5))),
                session(MONDAY.plusDays(1), listOf(set(BENCH, 55.0, 5), set(BENCH, 60.0, 5), set(BENCH, 65.0, 5))),
            ),
        )
        assertEquals(1.0, progress("pr_10", h).current, 0.0)
    }

    @Test
    fun tenRecordsAcrossExercises() {
        val sessions = (0 until 6).map { i ->
            session(MONDAY.plusDays(i.toLong()), listOf(set(BENCH, 50.0 + i, 5), set(SQUAT, 80.0 + i, 5)))
        }
        val p = progress("pr_10", history(sessions))
        assertEquals(10.0, p.current, 0.0)
        assertEquals(MONDAY.plusDays(5), p.achievedOn)
    }

    @Test
    fun zeroKgBaselineThenWeightedIsARecord() {
        val h = history(listOf(session(MONDAY, listOf(set(PUSH_UP, 0.0, 20))), session(MONDAY.plusDays(1), listOf(set(PUSH_UP, 10.0, 8)))))
        assertTrue(unlocked("pr_first", h))
    }

    // ── Kỷ lục theo cân nặng ─────────────────────────────────────────────────────────────────────

    @Test
    fun benchAtBodyWeightUnlocks() {
        val h = history(listOf(session(MONDAY, listOf(set(BENCH, 80.0, 1)))), weights = listOf(WeightEntry(MONDAY.minusDays(3), 80.0)))
        assertEquals(MONDAY, progress("bench_bw", h).achievedOn)
    }

    @Test
    fun benchJustUnderBodyWeightStaysLocked() {
        val h = history(listOf(session(MONDAY, listOf(set(BENCH, 79.5, 1)))), weights = listOf(WeightEntry(MONDAY, 80.0)))
        val p = progress("bench_bw", h)
        assertFalse(p.isUnlocked)
        assertEquals(79.5 / 80.0, p.current, 1e-9)
    }

    @Test
    fun ratioUsesTheLatestWeighInBeforeTheLift() {
        val weights = listOf(WeightEntry(MONDAY.minusDays(30), 70.0), WeightEntry(MONDAY.minusDays(2), 90.0), WeightEntry(MONDAY.plusDays(5), 60.0))
        val h = history(listOf(session(MONDAY, listOf(set(BENCH, 80.0, 1)))), weights = weights)
        assertFalse(unlocked("bench_bw", h))
    }

    @Test
    fun aWeighInSoonAfterTheLiftIsAccepted() {
        val h = history(listOf(session(MONDAY, listOf(set(BENCH, 80.0, 1)))), weights = listOf(WeightEntry(MONDAY.plusDays(20), 78.0)))
        assertTrue(unlocked("bench_bw", h))
    }

    @Test
    fun aWeighInLongAfterTheLiftIsNotUsed() {
        val h = history(listOf(session(MONDAY, listOf(set(BENCH, 80.0, 1)))), weights = listOf(WeightEntry(MONDAY.plusDays(45), 78.0)))
        val p = progress("bench_bw", h)
        assertFalse(p.isUnlocked)
        assertFalse(p.needsBodyWeight)
    }

    @Test
    fun squatOneAndAHalfTimesBodyWeight() {
        val h = history(listOf(session(MONDAY, listOf(set(SQUAT, 120.0, 2)))), weights = listOf(WeightEntry(MONDAY, 80.0)))
        assertTrue(unlocked("squat_1_5bw", h))
    }

    @Test
    fun sumoDeadliftCountsForTheDoubleDeadlift() {
        val h = history(listOf(session(MONDAY, listOf(set(SUMO, 140.0, 1)))), weights = listOf(WeightEntry(MONDAY, 70.0)))
        assertTrue(unlocked("deadlift_2bw", h))
    }

    @Test
    fun conventionalDeadliftCountsToo() {
        val h = history(listOf(session(MONDAY, listOf(set(DEADLIFT, 139.0, 1)))), weights = listOf(WeightEntry(MONDAY, 70.0)))
        assertFalse(unlocked("deadlift_2bw", h))
        assertEquals(139.0 / 70.0, progress("deadlift_2bw", h).current, 1e-9)
    }

    @Test
    fun zeroRepSetsDoNotCountForRatios() {
        val h = history(listOf(session(MONDAY, listOf(set(BENCH, 100.0, 0)))), weights = listOf(WeightEntry(MONDAY, 80.0)))
        assertFalse(unlocked("bench_bw", h))
    }

    @Test
    fun customExercisesDoNotCountForRatios() {
        val h = history(listOf(session(MONDAY, listOf(set(CUSTOM_BENCH, 200.0, 1)))), weights = listOf(WeightEntry(MONDAY, 80.0)))
        assertFalse(unlocked("bench_bw", h))
    }

    // ── Thói quen: time of day ───────────────────────────────────────────────────────────────────

    @Test
    fun fiveDawnSessionsUnlockTheEarlyBadge() {
        val p = progress("early_5", history(daily(MONDAY, 5, hour = 6)))
        assertEquals(MONDAY.plusDays(4), p.achievedOn)
    }

    @Test
    fun sevenOClockIsNoLongerEarly() {
        val sessions = (0 until 5).map { session(MONDAY.plusDays(it.toLong()), hour = 7) } +
            session(MONDAY.plusDays(10), hour = 6, minute = 59)
        assertEquals(1.0, progress("early_5", history(sessions)).current, 0.0)
    }

    @Test
    fun loggedAfterTheFactSessionsNeverCountForTimeBadges() {
        val sessions = (0 until 6).map { session(MONDAY.plusDays(it.toLong()), hour = 5, timeIsReal = false) }
        assertFalse(unlocked("early_5", history(sessions)))
        assertTrue(unlocked("sessions_1", history(sessions)))
    }

    @Test
    fun nineInTheEveningIsLate() {
        val sessions = (0 until 5).map { session(MONDAY.plusDays(it.toLong()), hour = 21, durationMinutes = 30) }
        assertTrue(unlocked("late_5", history(sessions)))
    }

    @Test
    fun beforeNineIsNotLate() {
        val sessions = (0 until 5).map { session(MONDAY.plusDays(it.toLong()), hour = 20, minute = 59, durationMinutes = 30) }
        assertEquals(0.0, progress("late_5", history(sessions)).current, 0.0)
    }

    // ── Thói quen: meals and weigh-ins ───────────────────────────────────────────────────────────

    @Test
    fun sevenMealDaysInARowUnlock() {
        val days = (0 until 7).map { MONDAY.plusDays(it.toLong()) }.toSet()
        assertEquals(MONDAY.plusDays(6), progress("meals_7", history(emptyList(), mealDays = days)).achievedOn)
    }

    @Test
    fun aGapResetsTheMealRun() {
        val days = ((0 until 6).map { MONDAY.plusDays(it.toLong()) } + MONDAY.plusDays(7)).toSet()
        val p = progress("meals_7", history(emptyList(), mealDays = days))
        assertFalse(p.isUnlocked)
        assertEquals(6.0, p.current, 0.0)
    }

    @Test
    fun thirtyMealDaysNeedNotBeConsecutive() {
        val days = (0 until 30).map { MONDAY.plusDays(it * 2L) }.toSet()
        assertTrue(unlocked("meals_30", history(emptyList(), mealDays = days)))
        assertFalse(unlocked("meals_7", history(emptyList(), mealDays = days)))
    }

    @Test
    fun futureMealDaysAreIgnored() {
        val days = (0 until 7).map { MONDAY.plusDays(it.toLong()) }.toSet()
        assertFalse(unlocked("meals_7", history(emptyList(), mealDays = days), today = MONDAY.plusDays(5)))
    }

    @Test
    fun weighInsCountDistinctDays() {
        val weights = (0 until 9).map { WeightEntry(MONDAY.plusDays(it.toLong()), 70.0) } + WeightEntry(MONDAY, 70.2)
        val p = progress("weigh_10", history(emptyList(), weights = weights))
        assertEquals(9.0, p.current, 0.0)
        assertFalse(p.isUnlocked)
    }

    @Test
    fun zeroWeightsAreNotWeighIns() {
        val weights = (0 until 10).map { WeightEntry(MONDAY.plusDays(it.toLong()), if (it == 0) 0.0 else 70.0) }
        assertFalse(unlocked("weigh_10", history(emptyList(), weights = weights)))
    }

    // ── Thói quen: all six areas in a week ───────────────────────────────────────────────────────

    @Test
    fun sixAreasInOneWeekUnlock() {
        val sessions = listOf(
            session(MONDAY, listOf(set(BENCH), set(ROW))),
            session(MONDAY.plusDays(2), listOf(set(SQUAT), set(PRESS))),
            session(MONDAY.plusDays(4), listOf(set(CURL), set(CRUNCH))),
        )
        assertEquals(MONDAY.plusDays(4), progress("full_week", history(sessions)).achievedOn)
    }

    @Test
    fun sixAreasSplitOverTwoWeeksDoNotUnlock() {
        val sessions = listOf(
            session(MONDAY.plusDays(5), listOf(set(BENCH), set(ROW), set(SQUAT))),
            session(MONDAY.plusDays(8), listOf(set(PRESS), set(CURL), set(CRUNCH))),
        )
        val p = progress("full_week", history(sessions))
        assertFalse(p.isUnlocked)
        assertEquals(3.0, p.current, 0.0)
    }

    @Test
    fun glutesCountAsLegsAndTricepsAsArms() {
        val sessions = listOf(session(MONDAY, listOf(set(BENCH), set(ROW), set(HIP_THRUST), set(PRESS), set(PUSHDOWN), set(CRUNCH))))
        assertTrue(unlocked("full_week", history(sessions)))
    }

    // ── Dấu mốc: Tết and one year ───────────────────────────────────────────────────────────────

    @Test
    fun trainingOnMungMotUnlocksTet() {
        val tet = LocalDate.of(2026, 2, 17)
        assertEquals(tet, progress("tet", history(listOf(session(tet)))).achievedOn)
    }

    @Test
    fun mungBaCountsMungBonDoesNot() {
        assertTrue(unlocked("tet", history(listOf(session(LocalDate.of(2026, 2, 19))))))
        assertFalse(unlocked("tet", history(listOf(session(LocalDate.of(2026, 2, 20))))))
    }

    @Test
    fun theDayBeforeTetIsNotTet() {
        assertFalse(unlocked("tet", history(listOf(session(LocalDate.of(2026, 2, 16))))))
    }

    @Test
    fun lunarNewYearTableKnowsUpcomingYears() {
        assertTrue(LunarNewYear.isTet(LocalDate.of(2027, 2, 6)))
        assertTrue(LunarNewYear.isTet(LocalDate.of(2025, 1, 31)))
        assertFalse(LunarNewYear.isTet(LocalDate.of(2027, 2, 9)))
        assertNull(LunarNewYear.firstDay(1999))
    }

    @Test
    fun aSessionAYearAfterTheFirstUnlocksOneYear() {
        val h = history(listOf(session(MONDAY), session(MONDAY.plusDays(365))))
        assertEquals(MONDAY.plusDays(365), progress("one_year", h).achievedOn)
    }

    @Test
    fun dayThreeSixtyFourIsNotAYear() {
        assertFalse(unlocked("one_year", history(listOf(session(MONDAY), session(MONDAY.plusDays(364))))))
    }

    @Test
    fun timePassingWithoutTrainingIsNotAYear() {
        assertFalse(unlocked("one_year", history(listOf(session(MONDAY))), today = MONDAY.plusYears(3)))
    }

    // ── Bền bỉ: week streak ──────────────────────────────────────────────────────────────────────

    @Test
    fun twoMetWeeksUnlockOnTheSessionThatMetTheSecond() {
        val h = history(weekly(MONDAY, weeks = 2, perWeek = 3), goal = 3)
        assertEquals(MONDAY.plusDays(9), progress("streak_2", h).achievedOn)
    }

    @Test
    fun aMissedSecondWeekBreaksTheRun() {
        val sessions = weekly(MONDAY, 1, 3) + weekly(MONDAY.plusWeeks(1), 1, 2)
        val p = progress("streak_2", history(sessions, goal = 3), today = MONDAY.plusWeeks(3))
        assertFalse(p.isUnlocked)
        assertEquals(1.0, p.current, 0.0)
    }

    @Test
    fun streakCountsEveryFinishedSessionLikeHome() {
        // Real sessions miss the goal; the extra finished sessions (no sets) still count for the streak,
        // exactly as the Home streak does.
        val real = weekly(MONDAY, 2, 2)
        val all = real.map { it.date } + listOf(MONDAY.plusDays(2), MONDAY.plusDays(9))
        assertTrue(unlocked("streak_2", history(real, goal = 3, allCompletedDates = all)))
    }

    @Test
    fun aPausedWeekKeepsTheStreak() {
        val sessions = weekly(MONDAY, 1, 3) + weekly(MONDAY.plusWeeks(2), 1, 3)
        val pause = StreakPause(MONDAY.plusWeeks(1), MONDAY.plusWeeks(1).plusDays(6), PauseReason.TRAVEL)
        val h = history(sessions, streak = StreakInputs(currentGoal = 3, pauses = listOf(pause)))
        assertTrue(unlocked("streak_2", h))
    }

    @Test
    fun fourWeekUnlockDayMatchesABruteForceScan() {
        val sessions = weekly(MONDAY, 6, 3)
        val h = history(sessions, goal = 3)
        val expected = sessions.map { it.date }.distinct().sorted().first { day ->
            AchievementEngine.evaluate(h, day).first { it.achievement.id == "streak_4" }.current >= 4.0
        }
        assertEquals(expected, progress("streak_4", h).achievedOn)
        assertEquals(MONDAY.plusWeeks(3).plusDays(2), expected)
    }

    @Test
    fun theRunningWeekNeverBreaksTheStreak() {
        val sessions = weekly(MONDAY, 2, 3) + session(MONDAY.plusWeeks(2))
        val p = progress("streak_2", history(sessions, goal = 3), today = MONDAY.plusWeeks(2).plusDays(1))
        assertTrue(p.isUnlocked)
        assertEquals(2.0, p.current, 0.0)
    }

    // ── Determinism and backfill ─────────────────────────────────────────────────────────────────

    @Test
    fun backfilledDaysDoNotDependOnWhenTheAppAsks() {
        val h = history(daily(MONDAY, 40, listOf(set(BENCH, 60.0, 10))))
        val soon = AchievementEngine.evaluate(h, MONDAY.plusDays(60)).associate { it.achievement.id to it.achievedOn }
        val later = AchievementEngine.evaluate(h, MONDAY.plusDays(600)).associate { it.achievement.id to it.achievedOn }
        assertEquals(soon, later)
    }

    @Test
    fun evaluationIsDeterministic() {
        val h = history(weekly(MONDAY, 10, 4, listOf(set(BENCH, 70.0, 8), set(SQUAT, 90.0, 5))))
        assertEquals(AchievementEngine.evaluate(h, farToday), AchievementEngine.evaluate(h, farToday))
    }

    // ── Board: stored days, seen marks, next up ──────────────────────────────────────────────────

    private fun p(id: String, current: Double, achievedOn: LocalDate?, needsWeight: Boolean = false) =
        AchievementProgress(AchievementCatalog.byId(id)!!, current, achievedOn, needsWeight)

    @Test
    fun storedUnlockDayWinsOverTheComputedOne() {
        val board = AchievementBoard.of(listOf(p("sessions_1", 1.0, MONDAY)), mapOf("sessions_1" to MONDAY.plusDays(9)), emptySet())
        assertEquals(MONDAY.plusDays(9), board.items.single().unlockedOn)
        assertTrue(board.freshUnlocks.isEmpty())
    }

    @Test
    fun newUnlocksAreReportedForStoring() {
        val board = AchievementBoard.of(listOf(p("sessions_1", 1.0, MONDAY), p("sessions_10", 1.0, null)), emptyMap(), emptySet())
        assertEquals(mapOf("sessions_1" to MONDAY), board.freshUnlocks)
        assertEquals(1, board.unlockedCount)
    }

    @Test
    fun aStoredBadgeHistoryNoLongerProvesIsLocked() {
        val board = AchievementBoard.of(listOf(p("sessions_1", 0.0, null)), mapOf("sessions_1" to MONDAY), emptySet())
        assertFalse(board.items.single().isUnlocked)
    }

    @Test
    fun seenBadgesAreNotNew() {
        val board = AchievementBoard.of(listOf(p("sessions_1", 1.0, MONDAY), p("pr_first", 1.0, MONDAY)), emptyMap(), setOf("sessions_1"))
        assertEquals(listOf("pr_first"), board.newItems.map { it.achievement.id })
    }

    @Test
    fun lockedBadgesAreNeverNew() {
        val board = AchievementBoard.of(listOf(p("sessions_10", 5.0, null)), emptyMap(), emptySet())
        assertFalse(board.items.single().isNew)
    }

    @Test
    fun nextUpIsTheClosestMeasurableLockedBadge() {
        val board = AchievementBoard.of(
            listOf(
                p("sessions_10", 9.0, null),
                p("bench_bw", 0.99, null, needsWeight = true),
                p("volume_1t", 500.0, null),
                p("sessions_1", 1.0, MONDAY),
            ),
            emptyMap(),
            emptySet(),
        )
        assertEquals("sessions_10", board.nextUp?.achievement?.id)
    }

    @Test
    fun nextUpIsNullWithNoProgressAnywhere() {
        val board = AchievementBoard.of(listOf(p("sessions_10", 0.0, null)), emptyMap(), emptySet())
        assertNull(board.nextUp)
    }

    @Test
    fun groupsFilterTheBoard() {
        val board = AchievementBoard.of(AchievementEngine.evaluate(TrainingHistory.EMPTY, farToday), emptyMap(), emptySet())
        assertEquals(AchievementCatalog.ALL.count { it.group == AchievementGroup.RECORDS }, board.group(AchievementGroup.RECORDS).size)
        assertEquals(AchievementCatalog.ALL.size, board.total)
    }

    @Test
    fun unlockedProgressIsFullAndHasNothingRemaining() {
        val unlocked = p("sessions_10", 12.0, MONDAY)
        assertEquals(1.0, unlocked.fraction, 0.0)
        assertEquals(0.0, unlocked.remaining, 0.0)
    }

    @Test
    fun aRealHistoryUnlocksAPlausibleSet() {
        val sessions: List<TrainedSession> = weekly(MONDAY, 12, 3, listOf(set(BENCH, 60.0, 10), set(SQUAT, 80.0, 8)))
        val ids = AchievementEngine.evaluate(history(sessions, goal = 3), farToday).filter { it.isUnlocked }.map { it.achievement.id }.toSet()
        assertTrue(ids.containsAll(setOf("sessions_1", "sessions_10", "sessions_25", "streak_12", "volume_40t")))
        assertFalse("tet" in ids)
        assertNotNull(ids)
    }
}
