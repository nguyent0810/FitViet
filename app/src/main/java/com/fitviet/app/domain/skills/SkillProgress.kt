package com.fitviet.app.domain.skills

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * One completed, counted set (done, not a warm-up, not deleted, in a finished session) of a seed
 * exercise, keyed by the exercise's stable `nameVi`. Sets of one session share [sessionCompletedAt].
 */
data class SkillSet(val exerciseNameVi: String, val reps: Int, val sessionCompletedAt: Long)

enum class StepStatus {
    /** The step's goal is met in the log. */
    MASTERED,

    /** Not logged at this step, but a later step is mastered: the user is past it. */
    PASSED,

    /** The step to work on now: the first one after the highest mastered step. */
    CURRENT,

    /** After [CURRENT]: opens once the steps before it are done. */
    LOCKED,
}

/** The best effort so far at a step, for "Buổi tốt nhất: 8 · 8 · 6". */
sealed interface StepBest {
    /** Reps of the best session's top sets, highest first (at most the goal's set count). */
    data class Reps(val topSets: List<Int>) : StepBest

    /** Sessions that already have enough hold sets. */
    data class Holds(val qualifyingSessions: Int) : StepBest
}

data class StepProgress(
    val step: SkillStep,
    val index: Int,
    val status: StepStatus,
    /** Day the goal was first met ([StepStatus.MASTERED] only). */
    val achievedOn: LocalDate?,
    /** 0..1 towards the goal; 1 when mastered. */
    val fraction: Float,
    /** Null when the step's exercise was never logged. */
    val best: StepBest?,
) {
    val isDone: Boolean get() = status == StepStatus.MASTERED || status == StepStatus.PASSED
}

data class TreeProgress(val tree: SkillTree, val steps: List<StepProgress>, val lastActivityAt: Long?) {
    val current: StepProgress? get() = steps.firstOrNull { it.status == StepStatus.CURRENT }
    val isComplete: Boolean get() = steps.last().status == StepStatus.MASTERED
    val doneCount: Int get() = steps.count { it.isDone }

    /** 0..1 over the whole tree: done steps plus the current step's partial progress. */
    val fraction: Float get() = ((doneCount + (current?.fraction ?: 0f)) / steps.size).coerceIn(0f, 1f)
}

/**
 * W3-F — the unlock rule, pure and deterministic.
 *
 * A step is MASTERED when its own goal is met in the log ([SkillGoal]). Steps before the highest
 * mastered step count as PASSED even if never logged, so someone who already does strict pull-ups
 * starts at the top of the tree instead of being told to dead-hang first. The step right after the
 * highest mastered one is CURRENT; everything above it is LOCKED. A step is never "un-mastered":
 * the log only grows (a deleted session takes its sets with it, and then the step honestly reopens).
 */
object SkillEvaluator {

    fun evaluateAll(sets: List<SkillSet>, zone: ZoneId, trees: List<SkillTree> = SkillCatalog.trees): List<TreeProgress> {
        val byExercise = sets.groupBy { it.exerciseNameVi }
        return trees.map { evaluate(it, byExercise, zone) }
    }

    fun evaluate(tree: SkillTree, setsByExercise: Map<String, List<SkillSet>>, zone: ZoneId): TreeProgress {
        val raw = tree.steps.map { step -> stepResult(step, setsByExercise[step.exerciseNameVi].orEmpty(), zone) }
        val highestMastered = raw.indexOfLast { it.achievedOn != null }
        val currentIndex = highestMastered + 1
        val steps = tree.steps.mapIndexed { index, step ->
            val result = raw[index]
            val status = when {
                result.achievedOn != null -> StepStatus.MASTERED
                index < highestMastered -> StepStatus.PASSED
                index == currentIndex -> StepStatus.CURRENT
                else -> StepStatus.LOCKED
            }
            StepProgress(
                step = step,
                index = index,
                status = status,
                achievedOn = result.achievedOn,
                fraction = if (status == StepStatus.MASTERED || status == StepStatus.PASSED) 1f else result.fraction,
                best = result.best,
            )
        }
        val lastActivity = tree.steps.flatMap { setsByExercise[it.exerciseNameVi].orEmpty() }.maxOfOrNull { it.sessionCompletedAt }
        return TreeProgress(tree, steps, lastActivity)
    }

    private data class StepResult(val achievedOn: LocalDate?, val fraction: Float, val best: StepBest?)

    private fun stepResult(step: SkillStep, sets: List<SkillSet>, zone: ZoneId): StepResult {
        if (sets.isEmpty()) return StepResult(null, 0f, null)
        val sessions = sets.groupBy { it.sessionCompletedAt }.toSortedMap()
        return when (val goal = step.goal) {
            is SkillGoal.Reps -> repsResult(goal, sessions, zone)
            is SkillGoal.Holds -> holdsResult(goal, sessions, zone)
        }
    }

    private fun repsResult(goal: SkillGoal.Reps, sessions: Map<Long, List<SkillSet>>, zone: ZoneId): StepResult {
        var achievedAt: Long? = null
        var bestScore = -1f
        var bestTop = emptyList<Int>()
        for ((completedAt, sessionSets) in sessions) {
            val top = sessionSets.map { it.reps }.filter { it > 0 }.sortedDescending().take(goal.sets)
            if (achievedAt == null && top.size == goal.sets && top.all { it >= goal.reps }) achievedAt = completedAt
            val score = top.sumOf { minOf(it.toDouble() / goal.reps, 1.0) }.toFloat() / goal.sets
            // Above the goal the score is capped, so total reps break ties; equal efforts keep the later session.
            if (top.isNotEmpty() && (score > bestScore || (score == bestScore && top.sum() >= bestTop.sum()))) {
                bestScore = score
                bestTop = top
            }
        }
        return StepResult(
            achievedOn = achievedAt?.let { day(it, zone) },
            fraction = if (achievedAt != null) 1f else bestScore.coerceIn(0f, 0.99f),
            best = bestTop.takeIf { it.isNotEmpty() }?.let { StepBest.Reps(it) },
        )
    }

    private fun holdsResult(goal: SkillGoal.Holds, sessions: Map<Long, List<SkillSet>>, zone: ZoneId): StepResult {
        val qualifying = sessions.filterValues { it.size >= goal.setsPerSession }.keys.sorted()
        val achievedAt = qualifying.getOrNull(goal.sessions - 1)
        return StepResult(
            achievedOn = achievedAt?.let { day(it, zone) },
            fraction = if (achievedAt != null) 1f else qualifying.size.toFloat() / goal.sessions,
            best = StepBest.Holds(qualifying.size),
        )
    }

    private fun day(epochMillis: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
}

/** What the skills screen leads with and which steps deserve a celebration. */
object SkillBoard {
    /**
     * The tree to suggest first: the unfinished tree trained most recently, else the first unfinished
     * tree in catalog order (pull-ups, the park staple). Null when every tree is complete.
     */
    fun focus(trees: List<TreeProgress>): TreeProgress? {
        val open = trees.filterNot { it.isComplete }
        return open.filter { it.lastActivityAt != null }.maxByOrNull { it.lastActivityAt!! } ?: open.firstOrNull()
    }

    /**
     * Mastered steps the user has not been congratulated on yet, newest first. A step mastered in
     * several trees (the same exercise and goal) appears once per tree, because each tree moves on.
     */
    fun newlyMastered(trees: List<TreeProgress>, acknowledged: Set<String>): List<StepProgress> =
        trees.flatMap { tree -> tree.steps.filter { it.status == StepStatus.MASTERED && it.step.id !in acknowledged } }
            .sortedWith(compareByDescending<StepProgress> { it.achievedOn }.thenByDescending { it.index })

    /** Ids to mark acknowledged after a celebration: every done step, so passed steps never pop up later. */
    fun doneStepIds(trees: List<TreeProgress>): Set<String> =
        trees.flatMap { tree -> tree.steps.filter { it.isDone }.map { it.step.id } }.toSet()

    fun treeOf(stepId: String, trees: List<TreeProgress>): TreeProgress? = trees.firstOrNull { tree -> tree.steps.any { it.step.id == stepId } }
}
