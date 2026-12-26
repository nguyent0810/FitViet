package com.fitviet.app.reminders

import android.content.Context
import com.fitviet.app.FitVietApp
import com.fitviet.app.data.local.entity.ReminderEntity
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Outcome of "Gửi thử": what the user would get right now. */
sealed interface ReminderPreviewResult {
    data object Posted : ReminderPreviewResult

    /** Today the real reminder would stay quiet, for [reason]. Nothing was posted. */
    data class Quiet(val reason: ReminderSkipReason) : ReminderPreviewResult

    /** Notifications are blocked (permission, app or channel). */
    data object Blocked : ReminderPreviewResult
}

/**
 * W3-H — "Gửi thử thông báo" on the Reminders screen: runs the real rules on today's real data and
 * posts exactly the notification a reminder would post now. The daily cap is ignored (and not
 * consumed), so trying it never costs the day's real reminder; the quiet-hours rule is ignored too
 * (the user asked for it). Everything else, including "already trained" and "Tạm nghỉ", applies, and
 * the screen explains why when the answer is to stay quiet.
 */
object ReminderPreview {
    suspend fun send(context: Context, label: String = ""): ReminderPreviewResult = withContext(Dispatchers.IO) {
        val app = context.applicationContext as? FitVietApp ?: return@withContext ReminderPreviewResult.Blocked
        if (!app.isDatabaseUsable || !ReminderNotifier.canPostNotifications(app)) return@withContext ReminderPreviewResult.Blocked
        val container = app.container
        val now = ZonedDateTime.now()
        val loaded = ReminderContextLoader.load(container, reminderTime = now.toLocalTime(), now = now, alreadyNotifiedToday = false)
        // The preview is asked for now, so "late into the night" never applies to it.
        val context = loaded.copy(reminderTime = LocalTime.NOON, now = LocalTime.NOON)
        when (val decision = ReminderSmartRules.decide(context)) {
            is ReminderDecision.Skip -> ReminderPreviewResult.Quiet(decision.reason)
            is ReminderDecision.Post -> {
                val english = runCatching { container.languageIsEnglish.first() }.getOrDefault(false)
                val sample = ReminderEntity(id = PREVIEW_REMINDER_ID, label = label)
                if (ReminderNotifier.notify(app, sample, decision.message, english)) {
                    ReminderPreviewResult.Posted
                } else {
                    ReminderPreviewResult.Blocked
                }
            }
        }
    }

    /** Not a real row id (Room ids are positive), so the preview never replaces a real reminder's
     * notification. */
    private const val PREVIEW_REMINDER_ID = -1L
}
