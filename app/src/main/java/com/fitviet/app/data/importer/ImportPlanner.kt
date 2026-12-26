package com.fitviet.app.data.importer

import com.fitviet.app.data.local.entity.SetLogEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.WorkoutSessionSource
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

/** What to do with every set of one imported exercise name. */
sealed interface ExerciseChoice {
    data class Library(val exerciseId: Long) : ExerciseChoice

    /** Create the user's own exercise with the imported name. */
    data object CreateCustom : ExerciseChoice

    /** Leave this exercise's sets out. */
    data object Skip : ExerciseChoice
}

/** One distinct exercise name in the file, for the review step. */
data class ImportReviewItem(val name: String, val setCount: Int, val match: ExerciseMatch) {
    val needsReview: Boolean get() = match !is ExerciseMatch.Exact
}

data class PlannedSession(val session: WorkoutSessionEntity, val sets: List<SetLogEntity>)

data class ImportBatch(
    val sessions: List<PlannedSession>,
    /** Workouts already in FitViet from an earlier import of the same file. */
    val duplicates: Int,
    /** Workouts left with no sets after skipping exercises. */
    val emptyWorkouts: Int,
) {
    val setCount: Int get() = sessions.sumOf { it.sets.size }
}

/**
 * W3-G — the pure half of the import: review list, default choices, de-duplication keys, and the
 * rows to insert. Imported workouts become ordinary finished sessions with source
 * [WorkoutSessionSource.BACKDATED] (logged after the fact), so every stat, PR and chart picks them up.
 *
 * Importing the same file twice adds nothing the second time: a session's uuid is derived from the
 * source app, start time and title ([sessionUuid]), and sessions whose uuid already exists are skipped.
 */
object ImportPlanner {
    const val LB_TO_KG = 0.45359237

    fun reviewItems(parsed: ParsedImport, matcher: ExerciseMatcher): List<ImportReviewItem> {
        val counts = LinkedHashMap<String, Int>()
        parsed.workouts.forEach { w -> w.exercises.forEach { e -> counts[e.name] = (counts[e.name] ?: 0) + e.sets.size } }
        return counts.map { (name, count) -> ImportReviewItem(name, count, matcher.match(name)) }
            .sortedWith(compareByDescending<ImportReviewItem> { it.needsReview }.thenByDescending { it.setCount }.thenBy { it.name })
    }

    fun defaultChoice(match: ExerciseMatch): ExerciseChoice = when (match) {
        is ExerciseMatch.Exact -> ExerciseChoice.Library(match.exerciseId)
        is ExerciseMatch.Suggested -> ExerciseChoice.Library(match.exerciseId)
        ExerciseMatch.None -> ExerciseChoice.CreateCustom
    }

    fun sessionUuid(source: ImportSourceApp, workout: ImportedWorkout): String =
        UUID.nameUUIDFromBytes("fitviet-import:${source.name}:${workout.startedAt}:${workout.title.trim()}".toByteArray()).toString()

    private fun setUuid(sessionUuid: String, exerciseIndex: Int, setIndex: Int): String =
        UUID.nameUUIDFromBytes("$sessionUuid:$exerciseIndex:$setIndex".toByteArray()).toString()

    fun toKg(weight: Double?, unit: WeightUnit): Double {
        if (weight == null) return 0.0
        val kg = if (unit == WeightUnit.LB) weight * LB_TO_KG else weight
        return BigDecimal.valueOf(kg).setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    /**
     * Builds the rows to insert. [exerciseIds] maps every imported name whose choice is not Skip
     * to a library id (custom exercises already created). Set rows carry `sessionId = 0`; the
     * caller fills in the id after inserting the session.
     */
    fun build(
        parsed: ParsedImport,
        unit: WeightUnit,
        exerciseIds: Map<String, Long>,
        existingSessionUuids: Set<String>,
        defaultTitle: String,
        nowMillis: Long,
    ): ImportBatch {
        val sessions = ArrayList<PlannedSession>()
        var duplicates = 0
        var empty = 0
        for (workout in parsed.workouts) {
            val uuid = sessionUuid(parsed.source, workout)
            if (uuid in existingSessionUuids) {
                duplicates++
                continue
            }
            val sets = ArrayList<SetLogEntity>()
            var order = 0
            workout.exercises.forEachIndexed { exerciseIndex, exercise ->
                val exerciseId = exerciseIds[exercise.name] ?: return@forEachIndexed
                exercise.sets.forEachIndexed { setIndex, set ->
                    sets += SetLogEntity(
                        sessionId = 0,
                        exerciseId = exerciseId,
                        exerciseOrder = order,
                        setIndex = setIndex,
                        weightKg = toKg(set.weight, unit),
                        reps = set.reps,
                        isDone = true,
                        isWarmup = set.isWarmup,
                        setType = if (set.isWarmup) "WARMUP" else "NORMAL",
                        uuid = setUuid(uuid, exerciseIndex, setIndex),
                        updatedAt = nowMillis,
                    )
                }
                order++
            }
            if (sets.isEmpty()) {
                empty++
                continue
            }
            val completedAt = workout.endedAt?.takeIf { it >= workout.startedAt }
                ?: (workout.startedAt + workout.durationSeconds * 1000L)
            sessions += PlannedSession(
                session = WorkoutSessionEntity(
                    dayLabel = workout.title.trim().ifEmpty { defaultTitle },
                    startedAt = workout.startedAt,
                    completedAt = completedAt,
                    totalVolumeKg = sets.filterNot { it.isWarmup }.sumOf { it.weightKg * it.reps },
                    durationSeconds = workout.durationSeconds.takeIf { it > 0 } ?: ((completedAt - workout.startedAt) / 1000).toInt(),
                    source = WorkoutSessionSource.BACKDATED.name,
                    notes = workout.notes,
                    uuid = uuid,
                    updatedAt = nowMillis,
                ),
                sets = sets,
            )
        }
        return ImportBatch(sessions, duplicates, empty)
    }

    /** A best guess for a new custom exercise's muscle group from its English name; the user can
     * edit it later in the library. */
    fun guessMuscleGroup(name: String): MuscleGroup {
        val t = ExerciseMatcher.tokens(name)
        fun any(vararg words: String) = words.any { it in t }
        return when {
            any("curl") && !any("leg", "wrist", "hamstring") -> MuscleGroup.BICEPS
            any("triceps", "pushdown", "skullcrusher", "kickback", "dip") -> MuscleGroup.TRICEPS
            any("wrist", "forearm", "grip") -> MuscleGroup.FOREARM
            any("hip", "glute", "thrust", "bridge") -> MuscleGroup.GLUTEUS
            any("squat", "leg", "lunge", "calf", "hamstring", "quad", "stepup") -> MuscleGroup.LEGS
            any("bench", "chest", "fly", "pec", "pushup") -> MuscleGroup.CHEST
            any("row", "pulldown", "pullup", "chinup", "deadlift", "shrug", "lat") -> MuscleGroup.BACK
            any("shoulder", "overhead", "lateral", "delt", "raise", "military", "arnold") -> MuscleGroup.DELTOIDS
            any("crunch", "plank", "ab", "situp", "twist", "core") -> MuscleGroup.ABS
            any("run", "row", "bike", "cycling", "elliptical", "walk", "jump") -> MuscleGroup.CARDIO
            else -> MuscleGroup.FUNCTIONAL
        }
    }
}
