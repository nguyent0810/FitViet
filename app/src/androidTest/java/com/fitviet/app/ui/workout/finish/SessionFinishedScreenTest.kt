package com.fitviet.app.ui.workout.finish

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fitviet.app.R
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.theme.FitVietTheme
import com.fitviet.app.ui.workout.LivePr
import com.fitviet.app.ui.workout.PlannedSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Plan W2-D Compose checks: the four variants (no PR, PR, week met, first session), a 360×640 dp
 * screen and font scale 2.0. */
@RunWith(AndroidJUnit4::class)
class SessionFinishedScreenTest {
    @get:Rule val rule = createComposeRule()
    private val res = InstrumentationRegistry.getInstrumentation().targetContext.resources

    private val comparison = FinishComparison(450.0, 2, 3, listOf(ExerciseComparison("Đẩy ngực", PlannedSet(80.0, 6), PlannedSet(82.5, 6), 180.0)))
    private fun summary(prs: Int = 0, withComparison: Boolean = true) = FinishSummary(
        dayLabel = "Thân trên A", elapsedSeconds = 3_480, volumeKg = 12_450.0, workingSets = 22, totalReps = 186, kcal = 290,
        prs = List(prs) { LivePr(it, it.toLong(), "Bài $it", 60.0 + it) },
        muscles = listOf(MuscleGroup.CHEST, MuscleGroup.BACK), comparison = if (withComparison) comparison else null,
        notes = "", planNumber = 3, planTotal = 12, savedTemplateName = null, backdatedStartMillis = null, streakWeeks = 2,
    )
    private val openWeek = FinishWeek(1, 2, 4, justMet = false, alreadyMet = false, streakWeeks = 2, paused = false, remaining = 2, daysLeft = 4)
    private val metWeek = FinishWeek(2, 3, 3, justMet = true, alreadyMet = false, streakWeeks = 3, paused = false, remaining = 0, daysLeft = 2)

    private var shared = 0

    private fun show(summary: FinishSummary, extras: FinishExtras, fontScale: Float = 1f, small: Boolean = false) {
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                FitVietTheme {
                    Box(if (small) Modifier.requiredSize(360.dp, 640.dp) else Modifier) {
                        SessionFinishedScreen(
                            summary = summary,
                            extras = extras,
                            onShare = { shared++ },
                            onSaveTemplate = {},
                            onBackToHome = {},
                            onFeelChange = {},
                            onNotesChange = {},
                        )
                    }
                }
            }
        }
    }

    private fun assertTitle(resId: Int) {
        val text = rule.onNodeWithTag(FinishTags.TITLE).fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString { it.text }
        assertEquals(res.getString(resId), text)
    }

    private fun exists(tag: String): Boolean = rule.onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun plainSession() {
        show(summary(prs = 0), FinishExtras(loaded = true, week = openWeek, sessionUuid = "u"))
        assertTitle(R.string.workout_session_finished_title)
        assertFalse(exists(FinishTags.PRS))
        assertTrue(exists(FinishTags.COMPARISON))
        assertTrue(exists(FinishTags.WEEK))
        assertTrue(exists(FinishTags.FEEL))
        rule.onNodeWithTag(FinishTags.SHARE).assertIsDisplayed().performClick()
        assertEquals(1, shared)
    }

    @Test
    fun sessionWithRecords() {
        show(summary(prs = 2), FinishExtras(loaded = true, week = openWeek, sessionUuid = "u"))
        assertTitle(R.string.finish_title_pr)
        rule.onNodeWithTag(FinishTags.PRS).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun weekGoalReached() {
        show(summary(prs = 1), FinishExtras(loaded = true, week = metWeek, sessionUuid = "u"))
        assertTitle(R.string.finish_title_week)
        rule.onNodeWithTag(FinishTags.WEEK).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun firstSessionEver() {
        show(summary(prs = 0, withComparison = false), FinishExtras(loaded = true, week = openWeek.copy(before = 0, after = 1), isFirstSession = true, sessionUuid = "u"))
        assertTitle(R.string.finish_title_first)
        assertTrue(exists(FinishTags.FIRST))
        assertFalse(exists(FinishTags.COMPARISON))
    }

    @Test
    fun withoutExtrasTheSessionStillShows() {
        show(summary(prs = 0), FinishExtras(loaded = true))
        assertFalse(exists(FinishTags.WEEK))
        assertFalse(exists(FinishTags.FEEL))
        rule.onNodeWithTag(FinishTags.STATS).assertIsDisplayed()
    }

    @Test
    fun smallScreenKeepsActionsVisible() {
        show(summary(prs = 2), FinishExtras(loaded = true, week = metWeek, sessionUuid = "u"), small = true)
        rule.onNodeWithTag(FinishTags.TITLE).assertIsDisplayed()
        rule.onNodeWithTag(FinishTags.STATS).assertIsDisplayed()
        rule.onNodeWithTag(FinishTags.SHARE).assertIsDisplayed()
        rule.onNodeWithTag(FinishTags.HOME).assertIsDisplayed()
    }

    @Test
    fun fontScaleTwoDoesNotClipTheHeadline() {
        show(summary(prs = 2), FinishExtras(loaded = true, week = metWeek, sessionUuid = "u"), fontScale = 2f, small = true)
        val node = rule.onNodeWithTag(FinishTags.TITLE).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertFalse("headline overflows", layouts.single().hasVisualOverflow)
        rule.onNodeWithTag(FinishTags.SHARE).assertIsDisplayed()
        rule.onNodeWithTag(FinishTags.HOME).assertIsDisplayed()
    }
}
