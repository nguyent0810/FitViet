package com.fitviet.app.domain.recap

import com.fitviet.app.domain.GoalChange
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.StreakPause
import java.time.LocalDate
import java.time.LocalDateTime

/** One counted set (done, not a warm-up) of a finished session. */
data class LoggedSet(val exerciseId: Long, val weightKg: Double, val reps: Int) {
    val volumeKg: Double get() = weightKg * reps
}

/**
 * One finished workout session with its counted sets, already resolved to local date-times by the
 * repository. [timeIsReal] is false for sessions logged after the fact or imported (their clock time
 * is a guess), so time-of-day rules ignore them.
 */
data class TrainedSession(
    val key: Long,
    val startedAt: LocalDateTime,
    val completedAt: LocalDateTime,
    val durationSeconds: Int,
    val timeIsReal: Boolean,
    val sets: List<LoggedSet>,
) {
    val date: LocalDate get() = completedAt.toLocalDate()
    val volumeKg: Double get() = sets.sumOf { it.volumeKg }
    val reps: Int get() = sets.sumOf { it.reps }

    /** "Tập thật": at least one counted set was logged. An empty finished session proves nothing. */
    val isReal: Boolean get() = sets.isNotEmpty()
}

/** What the recap and badges need to know about an exercise. */
data class ExerciseInfo(
    val id: Long,
    val nameVi: String,
    val nameEn: String,
    val muscleGroup: MuscleGroup?,
    val movementType: MovementType?,
)

/** A body-weight check-in. */
data class WeightEntry(val date: LocalDate, val weightKg: Double)

/** Inputs of the week streak, so badges and recaps agree with Home and Progress (W1-C). */
data class StreakInputs(
    val currentGoal: Int,
    val goals: List<GoalChange> = emptyList(),
    val pauses: List<StreakPause> = emptyList(),
)

/**
 * Everything the user really logged, read once and shared by [RecapEngine] and the achievement
 * engine. Pure data: the repository builds it from Room and preferences.
 *
 * [allCompletedDates] has one entry per finished session (including empty ones) because that is what
 * the week streak counts; [sessions] keeps only real sessions, sorted by completion time.
 */
data class TrainingHistory(
    val sessions: List<TrainedSession>,
    val exercises: Map<Long, ExerciseInfo>,
    val weights: List<WeightEntry> = emptyList(),
    val mealDays: Set<LocalDate> = emptySet(),
    val allCompletedDates: List<LocalDate> = sessions.map { it.date },
    val streak: StreakInputs = StreakInputs(currentGoal = 3),
) {
    val realSessions: List<TrainedSession> by lazy { sessions.filter { it.isReal }.sortedBy { it.completedAt } }

    /** Body weight on [date]: the last check-in on or before it, else the first one within 30 days
     * after (a lifter who weighs in a week after a PR still gets a fair ratio). Null without any. */
    fun bodyWeightOn(date: LocalDate): Double? {
        val sorted = sortedWeights
        val before = sorted.lastOrNull { !it.date.isAfter(date) }
        if (before != null) return before.weightKg
        return sorted.firstOrNull { !it.date.isAfter(date.plusDays(30)) }?.weightKg
    }

    private val sortedWeights: List<WeightEntry> by lazy { weights.filter { it.weightKg > 0 }.sortedBy { it.date } }

    companion object {
        val EMPTY = TrainingHistory(sessions = emptyList(), exercises = emptyMap())
    }
}

/** A personal record: the day's best weight on an exercise beat every earlier day's best. */
data class PrEvent(val exerciseId: Long, val date: LocalDate, val weightKg: Double, val previousBestKg: Double) {
    val gainKg: Double get() = weightKg - previousBestKg
}

/**
 * Rebuilds PR events from raw history with the same rule as
 * [com.fitviet.app.domain.PersonalRecordCalculator.countInWindow]: one best weight per exercise per
 * day, a day counts when it beats every earlier day, and an exercise's first day never counts (there
 * was nothing to beat). Bodyweight sets (0 kg) set a baseline but a 0 kg day never "beats" anything.
 */
object PrEvents {
    fun from(sessions: List<TrainedSession>): List<PrEvent> {
        val bestByExerciseDay = HashMap<Long, MutableMap<LocalDate, Double>>()
        for (session in sessions) {
            if (!session.isReal) continue
            for (set in session.sets) {
                val days = bestByExerciseDay.getOrPut(set.exerciseId) { HashMap() }
                val current = days[session.date]
                if (current == null || set.weightKg > current) days[session.date] = set.weightKg
            }
        }
        val events = ArrayList<PrEvent>()
        for ((exerciseId, days) in bestByExerciseDay) {
            var runningMax = 0.0
            var hasBaseline = false
            for (date in days.keys.sorted()) {
                val dayMax = days.getValue(date)
                if (dayMax > runningMax) {
                    if (hasBaseline) events += PrEvent(exerciseId, date, dayMax, runningMax)
                    runningMax = dayMax
                }
                hasBaseline = true
            }
        }
        return events.sortedWith(compareBy({ it.date }, { it.exerciseId }))
    }
}
