package com.fitviet.app.domain.skills

import com.fitviet.app.data.local.seed.SeedData
import com.fitviet.app.data.local.seed.SeedExercisesCalisthenics
import com.fitviet.app.domain.EquipmentProfiles
import com.fitviet.app.domain.ExerciseDifficulty
import com.fitviet.app.domain.MonthlyPlanGenerationInput
import com.fitviet.app.domain.MonthlyPlanGenerator
import com.fitviet.app.domain.SplitTemplate
import com.fitviet.app.domain.TrainingGoal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkillCatalogTest {

    private val seedNames = SeedData.exercises.map { it.nameVi }.toSet()

    @Test
    fun `there is one tree per id, each with 5 to 7 steps`() {
        assertEquals(SkillTreeId.entries.toList(), SkillCatalog.trees.map { it.id })
        SkillCatalog.trees.forEach { assertTrue(it.id.key, it.steps.size in 5..7) }
    }

    @Test
    fun `every step points at a seeded exercise`() {
        val missing = SkillCatalog.trees.flatMap { it.steps }.filter { it.exerciseNameVi !in seedNames }
        assertTrue("steps without a seeded exercise: ${missing.map { it.id }}", missing.isEmpty())
    }

    @Test
    fun `step ids are unique, stable and follow tree key + position`() {
        val ids = SkillCatalog.trees.flatMap { tree -> tree.steps.map { it.id } }
        assertEquals(ids.size, ids.toSet().size)
        SkillCatalog.trees.forEach { tree ->
            tree.steps.forEachIndexed { index, step -> assertEquals("${tree.id.key}_${index + 1}", step.id) }
        }
        assertEquals("pull_up_6", SkillCatalog.step("pull_up_6")?.id)
    }

    @Test
    fun `no exercise appears twice in the same tree`() {
        SkillCatalog.trees.forEach { tree ->
            val names = tree.steps.map { it.exerciseNameVi }
            assertEquals(tree.id.key, names.size, names.toSet().size)
        }
    }

    @Test
    fun `goals are conservative - at least 3 sets, holds proven over 3 sessions`() {
        SkillCatalog.trees.flatMap { it.steps }.forEach { step ->
            when (val goal = step.goal) {
                is SkillGoal.Reps -> assertTrue(step.id, goal.sets >= 3 && goal.reps >= 2)
                is SkillGoal.Holds -> assertTrue(step.id, goal.sessions >= 3 && goal.setsPerSession >= 3)
            }
        }
    }

    @Test
    fun `holds are only used for hold exercises (reps 1 in the library)`() {
        val byName = SeedData.exercises.associateBy { it.nameVi }
        SkillCatalog.trees.flatMap { it.steps }.forEach { step ->
            val exercise = byName.getValue(step.exerciseNameVi)
            val isHold = exercise.suggestedRepsMax == 1
            assertEquals(step.id, isHold, step.goal is SkillGoal.Holds)
        }
    }

    @Test
    fun `skill-only exercises are exactly the W3-F seed additions and all used by a tree`() {
        assertEquals(SeedExercisesCalisthenics.exercises.map { it.nameVi }.toSet(), SkillCatalog.skillOnlyExerciseNames)
        assertTrue(SkillCatalog.exerciseNames.containsAll(SkillCatalog.skillOnlyExerciseNames))
    }

    @Test
    fun `new exercises carry no external load, so logging defaults to 0 kg`() {
        SeedExercisesCalisthenics.exercises.forEach { assertTrue(it.nameEn, !EquipmentProfiles.usesExternalLoad(it.equipment)) }
    }

    @Test
    fun `the plan generator never hands out a skill-only exercise`() {
        val catalog = SeedData.exercises.mapIndexed { index, exercise -> exercise.copy(id = (index + 1).toLong()) }
        val skillIds = catalog.filter { it.nameVi in SkillCatalog.skillOnlyExerciseNames }.map { it.id }.toSet()
        val today = LocalDate.of(2026, 12, 28)
        // Everything else was used recently, so never-used exercises would otherwise be picked first.
        val usage = catalog.filter { it.id !in skillIds }.associate { it.id to today.minusDays(1) }
        listOf(null, EquipmentProfiles.BAR_PARK, EquipmentProfiles.NO_EQUIPMENT).forEach { profile ->
            listOf(SplitTemplate.FULL_BODY, SplitTemplate.PPL).forEach { split ->
                val draft = MonthlyPlanGenerator.generate(
                    MonthlyPlanGenerationInput(
                        goal = TrainingGoal.HYPERTROPHY,
                        level = ExerciseDifficulty.ADVANCED,
                        splitTemplate = split,
                        daysPerWeek = 3,
                        totalWeeks = 4,
                        sessionDurationTargetMinutes = 75,
                        equipmentProfile = profile,
                        catalog = catalog,
                        recentExerciseUsage = usage,
                        today = today,
                    ),
                )
                val picked = draft.weeks.flatMap { week -> week.days.flatMap { day -> day.exercises.map { it.exerciseId } } }
                assertTrue("$profile/$split picked nothing", picked.isNotEmpty())
                assertTrue("$profile/$split picked a skill exercise", picked.none { it in skillIds })
            }
        }
    }
}
