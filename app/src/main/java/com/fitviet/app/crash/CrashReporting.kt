package com.fitviet.app.crash

import android.app.Application
import com.fitviet.app.R
import com.fitviet.app.data.preferences.ThemeMode
import org.acra.ACRA
import org.acra.ReportField
import org.acra.config.dialog
import org.acra.config.mailSender
import org.acra.data.StringFormat
import org.acra.ktx.initAcra

/**
 * P1-15 crash reporting with ACRA, consent first and offline:
 * - a crash opens ACRA's dialog (in its own `:acra` process) asking whether to email the report;
 * - "Gửi qua email" hands the report to the user's email app as plain text in the message body, so
 *   they see every line before deciding to send it; "Không gửi" deletes it;
 * - nothing is sent by the app itself: no network sender, no INTERNET permission;
 * - Settings › Gửi báo cáo lỗi off ([CrashReportMode.Never]) disables ACRA entirely.
 *
 * The report holds technical fields only ([REPORT_FIELDS]): no SharedPreferences, no logcat, no
 * database, no device or installation id, no file paths.
 */
object CrashReporting {

    /** Everything a report may contain. Anything not listed is never collected. */
    val REPORT_FIELDS: List<ReportField> = listOf(
        ReportField.REPORT_ID,
        ReportField.APP_VERSION_CODE,
        ReportField.APP_VERSION_NAME,
        ReportField.PACKAGE_NAME,
        ReportField.ANDROID_VERSION,
        ReportField.BRAND,
        ReportField.PHONE_MODEL,
        ReportField.PRODUCT,
        ReportField.TOTAL_MEM_SIZE,
        ReportField.AVAILABLE_MEM_SIZE,
        ReportField.CRASH_CONFIGURATION,
        ReportField.USER_APP_START_DATE,
        ReportField.USER_CRASH_DATE,
        ReportField.STACK_TRACE,
        ReportField.STACK_TRACE_HASH,
        ReportField.USER_COMMENT,
    )

    /** Fields that could carry personal data or other apps' data; a test keeps them out of [REPORT_FIELDS]. */
    val FORBIDDEN_FIELDS: Set<ReportField> = setOf(
        ReportField.SHARED_PREFERENCES,
        ReportField.LOGCAT,
        ReportField.EVENTSLOG,
        ReportField.RADIOLOG,
        ReportField.DROPBOX,
        ReportField.DUMPSYS_MEMINFO,
        ReportField.APPLICATION_LOG,
        ReportField.DEVICE_ID,
        ReportField.INSTALLATION_ID,
        ReportField.USER_EMAIL,
        ReportField.FILE_PATH,
        ReportField.ENVIRONMENT,
        ReportField.SETTINGS_SYSTEM,
        ReportField.SETTINGS_SECURE,
        ReportField.SETTINGS_GLOBAL,
        ReportField.CUSTOM_DATA,
        ReportField.DEVICE_FEATURES,
        ReportField.BUILD,
        ReportField.BUILD_CONFIG,
    )

    /** Call from [Application.attachBaseContext], before anything else can crash. Safe in every
     * process: in ACRA's own `:acra` process it only configures the dialog and sender. */
    fun init(app: Application, themeMode: ThemeMode) {
        app.initAcra {
            reportFormat = StringFormat.KEY_VALUE_LIST
            reportContent = REPORT_FIELDS
            // The Settings switch lives here, under ACRA's own enable key (see CrashReportPreferences).
            sharedPreferencesName = CrashReportPreferences.PREFS_NAME
            // A report the user did not approve is dropped on the next start, never kept around.
            deleteUnapprovedReportsOnApplicationStart = true
            dialog {
                title = app.getString(R.string.crash_dialog_title)
                text = app.getString(R.string.crash_dialog_text)
                commentPrompt = app.getString(R.string.crash_dialog_comment_prompt)
                positiveButtonText = app.getString(R.string.crash_dialog_send)
                negativeButtonText = app.getString(R.string.crash_dialog_dont_send)
                resIcon = null
                resTheme = dialogTheme(themeMode)
            }
            mailSender {
                mailTo = app.getString(R.string.crash_report_email)
                // In the body, not as an attachment: the user reads exactly what would be sent.
                reportAsFile = false
                subject = app.getString(R.string.crash_mail_subject)
                body = app.getString(R.string.crash_mail_body)
            }
        }
    }

    /** True in ACRA's `:acra` process (dialog and sender), where the app must not open its database. */
    fun isCrashReporterProcess(): Boolean = ACRA.isACRASenderServiceProcess()

    /** The dialog runs before (and outside) the app's own UI, so the theme is picked from the saved
     * theme choice. "System" uses a style that follows night mode through values-night. */
    private fun dialogTheme(mode: ThemeMode): Int = when (mode) {
        ThemeMode.Dark -> R.style.Theme_FitViet_CrashDialog_Dark
        ThemeMode.Light -> R.style.Theme_FitViet_CrashDialog_Light
        ThemeMode.System -> R.style.Theme_FitViet_CrashDialog_System
    }
}
