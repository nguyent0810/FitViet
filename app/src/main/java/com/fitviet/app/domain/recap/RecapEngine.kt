package com.fitviet.app.domain.recap

import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.WeekStreak
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

enum class RecapKind { WEEK, MONTH, YEAR }

/** A closed date range a recap covers, both ends inclusive. */
data class RecapPeriod(val kind: RecapKind, val start: LocalDate, val end: LocalDate) {
    /** Stable key, used to remember which recaps were opened: "M-2026-11", "Y-2026", "W-2026-12-21". */
    val key: String
        get() = when (kind) {
            RecapKind.WEEK -> "W-$start"
            RecapKind.MONTH -> "M-${YearMonth.from(start)}"
            RecapKind.YEAR -> "Y-${start.year}"
        }

    operator fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(end)

    /** The period of the same length just before this one (last month, last year, last week). */
    fun previous(): RecapPeriod = when (kind) {
        RecapKind.WEEK -> week(start.minusWeeks(1))
        RecapKind.MONTH -> month(YearMonth.from(start).minusMonths(1))
        RecapKind.YEAR -> year(start.year - 1)
    }

    companion object {
        fun week(anyDay: LocalDate): RecapPeriod {
            val monday = anyDay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            return RecapPeriod(RecapKind.WEEK, monday, monday.plusDays(6))
        }

        fun month(month: YearMonth): RecapPeriod = RecapPeriod(RecapKind.MONTH, month.atDay(1), month.atEndOfMonth())

        fun year(year: Int): RecapPeriod = RecapPeriod(RecapKind.YEAR, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31))

        /** Parses [key] back; null for anything unreadable. */
        fun fromKey(key: String): RecapPeriod? = runCatching {
            when (key.firstOrNull()) {
                'W' -> week(LocalDate.parse(key.substring(2)))
                'M' -> month(YearMonth.parse(key.substring(2)))
                'Y' -> year(key.substring(2).toInt())
                else -> null
            }
        }.getOrNull()
    }
}

/** One bar of the recap's rhythm chart: a day (week recap), a week (month recap) or a month (year). */
data class RecapBucket(val start: LocalDate, val sessions: Int, val volumeKg: Double)

data class ExerciseTally(val exerciseId: Long, val sessions: Int, val sets: Int, val volumeKg: Double)

/** When in the day the user usually starts training. */
enum class DayPart {
    /** 04:00–06:59 */
    DAWN,

    /** 07:00–10:59 */
    MORNING,

    /** 11:00–13:59 */
    NOON,

    /** 14:00–17:59 */
    AFTERNOON,

    /** 18:00–21:59 */
    EVENING,

    /** 22:00–03:59 */
    NIGHT;

    companion object {
        fun ofHour(hour: Int): DayPart = when (hour) {
            in 4..6 -> DAWN
            in 7..10 -> MORNING
            in 11..13 -> NOON
            in 14..17 -> AFTERNOON
            in 18..21 -> EVENING
            else -> NIGHT
        }
    }
}

/** The light-hearted "danh hiệu" a recap ends on, chosen from the period's real pattern. */
enum class RecapPersona { DAWN_WARRIOR, NIGHT_OWL, RECORD_HUNTER, ROCK_STEADY, LEG_DAY, UPPER_ARCHITECT, BODYWEIGHT_ARTIST, BALANCED, WARMING_UP }

data class Recap(
    val period: RecapPeriod,
    val sessions: Int,
    val activeDays: Int,
    val totalVolumeKg: Double,
    val totalSets: Int,
    val totalReps: Int,
    val totalMinutes: Int,
    val buckets: List<RecapBucket>,
    /** Index into [buckets] of the most productive one (most sessions, then volume); null when empty. */
    val bestBucketIndex: Int?,
    val topExercises: List<ExerciseTally>,
    val prCount: Int,
    /** The heaviest new record of the period (ties: the larger gain). */
    val biggestPr: PrEvent?,
    val favoriteMuscle: MuscleGroup?,
    /** [favoriteMuscle]'s share of the period's counted sets, 0..1. */
    val favoriteMuscleShare: Double,
    /** Longest run of weeks that met the weekly goal, counted inside the period only. */
    val longestWeekStreak: Int,
    val usualDayPart: DayPart?,
    val usualWeekday: DayOfWeek?,
    val persona: RecapPersona?,
    val previousSessions: Int,
    val previousVolumeKg: Double,
    /** Name and muscle info for the exercises this recap mentions (top list and biggest record). */
    val exerciseInfo: Map<Long, ExerciseInfo> = emptyMap(),
) {
    val isEmpty: Boolean get() = sessions == 0

    /** Sessions were logged but nothing had weight: show reps instead of kilograms. */
    val isBodyweightOnly: Boolean get() = sessions > 0 && totalVolumeKg <= 0.0
}

/**
 * W2-C — the one recap engine behind the weekly, monthly and yearly summaries. Pure: give it the
 * user's [TrainingHistory] and a [RecapPeriod], get every number the story pages show.
 *
 * Only real sessions (at least one counted set) count. Records are judged against the user's whole
 * history, so a PR in March is a PR even if February had none; the record only counts for the period
 * it happened in.
 */
object RecapEngine {
    private const val TOP_EXERCISES = 3
    private const val MAX_GUESSED_SESSION_MINUTES = 5 * 60L

    fun build(history: TrainingHistory, period: RecapPeriod, prEvents: List<PrEvent> = PrEvents.from(history.realSessions)): Recap {
        val inPeriod = history.realSessions.filter { it.date in period }
        val previousPeriod = period.previous()
        val previous = history.realSessions.filter { it.date in previousPeriod }

        val prsInPeriod = prEvents.filter { it.date in period }
        val buckets = buckets(period, inPeriod)
        val bestBucket = buckets.indices
            .filter { buckets[it].sessions > 0 }
            .maxWithOrNull(compareBy<Int>({ buckets[it].sessions }, { buckets[it].volumeKg }))

        val setsByGroup = HashMap<MuscleGroup, Int>()
        val tallies = HashMap<Long, MutableTally>()
        for (session in inPeriod) {
            val seenInSession = HashSet<Long>()
            for (set in session.sets) {
                history.exercises[set.exerciseId]?.muscleGroup?.let { setsByGroup.merge(it, 1, Int::plus) }
                val tally = tallies.getOrPut(set.exerciseId) { MutableTally() }
                tally.sets++
                tally.volume += set.volumeKg
                if (seenInSession.add(set.exerciseId)) tally.sessions++
            }
        }
        val totalSets = inPeriod.sumOf { it.sets.size }
        val favorite = setsByGroup.entries.maxWithOrNull(compareBy({ it.value }, { -it.key.ordinal }))
        val timed = inPeriod.filter { it.timeIsReal }
        val usualDayPart = timed.groupingBy { DayPart.ofHour(it.startedAt.hour) }.eachCount()
            .maxWithOrNull(compareBy({ it.value }, { -it.key.ordinal }))?.key
        val usualWeekday = inPeriod.groupingBy { it.date.dayOfWeek }.eachCount()
            .maxWithOrNull(compareBy({ it.value }, { -it.key.value }))?.key
        val longestStreak = if (inPeriod.isEmpty()) {
            0
        } else {
            val dates = history.allCompletedDates.filter { it in period }
            WeekStreak.compute(
                sessionDates = dates,
                today = period.end,
                currentGoal = history.streak.currentGoal,
                goals = history.streak.goals,
                pauses = history.streak.pauses,
            ).best
        }
        val totalVolume = inPeriod.sumOf { it.volumeKg }

        val recap = Recap(
            period = period,
            sessions = inPeriod.size,
            activeDays = inPeriod.map { it.date }.distinct().size,
            totalVolumeKg = totalVolume,
            totalSets = totalSets,
            totalReps = inPeriod.sumOf { it.reps },
            totalMinutes = inPeriod.sumOf { minutesOf(it) }.toInt(),
            buckets = buckets,
            bestBucketIndex = bestBucket,
            topExercises = tallies.entries
                .sortedWith(compareByDescending<Map.Entry<Long, MutableTally>> { it.value.sessions }.thenByDescending { it.value.sets }.thenBy { it.key })
                .take(TOP_EXERCISES)
                .map { (id, t) -> ExerciseTally(id, t.sessions, t.sets, t.volume) },
            prCount = prsInPeriod.size,
            biggestPr = prsInPeriod.maxWithOrNull(compareBy({ it.weightKg }, { it.gainKg })),
            favoriteMuscle = favorite?.key,
            favoriteMuscleShare = if (favorite == null || totalSets == 0) 0.0 else favorite.value.toDouble() / totalSets,
            longestWeekStreak = longestStreak,
            usualDayPart = usualDayPart,
            usualWeekday = usualWeekday,
            persona = null,
            previousSessions = previous.size,
            previousVolumeKg = previous.sumOf { it.volumeKg },
        )
        val mentioned = recap.topExercises.map { it.exerciseId } + listOfNotNull(recap.biggestPr?.exerciseId)
        return recap.copy(
            persona = persona(recap, timed),
            exerciseInfo = mentioned.mapNotNull { id -> history.exercises[id]?.let { id to it } }.toMap(),
        )
    }

    /** Minutes of a session: its recorded duration, else the clock span when it looks plausible. */
    internal fun minutesOf(session: TrainedSession): Long {
        if (session.durationSeconds > 0) return session.durationSeconds / 60L
        val span = Duration.between(session.startedAt, session.completedAt).toMinutes()
        return if (span in 1..MAX_GUESSED_SESSION_MINUTES) span else 0L
    }

    internal fun buckets(period: RecapPeriod, sessions: List<TrainedSession>): List<RecapBucket> {
        val starts: List<LocalDate> = when (period.kind) {
            RecapKind.WEEK -> (0L..6L).map { period.start.plusDays(it) }
            RecapKind.MONTH -> {
                val firstMonday = period.start.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                generateSequence(firstMonday) { it.plusWeeks(1) }.takeWhile { !it.isAfter(period.end) }.toList()
            }
            RecapKind.YEAR -> (1..12).map { LocalDate.of(period.start.year, it, 1) }
        }
        fun bucketStartOf(date: LocalDate): LocalDate = when (period.kind) {
            RecapKind.WEEK -> date
            RecapKind.MONTH -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            RecapKind.YEAR -> date.withDayOfMonth(1)
        }
        val grouped = sessions.groupBy { bucketStartOf(it.date) }
        return starts.map { start ->
            val list = grouped[start].orEmpty()
            RecapBucket(start, list.size, list.sumOf { it.volumeKg })
        }
    }

    internal fun persona(recap: Recap, timed: List<TrainedSession>): RecapPersona? {
        if (recap.sessions == 0) return null
        if (timed.size >= 3) {
            val early = timed.count { it.startedAt.hour in 4..7 }
            val late = timed.count { it.startedAt.hour >= 20 || it.startedAt.hour < 4 }
            if (early * 2 >= timed.size) return RecapPersona.DAWN_WARRIOR
            if (late * 2 >= timed.size) return RecapPersona.NIGHT_OWL
        }
        val starter = when (recap.period.kind) {
            RecapKind.WEEK -> 2
            RecapKind.MONTH -> 4
            RecapKind.YEAR -> 20
        }
        if (recap.prCount >= maxOf(3, (recap.sessions + 2) / 3)) return RecapPersona.RECORD_HUNTER
        val fullWeeks = ChronoUnit.WEEKS.between(recap.period.start, recap.period.end.plusDays(1)).toInt()
        if (recap.period.kind != RecapKind.WEEK && recap.longestWeekStreak >= maxOf(3, fullWeeks * 3 / 4)) return RecapPersona.ROCK_STEADY
        // Too few sessions to call a pattern: a muscle "favourite" after one workout would be silly.
        if (recap.sessions < starter) return RecapPersona.WARMING_UP
        if (recap.isBodyweightOnly) return RecapPersona.BODYWEIGHT_ARTIST
        val muscle = recap.favoriteMuscle
        if (muscle in LOWER && recap.favoriteMuscleShare >= 0.3) return RecapPersona.LEG_DAY
        if (muscle in UPPER && recap.favoriteMuscleShare >= 0.35) return RecapPersona.UPPER_ARCHITECT
        return RecapPersona.BALANCED
    }

    private val LOWER = setOf(MuscleGroup.LEGS, MuscleGroup.GLUTEUS)
    private val UPPER = setOf(MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.DELTOIDS, MuscleGroup.BICEPS, MuscleGroup.TRICEPS)

    private class MutableTally(var sessions: Int = 0, var sets: Int = 0, var volume: Double = 0.0)
}

/**
 * When recaps exist (plan W2-C): a month's recap from the 1st of the next month; the year's recap
 * from 15 December to 31 January, once that year has at least [YEAR_MIN_SESSIONS] real sessions
 * (the bar Hevy uses, so a near-empty year never gets a hollow story).
 */
object RecapSchedule {
    const val YEAR_MIN_SESSIONS = 10
    private const val YEAR_OPENS_ON_DAY = 15

    /** How many days into a month its predecessor's recap is promoted on Home. */
    const val MONTH_FEATURED_DAYS = 7

    /** The year whose recap is in season on [today], before the session threshold. */
    fun yearInSeason(today: LocalDate): Int? = when {
        today.monthValue == 12 && today.dayOfMonth >= YEAR_OPENS_ON_DAY -> today.year
        today.monthValue == 1 -> today.year - 1
        else -> null
    }

    fun availableYear(history: TrainingHistory, today: LocalDate): Int? {
        val year = yearInSeason(today) ?: return null
        val count = history.realSessions.count { it.date.year == year && !it.date.isAfter(today) }
        return if (count >= YEAR_MIN_SESSIONS) year else null
    }

    /** Finished months with at least one real session, newest first. */
    fun availableMonths(history: TrainingHistory, today: LocalDate, limit: Int = 12): List<YearMonth> {
        val current = YearMonth.from(today)
        return history.realSessions.asSequence()
            .map { YearMonth.from(it.date) }
            .filter { it.isBefore(current) }
            .distinct()
            .sortedDescending()
            .take(limit)
            .toList()
    }

    fun isAvailable(period: RecapPeriod, history: TrainingHistory, today: LocalDate): Boolean = when (period.kind) {
        RecapKind.YEAR -> availableYear(history, today) == period.start.year
        RecapKind.MONTH -> YearMonth.from(period.start) in availableMonths(history, today, limit = Int.MAX_VALUE)
        RecapKind.WEEK -> !period.start.isAfter(today)
    }

    /**
     * The recap Home promotes, or null: the year's recap while in season, else last month's during the
     * first [MONTH_FEATURED_DAYS] days of a month. Recaps already opened ([openedKeys]) are skipped.
     */
    fun featured(history: TrainingHistory, today: LocalDate, openedKeys: Set<String>): RecapPeriod? {
        availableYear(history, today)?.let { year ->
            val period = RecapPeriod.year(year)
            if (period.key !in openedKeys) return period
        }
        if (today.dayOfMonth <= MONTH_FEATURED_DAYS) {
            val last = YearMonth.from(today).minusMonths(1)
            if (last in availableMonths(history, today, limit = 1)) {
                val period = RecapPeriod.month(last)
                if (period.key !in openedKeys) return period
            }
        }
        return null
    }
}
