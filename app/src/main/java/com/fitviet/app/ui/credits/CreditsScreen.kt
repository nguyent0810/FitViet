package com.fitviet.app.ui.credits

import android.content.ActivityNotFoundException
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitviet.app.R
import com.fitviet.app.ui.common.HrBackChip
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType

/**
 * "Ghi công nội dung / Content credits" (nav route `credits`): FitViet's own exercise animations (no
 * third-party images ship), the exercise text data (free-exercise-db, Unlicense), the food data (USDA,
 * CC0), the skill-tree sources and the bundled fonts (OFL).
 */
@Composable
fun CreditsScreen(onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(HrColors.Bg),
        contentPadding = PaddingValues(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HrBackChip(onClick = onBack)
                Text(
                    text = stringResource(R.string.credits_title),
                    style = HrType.headlineM,
                    color = HrColors.TextHi,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
            }
        }
        item(key = "intro") { BodyText(stringResource(R.string.credits_intro)) }

        item(key = "media-title") { SectionTitle(stringResource(R.string.credits_section_exercise_media)) }
        item(key = "media-own") {
            InfoCard {
                Text(text = stringResource(R.string.credits_motion_title), style = HrType.labelM, fontWeight = FontWeight.Bold, color = HrColors.TextHi)
                Text(text = stringResource(R.string.credits_motion_body), style = HrType.bodyXS, color = HrColors.TextLow)
            }
        }

        item(key = "food-data-title") { SectionTitle(stringResource(R.string.credits_section_food_data)) }
        item(key = "food-data") {
            CreditCard(onClick = { uriHandler.openSafely(USDA_FDC_URL) }) {
                Text(text = USDA_FDC_NAME, style = HrType.labelM, color = HrColors.TextHi)
                Text(
                    text = stringResource(R.string.credits_food_data_body),
                    style = HrType.bodyXS,
                    color = HrColors.TextLow,
                )
            }
        }

        // R2 — the exercise list/classification partly comes from free-exercise-db's text (Unlicense).
        item(key = "exercise-data-title") { SectionTitle(stringResource(R.string.r2lib_credits_section)) }
        item(key = "exercise-data") {
            CreditCard(onClick = { uriHandler.openSafely(FREE_EXERCISE_DB_URL) }) {
                Text(text = FREE_EXERCISE_DB_NAME, style = HrType.labelM, color = HrColors.TextHi)
                Text(text = stringResource(R.string.r2lib_credits_body), style = HrType.bodyXS, color = HrColors.TextLow)
                Text(text = stringResource(R.string.r2lib_credits_link), style = HrType.bodyXS, color = HrColors.Accent)
            }
        }

        // W3-F — the calisthenics skill trees follow these public progressions (text is FitViet's own).
        item(key = "skills-sources-title") { SectionTitle(stringResource(R.string.w3f_credits_section)) }
        item(key = "skills-sources") { BodyText(stringResource(R.string.w3f_sources_body)) }

        item(key = "fonts-title") { SectionTitle(stringResource(R.string.credits_section_fonts)) }
        items(BUNDLED_FONTS, key = { "font-${it.name}" }) { font ->
            CreditCard(onClick = { uriHandler.openSafely(font.projectUrl) }) {
                Text(text = font.name, style = HrType.labelM, color = HrColors.TextHi)
                Text(text = "${font.copyright} · $OFL_NAME", style = HrType.bodyXS, color = HrColors.TextLow)
            }
        }
        item(key = "ofl") {
            LinkText(text = stringResource(R.string.credits_view_license_named, OFL_NAME), onClick = { uriHandler.openSafely(OFL_URL) })
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = HrType.titleS,
        fontWeight = FontWeight.Bold,
        color = HrColors.TextHi,
        modifier = Modifier.padding(top = 10.dp),
    )
}

@Composable
private fun BodyText(text: String) {
    Text(text = text, style = HrType.bodyXS, color = HrColors.TextLow)
}

@Composable
private fun LinkText(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = HrType.labelS,
        color = HrColors.Accent,
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 12.dp),
    )
}

/** A non-link card (nothing external to open). */
@Composable
private fun InfoCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) { content() }
}

@Composable
private fun CreditCard(onClick: () -> Unit, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) { content() }
}

/** P1-6 — source of the nutrient values in the bundled food dataset (`assets/foods/vn_foods.json`). */
private const val USDA_FDC_NAME = "USDA FoodData Central"
private const val USDA_FDC_URL = "https://fdc.nal.usda.gov/"

/** Opening a link must never crash the screen (no browser installed, malformed URL). */
private fun UriHandler.openSafely(url: String) {
    if (url.isBlank()) return
    try {
        openUri(url)
    } catch (_: ActivityNotFoundException) {
    } catch (_: IllegalArgumentException) {
    }
}
