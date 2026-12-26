package com.fitviet.app.domain

import com.fitviet.app.data.local.entity.ReminderEntity
import java.time.LocalTime
import java.time.ZonedDateTime

/** Part of the day the Home greeting is phrased for ("Chào buổi sáng" …). */
enum class DayPeriod {
    MORNING, NOON, AFTERNOON, EVENING, NIGHT;

    companion object {
        /** 04:00–10:59 morning, 11:00–12:59 noon, 13:00–17:59 afternoon, 18:00–21:59 evening,
         * 22:00–03:59 night. */
        fun of(time: LocalTime): DayPeriod = when (time.hour) {
            in 4..10 -> MORNING
            in 11..12 -> NOON
            in 13..17 -> AFTERNOON
            in 18..21 -> EVENING
            else -> NIGHT
        }
    }
}

/**
 * The weekly progress ring on Home: sessions done in the trailing 7 days against the user's target
 * days per week. [fraction] is clamped to 0..1 for drawing; [extra] says how far past the target
 * the user went (shown as "+1", never as an overfull ring). With no target the ring shows the count
 * alone and [fraction] is 0 (nothing to measure against).
 */
data class WeeklyRing(val done: Int, val target: Int?, val fraction: Float, val remaining: Int, val extra: Int) {
    val isComplete: Boolean get() = target != null && done >= target

    companion object {
        fun of(done: Int, target: Int?): WeeklyRing {
            val safeDone = done.coerceAtLeast(0)
            val safeTarget = target?.takeIf { it > 0 }
            if (safeTarget == null) return WeeklyRing(safeDone, null, 0f, 0, 0)
            return WeeklyRing(
                done = safeDone,
                target = safeTarget,
                fraction = (safeDone.toFloat() / safeTarget).coerceIn(0f, 1f),
                remaining = (safeTarget - safeDone).coerceAtLeast(0),
                extra = (safeDone - safeTarget).coerceAtLeast(0),
            )
        }
    }
}

/** Home's nutrition mini-summary: kcal eaten vs the personal target. Going over is reported as
 * [over] (shown in a neutral tone, plan §4.5), never as a negative "left". */
data class KcalSummary(val eaten: Int, val goal: Int, val left: Int, val over: Int, val fraction: Float) {
    companion object {
        fun of(eaten: Int, goal: Int): KcalSummary {
            val safeEaten = eaten.coerceAtLeast(0)
            val safeGoal = goal.coerceAtLeast(1)
            return KcalSummary(
                eaten = safeEaten,
                goal = safeGoal,
                left = (safeGoal - safeEaten).coerceAtLeast(0),
                over = (safeEaten - safeGoal).coerceAtLeast(0),
                fraction = (safeEaten.toFloat() / safeGoal).coerceIn(0f, 1f),
            )
        }
    }
}

/** Up to two initials for an avatar: first letter of the first and the last word ("Nguyễn Văn
 * An" -> "NA", "an" -> "A"). Blank -> "" so the caller shows a person glyph instead of "?". */
fun avatarInitials(displayName: String): String {
    val words = displayName.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return ""
    fun firstLetter(word: String): String {
        val codePoint = word.codePointAt(0)
        return String(Character.toChars(codePoint)).uppercase()
    }
    return if (words.size == 1) firstLetter(words[0]) else firstLetter(words.first()) + firstLetter(words.last())
}

/** The soonest upcoming reminder and when it fires, or null when none is enabled and armed. */
data class UpcomingReminder(val reminder: ReminderEntity, val at: ZonedDateTime)

fun nextUpcomingReminder(reminders: List<ReminderEntity>, now: ZonedDateTime): UpcomingReminder? =
    reminders.mapNotNull { reminder -> nextTriggerAt(reminder, now)?.let { UpcomingReminder(reminder, it) } }
        .minByOrNull { it.at.toInstant() }
