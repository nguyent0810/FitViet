package com.fitviet.app.data.export

import android.database.Cursor
import com.fitviet.app.data.local.FitVietDatabase
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.SetType

/**
 * Reads everything [CsvExporter] needs straight from the database with three read-only queries
 * (no DAO changes: this package owns its SQL). Run off the main thread.
 *
 * Only finished, not-deleted sessions and their *done* sets are exported: an in-progress workout
 * or a set the user never ticked is not part of their history anywhere else in the app either.
 */
class ExportDataSource(private val database: FitVietDatabase) {
    /** [slotLabels] localizes the meal column ("Bữa sáng" / "Breakfast"). */
    fun read(slotLabels: Map<MealSlot, String>): ExportSnapshot {
        lateinit var snapshot: ExportSnapshot
        // One read transaction: the three files describe the same moment even if a write lands.
        database.runInTransaction {
            snapshot = ExportSnapshot(sets = readSets(), measurements = readMeasurements(), meals = readMeals(slotLabels))
        }
        return snapshot
    }

    private fun readSets(): List<ExportSetRow> {
        val numbering = SetNumbering()
        val rows = ArrayList<ExportSetRow>()
        database.query(SETS_SQL, null).use { c ->
            while (c.moveToNext()) {
                val (exerciseNumber, setNumber) = numbering.next(sessionId = c.getLong(0), exerciseOrder = c.getInt(7), exerciseId = c.getLong(8))
                rows += ExportSetRow(
                    sessionStartedAt = c.getLong(1),
                    sessionLabel = c.getString(2).orEmpty(),
                    sessionDurationSeconds = c.getInt(3),
                    sessionNotes = c.stringOrNull(4),
                    exerciseNameVi = c.getString(5).orEmpty(),
                    exerciseNameEn = c.getString(6).orEmpty(),
                    exerciseOrder = exerciseNumber,
                    setNumber = setNumber,
                    weightKg = c.getDouble(9),
                    reps = c.getInt(10),
                    isWarmup = c.getInt(11) != 0,
                    setType = SetType.fromStored(c.stringOrNull(12), c.getInt(11) != 0),
                    rpe = c.doubleOrNull(13),
                    setNote = c.stringOrNull(14),
                )
            }
        }
        return rows
    }

    private fun readMeasurements(): List<ExportMeasurementRow> {
        val rows = ArrayList<ExportMeasurementRow>()
        database.query(MEASUREMENTS_SQL, null).use { c ->
            while (c.moveToNext()) {
                rows += ExportMeasurementRow(
                    epochDay = c.getLong(0),
                    weightKg = c.doubleOrNull(1),
                    bodyFatPercent = c.doubleOrNull(2),
                    chestCm = c.doubleOrNull(3),
                    waistCm = c.doubleOrNull(4),
                    hipsCm = c.doubleOrNull(5),
                    thighCm = c.doubleOrNull(6),
                    armCm = c.doubleOrNull(7),
                )
            }
        }
        return rows
    }

    private fun readMeals(labels: Map<MealSlot, String>): List<ExportMealRow> {
        val rows = ArrayList<ExportMealRow>()
        database.query(MEALS_SQL, null).use { c ->
            while (c.moveToNext()) {
                rows += ExportMealRow(
                    epochDay = c.getLong(0),
                    slotLabel = MealSlot.fromStored(c.stringOrNull(1)).let { labels[it] ?: it.stored },
                    name = c.getString(2).orEmpty(),
                    kcal = c.getInt(3),
                    proteinG = c.getInt(4),
                    carbG = c.getInt(5),
                    fatG = c.getInt(6),
                    grams = c.doubleOrNull(7),
                    servings = c.doubleOrNull(8),
                )
            }
        }
        return rows
    }

    private fun Cursor.stringOrNull(index: Int): String? = if (isNull(index)) null else getString(index)

    private fun Cursor.doubleOrNull(index: Int): Double? = if (isNull(index)) null else getDouble(index)

    private companion object {
        const val SETS_SQL = """
            SELECT s.id, s.startedAt, s.dayLabel, s.durationSeconds, s.notes,
                   e.nameVi, e.nameEn, l.exerciseOrder, l.exerciseId, l.weightKg, l.reps, l.isWarmup,
                   l.setType, l.rpe, l.note
            FROM set_logs l
            JOIN workout_sessions s ON s.id = l.sessionId
            JOIN exercises e ON e.id = l.exerciseId
            WHERE s.completedAt IS NOT NULL AND s.deletedAt IS NULL
              AND l.deletedAt IS NULL AND l.isDone = 1
            ORDER BY s.startedAt, s.id, l.exerciseOrder, l.setIndex, l.id
        """
        const val MEASUREMENTS_SQL = """
            SELECT epochDay, weightKg, bodyFatPercent, chestCm, waistCm, hipsCm, thighCm, armCm
            FROM measurements WHERE deletedAt IS NULL ORDER BY epochDay, id
        """
        const val MEALS_SQL = """
            SELECT epochDay, slot, nameVi, kcal, proteinG, carbG, fatG, grams, servings
            FROM meals WHERE deletedAt IS NULL ORDER BY epochDay, id
        """
    }
}

/**
 * Turns stored positions into the 1-based numbers a person expects. Stored `exerciseOrder` and
 * `setIndex` can be 0-based, have gaps (deleted sets, skipped exercises) or repeat an exercise in
 * two blocks; rows must arrive sorted by session, then exercise order, then set index.
 */
class SetNumbering {
    private var sessionId = Long.MIN_VALUE
    private var blockKey: Pair<Int, Long>? = null
    private var exerciseNumber = 0
    private var setNumber = 0

    /** Returns (exercise number within the session, set number within that exercise block). */
    fun next(sessionId: Long, exerciseOrder: Int, exerciseId: Long): Pair<Int, Int> {
        if (sessionId != this.sessionId) {
            this.sessionId = sessionId
            blockKey = null
            exerciseNumber = 0
        }
        val key = exerciseOrder to exerciseId
        if (key != blockKey) {
            blockKey = key
            exerciseNumber++
            setNumber = 0
        }
        setNumber++
        return exerciseNumber to setNumber
    }
}
