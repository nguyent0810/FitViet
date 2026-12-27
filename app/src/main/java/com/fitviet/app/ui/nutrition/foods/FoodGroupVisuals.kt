package com.fitviet.app.ui.nutrition.foods

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.domain.FoodGroup
import com.fitviet.app.domain.FoodGroupKind
import com.fitviet.app.domain.FoodGroupSummary
import com.fitviet.app.domain.FoodTrait
import com.fitviet.app.domain.FoodTraitKind
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes

@StringRes
fun FoodGroup.labelRes(): Int = when (this) {
    FoodGroup.RICE -> R.string.food_group_rice
    FoodGroup.NOODLES -> R.string.food_group_noodles
    FoodGroup.SOUPS -> R.string.food_group_soups
    FoodGroup.MAINS -> R.string.food_group_mains
    FoodGroup.VEG_DISHES -> R.string.food_group_veg_dishes
    FoodGroup.ROLLS -> R.string.food_group_rolls
    FoodGroup.STICKY_RICE -> R.string.food_group_sticky_rice
    FoodGroup.BREAD -> R.string.food_group_bread
    FoodGroup.SNACKS -> R.string.food_group_snacks
    FoodGroup.DESSERTS -> R.string.food_group_desserts
    FoodGroup.DRINKS -> R.string.food_group_drinks
    FoodGroup.MEAT -> R.string.food_group_meat
    FoodGroup.SEAFOOD -> R.string.food_group_seafood
    FoodGroup.EGGS -> R.string.food_group_eggs
    FoodGroup.DAIRY -> R.string.food_group_dairy
    FoodGroup.LEGUMES -> R.string.food_group_legumes
    FoodGroup.VEGETABLES -> R.string.food_group_vegetables
    FoodGroup.FRUIT -> R.string.food_group_fruit
    FoodGroup.STAPLES -> R.string.food_group_staples
    FoodGroup.NUTS -> R.string.food_group_nuts
    FoodGroup.OILS -> R.string.food_group_oils
    FoodGroup.SEASONINGS -> R.string.food_group_seasonings
    FoodGroup.MINE -> R.string.food_group_mine
}

/** The group's display name; a category the app doesn't know yet shows its stored text. */
@Composable
fun foodGroupName(category: String): String = FoodGroup.of(category)?.let { stringResource(it.labelRes()) } ?: category

/** "34 món" for dishes and your own foods, "31 thực phẩm" for ingredients. */
@Composable
fun foodGroupCount(kind: FoodGroupKind, count: Int): String = when (kind) {
    FoodGroupKind.INGREDIENT -> pluralStringResource(R.plurals.foods_ingredient_count, count, count)
    FoodGroupKind.DISH, FoodGroupKind.MINE -> pluralStringResource(R.plurals.foods_dish_count, count, count)
}

@Composable
fun FoodGroupSummary.countText(): String = foodGroupCount(kind, count)

/** "Giàu đạm" — what the group is like. */
@Composable
fun FoodTrait.label(): String = stringResource(
    when (kind) {
        FoodTraitKind.RICH_FAT -> R.string.food_trait_label_rich_fat
        FoodTraitKind.RICH_PROTEIN -> R.string.food_trait_label_rich_protein
        FoodTraitKind.ENERGY_DENSE -> R.string.food_trait_label_energy_dense
        FoodTraitKind.RICH_CARB -> R.string.food_trait_label_rich_carb
        FoodTraitKind.LIGHT -> R.string.food_trait_label_light
        FoodTraitKind.TYPICAL -> R.string.food_trait_label_typical
    },
)

/** "~23 g/100 g" or "~81 kcal/100 g" — the median the trait is about. */
@Composable
fun FoodTrait.valueText(): String = when (kind) {
    FoodTraitKind.RICH_FAT, FoodTraitKind.RICH_PROTEIN, FoodTraitKind.RICH_CARB -> stringResource(R.string.food_trait_value_g, value)
    FoodTraitKind.ENERGY_DENSE, FoodTraitKind.LIGHT, FoodTraitKind.TYPICAL -> stringResource(R.string.food_trait_value_kcal, value)
}

/** The spelled-out trait for TalkBack ("Giàu đạm, khoảng 23 gam mỗi 100 gam"). */
@Composable
fun FoodTrait.spoken(): String = stringResource(
    when (kind) {
        FoodTraitKind.RICH_FAT -> R.string.food_trait_rich_fat_cd
        FoodTraitKind.RICH_PROTEIN -> R.string.food_trait_rich_protein_cd
        FoodTraitKind.ENERGY_DENSE -> R.string.food_trait_energy_dense_cd
        FoodTraitKind.RICH_CARB -> R.string.food_trait_rich_carb_cd
        FoodTraitKind.LIGHT -> R.string.food_trait_light_cd
        FoodTraitKind.TYPICAL -> R.string.food_trait_typical_cd
    },
    value,
)

/** The group's pictogram on a tinted rounded square. */
@Composable
fun FoodGroupBadge(group: FoodGroup?, modifier: Modifier = Modifier, size: Dp = 44.dp, iconSize: Dp = 24.dp) {
    Box(
        modifier = modifier.size(size).clip(HrShapes.ButtonSmall).background(HrColors.SurfaceAccent),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = FitVietIcons.forFoodGroup(group), contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(iconSize))
    }
}
