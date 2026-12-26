package com.fitviet.app.ui.legal

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitviet.app.R
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors

/** One bundled open-source font and its copyright line (from licenses/fonts in the repo). */
private data class FontCredit(val name: String, val copyright: String)

private val FONT_CREDITS = listOf(
    FontCredit("Be Vietnam Pro", "Copyright 2021 The Be Vietnam Pro Project Authors (https://github.com/bettergui/BeVietnamPro)"),
    FontCredit("Bricolage Grotesque", "Copyright 2022 The Bricolage Grotesque Project Authors (https://github.com/ateliertriay/bricolage)"),
    FontCredit("Archivo", "Copyright 2020 The Archivo Project Authors (https://github.com/Omnibus-Type/Archivo)"),
    FontCredit("Anton", "Copyright 2020 The Anton Project Authors (https://github.com/googlefonts/AntonFont.git)"),
)

/**
 * Route `credits`. Minimal version: open-source font licenses only. The full content-credits
 * screen (exercise photos, videos, recipes) replaces this later; keep the route name.
 */
@Composable
fun CreditsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var showLicense by rememberSaveable { mutableStateOf(false) }
    val licenseText = remember(context) { readOflText(context) }
    LegalPage(title = stringResource(R.string.credits_title), onBack = onBack) {
        LegalCard {
            Text(
                text = stringResource(R.string.credits_fonts_heading),
                fontFamily = HrBody,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = HrColors.TextHi,
            )
            LegalBodyText(text = stringResource(R.string.credits_fonts_intro))
            FONT_CREDITS.forEach { font ->
                Text(text = font.name, fontFamily = HrBody, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = HrColors.TextHi)
                LegalCaption(text = font.copyright)
            }
            Text(
                text = stringResource(if (showLicense) R.string.credits_license_hide else R.string.credits_license_show),
                fontFamily = HrBody,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = HrColors.Accent,
                modifier = Modifier
                    .clickable(role = Role.Button) { showLicense = !showLicense }
                    .padding(vertical = 12.dp),
            )
            if (showLicense) {
                Text(text = licenseText, fontFamily = HrBody, fontSize = 12.sp, lineHeight = 17.sp, color = HrColors.TextLow)
            }
        }
    }
}

private fun readOflText(context: Context): String =
    context.resources.openRawResource(R.raw.ofl_1_1).bufferedReader(Charsets.UTF_8).use { it.readText() }
