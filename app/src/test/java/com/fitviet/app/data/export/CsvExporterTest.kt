package com.fitviet.app.data.export

import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.SetType
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")

    private fun labels(decimal: Char = ',') = ExportLabels(
        workoutsFileName = "buoi_tap.csv",
        measurementsFileName = "so_do.csv",
        nutritionFileName = "dinh_duong.csv",
        workoutHeaders = listOf(
            "Ngày", "Giờ bắt đầu", "Buổi tập", "Thời lượng (phút)", "Thứ tự bài", "Bài tập", "Tên tiếng Anh",
            "Set", "Mức tạ (kg)", "Số lần", "Khởi động", "Ghi chú buổi tập", "Loại set", "RPE", "Ghi chú set",
        ),
        measurementHeaders = listOf("Ngày", "Cân nặng (kg)", "Mỡ cơ thể (%)", "Ngực (cm)", "Eo (cm)", "Hông (cm)", "Đùi (cm)", "Bắp tay (cm)"),
        nutritionHeaders = listOf("Ngày", "Bữa", "Món", "Kcal", "Đạm (g)", "Tinh bột (g)", "Chất béo (g)", "Khối lượng (g)", "Khẩu phần"),
        yes = "Có",
        no = "Không",
        decimalSeparator = decimal,
        mealSlotLabels = mapOf(MealSlot.BREAKFAST to "Bữa sáng"),
        setTypeLabels = mapOf(SetType.NORMAL to "Thường", SetType.WARMUP to "Khởi động", SetType.DROP to "Drop set", SetType.FAILURE to "Tới ngưỡng"),
    )

    private fun millis(y: Int, m: Int, d: Int, h: Int, min: Int) =
        LocalDateTime.of(y, m, d, h, min).atZone(zone).toInstant().toEpochMilli()

    private fun set(
        startedAt: Long = millis(2026, 12, 24, 18, 30),
        label: String = "Thân trên A",
        notes: String? = null,
        nameVi: String = "Đẩy ngực tạ đòn",
        weight: Double = 62.5,
        reps: Int = 8,
        warmup: Boolean = false,
        setNumber: Int = 1,
    ) = ExportSetRow(
        sessionStartedAt = startedAt,
        sessionLabel = label,
        sessionDurationSeconds = 3_610,
        sessionNotes = notes,
        exerciseNameVi = nameVi,
        exerciseNameEn = "Barbell Bench Press",
        exerciseOrder = 1,
        setNumber = setNumber,
        weightKg = weight,
        reps = reps,
        isWarmup = warmup,
    )

    private fun workoutsCsv(rows: List<ExportSetRow>, decimal: Char = ','): String =
        StringBuilder().also { CsvExporter(labels(decimal), zone).writeWorkouts(rows, it) }.toString()

    @Test
    fun emptyHistoryWritesBomAndHeaderOnly() {
        val csv = workoutsCsv(emptyList())
        assertTrue(csv.startsWith("\uFEFF"))
        assertEquals(
            "\uFEFFNgày;Giờ bắt đầu;Buổi tập;Thời lượng (phút);Thứ tự bài;Bài tập;Tên tiếng Anh;Set;Mức tạ (kg);Số lần;Khởi động;Ghi chú buổi tập;Loại set;RPE;Ghi chú set\r\n",
            csv,
        )
    }

    @Test
    fun setRowUsesIsoDateLocaleDecimalAndVietnameseWords() {
        val lines = workoutsCsv(listOf(set(warmup = true))).split("\r\n")
        assertEquals("2026-12-24;18:30;Thân trên A;60;1;Đẩy ngực tạ đòn;Barbell Bench Press;1;62,5;8;Có;;Khởi động;;", lines[1])
    }

    @Test
    fun englishLocaleKeepsDotDecimal() {
        val lines = workoutsCsv(listOf(set()), decimal = '.').split("\r\n")
        assertTrue(lines[1].contains(";62.5;8;Không;"))
    }

    @Test
    fun notesWithDelimiterQuotesAndNewlinesAreQuoted() {
        val lines = workoutsCsv(listOf(set(notes = "Vai hơi đau; giảm tạ\n\"nhẹ\" thôi")))
        // The session note is followed by the W2-G columns (set type, RPE, set note).
        assertTrue(lines.endsWith(";\"Vai hơi đau; giảm tạ\n\"\"nhẹ\"\" thôi\";Thường;;\r\n"))
    }

    @Test
    fun measurementsKeepBlanksForMissingValues() {
        val out = StringBuilder()
        CsvExporter(labels(), zone).writeMeasurements(
            listOf(ExportMeasurementRow(LocalDate.of(2026, 12, 1).toEpochDay(), 70.25, null, null, 80.0, null, null, 33.45)),
            out,
        )
        assertEquals("2026-12-01;70,25;;;80;;;33,5", out.split("\r\n")[1])
    }

    @Test
    fun nutritionGuardsFormulaLikeNames() {
        val out = StringBuilder()
        CsvExporter(labels(), zone).writeNutrition(
            listOf(ExportMealRow(LocalDate.of(2026, 12, 2).toEpochDay(), "Bữa sáng", "=HYPERLINK(\"x\")", 450, 30, 50, 12, 250.0, null)),
            out,
        )
        assertEquals("2026-12-02;Bữa sáng;\"'=HYPERLINK(\"\"x\"\")\";450;30;50;12;250;", out.split("\r\n")[1])
    }

    @Test
    fun zipContainsThreeUtf8FilesWithBom() {
        val snapshot = ExportSnapshot(sets = listOf(set()), measurements = emptyList(), meals = emptyList())
        val bytes = ByteArrayOutputStream().also { CsvExporter(labels(), zone).writeZip(snapshot, it) }.toByteArray()
        val entries = readZip(bytes)
        assertEquals(listOf("buoi_tap.csv", "so_do.csv", "dinh_duong.csv"), entries.keys.toList())
        entries.values.forEach { content ->
            assertEquals(0xEF.toByte(), content[0])
            assertEquals(0xBB.toByte(), content[1])
            assertEquals(0xBF.toByte(), content[2])
        }
        assertTrue(String(entries.getValue("buoi_tap.csv"), Charsets.UTF_8).contains("Đẩy ngực tạ đòn"))
    }

    @Test
    fun fiveThousandSetsExportUnderTwoSeconds() {
        val base = millis(2025, 1, 1, 7, 0)
        val rows = (0 until 5_000).map { i ->
            set(
                startedAt = base + (i / 20) * 86_400_000L,
                label = "Buổi ${i / 20}",
                notes = if (i % 50 == 0) "Ghi chú; có \"ngoặc\"" else null,
                weight = 20.0 + (i % 40) * 2.5,
                reps = 5 + i % 8,
                setNumber = i % 5 + 1,
            )
        }
        val snapshot = ExportSnapshot(rows, emptyList(), emptyList())
        // Warm-up run so class loading is not timed.
        CsvExporter(labels(), zone).writeZip(snapshot, ByteArrayOutputStream())
        val start = System.nanoTime()
        val out = ByteArrayOutputStream()
        CsvExporter(labels(), zone).writeZip(snapshot, out)
        val elapsedMs = (System.nanoTime() - start) / 1_000_000
        assertTrue("took $elapsedMs ms", elapsedMs < 2_000)
        val lines = String(readZip(out.toByteArray()).getValue("buoi_tap.csv"), Charsets.UTF_8).split("\r\n")
        assertEquals(1 + 5_000 + 1, lines.size) // header + rows + trailing empty after the last CRLF
    }

    @Test
    fun suggestedFileNameUsesBasicIsoDate() {
        assertEquals("fitviet-du-lieu-20261226.zip", CsvExporter.suggestedFileName("fitviet-du-lieu", LocalDate.of(2026, 12, 26)))
    }

    private fun readZip(bytes: ByteArray): LinkedHashMap<String, ByteArray> {
        val result = LinkedHashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                result[entry.name] = zip.readBytes()
            }
        }
        return result
    }

    @Test
    fun setTypeRpeAndSetNoteAreAppendedColumns() {
        val rows = listOf(
            set().copy(setType = SetType.FAILURE, rpe = 9.5, setNote = "tay cầm hẹp; chậm"),
            set(setNumber = 2, weight = 50.0).copy(setType = SetType.DROP),
        )
        val lines = workoutsCsv(rows).split("\r\n")
        assertTrue(lines[1], lines[1].endsWith(";Không;;Tới ngưỡng;9,5;\"tay cầm hẹp; chậm\""))
        assertTrue(lines[2], lines[2].endsWith(";Không;;Drop set;;"))
    }
}
