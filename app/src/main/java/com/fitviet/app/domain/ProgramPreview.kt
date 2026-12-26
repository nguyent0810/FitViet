package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ExerciseEntity
import java.time.DayOfWeek
import java.time.LocalDate

/** W2-I — one exercise of a [ProgramPreviewSession]. */
data class ProgramPreviewExercise(
    val exerciseId: Long,
    val nameVi: String,
    val sets: Int,
    val repsMin: Int,
    val repsMax: Int,
)

/** W2-I — one training day of a [ProgramPreviewWeek]. [sessionType] is the stored session name
 * ("Upper A"); the UI shows it through `sessionLabelText` ("Thân trên A"). */
data class ProgramPreviewSession(
    val dayOfWeek: DayOfWeek,
    val sessionType: String,
    val exercises: List<ProgramPreviewExercise>,
) {
    val totalSets: Int get() = exercises.sumOf { it.sets }
}

data class ProgramPreviewWeek(
    val weekIndex: Int,
    val phase: PlanPhase,
    val sessions: List<ProgramPreviewSession>,
    val restDays: List<DayOfWeek>,
) {
    val totalSets: Int get() = sessions.sumOf { it.totalSets }
    val isDeload: Boolean get() = phase == PlanPhase.DELOAD
}

/**
 * W2-I — what starting a program would give the user, before anything is written: the 4-week block
 * [MonthlyPlanGenerator] would produce from today, plus how hard each muscle is worked in a typical
 * week ([focus], 0..4 per [MuscleRegion], for the body map on cards and the detail screen).
 */
data class ProgramPreview(
    val weeks: List<ProgramPreviewWeek>,
    val focus: Map<MuscleRegion, Int>,
) {
    val sessionsPerWeek: Int get() = weeks.firstOrNull()?.sessions?.size ?: 0
    val maxWeeklySets: Int get() = weeks.maxOfOrNull { it.totalSets } ?: 0
}

object ProgramPreviewBuilder {
    /** Weeks in one generated block (the generator also supports 5; programs always use 4). */
    const val BLOCK_WEEKS = 4

    /** Pure and deterministic for the same inputs. Never throws: a program the generator can't
     * build (an imported file with odd values) gives null, and the screen shows no preview. */
    fun build(params: ProgramGenerationParams, catalog: List<ExerciseEntity>, today: LocalDate): ProgramPreview? {
        if (catalog.isEmpty()) return null
        val draft = try {
            MonthlyPlanGenerator.generate(
                MonthlyPlanGenerationInput(
                    goal = params.goal,
                    level = params.level,
                    splitTemplate = params.splitTemplate,
                    daysPerWeek = params.daysPerWeek,
                    totalWeeks = BLOCK_WEEKS,
                    customSplitDays = params.customSplitDays,
                    equipmentProfile = params.equipmentProfile,
                    sessionDurationTargetMinutes = params.sessionDurationTargetMinutes,
                    exclusionExerciseIds = params.exclusionExerciseIds,
                    catalog = catalog,
                    today = today,
                ),
            )
        } catch (e: RuntimeException) {
            // require()/check() failures on values the generator doesn't support.
            return null
        }
        val byId = catalog.associateBy { it.id }
        val weeks = draft.weeks.map { week ->
            ProgramPreviewWeek(
                weekIndex = week.weekIndex,
                phase = week.phase,
                sessions = week.days.filterNot { it.isRestDay }.map { day ->
                    ProgramPreviewSession(
                        dayOfWeek = day.dayOfWeek,
                        sessionType = day.sessionType.orEmpty(),
                        exercises = day.exercises.sortedBy { it.orderIndex }.mapNotNull { pick ->
                            val exercise = byId[pick.exerciseId] ?: return@mapNotNull null
                            ProgramPreviewExercise(exercise.id, exercise.nameVi, pick.targetSets, pick.targetRepsMin, pick.targetRepsMax)
                        },
                    )
                },
                restDays = week.days.filter { it.isRestDay }.map { it.dayOfWeek },
            )
        }
        return ProgramPreview(weeks = weeks, focus = focus(weeks.firstOrNull(), byId))
    }

    /** Sets per region in [week] (primary muscles count fully, secondary ones half), scaled 0..4
     * against the most-worked region with [MuscleMapCalculator.setsLevel]. */
    fun focus(week: ProgramPreviewWeek?, byId: Map<Long, ExerciseEntity>): Map<MuscleRegion, Int> {
        if (week == null) return emptyMap()
        val load = HashMap<MuscleRegion, Double>()
        week.sessions.flatMap { it.exercises }.forEach { item ->
            val exercise = byId[item.exerciseId] ?: return@forEach
            val (primary, secondary) = MuscleMapCalculator.exerciseRegions(exercise.primaryMuscle, exercise.secondaryMuscles, exercise.muscleGroupCode)
            primary.forEach { load[it] = (load[it] ?: 0.0) + item.sets }
            secondary.forEach { load[it] = (load[it] ?: 0.0) + item.sets / 2.0 }
        }
        val max = load.values.maxOrNull() ?: return emptyMap()
        // Levels on a 0..100 integer scale so setsLevel's share thresholds apply unchanged.
        return load.mapValues { (_, sets) -> MuscleMapCalculator.setsLevel((sets / max * 100).toInt().coerceAtLeast(1), 100) }
    }
}
