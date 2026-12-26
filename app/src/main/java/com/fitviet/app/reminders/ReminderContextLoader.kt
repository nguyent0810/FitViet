package com.fitviet.app.reminders

import com.fitviet.app.data.AppContainer
import com.fitviet.app.domain.TodayMonthlyPlanCard
import java.time.Instant
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.first

/**
 * W3-H — reads, at the moment a reminder fires, the same sources Home shows (today's plan session,
 * an unfinished session, the week streak and "Tạm nghỉ"), so the notification never contradicts
 * the app. One-shot reads only; runs off the main thread.
 */
object ReminderContextLoader {

    suspend fun load(
        container: AppContainer,
        reminderTime: LocalTime,
        now: ZonedDateTime,
        alreadyNotifiedToday: Boolean,
    ): ReminderContext {
        container.databaseReady.await()
        val today = now.toLocalDate()
        val zone = now.zone
        val card = container.monthlyPlanRepository.observeTodaySession(today).first()
        val streak = container.weekStreakRepository.current(today, zone)
        val trainedToday = container.database.workoutSessionDao().observeCompleted().first().any { session ->
            session.completedAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() == today } == true
        }
        val open = container.workoutRepository.observeResumableSession(now.toInstant().toEpochMilli()).first()
        return ReminderContext(
            reminderTime = reminderTime,
            now = now.toLocalTime(),
            plan = card.toReminderPlan(),
            trainedToday = trainedToday,
            openSession = open?.let { ReminderOpenSession(it.monthlyPlanDayId, it.dayLabel, it.setCount) },
            paused = streak.isPaused,
            week = ReminderWeek(
                sessions = streak.thisWeek.sessions,
                required = streak.thisWeek.required,
                daysLeft = streak.thisWeek.daysLeft,
            ),
            alreadyNotifiedToday = alreadyNotifiedToday,
        )
    }

    internal fun TodayMonthlyPlanCard.toReminderPlan(): ReminderPlanToday = when (this) {
        is TodayMonthlyPlanCard.Training -> ReminderPlanToday.Training(sessionType, exerciseCount, estimatedDurationMinutes)
        is TodayMonthlyPlanCard.Unavailable -> ReminderPlanToday.Unavailable(sessionType)
        TodayMonthlyPlanCard.RestDay -> ReminderPlanToday.Rest
        is TodayMonthlyPlanCard.Completed -> ReminderPlanToday.Completed
        TodayMonthlyPlanCard.NoPlan, TodayMonthlyPlanCard.PlanFinished -> ReminderPlanToday.None
    }
}
