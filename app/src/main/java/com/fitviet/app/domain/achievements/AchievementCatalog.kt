package com.fitviet.app.domain.achievements

import com.fitviet.app.data.local.seed.SeedExerciseNames

/** The five shelves of the badge screen (plan W2-B). */
enum class AchievementGroup { CONSISTENCY, VOLUME, RECORDS, HABITS, MILESTONES }

/** What a badge measures. Every metric is read from data the user really logged. */
enum class AchievementMetric {
    /** Longest week streak ever (weeks that met the weekly goal), same rules as Home. */
    WEEK_STREAK,

    /** Kilograms lifted across all counted sets, all time. */
    TOTAL_VOLUME,

    /** Kilograms lifted in the single biggest session. */
    SESSION_VOLUME,

    /** Personal records set (an exercise's day best beating every earlier day). */
    PR_COUNT,

    /** Best barbell bench press weight ÷ body weight on that day. */
    BENCH_RATIO,

    /** Best barbell back squat weight ÷ body weight. */
    SQUAT_RATIO,

    /** Best deadlift (conventional or sumo) weight ÷ body weight. */
    DEADLIFT_RATIO,

    /** Sessions started before 07:00 (live sessions only: logged-later times are guesses). */
    EARLY_SESSIONS,

    /** Sessions started at 21:00 or later (live sessions only). */
    LATE_SESSIONS,

    /** Longest run of consecutive days with at least one meal logged. */
    MEAL_STREAK,

    /** Days with at least one meal logged. */
    MEAL_DAYS,

    /** Days with a body-weight check-in. */
    WEIGH_INS,

    /** Most of the six main muscle areas trained within one Monday–Sunday week. */
    MUSCLE_AREAS_IN_WEEK,

    /** Real sessions finished. */
    SESSIONS,

    /** Sessions on mùng 1–3 Tết. */
    TET_SESSIONS,

    /** Days from the first real session to the latest one. */
    DAYS_SINCE_FIRST,
}

/**
 * One badge. [tier] (1–4) only changes how ornate the badge art is; there are no points or levels.
 * The display name and description live in string resources keyed by [id].
 */
data class Achievement(
    val id: String,
    val group: AchievementGroup,
    val metric: AchievementMetric,
    val target: Double,
    val tier: Int,
)

/**
 * W2-B — the badge catalogue: 33 badges, each tied to real training behaviour (no XP, no levels,
 * no leaderboards; plan Q7). Order here is display order within a group. IDs are persisted (unlock
 * dates, "seen"), so never rename one; retire it instead.
 */
object AchievementCatalog {
    val ALL: List<Achievement> = listOf(
        // Bền bỉ: weeks that met the weekly goal, the same milestones the streak celebrates.
        Achievement("streak_2", AchievementGroup.CONSISTENCY, AchievementMetric.WEEK_STREAK, 2.0, 1),
        Achievement("streak_4", AchievementGroup.CONSISTENCY, AchievementMetric.WEEK_STREAK, 4.0, 1),
        Achievement("streak_8", AchievementGroup.CONSISTENCY, AchievementMetric.WEEK_STREAK, 8.0, 2),
        Achievement("streak_12", AchievementGroup.CONSISTENCY, AchievementMetric.WEEK_STREAK, 12.0, 2),
        Achievement("streak_26", AchievementGroup.CONSISTENCY, AchievementMetric.WEEK_STREAK, 26.0, 3),
        Achievement("streak_52", AchievementGroup.CONSISTENCY, AchievementMetric.WEEK_STREAK, 52.0, 4),
        // Khối lượng: each threshold is one of the VolumeThing comparisons.
        Achievement("volume_1t", AchievementGroup.VOLUME, AchievementMetric.TOTAL_VOLUME, 1_000.0, 1),
        Achievement("volume_4t", AchievementGroup.VOLUME, AchievementMetric.TOTAL_VOLUME, 4_000.0, 1),
        Achievement("volume_12t", AchievementGroup.VOLUME, AchievementMetric.TOTAL_VOLUME, 12_000.0, 2),
        Achievement("volume_40t", AchievementGroup.VOLUME, AchievementMetric.TOTAL_VOLUME, 40_000.0, 2),
        Achievement("volume_150t", AchievementGroup.VOLUME, AchievementMetric.TOTAL_VOLUME, 150_000.0, 3),
        Achievement("volume_400t", AchievementGroup.VOLUME, AchievementMetric.TOTAL_VOLUME, 400_000.0, 4),
        Achievement("session_5t", AchievementGroup.VOLUME, AchievementMetric.SESSION_VOLUME, 5_000.0, 2),
        // Kỷ lục
        Achievement("pr_first", AchievementGroup.RECORDS, AchievementMetric.PR_COUNT, 1.0, 1),
        Achievement("pr_10", AchievementGroup.RECORDS, AchievementMetric.PR_COUNT, 10.0, 2),
        Achievement("pr_50", AchievementGroup.RECORDS, AchievementMetric.PR_COUNT, 50.0, 3),
        Achievement("bench_bw", AchievementGroup.RECORDS, AchievementMetric.BENCH_RATIO, 1.0, 3),
        Achievement("squat_1_5bw", AchievementGroup.RECORDS, AchievementMetric.SQUAT_RATIO, 1.5, 3),
        Achievement("deadlift_2bw", AchievementGroup.RECORDS, AchievementMetric.DEADLIFT_RATIO, 2.0, 4),
        // Thói quen
        Achievement("early_5", AchievementGroup.HABITS, AchievementMetric.EARLY_SESSIONS, 5.0, 2),
        Achievement("late_5", AchievementGroup.HABITS, AchievementMetric.LATE_SESSIONS, 5.0, 2),
        Achievement("meals_7", AchievementGroup.HABITS, AchievementMetric.MEAL_STREAK, 7.0, 1),
        Achievement("meals_30", AchievementGroup.HABITS, AchievementMetric.MEAL_DAYS, 30.0, 2),
        Achievement("weigh_10", AchievementGroup.HABITS, AchievementMetric.WEIGH_INS, 10.0, 1),
        Achievement("full_week", AchievementGroup.HABITS, AchievementMetric.MUSCLE_AREAS_IN_WEEK, 6.0, 2),
        // Dấu mốc
        Achievement("sessions_1", AchievementGroup.MILESTONES, AchievementMetric.SESSIONS, 1.0, 1),
        Achievement("sessions_10", AchievementGroup.MILESTONES, AchievementMetric.SESSIONS, 10.0, 1),
        Achievement("sessions_25", AchievementGroup.MILESTONES, AchievementMetric.SESSIONS, 25.0, 2),
        Achievement("sessions_50", AchievementGroup.MILESTONES, AchievementMetric.SESSIONS, 50.0, 2),
        Achievement("sessions_100", AchievementGroup.MILESTONES, AchievementMetric.SESSIONS, 100.0, 3),
        Achievement("sessions_250", AchievementGroup.MILESTONES, AchievementMetric.SESSIONS, 250.0, 4),
        Achievement("tet", AchievementGroup.MILESTONES, AchievementMetric.TET_SESSIONS, 1.0, 3),
        Achievement("one_year", AchievementGroup.MILESTONES, AchievementMetric.DAYS_SINCE_FIRST, 365.0, 3),
    )

    private val BY_ID = ALL.associateBy { it.id }

    fun byId(id: String): Achievement? = BY_ID[id]

    /** Seed exercises (by their stable `nameVi` key) that count for each body-weight ratio badge. */
    val BENCH_LIFTS = setOf(SeedExerciseNames.BENCH_PRESS)
    val SQUAT_LIFTS = setOf(SeedExerciseNames.SQUAT)
    val DEADLIFT_LIFTS = setOf(SeedExerciseNames.DEADLIFT, SeedExerciseNames.LEGS_SUMO_DEADLIFT)

    /** Metrics that need a logged body weight to measure at all. */
    val RATIO_METRICS = setOf(AchievementMetric.BENCH_RATIO, AchievementMetric.SQUAT_RATIO, AchievementMetric.DEADLIFT_RATIO)
}
