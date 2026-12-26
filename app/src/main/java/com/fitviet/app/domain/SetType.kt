package com.fitviet.app.domain

/**
 * W2-G — what kind of set a row is. Stored by [name] in `set_logs.setType` (schema v29).
 *
 * How each kind counts:
 *
 * | kind    | volume | sets total | personal records / e1RM |
 * |---------|--------|------------|-------------------------|
 * | WARMUP  | no     | no         | no                      |
 * | NORMAL  | yes    | yes        | yes                     |
 * | FAILURE | yes    | yes        | yes                     |
 * | DROP    | yes    | yes        | no (its top set counts) |
 *
 * A DROP row is the continuation of the working set right before it (its "parent", see
 * [SetRows.parentIndex]). The link is positional — same exercise, the rows that follow — instead of
 * a stored id, so a soft delete, a restore or a sync can never leave a drop pointing at a row that
 * is gone. A drop with no working row before it is not allowed ([SetRows.normalized] turns it back
 * into NORMAL), so a drop set is never the top set of its exercise and leaving every DROP row out
 * of records is exactly "drop sets never count toward PRs, only their top set does".
 *
 * `set_logs.isWarmup` stays in step with WARMUP (written on every insert/update), so every SQL
 * filter that predates v29 keeps working.
 */
enum class SetType {
    WARMUP,
    NORMAL,
    DROP,
    FAILURE,
    ;

    val isWarmup: Boolean get() = this == WARMUP

    /** Adds weight × reps to the session volume and counts in "N sets". */
    val countsTowardVolume: Boolean get() = this != WARMUP

    /** Can be a personal record or the base of an e1RM estimate. */
    val countsTowardRecords: Boolean get() = this == NORMAL || this == FAILURE

    /** Numbered in the set table ("1, 2, 3"); warm-ups have their own numbering and drops a letter. */
    val isNumberedWorkingSet: Boolean get() = this == NORMAL || this == FAILURE

    companion object {
        /** Reads a stored row. `isWarmup` wins over the text column: it is what every pre-v29 query
         * filters on, so the two can never disagree about whether a set counts. */
        fun fromStored(stored: String?, isWarmup: Boolean): SetType {
            if (isWarmup) return WARMUP
            val parsed = entries.firstOrNull { it.name == stored } ?: NORMAL
            return if (parsed == WARMUP) NORMAL else parsed
        }
    }
}

/** Positional rules over one exercise's rows (in set order). */
object SetRows {
    /** Index of the working row a DROP row at [index] continues, or null (not a drop, or orphaned). */
    fun parentIndex(types: List<SetType>, index: Int): Int? {
        if (types.getOrNull(index) != SetType.DROP) return null
        for (i in index - 1 downTo 0) {
            if (types[i].isNumberedWorkingSet) return i
        }
        return null
    }

    /** True when a row at [index] may become a DROP: some working row comes before it. */
    fun canBeDrop(types: List<SetType>, index: Int): Boolean =
        (0 until index.coerceAtMost(types.size)).any { types[it].isNumberedWorkingSet }

    /** [types] with every orphaned DROP (no working row before it) turned back into NORMAL. */
    fun normalized(types: List<SetType>): List<SetType> {
        var seenWorking = false
        return types.map { type ->
            when {
                type.isNumberedWorkingSet -> type.also { seenWorking = true }
                type == SetType.DROP && !seenWorking -> SetType.NORMAL.also { seenWorking = true }
                else -> type
            }
        }
    }

    /**
     * What each row is called in the table, in order: warm-ups `Warmup(1)`, `Warmup(2)`…, working
     * sets `Working(1)`, `Working(2)`… (NORMAL and FAILURE share one numbering), and drops
     * `Drop(parentNumber, n)` — the n-th drop after working set `parentNumber`.
     */
    fun labels(types: List<SetType>): List<RowLabel> {
        var warmups = 0
        var working = 0
        var dropsInRun = 0
        return types.map { type ->
            when (type) {
                SetType.WARMUP -> RowLabel.Warmup(++warmups)
                SetType.NORMAL, SetType.FAILURE -> {
                    dropsInRun = 0
                    RowLabel.Working(++working, type == SetType.FAILURE)
                }
                SetType.DROP -> RowLabel.Drop(working.coerceAtLeast(1), ++dropsInRun)
            }
        }
    }

    /**
     * The row of a previous session that matches row [index] of today's table, by label: warm-up 2
     * ↔ warm-up 2, working set 3 ↔ working set 3, the first drop after set 3 ↔ the first drop after
     * set 3. Null when the previous session had no such row.
     */
    fun <T> matchPrevious(todayTypes: List<SetType>, index: Int, previous: List<T>, typeOf: (T) -> SetType): T? {
        val wanted = labels(todayTypes).getOrNull(index) ?: return null
        val previousLabels = labels(previous.map(typeOf))
        val match = previousLabels.indexOfFirst { it.sameSlot(wanted) }
        return previous.getOrNull(match)
    }
}

/** A row's place in the table, see [SetRows.labels]. */
sealed class RowLabel {
    data class Warmup(val number: Int) : RowLabel()
    data class Working(val number: Int, val toFailure: Boolean = false) : RowLabel()
    data class Drop(val parentNumber: Int, val number: Int) : RowLabel()

    /** Same slot regardless of failure marking. */
    fun sameSlot(other: RowLabel): Boolean = when (this) {
        is Warmup -> other is Warmup && other.number == number
        is Working -> other is Working && other.number == number
        is Drop -> other is Drop && other.parentNumber == parentNumber && other.number == number
    }
}
