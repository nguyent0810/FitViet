package com.fitviet.app.domain.skills

import com.fitviet.app.data.local.seed.CalisthenicsExerciseNames as C
import com.fitviet.app.data.local.seed.SeedExerciseNames as S

/** The eight calisthenics skill trees. [key] is stable (stored in preferences, used in routes). */
enum class SkillTreeId(val key: String) {
    PULL_UP("pull_up"),
    PUSH_UP("push_up"),
    DIP("dip"),
    HANDSTAND("handstand"),
    PISTOL("pistol"),
    L_SIT("l_sit"),
    MUSCLE_UP("muscle_up"),
    FRONT_LEVER("front_lever"),
    ;

    companion object {
        fun fromKey(key: String?): SkillTreeId? = entries.firstOrNull { it.key == key }
    }
}

/** What a step asks for, checked against completed, non-warm-up sets in the training log. */
sealed interface SkillGoal {
    /**
     * [sets] sets of at least [reps] reps of the step's exercise, all in ONE finished session
     * ("3 × 8"). Holds are not measured in seconds by the logger, so they use [Holds] instead.
     */
    data class Reps(val sets: Int, val reps: Int) : SkillGoal {
        init {
            require(sets >= 1 && reps >= 1)
        }
    }

    /**
     * A static hold: at least [setsPerSession] logged sets in each of [sessions] different finished
     * sessions. [holdSeconds] is coaching only (the logger records reps, not seconds); the UI says so.
     */
    data class Holds(val sessions: Int, val setsPerSession: Int, val holdSeconds: Int) : SkillGoal {
        init {
            require(sessions >= 1 && setsPerSession >= 1 && holdSeconds >= 1)
        }
    }
}

/** One rung of a tree: a library exercise ([exerciseNameVi], the seeder's stable key) and its goal. */
data class SkillStep(val id: String, val exerciseNameVi: String, val goal: SkillGoal)

/** A progression from easiest ([steps] first) to the skill itself (last). */
data class SkillTree(val id: SkillTreeId, val steps: List<SkillStep>) {
    init {
        require(steps.size in 5..7) { "${id.key}: ${steps.size} steps" }
    }
}

/**
 * W3-F — the skill trees for park and bar trainees. Steps progress the way public calisthenics
 * programmes commonly do (r/bodyweightfitness Recommended Routine, Overcoming Gravity's
 * progressions); every step points at an exercise in the seed library (unit-tested).
 *
 * Goals are deliberately conservative: three solid sets of a step before moving on, and holds
 * proven across three separate sessions, so a lucky day does not unlock a harder, riskier step.
 */
object SkillCatalog {
    private fun build(id: SkillTreeId, steps: (SkillTreeId) -> List<SkillStep>) = SkillTree(id, steps(id))

    private fun reps(tree: SkillTreeId, n: Int, exercise: String, sets: Int, reps: Int) =
        SkillStep("${tree.key}_$n", exercise, SkillGoal.Reps(sets, reps))

    private fun hold(tree: SkillTreeId, n: Int, exercise: String, seconds: Int, sessions: Int = 3, sets: Int = 3) =
        SkillStep("${tree.key}_$n", exercise, SkillGoal.Holds(sessions, sets, seconds))

    val trees: List<SkillTree> = listOf(
        build(SkillTreeId.PULL_UP) { t ->
            listOf(
                hold(t, 1, S.FOREARM_DEAD_HANG, seconds = 30),
                reps(t, 2, C.PULL_SCAPULAR, 3, 10),
                reps(t, 3, S.BACK_INVERTED_ROW, 3, 10),
                reps(t, 4, C.PULL_NEGATIVE, 3, 5),
                reps(t, 5, C.PULL_BAND_ASSISTED, 3, 8),
                reps(t, 6, S.BACK_PULLUPS, 3, 8),
                reps(t, 7, C.PULL_L_SIT, 3, 5),
            )
        },
        build(SkillTreeId.PUSH_UP) { t ->
            listOf(
                reps(t, 1, S.CHEST_KNEE_PUSHUP, 3, 12),
                reps(t, 2, S.CHEST_INCLINE_PUSHUP, 3, 12),
                reps(t, 3, S.PUSHUP, 3, 10),
                reps(t, 4, S.TRICEPS_DIAMOND_PUSHUP, 3, 10),
                reps(t, 5, S.CHEST_DECLINE_PUSHUP, 3, 12),
                reps(t, 6, C.PUSH_ARCHER, 3, 6),
            )
        },
        build(SkillTreeId.DIP) { t ->
            listOf(
                reps(t, 1, S.TRICEPS_BENCH_DIPS, 3, 12),
                hold(t, 2, C.DIP_SUPPORT_HOLD, seconds = 20),
                reps(t, 3, C.DIP_NEGATIVE, 3, 5),
                reps(t, 4, S.TRICEPS_DIPS, 3, 8),
                reps(t, 5, C.DIP_STRAIGHT_BAR, 3, 6),
            )
        },
        build(SkillTreeId.HANDSTAND) { t ->
            listOf(
                reps(t, 1, S.DELT_PIKE_PUSHUP, 3, 10),
                reps(t, 2, C.HS_ELEVATED_PIKE, 3, 8),
                hold(t, 3, C.HS_WALL_HOLD, seconds = 30),
                reps(t, 4, C.HS_WALL_PUSHUP, 3, 3),
                hold(t, 5, C.HS_FREESTANDING, seconds = 10, sets = 5),
            )
        },
        build(SkillTreeId.PISTOL) { t ->
            listOf(
                reps(t, 1, S.LEGS_BODYWEIGHT_SQUAT, 3, 20),
                reps(t, 2, S.LEGS_BODYWEIGHT_REVERSE_LUNGE, 3, 12),
                reps(t, 3, S.LEGS_BULGARIAN_SPLIT_SQUAT, 3, 10),
                reps(t, 4, C.PISTOL_BOX, 3, 6),
                reps(t, 5, C.PISTOL_ASSISTED, 3, 6),
                reps(t, 6, C.PISTOL, 3, 5),
            )
        },
        build(SkillTreeId.L_SIT) { t ->
            listOf(
                hold(t, 1, S.ABS_HOLLOW_HOLD, seconds = 30),
                reps(t, 2, S.ABS_LYING_LEG_RAISE, 3, 12),
                reps(t, 3, S.ABS_CAPTAINS_CHAIR_KNEE_RAISE, 3, 12),
                reps(t, 4, S.ABS_HANGING_LEG_RAISE, 3, 10),
                hold(t, 5, C.CORE_TUCK_L_SIT, seconds = 15),
                hold(t, 6, C.CORE_L_SIT, seconds = 10),
            )
        },
        build(SkillTreeId.MUSCLE_UP) { t ->
            listOf(
                reps(t, 1, S.BACK_PULLUPS, 3, 10),
                reps(t, 2, C.DIP_STRAIGHT_BAR, 3, 8),
                reps(t, 3, C.PULL_CHEST_TO_BAR, 3, 5),
                reps(t, 4, C.MU_NEGATIVE, 3, 3),
                reps(t, 5, C.MU_BAR, 3, 2),
            )
        },
        build(SkillTreeId.FRONT_LEVER) { t ->
            listOf(
                hold(t, 1, S.ABS_HOLLOW_HOLD, seconds = 30),
                reps(t, 2, C.PULL_SCAPULAR, 3, 12),
                reps(t, 3, S.BACK_PULLUPS, 3, 8),
                hold(t, 4, C.FL_TUCK, seconds = 10),
                hold(t, 5, C.FL_ADVANCED_TUCK, seconds = 8),
                hold(t, 6, C.FL_ONE_LEG, seconds = 5),
            )
        },
    )

    fun tree(id: SkillTreeId): SkillTree = trees.first { it.id == id }

    fun step(stepId: String): SkillStep? = trees.firstNotNullOfOrNull { tree -> tree.steps.firstOrNull { it.id == stepId } }

    /** Every exercise a tree points at. */
    val exerciseNames: Set<String> = trees.flatMap { tree -> tree.steps.map { it.exerciseNameVi } }.toSet()

    /**
     * Skill-tree-only exercises: reached by working through a tree, never handed out by the plan
     * generator (a generated beginner plan must not contain a muscle-up or a front lever). Every
     * W3-F seed addition is one.
     */
    val skillOnlyExerciseNames: Set<String> = setOf(
        C.PULL_SCAPULAR, C.PULL_NEGATIVE, C.PULL_BAND_ASSISTED, C.PULL_CHEST_TO_BAR, C.PULL_L_SIT,
        C.PUSH_ARCHER, C.DIP_SUPPORT_HOLD, C.DIP_NEGATIVE, C.DIP_STRAIGHT_BAR,
        C.HS_ELEVATED_PIKE, C.HS_WALL_HOLD, C.HS_WALL_PUSHUP, C.HS_FREESTANDING,
        C.PISTOL_BOX, C.PISTOL_ASSISTED, C.PISTOL, C.CORE_TUCK_L_SIT, C.CORE_L_SIT,
        C.MU_NEGATIVE, C.MU_BAR, C.FL_TUCK, C.FL_ADVANCED_TUCK, C.FL_ONE_LEG,
    )
}
