package com.fitviet.app.ui.workout.finish

import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.domain.WeekStreak
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FinishViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val today = LocalDate.of(2026, 12, 24)

    private class MemoryFeelStore : SessionFeelStore {
        val map = mutableMapOf<String, SessionFeel>()
        override fun feelFor(sessionUuid: String) = map[sessionUuid]
        override fun setFeel(sessionUuid: String, feel: SessionFeel?) {
            if (feel == null) map.remove(sessionUuid) else map[sessionUuid] = feel
        }
    }

    private val rows = mutableListOf(
        WorkoutSessionEntity(id = 1, dayLabel = "Thân dưới", startedAt = 0, completedAt = 1, durationSeconds = 100, uuid = "u1", updatedAt = 1),
        WorkoutSessionEntity(id = 2, dayLabel = "Thân trên A", startedAt = 0, completedAt = 2, durationSeconds = 1_800, uuid = "u2", updatedAt = 2),
    )
    private val feel = MemoryFeelStore()

    private fun source(failWeek: Boolean = false) = FinishDataSource(
        weekStreak = { day ->
            if (failWeek) error("boom")
            WeekStreak.compute(listOf(day, day.minusDays(1)), day, currentGoal = 3)
        },
        completedSessions = { rows.toList() },
        sessionById = { id -> rows.firstOrNull { it.id == id } },
        updateSession = { updated -> rows.replaceAll { if (it.id == updated.id) updated else it } },
        feelStore = feel,
    )

    private fun viewModel(source: FinishDataSource = source(), backdated: Long? = null) =
        FinishViewModel(source, "Thân trên A", 1_800, backdated, today = today, zone = ZoneOffset.UTC, notesDebounceMillis = 500)

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `loads the week and finds the saved session`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        val extras = vm.extras.value
        assertTrue(extras.loaded)
        assertEquals("u2", extras.sessionUuid)
        assertEquals(2, extras.week!!.after)
        assertEquals(1, extras.week!!.before)
        assertFalse(extras.isFirstSession)
    }

    @Test
    fun `a single completed session is the first one`() = runTest(dispatcher) {
        rows.removeAt(0)
        val vm = viewModel()
        advanceUntilIdle()
        assertTrue(vm.extras.value.isFirstSession)
    }

    @Test
    fun `a failing read still lets the screen show the session`() = runTest(dispatcher) {
        val vm = viewModel(source(failWeek = true))
        advanceUntilIdle()
        assertTrue(vm.extras.value.loaded)
        assertNull(vm.extras.value.week)
        assertNull(vm.extras.value.sessionUuid)
    }

    @Test
    fun `feel is stored by session uuid and can be cleared`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.setFeel(SessionFeel.HARD)
        assertEquals(SessionFeel.HARD, feel.map["u2"])
        assertEquals(SessionFeel.HARD, vm.extras.value.feel)
        vm.setFeel(null)
        assertNull(feel.map["u2"])
    }

    @Test
    fun `notes are saved to the session row after typing stops`() = runTest(dispatcher) {
        val vm = viewModel()
        advanceUntilIdle()
        vm.updateNotes("Ngủ ít")
        vm.updateNotes("Ngủ ít, vai hơi mỏi")
        advanceTimeBy(100)
        assertNull(rows.first { it.id == 2L }.notes)
        advanceUntilIdle()
        assertEquals("Ngủ ít, vai hơi mỏi", rows.first { it.id == 2L }.notes)
        assertTrue(vm.extras.value.notesSaved)
    }

    @Test
    fun `clearing the note stores null`() = runTest(dispatcher) {
        rows[1] = rows[1].copy(notes = "cũ")
        val vm = viewModel()
        advanceUntilIdle()
        vm.updateNotes("   ")
        advanceUntilIdle()
        assertNull(rows.first { it.id == 2L }.notes)
    }

    @Test
    fun `a backdated session from last week does not move this week's ring`() = runTest(dispatcher) {
        val lastWeek = LocalDate.of(2026, 12, 17).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val vm = viewModel(backdated = lastWeek)
        advanceUntilIdle()
        val week = vm.extras.value.week!!
        assertEquals(week.after, week.before)
    }
}
