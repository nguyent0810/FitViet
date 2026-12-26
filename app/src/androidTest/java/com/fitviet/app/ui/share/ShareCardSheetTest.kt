package com.fitviet.app.ui.share

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fitviet.app.domain.MuscleGroup
import com.fitviet.app.ui.common.HrFeedbackProvider
import com.fitviet.app.ui.theme.FitVietTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Plan W1-A Compose checks: open the sheet, switch template, switch ratio (and theme). */
@RunWith(AndroidJUnit4::class)
class ShareCardSheetTest {
    @get:Rule val rule = createComposeRule()

    private fun model(prs: List<SharePr>) = ShareCardModel.from(
        ShareCardInput("Thân trên A", LocalDate.of(2026, 12, 26), 3_480, 12_450.0, 22, 186, prs, listOf(MuscleGroup.CHEST), 4),
    )

    private fun host(model: ShareCardModel) {
        rule.setContent {
            FitVietTheme {
                HrFeedbackProvider {
                    var open by remember { mutableStateOf(false) }
                    Box(Modifier.fillMaxSize()) {
                        Text("open", Modifier.testTag("open").clickable { open = true })
                        if (open) ShareCardSheet(model = model, onDismiss = { open = false }, shareText = "text")
                    }
                }
            }
        }
    }

    private fun previewRatio(): Float {
        val b = rule.onNodeWithTag(ShareSheetTags.PREVIEW).getBoundsInRoot()
        return b.height.value / b.width.value
    }

    @Test
    fun opensAndSwitchesTemplateRatioAndTheme() {
        host(model(listOf(SharePr("Đẩy ngực", 82.5))))
        rule.onNodeWithTag("open").performClick()
        rule.onNodeWithTag(ShareSheetTags.SHEET).assertIsDisplayed()
        rule.onNodeWithTag(ShareSheetTags.PREVIEW).assertIsDisplayed()
        rule.onNodeWithTag(ShareSheetTags.SHARE).assertIsDisplayed()
        rule.onNodeWithTag(ShareSheetTags.SHARE_TEXT).assertIsDisplayed()

        // Template
        rule.onNodeWithTag(ShareSheetTags.template(ShareTemplate.SUMMARY)).assertIsSelected()
        rule.onNodeWithTag(ShareSheetTags.template(ShareTemplate.PR)).performClick()
        rule.onNodeWithTag(ShareSheetTags.template(ShareTemplate.PR)).assertIsSelected()
        rule.onNodeWithTag(ShareSheetTags.template(ShareTemplate.SUMMARY)).assertIsNotSelected()
        rule.onNodeWithTag(ShareSheetTags.template(ShareTemplate.MINIMAL)).performClick()
        rule.onNodeWithTag(ShareSheetTags.template(ShareTemplate.MINIMAL)).assertIsSelected()

        // Ratio: the preview follows 9:16, then 4:5.
        rule.onNodeWithTag(ShareSheetTags.ratio(ShareRatio.STORY)).assertIsSelected()
        assertEquals(16f / 9f, previewRatio(), 0.03f)
        rule.onNodeWithTag(ShareSheetTags.ratio(ShareRatio.POST)).performClick()
        rule.onNodeWithTag(ShareSheetTags.ratio(ShareRatio.POST)).assertIsSelected()
        rule.waitForIdle()
        assertEquals(5f / 4f, previewRatio(), 0.03f)

        // Theme
        rule.onNodeWithTag(ShareSheetTags.theme(ShareTheme.DARK)).assertIsSelected()
        rule.onNodeWithTag(ShareSheetTags.theme(ShareTheme.LIGHT)).performClick()
        rule.onNodeWithTag(ShareSheetTags.theme(ShareTheme.LIGHT)).assertIsSelected()
    }

    @Test
    fun prTemplateIsDisabledWithoutARecord() {
        host(model(emptyList()))
        rule.onNodeWithTag("open").performClick()
        rule.onNodeWithTag(ShareSheetTags.template(ShareTemplate.PR)).assertIsNotEnabled()
        rule.onNodeWithTag(ShareSheetTags.template(ShareTemplate.SUMMARY)).assertIsSelected()
    }
}
