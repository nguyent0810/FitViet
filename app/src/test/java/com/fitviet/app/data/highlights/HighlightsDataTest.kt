package com.fitviet.app.data.highlights

import com.fitviet.app.data.local.dao.SetBreakdownRow
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.entity.MeasurementEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.WorkoutSessionSource
import com.fitviet.app.domain.recap.RecapPeriod
import com.fitviet.app.domain.recap.StreakInputs
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HighlightsDataTest {

    private class MapStore(val values: MutableMap<String, String> = mutableMapOf()) : HighlightsStore {
        var writes = 0
        override fun read(key: String): String? = values[key]
        override fun write(values: Map<String, String?>) {
            writes++
            values.forEach { (k, v) -> if (v == null) this.values.remove(k) else this.values[k] = v }
        }
    }

    private val day = LocalDate.of(2026, 11, 3)

    // ── Preferences ──────────────────────────────────────────────────────────────────────────────

    @Test
    fun unlockDaysAreRecordedOnceAndNeverMoved() {
        val store = MapStore()
        val prefs = HighlightsPreferences(store)
        prefs.recordUnlocks(mapOf("sessions_1" to day))
        prefs.recordUnlocks(mapOf("sessions_1" to day.plusDays(5), "pr_first" to day.plusDays(1)))
        assertEquals(mapOf("sessions_1" to day, "pr_first" to day.plusDays(1)), prefs.settings.value.unlocked)
        // Re-read from the same store: survives a restart.
        assertEquals(prefs.settings.value, HighlightsPreferences(store).settings.value)
    }

    @Test
    fun seenAndOpenedMarksPersist() {
        val store = MapStore()
        val prefs = HighlightsPreferences(store)
        prefs.markSeen(listOf("tet", "one_year"))
        prefs.markRecapOpened("Y-2026")
        val reread = HighlightsPreferences(store).settings.value
        assertEquals(setOf("tet", "one_year"), reread.seen)
        assertEquals(setOf("Y-2026"), reread.openedRecaps)
    }

    @Test
    fun unchangedSavesDoNotWrite() {
        val store = MapStore()
        val prefs = HighlightsPreferences(store)
        prefs.markSeen(listOf("tet"))
        prefs.markSeen(listOf("tet"))
        prefs.recordUnlocks(emptyMap())
        assertEquals(1, store.writes)
    }

    @Test
    fun resetForgetsEverything() {
        val store = MapStore()
        val prefs = HighlightsPreferences(store)
        prefs.recordUnlocks(mapOf("sessions_1" to day))
        prefs.markSeen(listOf("sessions_1"))
        prefs.reset()
        assertEquals(HighlightsSettings(), prefs.settings.value)
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun unreadableEntriesAreDropped() {
        val settings = HighlightsCodec.decode(
            mapOf(HighlightsCodec.KEY_UNLOCKED to "sessions_1,2026-11-03;broken;x,not-a-date;,2026-01-01", HighlightsCodec.KEY_SEEN to " ;tet; ")::get,
        )
        assertEquals(mapOf("sessions_1" to day), settings.unlocked)
        assertEquals(setOf("tet"), settings.seen)
    }

    // ── History assembly ─────────────────────────────────────────────────────────────────────────

    private val zone: ZoneId = ZoneOffset.ofHours(7)

    private fun millis(date: LocalDate, hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun sessionEntity(id: Long, date: LocalDate, hour: Int, source: WorkoutSessionSource = WorkoutSessionSource.PLAN, completed: Boolean = true) =
        WorkoutSessionEntity(
            id = id,
            dayLabel = "A",
            startedAt = millis(date, hour),
            completedAt = if (completed) millis(date, hour + 1) else null,
            durationSeconds = 3600,
            source = source.name,
        )

    private fun exercise(id: Long, group: MuscleGroup) = ExerciseEntity(
        id = id,
        nameVi = "Bài $id",
        nameEn = "Exercise $id",
        gifAsset = "",
        primaryMuscle = "",
        secondaryMuscles = emptyList(),
        equipment = "",
        instructions = emptyList(),
        suggestedSetsMin = 3,
        suggestedSetsMax = 4,
        suggestedRepsMin = 8,
        suggestedRepsMax = 12,
        suggestedRestSeconds = 90,
        muscleGroupCode = group.name,
        movementType = "COMPOUND",
        difficultyCode = "BEGINNER",
    )

    private fun row(exerciseId: Long, weight: Double, reps: Int, completedAt: Long) = SetBreakdownRow(exerciseId, "CHEST", "COMPOUND", weight, reps, completedAt)

    @Test
    fun setsAreMatchedToTheirSessionByCompletionTime() {
        val s1 = sessionEntity(1, day, 7)
        val s2 = sessionEntity(2, day.plusDays(1), 19, WorkoutSessionSource.BACKDATED)
        val history = HighlightsRepository.buildHistory(
            sessions = listOf(s1, s2, sessionEntity(3, day.plusDays(2), 8, completed = false)),
            sets = listOf(row(10, 50.0, 10, s1.completedAt!!), row(10, 55.0, 8, s1.completedAt!!), row(11, 20.0, 12, s2.completedAt!!)),
            exercises = listOf(exercise(10, MuscleGroup.CHEST), exercise(11, MuscleGroup.BICEPS)),
            measurements = listOf(MeasurementEntity(epochDay = day.toEpochDay(), weightKg = 72.5), MeasurementEntity(epochDay = day.toEpochDay(), chestCm = 100.0)),
            mealDays = setOf(day),
            streak = StreakInputs(currentGoal = 4),
            zone = zone,
        )
        assertEquals(2, history.sessions.size)
        val first = history.sessions.first { it.key == 1L }
        assertEquals(2, first.sets.size)
        assertEquals(940.0, first.volumeKg, 1e-9)
        assertEquals(7, first.startedAt.hour)
        assertTrue(first.timeIsReal)
        assertFalse(history.sessions.first { it.key == 2L }.timeIsReal)
        assertEquals(MuscleGroup.BICEPS, history.exercises[11]?.muscleGroup)
        assertEquals(listOf(72.5), history.weights.map { it.weightKg })
        assertEquals(listOf(day, day.plusDays(1)), history.allCompletedDates.sorted())
        assertEquals(4, history.streak.currentGoal)
    }

    @Test
    fun aSessionWithNoSetsIsKeptButNotReal() {
        val s = sessionEntity(1, day, 9)
        val history = HighlightsRepository.buildHistory(listOf(s), emptyList(), emptyList(), emptyList(), emptySet(), StreakInputs(3), zone)
        assertEquals(1, history.sessions.size)
        assertTrue(history.realSessions.isEmpty())
        assertEquals(listOf(day), history.allCompletedDates)
    }

    @Test
    fun recapIndexListsYearMonthsAndTheNextOpening() {
        val sessions = (0 until 10).map { sessionEntity(it + 1L, LocalDate.of(2026, 1, 5).plusWeeks(it.toLong()), 18) } +
            sessionEntity(50, LocalDate.of(2026, 12, 20), 18)
        val sets = sessions.map { row(10, 40.0, 10, it.completedAt!!) }
        val history = HighlightsRepository.buildHistory(sessions, sets, listOf(exercise(10, MuscleGroup.CHEST)), emptyList(), emptySet(), StreakInputs(3), zone)
        val index = HighlightsRepository.recapIndex(history, LocalDate.of(2026, 12, 27), setOf("M-2026-03"))
        assertEquals(RecapPeriod.year(2026), index.year?.period)
        assertEquals(11, index.year?.sessions)
        assertEquals(listOf(YearMonth.of(2026, 3), YearMonth.of(2026, 2), YearMonth.of(2026, 1)), index.months.map { YearMonth.from(it.period.start) })
        assertTrue(index.months.first().opened)
        assertEquals(LocalDate.of(2027, 1, 1), index.nextOpensOn)
        assertTrue(index.hasAnySession)
    }

    @Test
    fun recapIndexIsEmptyWithoutSessions() {
        val history = HighlightsRepository.buildHistory(emptyList(), emptyList(), emptyList(), emptyList(), emptySet(), StreakInputs(3), zone)
        val index = HighlightsRepository.recapIndex(history, LocalDate.of(2026, 12, 27), emptySet())
        assertNull(index.year)
        assertTrue(index.months.isEmpty())
        assertNull(index.nextOpensOn)
        assertFalse(index.hasAnySession)
    }
}
