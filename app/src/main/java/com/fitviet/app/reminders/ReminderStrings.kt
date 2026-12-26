package com.fitviet.app.reminders

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import com.fitviet.app.R
import com.fitviet.app.util.sessionLabelText
import java.util.Locale

/**
 * A context whose resources are in the in-app language. Needed wherever text is built outside an
 * activity (broadcast receivers, shortcuts): on Android 12 and below AppCompat applies the per-app
 * language to activities only, so the bare application context follows the system language.
 */
internal fun localizedStrings(context: Context, languageIsEnglish: Boolean): Context {
    val configuration = Configuration(context.resources.configuration)
    configuration.setLocale(Locale.forLanguageTag(if (languageIsEnglish) "en" else "vi"))
    return context.createConfigurationContext(configuration)
}

/** Title and body of a reminder notification. */
data class ReminderText(val title: String, val body: String)

/**
 * W3-H — words for a [ReminderMessage]. Kind and concrete: what today holds and how long it takes,
 * never guilt (see ReminderCopyRulesTest). The user's own note on the reminder, when set, leads the
 * body: it is what they wanted to be told.
 */
internal fun Resources.reminderText(message: ReminderMessage, userLabel: String): ReminderText {
    val text = when (message) {
        is ReminderMessage.Session -> {
            val title = getString(R.string.w3h_notif_session_title, sessionLabelText(message.sessionType))
            val lead = if (message.estimatedMinutes > 0) {
                getQuantityString(R.plurals.w3h_notif_session_body, message.exerciseCount, message.estimatedMinutes, message.exerciseCount)
            } else {
                getString(R.string.w3h_notif_session_body_short)
            }
            val tail = when {
                message.weekNudge != null -> getQuantityString(R.plurals.w3h_notif_week_nudge, message.weekNudge, message.weekNudge)
                message.weekAlreadyMet -> getString(R.string.w3h_notif_week_met)
                else -> null
            }
            ReminderText(title, listOfNotNull(lead, tail).joinToString(" "))
        }
        is ReminderMessage.Resume -> ReminderText(
            title = getString(R.string.w3h_notif_resume_title, sessionLabelText(message.session.dayLabel)),
            body = getQuantityString(R.plurals.w3h_notif_resume_body, message.session.setCount, message.session.setCount),
        )
        is ReminderMessage.WeekNudge -> ReminderText(
            title = getQuantityString(R.plurals.w3h_notif_week_title, message.remaining, message.remaining),
            body = getString(R.string.w3h_notif_week_rest_body),
        )
        is ReminderMessage.General -> ReminderText(
            title = getString(R.string.reminders_notification_title),
            body = message.weekNudge?.let { getQuantityString(R.plurals.w3h_notif_week_nudge, it, it) }
                ?: getString(R.string.reminders_notification_default_text),
        )
    }
    val label = userLabel.trim()
    return if (label.isEmpty()) text else text.copy(body = label + "\n" + text.body)
}
