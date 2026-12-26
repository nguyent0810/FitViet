package com.fitviet.app.util

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.fitviet.app.R
import com.fitviet.app.domain.SessionLabelKey
import com.fitviet.app.domain.SessionLabels

@StringRes
fun SessionLabelKey.labelRes(): Int = when (this) {
    SessionLabelKey.PUSH -> R.string.w1f_session_push
    SessionLabelKey.PULL -> R.string.w1f_session_pull
    SessionLabelKey.LEGS -> R.string.w1f_session_legs
    SessionLabelKey.UPPER -> R.string.w1f_session_upper
    SessionLabelKey.LOWER -> R.string.w1f_session_lower
    SessionLabelKey.FULL_BODY -> R.string.w1f_session_full_body
    SessionLabelKey.UPPER_BODY -> R.string.w1f_session_upper_body
    SessionLabelKey.CHEST -> R.string.w1f_session_chest
    SessionLabelKey.BACK -> R.string.w1f_session_back
    SessionLabelKey.SHOULDERS -> R.string.w1f_session_shoulders
    SessionLabelKey.ARMS -> R.string.w1f_session_arms
    SessionLabelKey.POWER_UPPER -> R.string.w1f_session_power_upper
    SessionLabelKey.POWER_LOWER -> R.string.w1f_session_power_lower
    SessionLabelKey.HYPERTROPHY_UPPER -> R.string.w1f_session_hypertrophy_upper
    SessionLabelKey.HYPERTROPHY_LOWER -> R.string.w1f_session_hypertrophy_lower
    SessionLabelKey.GLUTES_HAMSTRINGS -> R.string.w1f_session_glutes_hamstrings
    SessionLabelKey.GLUTES_QUADS -> R.string.w1f_session_glutes_quads
    SessionLabelKey.GLUTES_CORE -> R.string.w1f_session_glutes_core
    SessionLabelKey.CIRCUIT -> R.string.w1f_session_circuit
}

/** W1-F — a stored session name ("Upper A", "Push") in the UI language ("Thân trên A", "Đẩy").
 * Names it doesn't know (custom splits, Vietnamese seed names) come back unchanged. */
@Composable
@ReadOnlyComposable
fun sessionLabelText(raw: String?): String {
    val label = SessionLabels.parse(raw) ?: return raw.orEmpty()
    val base = stringResource(label.key.labelRes())
    return if (label.variant == null) base else stringResource(R.string.w1f_session_variant, base, label.variant)
}

/** Same as [sessionLabelText], outside composition (notifications, share text). */
fun Resources.sessionLabelText(raw: String?): String {
    val label = SessionLabels.parse(raw) ?: return raw.orEmpty()
    val base = getString(label.key.labelRes())
    return if (label.variant == null) base else getString(R.string.w1f_session_variant, base, label.variant)
}
