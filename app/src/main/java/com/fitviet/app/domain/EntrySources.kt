package com.fitviet.app.domain

/** Stored in `workout_sessions.source` (schema v28). */
enum class WorkoutSessionSource {
    /** Started from a monthly-plan day (`monthlyPlanDayId` is set). */
    PLAN,

    /** An empty workout started on any day, not tied to the plan. */
    FREE,

    /** A workout logged after the fact for a past date. */
    BACKDATED,
}

/** Stored in `meals.entryType` (schema v28): what a nutrition-log row was built from. */
enum class MealEntryType {
    /** A catalog food (`foodId`) with an amount in grams or servings. */
    FOOD,

    /** A recipe (`recipeId`) with a number of servings. */
    RECIPE,

    /** kcal and macros typed by the user, or older rows from before v28. */
    MANUAL,
}

/** Stored in `foods.source`. */
enum class FoodSource {
    SEED,
    USER,

    /** Reserved for a later barcode lookup. */
    BARCODE,
}
