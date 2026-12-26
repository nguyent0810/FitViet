package com.fitviet.app.ui.help

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import java.net.URLEncoder

/** The two kinds of feedback the help center offers. */
enum class FeedbackKind { BUG, IDEA }

/** What the prefilled issue may say about the device: app and Android version only, nothing personal. */
data class FeedbackEnvironment(
    val appVersionName: String,
    val appVersionCode: Long,
    val androidRelease: String,
    val sdkInt: Int,
    val language: String,
)

/**
 * W3-E — the "Gửi góp ý" link: a new GitHub issue on the public FitViet repository with a title and a
 * body template filled in (owner decision; the app has no Internet permission, so nothing is sent by
 * the app itself: the browser opens the form and the user reviews and submits it).
 */
object FeedbackLink {
    const val REPOSITORY_ISSUES = "https://github.com/nguyent0810/FitViet/issues"

    fun newIssueUrl(title: String, body: String): String =
        "$REPOSITORY_ISSUES/new?title=${encode(title)}&body=${encode(body)}"

    /** The environment footer appended to every template. */
    fun environmentLines(env: FeedbackEnvironment, labels: EnvironmentLabels): String = buildString {
        append(labels.app).append(": ").append(env.appVersionName).append(" (").append(env.appVersionCode).append(")\n")
        append(labels.android).append(": ").append(env.androidRelease).append(" (API ").append(env.sdkInt).append(")\n")
        append(labels.language).append(": ").append(env.language)
    }

    /** Percent-encoding for a query value (spaces as %20, not '+', which GitHub would show literally). */
    internal fun encode(value: String): String = URLEncoder.encode(value, Charsets.UTF_8).replace("+", "%20")

    data class EnvironmentLabels(val app: String, val android: String, val language: String)

    fun environment(context: Context, language: String): FeedbackEnvironment {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        return FeedbackEnvironment(
            appVersionName = info.versionName.orEmpty(),
            appVersionCode = PackageInfoCompat.getLongVersionCode(info),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            language = language,
        )
    }

    /** Opens [url] in a browser. False when the device has nothing that can open a web link. */
    fun open(context: Context, url: String): Boolean = try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
