package com.fitviet.app.ui.nutrition

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W3-B — source scans that keep the nutrition screens (`ui/nutrition/`) on the house rules:
 * every user-visible word comes from string resources (so the English UI never shows Vietnamese),
 * text sizes come from `HrType`, haptics go through `HrHaptics`, timings through `Motion`, and the
 * deprecated Material sheet/swipe state APIs stay gone.
 */
class NutritionSourceScanTest {

    @Test
    fun noHardcodedVietnameseText() {
        val hits = sources().flatMap { file ->
            stringLiterals(code(file)).filter(::hasNonAsciiLetter).map { "${file.name}: \"$it\"" }
        }
        assertTrue("Move these to res/values*/strings_*.xml:\n${hits.joinToString("\n")}", hits.isEmpty())
    }

    @Test
    fun noLiteralTextSizes() {
        assertNoMatch(Regex("""\b\d+(\.\d+)?\.sp\b"""), "Use an HrType tier instead of a literal .sp")
    }

    @Test
    fun hapticsGoThroughHrHaptics() {
        assertNoMatch(Regex("""LocalHapticFeedback|HapticFeedbackType"""), "Use rememberHrHaptics() and a HapticEvent")
    }

    @Test
    fun timingsComeFromMotionTokens() {
        assertNoMatch(Regex("""\btween\(\s*\d|durationMillis\s*=\s*\d"""), "Use Motion.tweenOrSnap(Motion.Duration.*)")
    }

    @Test
    fun deprecatedSheetAndSwipeApisAreGone() {
        assertNoMatch(Regex("""rememberModalBottomSheetState|confirmValueChange"""), "Use rememberFullSheetState() / SwipeToDismissBox(onDismiss)")
    }

    @Test
    fun scannerSeesThroughCommentsAndAllowsSymbols() {
        val sample = "val a = \"Thêm món\" // \"Bữa phụ\"\n/* \"Sáng\" */ val b = \"½\" + \"1½\""
        assertEquals(listOf("Thêm món", "½", "1½"), stringLiterals(code(sample)))
        assertEquals(listOf("Thêm món"), stringLiterals(code(sample)).filter(::hasNonAsciiLetter))
    }

    private fun assertNoMatch(pattern: Regex, advice: String) {
        val hits = sources().flatMap { file ->
            code(file).lines().mapIndexedNotNull { index, line -> if (pattern.containsMatchIn(line)) "${file.name}:${index + 1}: ${line.trim()}" else null }
        }
        assertTrue("$advice:\n${hits.joinToString("\n")}", hits.isEmpty())
    }

    private fun sources(): List<File> {
        val base = File(System.getProperty("user.dir"))
        val root = listOf(File(base, "src/main/java"), File(base, "app/src/main/java")).first { it.isDirectory }
        val dir = File(root, "com/fitviet/app/ui/nutrition")
        val files = dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue("No sources found under $dir", files.isNotEmpty())
        return files
    }

    /** The file without comments (line numbers kept: block comments keep their newlines). */
    private fun code(file: File): String = code(file.readText())

    private fun code(text: String): String = text
        .replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL)) { m -> m.value.filter { it == '\n' } }
        .replace(Regex("""(?m)(^|[^:"])//[^\n]*"""), "$1")

    private fun stringLiterals(code: String): List<String> =
        Regex(""""((?:[^"\\\n]|\\.)*)"""").findAll(code).map { it.groupValues[1] }.toList()

    private fun hasNonAsciiLetter(text: String): Boolean = text.any { it.code > 127 && it.isLetter() }
}
