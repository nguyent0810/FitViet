package com.fitviet.app.data.importer

/**
 * W3-G — a small RFC 4180 reader for the CSV files other workout apps export: quoted fields with
 * doubled quotes and embedded line breaks, CRLF or LF, an optional UTF-8 BOM, and `,` or `;` as the
 * delimiter (Strong writes `;` on some locales). Header names are trimmed; rows shorter than the
 * header read as empty for the missing columns.
 */
class CsvTable private constructor(val header: List<String>, val rows: List<List<String>>) {
    private val index: Map<String, Int> = header.withIndex().associate { (i, name) -> name.lowercase() to i }

    fun has(column: String): Boolean = column.lowercase() in index

    fun columnIndex(column: String): Int? = index[column.lowercase()]

    /** The cell of [row] in [column] (case-insensitive), trimmed; "" when absent. */
    fun cell(row: List<String>, column: String): String {
        val i = index[column.lowercase()] ?: return ""
        return row.getOrNull(i)?.trim().orEmpty()
    }

    companion object {
        fun parse(text: String): CsvTable {
            val body = text.removePrefix("\uFEFF")
            val firstLine = body.lineSequence().firstOrNull().orEmpty()
            val delimiter = if (firstLine.count { it == ';' } > firstLine.count { it == ',' }) ';' else ','
            val records = parseRecords(body, delimiter)
            if (records.isEmpty()) return CsvTable(emptyList(), emptyList())
            val header = records.first().map { it.trim() }
            val rows = records.drop(1).filter { row -> row.any { it.isNotBlank() } }
            return CsvTable(header, rows)
        }

        private fun parseRecords(text: String, delimiter: Char): List<List<String>> {
            val records = ArrayList<List<String>>()
            var row = ArrayList<String>()
            val field = StringBuilder()
            var inQuotes = false
            var i = 0
            while (i < text.length) {
                val c = text[i]
                if (inQuotes) {
                    if (c == '"') {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            field.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        field.append(c)
                    }
                } else {
                    when (c) {
                        '"' -> inQuotes = true
                        delimiter -> {
                            row.add(field.toString())
                            field.setLength(0)
                        }
                        '\r' -> Unit
                        '\n' -> {
                            row.add(field.toString())
                            field.setLength(0)
                            records.add(row)
                            row = ArrayList()
                        }
                        else -> field.append(c)
                    }
                }
                i++
            }
            if (field.isNotEmpty() || row.isNotEmpty()) {
                row.add(field.toString())
                records.add(row)
            }
            return records
        }
    }
}
