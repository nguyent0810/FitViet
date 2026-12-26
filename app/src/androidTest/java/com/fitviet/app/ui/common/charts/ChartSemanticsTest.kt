package com.fitviet.app.ui.common.charts

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fitviet.app.domain.ActivityHeatmapCalculator
import com.fitviet.app.domain.MuscleRegion
import com.fitviet.app.domain.ProgressSession
import com.fitviet.app.ui.common.musclemap.ExerciseMuscleMap
import com.fitviet.app.ui.common.musclemap.MuscleBodyMap
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * W2-H acceptance: every chart exposes a TalkBack summary (contentDescription), and the muscle map
 * selects a muscle when tapped.
 */
@RunWith(AndroidJUnit4::class)
class ChartSemanticsTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun barChartHasDescription() {
        rule.setContent {
            HrBarChart(values = listOf(1000.0, 2500.0, 1800.0), xLabels = listOf("a", "b", "c"), selectedIndex = 2, onSelect = {}, description = "bar summary")
        }
        rule.onNodeWithContentDescription("bar summary").assertIsDisplayed()
    }

    @Test
    fun lineChartHasDescription() {
        rule.setContent {
            HrLineChart(values = listOf(80.0, 85.0, 90.0), startLabel = "1/12", endLabel = "20/12", description = "line summary", prIndex = 2, prLabel = "PR 90 kg")
        }
        rule.onNodeWithContentDescription("line summary").assertIsDisplayed()
    }

    @Test
    fun heatCalendarHasDescriptionAndSelectsDays() {
        val today = LocalDate.of(2026, 12, 23)
        val heatmap = ActivityHeatmapCalculator.build(listOf(ProgressSession(today, 1000.0, 3600)), today)
        var picked: LocalDate? = null
        rule.setContent {
            // Wide enough that nothing scrolls, so the tap lands on a known column.
            Box(Modifier.wrapContentWidth(unbounded = true)) {
                HeatCalendar(heatmap = heatmap, selectedDate = null, onSelectDay = { picked = it }, description = "heat summary", modifier = Modifier.width(1000.dp))
            }
        }
        rule.onNodeWithContentDescription("heat summary").assertIsDisplayed()
        // Today (Wednesday, row 2) sits in the last column (51).
        rule.onNodeWithTag("heat_calendar", useUnmergedTree = true).performTouchInput {
            val pitch = 16.dp.toPx()
            click(Offset(51 * pitch + 6.dp.toPx(), 18.dp.toPx() + 2 * pitch + 6.dp.toPx()))
        }
        rule.waitForIdle()
        assertEquals(today, picked)
    }

    @Test
    fun muscleMapHasDescriptionAndSelectsChest() {
        var selected: MuscleRegion? by mutableStateOf(null)
        rule.setContent {
            Column {
                MuscleBodyMap(levels = mapOf(MuscleRegion.CHEST to 4), description = "map summary", selected = selected, onSelect = { selected = it })
            }
        }
        rule.onNodeWithContentDescription("map summary").assertIsDisplayed()
        // Chest centre in figure units is about (78, 115) of a 436-unit-wide canvas.
        rule.onNodeWithTag("muscle_map").performTouchInput {
            val scale = width / 436f
            click(Offset(78f * scale, 115f * scale))
        }
        rule.waitForIdle()
        assertEquals(MuscleRegion.CHEST, selected)
    }

    @Test
    fun exerciseMapDescribesPrimaryAndSecondary() {
        rule.setContent {
            ExerciseMuscleMap(primaryLabel = "Ngực · chính", secondaryLabels = listOf("Vai trước"), groupCode = "CHEST")
        }
        rule.onAllNodes(hasContentDescription("Ngực", substring = true).or(hasContentDescription("Chest", substring = true)))
            .assertCountEquals(1)
    }
}
