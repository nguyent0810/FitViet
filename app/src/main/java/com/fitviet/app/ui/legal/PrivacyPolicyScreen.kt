package com.fitviet.app.ui.legal

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fitviet.app.R

/** In-app privacy policy (vi + en via resources). Mirrors docs/privacy-policy.md; keep both in
 * step with the backup rules in res/xml. */
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    LegalPage(title = stringResource(R.string.privacy_title), onBack = onBack) {
        LegalCaption(text = stringResource(R.string.privacy_effective))
        LegalSection(stringResource(R.string.privacy_summary_heading), stringResource(R.string.privacy_summary_body))
        LegalSection(stringResource(R.string.privacy_data_heading), stringResource(R.string.privacy_data_body))
        LegalSection(stringResource(R.string.privacy_permissions_heading), stringResource(R.string.privacy_permissions_body))
        LegalSection(stringResource(R.string.privacy_health_connect_heading), stringResource(R.string.privacy_health_connect_body))
        LegalSection(stringResource(R.string.privacy_backup_heading), stringResource(R.string.privacy_backup_body))
        LegalSection(stringResource(R.string.privacy_delete_heading), stringResource(R.string.privacy_delete_body))
        LegalSection(stringResource(R.string.privacy_crash_heading), stringResource(R.string.privacy_crash_body))
        LegalSection(stringResource(R.string.privacy_changes_heading), stringResource(R.string.privacy_changes_body))
        LegalSection(stringResource(R.string.privacy_contact_heading), stringResource(R.string.privacy_contact_body))
    }
}
