package com.fitviet.app.ui.legal

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import com.fitviet.app.R
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.PillShape
import com.fitviet.app.ui.theme.HrType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val version = remember(context) { appVersion(context) }
    LegalPage(title = stringResource(R.string.about_title), onBack = onBack) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // The launcher icon as the home screen shows it: both adaptive layers, the 108dp canvas
            // scaled so its central 72dp fills the tile (same in light and dark theme).
            Box(
                modifier = Modifier.size(88.dp).clip(HrShapes.CardHero),
                contentAlignment = Alignment.Center,
            ) {
                // Decorative: the app name right below says the same thing.
                Image(painter = painterResource(R.drawable.ic_launcher_background), contentDescription = null, modifier = Modifier.requiredSize(132.dp))
                Image(painter = painterResource(R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.requiredSize(132.dp))
            }
            Text(text = stringResource(R.string.app_name), style = HrType.headlineL, color = HrColors.TextHi)
            Text(
                text = stringResource(R.string.about_version, version.first, version.second),
                style = HrType.bodyS,
                color = HrColors.Accent,
            )
            Text(
                text = stringResource(R.string.about_tagline),
                style = HrType.bodyM,
                color = HrColors.TextMid,
                textAlign = TextAlign.Center,
            )
            // r2-craft-rest: the three promises, said once, quietly, where people look for "who made
            // this". Three chips that wrap as whole phrases; TalkBack reads them as one line.
            val promise = stringResource(R.string.r2cr_about_promise)
            FlowRow(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .clearAndSetSemantics { contentDescription = promise },
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(R.string.r2cr_about_promise_free, R.string.r2cr_about_promise_no_ads, R.string.r2cr_about_promise_data).forEach { res ->
                    Row(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(HrColors.SurfaceAccent)
                            .border(1.dp, HrColors.BorderAccentDim, PillShape)
                            .padding(start = 10.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(imageVector = FitVietIcons.Check, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(16.dp))
                        Text(text = stringResource(res), style = HrType.labelS, color = HrColors.TextHi)
                    }
                }
            }
        }
        LegalCard { LegalBodyText(text = stringResource(R.string.about_body)) }
        LegalCaption(text = stringResource(R.string.about_offline_note))
    }
}

/** versionName and versionCode of the installed build (versionCode comes from CI, see app/build.gradle.kts). */
private fun appVersion(context: Context): Pair<String, Int> {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return info.versionName.orEmpty() to PackageInfoCompat.getLongVersionCode(info).toInt()
}
