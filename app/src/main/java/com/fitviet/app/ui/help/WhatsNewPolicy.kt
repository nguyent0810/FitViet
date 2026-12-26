package com.fitviet.app.ui.help

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** What to do about the "Có gì mới" sheet when Home opens. */
enum class WhatsNewDecision {
    /** Show the sheet for the latest release (and remember it as seen). */
    SHOW,

    /** Don't show anything, but remember the latest release as seen (a fresh install: everything is new). */
    MARK_SEEN,

    /** Nothing to do. */
    NONE,
}

/**
 * W3-E — the one-time "Có gì mới" gate, pure so it can be unit-tested.
 *
 * - A fresh install never sees the sheet: there is nothing "new" to someone who just finished
 *   onboarding. Its first Home visit only records the latest release.
 * - An update from a build that predates this sheet (nothing stored, but the package was updated
 *   after it was first installed) sees it once.
 * - Afterwards the sheet comes back only when the changelog has a release newer than the one seen.
 *   A downgrade (seen > latest) shows nothing.
 */
object WhatsNewPolicy {
    const val MAX_HIGHLIGHTS = 3

    fun decide(lastSeenRelease: Int?, latestRelease: Int?, freshInstall: Boolean): WhatsNewDecision = when {
        latestRelease == null || latestRelease <= 0 -> WhatsNewDecision.NONE
        lastSeenRelease == null -> if (freshInstall) WhatsNewDecision.MARK_SEEN else WhatsNewDecision.SHOW
        lastSeenRelease < latestRelease -> WhatsNewDecision.SHOW
        else -> WhatsNewDecision.NONE
    }

    /** A package that was never updated has the same first-install and last-update time. */
    fun isFreshInstall(firstInstallTime: Long, lastUpdateTime: Long): Boolean = firstInstallTime == lastUpdateTime
}

/** SharedPreferences `help.xml`: the last "Có gì mới" release the user has seen. Not in the database
 * backup and not cleared by "Đặt lại ứng dụng" (it describes the installed app, not the user's data). */
class HelpPreferences(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    val lastSeenRelease: Int?
        get() = if (prefs.contains(KEY_SEEN)) prefs.getInt(KEY_SEEN, 0) else null

    fun markSeen(releaseId: Int) {
        if ((lastSeenRelease ?: Int.MIN_VALUE) < releaseId) prefs.edit { putInt(KEY_SEEN, releaseId) }
    }

    private companion object {
        const val FILE = "help"
        const val KEY_SEEN = "whats_new_seen_release"
    }
}
