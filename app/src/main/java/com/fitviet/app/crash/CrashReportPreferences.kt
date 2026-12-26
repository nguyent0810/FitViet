package com.fitviet.app.crash

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * What happens after a crash (P1-15). Nothing ever leaves the phone on its own: the app has no
 * internet permission, and a report can only travel as an email the user writes and sends themself.
 */
enum class CrashReportMode {
    /** Default: after a crash, a dialog asks whether to email the report. "No" discards it. */
    AskEachTime,

    /** Never ask; crashes are handled by Android as if FitViet had no crash reporter. */
    Never,
    ;

    /** Whether ACRA should catch the crash at all. When it does not, no report file is written. */
    val catchesCrashes: Boolean get() = this == AskEachTime

    companion object {
        val DEFAULT = AskEachTime

        fun fromEnabled(enabled: Boolean): CrashReportMode = if (enabled) AskEachTime else Never
    }
}

/** Where the switch is kept. An interface so the logic is testable without Android. */
interface CrashReportStore {
    /** The stored value, or null when the user never touched the switch. */
    fun readEnabled(): Boolean?
    fun writeEnabled(enabled: Boolean)
}

/**
 * Settings › Quyền riêng tư › "Gửi báo cáo lỗi". Kept in SharedPreferences (`crash_reporting.xml`)
 * under ACRA's own key, so ACRA reads the same value at start-up (ACRA.init) and follows changes at
 * runtime (it listens to that SharedPreferences file). The value is readable without the database,
 * and "Reset app" leaves it alone, like the theme.
 */
class CrashReportPreferences(private val store: CrashReportStore) {
    constructor(context: Context) : this(SharedPreferencesCrashReportStore(context))

    private val _mode = MutableStateFlow(store.readEnabled()?.let(CrashReportMode::fromEnabled) ?: CrashReportMode.DEFAULT)
    val mode: StateFlow<CrashReportMode> = _mode.asStateFlow()

    fun setEnabled(enabled: Boolean) {
        val mode = CrashReportMode.fromEnabled(enabled)
        if (_mode.value == mode && store.readEnabled() != null) return
        store.writeEnabled(enabled)
        _mode.value = mode
    }

    companion object {
        /** Passed to ACRA as `sharedPreferencesName`, see [CrashReporting]. */
        const val PREFS_NAME = "crash_reporting"

        /** Same string as `org.acra.ACRA.PREF_ENABLE_ACRA`; repeated here so this file (and its
         * unit test) need no ACRA class. CrashReportingTest checks they stay equal. */
        const val KEY_ENABLED = "acra.enable"
    }
}

private class SharedPreferencesCrashReportStore(context: Context) : CrashReportStore {
    private val prefs = context.applicationContext.getSharedPreferences(CrashReportPreferences.PREFS_NAME, Context.MODE_PRIVATE)

    override fun readEnabled(): Boolean? =
        if (prefs.contains(CrashReportPreferences.KEY_ENABLED)) prefs.getBoolean(CrashReportPreferences.KEY_ENABLED, true) else null

    override fun writeEnabled(enabled: Boolean) {
        // commit(), not apply(): ACRA listens on this same SharedPreferences instance, and a crash
        // right after the toggle must already see the new value.
        prefs.edit().putBoolean(CrashReportPreferences.KEY_ENABLED, enabled).commit()
    }
}
