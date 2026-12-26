package com.fitviet.app.data.export

import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.SetType

/** One completed set of a finished workout, flattened with its session and exercise (one CSV row). */
data class ExportSetRow(
    val sessionStartedAt: Long,
    val sessionLabel: String,
    val sessionDurationSeconds: Int,
    val sessionNotes: String?,
    val exerciseNameVi: String,
    val exerciseNameEn: String,
    /** 1-based position of the exercise within the session. */
    val exerciseOrder: Int,
    /** 1-based set number within the exercise. */
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val isWarmup: Boolean,
    /** W2-G: the stored set type; a warm-up row is WARMUP whatever this says. */
    val setType: SetType = SetType.NORMAL,
    val rpe: Double? = null,
    val setNote: String? = null,
) {
    val type: SetType get() = if (isWarmup) SetType.WARMUP else setType.takeUnless { it == SetType.WARMUP } ?: SetType.NORMAL
}

data class ExportMeasurementRow(
    val epochDay: Long,
    val weightKg: Double?,
    val bodyFatPercent: Double?,
    val chestCm: Double?,
    val waistCm: Double?,
    val hipsCm: Double?,
    val thighCm: Double?,
    val armCm: Double?,
)

data class ExportMealRow(
    val epochDay: Long,
    /** Already localized ("Bữa sáng" / "Breakfast"). */
    val slotLabel: String,
    val name: String,
    val kcal: Int,
    val proteinG: Int,
    val carbG: Int,
    val fatG: Int,
    val grams: Double?,
    val servings: Double?,
)

/** Everything one export writes, read in one go so the three files describe the same moment. */
data class ExportSnapshot(
    val sets: List<ExportSetRow>,
    val measurements: List<ExportMeasurementRow>,
    val meals: List<ExportMealRow>,
) {
    val isEmpty: Boolean get() = sets.isEmpty() && measurements.isEmpty() && meals.isEmpty()
}

/**
 * Localized file names, column headers and words, resolved from string resources by the caller so
 * [CsvExporter] stays plain JVM code. Header lists must match the column order documented on
 * [CsvExporter].
 */
data class ExportLabels(
    val workoutsFileName: String,
    val measurementsFileName: String,
    val nutritionFileName: String,
    val workoutHeaders: List<String>,
    val measurementHeaders: List<String>,
    val nutritionHeaders: List<String>,
    val yes: String,
    val no: String,
    val decimalSeparator: Char,
    val mealSlotLabels: Map<MealSlot, String> = emptyMap(),
    /** W2-G: "Thường" / "Khởi động" / "Drop set" / "Tới ngưỡng"; the enum name when missing. */
    val setTypeLabels: Map<SetType, String> = emptyMap(),
) {
    init {
        require(workoutHeaders.size == CsvExporter.WORKOUT_COLUMNS) { "workoutHeaders" }
        require(measurementHeaders.size == CsvExporter.MEASUREMENT_COLUMNS) { "measurementHeaders" }
        require(nutritionHeaders.size == CsvExporter.NUTRITION_COLUMNS) { "nutritionHeaders" }
    }
}

/** Counts shown after a successful export. */
data class ExportSummary(val sets: Int, val sessions: Int, val measurements: Int, val meals: Int)
