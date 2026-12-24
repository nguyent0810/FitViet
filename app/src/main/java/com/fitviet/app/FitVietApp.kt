package com.fitviet.app

import android.app.Application
import com.fitviet.app.data.AppContainer
import com.fitviet.app.reminders.ReminderNotifier

class FitVietApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Registered up front (it's idempotent) so "Workout reminders" is already listed in the
        // system's notification settings for this app before the first reminder ever fires.
        ReminderNotifier.ensureChannel(this)
        // Also re-arms the reminder alarms in the background — see AppContainer's init block.
        container = AppContainer(this)
    }
}
