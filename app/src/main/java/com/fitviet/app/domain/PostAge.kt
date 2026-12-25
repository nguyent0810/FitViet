package com.fitviet.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** How long ago a community post was made, in the unit the feed shows it in. */
sealed interface PostAge {
    data object JustNow : PostAge
    data class Minutes(val count: Int) : PostAge
    data class Hours(val count: Int) : PostAge
    data class Days(val count: Int) : PostAge
    /** A week or more ago: the date says more than a count of days. */
    data class On(val date: LocalDate) : PostAge

    companion object {
        /** A [createdAtMillis] in the future (the clock was set back since) counts as just now. */
        fun of(createdAtMillis: Long, nowMillis: Long, zone: ZoneId): PostAge {
            val minutes = (nowMillis - createdAtMillis) / 60_000
            return when {
                minutes < 1 -> JustNow
                minutes < 60 -> Minutes(minutes.toInt())
                minutes < 24 * 60 -> Hours((minutes / 60).toInt())
                minutes < 7 * 24 * 60 -> Days((minutes / (24 * 60)).toInt())
                else -> On(Instant.ofEpochMilli(createdAtMillis).atZone(zone).toLocalDate())
            }
        }
    }
}
