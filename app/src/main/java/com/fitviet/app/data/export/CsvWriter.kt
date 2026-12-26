package com.fitviet.app.data.export

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * W1-D — the CSV dialect FitViet exports: what Excel opens correctly on a Vietnamese (or any
 * comma-decimal) Windows/Mac without the import wizard.
 *
 * - `;` between fields: Excel uses the list separator of the system locale, which is `;` wherever
 *   the decimal separator is `,` (vi-VN, most of Europe). A `,`-separated file would land in one
 *   column there.
 * - UTF-8 with a byte-order mark: without it Excel reads the file as the ANSI code page and every
 *   Vietnamese diacritic turns into mojibake.
 * - CRLF line ends (RFC 4180); fields quoted only when they must be.
 */
object CsvFormat {
    const val DELIMITER = ';'
    const val LINE_END = "\r\n"

    /** UTF-8 byte-order mark, written once at the start of every file. */
    const val BOM = '\uFEFF'

    /**
     * Quotes [value] when it contains the delimiter, a quote or a line break, or starts/ends with
     * a space (Excel would trim it); inner quotes are doubled.
     */
    fun escape(value: String): String {
        val needsQuotes = value.any { it == DELIMITER || it == '"' || it == '\n' || it == '\r' } ||
            value.startsWith(' ') || value.endsWith(' ')
        return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }

    /**
     * Free text typed by the user (notes, names). A cell starting with `=`, `+`, `-` or `@` is a
     * formula to a spreadsheet ("CSV injection"); a leading apostrophe makes it plain text and is
     * hidden by Excel and Google Sheets.
     */
    fun text(value: String?): String {
        if (value.isNullOrEmpty()) return ""
        val safe = if (value[0] in FORMULA_TRIGGERS) "'$value" else value
        return escape(safe)
    }

    private const val FORMULA_TRIGGERS = "=+-@\t\r"
}

/** Formats numbers for the CSV: no grouping (spreadsheets misread it), at most [maxDecimals]
 * places, trailing zeros dropped, and the locale's decimal separator (`,` in Vietnamese). */
class CsvNumbers(private val decimalSeparator: Char) {
    fun format(value: Double?, maxDecimals: Int = 2): String {
        if (value == null || value.isNaN() || value.isInfinite()) return ""
        val plain = BigDecimal.valueOf(value).setScale(maxDecimals, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        val normalized = if (plain == "-0") "0" else plain
        return if (decimalSeparator == '.') normalized else normalized.replace('.', decimalSeparator)
    }

    fun format(value: Int?): String = value?.toString().orEmpty()
}

/** Appends CSV rows to [out]. Values must already be escaped ([CsvFormat.escape]/[CsvFormat.text]
 * or numbers from [CsvNumbers], which never need escaping with `;`). */
class CsvRowWriter(private val out: Appendable) {
    fun bom(): CsvRowWriter {
        out.append(CsvFormat.BOM)
        return this
    }

    fun row(cells: List<String>) {
        cells.forEachIndexed { index, cell ->
            if (index > 0) out.append(CsvFormat.DELIMITER)
            out.append(cell)
        }
        out.append(CsvFormat.LINE_END)
    }

    /** Header names are plain labels: escaped, never formula-guarded. */
    fun header(names: List<String>) = row(names.map(CsvFormat::escape))
}
