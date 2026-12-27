package com.fitviet.app.ui.nutrition.foods

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.domain.FoodSort
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.ui.common.HrMessageKind
import com.fitviet.app.ui.common.HrMessenger
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.nutrition.FoodLogIconButton
import com.fitviet.app.ui.nutrition.PortionContent
import com.fitviet.app.ui.nutrition.foodMeta
import com.fitviet.app.ui.nutrition.labelRes
import com.fitviet.app.ui.nutrition.rememberFullSheetState
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.util.formatVi
import java.time.LocalTime
import kotlin.math.roundToInt

/** Test hooks for the Maestro food-library flow (09). */
object FoodLibraryTags {
    const val SEARCH = "food_library_search"
    fun addButton(foodId: Long) = "food_add_$foodId"
}

/** Search box of the food library: local text (no cursor jumps while the list filters), clear button. */
@Composable
internal fun FoodSearchField(initialText: String, onTextChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var text by rememberSaveable { mutableStateOf(initialText) }
    val focusManager = LocalFocusManager.current
    val searchLabel = stringResource(R.string.foods_search_cd)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget)
            .clip(HrShapes.ButtonSmall)
            .background(HrColors.SurfaceInput)
            .border(1.dp, if (text.isNotEmpty()) HrColors.BorderAccentDim else HrColors.BorderSoft, HrShapes.ButtonSmall)
            .padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = FitVietIcons.Search, contentDescription = null, tint = HrColors.TextLow, modifier = Modifier.size(20.dp))
        Box(modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
            if (text.isEmpty()) {
                Text(text = stringResource(R.string.foods_search_hint), style = HrType.bodyM, color = HrColors.TextFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = text,
                onValueChange = {
                    text = it.replace('\n', ' ').take(FoodLibraryViewModel.MAX_QUERY)
                    onTextChange(text)
                },
                singleLine = true,
                textStyle = HrType.bodyM.copy(color = HrColors.TextHi),
                cursorBrush = SolidColor(HrColors.Accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth().testTag(FoodLibraryTags.SEARCH).semantics { contentDescription = searchLabel },
            )
        }
        if (text.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(Dimens.MinTouchTarget)
                    .clickable(role = Role.Button) {
                        text = ""
                        onTextChange("")
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = FitVietIcons.Close, contentDescription = stringResource(R.string.foods_search_clear_cd), tint = HrColors.TextLow, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * One food: name (and the English name when it differs), the default portion with its kcal, and the
 * nutrients per 100 g with the one the list is sorted by in the accent colour. Tapping the row or
 * its "+" opens the portion sheet. [groupLabel] names the group in flat search results.
 */
@Composable
internal fun FoodBrowseRow(
    food: FoodEntity,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    sort: FoodSort? = null,
    groupLabel: String? = null,
) {
    val meta = foodMeta(food)
    val kcal = formatVi(food.kcalPer100g)
    val p = food.proteinG.roundToInt().toString()
    val c = food.carbG.roundToInt().toString()
    val f = food.fatG.roundToInt().toString()
    val per100Cd = stringResource(R.string.foods_per_100g_cd, kcal, p, c, f)
    val rowCd = listOfNotNull(food.nameVi, groupLabel, meta, per100Cd).joinToString(", ")
    val accent = HrColors.Accent
    val strong = HrColors.TextHi
    val per100 = buildAnnotatedString {
        val parts = stringResource(R.string.foods_per_100g, kcal, p, c, f).split(" · ")
        parts.forEachIndexed { index, part ->
            if (index > 0) append(" · ")
            val highlighted = (index == 0 && sort == FoodSort.KCAL_ASC) || (index == 1 && sort == FoodSort.PROTEIN_DESC)
            when {
                highlighted -> withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold)) { append(part) }
                index == 0 -> withStyle(SpanStyle(color = strong, fontWeight = FontWeight.SemiBold)) { append(part) }
                else -> append(part)
            }
        }
        append(" ")
        append(stringResource(R.string.foods_per_100g_unit))
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .clickable(role = Role.Button, onClick = onAdd)
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(vertical = 2.dp).clearAndSetSemantics { contentDescription = rowCd },
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(text = food.nameVi, style = HrType.labelL, color = HrColors.TextHi, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val secondary = listOfNotNull(groupLabel, meta).joinToString(" · ")
            Text(text = secondary, style = HrType.bodyXS, color = HrColors.TextLow, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(text = per100, style = HrType.caption, color = HrColors.TextMid, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        FoodLogIconButton(
            icon = FitVietIcons.Plus,
            contentDescription = stringResource(R.string.foods_add_cd, food.nameVi),
            onClick = onAdd,
            filled = true,
            modifier = Modifier.testTag(FoodLibraryTags.addButton(food.id)),
        )
    }
}

/**
 * The quick-add portion picker on its own (same content as Thêm nhanh's second step): amount, live
 * kcal and macros, meal chips, "Thêm vào bữa …". Opens on the meal of the hour.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FoodPortionSheet(food: FoodEntity, logger: FoodLibraryLogger, onDismiss: () -> Unit) {
    val sheetState = rememberFullSheetState()
    var slot by remember { mutableStateOf(MealSlot.forHour(LocalTime.now().hour)) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .padding(horizontal = Dimens.ScreenPaddingHorizontal),
        ) {
            PortionContent(
                food = food,
                slot = slot,
                onSlot = { slot = it },
                onBack = onDismiss,
                // The sheet flips its own star; it hands over the food as it was before the tap.
                onToggleFavorite = logger::toggleFavorite,
                onEdit = {},
                onDelete = {},
                onAdd = { portion ->
                    logger.log(food, portion, slot)
                    onDismiss()
                },
                manageable = false,
            )
        }
    }
}

/** Confirms a library add (haptic + snackbar with undo) or reports a failure. */
@Composable
internal fun FoodLibraryEventsEffect(logger: FoodLibraryLogger, messenger: HrMessenger, onConfirm: () -> Unit) {
    val slotNames = MealSlot.entries.associateWith { stringResource(it.labelRes()) }
    LaunchedEffect(logger, messenger) {
        logger.events.collect { event ->
            when (event) {
                is FoodLibraryEvent.Logged -> {
                    onConfirm()
                    messenger.show(
                        R.string.foods_logged,
                        event.name,
                        slotNames.getValue(event.slot).lowercase(),
                        formatVi(event.kcal),
                        kind = HrMessageKind.Success,
                        actionLabel = R.string.food_log_undo,
                        onAction = { logger.undo(event.mealId) },
                    )
                }
                FoodLibraryEvent.Failed -> messenger.showError(R.string.food_log_failed)
            }
        }
    }
}
