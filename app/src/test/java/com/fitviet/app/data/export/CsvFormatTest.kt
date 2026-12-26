package com.fitviet.app.data.export

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvFormatTest {
    @Test
    fun plainTextIsLeftAlone() {
        assertEquals("Đẩy ngực tạ đòn", CsvFormat.escape("Đẩy ngực tạ đòn"))
        assertEquals("", CsvFormat.escape(""))
    }

    @Test
    fun commaDoesNotNeedQuotesWithSemicolonDelimiter() {
        assertEquals("Running, Treadmill", CsvFormat.escape("Running, Treadmill"))
    }

    @Test
    fun semicolonQuoteAndLineBreaksAreQuoted() {
        assertEquals("\"a;b\"", CsvFormat.escape("a;b"))
        assertEquals("\"nói \"\"to\"\"\"", CsvFormat.escape("nói \"to\""))
        assertEquals("\"dòng 1\ndòng 2\"", CsvFormat.escape("dòng 1\ndòng 2"))
        assertEquals("\"a\r\nb\"", CsvFormat.escape("a\r\nb"))
    }

    @Test
    fun leadingOrTrailingSpacesAreQuotedSoSpreadsheetsKeepThem() {
        assertEquals("\" x\"", CsvFormat.escape(" x"))
        assertEquals("\"x \"", CsvFormat.escape("x "))
    }

    @Test
    fun textGuardsFormulaTriggers() {
        assertEquals("'=1+1", CsvFormat.text("=1+1"))
        assertEquals("'+84 912", CsvFormat.text("+84 912"))
        assertEquals("'-tạ", CsvFormat.text("-tạ"))
        assertEquals("'@x", CsvFormat.text("@x"))
        assertEquals("\"'=a;b\"", CsvFormat.text("=a;b"))
        assertEquals("", CsvFormat.text(null))
        assertEquals("Bình thường", CsvFormat.text("Bình thường"))
    }

    @Test
    fun numbersFollowTheLocaleSeparatorWithoutGrouping() {
        val vi = CsvNumbers(',')
        val en = CsvNumbers('.')
        assertEquals("62,5", vi.format(62.5))
        assertEquals("62.5", en.format(62.5))
        assertEquals("100", vi.format(100.0))
        assertEquals("12345,68", vi.format(12345.678))
        assertEquals("0", vi.format(-0.0001))
        assertEquals("33,5", vi.format(33.45, maxDecimals = 1))
        assertEquals("", vi.format(null as Double?))
        assertEquals("", vi.format(Double.NaN))
        assertEquals("8", vi.format(8))
        assertEquals("", vi.format(null as Int?))
    }

    @Test
    fun rowWriterJoinsWithSemicolonAndCrlf() {
        val out = StringBuilder()
        CsvRowWriter(out).bom().header(listOf("A", "B;C"))
        assertEquals("\uFEFFA;\"B;C\"\r\n", out.toString())
    }
}
