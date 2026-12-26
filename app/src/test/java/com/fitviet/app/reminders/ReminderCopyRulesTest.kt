package com.fitviet.app.reminders

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * W3-H copy rules for reminder and shortcut text: kind, never guilt; both languages complete; the
 * week nudge only ever states a count that is still reachable (the count itself comes from
 * [ReminderSmartRules.weekNudge], covered in ReminderSmartRulesTest).
 */
class ReminderCopyRulesTest {
    private val vi = File("src/main/res/values/strings_w3h.xml")
    private val en = File("src/main/res/values-en/strings_w3h.xml")

    /** User-visible text only: XML comments may name the rule itself. */
    private fun visibleText(file: File): String =
        file.readText()
            .replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), "")
            .replace(Regex("<[^>]+>"), "\n")

    private fun names(file: File): Set<String> =
        Regex("<(?:string|plurals) name=\"([a-z0-9_]+)\"").findAll(file.readText()).map { it.groupValues[1] }.toSet()

    @Test
    fun `both languages exist and define the same strings`() {
        assertTrue(vi.exists())
        assertTrue(en.exists())
        assertEquals(names(vi), names(en))
    }

    @Test
    fun `no guilt or pressure wording in either language`() {
        val text = (visibleText(vi) + "\n" + visibleText(en)).lowercase()
        listOf(
            // Vietnamese
            "bỏ lỡ", "lười", "bỏ cuộc", "thất vọng", "xấu hổ", "mất chuỗi", "đừng bỏ", "phải tập", "tội",
            // English
            "missed", "lazy", "give up", "disappoint", "shame", "lose your streak", "don't break", "you failed", "guilt",
            // Shouting
            "!!",
        ).forEach { phrase -> assertFalse("'$phrase' found in reminder strings", text.contains(phrase)) }
    }

    @Test
    fun `vietnamese copy uses Vietnamese gym words, not English ones`() {
        val text = visibleText(vi).lowercase()
        listOf("workout", "streak", "reminder", "session").forEach { word ->
            assertFalse("English word '$word' in the Vietnamese strings", text.contains(word))
        }
    }

    @Test
    fun `the break state is called Tam nghi`() {
        assertTrue(visibleText(vi).contains("Tạm nghỉ"))
    }

    @Test
    fun `shortcut short labels stay short enough for every launcher`() {
        listOf(vi, en).forEach { file ->
            Regex("<string name=\"w3h_shortcut_[a-z]+_short\">([^<]+)</string>").findAll(file.readText()).forEach {
                val label = it.groupValues[1]
                assertTrue("'$label' is longer than 12 characters", label.length <= 12)
            }
        }
    }
}
