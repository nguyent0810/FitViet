package com.fitviet.app.util

import android.content.Intent

/**
 * The plain-text summary a finished workout is shared as through the Android share sheet.
 * One line per part, blank parts dropped: the [headline] (what was trained), the [stats] line,
 * an optional personal-record line ([prLine], null on most sessions) and the app sign-off
 * [footer]. Pure, so it is unit-tested without Android.
 */
fun buildSessionShareText(headline: String, stats: String, prLine: String?, footer: String): String =
    listOf(headline, stats, prLine.orEmpty(), footer)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(separator = "\n")

/** The text counterpart of [shareImageIntent]: opens the system share sheet with [text]. */
fun shareTextIntent(text: String, chooserTitle: String): Intent {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    return Intent.createChooser(sendIntent, chooserTitle)
}
