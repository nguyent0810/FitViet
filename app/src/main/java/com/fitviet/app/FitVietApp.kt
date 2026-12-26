package com.fitviet.app

import android.app.Application
import android.content.Context
import com.fitviet.app.crash.CrashReportPreferences
import com.fitviet.app.crash.CrashReporting
import com.fitviet.app.data.AppContainer
import com.fitviet.app.data.local.DatabaseCompatibility
import com.fitviet.app.data.local.FitVietDatabase
import com.fitviet.app.data.preferences.ThemePreferences
import com.fitviet.app.reminders.ReminderNotifier

class FitVietApp : Application() {
    /** Only initialised when [databaseCompatibility] is [DatabaseCompatibility.Compatible]; check
     * [isDatabaseUsable] first from any entry point other than MainActivity. */
    lateinit var container: AppContainer
        private set

    /** Checked once per process, before anything opens the database. */
    var databaseCompatibility: DatabaseCompatibility = DatabaseCompatibility.Compatible
        private set

    val isDatabaseUsable: Boolean get() = databaseCompatibility == DatabaseCompatibility.Compatible

    /** Theme choice (SharedPreferences). Available even when the database is not, so the "update the
     * app" screen is themed too. One instance, shared with [AppContainer]. */
    val themePreferences: ThemePreferences by lazy { ThemePreferences(this) }

    /** P1-15 crash report switch; ACRA reads the same SharedPreferences file. */
    val crashReportPreferences: CrashReportPreferences by lazy { CrashReportPreferences(this) }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        // As early as possible so a crash anywhere in start-up is caught. Runs in every process,
        // including ACRA's own `:acra` process (crash dialog + email hand-off).
        CrashReporting.init(this)
    }

    override fun onCreate() {
        super.onCreate()
        // ACRA's `:acra` process only shows the crash dialog and hands the report to the email app:
        // it must not open the database, re-arm reminders or touch anything else of the app.
        if (CrashReporting.isCrashReporterProcess()) return
        DebugStrictMode.install(this)
        PreferencesWarmup.start(this)
        // Registered up front (it's idempotent) so "Workout reminders" is already listed in the
        // system's notification settings for this app before the first reminder ever fires.
        ReminderNotifier.ensureChannel(this)
        com.fitviet.app.reminders.RestTimerNotifier.ensureChannel(this)
        // A database left by a newer app version (the user installed an older APK over it) must not
        // be opened: Room would throw on every screen. Leave the file untouched, skip the container,
        // and let MainActivity ask the user to update.
        databaseCompatibility = DatabaseCompatibility.check(getDatabasePath(FitVietDatabase.DATABASE_NAME))
        if (!isDatabaseUsable) return
        // Also re-arms the reminder alarms in the background — see AppContainer's init block.
        container = AppContainer(this, themePreferences, crashReportPreferences)
    }
}
