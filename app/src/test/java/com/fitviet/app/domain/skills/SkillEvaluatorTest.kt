package com.fitviet.app.domain.skills

import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkillEvaluatorTest {

    private val zone = ZoneOffset.UTC
    private val tree = SkillTree(
        SkillTreeId.PULL_UP,
        listOf(
            SkillStep("t_1", "Hang", SkillGoal.Holds(sessions = 3, setsPerSession = 3, holdSeconds = 30)),
            SkillStep("t_2", "Scap", SkillGoal.Reps(sets = 3, reps = 10)),
            SkillStep("t_3", "Row", SkillGoal.Reps(sets = 3, reps = 8)),
            SkillStep("t_4", "Neg", SkillGoal.Reps(sets = 3, reps = 5)),
            SkillStep("t_5", "Pull", SkillGoal.Reps(sets = 3, reps = 8)),
        ),
    )

    private fun at(day: Int, hour: Int = 18): Long = LocalDate.of(2026, 12, day).atTime(hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun session(day: Int, exercise: String, vararg reps: Int, hour: Int = 18) = reps.map { SkillSet(exercise, it, at(day, hour)) }

    private fun eval(vararg sets: List<SkillSet>) = SkillEvaluator.evaluateAll(sets.toList().flatten(), zone, listOf(tree)).single()

    @Test
    fun `no history - first step is current, the rest locked`() {
        val progress = eval()
        assertEquals(listOf(StepStatus.CURRENT, StepStatus.LOCKED, StepStatus.LOCKED, StepStatus.LOCKED, StepStatus.LOCKED), progress.steps.map { it.status })
        assertEquals(0f, progress.fraction)
        assertNull(progress.steps.first().best)
        assertNull(progress.lastActivityAt)
    }

    @Test
    fun `3 x 10 in one session masters a reps step on that day`() {
        val progress = eval(session(3, "Scap", 10, 11, 10))
        val scap = progress.steps[1]
        assertEquals(StepStatus.MASTERED, scap.status)
        assertEquals(LocalDate.of(2026, 12, 3), scap.achievedOn)
        assertEquals(1f, scap.fraction)
        // The hang below it was never logged, but it is behind the user now.
        assertEquals(StepStatus.PASSED, progress.steps[0].status)
        assertEquals(StepStatus.CURRENT, progress.steps[2].status)
    }

    @Test
    fun `sets spread over two sessions do not add up`() {
        val progress = eval(session(3, "Scap", 10, 10), session(5, "Scap", 10))
        assertEquals(StepStatus.LOCKED, progress.steps[1].status)
        assertEquals(StepStatus.CURRENT, progress.steps[0].status)
    }

    @Test
    fun `one set short of the reps keeps the step open and reports the best session`() {
        val progress = eval(session(1, "Hang", 1, 1, 1), session(2, "Hang", 1, 1, 1), session(4, "Hang", 1, 1, 1), session(6, "Scap", 10, 10, 9), session(8, "Scap", 6, 6))
        val scap = progress.steps[1]
        assertEquals(StepStatus.CURRENT, scap.status)
        assertEquals(StepBest.Reps(listOf(10, 10, 9)), scap.best)
        assertEquals(29f / 30f, scap.fraction, 0.001f)
        assertFalse(progress.isComplete)
    }

    @Test
    fun `extra sets beyond the goal count by their best reps`() {
        val progress = eval(session(3, "Scap", 6, 10, 12, 10, 4))
        assertEquals(StepStatus.MASTERED, progress.steps[1].status)
    }

    @Test
    fun `earliest qualifying session is the achievement day`() {
        val progress = eval(session(9, "Row", 8, 8, 8), session(4, "Row", 9, 9, 8), session(2, "Row", 8, 8, 7))
        assertEquals(LocalDate.of(2026, 12, 4), progress.steps[2].achievedOn)
    }

    @Test
    fun `holds need enough sets in enough separate sessions`() {
        val two = eval(session(1, "Hang", 1, 1, 1), session(3, "Hang", 1, 1, 1), session(5, "Hang", 1, 1))
        assertEquals(StepStatus.CURRENT, two.steps[0].status)
        assertEquals(StepBest.Holds(2), two.steps[0].best)
        assertEquals(2f / 3f, two.steps[0].fraction, 0.001f)

        val three = eval(session(1, "Hang", 1, 1, 1), session(3, "Hang", 1, 1, 1), session(5, "Hang", 1, 1), session(7, "Hang", 30, 30, 30))
        assertEquals(StepStatus.MASTERED, three.steps[0].status)
        assertEquals(LocalDate.of(2026, 12, 7), three.steps[0].achievedOn)
        assertEquals(StepStatus.CURRENT, three.steps[1].status)
    }

    @Test
    fun `two sessions on the same day are still two sessions`() {
        val progress = eval(session(1, "Hang", 1, 1, 1, hour = 7), session(1, "Hang", 1, 1, 1, hour = 19), session(2, "Hang", 1, 1, 1))
        assertEquals(StepStatus.MASTERED, progress.steps[0].status)
    }

    @Test
    fun `logging a higher step passes everything below it`() {
        val progress = eval(session(10, "Neg", 5, 5, 6))
        assertEquals(listOf(StepStatus.PASSED, StepStatus.PASSED, StepStatus.PASSED, StepStatus.MASTERED, StepStatus.CURRENT), progress.steps.map { it.status })
        assertEquals(4, progress.doneCount)
        assertEquals(0.8f, progress.fraction, 0.001f)
    }

    @Test
    fun `mastering the last step completes the tree`() {
        val progress = eval(session(12, "Pull", 8, 8, 8))
        assertTrue(progress.isComplete)
        assertNull(progress.current)
        assertEquals(1f, progress.fraction)
    }

    @Test
    fun `a mastered step below a partly done step stays mastered`() {
        val progress = eval(session(1, "Row", 8, 8, 8), session(2, "Scap", 5))
        assertEquals(StepStatus.PASSED, progress.steps[0].status)
        // Logged but not met, yet below the highest mastered step.
        assertEquals(StepStatus.PASSED, progress.steps[1].status)
        assertEquals(StepStatus.MASTERED, progress.steps[2].status)
    }

    @Test
    fun `zero-rep sets never count towards a reps goal`() {
        val progress = eval(session(3, "Scap", 0, 0, 0))
        assertEquals(StepStatus.LOCKED, progress.steps[1].status)
        assertNull(progress.steps[1].best)
    }

    @Test
    fun `last activity is the newest session of any step`() {
        val progress = eval(session(3, "Scap", 4), session(9, "Row", 3))
        assertEquals(at(9), progress.lastActivityAt)
    }

    @Test
    fun `focus is the unfinished tree trained most recently`() {
        val other = tree.copy(id = SkillTreeId.DIP, steps = tree.steps.map { it.copy(id = "d" + it.id, exerciseNameVi = "D" + it.exerciseNameVi) })
        val sets = session(3, "Scap", 4) + session(9, "DRow", 3)
        val all = SkillEvaluator.evaluateAll(sets, zone, listOf(tree, other))
        assertEquals(SkillTreeId.DIP, SkillBoard.focus(all)?.tree?.id)

        val untouched = SkillEvaluator.evaluateAll(emptyList(), zone, listOf(tree, other))
        assertEquals(SkillTreeId.PULL_UP, SkillBoard.focus(untouched)?.tree?.id)

        val doneDip = SkillEvaluator.evaluateAll(session(9, "DPull", 8, 8, 8), zone, listOf(tree, other))
        assertEquals(SkillTreeId.PULL_UP, SkillBoard.focus(doneDip)?.tree?.id)
    }

    @Test
    fun `newly mastered excludes acknowledged steps and passed steps never pop up`() {
        val first = SkillEvaluator.evaluateAll(session(3, "Row", 8, 8, 8), zone, listOf(tree))
        assertEquals(listOf("t_3"), SkillBoard.newlyMastered(first, emptySet()).map { it.step.id })

        val acknowledged = SkillBoard.doneStepIds(first)
        assertEquals(setOf("t_1", "t_2", "t_3"), acknowledged)

        // Later the user logs the scapular pulls they had skipped, and a new step.
        val later = SkillEvaluator.evaluateAll(session(3, "Row", 8, 8, 8) + session(5, "Scap", 10, 10, 10) + session(8, "Neg", 5, 5, 5), zone, listOf(tree))
        assertEquals(listOf("t_4"), SkillBoard.newlyMastered(later, acknowledged).map { it.step.id })
    }

    @Test
    fun `newly mastered is newest first`() {
        val trees = SkillEvaluator.evaluateAll(session(3, "Scap", 10, 10, 10) + session(8, "Neg", 5, 5, 5) + session(5, "Row", 8, 8, 8), zone, listOf(tree))
        assertEquals(listOf("t_4", "t_3", "t_2"), SkillBoard.newlyMastered(trees, emptySet()).map { it.step.id })
    }
}
