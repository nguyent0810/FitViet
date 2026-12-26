package com.fitviet.app.data.repository

import androidx.room.withTransaction
import com.fitviet.app.data.local.FitVietDatabase
import com.fitviet.app.data.local.dao.CommunityPostDao
import com.fitviet.app.data.local.dao.MealDao
import com.fitviet.app.data.local.dao.MeasurementDao
import com.fitviet.app.data.local.dao.ProgressPhotoDao
import com.fitviet.app.data.local.dao.ResetDao
import com.fitviet.app.data.local.dao.SettingsDao
import com.fitviet.app.data.local.dao.WorkoutSessionDao
import com.fitviet.app.data.local.entity.SettingsEntity
import com.fitviet.app.data.photos.PhotoFileStore
import com.fitviet.app.health.HealthSyncState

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
    /** P1-9 — progress photos: rows here, image files in [photoFiles]. */
    private val progressPhotoDao: ProgressPhotoDao = database.progressPhotoDao(),
    private val photoFiles: PhotoFileStore? = null,
    /** P1-10 — the device's Health Connect link; a reset turns it off. */
    private val healthSyncState: HealthSyncState? = null,
    /** State kept in SharedPreferences rather than Room (week streak, weight-gain goal); run after
     * the database reset commits. */
    private val preferenceResets: List<() -> Unit> = emptyList(),
) {
    /**
     * The destructive "Đặt lại ứng dụng" (reset app) action.
     *
     * **Clears** (everything the user created): all workout sessions and their set logs, all logged
     * meals, all body measurements, workout reminders, generated monthly plans (with their
     * weeks/days/exercises) and custom splits, saved meal plans (with their days/meals), favourite
     * recipes, progress photos (rows and image files, P1-9), the Health Connect link (P1-10), every setting — including `onboardingCompleted`, so the app returns to onboarding on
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
            progressPhotoDao.deleteAll()
            settingsDao.upsert(SettingsEntity())
        }
        // Files after the transaction committed: a rolled-back reset must not have deleted photos
        // whose rows survived. A failure here leaves orphan files, removed by the next start's sweep.
        photoFiles?.deleteAll()
        // Health Connect: switch off and forget the sync position. Records already written stay in
        // Health Connect, which is where the user manages (or deletes) them.
        healthSyncState?.clear()
        preferenceResets.forEach { it() }
    }
}
