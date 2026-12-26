package com.fitviet.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query

/**
 * Table-wide deletes used only by [com.fitviet.app.data.repository.SettingsRepository.resetAppData]
 * for the user-generated tables whose own feature DAOs have no "delete everything" query (they
 * never need one in normal use). Kept in one place rather than adding a rarely-used `deleteAll()`
 * to five feature DAOs — and to every test fake implementing them.
 *
 * Children are removed by `ForeignKey.CASCADE` (enforced — Room turns `foreign_keys` on):
 * `monthly_plans` -> weeks -> days -> exercises, and `user_meal_plans` -> days -> meals.
 */
@Dao
interface ResetDao {
    @Query("DELETE FROM reminders")
    suspend fun deleteAllReminders()

    @Query("DELETE FROM monthly_plans")
    suspend fun deleteAllMonthlyPlans()

    /** User-authored custom splits. `monthly_plans.customSplitTemplateId` is `SET_NULL`, but the
     * plans are deleted first anyway. */
    @Query("DELETE FROM split_templates")
    suspend fun deleteAllSplitTemplates()

    @Query("DELETE FROM user_meal_plans")
    suspend fun deleteAllUserMealPlans()

    @Query("DELETE FROM favorite_recipes")
    suspend fun deleteAllFavoriteRecipes()

    /** v28 saved workouts; their exercises go by cascade. */
    @Query("DELETE FROM workout_templates")
    suspend fun deleteAllWorkoutTemplates()

    /** v28 user-created exercises (seed rows stay). Run after sessions, plans and templates. */
    @Query("DELETE FROM exercises WHERE isCustom = 1")
    suspend fun deleteAllCustomExercises()

    /** v28 user-added foods; seed foods stay but lose their favourite/recent marks. */
    @Query("DELETE FROM foods WHERE source != 'SEED'")
    suspend fun deleteAllUserFoods()

    @Query("UPDATE foods SET isFavorite = 0, lastUsedAt = NULL WHERE isFavorite = 1 OR lastUsedAt IS NOT NULL")
    suspend fun clearFoodUsage()

    /** Already covered by `workout_sessions`' cascade; explicit so a reset never depends on it. */
    @Query("DELETE FROM set_logs")
    suspend fun deleteAllSetLogs()
}
