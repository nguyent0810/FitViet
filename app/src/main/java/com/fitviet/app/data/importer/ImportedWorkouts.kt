package com.fitviet.app.data.importer

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.DateTimeParseException
import java.util.Locale

enum class ImportSourceApp { HEVY, STRONG }

/** The unit weights are written in. [UNKNOWN]: the file does not say (older Strong exports). */
enum class WeightUnit { KG, LB, UNKNOWN }

data class ImportedSet(
    /** In the file's unit; null for a bodyweight set without added load. */
    val weight: Double?,
    val reps: Int,
    val isWarmup: Boolean,
)

data class ImportedExercise(val name: String, val sets: List<ImportedSet>)

data class ImportedWorkout(
    val title: String,
    val startedAt: Long,
    val endedAt: Long?,
    val durationSeconds: Int,
    val notes: String?,
    val exercises: List<ImportedExercise>,
) {
    val setCount: Int get() = exercises.sumOf { it.sets.size }
}

/** A file read into workouts, before any exercise matching. */
data class ParsedImport(
    val source: ImportSourceApp,
    val unit: WeightUnit,
    val workouts: List<ImportedWorkout>,
    /** Rows that had no reps (cardio, timed holds, rest timers): FitViet logs weight × reps only. */
    val skippedRows: Int,
)

sealed interface ParseOutcome {
    data class Parsed(val import: ParsedImport) : ParseOutcome

    /** Not a Hevy or Strong workout export. */
    data object UnknownFormat : ParseOutcome

    /** A recognized export with no strength sets in it. */
    data object NoWorkouts : ParseOutcome
}

/**
 * W3-G — reads the public CSV exports of Hevy and Strong (one row per set) into [ImportedWorkout]s.
 *
 * - Hevy: `title, start_time, end_time, description, exercise_title, superset_id, exercise_notes,
 *   set_index, set_type, weight_kg | weight_lbs, reps, distance_km | distance_miles,
 *   duration_seconds, rpe`; `set_type` is normal / warmup / failure / dropset; times like
 *   `26 Dec 2024, 18:30`.
 * - Strong: `Date, Workout Name, Duration, Exercise Name, Set Order, Weight, Reps, Distance, Seconds,
 *   Notes, Workout Notes, RPE`, sometimes `Weight Unit`; `Set Order` is a number or W / D / F;
 *   dates like `2024-12-26 18:30:00`; durations like `1h 5m`.
 *
 * Times without a zone are read in [zone] (the phone's). Parsing is lenient: a row that cannot be
 * read is skipped and counted, never fatal.
 */
class WorkoutCsvParser(private val zone: ZoneId = ZoneId.systemDefault()) {
    fun parse(text: String): ParseOutcome {
        val table = CsvTable.parse(text)
        val outcome = when {
            table.has("exercise_title") && table.has("start_time") -> parseHevy(table)
            table.has("exercise name") && table.has("date") -> parseStrong(table)
            else -> return ParseOutcome.UnknownFormat
        }
        return if (outcome.workouts.isEmpty()) ParseOutcome.NoWorkouts else ParseOutcome.Parsed(outcome)
    }

    private fun parseHevy(table: CsvTable): ParsedImport {
        val unit = when {
            table.has("weight_kg") -> WeightUnit.KG
            table.has("weight_lbs") -> WeightUnit.LB
            else -> WeightUnit.UNKNOWN
        }
        val weightColumn = if (unit == WeightUnit.LB) "weight_lbs" else "weight_kg"
        val builder = WorkoutAccumulator()
        for (row in table.rows) {
            val start = parseDateTime(table.cell(row, "start_time"))
            val reps = table.cell(row, "reps").toDoubleLenient()?.toInt()
            if (start == null || reps == null || reps <= 0) {
                builder.skip()
                continue
            }
            val end = parseDateTime(table.cell(row, "end_time"))
            builder.add(
                key = table.cell(row, "title") + "|" + table.cell(row, "start_time"),
                title = table.cell(row, "title"),
                startedAt = start,
                endedAt = end,
                durationSeconds = if (end != null && end > start) ((end - start) / 1000).toInt() else 0,
                notes = table.cell(row, "description").ifBlank { null },
                exercise = table.cell(row, "exercise_title"),
                set = ImportedSet(
                    weight = table.cell(row, weightColumn).toDoubleLenient()?.takeIf { it > 0 },
                    reps = reps,
                    isWarmup = table.cell(row, "set_type").equals("warmup", ignoreCase = true),
                ),
            )
        }
        return ParsedImport(ImportSourceApp.HEVY, unit, builder.workouts(), builder.skipped)
    }

    private fun parseStrong(table: CsvTable): ParsedImport {
        val unitCell = table.rows.firstNotNullOfOrNull { table.cell(it, "weight unit").ifBlank { null } }
        val unit = when {
            unitCell == null -> WeightUnit.UNKNOWN
            unitCell.startsWith("lb", ignoreCase = true) -> WeightUnit.LB
            else -> WeightUnit.KG
        }
        val builder = WorkoutAccumulator()
        for (row in table.rows) {
            val start = parseDateTime(table.cell(row, "date"))
            val order = table.cell(row, "set order")
            val reps = table.cell(row, "reps").toDoubleLenient()?.toInt()
            val isWarmup = order.equals("W", ignoreCase = true)
            val isSet = order.toIntOrNull() != null || isWarmup || order.equals("D", true) || order.equals("F", true)
            if (start == null || !isSet || reps == null || reps <= 0) {
                builder.skip()
                continue
            }
            val duration = parseStrongDuration(table.cell(row, "duration"))
            builder.add(
                key = table.cell(row, "workout name") + "|" + table.cell(row, "date"),
                title = table.cell(row, "workout name"),
                startedAt = start,
                endedAt = if (duration > 0) start + duration * 1000L else null,
                durationSeconds = duration,
                notes = table.cell(row, "workout notes").ifBlank { null },
                exercise = table.cell(row, "exercise name"),
                set = ImportedSet(
                    weight = table.cell(row, "weight").toDoubleLenient()?.takeIf { it > 0 },
                    reps = reps,
                    isWarmup = isWarmup,
                ),
            )
        }
        return ParsedImport(ImportSourceApp.STRONG, unit, builder.workouts(), builder.skipped)
    }

    internal fun parseDateTime(value: String): Long? {
        if (value.isBlank()) return null
        val text = value.trim()
        for (formatter in FORMATTERS) {
            try {
                return LocalDateTime.parse(text, formatter).atZone(zone).toInstant().toEpochMilli()
            } catch (_: DateTimeParseException) {
                // Try the next layout.
            }
        }
        return try {
            java.time.OffsetDateTime.parse(text).toInstant().toEpochMilli()
        } catch (_: DateTimeParseException) {
            null
        }
    }

    companion object {
        private fun pattern(p: String): DateTimeFormatter =
            DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(p).toFormatter(Locale.ENGLISH)

        private val FORMATTERS = listOf(
            pattern("d MMM yyyy, HH:mm"),
            pattern("d MMM yyyy, HH:mm:ss"),
            pattern("yyyy-MM-dd HH:mm:ss"),
            pattern("yyyy-MM-dd HH:mm"),
            pattern("yyyy-MM-dd'T'HH:mm:ss"),
            pattern("yyyy-MM-dd'T'HH:mm"),
            pattern("MMM d, yyyy, h:mm a"),
        )

        private val DURATION_PART = Regex("(\\d+)\\s*([hms])", RegexOption.IGNORE_CASE)

        /** `1h 5m`, `45m`, `50s`, or a plain number of seconds. */
        internal fun parseStrongDuration(value: String): Int {
            val text = value.trim()
            text.toIntOrNull()?.let { return it.coerceAtLeast(0) }
            var seconds = 0
            for (match in DURATION_PART.findAll(text)) {
                val n = match.groupValues[1].toInt()
                seconds += when (match.groupValues[2].lowercase()) {
                    "h" -> n * 3600
                    "m" -> n * 60
                    else -> n
                }
            }
            return seconds
        }

        /** Accepts `62.5` and `62,5`. */
        internal fun String.toDoubleLenient(): Double? = trim().replace(',', '.').toDoubleOrNull()
    }
}

/** Groups set rows into workouts and exercises, keeping file order. */
private class WorkoutAccumulator {
    private class Draft(
        val title: String,
        val startedAt: Long,
        val endedAt: Long?,
        val durationSeconds: Int,
        val notes: String?,
        val exercises: LinkedHashMap<String, MutableList<ImportedSet>> = LinkedHashMap(),
    )

    private val drafts = LinkedHashMap<String, Draft>()
    var skipped = 0
        private set

    fun skip() {
        skipped++
    }

    fun add(
        key: String,
        title: String,
        startedAt: Long,
        endedAt: Long?,
        durationSeconds: Int,
        notes: String?,
        exercise: String,
        set: ImportedSet,
    ) {
        if (exercise.isBlank()) {
            skipped++
            return
        }
        val draft = drafts.getOrPut(key) { Draft(title, startedAt, endedAt, durationSeconds, notes) }
        draft.exercises.getOrPut(exercise.trim()) { mutableListOf() }.add(set)
    }

    fun workouts(): List<ImportedWorkout> = drafts.values
        .map { d ->
            ImportedWorkout(
                title = d.title,
                startedAt = d.startedAt,
                endedAt = d.endedAt,
                durationSeconds = d.durationSeconds,
                notes = d.notes,
                exercises = d.exercises.map { (name, sets) -> ImportedExercise(name, sets) },
            )
        }
        .sortedBy { it.startedAt }
}
