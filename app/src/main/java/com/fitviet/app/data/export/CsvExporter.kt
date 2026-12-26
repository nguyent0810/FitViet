package com.fitviet.app.data.export

import java.io.BufferedWriter
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * W1-D — turns an [ExportSnapshot] into three spreadsheet-ready CSV files (see [CsvFormat]) packed
 * into one zip. Plain JVM: no Android types, so it is unit-tested and timed on the JVM.
 *
 * Columns, in order:
 * - workouts (one row per completed set): date, start time, session, duration (min), exercise
 *   order, exercise (Vietnamese), exercise (English), set, kg, reps, warm-up, session notes, and
 *   (W2-G, appended so older sheets keep their columns) set type, RPE, set note.
 * - measurements: date, weight kg, body fat %, chest, waist, hips, thigh, arm (cm).
 * - nutrition: date, meal, food, kcal, protein g, carbs g, fat g, grams, servings.
 *
 * Dates are ISO (`2026-12-24`) and times 24 h (`18:30`): both are recognized as dates by Excel and
 * Google Sheets in every locale, unlike `24/12/2026`.
 */
class CsvExporter(
    private val labels: ExportLabels,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    private val numbers = CsvNumbers(labels.decimalSeparator)

    /** Writes the zip to [output] and finishes it; [output] itself is left open for the caller. */
    fun writeZip(snapshot: ExportSnapshot, output: OutputStream) {
        val zip = ZipOutputStream(output)
        val writer = BufferedWriter(OutputStreamWriter(zip, Charsets.UTF_8), BUFFER_CHARS)
        fun entry(name: String, body: (Appendable) -> Unit) {
            zip.putNextEntry(ZipEntry(name))
            body(writer)
            writer.flush()
            zip.closeEntry()
        }
        entry(labels.workoutsFileName) { writeWorkouts(snapshot.sets, it) }
        entry(labels.measurementsFileName) { writeMeasurements(snapshot.measurements, it) }
        entry(labels.nutritionFileName) { writeNutrition(snapshot.meals, it) }
        zip.finish()
    }

    fun writeWorkouts(rows: List<ExportSetRow>, out: Appendable) {
        val csv = CsvRowWriter(out).bom()
        csv.header(labels.workoutHeaders)
        // Sessions repeat on every set row: format their shared cells once per session.
        var lastStartedAt = Long.MIN_VALUE
        var date = ""
        var time = ""
        for (row in rows) {
            if (row.sessionStartedAt != lastStartedAt) {
                val local = Instant.ofEpochMilli(row.sessionStartedAt).atZone(zone)
                date = local.format(DateTimeFormatter.ISO_LOCAL_DATE)
                time = local.format(TIME)
                lastStartedAt = row.sessionStartedAt
            }
            csv.row(
                listOf(
                    date,
                    time,
                    CsvFormat.text(row.sessionLabel),
                    numbers.format((row.sessionDurationSeconds + 30) / 60),
                    numbers.format(row.exerciseOrder),
                    CsvFormat.text(row.exerciseNameVi),
                    CsvFormat.text(row.exerciseNameEn),
                    numbers.format(row.setNumber),
                    numbers.format(row.weightKg),
                    numbers.format(row.reps),
                    if (row.isWarmup) labels.yes else labels.no,
                    CsvFormat.text(row.sessionNotes),
                    CsvFormat.text(labels.setTypeLabels[row.type] ?: row.type.name),
                    numbers.format(row.rpe, maxDecimals = 1),
                    CsvFormat.text(row.setNote),
                ),
            )
        }
    }

    fun writeMeasurements(rows: List<ExportMeasurementRow>, out: Appendable) {
        val csv = CsvRowWriter(out).bom()
        csv.header(labels.measurementHeaders)
        for (row in rows) {
            csv.row(
                listOf(
                    day(row.epochDay),
                    numbers.format(row.weightKg),
                    numbers.format(row.bodyFatPercent, maxDecimals = 1),
                    numbers.format(row.chestCm, maxDecimals = 1),
                    numbers.format(row.waistCm, maxDecimals = 1),
                    numbers.format(row.hipsCm, maxDecimals = 1),
                    numbers.format(row.thighCm, maxDecimals = 1),
                    numbers.format(row.armCm, maxDecimals = 1),
                ),
            )
        }
    }

    fun writeNutrition(rows: List<ExportMealRow>, out: Appendable) {
        val csv = CsvRowWriter(out).bom()
        csv.header(labels.nutritionHeaders)
        for (row in rows) {
            csv.row(
                listOf(
                    day(row.epochDay),
                    CsvFormat.text(row.slotLabel),
                    CsvFormat.text(row.name),
                    numbers.format(row.kcal),
                    numbers.format(row.proteinG),
                    numbers.format(row.carbG),
                    numbers.format(row.fatG),
                    numbers.format(row.grams, maxDecimals = 1),
                    numbers.format(row.servings),
                ),
            )
        }
    }

    private fun day(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ISO_LOCAL_DATE)

    companion object {
        const val WORKOUT_COLUMNS = 15
        const val MEASUREMENT_COLUMNS = 8
        const val NUTRITION_COLUMNS = 9

        const val ZIP_MIME_TYPE = "application/zip"
        private const val BUFFER_CHARS = 64 * 1024
        private val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        /** e.g. `fitviet-du-lieu-20261226.zip` (the prefix comes from strings). */
        fun suggestedFileName(prefix: String, today: LocalDate = LocalDate.now()): String =
            "$prefix-${today.format(DateTimeFormatter.BASIC_ISO_DATE)}.zip"
    }
}
