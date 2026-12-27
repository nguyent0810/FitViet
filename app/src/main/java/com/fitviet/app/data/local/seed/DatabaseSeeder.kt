package com.fitviet.app.data.local.seed

import android.util.Log
import androidx.room.withTransaction
import com.fitviet.app.data.local.FitVietDatabase
import com.fitviet.app.data.local.SyncSchema
import com.fitviet.app.data.local.entity.ExerciseEntity
import com.fitviet.app.data.local.entity.MealPlanTemplateEntity
import com.fitviet.app.data.local.entity.ProgramDayEntity
import com.fitviet.app.data.local.entity.ProgramExerciseEntity
import com.fitviet.app.data.local.entity.RecipeEntity
import com.fitviet.app.data.local.entity.RecipeIngredientEntity
import com.fitviet.app.data.local.entity.RecipeVariantEntity
import com.fitviet.app.domain.FoodSource
import com.fitviet.app.domain.MealPlanTemplateCodec
import com.fitviet.app.domain.ProgramPresets
import com.fitviet.app.domain.RecipeInstructionsCodec

/**
 * Populates an empty database with the seed CATALOG content (programs + schedules, exercises,
 * foods, recipes, meal-plan templates) on first app launch. No community posts: the 3 fake
 * demo posts it used to seed are gone, and [com.fitviet.app.data.repository.CommunityRepository]
 * hides any copies an older install still has. Idempotent,
 * atomic. Never seeds user history (meals, measurements, workout sessions).
 *
 * Exercises are backfilled independently of the "first launch" gate below: a database seeded by
 * an earlier app version (e.g. before Gate 4 added the superset exercises) would otherwise never
 * receive exercises added later, since [seedIfEmpty] only checks whether programs exist.
 */
class DatabaseSeeder(
    private val database: FitVietDatabase,
    /** Returns the bundled food dataset JSON ([BundledFood.ASSET_PATH]), or null when unavailable. */
    private val bundledFoodsJson: () -> String? = { null },
    /** P1-13: when set, [seedIfNeeded] skips seeding while [SeedGate] says nothing changed. */
    private val gate: SeedGateInput? = null,
    /** R2: returns the bundled exercise catalog JSON ([ExerciseCatalog.ASSET_PATH]), or null. */
    private val exerciseCatalogJson: () -> String? = { null },
) {

    /** Result of [seedIfNeeded], for the start-up timing log. */
    enum class Outcome { Seeded, Skipped }

    /**
     * Runs [seedIfEmpty] only when [SeedGate] says the bundled content or the database changed since
     * the last successful seed (always, without a [gate]). The stamp is written after the seeding
     * transaction committed, so a failed or interrupted seed runs again on the next start.
     */
    suspend fun seedIfNeeded(): Outcome {
        val gate = gate ?: return seedIfEmpty().let { Outcome.Seeded }
        val datasetVersion = runCatching { SeedGate.peekDatasetVersion(gate.datasetHeader()) }.getOrNull()
        val current = SeedGate.stamp(datasetVersion, gate.appUpdateTime)
        val catalogPresent = database.programDao().count() > 0 && database.exerciseDao().count() > 0
        if (!SeedGate.shouldSeed(gate.store.read(), current, catalogPresent)) return Outcome.Skipped
        seedIfEmpty()
        gate.store.write(current)
        return Outcome.Seeded
    }

    suspend fun seedIfEmpty() {
        // Read and parse outside the transaction; a broken or missing asset must never block startup,
        // the built-in [SeedData.foods] list still seeds the foods the seed recipes need.
        val bundledFoods = runCatching { bundledFoodsJson()?.let(BundledFood::parseAll) }
            .onFailure { Log.w("DatabaseSeeder", "Bundled food dataset could not be read", it) }
            .getOrNull()
            .orEmpty()
        // Same policy for the exercise catalog: without it the Kotlin seeds still seed as before, and
        // existing rows are left alone (a refresh from the bare Kotlin values would wipe the taxonomy).
        val catalog = runCatching { exerciseCatalogJson()?.let(ExerciseCatalog::parse) }
            .onFailure { Log.w("DatabaseSeeder", "Bundled exercise catalog could not be read", it) }
            .getOrNull()
        val exerciseRows = catalog?.seedRows(SeedData.exercises) ?: SeedData.exercises
        database.withTransaction {
            seedMissingExercises(exerciseRows)
            if (catalog != null) refreshCatalogRows(exerciseRows)
            seedBundledFoods(bundledFoods)
            seedMissingFoods()

            // Catalog content only. A fresh install starts with NO personal history: no logged
            // meals, body measurements or workout sessions are seeded (they used to be, which made
            // a brand-new user see a fake streak/volume/measurement history that wasn't theirs).
            seedMissingPrograms()

            seedMissingProgramSchedules()
            seedMissingRecipes()
            seedMissingMealPlanTemplates()
        }
    }

    /** P1-8 — same by-title backfill as [seedMissingExercises]: an install seeded with the
     * original three programs receives the newer ones too. Existing rows are never touched. */
    private suspend fun seedMissingPrograms() {
        val existingTitles = database.programDao().getAllOnce().map { it.titleVi }.toSet()
        val missing = SeedData.programs.filter { it.titleVi !in existingTitles }
        if (missing.isNotEmpty()) database.programDao().insertAll(missing)
    }

    /** Inserts catalog rows that are not in the database yet, matched by [ExerciseEntity.catalogKey]
     * or `nameVi` (rows seeded before v30 have no key until [refreshCatalogRows] stamps it). Rows are
     * inserted in catalog order and existing rows are never touched here, so existing ids stay put. */
    private suspend fun seedMissingExercises(rows: List<ExerciseEntity>) {
        val existing = database.exerciseDao().getAllOnce().filterNot { it.isCustom }
        val existingNames = existing.map { it.nameVi }.toSet()
        val existingKeys = existing.mapNotNull { it.catalogKey }.toSet()
        val missing = rows.filter { it.nameVi !in existingNames && (it.catalogKey == null || it.catalogKey !in existingKeys) }
        if (missing.isNotEmpty()) database.exerciseDao().insertAll(missing)
    }

    /**
     * R2 — keeps seed rows in step with the bundled catalog: taxonomy, variants, corrected muscles and
     * instructions reach installs seeded by an older version (and every later content fix does too).
     * Only rows whose catalog content differs are written, so a normal pass writes nothing. Custom
     * exercises are never touched.
     *
     * Not an edit: the `exercises` updatedAt trigger is dropped for these writes and re-created right
     * after (same transaction), so `updatedAt` keeps meaning "last change by the user or a sync".
     */
    private suspend fun refreshCatalogRows(rows: List<ExerciseEntity>) {
        val existing = database.exerciseDao().getAllOnce().filterNot { it.isCustom }
        val byKey = existing.filter { it.catalogKey != null }.associateBy { it.catalogKey }
        val byName = existing.associateBy { it.nameVi }
        val updates = rows.mapNotNull { seed ->
            val current = seed.catalogKey?.let { byKey[it] } ?: byName[seed.nameVi] ?: return@mapNotNull null
            if (sameCatalogContent(current, seed)) null else withCatalogContent(current, seed)
        }
        if (updates.isEmpty()) return
        val db = database.openHelper.writableDatabase
        db.execSQL("DROP TRIGGER IF EXISTS `${SyncSchema.triggerName(EXERCISES_TABLE)}`")
        try {
            database.exerciseDao().updateAll(updates)
        } finally {
            db.execSQL(SyncSchema.createTriggerSql(EXERCISES_TABLE))
        }
    }

    /** P1-6 — inserts new dataset foods and refreshes the values of existing seed rows with the same
     * name, see [BundledFoodMerge]. Idempotent: a second run plans no writes. */
    private suspend fun seedBundledFoods(bundled: List<BundledFood>) {
        if (bundled.isEmpty()) return
        val plan = BundledFoodMerge.plan(database.foodDao().getAllOnce(), bundled)
        if (plan.inserts.isNotEmpty()) database.foodDao().insertAll(plan.inserts)
        if (plan.updates.isNotEmpty()) database.foodDao().updateAll(plan.updates)
    }

    /** Same by-name backfill as [seedMissingExercises] — NOT a coarse "count() > 0" check
     * (Nutrition Gate B4 expanded this list from ~17 to ~37 entries; a device already seeded by
     * an earlier build, e.g. one used for on-device testing before Gate B4 landed, must still
     * pick up the new entries the real Recipe system's ingredients depend on, or
     * [seedMissingRecipes] would silently resolve most recipes against a food catalog missing
     * most of their ingredients). */
    private suspend fun seedMissingFoods() {
        val existingNames = database.foodDao().getAllOnce().filter { it.source == FoodSource.SEED.name }.map { it.nameVi }.toSet()
        val missing = SeedData.foods.filter { it.nameVi !in existingNames }
        if (missing.isNotEmpty()) database.foodDao().insertAll(missing)
    }

    /**
     * Seeds each program's weekly schedule (Gate 15) if it has none — same "content-only, no
     * schema change" backfill pattern as [seedMissingExercises]. In
     * practice this gate's own schema change (new tables/columns) already forces a destructive
     * recreate on any pre-Gate-15 install via [FitVietDatabase]'s version bump, so this method's
     * real-world job today is just seeding the fresh database that recreate produces. It stays in
     * place as durable infrastructure for a *future* content-only addition of a schedule to a
     * program that currently has none.
     *
     * Deliberately NOT a general repair mechanism: it only asks "does this program have zero
     * schedule rows," not "does it have the *current* [SeedData.programSchedules] entry" — inserting
     * only the missing days of an already-partially-seeded program would need matching by
     * `dayOfWeek`, which this doesn't do (a naive re-insert-everything would violate the
     * `(programId, dayOfWeek)` unique index the moment it hit an already-seeded day). Matches
     * programs by [SeedData.programs]'s stable `titleVi`, not by id (real ids are assigned at
     * insert time, unknown to this seed data).
     *
     * Redesign Gate 2b made [com.fitviet.app.data.local.entity.ProgramEntity] read-only generation
     * input — these rows are no longer directly logged — but they're still exactly what backs a
     * program's "Xem trước" preview and `exportProgram`'s fidelity, so this stays live, not
     * orphaned infrastructure.
     */
    private suspend fun seedMissingProgramSchedules() {
        val existingPrograms = database.programDao().getAllOnce()
        if (existingPrograms.isEmpty()) return
        val exerciseIdByName = database.exerciseDao().getAllOnce().filterNot { it.isCustom }.associateBy({ it.nameVi }, { it.id })

        val catalog = database.exerciseDao().getAllOnce().filterNot { it.isCustom }
        SeedData.programs.forEachIndexed { index, programSeed ->
            val program = existingPrograms.firstOrNull { it.titleVi == programSeed.titleVi } ?: return@forEachIndexed
            if (database.programDayDao().countForProgram(program.id) > 0) return@forEachIndexed
            // The original programs have hand-authored weeks; the P1-8 presets get the first week
            // their own generator parameters produce, so "Xem trước" matches what tapping generates.
            val days = SeedData.programSchedules.getOrNull(index)
                ?: ProgramPresets.forTitle(programSeed.titleVi)?.let { ProgramPreviewWeek.build(it, catalog) }
                ?: return@forEachIndexed

            days.forEach { daySeed ->
                val dayId = database.programDayDao().insert(
                    ProgramDayEntity(
                        programId = program.id,
                        dayOfWeek = daySeed.dayOfWeek,
                        titleVi = daySeed.titleVi,
                        isRestDay = daySeed.isRestDay,
                    ),
                )
                val programExercises = daySeed.exercises.mapIndexedNotNull { orderIndex, exerciseSeed ->
                    val exerciseId = exerciseIdByName[exerciseSeed.exerciseName] ?: return@mapIndexedNotNull null
                    ProgramExerciseEntity(
                        programDayId = dayId,
                        exerciseId = exerciseId,
                        orderIndex = orderIndex,
                        targetSets = exerciseSeed.targetSets,
                        targetRepsMin = exerciseSeed.targetRepsMin,
                        targetRepsMax = exerciseSeed.targetRepsMax,
                        supersetGroup = exerciseSeed.supersetGroup,
                    )
                }
                if (programExercises.isNotEmpty()) database.programExerciseDao().insertAll(programExercises)
            }
        }
    }

    /** Nutrition Gate B4 — same coarse "flat catalog, count() > 0 means already seeded" policy
     * [seedMissingFoods] used to use, but recipes themselves don't need name-based backfilling the
     * way foods did: this table didn't exist before this gate, so there's no pre-existing partial
     * content to reconcile against. Requires [seedMissingFoods] to have already run in the same
     * transaction (see call order in [seedIfEmpty]) so every seed recipe's ingredient names
     * resolve. A name with no match throws rather than silently dropping the ingredient — every
     * name here is authored Kotlin data, not external input, so a miss always means a typo/rename
     * that broke this file, not a legitimate runtime case to degrade gracefully from.
     */
    private suspend fun seedMissingRecipes() {
        if (database.recipeDao().count() > 0) return

        val foodIdByName = database.foodDao().getAllOnce().filter { it.source == FoodSource.SEED.name }.associateBy({ it.nameVi }, { it.id })

        SeedData.recipes.forEach { recipeSeed ->
            val recipeId = database.recipeDao().insertAll(
                listOf(
                    RecipeEntity(
                        nameVi = recipeSeed.nameVi,
                        category = recipeSeed.category,
                        baseServings = recipeSeed.baseServings,
                        prepTimeMinutes = recipeSeed.prepTimeMinutes,
                        cookTimeMinutes = recipeSeed.cookTimeMinutes,
                        difficultyCode = recipeSeed.difficultyCode,
                        tags = recipeSeed.tags,
                        instructionsJson = RecipeInstructionsCodec.encode(recipeSeed.instructions),
                    ),
                ),
            ).first()

            val ingredients = recipeSeed.ingredients.mapIndexed { orderIndex, ingredientSeed ->
                val foodId = foodIdByName[ingredientSeed.foodName]
                    ?: error("Seed recipe '${recipeSeed.nameVi}' references unknown food '${ingredientSeed.foodName}'")
                RecipeIngredientEntity(
                    recipeId = recipeId,
                    foodId = foodId,
                    grams = ingredientSeed.grams,
                    orderIndex = orderIndex,
                    displayQuantity = ingredientSeed.displayQuantity,
                )
            }
            if (ingredients.isNotEmpty()) database.recipeIngredientDao().insertAll(ingredients)

            val variants = recipeSeed.variants.map { variantSeed ->
                RecipeVariantEntity(
                    recipeId = recipeId,
                    code = variantSeed.code,
                    kcalMultiplier = variantSeed.kcalMultiplier,
                    proteinMultiplier = variantSeed.proteinMultiplier,
                    carbMultiplier = variantSeed.carbMultiplier,
                    fatMultiplier = variantSeed.fatMultiplier,
                )
            }
            database.recipeVariantDao().insertAll(variants)
        }
    }

    /** Nutrition Gate B5 — same coarse "flat catalog, count() > 0 means already seeded" policy as
     * [seedMissingRecipes]; this table and its complete 7-template catalog are introduced together
     * in this gate, so there's no pre-existing partial content to reconcile by name against (same
     * reasoning as [seedMissingRecipes]'s own doc comment). A malformed [MealPlanTemplateCodec.encode]
     * round trip can't happen here since [SeedData.MealPlanTemplateSeed.dayStructure] is authored
     * Kotlin data, not decoded external input, but every template's shares are still authored to
     * sum to exactly 100, well inside the +/-5-point tolerance [MealPlanTemplateCodec.decode] would
     * hold them to if this column were ever decoded — which nothing in production does as of Gate 5b-i.
     */
    private suspend fun seedMissingMealPlanTemplates() {
        if (database.mealPlanTemplateDao().count() > 0) return

        val templates = SeedData.mealPlanTemplateSeeds.map { seed ->
            MealPlanTemplateEntity(
                nameVi = seed.nameVi,
                descriptionVi = seed.descriptionVi,
                goalCode = seed.goalCode,
                kcalPerDay = seed.kcalPerDay,
                proteinPerDayG = seed.proteinPerDayG,
                mealsPerDay = seed.mealsPerDay,
                difficultyCode = seed.difficultyCode,
                dayStructureJson = MealPlanTemplateCodec.encode(seed.dayStructure),
            )
        }
        database.mealPlanTemplateDao().insertAll(templates)
    }

    private companion object {
        const val EXERCISES_TABLE = "exercises"
    }
}
