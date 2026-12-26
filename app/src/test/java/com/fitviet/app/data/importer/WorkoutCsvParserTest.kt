package com.fitviet.app.data.importer

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutCsvParserTest {
    private val zone = ZoneId.of("Asia/Ho_Chi_Minh")
    private val parser = WorkoutCsvParser(zone)

    private fun resource(name: String): String =
        requireNotNull(javaClass.classLoader?.getResource("import/$name")) { name }.readText(Charsets.UTF_8)

    private fun millis(y: Int, m: Int, d: Int, h: Int, min: Int, s: Int = 0) =
        LocalDateTime.of(y, m, d, h, min, s).atZone(zone).toInstant().toEpochMilli()

    private fun parsed(text: String): ParsedImport = (parser.parse(text) as ParseOutcome.Parsed).import

    @Test
    fun csvTableHandlesQuotesNewlinesBomAndSemicolons() {
        val table = CsvTable.parse("\uFEFFa;b;c\r\n1;\"x;y\";\"line1\nline2 \"\"q\"\"\"\r\n\r\n2;;\n")
        assertEquals(listOf("a", "b", "c"), table.header)
        assertEquals(2, table.rows.size)
        assertEquals("x;y", table.cell(table.rows[0], "B"))
        assertEquals("line1\nline2 \"q\"", table.cell(table.rows[0], "c"))
        assertEquals("", table.cell(table.rows[1], "b"))
        assertEquals("", table.cell(table.rows[1], "missing"))
    }

    @Test
    fun readsHevyExport() {
        val import = parsed(resource("hevy_sample.csv"))
        assertEquals(ImportSourceApp.HEVY, import.source)
        assertEquals(WeightUnit.KG, import.unit)
        assertEquals(listOf("Push A", "Pull A", "Legs"), import.workouts.map { it.title })
        val push = import.workouts[0]
        assertEquals(millis(2026, 9, 12, 18, 2), push.startedAt)
        assertEquals(68 * 60, push.durationSeconds)
        assertEquals("Felt strong, \"good\" day", push.notes)
        assertEquals(listOf("Bench Press (Barbell)", "Lateral Raise (Dumbbell)", "Triceps Rope Pushdown"), push.exercises.map { it.name })
        val bench = push.exercises[0].sets
        assertEquals(ImportedSet(40.0, 10, isWarmup = true), bench[0])
        assertEquals(ImportedSet(72.5, 6, isWarmup = false), bench[2])
        // The treadmill row has no reps.
        assertEquals(1, import.skippedRows)
        // Bodyweight pull-up: no load.
        assertNull(import.workouts[1].exercises[1].sets[0].weight)
        assertEquals("Chân hơi mỏi", import.workouts[2].notes)
    }

    @Test
    fun hevyPoundsColumnSetsUnit() {
        val text = "title,start_time,end_time,description,exercise_title,set_index,set_type,weight_lbs,reps\n" +
            "A,\"1 Jan 2026, 10:00\",\"1 Jan 2026, 11:00\",,Bench Press (Barbell),0,normal,135,5\n"
        assertEquals(WeightUnit.LB, parsed(text).unit)
        assertEquals(135.0, parsed(text).workouts[0].exercises[0].sets[0].weight!!, 0.0)
    }

    @Test
    fun readsStrongExport() {
        val import = parsed(resource("strong_sample.csv"))
        assertEquals(ImportSourceApp.STRONG, import.source)
        assertEquals(WeightUnit.UNKNOWN, import.unit)
        assertEquals(2, import.workouts.size)
        val upper = import.workouts[0]
        assertEquals(millis(2026, 8, 3, 17, 45, 10), upper.startedAt)
        assertEquals(65 * 60, upper.durationSeconds)
        assertEquals(listOf("Bench Press (Barbell)", "Bent Over Row (Barbell)"), upper.exercises.map { it.name })
        assertTrue(upper.exercises[0].sets[0].isWarmup)
        assertFalse(upper.exercises[0].sets[1].isWarmup)
        // Plank (time only) and the rest-timer row.
        assertEquals(2, import.skippedRows)
        assertEquals("Morning, empty gym", import.workouts[1].notes)
        assertEquals(48 * 60, import.workouts[1].durationSeconds)
    }

    @Test
    fun strongWeightUnitColumnAndSemicolons() {
        val text = "Date;Workout Name;Duration;Exercise Name;Set Order;Weight;Weight Unit;Reps\n" +
            "2026-01-02 08:00:00;Ngực;45m;Bench Press (Barbell);1;60,5;kg;8\n"
        val import = parsed(text)
        assertEquals(WeightUnit.KG, import.unit)
        assertEquals(60.5, import.workouts[0].exercises[0].sets[0].weight!!, 0.0)
        assertEquals("Ngực", import.workouts[0].title)
    }

    @Test
    fun unknownAndEmptyFiles() {
        assertEquals(ParseOutcome.UnknownFormat, parser.parse("name,kcal\nPhở,450\n"))
        assertEquals(ParseOutcome.UnknownFormat, parser.parse(""))
        assertEquals(
            ParseOutcome.NoWorkouts,
            parser.parse("Date,Workout Name,Duration,Exercise Name,Set Order,Weight,Reps\n2026-01-02 08:00:00,Run,30m,Running,1,0,0\n"),
        )
    }

    @Test
    fun durationAndDateLayouts() {
        assertEquals(3_900, WorkoutCsvParser.parseStrongDuration("1h 5m"))
        assertEquals(2_700, WorkoutCsvParser.parseStrongDuration("45m"))
        assertEquals(50, WorkoutCsvParser.parseStrongDuration("50s"))
        assertEquals(1_234, WorkoutCsvParser.parseStrongDuration("1234"))
        assertEquals(0, WorkoutCsvParser.parseStrongDuration(""))
        assertEquals(millis(2026, 12, 26, 18, 30), parser.parseDateTime("26 Dec 2026, 18:30"))
        assertEquals(millis(2026, 12, 26, 18, 30), parser.parseDateTime("2026-12-26 18:30"))
        assertEquals(millis(2026, 12, 26, 18, 30), parser.parseDateTime("2026-12-26T18:30:00"))
        assertNull(parser.parseDateTime("hôm qua"))
    }
}
