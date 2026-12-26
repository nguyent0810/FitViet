package com.fitviet.app.ui.achievements

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.fitviet.app.R
import com.fitviet.app.domain.achievements.Achievement
import com.fitviet.app.domain.achievements.AchievementGroup
import com.fitviet.app.domain.achievements.AchievementMetric
import com.fitviet.app.domain.achievements.AchievementProgress
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.floor

@StringRes
internal fun Achievement.nameRes(): Int = when (id) {
    "streak_2" -> R.string.w2b_badge_streak_2_name
    "streak_4" -> R.string.w2b_badge_streak_4_name
    "streak_8" -> R.string.w2b_badge_streak_8_name
    "streak_12" -> R.string.w2b_badge_streak_12_name
    "streak_26" -> R.string.w2b_badge_streak_26_name
    "streak_52" -> R.string.w2b_badge_streak_52_name
    "volume_1t" -> R.string.w2b_badge_volume_1t_name
    "volume_4t" -> R.string.w2b_badge_volume_4t_name
    "volume_12t" -> R.string.w2b_badge_volume_12t_name
    "volume_40t" -> R.string.w2b_badge_volume_40t_name
    "volume_150t" -> R.string.w2b_badge_volume_150t_name
    "volume_400t" -> R.string.w2b_badge_volume_400t_name
    "session_5t" -> R.string.w2b_badge_session_5t_name
    "pr_first" -> R.string.w2b_badge_pr_first_name
    "pr_10" -> R.string.w2b_badge_pr_10_name
    "pr_50" -> R.string.w2b_badge_pr_50_name
    "bench_bw" -> R.string.w2b_badge_bench_bw_name
    "squat_1_5bw" -> R.string.w2b_badge_squat_1_5bw_name
    "deadlift_2bw" -> R.string.w2b_badge_deadlift_2bw_name
    "early_5" -> R.string.w2b_badge_early_5_name
    "late_5" -> R.string.w2b_badge_late_5_name
    "meals_7" -> R.string.w2b_badge_meals_7_name
    "meals_30" -> R.string.w2b_badge_meals_30_name
    "weigh_10" -> R.string.w2b_badge_weigh_10_name
    "full_week" -> R.string.w2b_badge_full_week_name
    "sessions_1" -> R.string.w2b_badge_sessions_1_name
    "sessions_10" -> R.string.w2b_badge_sessions_10_name
    "sessions_25" -> R.string.w2b_badge_sessions_25_name
    "sessions_50" -> R.string.w2b_badge_sessions_50_name
    "sessions_100" -> R.string.w2b_badge_sessions_100_name
    "sessions_250" -> R.string.w2b_badge_sessions_250_name
    "tet" -> R.string.w2b_badge_tet_name
    "one_year" -> R.string.w2b_badge_one_year_name
    else -> R.string.w2b_title
}

@StringRes
internal fun Achievement.descriptionRes(): Int = when (id) {
    "streak_2" -> R.string.w2b_badge_streak_2_desc
    "streak_4" -> R.string.w2b_badge_streak_4_desc
    "streak_8" -> R.string.w2b_badge_streak_8_desc
    "streak_12" -> R.string.w2b_badge_streak_12_desc
    "streak_26" -> R.string.w2b_badge_streak_26_desc
    "streak_52" -> R.string.w2b_badge_streak_52_desc
    "volume_1t" -> R.string.w2b_badge_volume_1t_desc
    "volume_4t" -> R.string.w2b_badge_volume_4t_desc
    "volume_12t" -> R.string.w2b_badge_volume_12t_desc
    "volume_40t" -> R.string.w2b_badge_volume_40t_desc
    "volume_150t" -> R.string.w2b_badge_volume_150t_desc
    "volume_400t" -> R.string.w2b_badge_volume_400t_desc
    "session_5t" -> R.string.w2b_badge_session_5t_desc
    "pr_first" -> R.string.w2b_badge_pr_first_desc
    "pr_10" -> R.string.w2b_badge_pr_10_desc
    "pr_50" -> R.string.w2b_badge_pr_50_desc
    "bench_bw" -> R.string.w2b_badge_bench_bw_desc
    "squat_1_5bw" -> R.string.w2b_badge_squat_1_5bw_desc
    "deadlift_2bw" -> R.string.w2b_badge_deadlift_2bw_desc
    "early_5" -> R.string.w2b_badge_early_5_desc
    "late_5" -> R.string.w2b_badge_late_5_desc
    "meals_7" -> R.string.w2b_badge_meals_7_desc
    "meals_30" -> R.string.w2b_badge_meals_30_desc
    "weigh_10" -> R.string.w2b_badge_weigh_10_desc
    "full_week" -> R.string.w2b_badge_full_week_desc
    "sessions_1" -> R.string.w2b_badge_sessions_1_desc
    "sessions_10" -> R.string.w2b_badge_sessions_10_desc
    "sessions_25" -> R.string.w2b_badge_sessions_25_desc
    "sessions_50" -> R.string.w2b_badge_sessions_50_desc
    "sessions_100" -> R.string.w2b_badge_sessions_100_desc
    "sessions_250" -> R.string.w2b_badge_sessions_250_desc
    "tet" -> R.string.w2b_badge_tet_desc
    "one_year" -> R.string.w2b_badge_one_year_desc
    else -> R.string.w2b_hero_body
}

@StringRes
internal fun AchievementGroup.labelRes(): Int = when (this) {
    AchievementGroup.CONSISTENCY -> R.string.w2b_group_consistency
    AchievementGroup.VOLUME -> R.string.w2b_group_volume
    AchievementGroup.RECORDS -> R.string.w2b_group_records
    AchievementGroup.HABITS -> R.string.w2b_group_habits
    AchievementGroup.MILESTONES -> R.string.w2b_group_milestones
}

@Composable
@ReadOnlyComposable
internal fun currentLocale(): Locale = LocalConfiguration.current.locales[0] ?: Locale.ROOT

/** "7/10 buổi", "650/1.000 kg", "0,8×/1× cân nặng", or why it can't be measured yet. */
@Composable
@ReadOnlyComposable
internal fun progressText(progress: AchievementProgress): String {
    if (progress.needsBodyWeight) return stringResource(R.string.w2b_needs_body_weight)
    val locale = currentLocale()
    val a = progress.achievement
    val isRatio = a.metric in setOf(AchievementMetric.BENCH_RATIO, AchievementMetric.SQUAT_RATIO, AchievementMetric.DEADLIFT_RATIO)
    val format = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = if (isRatio) 2 else 0 }
    // Floor, not round: "9,996/10" would read as done while it is not.
    val shown = if (isRatio) floor(progress.current * 100) / 100 else floor(progress.current)
    val current = format.format(shown.coerceAtMost(a.target).coerceAtLeast(0.0))
    val target = format.format(a.target)
    val res = when (a.metric) {
        AchievementMetric.WEEK_STREAK -> R.string.w2b_progress_weeks
        AchievementMetric.TOTAL_VOLUME, AchievementMetric.SESSION_VOLUME -> R.string.w2b_progress_kg
        AchievementMetric.PR_COUNT -> R.string.w2b_progress_records
        AchievementMetric.BENCH_RATIO, AchievementMetric.SQUAT_RATIO, AchievementMetric.DEADLIFT_RATIO -> R.string.w2b_progress_ratio
        AchievementMetric.EARLY_SESSIONS, AchievementMetric.LATE_SESSIONS, AchievementMetric.SESSIONS, AchievementMetric.TET_SESSIONS -> R.string.w2b_progress_sessions
        AchievementMetric.MEAL_STREAK -> R.string.w2b_progress_days_in_row
        AchievementMetric.MEAL_DAYS, AchievementMetric.WEIGH_INS, AchievementMetric.DAYS_SINCE_FIRST -> R.string.w2b_progress_days
        AchievementMetric.MUSCLE_AREAS_IN_WEEK -> R.string.w2b_progress_areas
    }
    return stringResource(res, current, target)
}

/** "12/03/2026" style date in the app language. */
internal fun formatBadgeDate(date: LocalDate, locale: Locale): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
