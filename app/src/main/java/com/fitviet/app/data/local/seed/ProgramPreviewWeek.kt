package com.fitviet.app.data.local.seed

import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.domain.MonthlyPlanGenerator
import com.fitviet.app.domain.ProgramPreset
import com.fitviet.app.domain.ProgramPresets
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
        val draft = MonthlyPlanGenerator.generate(ProgramPresets.generationInput(preset, catalog, ANCHOR_MONDAY))
        val nameById = catalog.associate { it.id to it.nameVi }
        return draft.weeks.first().days.map { day ->
            if (day.isRestDay) {
                SeedData.ProgramDaySeed(dayOfWeek = day.dayOfWeek.value, titleVi = REST_TITLE, isRestDay = true)
            } else {
                SeedData.ProgramDaySeed(
                    dayOfWeek = day.dayOfWeek.value,
                    titleVi = day.sessionType ?: "",
                    exercises = day.exercises.sortedBy { it.orderIndex }.mapNotNull { exercise ->
                        val name = nameById[exercise.exerciseId] ?: return@mapNotNull null
                        SeedData.ProgramExerciseSeed(name, exercise.targetSets, exercise.targetRepsMin, exercise.targetRepsMax)
                    },
                )
            }
        }
    }
}
