package com.fitviet.app.widget

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.DrawableRes
import com.fitviet.app.R
import com.fitviet.app.domain.WeekDayCellState
import com.fitviet.app.util.formatVi
import com.fitviet.app.util.sessionLabelText
import java.util.Locale

/** The "Hôm nay" widget, as text and icons in the UI language. */
data class TodayView(
    val eyebrow: String,
    val title: String,
    val subtitle: String?,
    /** A third line (tomorrow's session on rest/done days). */
    val detail: String?,
    /** The primary button's label, or null when the state has no button (rest, done). */
    val actionLabel: String?,
    @DrawableRes val actionIcon: Int,
    /** Shown instead of the button when there is none (tick, moon). */
    @DrawableRes val statusIcon: Int?,
    val link: WidgetLink,
    val kcal: KcalView?,
)

data class KcalView(val text: String, val fraction: Float, val over: Boolean, val contentDescription: String)

/** The "Tuần này" widget, as text in the UI language. */
data class WeekView(
    val eyebrow: String,
    val ringValue: String,
    val ringUnit: String,
    val ringContentDescription: String,
    val streak: String,
    @DrawableRes val streakIcon: Int,
    val status: String?,
    val extra: String?,
    val dayLabels: List<String>,
    val days: List<WeekDayCellState>,
    val sessions: Int,
    val target: Int,
    val fraction: Float,
    val paused: Boolean,
)

internal object WidgetText {
    /** A context whose resources speak the in-app language (Settings › Ngôn ngữ). Android 12 and lower
     * apply that choice to activities only, so widgets would otherwise follow the system language. */
    fun localized(context: Context, english: Boolean): Context {
        val config = Configuration(context.resources.configuration)
        config.setLocale(Locale.forLanguageTag(if (english) "en" else "vi"))
        return context.createConfigurationContext(config)
    }

    fun today(model: TodayWidgetModel, res: Resources): TodayView {
        val eyebrow = res.getString(R.string.w2a_eyebrow_today)
        val kcal = model.kcal?.let { k ->
            KcalView(
                text = if (k.over > 0) res.getString(R.string.w2a_kcal_over, formatVi(k.over)) else res.getString(R.string.w2a_kcal_left, formatVi(k.left)),
                fraction = k.fraction,
                over = k.over > 0,
                contentDescription = res.getString(R.string.w2a_kcal_cd, formatVi(k.eaten), formatVi(k.goal)),
            )
        }
        fun view(
            title: String,
            subtitle: String?,
            link: WidgetLink,
            actionLabel: String? = null,
            actionIcon: Int = R.drawable.w2a_ic_play,
            statusIcon: Int? = null,
            detail: String? = null,
            eyebrowText: String = eyebrow,
        ) = TodayView(eyebrowText, title, subtitle, detail, actionLabel, actionIcon, statusIcon, link, kcal)

        return when (val c = model.content) {
            TodayContent.Welcome -> view(
                title = res.getString(R.string.w2a_welcome_title),
                subtitle = res.getString(R.string.w2a_welcome_body),
                link = WidgetLink.OpenApp,
                actionLabel = res.getString(R.string.w2a_action_start),
                actionIcon = R.drawable.w2a_ic_spark,
                eyebrowText = res.getString(R.string.app_name).uppercase(),
            )
            is TodayContent.InProgress -> view(
                title = res.sessionLabelText(c.dayLabel),
                subtitle = res.getString(R.string.w2a_in_progress_title) + " · " +
                    res.getQuantityString(R.plurals.w2a_in_progress_sets, c.setCount, c.setCount),
                link = WidgetLink.Workout(c.monthlyPlanDayId),
                actionLabel = res.getString(R.string.w2a_action_continue),
            )
            is TodayContent.Training -> view(
                title = res.sessionLabelText(c.sessionType),
                subtitle = res.getString(
                    R.string.w2a_exercises_minutes,
                    res.getQuantityString(R.plurals.w2a_exercise_count, c.exerciseCount, c.exerciseCount),
                    c.minutes,
                ),
                link = WidgetLink.Workout(c.dayId),
                actionLabel = res.getString(R.string.w2a_action_train),
            )
            is TodayContent.Done -> view(
                title = res.getString(R.string.w2a_done_title),
                subtitle = res.sessionLabelText(c.sessionType),
                link = WidgetLink.OpenApp,
                statusIcon = R.drawable.w2a_ic_check,
                detail = tomorrowText(c.tomorrow, res),
            )
            is TodayContent.Rest -> view(
                title = res.getString(R.string.w2a_rest_title),
                subtitle = tomorrowText(c.tomorrow, res) ?: res.getString(R.string.w2a_rest_body),
                link = WidgetLink.OpenApp,
                statusIcon = R.drawable.w2a_ic_moon,
                detail = if (c.tomorrow is TomorrowPlan.Unknown) null else res.getString(R.string.w2a_rest_body),
            )
            is TodayContent.Unavailable -> view(
                title = res.getString(R.string.w2a_unavailable_title),
                subtitle = res.getString(R.string.w2a_unavailable_body),
                link = WidgetLink.PlanDay(c.dayId),
                actionLabel = res.getString(R.string.w2a_action_open),
                actionIcon = R.drawable.w2a_ic_calendar,
            )
            TodayContent.NoPlan -> view(
                title = res.getString(R.string.w2a_no_plan_title),
                subtitle = res.getString(R.string.w2a_no_plan_body),
                link = WidgetLink.OpenApp,
                actionLabel = res.getString(R.string.w2a_action_create),
                actionIcon = R.drawable.w2a_ic_spark,
            )
            TodayContent.PlanFinished -> view(
                title = res.getString(R.string.w2a_plan_finished_title),
                subtitle = res.getString(R.string.w2a_plan_finished_body),
                link = WidgetLink.OpenApp,
                actionLabel = res.getString(R.string.w2a_action_create),
                actionIcon = R.drawable.w2a_ic_spark,
            )
        }
    }

    fun week(model: WeekWidgetModel, res: Resources): WeekView {
        val streak = when {
            model.paused -> res.getString(R.string.w2a_paused)
            model.firstWeek -> res.getString(R.string.w2a_streak_first)
            model.streakWeeks == 0 -> res.getString(R.string.w2a_streak_new)
            else -> res.getQuantityString(R.plurals.w2a_streak_weeks, model.streakWeeks, model.streakWeeks)
        }
        val status = when {
            !model.onboarded || model.paused -> null
            model.weekMet -> res.getString(R.string.w2a_week_met)
            else -> res.getQuantityString(R.plurals.w2a_week_remaining, model.remaining, model.remaining)
        }
        val extra = when {
            model.buffers > 0 -> res.getQuantityString(R.plurals.w2a_buffers, model.buffers, model.buffers)
            model.bestWeeks > model.streakWeeks -> res.getQuantityString(R.plurals.w2a_best_weeks, model.bestWeeks, model.bestWeeks)
            else -> null
        }
        return WeekView(
            eyebrow = res.getString(R.string.w2a_eyebrow_week),
            ringValue = res.getString(R.string.w2a_ring_value, model.sessions, model.target),
            ringUnit = res.getString(R.string.w2a_ring_unit),
            ringContentDescription = res.getString(R.string.w2a_ring_cd, model.sessions, model.target),
            streak = streak,
            streakIcon = if (model.paused) R.drawable.w2a_ic_pause else R.drawable.w2a_ic_flame,
            status = status,
            extra = extra,
            dayLabels = listOf(
                R.string.day_mon, R.string.day_tue, R.string.day_wed, R.string.day_thu,
                R.string.day_fri, R.string.day_sat, R.string.day_sun,
            ).map(res::getString),
            days = model.days,
            sessions = model.sessions,
            target = model.target,
            fraction = model.fraction,
            paused = model.paused,
        )
    }

    private fun tomorrowText(tomorrow: TomorrowPlan, res: Resources): String? = when (tomorrow) {
        is TomorrowPlan.Training -> res.getString(R.string.w2a_tomorrow, res.sessionLabelText(tomorrow.sessionType))
        TomorrowPlan.Rest -> res.getString(R.string.w2a_tomorrow_rest)
        TomorrowPlan.Unknown -> null
    }
}
