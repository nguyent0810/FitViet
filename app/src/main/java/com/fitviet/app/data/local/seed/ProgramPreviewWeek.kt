package com.fitviet.app.data.local.seed

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.MonthlyPlanGenerator
import com.fitviet.app.domain.ProgramPreset
import com.fitviet.app.domain.ProgramPresets
import com.fitviet.app.domain.TrainingGoal
import java.time.LocalDate

/**
 * P1-8 — the weekly schedule rows ("Xem trước" preview, program export) for a preset without a
 * hand-authored week: week 1 of the plan the preset's own parameters generate, laid out Monday
 * to Sunday. Deterministic for a given catalog, like the generator itself.
 */
internal object ProgramPreviewWeek {
    /** A Monday, so the generator's day offsets 0..6 map to ISO days 1..7. */
    private val ANCHOR_MONDAY: LocalDate = LocalDate.of(2024, 1, 1)
    private const val REST_TITLE = "Nghỉ"

    fun build(preset: ProgramPreset, catalog: List<ExerciseEntity>): List<SeedData.ProgramDaySeed> {
        val input = ProgramPresets.generationInput(preset, catalog, ANCHOR_MONDAY)
        val draft = MonthlyPlanGenerator.generate(input)
        val byId = catalog.associateBy { it.id }
        // Week 1 pins reps to the bottom of each range ("8–8"); a preview reads better with the
        // range the plan will climb through. Strength plans hold their reps, so they stay pinned.
        val showRange = input.goal != TrainingGoal.STRENGTH
        return draft.weeks.first().days.map { day ->
            if (day.isRestDay) {
                SeedData.ProgramDaySeed(dayOfWeek = day.dayOfWeek.value, titleVi = REST_TITLE, isRestDay = true)
            } else {
                SeedData.ProgramDaySeed(
                    dayOfWeek = day.dayOfWeek.value,
                    titleVi = day.sessionType ?: "",
                    exercises = day.exercises.sortedBy { it.orderIndex }.mapNotNull { exercise ->
                        val entity = byId[exercise.exerciseId] ?: return@mapNotNull null
                        val repsMax = if (showRange) maxOf(exercise.targetRepsMax, entity.suggestedRepsMax) else exercise.targetRepsMax
                        SeedData.ProgramExerciseSeed(entity.nameVi, exercise.targetSets, exercise.targetRepsMin, repsMax)
                    },
                )
            }
        }
    }
}
