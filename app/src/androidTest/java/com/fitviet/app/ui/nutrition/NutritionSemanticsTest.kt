package com.fitviet.app.ui.nutrition

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.domain.FoodPortion
import com.fitviet.app.domain.KcalRingMode
import com.fitviet.app.domain.MealEntryType
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.MealSlotGroup
import com.fitviet.app.domain.NutritionTargets
import com.fitviet.app.domain.NutritionTotals
import com.fitviet.app.domain.NutritionWeek
import com.fitviet.app.ui.theme.FitVietTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * W3-B acceptance on the nutrition day view's building blocks: every element you can tap has a
 * TalkBack label and a touch target of at least 48 dp, at font scale 1.0 and at 2.0 (where the key
 * texts must still be on screen).
 */
@RunWith(AndroidJUnit4::class)
class NutritionSemanticsTest {
    @get:Rule
    val rule = createComposeRule()

    private val today = 20_449L // a Wednesday
    private val targets = NutritionTargets.DEFAULT

    private val pho = FoodEntity(
        id = 1,
        nameVi = "Phở bò tái",
        nameEn = "Rare beef pho",
        category = "Phở, bún, mì",
        descriptionVi = "",
        kcalPer100g = 119,
        proteinG = 7.0,
        carbG = 14.0,
        fatG = 3.0,
        servingSizeG = 450.0,
        servingUnit = "1 tô",
    )

    private val meals = listOf(
        MealEntity(id = 1, epochDay = today, slot = MealSlot.LUNCH.stored, nameVi = "Phở bò tái", kcal = 537, proteinG = 32, carbG = 63, fatG = 14, entryType = MealEntryType.FOOD.name, foodId = 1, grams = 450.0, servings = 1.0),
        MealEntity(id = 2, epochDay = today, slot = MealSlot.LUNCH.stored, nameVi = "Trà đá", kcal = 0, proteinG = 0, carbG = 0, fatG = 0),
    )

    @Composable
    private fun DayBlocks() {
        Column(modifier = Modifier.width(360.dp)) {
            QuickAddButton(onClick = {})
            DaySwitcher(epochDay = today - 3, todayEpochDay = today, onPrevious = {}, onNext = {}, onPick = {}, onToday = {})
            SummaryCard(totals = NutritionTotals(537, 32, 63, 14), targets = targets, mode = KcalRingMode.DEFICIT_OR_MAINTAIN)
            TargetsSourceRow(hasBodyProfile = false, onClick = {})
            ProfilePromptCard(defaultKcal = 2200, onStart = {}, onLater = {})
            SlotCard(
                group = MealSlotGroup(MealSlot.LUNCH, meals, NutritionTotals(537, 32, 63, 14)),
                previous = null,
                foodUnits = mapOf(1L to "tô"),
                sizedFoods = setOf(1L),
                onAdd = {},
                onRepeat = {},
                onOpenEntry = {},
                onDeleteEntry = {},
            )
            SlotCard(
                group = MealSlotGroup(MealSlot.DINNER, emptyList(), NutritionTotals()),
                previous = PreviousSlotSummary(count = 2, kcal = 640),
                foodUnits = emptyMap(),
                sizedFoods = emptySet(),
                onAdd = {},
                onRepeat = {},
                onOpenEntry = {},
                onDeleteEntry = {},
            )
            NutritionBrowseLinks(onOpenFoods = {}, onOpenRecipes = {})
        }
    }

    @Composable
    private fun PortionBlocks() {
        Column(modifier = Modifier.width(360.dp)) {
            PortionEditor(food = pho, portion = FoodPortion.Servings(1.0), amountText = "1", onChange = { _, _ -> })
            ServingsEditor(servings = 1.5, onChange = {})
        }
    }

    @Composable
    private fun WeekBlock() {
        val weekStart = NutritionWeek.weekStart(today)
        NutritionWeekCard(
            week = NutritionWeek.summarize(meals, weekStart, today),
            selectedDay = today,
            todayEpochDay = today,
            targets = targets,
            onSelectDay = {},
            modifier = Modifier.width(360.dp),
        )
    }

    private fun string(id: Int): String = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun show(fontScale: Float = 1f, content: @Composable () -> Unit) {
        rule.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                FitVietTheme { content() }
            }
        }
    }

    private fun assertTappablesAreLabelledAndBigEnough() {
        val nodes = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue("expected tappable elements", nodes.isNotEmpty())
        val density = rule.density
        val problems = nodes.mapNotNull { node ->
            val config = node.config
            val label = listOfNotNull(
                config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(),
                config.getOrNull(SemanticsProperties.Text)?.joinToString(),
            ).joinToString().trim()
            val bounds = node.touchBoundsInRoot
            val widthDp = with(density) { bounds.width.toDp() }
            val heightDp = with(density) { bounds.height.toDp() }
            when {
                label.isEmpty() -> "unlabelled tappable at $bounds"
                widthDp < 47.5.dp || heightDp < 47.5.dp -> "\"$label\" is ${widthDp.value}x${heightDp.value} dp"
                else -> null
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun dayViewTappablesAreLabelledAndBigEnough() {
        show { DayBlocks() }
        assertTappablesAreLabelledAndBigEnough()
    }

    @Test
    fun portionEditorsAreLabelledAndBigEnough() {
        show { PortionBlocks() }
        assertTappablesAreLabelledAndBigEnough()
    }

    @Test
    fun weekCardDaysAreLabelledAndBigEnough() {
        show { WeekBlock() }
        assertTappablesAreLabelledAndBigEnough()
    }

    @Test
    fun fontScaleTwoKeepsTheDayViewUsable() {
        show(fontScale = 2f) { DayBlocks() }
        rule.onNodeWithText(string(R.string.food_log_quick_add)).assertIsDisplayed()
        assertTappablesAreLabelledAndBigEnough()
    }

    @Test
    fun fontScaleTwoKeepsThePortionEditorUsable() {
        show(fontScale = 2f) { PortionBlocks() }
        rule.onNodeWithText(string(R.string.w2j_size_medium)).assertIsDisplayed()
        assertTappablesAreLabelledAndBigEnough()
    }
}
