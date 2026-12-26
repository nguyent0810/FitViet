package com.fitviet.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fitviet.app.data.local.entity.ProgramEntity
import com.fitviet.app.ui.common.HrFeedbackProvider
import com.fitviet.app.ui.common.HrTextLink
import com.fitviet.app.ui.common.SettingsRow
import com.fitviet.app.ui.legal.AboutScreen
import com.fitviet.app.ui.programs.ProgramCard
import com.fitviet.app.ui.programs.ProgramCardUi
import com.fitviet.app.ui.theme.FitVietTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * W3-C (r2-craft-rest) — every clickable element in the swept shared pieces has a label TalkBack can
 * read and a touch target of at least 48 dp. The walker is generic: point it at a screen and it checks
 * every node with a click action.
 */
@RunWith(AndroidJUnit4::class)
class CraftSemanticsTest {
    @get:Rule val rule = createComposeRule()

    private fun host(content: @Composable () -> Unit) {
        rule.setContent { FitVietTheme { HrFeedbackProvider { content() } } }
    }

    private fun clickableProblems(): List<String> {
        val problems = mutableListOf<String>()
        val minPx = with(rule.density) { 48.dp.toPx() } - 1f
        fun visit(node: SemanticsNode) {
            val config = node.config
            if (config.getOrNull(SemanticsActions.OnClick) != null && config.getOrNull(SemanticsProperties.Disabled) == null) {
                val texts = config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString { it.text } +
                    config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString() +
                    (config.getOrNull(SemanticsActions.OnClick)?.label ?: "")
                val bounds = node.touchBoundsInRoot
                if (texts.isBlank()) problems += "unlabelled clickable at $bounds"
                if (bounds.width < minPx || bounds.height < minPx) problems += "\"$texts\" touch target ${bounds.width}x${bounds.height}px"
            }
            node.children.forEach(::visit)
        }
        visit(rule.onRoot(useUnmergedTree = false).fetchSemanticsNode())
        return problems
    }

    @Test
    fun settingsRowsAndLinksAreLabelledAndBigEnough() {
        host {
            Column {
                SettingsRow(label = "Giao diện", value = "Tối", onClick = {}, chevron = true)
                SettingsRow(label = "Hồ sơ", value = "", onClick = {}, chevron = true)
                SettingsRow(label = "Sao lưu", value = "Lần cuối 26/12 ›", onClick = {})
                HrTextLink(text = "Xem lịch tháng", onClick = {})
            }
        }
        val problems = clickableProblems()
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun aboutScreenIsLabelledAndBigEnough() {
        host { AboutScreen(onBack = {}) }
        val problems = clickableProblems()
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun programCardIsOneLabelledTarget() {
        val program = ProgramEntity(
            titleVi = "Push Pull Legs 6 buổi",
            imageAsset = "",
            durationWeeks = 8,
            sessionsPerWeek = 6,
            level = "Nâng cao",
            equipment = "Phòng gym",
            tags = listOf("Tăng cơ"),
        )
        host { ProgramCard(card = ProgramCardUi(program = program, focus = emptyMap(), isActive = true), onClick = {}) }
        val problems = clickableProblems()
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
