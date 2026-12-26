package com.fitviet.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.data.preferences.ThemeMode
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType

/** The rest times offered in Settings, in seconds. A stored value outside this list (possible
 * only through a restored backup, and always within `SettingsEntity`'s min/max) is still shown on
 * the Settings row; the sheet then simply has no option highlighted. */
internal val REST_SECONDS_OPTIONS = listOf(30, 45, 60, 90, 120, 180)

/** Settings › Tập luyện › "Nghỉ giữa các set". */
@Composable
fun RestTimePickerSheet(selectedSeconds: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    ChoiceSheet(
        title = stringResource(R.string.settings_rest_sheet_title),
        hint = stringResource(R.string.settings_rest_sheet_hint),
        options = REST_SECONDS_OPTIONS.map { ChoiceOption(it, stringResource(R.string.settings_rest_seconds, it)) },
        selected = selectedSeconds,
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}

/** Settings › Tập luyện › "Kiểu set". */
@Composable
fun SetStylePickerSheet(ascending: Boolean, onSelect: (Boolean) -> Unit, onDismiss: () -> Unit) {
    ChoiceSheet(
        title = stringResource(R.string.settings_set_style_row),
        hint = stringResource(R.string.settings_set_style_hint),
        options = listOf(
            ChoiceOption(false, stringResource(R.string.settings_set_style_straight), stringResource(R.string.settings_set_style_straight_desc)),
            ChoiceOption(true, stringResource(R.string.settings_set_style_ascending), stringResource(R.string.settings_set_style_ascending_desc)),
        ),
        selected = ascending,
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}

/** Settings › Hiển thị › "Giao diện" (P1-11). */
@Composable
fun ThemePickerSheet(selected: ThemeMode, onSelect: (ThemeMode) -> Unit, onDismiss: () -> Unit) {
    ChoiceSheet(
        title = stringResource(R.string.settings_theme_row),
        hint = null,
        options = listOf(
            ChoiceOption(ThemeMode.System, stringResource(R.string.settings_theme_system), stringResource(R.string.settings_theme_system_desc)),
            ChoiceOption(ThemeMode.Dark, stringResource(R.string.settings_theme_dark), stringResource(R.string.settings_theme_dark_desc)),
            ChoiceOption(ThemeMode.Light, stringResource(R.string.settings_theme_light), stringResource(R.string.settings_theme_light_desc)),
        ),
        selected = selected,
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}

private data class ChoiceOption<T>(val value: T, val label: String, val description: String? = null)

/** A single-choice list, same sheet + bordered-row +
 * selection-dot look as `ui/workout/TechniquePickerSheet`. Picking an option is the whole
 * interaction: [onSelect] fires and the caller closes the sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ChoiceSheet(
    title: String,
    hint: String?,
    options: List<ChoiceOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    // Fully expanded from the start: at half height a 640dp-tall screen cuts off the longer options.
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = HrColors.Surface) {
        Column(
            modifier = Modifier
                .padding(horizontal = HrDimens.ScreenPaddingHorizontal)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = HrType.titleM,
                color = HrColors.TextHi,
            )
            if (hint != null) {
                Text(
                    text = hint,
                    style = HrType.bodyS,
                    color = HrColors.TextLow,
                )
            }
            Column(
                modifier = Modifier.selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                options.forEach { option ->
                    val isSelected = option.value == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(HrShapes.CardSmall)
                            .background(if (isSelected) HrColors.SurfaceAccent else HrColors.Surface)
                            .border(
                                width = if (isSelected) Dimens.SelectedBorderWidth else Dimens.IdleBorderWidth,
                                color = if (isSelected) HrColors.Accent else HrColors.Border,
                                shape = HrShapes.CardSmall,
                            )
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSelect(option.value) },
                            )
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = option.label,
                                style = HrType.labelL,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) HrColors.Accent else HrColors.TextHi,
                            )
                            option.description?.let {
                                Text(text = it, style = HrType.bodyS, color = HrColors.TextLow)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(color = if (isSelected) HrColors.Accent else Color.Transparent, shape = CircleShape)
                                .border(width = 1.5.dp, color = if (isSelected) Color.Transparent else HrColors.Border, shape = CircleShape),
                        )
                    }
                }
            }
        }
    }
}
