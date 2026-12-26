package com.fitviet.app.ui.legal

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.DialogProperties
import com.fitviet.app.R
import com.fitviet.app.ui.theme.HrBody
import com.fitviet.app.ui.theme.HrColors

/**
 * The one-time health notice at the end of onboarding. Only [onAcknowledge] lets the user go on;
 * tapping outside does nothing and Back/"Quay lại" returns to onboarding without acknowledging.
 */
@Composable
fun MedicalDisclaimerDialog(onAcknowledge: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        containerColor = HrColors.Surface,
        title = { Text(text = stringResource(R.string.disclaimer_title), color = HrColors.TextHi) },
        text = {
            LegalBodyText(
                text = stringResource(R.string.disclaimer_body),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
        confirmButton = {
            TextButton(onClick = onAcknowledge) {
                Text(
                    text = stringResource(R.string.disclaimer_acknowledge),
                    fontFamily = HrBody,
                    fontWeight = FontWeight.Bold,
                    color = HrColors.Accent,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.disclaimer_back), fontFamily = HrBody, color = HrColors.TextLow)
            }
        },
    )
}

/** The same notice, re-readable from Settings › Legal & About. */
@Composable
fun MedicalDisclaimerScreen(acknowledged: Boolean, onBack: () -> Unit) {
    LegalPage(title = stringResource(R.string.disclaimer_title), onBack = onBack) {
        LegalCard { LegalBodyText(text = stringResource(R.string.disclaimer_body)) }
        if (acknowledged) LegalCaption(text = stringResource(R.string.disclaimer_acknowledged_on))
    }
}
