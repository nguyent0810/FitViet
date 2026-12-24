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

    /** Already covered by `workout_sessions`' cascade; explicit so a reset never depends on it. */
    @Query("DELETE FROM set_logs")
    suspend fun deleteAllSetLogs()
}
