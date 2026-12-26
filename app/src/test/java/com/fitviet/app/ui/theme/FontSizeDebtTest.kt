package com.fitviet.app.ui.theme

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * W1-E — a source scan that stops new tiny text. Any literal `fontSize = N.sp` with N below
 * [HrType.MinTextSize] (12sp) outside `ui/theme/` fails this test, unless the file is on the debt
 * list `docs/qa/font-debt.txt` and has no more such lines than the list allows.
 *
 * The list is the size debt that existed when the rule landed; waves W3-A/B/C pay it down. When you
 * fix lines in a file, lower (or delete) its entry. Never raise a number: use an [HrType] tier instead.
 */
class FontSizeDebtTest {

    @Test
    fun noNewLiteralFontSizeBelowTheMinimum() {
        val sourceRoot = findSourceRoot()
        val debtFile = findDebtFile()
        val allowed = parseDebt(debtFile.readText())
        val found = scan(sourceRoot)

        val problems = mutableListOf<String>()
        for ((path, hits) in found) {
            val limit = allowed[path] ?: 0
            if (hits.size > limit) {
                problems += "$path has ${hits.size} literal fontSize < ${MIN_SP}sp (allowed $limit):\n" +
                    hits.joinToString("\n") { "    line ${it.line}: ${it.text}" }
            }
        }
        if (problems.isNotEmpty()) {
            fail(
                "New text below ${MIN_SP}sp. Use an HrType tier (HrType.caption is the smallest) instead of a " +
                    "literal fontSize.\n" + problems.joinToString("\n") +
                    "\n\nCurrent scan, for reference:\n" + render(found),
            )
        }
    }

    @Test
    fun debtListHasNoEntriesForFilesThatNoLongerExist() {
        val sourceRoot = findSourceRoot()
        val missing = parseDebt(findDebtFile().readText()).keys.filterNot { File(sourceRoot, it).isFile }
        assertTrue("Remove these stale entries from docs/qa/font-debt.txt: $missing", missing.isEmpty())
    }

    @Test
    fun patternCatchesTheUsualSpellings() {
        assertEquals(listOf(11.0), smallSizes("Text(text = x, fontSize = 11.sp)"))
        assertEquals(listOf(9.5), smallSizes("style.copy(fontSize=9.5.sp, color = c)"))
        assertEquals(listOf(10.0), smallSizes("                fontSize = 10.sp,"))
        assertEquals(emptyList<Double>(), smallSizes("fontSize = 12.sp"))
        assertEquals(emptyList<Double>(), smallSizes("fontSize = 14.sp, lineHeight = 10.sp"))
        assertEquals(emptyList<Double>(), smallSizes("fontSize = size"))
    }

    private data class Hit(val line: Int, val text: String)

    private fun scan(root: File): Map<String, List<Hit>> {
        val result = sortedMapOf<String, List<Hit>>()
        root.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val path = file.relativeTo(root).invariantSeparatorsPath
                if (EXEMPT_DIRS.any { path.contains(it) }) return@forEach
                val hits = file.readLines().mapIndexedNotNull { index, line ->
                    if (smallSizes(line).isEmpty()) null else Hit(index + 1, line.trim())
                }
                if (hits.isNotEmpty()) result[path] = hits
            }
        return result
    }

    private fun smallSizes(line: String): List<Double> =
        PATTERN.findAll(line).map { it.groupValues[1].toDouble() }.filter { it < MIN_SP }.toList()

    private fun render(found: Map<String, List<Hit>>): String =
        found.entries.joinToString("\n") { (path, hits) -> "$path ${hits.size}" }

    private fun parseDebt(text: String): Map<String, Int> =
        text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .associate { line ->
                val parts = line.split(Regex("\\s+"))
                require(parts.size == 2) { "Bad font-debt line: '$line' (expected '<path> <count>')" }
                parts[0] to parts[1].toInt()
            }

    /** Unit tests run with the module directory as the working directory; tolerate the repo root too. */
    private fun findSourceRoot(): File {
        val base = File(System.getProperty("user.dir"))
        return listOf(File(base, "src/main/java"), File(base, "app/src/main/java")).first { it.isDirectory }
    }

    private fun findDebtFile(): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            val candidate = File(dir, "docs/qa/font-debt.txt")
            if (candidate.isFile) return candidate
            dir = dir.parentFile
        }
        error("docs/qa/font-debt.txt not found above ${System.getProperty("user.dir")}")
    }

    private companion object {
        val MIN_SP = HrType.MinTextSize.value.toDouble()
        val PATTERN = Regex("""fontSize\s*=\s*(\d+(?:\.\d+)?)\.sp""")
        val EXEMPT_DIRS = listOf("com/fitviet/app/ui/theme/")
    }
}
