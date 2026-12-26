package com.fitviet.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.fitviet.app.data.local.entity.MonthlyPlanExerciseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MonthlyPlanExerciseDao {
    @Query("SELECT * FROM monthly_plan_exercises WHERE monthlyPlanDayId = :monthlyPlanDayId AND deletedAt IS NULL ORDER BY orderIndex")
    fun observeForDay(monthlyPlanDayId: Long): Flow<List<MonthlyPlanExerciseEntity>>

    @Query("SELECT * FROM monthly_plan_exercises WHERE monthlyPlanDayId = :monthlyPlanDayId AND deletedAt IS NULL ORDER BY orderIndex")
    suspend fun getForDay(monthlyPlanDayId: Long): List<MonthlyPlanExerciseEntity>

    @Query("SELECT * FROM monthly_plan_exercises WHERE id = :id AND deletedAt IS NULL")
    suspend fun getById(id: Long): MonthlyPlanExerciseEntity?

    /** The PR-integration hook's target: every not-yet-locked row for [exerciseId] within the
     * current plan, so a fresh PR can bump future weeks without touching completed history. Lock
     * status itself is checked by the repository (via `workout_sessions.monthlyPlanDayId`), not
     * here — this just narrows by plan + exercise. */
    @Query(
        """
        SELECT e.* FROM monthly_plan_exercises e
        INNER JOIN monthly_plan_days d ON d.id = e.monthlyPlanDayId
        INNER JOIN monthly_plan_weeks w ON w.id = d.monthlyPlanWeekId
        WHERE w.monthlyPlanId = :monthlyPlanId AND e.exerciseId = :exerciseId
            AND e.deletedAt IS NULL AND d.deletedAt IS NULL AND w.deletedAt IS NULL
        """,
    )
    suspend fun getForPlanAndExercise(monthlyPlanId: Long, exerciseId: Long): List<MonthlyPlanExerciseEntity>

    @Insert
    suspend fun insertAll(exercises: List<MonthlyPlanExerciseEntity>)

    @Update
    suspend fun update(exercise: MonthlyPlanExerciseEntity)

    /** P1-12 — removing exercises from a plan day (swap, regenerate) is a soft delete. */
    @Query("UPDATE monthly_plan_exercises SET deletedAt = :nowMillis, updatedAt = :nowMillis WHERE id IN (:ids) AND deletedAt IS NULL")
    suspend fun softDeleteByIds(ids: List<Long>, nowMillis: Long)

    @Query("UPDATE monthly_plan_exercises SET deletedAt = :nowMillis, updatedAt = :nowMillis WHERE monthlyPlanDayId = :monthlyPlanDayId AND deletedAt IS NULL")
    suspend fun softDeleteForDay(monthlyPlanDayId: Long, nowMillis: Long)
}
