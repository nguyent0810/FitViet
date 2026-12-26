package com.fitviet.app.domain.recap

import com.fitviet.app.data.local.seed.SeedExerciseNames
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MuscleGroup
import java.time.LocalDate
import java.time.LocalTime

/** Shared builders for the badge and recap tests. */
object Fx {
    const val BENCH = 1L
    const val SQUAT = 2L
    const val DEADLIFT = 3L
    const val SUMO = 4L
    const val CURL = 5L
    const val PRESS = 6L
    const val CRUNCH = 7L
    const val ROW = 8L
    const val PUSH_UP = 9L
    const val HIP_THRUST = 10L
    const val PUSHDOWN = 11L
    const val CUSTOM_BENCH = 12L

    val EXERCISES: Map<Long, ExerciseInfo> = listOf(
        ExerciseInfo(BENCH, SeedExerciseNames.BENCH_PRESS, "Barbell Bench Press", MuscleGroup.CHEST, MovementType.COMPOUND),
        ExerciseInfo(SQUAT, SeedExerciseNames.SQUAT, "Barbell Squat", MuscleGroup.LEGS, MovementType.COMPOUND),
        ExerciseInfo(DEADLIFT, SeedExerciseNames.DEADLIFT, "Barbell Deadlift", MuscleGroup.BACK, MovementType.COMPOUND),
        ExerciseInfo(SUMO, SeedExerciseNames.LEGS_SUMO_DEADLIFT, "Sumo Deadlift", MuscleGroup.LEGS, MovementType.COMPOUND),
        ExerciseInfo(CURL, "Cuốn tạ", "Curl", MuscleGroup.BICEPS, MovementType.ISOLATION),
        ExerciseInfo(PRESS, "Đẩy vai", "Press", MuscleGroup.DELTOIDS, MovementType.COMPOUND),
        ExerciseInfo(CRUNCH, "Gập bụng", "Crunch", MuscleGroup.ABS, MovementType.ISOLATION),
        ExerciseInfo(ROW, "Chèo tạ", "Row", MuscleGroup.BACK, MovementType.COMPOUND),
        ExerciseInfo(PUSH_UP, "Hít đất", "Push-up", MuscleGroup.CHEST, MovementType.COMPOUND),
        ExerciseInfo(HIP_THRUST, "Đẩy hông", "Hip thrust", MuscleGroup.GLUTEUS, MovementType.COMPOUND),
        ExerciseInfo(PUSHDOWN, "Kéo cáp tay sau", "Pushdown", MuscleGroup.TRICEPS, MovementType.ISOLATION),
        ExerciseInfo(CUSTOM_BENCH, "Đẩy ngực của tôi", "My bench", MuscleGroup.CHEST, MovementType.COMPOUND),
    ).associateBy { it.id }

    /** 2026-03-02 is a Monday. */
    val MONDAY: LocalDate = LocalDate.of(2026, 3, 2)

    private var nextKey = 1L

    fun set(exerciseId: Long = BENCH, weightKg: Double = 50.0, reps: Int = 10) = LoggedSet(exerciseId, weightKg, reps)

    fun session(
        date: LocalDate,
        sets: List<LoggedSet> = listOf(set()),
        hour: Int = 18,
        minute: Int = 0,
        durationMinutes: Int = 60,
        timeIsReal: Boolean = true,
    ): TrainedSession {
        val start = date.atTime(LocalTime.of(hour, minute))
        return TrainedSession(
            key = nextKey++,
            startedAt = start,
            completedAt = start.plusMinutes(durationMinutes.toLong()).let { if (it.toLocalDate() != date) date.atTime(23, 59) else it },
            durationSeconds = durationMinutes * 60,
            timeIsReal = timeIsReal,
            sets = sets,
        )
    }

    fun history(
        sessions: List<TrainedSession>,
        weights: List<WeightEntry> = emptyList(),
        mealDays: Set<LocalDate> = emptySet(),
        goal: Int = 3,
        streak: StreakInputs = StreakInputs(currentGoal = goal),
        allCompletedDates: List<LocalDate> = sessions.map { it.date },
    ) = TrainingHistory(
        sessions = sessions,
        exercises = EXERCISES,
        weights = weights,
        mealDays = mealDays,
        allCompletedDates = allCompletedDates,
        streak = streak,
    )

    /** One session a day from [start] for [count] days. */
    fun daily(start: LocalDate, count: Int, sets: List<LoggedSet> = listOf(set()), hour: Int = 18): List<TrainedSession> =
        (0 until count).map { session(start.plusDays(it.toLong()), sets, hour) }

    /** [perWeek] sessions (Mon, Tue, …) in each of [weeks] weeks from [firstMonday]. */
    fun weekly(firstMonday: LocalDate, weeks: Int, perWeek: Int, sets: List<LoggedSet> = listOf(set())): List<TrainedSession> =
        (0 until weeks).flatMap { w -> (0 until perWeek).map { d -> session(firstMonday.plusWeeks(w.toLong()).plusDays(d.toLong()), sets) } }
}
