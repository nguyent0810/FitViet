package com.fitviet.app.ui.recap

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fitviet.app.R
import com.fitviet.app.domain.MovementType
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.domain.recap.ExerciseInfo
import com.fitviet.app.domain.recap.LoggedSet
import com.fitviet.app.domain.recap.Recap
import com.fitviet.app.domain.recap.RecapEngine
import com.fitviet.app.domain.recap.RecapPeriod
import com.fitviet.app.domain.recap.StreakInputs
import com.fitviet.app.domain.recap.TrainedSession
import com.fitviet.app.domain.recap.TrainingHistory
import com.fitviet.app.ui.common.HrFeedbackProvider
import com.fitviet.app.ui.recap.share.HighlightImageSharer
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** W2-C — the story walks through every page and shares a 1080 × 1920 image of the current one. */
@RunWith(AndroidJUnit4::class)
class RecapStoryTest {

    @get:Rule
    val rule = createComposeRule()

    private data class Shared(val width: Int, val height: Int, val fileName: String, val title: String)

    private fun novemberRecap(): Recap {
        val exercises = listOf(
            ExerciseInfo(1, "Đẩy ngực tạ đòn", "Barbell Bench Press", MuscleGroup.CHEST, MovementType.COMPOUND),
            ExerciseInfo(2, "Squat tạ đòn", "Barbell Squat", MuscleGroup.LEGS, MovementType.COMPOUND),
        ).associateBy { it.id }
        val sessions = (0 until 12).map { i ->
            val day = LocalDate.of(2026, 11, 2).plusDays(i * 2L)
            val start = day.atTime(18, 0)
            TrainedSession(
                key = i.toLong(),
                startedAt = start,
                completedAt = start.plusMinutes(70),
                durationSeconds = 70 * 60,
                timeIsReal = true,
                sets = listOf(LoggedSet(1, 60.0 + i, 8), LoggedSet(2, 90.0 + i, 5)),
            )
        }
        val history = TrainingHistory(sessions = sessions, exercises = exercises, streak = StreakInputs(currentGoal = 3))
        return RecapEngine.build(history, RecapPeriod.month(YearMonth.of(2026, 11)))
    }

    @Test
    fun swipesThroughEveryPageThenSharesTheSummary() {
        val recap = novemberRecap()
        val pages = recapPages(recap)
        assertTrue("expected 6–8 pages, got ${pages.size}", pages.size in 6..8)
        val shared = mutableListOf<Shared>()
        rule.setContent {
            HrFeedbackProvider {
                RecapStory(
                    recap = recap,
                    today = LocalDate.of(2026, 12, 27),
                    onClose = {},
                    sharer = HighlightImageSharer { image, fileName, title -> shared += Shared(image.width, image.height, fileName, title) },
                )
            }
        }
        val pageOf = { page: Int ->
            InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.w2c_page_of, page, pages.size)
        }
        repeat(pages.size - 1) {
            rule.onNodeWithTag(RecapTestTags.PAGER).performTouchInput { swipeLeft() }
            rule.waitForIdle()
        }
        rule.onNodeWithTag(RecapTestTags.PAGER).assertStateDescription(pageOf(pages.size))

        rule.onNodeWithTag(RecapTestTags.SHARE).performClick()
        rule.waitUntil(timeoutMillis = 5_000) { shared.isNotEmpty() }
        val image = shared.single()
        assertEquals(1080, image.width)
        assertEquals(1920, image.height)
        assertTrue(image.fileName, image.fileName.endsWith("_summary.png"))
    }

    @Test
    fun buttonsStepForwardBackAndReplay() {
        val recap = novemberRecap()
        val pages = recapPages(recap)
        var closed = false
        rule.setContent {
            HrFeedbackProvider {
                RecapStory(recap = recap, today = LocalDate.of(2026, 12, 27), onClose = { closed = true }, sharer = HighlightImageSharer { _, _, _ -> })
            }
        }
        val pageOf = { page: Int ->
            InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.w2c_page_of, page, pages.size)
        }
        rule.onNodeWithTag(RecapTestTags.NEXT).performClick()
        rule.onNodeWithTag(RecapTestTags.NEXT).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(RecapTestTags.PAGER).assertStateDescription(pageOf(3))
        rule.onNodeWithTag(RecapTestTags.PREV).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(RecapTestTags.PAGER).assertStateDescription(pageOf(2))
        repeat(pages.size - 2) {
            rule.onNodeWithTag(RecapTestTags.NEXT).performClick()
            rule.waitForIdle()
        }
        rule.onNodeWithTag(RecapTestTags.PAGER).assertStateDescription(pageOf(pages.size))
        // On the last page the next button replays from the start.
        rule.onNodeWithTag(RecapTestTags.NEXT).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(RecapTestTags.PAGER).assertStateDescription(pageOf(1))
        rule.onNodeWithTag(RecapTestTags.CLOSE).performClick()
        assertTrue(closed)
    }
}

private fun androidx.compose.ui.test.SemanticsNodeInteraction.assertStateDescription(expected: String) =
    this.assert(androidx.compose.ui.test.SemanticsMatcher.expectValue(androidx.compose.ui.semantics.SemanticsProperties.StateDescription, expected))
