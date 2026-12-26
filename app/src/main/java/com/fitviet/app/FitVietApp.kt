package com.fitviet.app

import android.app.Application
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

    override fun onCreate() {
        super.onCreate()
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
        container = AppContainer(this, themePreferences)
    }
}
