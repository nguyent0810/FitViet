package com.fitviet.app.ui.workout

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W3-A acceptance — source scans over the packages this sweep owns (`ui/workout`, `ui/exercise` and
 * the CSV import screen):
 *
 * - no Vietnamese text hard-coded in Kotlin (it belongs in `res/values*` so the English UI never
 *   shows Vietnamese). A few literals are *stored data*, not UI copy, and are listed in
 *   [DATA_LITERALS] with the reason;
 * - no legacy Compose haptics (`LocalHapticFeedback`/`HapticFeedbackType`): use `rememberHrHaptics()`
 *   so Settings › Phản hồi and the W2-F semantics apply;
 * - no literal `fontSize = N.sp` outside an HrType tier (the stepper's computed autosize is the one
 *   exception, see [FONT_SIZE_EXCEPTIONS]).
 */
class WorkoutUiSourceScanTest {

    @Test
    fun noHardCodedVietnameseCopy() {
        val problems = scan { path, line ->
            stringLiterals(codeOnly(line))
                .filter { literal -> VIETNAMESE.containsMatchIn(literal) }
                .filterNot { literal -> DATA_LITERALS[path]?.contains(literal) == true }
                .map { "\"$it\"" }
        }
        assertTrue("Move these strings to res/values (vi) and res/values-en:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun noLegacyComposeHaptics() {
        val problems = scan { _, line ->
            listOf("LocalHapticFeedback", "HapticFeedbackType", "performHapticFeedback(").filter { codeOnly(line).contains(it) }
        }
        assertTrue("Use rememberHrHaptics() / HapticEvent instead:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun noLiteralFontSizes() {
        val problems = scan { path, line ->
            val code = codeOnly(line)
            if (LITERAL_FONT_SIZE.containsMatchIn(code) && FONT_SIZE_EXCEPTIONS[path]?.any { code.contains(it) } != true) listOf(code.trim()) else emptyList()
        }
        assertTrue("Use an HrType tier instead of a literal font size:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    private fun scan(check: (path: String, line: String) -> List<String>): List<String> {
        val root = sourceRoot()
        return SCOPE.flatMap { relative ->
            val target = File(root, relative)
            val files = if (target.isDirectory) target.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList() else listOf(target)
            files.filterNot { file -> SKIPPED_FILES.any { file.invariantSeparatorsPath.endsWith(it) } }.flatMap { file ->
                val path = file.relativeTo(root).invariantSeparatorsPath
                file.readLines().flatMapIndexed { index, line -> check(path, line).map { "$path:${index + 1}: $it" } }
            }
        }
    }

    /** Drops `//` comments and KDoc/block-comment lines (good enough for this codebase's style). */
    private fun codeOnly(line: String): String {
        val trimmed = line.trimStart()
        if (trimmed.startsWith("*") || trimmed.startsWith("/*") || trimmed.startsWith("//")) return ""
        val comment = Regex("""(?<!:)//""").find(line)
        return if (comment == null) line else line.substring(0, comment.range.first)
    }

    private fun stringLiterals(code: String): List<String> = STRING_LITERAL.findAll(code).map { it.groupValues[1] }.toList()

    private fun sourceRoot(): File {
        val base = File(System.getProperty("user.dir"))
        return listOf(File(base, "src/main/java"), File(base, "app/src/main/java")).first { it.isDirectory }
    }

    private companion object {
        val SCOPE = listOf(
            "com/fitviet/app/ui/workout",
            "com/fitviet/app/ui/exercise",
            "com/fitviet/app/ui/settings/ImportScreen.kt",
        )

        /** Dead code W3-D deletes (still on docs/qa/font-debt.txt). */
        val SKIPPED_FILES = listOf("ui/workout/ShareComposerOverlay.kt")

        val VIETNAMESE = Regex("[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]", RegexOption.IGNORE_CASE)
        val STRING_LITERAL = Regex(""""((?:[^"\\]|\\.)*)"""")
        val LITERAL_FONT_SIZE = Regex("""fontSize\s*=\s*\d+(\.\d+)?\.sp""")

        /** Stored values, compared against database rows; their labels come from resources. */
        val DATA_LITERALS = mapOf(
            // The equipment values custom exercises store (EquipmentProfiles matches on them).
            "com/fitviet/app/ui/exercise/CustomExerciseViewModel.kt" to
                setOf("Không thiết bị", "Tạ đơn", "Tạ đòn", "Máy tập", "Máy cáp", "Dây kháng lực", "Tạ ấm"),
            "com/fitviet/app/ui/exercise/CustomExerciseScreen.kt" to
                setOf("Tạ đơn", "Tạ đòn", "Máy tập", "Máy cáp", "Dây kháng lực", "Tạ ấm"),
            // Session labels written to Room; the UI shows them through sessionLabelText()/the caller's
            // localized WorkoutLabels.
            "com/fitviet/app/ui/workout/WorkoutViewModel.kt" to setOf("Thân trên", "Buổi tập tự do", "Buổi tập đã qua"),
        )

        val FONT_SIZE_EXCEPTIONS = emptyMap<String, List<String>>()
    }
}
