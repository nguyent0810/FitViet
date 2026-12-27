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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What the screen shows while/after reading the credits asset. */
private sealed interface CreditsLoad {
    data object Loading : CreditsLoad
    data class Loaded(val credits: ExerciseMediaCredits) : CreditsLoad
    data object Failed : CreditsLoad
}

/**
 * "Ghi công nội dung / Content credits" (nav route `credits`): attribution for every bundled exercise
 * illustration, grouped by licence, plus the bundled fonts (OFL). The CC BY-SA licences of the drawings
 * require naming the author, the licence (with a link), the source and that the files were modified —
 * all of it comes from `assets/credits/exercise_media.json`, so adding an image means adding its entry there.
 */
@Composable
fun CreditsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var load by remember { mutableStateOf<CreditsLoad>(CreditsLoad.Loading) }
    LaunchedEffect(context) {
        load = withContext(Dispatchers.IO) {
            runCatching {
                val json = context.assets.open(EXERCISE_MEDIA_CREDITS_ASSET).bufferedReader().use { it.readText() }
                CreditsLoad.Loaded(ExerciseMediaCredits.parse(json))
            }.getOrElse { CreditsLoad.Failed }
        }
    }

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
        item(key = "media-note") {
            BodyText(stringResource(R.string.credits_modified_note) + "\n" + stringResource(R.string.credits_placeholder_note))
        }
        when (val state = load) {
            CreditsLoad.Loading -> Unit
            CreditsLoad.Failed -> item(key = "media-error") { BodyText(stringResource(R.string.credits_load_error)) }
            is CreditsLoad.Loaded -> {
                state.credits.groupedByLicense().forEach { (license, credits) ->
                    item(key = "license-${license.id}") {
                        LicenseHeader(license = license, count = credits.size, onOpen = { uriHandler.openSafely(license.url) })
                    }
                    items(credits, key = { "file-${it.file}" }) { credit ->
                        MediaCreditRow(credit = credit, onOpen = { uriHandler.openSafely(credit.source) })
                    }
                }
                val ownExercises = state.credits.ownWorkExercises()
                if (ownExercises.isNotEmpty()) {
                    item(key = "own-work") {
                        OwnWorkCard(fileCount = state.credits.ownWork().size, exercises = ownExercises)
                    }
                }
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

@Composable
private fun LicenseHeader(license: CreditLicense, count: Int, onOpen: () -> Unit) {
    Column(modifier = Modifier.padding(top = 6.dp)) {
        Text(text = license.name, style = HrType.bodyM, fontWeight = FontWeight.Bold, color = HrColors.TextHi)
        BodyText(stringResource(R.string.credits_file_count, license.id, count))
        if (license.url.isNotBlank()) LinkText(text = stringResource(R.string.credits_view_license), onClick = onOpen)
    }
}

@Composable
private fun MediaCreditRow(credit: MediaCredit, onOpen: () -> Unit) {
    CreditCard(onClick = onOpen) {
        Text(
            text = credit.exercises.joinToString(" · "),
            style = HrType.labelS,
            color = HrColors.TextHi,
        )
        Text(
            text = stringResource(R.string.credits_by_author, credit.author, credit.provider),
            style = HrType.bodyXS,
            color = HrColors.TextLow,
        )
        Text(
            text = if (credit.modified) stringResource(R.string.credits_file_modified, credit.file) else credit.file,
            style = HrType.bodyXS,
            color = HrColors.TextFaint,
        )
    }
}

/** One summary card for FitViet's own drawings: no third-party author, licence or source to link to, so a
 * row per file (two per exercise) would only repeat "FitViet" a few hundred times. */
@Composable
private fun OwnWorkCard(fileCount: Int, exercises: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(HrShapes.CardSmall)
            .background(HrColors.Surface)
            .border(1.dp, HrColors.Border, HrShapes.CardSmall)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text = stringResource(R.string.credits_own_work_title), style = HrType.labelM, fontWeight = FontWeight.Bold, color = HrColors.TextHi)
        Text(text = stringResource(R.string.credits_own_work_body, exercises.size, fileCount), style = HrType.bodyXS, color = HrColors.TextLow)
        Text(text = exercises.joinToString(" · "), style = HrType.caption, color = HrColors.TextFaint)
    }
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
