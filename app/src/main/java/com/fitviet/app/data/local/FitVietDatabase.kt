package com.fitviet.app.data.local

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fitviet.app.data.backup.RestoreStaging
import com.fitviet.app.data.local.seed.SharedPreferencesSeedStampStore
import com.fitviet.app.data.local.dao.CommunityPostDao
import com.fitviet.app.data.local.dao.ExerciseDao
import com.fitviet.app.data.local.dao.FavoriteRecipeDao
import com.fitviet.app.data.local.dao.FoodDao
import com.fitviet.app.data.local.dao.MealDao
import com.fitviet.app.data.local.dao.MealPlanDayDao
import com.fitviet.app.data.local.dao.MealPlanMealDao
import com.fitviet.app.data.local.dao.MealPlanTemplateDao
import com.fitviet.app.data.local.dao.MeasurementDao
import com.fitviet.app.data.local.dao.MonthlyPlanDao
import com.fitviet.app.data.local.dao.MonthlyPlanDayDao
import com.fitviet.app.data.local.dao.MonthlyPlanExerciseDao
import com.fitviet.app.data.local.dao.MonthlyPlanWeekDao
import com.fitviet.app.data.local.dao.ProgramDao
import com.fitviet.app.data.local.dao.ProgramDayDao
import com.fitviet.app.data.local.dao.ProgramExerciseDao
import com.fitviet.app.data.local.dao.ProgressPhotoDao
import com.fitviet.app.data.local.dao.RecipeDao
import com.fitviet.app.data.local.dao.RecipeIngredientDao
import com.fitviet.app.data.local.dao.RecipeVariantDao
import com.fitviet.app.data.local.dao.ReminderDao
import com.fitviet.app.data.local.dao.ResetDao
import com.fitviet.app.data.local.dao.SetLogDao
import com.fitviet.app.data.local.dao.SettingsDao
import com.fitviet.app.data.local.dao.SplitTemplateDao
import com.fitviet.app.data.local.dao.UserMealPlanDao
import com.fitviet.app.data.local.dao.WorkoutSessionDao
import com.fitviet.app.data.local.dao.WorkoutTemplateDao
import com.fitviet.app.data.local.entity.CommunityPostEntity
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.entity.FavoriteRecipeEntity
import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.data.local.entity.MealPlanDayEntity
import com.fitviet.app.data.local.entity.MealPlanMealEntity
import com.fitviet.app.data.local.entity.MealPlanTemplateEntity
import com.fitviet.app.data.local.entity.MeasurementEntity
import com.fitviet.app.data.local.entity.MonthlyPlanDayEntity
import com.fitviet.app.data.local.entity.MonthlyPlanEntity
import com.fitviet.app.data.local.entity.MonthlyPlanExerciseEntity
import com.fitviet.app.data.local.entity.MonthlyPlanWeekEntity
import com.fitviet.app.data.local.entity.ProgramDayEntity
import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.data.local.entity.ProgramExerciseEntity
import com.fitviet.app.data.local.entity.ProgressPhotoEntity
import com.fitviet.app.data.local.entity.RecipeEntity
import com.fitviet.app.data.local.entity.RecipeIngredientEntity
import com.fitviet.app.data.local.entity.RecipeVariantEntity
import com.fitviet.app.data.local.entity.ReminderEntity
import com.fitviet.app.data.local.entity.SetLogEntity
import com.fitviet.app.data.local.entity.SettingsEntity
import com.fitviet.app.data.local.entity.SplitTemplateEntity
import com.fitviet.app.data.local.entity.UserMealPlanEntity
import com.fitviet.app.data.local.entity.WorkoutSessionEntity
import com.fitviet.app.data.local.entity.WorkoutTemplateEntity
import com.fitviet.app.data.local.entity.WorkoutTemplateExerciseEntity

@Database(
    entities = [
        ProgramEntity::class,
        ProgramDayEntity::class,
        ProgramExerciseEntity::class,
        ExerciseEntity::class,
        WorkoutSessionEntity::class,
        SetLogEntity::class,
        MealEntity::class,
        MeasurementEntity::class,
        SettingsEntity::class,
        CommunityPostEntity::class,
        FoodEntity::class,
        ReminderEntity::class,
        MonthlyPlanEntity::class,
        MonthlyPlanWeekEntity::class,
        MonthlyPlanDayEntity::class,
        MonthlyPlanExerciseEntity::class,
        SplitTemplateEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        RecipeVariantEntity::class,
        MealPlanTemplateEntity::class,
        UserMealPlanEntity::class,
        MealPlanDayEntity::class,
        MealPlanMealEntity::class,
        FavoriteRecipeEntity::class,
        WorkoutTemplateEntity::class,
        WorkoutTemplateExerciseEntity::class,
        ProgressPhotoEntity::class,
    ],
    // MIGRATION POLICY (schema v24 onwards): v23 is the last version whose upgrade path was "wipe
    // and reseed". From v23 on, EVERY schema change bumps SCHEMA_VERSION *and* ships a real
    // `Migration` registered in `build()` below — the user's training history must survive app
    // updates. The exported schema JSON (`app/schemas/`, see `room.schemaLocation` in
    // app/build.gradle.kts) is checked in so each migration can be diffed/tested against the exact
    // previous shape. Only databases older than v23 (pre-release builds, never shipped with data
    // worth keeping) still fall back to a destructive rebuild. A downgrade (a database written by a
    // newer app) is never wiped: see DatabaseCompatibility and MainActivity's update screen.
    //
    // History of the pre-v24, destructive-only era (kept for context):
    // Bump this on every schema change, pre-release — see fallbackToDestructiveMigration() below.
    // Gate 15 raised this from 1 to 2 (new program_days/program_exercises tables, new columns on
    // exercises/settings): a real device already running an earlier version's build has a stored
    // schema identity hash that no longer matches, which Room refuses to open without either this
    // version bump or an explicit Migration. There are no shipped installs to preserve data for
    // yet, so destructive fallback (wipe + reseed from scratch) is the correct, simplest policy —
    // not a real Migration, which would be premature complexity pre-release.
    // Gate 23 raised this from 3 to 4: the table shape didn't change, but MuscleGroup's enum
    // constants were renamed/split (SHOULDERS->DELTOIDS, ARMS->BICEPS/TRICEPS, CORE->ABS) and
    // exercises.muscleGroupCode stores the enum's raw name string with no TypeConverter — a device
    // that already seeded the old codes needs a forced wipe+reseed or those rows would silently
    // drop out of the muscle-workload chart (unrecognized codes are excluded, not migrated).
    // Gate 19 raised this from 2 to 3: new `showRecommendationCard`/`showMuscleBalanceCard`/
    // `showNutritionCard` columns on `settings` (per-widget dashboard visibility toggles).
    // Gate 25 raised this from 4 to 5: new `foods` table, plus a new `difficultyCode` column on
    // `exercises` (same rationale as Gate 23 — a device already running an earlier version needs a
    // forced recreate to pick up the new column at all, Room won't add it in place).
    // Gate 35 raised this from 5 to 6: new `displayName`/`avatarId` columns on `settings`.
    // Gate 38 raised this from 6 to 7: new `reminders` table.
    // Gate 39 raised this from 7 to 8: new `selectedDaysPerWeek` column on `settings`.
    // Gate 40 raised this from 8 to 9: 5 new nullable workout-share columns on `community_posts`.
    // Gate 44 raised this from 9 to 10: new `involvementPercents` column on `exercises` (reuses
    // Gate 38's List<Int> Converters pair — no new converter needed).
    // Gate 47 raised this from 10 to 11: new nullable `supersetGroup` column on
    // `program_exercises`.
    // Gate 48 raised this from 11 to 12: new `hasSeenSupersetHint` column on `settings`.
    // Post-Gate-48 audit pass raised this from 12 to 13: new `label` column on `reminders`
    // (missing per the Tier 1 mockup — a workout-day description shown under the time/days row).
    // "Hit & Run" (Gate 63+) raised this from 13 to 14: 5 new tables (`monthly_plans`,
    // `monthly_plan_weeks`, `monthly_plan_days`, `monthly_plan_exercises`, `split_templates`) for
    // the one-tap generated multi-week plan, plus new `monthlyPlanDayId` column on
    // `workout_sessions` and new `activeMonthlyPlanId`/`skipWorkoutPreview` columns on `settings`.
    // Nutrition Gate B1 raised this from 14 to 15: new `normalizedName`/`servingSizeG`/
    // `servingUnit`/`fiberG`/`tags`/`source` columns on `foods` (real Recipe/MealPlan backend
    // foundation — `foods` becomes the shared ingredient catalog, not just the Handbook's
    // read-only reference list).
    // Nutrition Gate B2 raised this from 15 to 16: 3 new tables (`recipes`, `recipe_ingredients`,
    // `recipe_variants`) — a recipe's nutrition is always computed from its ingredient rows
    // (see RecipeNutritionCalculator), never hardcoded.
    // Nutrition Gate B5 raised this from 16 to 17: new `meal_plan_templates` table — curated
    // starter meal plans stored in the database, not hardcoded in UI.
    // Nutrition Gate B6 raised this from 17 to 18: 4 new tables (`user_meal_plans`,
    // `meal_plan_days`, `meal_plan_meals`, `favorite_recipes`) — a user's saved/generated plan and
    // favorites, no `userId` column (single local user).
    // Gate D4 raised this from 18 to 19: new `lastCelebratedStreakDays` column on `settings`.
    // Gate E7 raised this from 19 to 20: table shape unchanged, but `foods.category`'s seeded
    // VALUES were recategorized from a macro-nutrient taxonomy to real ingredient types — same
    // "content-only but a device already seeded needs a forced wipe+reseed" case as Gate 23's
    // MuscleGroup rename above, since DatabaseSeeder.seedMissingFoods() only backfills by name and
    // never repairs an existing row's category.
    // "Hit & Run" redesign Gate 1b raised this from 20 to 21: `settings.selectedGoal`/`selectedLevel`
    // /`selectedSplit` retyped from positional `Int` indices to each enum's own `.name` string (see
    // SettingsEntity's doc comment — a resized/reordered onboarding option list would otherwise
    // silently reinterpret every already-stored index), plus a new `settings.equipmentProfile`
    // column. Batched as one gate/one wipe per the redesign's own decision record, rather than
    // bumping separately for each schema need the redesign turns out to have.
    // "Hit & Run" redesign Gate 2b raised this from 21 to 22: collapsed the two parallel "active
    // plan" systems into one — dropped `settings.activeProgramId` (ProgramEntity has no more
    // "active" concept, it's read-only generation input now) and `settings.skipWorkoutPreview`
    // (its only two honoring call sites were both retired this gate; the one remaining
    // WorkoutPreview entry point, a program's optional "Xem trước" link, never honored it even
    // before this gate). Also removes `settings`' foreign key to `programs`.
    // "Hit & Run" redesign Gate 6b raised this from 22 to 23: dropped `community_posts.programTitle`
    // (write-only since Gate 2b — the only writer path was removed then, and its one reader was
    // deleted in Gate 6a) and added a new nullable `community_posts.category` column (the share
    // composer's category-pill tag, distinct from `postType` — see CommunityPostEntity's own doc).
    // v24 (first non-destructive bump — see MIGRATION_23_24): new `settings.restSeconds` column,
    // the user's chosen rest time between sets.
    // v25 (MIGRATION_24_25): new nullable `community_posts.createdAtMillis` column.
    // v26 (MIGRATION_25_26): new `settings.ascendingSets` column.
    // v27 (MIGRATION_26_27): `workout_sessions.endedEarly`, the body profile + nutrition target
    // columns on `settings`, and removal of empty open sessions.
    // v28 (MIGRATION_27_28): sync readiness (uuid/updatedAt/deletedAt + soft delete, see SyncSchema),
    // warm-up sets, free/backdated sessions, workout templates, custom exercises, free-form food
    // logging, more body measurements, progress photos and hot-path indexes.
    version = FitVietDatabase.SCHEMA_VERSION,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class FitVietDatabase : RoomDatabase() {
    abstract fun programDao(): ProgramDao
    abstract fun programDayDao(): ProgramDayDao
    abstract fun programExerciseDao(): ProgramExerciseDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun setLogDao(): SetLogDao
    abstract fun mealDao(): MealDao
    abstract fun measurementDao(): MeasurementDao
    abstract fun settingsDao(): SettingsDao
    abstract fun communityPostDao(): CommunityPostDao
    abstract fun foodDao(): FoodDao
    abstract fun reminderDao(): ReminderDao
    abstract fun monthlyPlanDao(): MonthlyPlanDao
    abstract fun monthlyPlanWeekDao(): MonthlyPlanWeekDao
    abstract fun monthlyPlanDayDao(): MonthlyPlanDayDao
    abstract fun monthlyPlanExerciseDao(): MonthlyPlanExerciseDao
    abstract fun splitTemplateDao(): SplitTemplateDao
    abstract fun recipeDao(): RecipeDao
    abstract fun recipeIngredientDao(): RecipeIngredientDao
    abstract fun recipeVariantDao(): RecipeVariantDao
    abstract fun mealPlanTemplateDao(): MealPlanTemplateDao
    abstract fun userMealPlanDao(): UserMealPlanDao
    abstract fun mealPlanDayDao(): MealPlanDayDao
    abstract fun mealPlanMealDao(): MealPlanMealDao
    abstract fun favoriteRecipeDao(): FavoriteRecipeDao
    abstract fun resetDao(): ResetDao
    abstract fun workoutTemplateDao(): WorkoutTemplateDao
    abstract fun progressPhotoDao(): ProgressPhotoDao

    companion object {
        const val DATABASE_NAME = "fitviet.db"

        /** The single source of truth for the schema version — used by the `@Database` annotation
         * above and by [com.fitviet.app.data.backup.BackupManager] to reject backups written by a
         * newer app. Bumping it requires a new `Migration` (see the policy comment above). */
        const val SCHEMA_VERSION = 30

        /** The oldest version a real [Migration] chain exists from. Anything older is rebuilt
         * destructively; a backup older than this is refused rather than silently wiped. */
        const val OLDEST_MIGRATABLE_VERSION = 23

        private const val TAG = "FitVietDatabase"

        /** v23 -> v24: adds `settings.restSeconds`. The SQL default (60) must stay equal to
         * `SettingsEntity.DEFAULT_REST_SECONDS` so a migrated row and a freshly created one agree. */
        val MIGRATION_23_24: Migration = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE settings ADD COLUMN restSeconds INTEGER NOT NULL DEFAULT 60")
            }
        }

        /** v24 -> v25: adds `community_posts.createdAtMillis`. Posts the user already shared (postType
         * 3, `CommunityPostType.WORKOUT_SHARE`) had "just now" stored as fixed text; their time is
         * recovered from the workout session they were made from, which has the same duration and
         * volume, or left unknown when that session is gone. */
        val MIGRATION_24_25: Migration = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE community_posts ADD COLUMN createdAtMillis INTEGER")
                db.execSQL(
                    """
                    UPDATE community_posts SET timeLabel = '', createdAtMillis = (
                        SELECT MAX(s.completedAt) FROM workout_sessions s
                        WHERE s.durationSeconds = community_posts.durationSeconds
                        AND s.totalVolumeKg = community_posts.totalVolumeKg
                    ) WHERE postType = 3
                    """.trimIndent(),
                )
            }
        }

        /** v25 -> v26: adds `settings.ascendingSets`, off for everyone who already uses the app. */
        val MIGRATION_25_26: Migration = object : Migration(25, 26) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE settings ADD COLUMN ascendingSets INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Deletes open sessions with no logged set. Before v27 a session row was inserted the moment
         * the workout screen opened, so every open-and-leave left one of these behind. Shared by
         * [MIGRATION_26_27] and the start-up cleanup in `RoomWorkoutRepository.closeStaleSessions`. */
        const val DELETE_EMPTY_OPEN_SESSIONS_SQL =
            "DELETE FROM workout_sessions WHERE completedAt IS NULL " +
                "AND NOT EXISTS (SELECT 1 FROM set_logs l WHERE l.sessionId = workout_sessions.id)"

        /** v26 -> v27: `workout_sessions.endedEarly` (sessions closed automatically, P0-2), the body
         * profile and computed nutrition targets on `settings` (P0-4), and a one-off cleanup of the
         * empty sessions older builds left behind. SQL defaults match the entity defaults. */
        val MIGRATION_26_27: Migration = object : Migration(26, 27) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workout_sessions ADD COLUMN endedEarly INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE settings ADD COLUMN bodySex TEXT")
                db.execSQL("ALTER TABLE settings ADD COLUMN birthYear INTEGER")
                db.execSQL("ALTER TABLE settings ADD COLUMN heightCm REAL")
                db.execSQL("ALTER TABLE settings ADD COLUMN activityLevel TEXT")
                db.execSQL("ALTER TABLE settings ADD COLUMN targetKcal INTEGER")
                db.execSQL("ALTER TABLE settings ADD COLUMN targetProteinG INTEGER")
                db.execSQL("ALTER TABLE settings ADD COLUMN targetCarbG INTEGER")
                db.execSQL("ALTER TABLE settings ADD COLUMN targetFatG INTEGER")
                db.execSQL("ALTER TABLE settings ADD COLUMN bodyProfilePrompted INTEGER NOT NULL DEFAULT 0")
                db.execSQL(DELETE_EMPTY_OPEN_SESSIONS_SQL)
            }
        }

        /** Best existing "last changed" time per table for the v28 `updatedAt` backfill; tables not
         * listed get the migration time. */
        private val UPDATED_AT_BACKFILL: Map<String, String> = mapOf(
            "workout_sessions" to "COALESCE(completedAt, startedAt)",
            "set_logs" to "(SELECT COALESCE(s.completedAt, s.startedAt) FROM workout_sessions s WHERE s.id = set_logs.sessionId)",
            "meals" to "epochDay * 86400000",
            "measurements" to "epochDay * 86400000",
            "monthly_plans" to "createdAtEpochMillis",
            "favorite_recipes" to "createdAtEpochMillis",
            "user_meal_plans" to "createdAtEpochMillis",
        )

        /**
         * v27 -> v28 — prepares the data layer for the Phase-1 features in one step:
         *  - P1-12: `uuid` (backfilled with random v4 UUIDs, unique index), `updatedAt` (backfilled
         *    from the best existing timestamp) and `deletedAt` on every [SyncSchema.SYNCED_TABLES]
         *    table that already exists;
         *  - P1-4: `set_logs.isWarmup`;
         *  - P1-3: `workout_sessions.source` (sessions without a plan day become FREE) and `notes`,
         *    plus the `workout_templates` / `workout_template_exercises` tables;
         *  - P1-7: `exercises.isCustom`;
         *  - P1-5/P1-6: `meals.entryType/foodId/recipeId/grams/servings`, `foods.isFavorite/
         *    lastUsedAt/barcode`;
         *  - P1-9: `measurements.hipsCm/thighCm/bodyFatPercent` and the `progress_photos` table;
         *  - indexes on `workout_sessions.startedAt/completedAt`, `meals.epochDay`,
         *    `measurements.epochDay`, `foods.lastUsedAt`.
         * The `updatedAt` triggers are created on open, not here (see [SyncSchema.createTriggers]).
         */
        val MIGRATION_27_28: Migration = object : Migration(27, 28) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE set_logs ADD COLUMN isWarmup INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE workout_sessions ADD COLUMN source TEXT NOT NULL DEFAULT 'PLAN'")
                db.execSQL("ALTER TABLE workout_sessions ADD COLUMN notes TEXT")
                db.execSQL("UPDATE workout_sessions SET source = 'FREE' WHERE monthlyPlanDayId IS NULL")
                db.execSQL("ALTER TABLE exercises ADD COLUMN isCustom INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE meals ADD COLUMN entryType TEXT NOT NULL DEFAULT 'MANUAL'")
                db.execSQL("ALTER TABLE meals ADD COLUMN foodId INTEGER")
                db.execSQL("ALTER TABLE meals ADD COLUMN recipeId INTEGER")
                db.execSQL("ALTER TABLE meals ADD COLUMN grams REAL")
                db.execSQL("ALTER TABLE meals ADD COLUMN servings REAL")
                db.execSQL("ALTER TABLE foods ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE foods ADD COLUMN lastUsedAt INTEGER")
                db.execSQL("ALTER TABLE foods ADD COLUMN barcode TEXT")
                db.execSQL("ALTER TABLE measurements ADD COLUMN hipsCm REAL")
                db.execSQL("ALTER TABLE measurements ADD COLUMN thighCm REAL")
                db.execSQL("ALTER TABLE measurements ADD COLUMN bodyFatPercent REAL")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `workout_templates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `notes` TEXT, `createdAt` INTEGER NOT NULL, `lastUsedAt` INTEGER, " +
                        "`uuid` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `workout_template_exercises` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`templateId` INTEGER NOT NULL, `exerciseId` INTEGER NOT NULL, `orderIndex` INTEGER NOT NULL, " +
                        "`targetSets` INTEGER NOT NULL, `targetRepsMin` INTEGER NOT NULL, `targetRepsMax` INTEGER NOT NULL, " +
                        "`targetWeightKg` REAL, `restSeconds` INTEGER, `supersetGroup` TEXT, " +
                        "`uuid` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER, " +
                        "FOREIGN KEY(`templateId`) REFERENCES `workout_templates`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                        "FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_template_exercises_templateId` ON `workout_template_exercises` (`templateId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_template_exercises_exerciseId` ON `workout_template_exercises` (`exerciseId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `progress_photos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`takenAt` INTEGER NOT NULL, `filePath` TEXT NOT NULL, `pose` TEXT, `note` TEXT, " +
                        "`uuid` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `deletedAt` INTEGER)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_progress_photos_takenAt` ON `progress_photos` (`takenAt`)")

                val newTables = setOf("workout_templates", "workout_template_exercises", "progress_photos")
                for (table in SyncSchema.SYNCED_TABLES) {
                    if (table !in newTables) {
                        db.execSQL("ALTER TABLE `$table` ADD COLUMN uuid TEXT NOT NULL DEFAULT ''")
                        db.execSQL("ALTER TABLE `$table` ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                        db.execSQL("ALTER TABLE `$table` ADD COLUMN deletedAt INTEGER")
                        val updatedAt = UPDATED_AT_BACKFILL[table]
                            ?.let { "COALESCE($it, ${SyncSchema.NOW_MILLIS_SQL})" }
                            ?: SyncSchema.NOW_MILLIS_SQL
                        db.execSQL("UPDATE `$table` SET uuid = ${SyncSchema.RANDOM_UUID_SQL}, updatedAt = $updatedAt")
                    }
                    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_${table}_uuid` ON `$table` (`uuid`)")
                }

                db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sessions_startedAt` ON `workout_sessions` (`startedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sessions_completedAt` ON `workout_sessions` (`completedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_meals_epochDay` ON `meals` (`epochDay`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_measurements_epochDay` ON `measurements` (`epochDay`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_foods_lastUsedAt` ON `foods` (`lastUsedAt`)")
            }
        }

        /**
         * v28 -> v29 (W2-G): `set_logs.setType` (backfilled WARMUP from `isWarmup`, NORMAL
         * otherwise), `set_logs.rpe` and `set_logs.note` (both nullable). `isWarmup` stays and is
         * kept in step, so every existing query still filters warm-ups the same way.
         */
        val MIGRATION_28_29: Migration = object : Migration(28, 29) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE set_logs ADD COLUMN setType TEXT NOT NULL DEFAULT 'NORMAL'")
                db.execSQL("ALTER TABLE set_logs ADD COLUMN rpe REAL")
                db.execSQL("ALTER TABLE set_logs ADD COLUMN note TEXT")
                // Not an edit, so no updatedAt bump: the touch trigger (re-created on every open, see
                // SyncSchema) is dropped first so the backfill leaves updatedAt alone.
                db.execSQL("DROP TRIGGER IF EXISTS `${SyncSchema.triggerName("set_logs")}`")
                db.execSQL("UPDATE set_logs SET setType = 'WARMUP' WHERE isWarmup = 1")
            }
        }

        /**
         * v29 -> v30 (R2 library expansion): the structured taxonomy, variant and bilingual columns on
         * `exercises` (see [com.fitviet.app.data.local.entity.ExerciseEntity]) plus an index on
         * `familyKey`. Additive only: existing rows keep their id (sessions, templates and plans point
         * at it) and get empty values, which the next catalog seed fills for seed rows by name
         * (`DatabaseSeeder.refreshCatalogRows`, which does not count as an edit either). Custom
         * exercises keep the empty values.
         */
        val MIGRATION_29_30: Migration = object : Migration(29, 30) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN catalogKey TEXT")
                db.execSQL("ALTER TABLE exercises ADD COLUMN movementPattern TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE exercises ADD COLUMN laterality TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE exercises ADD COLUMN equipmentCodes TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE exercises ADD COLUMN bodyPosition TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE exercises ADD COLUMN gripType TEXT")
                db.execSQL("ALTER TABLE exercises ADD COLUMN gripWidth TEXT")
                db.execSQL("ALTER TABLE exercises ADD COLUMN stanceWidth TEXT")
                db.execSQL("ALTER TABLE exercises ADD COLUMN inclineDeg INTEGER")
                db.execSQL("ALTER TABLE exercises ADD COLUMN familyKey TEXT")
                db.execSQL("ALTER TABLE exercises ADD COLUMN variantLabelVi TEXT")
                db.execSQL("ALTER TABLE exercises ADD COLUMN variantLabelEn TEXT")
                db.execSQL("ALTER TABLE exercises ADD COLUMN instructionsEn TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE exercises ADD COLUMN aliases TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE exercises ADD COLUMN planEligible INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exercises_familyKey` ON `exercises` (`familyKey`)")
            }
        }

        /** Every real migration, in order — used by [build] and by the migration test. */
        val ALL_MIGRATIONS: Array<Migration> get() = arrayOf(MIGRATION_23_24, MIGRATION_24_25, MIGRATION_25_26, MIGRATION_26_27, MIGRATION_27_28, MIGRATION_28_29, MIGRATION_29_30)

        @Volatile private var instance: FitVietDatabase? = null

        fun getInstance(context: Context): FitVietDatabase =
            instance ?: synchronized(this) {
                instance ?: open(context.applicationContext).also { instance = it }
            }

        /** Closes the singleton and forgets it, so the next [getInstance] builds a fresh
         * connection. Every repository in `AppContainer` keeps DAOs of the closed instance, so a
         * caller must restart the process afterwards (see `BackupManager.restartApp`). */
        fun closeInstance() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }

        /**
         * Opens the database, first swapping in a backup that
         * [com.fitviet.app.data.backup.BackupManager.restoreFrom] staged before the process was
         * restarted. Doing the swap here — before any connection exists in this process — is what
         * makes a restore safe: nothing can be reading or writing the file being replaced.
         *
         * A just-restored file is opened eagerly (running any pending migration and Room's schema
         * validation) so that a backup Room cannot open is rolled back to the previous database
         * right away, instead of crashing every later launch.
         */
        private fun open(appContext: Context): FitVietDatabase {
            val databaseFile = appContext.getDatabasePath(DATABASE_NAME)
            if (!RestoreStaging.applyPending(databaseFile)) return build(appContext)
            // P1-13: the restored file may predate newer catalog content, so the next seed check must
            // run in full instead of trusting the stamp written for the replaced database.
            SharedPreferencesSeedStampStore.clear(appContext)

            val restored = build(appContext)
            return try {
                check(restored.openHelper.writableDatabase.isOpen)
                RestoreStaging.commit(databaseFile)
                restored
            } catch (e: RuntimeException) {
                Log.e(TAG, "Restored database could not be opened, rolling back", e)
                try {
                    restored.close()
                } catch (closeError: RuntimeException) {
                    Log.w(TAG, "Closing the unusable restored database failed", closeError)
                }
                RestoreStaging.rollback(databaseFile)
                build(appContext)
            }
        }

        private fun build(appContext: Context): FitVietDatabase =
            Room.databaseBuilder(appContext, FitVietDatabase::class.java, DATABASE_NAME)
                .addMigrations(*ALL_MIGRATIONS)
                .addCallback(
                    object : Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) = SyncSchema.createTriggers(db)
                    },
                )
                // Pre-v23 databases only ever existed on pre-release builds: rebuild + reseed.
                .fallbackToDestructiveMigrationFrom(*(1 until OLDEST_MIGRATABLE_VERSION).toList().toIntArray())
                // No downgrade fallback: a database from a newer app version is never wiped. The app
                // checks the version before opening (DatabaseCompatibility) and asks the user to
                // update instead; if Room is reached anyway it throws rather than deleting data.
                .build()
    }
}
