package com.fitviet.app.ui.startup

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitviet.app.R
import com.fitviet.app.data.local.DatabaseCompatibility
import com.fitviet.app.ui.common.HrMessenger
import com.fitviet.app.ui.common.HrSnackbarOverlay
import com.fitviet.app.ui.common.LocalHrMessenger
import com.fitviet.app.ui.common.pressScale
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrDimens
import com.fitviet.app.ui.theme.HrDisplay
import com.fitviet.app.ui.theme.HrShapes

/**
 * Shown instead of the app when the database on the device was written by a newer FitViet (the
 * user installed an older build over it). The file is left untouched; the only way forward is
 * updating the app.
 */
@Composable
fun DatabaseNewerScreen(problem: DatabaseCompatibility.NewerThanApp) {
    val context = LocalContext.current
    val messenger = LocalHrMessenger.current
    HrSnackbarOverlay(modifier = Modifier.fillMaxSize().background(HrColors.Bg).safeDrawingPadding()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = HrDimens.ScreenPaddingHorizontal, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.db_newer_title),
                    fontFamily = HrDisplay,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp,
                    color = HrColors.TextHi,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.db_newer_body, problem.foundVersion, problem.supportedVersion),
                    fontFamily = HrBody,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = HrColors.TextMid,
                    textAlign = TextAlign.Center,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = HrDimens.CtaHeight)
                        .pressScale(onClick = { openStoreListing(context, messenger) })
                        .clip(HrShapes.ButtonCta)
                        .background(HrColors.AccentFill)
                        .padding(vertical = HrDimens.CtaPaddingVertical),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.db_newer_open_store),
                        fontFamily = HrBody,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = HrColors.OnAccent,
                    )
                }
            }
        }
    }
}

private fun openStoreListing(context: Context, messenger: HrMessenger) {
    val marketUri = Uri.parse("market://details?id=${context.packageName}")
    val webUri = Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
    for (uri in listOf(marketUri, webUri)) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (e: ActivityNotFoundException) {
            // Try the next way of opening the listing.
        }
    }
    messenger.showError(R.string.db_newer_store_unavailable)
}
