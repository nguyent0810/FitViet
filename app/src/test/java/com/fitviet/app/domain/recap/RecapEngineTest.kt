package com.fitviet.app.domain.recap

import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.achievements.AchievementEngine
import com.fitviet.app.domain.recap.Fx.BENCH
import com.fitviet.app.domain.recap.Fx.CURL
import com.fitviet.app.domain.recap.Fx.PUSH_UP
import com.fitviet.app.domain.recap.Fx.ROW
import com.fitviet.app.domain.recap.Fx.SQUAT
import com.fitviet.app.domain.recap.Fx.history
import com.fitviet.app.domain.recap.Fx.session
import com.fitviet.app.domain.recap.Fx.set
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** W2-C — the recap engine and its schedule. */
class RecapEngineTest {

    private val november = RecapPeriod.month(YearMonth.of(2026, 11))

    // ── Edge cases named by the plan: 0 sessions, 1 session, across the year, bodyweight only ──

    @Test
    fun zeroSessionsGiveAnEmptyRecap() {
        val recap = RecapEngine.build(TrainingHistory.EMPTY, november)
        assertTrue(recap.isEmpty)
        assertEquals(0.0, recap.totalVolumeKg, 0.0)
        assertNull(recap.bestBucketIndex)
        assertNull(recap.persona)
        assertNull(recap.biggestPr)
        assertTrue(recap.topExercises.isEmpty())
        assertEquals(0, recap.longestWeekStreak)
    }

    @Test
    fun oneSessionFillsEveryHeadline() {
        val day = LocalDate.of(2026, 11, 12)
        val recap = RecapEngine.build(history(listOf(session(day, listOf(set(BENCH, 60.0, 10), set(BENCH, 60.0, 8)), hour = 7))), november)
        assertEquals(1, recap.sessions)
        assertEquals(1, recap.activeDays)
        assertEquals(1080.0, recap.totalVolumeKg, 1e-9)
        assertEquals(2, recap.totalSets)
        assertEquals(18, recap.totalReps)
        assertEquals(60, recap.totalMinutes)
        assertEquals(listOf(BENCH), recap.topExercises.map { it.exerciseId })
        assertEquals(MuscleGroup.CHEST, recap.favoriteMuscle)
        assertEquals(1.0, recap.favoriteMuscleShare, 1e-9)
        assertEquals(DayPart.MORNING, recap.usualDayPart)
        assertEquals(DayOfWeek.THURSDAY, recap.usualWeekday)
        assertEquals(RecapPersona.WARMING_UP, recap.persona)
        assertNull(recap.biggestPr)
        assertEquals("Đẩy ngực tạ đòn", recap.exerciseInfo[BENCH]?.nameVi)
    }

    @Test
    fun sessionsAcrossNewYearLandInTheirOwnYear() {
        val nye = session(LocalDate.of(2025, 12, 31), listOf(set(BENCH, 60.0, 5)), hour = 22)
        val newYear = session(LocalDate.of(2026, 1, 1), listOf(set(BENCH, 65.0, 5)), hour = 10)
        val h = history(listOf(nye, newYear))
        val y2025 = RecapEngine.build(h, RecapPeriod.year(2025))
        val y2026 = RecapEngine.build(h, RecapPeriod.year(2026))
        assertEquals(1, y2025.sessions)
        assertEquals(1, y2026.sessions)
        // Records are judged against the whole history: 1 January beats 31 December.
        assertEquals(1, y2026.prCount)
        assertEquals(5.0, y2026.biggestPr!!.gainKg, 1e-9)
        assertEquals(0, y2025.prCount)
        assertEquals(1, y2026.previousSessions)
    }

    @Test
    fun bodyweightOnlyRecapsCountReps() {
        val sessions = (1..4).map { session(LocalDate.of(2026, 11, it * 3), listOf(set(PUSH_UP, 0.0, 25), set(PUSH_UP, 0.0, 20))) }
        val recap = RecapEngine.build(history(sessions), november)
        assertTrue(recap.isBodyweightOnly)
        assertEquals(180, recap.totalReps)
        assertEquals(RecapPersona.BODYWEIGHT_ARTIST, recap.persona)
    }

    @Test
    fun emptyFinishedSessionsAreNotCounted() {
        val recap = RecapEngine.build(history(listOf(session(LocalDate.of(2026, 11, 3), sets = emptyList()))), november)
        assertTrue(recap.isEmpty)
    }

    // ── Buckets and best period ──────────────────────────────────────────────────────────────────

    @Test
    fun yearRecapHasTwelveMonthsAndPicksTheBusiest() {
        val sessions = listOf(3, 3, 3, 7, 7).mapIndexed { i, month -> session(LocalDate.of(2026, month, 1 + i)) }
        val recap = RecapEngine.build(history(sessions), RecapPeriod.year(2026))
        assertEquals(12, recap.buckets.size)
        assertEquals(2, recap.bestBucketIndex)
        assertEquals(3, recap.buckets[2].sessions)
    }

    @Test
    fun monthRecapBucketsAreMondayWeeksCoveringTheMonth() {
        val recap = RecapEngine.build(history(listOf(session(LocalDate.of(2026, 11, 1)))), november)
        // 1 Nov 2026 is a Sunday: the first bucket starts Monday 26 Oct; the last on Monday 30 Nov.
        assertEquals(LocalDate.of(2026, 10, 26), recap.buckets.first().start)
        assertEquals(LocalDate.of(2026, 11, 30), recap.buckets.last().start)
        assertEquals(6, recap.buckets.size)
        assertEquals(0, recap.bestBucketIndex)
    }

    @Test
    fun sessionsOutsideTheMonthStayOutOfItsBuckets() {
        val recap = RecapEngine.build(history(listOf(session(LocalDate.of(2026, 10, 27)), session(LocalDate.of(2026, 11, 2)))), november)
        assertEquals(1, recap.sessions)
        assertEquals(0, recap.buckets.first().sessions)
    }

    @Test
    fun weekRecapHasSevenDays() {
        val recap = RecapEngine.build(history(listOf(session(LocalDate.of(2026, 12, 23)))), RecapPeriod.week(LocalDate.of(2026, 12, 23)))
        assertEquals(7, recap.buckets.size)
        assertEquals(LocalDate.of(2026, 12, 21), recap.period.start)
        assertEquals(2, recap.bestBucketIndex)
    }

    @Test
    fun bestBucketBreaksTiesByVolume() {
        val sessions = listOf(
            session(LocalDate.of(2026, 3, 2), listOf(set(BENCH, 50.0, 10))),
            session(LocalDate.of(2026, 5, 4), listOf(set(BENCH, 90.0, 10))),
        )
        assertEquals(4, RecapEngine.build(history(sessions), RecapPeriod.year(2026)).bestBucketIndex)
    }

    // ── Top exercises, records, muscles, time ───────────────────────────────────────────────────

    @Test
    fun topExercisesRankBySessionsThenSets() {
        val d = LocalDate.of(2026, 11, 2)
        val sessions = listOf(
            session(d, listOf(set(BENCH), set(BENCH), set(SQUAT))),
            session(d.plusDays(2), listOf(set(SQUAT), set(ROW), set(ROW), set(ROW))),
            session(d.plusDays(4), listOf(set(CURL), set(BENCH))),
        )
        val top = RecapEngine.build(history(sessions), november).topExercises
        assertEquals(listOf(BENCH, SQUAT, ROW), top.map { it.exerciseId })
        assertEquals(2, top[0].sessions)
        assertEquals(3, top[0].sets)
    }

    @Test
    fun biggestRecordIsTheHeaviestOfThePeriod() {
        val sessions = listOf(
            session(LocalDate.of(2026, 10, 5), listOf(set(BENCH, 60.0, 5), set(SQUAT, 100.0, 5))),
            session(LocalDate.of(2026, 11, 5), listOf(set(BENCH, 70.0, 5), set(SQUAT, 105.0, 5))),
        )
        val recap = RecapEngine.build(history(sessions), november)
        assertEquals(2, recap.prCount)
        assertEquals(SQUAT, recap.biggestPr!!.exerciseId)
        assertEquals(100.0, recap.biggestPr!!.previousBestKg, 0.0)
    }

    @Test
    fun favouriteMuscleIsBySets() {
        val d = LocalDate.of(2026, 11, 2)
        val sessions = listOf(session(d, listOf(set(SQUAT), set(SQUAT), set(SQUAT), set(BENCH))))
        val recap = RecapEngine.build(history(sessions), november)
        assertEquals(MuscleGroup.LEGS, recap.favoriteMuscle)
        assertEquals(0.75, recap.favoriteMuscleShare, 1e-9)
    }

    @Test
    fun usualTimeIgnoresGuessedTimes() {
        val d = LocalDate.of(2026, 11, 2)
        val sessions = listOf(session(d, hour = 19), session(d.plusDays(1), hour = 12, timeIsReal = false), session(d.plusDays(2), hour = 12, timeIsReal = false))
        assertEquals(DayPart.EVENING, RecapEngine.build(history(sessions), november).usualDayPart)
    }

    @Test
    fun dayPartsCoverTheClock() {
        assertEquals(DayPart.DAWN, DayPart.ofHour(5))
        assertEquals(DayPart.MORNING, DayPart.ofHour(7))
        assertEquals(DayPart.NOON, DayPart.ofHour(12))
        assertEquals(DayPart.AFTERNOON, DayPart.ofHour(15))
        assertEquals(DayPart.EVENING, DayPart.ofHour(21))
        assertEquals(DayPart.NIGHT, DayPart.ofHour(23))
        assertEquals(DayPart.NIGHT, DayPart.ofHour(2))
    }

    @Test
    fun minutesFallBackToTheClockSpan() {
        val s = session(LocalDate.of(2026, 11, 2), durationMinutes = 45).copy(durationSeconds = 0)
        assertEquals(45L, RecapEngine.minutesOf(s))
        val absurd = s.copy(completedAt = s.startedAt.plusHours(9))
        assertEquals(0L, RecapEngine.minutesOf(absurd))
    }

    @Test
    fun longestStreakIsCountedInsideThePeriod() {
        // Mon/Tue/Wed every week of November with a goal of 3.
        val mondays = listOf(2, 9, 16, 23, 30).map { LocalDate.of(2026, 11, it) }
        val sessions = mondays.flatMap { m -> (0..2).map { session(m.plusDays(it.toLong())) }.filter { it.date.monthValue == 11 } }
        val recap = RecapEngine.build(history(sessions, goal = 3), november)
        assertEquals(4, recap.longestWeekStreak)
        assertEquals(RecapPersona.ROCK_STEADY, recap.persona)
    }

    // ── Persona ──────────────────────────────────────────────────────────────────────────────────

    @Test
    fun mostlyDawnSessionsMakeADawnWarrior() {
        val sessions = (2..6).map { session(LocalDate.of(2026, 11, it), hour = 6) }
        assertEquals(RecapPersona.DAWN_WARRIOR, RecapEngine.build(history(sessions), november).persona)
    }

    @Test
    fun mostlyLateSessionsMakeANightOwl() {
        val sessions = (2..6).map { session(LocalDate.of(2026, 11, it), hour = 20, durationMinutes = 60) }
        assertEquals(RecapPersona.NIGHT_OWL, RecapEngine.build(history(sessions), november).persona)
    }

    @Test
    fun manyRecordsMakeARecordHunter() {
        val sessions = (0 until 6).map { i -> session(LocalDate.of(2026, 11, 2 + i * 2), listOf(set(BENCH, 50.0 + i * 2.5, 5)), hour = 17) }
        assertEquals(RecapPersona.RECORD_HUNTER, RecapEngine.build(history(sessions), november).persona)
    }

    @Test
    fun legHeavyMonthNeverSkipsLegDay() {
        val sessions = listOf(2, 4, 9, 11, 16).map { session(LocalDate.of(2026, 11, it), listOf(set(SQUAT, 100.0, 5), set(SQUAT, 100.0, 5), set(CURL, 15.0, 10)), hour = 17) }
        // Goal 7 so the streak cannot make this "rock steady"; the same weights so no records.
        assertEquals(RecapPersona.LEG_DAY, RecapEngine.build(history(sessions, goal = 7), november).persona)
    }

    @Test
    fun upperHeavyMonthIsTheArchitect() {
        val sessions = listOf(2, 4, 9, 11, 16).map { session(LocalDate.of(2026, 11, it), listOf(set(BENCH, 60.0, 5), set(ROW, 60.0, 5)), hour = 17) }
        assertEquals(RecapPersona.UPPER_ARCHITECT, RecapEngine.build(history(sessions, goal = 7), november).persona)
    }

    @Test
    fun evenSpreadIsBalanced() {
        val sessions = listOf(2, 4, 9, 11, 16).map {
            session(LocalDate.of(2026, 11, it), listOf(set(BENCH, 60.0, 5), set(SQUAT, 60.0, 5), set(ROW, 60.0, 5), set(CURL, 10.0, 5)), hour = 17)
        }
        assertEquals(RecapPersona.BALANCED, RecapEngine.build(history(sessions, goal = 7), november).persona)
    }

    // ── Comparisons ──────────────────────────────────────────────────────────────────────────────

    @Test
    fun previousPeriodIsTheOneBefore() {
        assertEquals(RecapPeriod.month(YearMonth.of(2026, 10)), november.previous())
        assertEquals(RecapPeriod.year(2025), RecapPeriod.year(2026).previous())
        assertEquals(LocalDate.of(2026, 12, 14), RecapPeriod.week(LocalDate.of(2026, 12, 23)).previous().start)
        assertEquals(RecapPeriod.month(YearMonth.of(2025, 12)), RecapPeriod.month(YearMonth.of(2026, 1)).previous())
    }

    @Test
    fun volumeComparisonsPickAFittingThing() {
        assertNull(VolumeComparisons.of(150.0))
        assertEquals(VolumeComparison(VolumeThing.SCOOTER, 10), VolumeComparisons.of(1_000.0))
        assertEquals(VolumeComparison(VolumeThing.ELEPHANT, 1), VolumeComparisons.of(4_000.0))
        assertEquals(VolumeComparison(VolumeThing.ELEPHANT, 2), VolumeComparisons.of(7_000.0))
        assertEquals(VolumeThing.BLUE_WHALE, VolumeComparisons.of(160_000.0)?.thing)
        assertEquals(VolumeComparison(VolumeThing.JUMBO_JET, 3), VolumeComparisons.of(1_200_000.0))
    }

    // ── Period keys ──────────────────────────────────────────────────────────────────────────────

    @Test
    fun periodKeysRoundTrip() {
        listOf(november, RecapPeriod.year(2026), RecapPeriod.week(LocalDate.of(2026, 12, 23))).forEach {
            assertEquals(it, RecapPeriod.fromKey(it.key))
        }
        assertNull(RecapPeriod.fromKey("X-1"))
        assertNull(RecapPeriod.fromKey("M-garbage"))
    }

    // ── Schedule ─────────────────────────────────────────────────────────────────────────────────

    private fun sessionsIn2026(count: Int) = (0 until count).map { session(LocalDate.of(2026, 1, 5).plusWeeks(it.toLong())) }

    @Test
    fun yearRecapIsInSeasonFromMidDecemberToJanuary() {
        assertNull(RecapSchedule.yearInSeason(LocalDate.of(2026, 12, 14)))
        assertEquals(2026, RecapSchedule.yearInSeason(LocalDate.of(2026, 12, 15)))
        assertEquals(2026, RecapSchedule.yearInSeason(LocalDate.of(2027, 1, 31)))
        assertNull(RecapSchedule.yearInSeason(LocalDate.of(2027, 2, 1)))
    }

    @Test
    fun yearRecapNeedsTenSessions() {
        val today = LocalDate.of(2026, 12, 27)
        assertNull(RecapSchedule.availableYear(history(sessionsIn2026(9)), today))
        assertEquals(2026, RecapSchedule.availableYear(history(sessionsIn2026(10)), today))
    }

    @Test
    fun monthRecapOpensOnTheFirstOfTheNextMonth() {
        val h = history(listOf(session(LocalDate.of(2026, 11, 20))))
        assertTrue(RecapSchedule.availableMonths(h, LocalDate.of(2026, 11, 30)).isEmpty())
        assertEquals(listOf(YearMonth.of(2026, 11)), RecapSchedule.availableMonths(h, LocalDate.of(2026, 12, 1)))
    }

    @Test
    fun monthsWithoutSessionsHaveNoRecap() {
        val h = history(listOf(session(LocalDate.of(2026, 9, 20)), session(LocalDate.of(2026, 11, 20))))
        assertEquals(listOf(YearMonth.of(2026, 11), YearMonth.of(2026, 9)), RecapSchedule.availableMonths(h, LocalDate.of(2026, 12, 27)))
    }

    @Test
    fun homeFeaturesTheYearInSeasonElseLastMonthEarlyInTheMonth() {
        val h = history(sessionsIn2026(10) + session(LocalDate.of(2026, 11, 20)))
        assertEquals(RecapPeriod.year(2026), RecapSchedule.featured(h, LocalDate.of(2026, 12, 16), emptySet()))
        assertNull(RecapSchedule.featured(h, LocalDate.of(2026, 12, 16), setOf("Y-2026")))
        assertEquals(november, RecapSchedule.featured(h, LocalDate.of(2026, 12, 3), emptySet()))
        assertNull(RecapSchedule.featured(h, LocalDate.of(2026, 12, 8), emptySet()))
        assertNull(RecapSchedule.featured(h, LocalDate.of(2026, 12, 3), setOf("M-2026-11")))
    }

    @Test
    fun availabilityChecksMatchTheSchedule() {
        val h = history(sessionsIn2026(12))
        val today = LocalDate.of(2026, 12, 27)
        assertTrue(RecapSchedule.isAvailable(RecapPeriod.year(2026), h, today))
        assertFalse(RecapSchedule.isAvailable(RecapPeriod.year(2025), h, today))
        assertTrue(RecapSchedule.isAvailable(RecapPeriod.month(YearMonth.of(2026, 3)), h, today))
        assertFalse(RecapSchedule.isAvailable(RecapPeriod.month(YearMonth.of(2026, 12)), h, today))
    }

    // ── Performance (plan: 120 sessions in under 300 ms on the JVM) ──────────────────────────────

    @Test
    fun aHundredAndTwentySessionYearBuildsFast() {
        val start = LocalDate.of(2026, 1, 1)
        val exercises = listOf(BENCH, SQUAT, ROW, CURL)
        val sessions = (0 until 120).map { i ->
            session(start.plusDays(i * 3L), exercises.flatMap { ex -> (0 until 4).map { s -> set(ex, 40.0 + i * 0.5 + s, 8) } }, hour = 6 + i % 14)
        }
        val h = history(sessions, goal = 3)
        // Warm the JIT once, then measure a full recap plus the badge board, as the app computes them.
        RecapEngine.build(h, RecapPeriod.year(2026))
        val began = System.nanoTime()
        val recap = RecapEngine.build(h, RecapPeriod.year(2026))
        AchievementEngine.evaluate(h, LocalDate.of(2026, 12, 31))
        val millis = (System.nanoTime() - began) / 1_000_000
        assertEquals(120, recap.sessions)
        assertNotNull(recap.persona)
        assertTrue("took $millis ms", millis < 300)
    }
}
