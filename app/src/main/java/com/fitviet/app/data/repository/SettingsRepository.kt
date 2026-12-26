package com.fitviet.app.data.repository

import androidx.room.withTransaction
import com.fitviet.app.data.local.FitVietDatabase
import com.fitviet.app.data.local.dao.CommunityPostDao
import com.fitviet.app.data.local.dao.MealDao
import com.fitviet.app.data.local.dao.MeasurementDao
import com.fitviet.app.data.local.dao.ResetDao
import com.fitviet.app.data.local.dao.SettingsDao
import com.fitviet.app.data.local.dao.WorkoutSessionDao
import com.fitviet.app.data.local.entity.SettingsEntity

/** Backs the new `ui/settings/SettingsScreen.kt` (feature #6, Gate 37) — a distinct feature area
 * from [ProfileRepository], which owns profile-identity/measurement concerns. */
class SettingsRepository(
    private val database: FitVietDatabase,
    private val workoutSessionDao: WorkoutSessionDao,
    private val mealDao: MealDao,
    private val measurementDao: MeasurementDao,
    private val settingsDao: SettingsDao,
    private val communityPostDao: CommunityPostDao,
    // Defaulted so the one construction site (AppContainer) doesn't have to change for what is an
    // implementation detail of resetAppData() — tests can still pass a fake.
    private val resetDao: ResetDao = database.resetDao(),
) {
    /**
     * The destructive "Đặt lại ứng dụng" (reset app) action.
     *
     * **Clears** (everything the user created): all workout sessions and their set logs, all logged
     * meals, all body measurements, workout reminders, generated monthly plans (with their
     * weeks/days/exercises) and custom splits, saved meal plans (with their days/meals), favourite
     * recipes, every setting — including `onboardingCompleted`, so the app returns to onboarding on
     * next launch, and the display name/avatar/language/unit/rest-time choices all revert to their
     * defaults — and (Gate 6b) `community_posts`: the previous exclusion here said to "revisit once Gate 40/41 add a
     * real user-post-creation flow," which they did, so a reset now also clears the user's own
     * shared workouts (and any Gate 6c composer text) rather than leaving them snapshotted under a
     * display name the reset just erased. Safe to clear unconditionally including the 3 seeded demo
     * posts — `DatabaseSeeder.seedMissingCommunityPosts()` re-inserts them on next launch.
     *
     * **Does NOT clear** (this app's static content library, not user data): `programs`,
     * `program_days`, `program_exercises`, `exercises`, `foods`, `recipes` (+ ingredients/variants),
     * `meal_plan_templates`. Known limit: a program the user *imported* lives in `programs` with
     * nothing marking it as theirs, so it survives a reset alongside the built-in ones.
     *
     * Reminders are rows here but also alarms outside the database — the caller
     * (`SettingsViewModel.confirmReset`) re-syncs them via `RemindersRepository.rescheduleAll()`.
     *
     * All-or-nothing via a transaction — a partial reset (e.g. sessions cleared but settings still
     * showing the old state) would be worse than either fully succeeding or fully failing.
     */
    suspend fun resetAppData() {
        database.withTransaction {
            resetDao.deleteAllSetLogs()
            workoutSessionDao.deleteAll()
            mealDao.deleteAll()
            measurementDao.deleteAll()
            communityPostDao.deleteAll()
            resetDao.deleteAllReminders()
            // Before the settings row is rewritten: `settings.activeMonthlyPlanId` points here
            // (SET_NULL), as does `workout_sessions.monthlyPlanDayId` (already gone above).
            resetDao.deleteAllMonthlyPlans()
            resetDao.deleteAllSplitTemplates()
            resetDao.deleteAllUserMealPlans()
            resetDao.deleteAllFavoriteRecipes()
            resetDao.deleteAllWorkoutTemplates()
            resetDao.deleteAllCustomExercises()
            resetDao.deleteAllUserFoods()
            resetDao.clearFoodUsage()
            settingsDao.upsert(SettingsEntity())
        }
    }
}
