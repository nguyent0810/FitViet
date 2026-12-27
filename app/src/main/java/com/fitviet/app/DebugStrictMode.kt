package com.fitviet.app

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.StrictMode

/**
 * W3-D performance budget: in debuggable builds only, log main-thread disk/network access and leaked
 * closeables to logcat (tag `StrictMode`), so start-up and scroll regressions show up while
 * developing and in Maestro runs. Never crashes or shows anything, and release builds skip it.
 */
internal object DebugStrictMode {
    fun install(context: Context) {
        if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) return
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectDiskReads()
                .detectDiskWrites()
                .detectNetwork()
                .detectCustomSlowCalls()
                .penaltyLog()
                .build(),
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectLeakedClosableObjects()
                .detectLeakedSqlLiteObjects()
                .detectActivityLeaks()
                .penaltyLog()
                .build(),
        )
    }
}
