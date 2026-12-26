package com.fitviet.app.ui

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W3-C (r2-craft-rest) — no Vietnamese UI text hard-coded in Kotlin in the packages this sweep owns:
 * every user-visible string lives in `res/values` (+ `values-en`) so the English UI never shows
 * Vietnamese. A string literal with Vietnamese letters outside comments fails, unless it is one of
 * the data keys below (values stored in the database and matched against, never shown as-is).
 *
 * Out of scope (own sweeps): `ui/workout`, `ui/exercise`, `ui/nutrition`.
 */
class HardcodedVietnameseTest {

    @Test
    fun noHardcodedVietnameseTextInSweptPackages() {
        val root = sourceRoot()
        val hits = mutableListOf<String>()
        SCANNED.map { File(root, it) }.filter { it.exists() }.forEach { dir ->
            dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { file ->
                val path = file.relativeTo(root).invariantSeparatorsPath
                if (EXCLUDED.any { path.startsWith(it) }) return@forEach
                literalsOutsideComments(file.readLines()).forEach { (line, literal) ->
                    if (VIETNAMESE.containsMatchIn(literal) && (path to literal) !in DATA_KEYS) hits += "$path:$line \"$literal\""
                }
            }
        }
        assertTrue(
            "Move these strings to res/values/strings_*.xml (and values-en), or add a data key to DATA_KEYS " +
                "if the literal is stored data, not display text:\n" + hits.joinToString("\n"),
            hits.isEmpty(),
        )
    }

    @Test
    fun scannerSeesLiteralsButNotComments() {
        val found = literalsOutsideComments(
            listOf(
                "// \"Đẩy\" in a comment",
                "/**",
                " * \"Kéo\" in KDoc",
                " */",
                "val a = \"Chân\" // trailing \"Vai\"",
                "val b = \"plain\"",
            ),
        ).map { it.second }
        assertTrue(found.toString(), found == listOf("Chân", "plain"))
    }

    private fun literalsOutsideComments(lines: List<String>): List<Pair<Int, String>> {
        val out = mutableListOf<Pair<Int, String>>()
        var inBlock = false
        lines.forEachIndexed { index, raw ->
            var line = raw
            if (inBlock) {
                val end = line.indexOf("*/")
                if (end < 0) return@forEachIndexed
                line = line.substring(end + 2)
                inBlock = false
            }
            val trimmed = line.trimStart()
            if (trimmed.startsWith("/*")) {
                if (!trimmed.contains("*/")) inBlock = true
                return@forEachIndexed
            }
            if (trimmed.startsWith("//") || trimmed.startsWith("*")) return@forEachIndexed
            // Cut a trailing // comment that is not inside a string.
            var inString = false
            var cut = line.length
            var i = 0
            while (i < line.length - 1) {
                val c = line[i]
                if (c == '\\' && inString) { i += 2; continue }
                if (c == '"') inString = !inString
                if (!inString && c == '/' && line[i + 1] == '/') { cut = i; break }
                i++
            }
            LITERAL.findAll(line.substring(0, cut)).forEach { out += (index + 1) to it.groupValues[1] }
        }
        return out
    }

    private fun sourceRoot(): File {
        val candidates = listOf(File("src/main/java/com/fitviet/app"), File("app/src/main/java/com/fitviet/app"))
        return candidates.firstOrNull { it.isDirectory } ?: error("source root not found from ${File(".").absolutePath}")
    }

    private companion object {
        val SCANNED = listOf("ui", "widget")
        val EXCLUDED = listOf("ui/workout/", "ui/exercise/", "ui/nutrition/")
        val LITERAL = Regex("\"((?:[^\"\\\\]|\\\\.)*)\"")
        val VIETNAMESE = Regex(
            "[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ" +
                "ÀÁẠẢÃÂẦẤẬẨẪĂẰẮẶẲẴÈÉẸẺẼÊỀẾỆỂỄÌÍỊỈĨÒÓỌỎÕÔỒỐỘỔỖƠỜỚỢỞỠÙÚỤỦŨƯỪỨỰỬỮỲÝỴỶỸĐ]",
        )

        /** Stored values the UI matches against (seed data, tags, a badge prefix); the screen shows a string resource instead. */
        val DATA_KEYS: Set<Pair<String, String>> = buildSet {
            add("ui/common/PrBadge.kt" to "PR MỚI · ")
            listOf(
                "Thịt", "Cá & hải sản", "Trứng", "Sữa", "Đậu & đạm thực vật", "Rau củ", "Trái cây", "Tinh bột",
                "Hạt & quả hạch", "Dầu & mỡ", "Gia vị",
            ).forEach { add("ui/handbook/HandbookViewModel.kt" to it) }
            listOf("Mới bắt đầu", "Trung cấp", "Nâng cao", "Mọi trình độ", "Phòng gym", "Không thiết bị", "Tạ đòn", "Tạ đơn")
                .forEach { add("ui/programs/ProgramCopy.kt" to it) }
            listOf("Tăng cơ", "Giảm mỡ", "Tại nhà", "Phòng gym").forEach { add("ui/programs/ProgramsViewModel.kt" to it) }
        }
    }
}
