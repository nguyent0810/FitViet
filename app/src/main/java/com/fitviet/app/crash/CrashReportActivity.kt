package com.fitviet.app.crash

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.fitviet.app.R
import com.fitviet.app.data.preferences.ThemePreferences
import com.fitviet.app.ui.icons.FitVietIcons
import com.fitviet.app.ui.theme.Dimens
import com.fitviet.app.ui.theme.FitVietTheme
import com.fitviet.app.ui.theme.HrColors
import com.fitviet.app.ui.theme.HrShapes
import com.fitviet.app.ui.theme.HrType
import com.fitviet.app.ui.theme.ThemeController
import org.acra.dialog.CrashReportDialogHelper

/**
 * P1-15 — the "FitViet vừa gặp lỗi" dialog ACRA opens after a crash (configured as ACRA's
 * `reportDialogClass`, declared in the `:acra` process in the manifest).
 *
 * A Compose dialog in the app's own design instead of ACRA's stock framework dialog: same palette as
 * the theme saved in Settings, and an AppCompatActivity so AppCompat applies the language chosen in
 * the app (on Android 12 and lower the system language can differ from it).
 *
 * "Gửi qua email" stores the optional comment and lets ACRA hand the report to the user's email app;
 * "Không gửi", Back or tapping outside deletes the report. Nothing else can send it.
 */
class CrashReportActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val helper = try {
            CrashReportDialogHelper(this, intent)
        } catch (e: IllegalArgumentException) {
            // Started without ACRA's extras (not by ACRA): nothing to report.
            finish()
            return
        }
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        Snapshot.withMutableSnapshot {
            HrColors.palette = ThemeController.paletteFor(ThemePreferences.readStoredMode(this), systemDark)
        }
        // The report can only leave as an email. Without an email app ACRA would keep the approved
        // report and fail silently on every start, so say so up front and offer only "Đóng".
        val hasEmailApp = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).resolveActivity(packageManager) != null
        setContent {
            FitVietTheme {
                CrashReportDialog(
                    hasEmailApp = hasEmailApp,
                    onSend = { comment ->
                        helper.sendCrash(comment.trim().takeIf { it.isNotEmpty() }, null)
                        finish()
                    },
                    onDismiss = {
                        helper.cancelReports()
                        finish()
                    },
                )
            }
        }
    }
}

private const val MAX_COMMENT_LENGTH = 500

@Composable
private fun CrashReportDialog(hasEmailApp: Boolean, onSend: (comment: String) -> Unit, onDismiss: () -> Unit) {
    var comment by rememberSaveable { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .clip(HrShapes.CardHero)
                .background(HrColors.Surface)
                .border(1.dp, HrColors.Border, HrShapes.CardHero)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier.size(52.dp).clip(CircleShape).background(HrColors.SurfaceAccent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = FitVietIcons.Alert, contentDescription = null, tint = HrColors.Accent, modifier = Modifier.size(26.dp))
            }
            Text(
                text = stringResource(R.string.crash_dialog_title),
                style = HrType.titleL,
                color = HrColors.TextHi,
                modifier = Modifier.semantics { heading() },
            )
            Text(text = stringResource(R.string.crash_dialog_text), style = HrType.bodyM, color = HrColors.TextMid)
            if (!hasEmailApp) {
                Text(
                    text = stringResource(R.string.crash_dialog_no_email_app),
                    style = HrType.bodyS,
                    color = HrColors.TextHi,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(HrShapes.CardSmall)
                        .background(HrColors.SurfaceInput)
                        .padding(12.dp),
                )
                DialogButton(text = stringResource(R.string.crash_dialog_close), filled = true, onClick = onDismiss)
                return@Column
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(text = stringResource(R.string.crash_dialog_comment_prompt), style = HrType.labelS, color = HrColors.TextLow)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .clip(HrShapes.CardSmall)
                        .background(HrColors.SurfaceInput)
                        .border(1.dp, HrColors.Border, HrShapes.CardSmall)
                        .padding(12.dp),
                ) {
                    BasicTextField(
                        value = comment,
                        onValueChange = { comment = it.take(MAX_COMMENT_LENGTH) },
                        textStyle = HrType.bodyM.copy(color = HrColors.TextHi),
                        cursorBrush = SolidColor(HrColors.Accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DialogButton(
                    text = stringResource(R.string.crash_dialog_send),
                    filled = true,
                    onClick = { onSend(comment) },
                )
                DialogButton(
                    text = stringResource(R.string.crash_dialog_dont_send),
                    filled = false,
                    onClick = onDismiss,
                )
            }
        }
    }
}

@Composable
private fun DialogButton(text: String, filled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MinTouchTarget + 4.dp)
            .clip(HrShapes.ButtonCta)
            .then(if (filled) Modifier.background(HrColors.AccentFill) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = HrType.button,
            color = if (filled) HrColors.OnAccent else HrColors.TextMid,
            textAlign = TextAlign.Center,
        )
    }
}
